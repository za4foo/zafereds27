package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ChannelCategory
import com.example.model.TvChannel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ChannelRepository(private val db: FirebaseFirestore) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun observeChannels(isAdmin: Boolean): Flow<List<TvChannel>> = flow {
    val uid = auth.currentUser?.uid
    if (isAdmin && uid.isNullOrBlank()) {
      emit(emptyList())
      return@flow
    }
    val query = db.collection("channels")
    emitAll(
      query
        .snapshots()
        .map { snapshot ->
          val list =
            snapshot.documents.mapNotNull { doc ->
              doc.toObject(
                FirestoreChannel::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )?.toTvChannel()
            }
          if (isAdmin) list else list.filter { it.status == "published" }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, "channels")
          }
          throw error
        }
    )
  }

  fun observeFavoriteIds(userId: String): Flow<Set<String>> = flow {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank() || uid == "guest_user" || uid != userId) {
      emit(emptySet())
      return@flow
    }
    val path = "users/$uid/favorites"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("favorites")
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull { doc ->
            doc.toObject(
              FirestoreFavorite::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )?.channelId?.takeIf { it.isNotBlank() } ?: doc.id
          }.toSet()
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun toggleFavorite(
    channelId: String,
    currentlyFavorite: Boolean,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank() || uid == "guest_user") {
      return Result.failure(IllegalStateException("Please sign in with Google to save favorites"))
    }
    var docPath = "users/$uid/favorites/$channelId"
    return try {
      val authedUid = requireUserId()
      require(ChannelFirestorePayloads.isValidChannelId(channelId)) {
        "Invalid channel ID"
      }
      val docRef =
        db.collection("users")
          .document(authedUid)
          .collection("favorites")
          .document(channelId)
      docPath = docRef.path
      if (currentlyFavorite) {
        docRef.delete().await()
      } else {
        docRef
          .set(
            mapOf(
              "userId" to authedUid,
              "channelId" to channelId,
              "createdAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val op = if (currentlyFavorite) OperationType.DELETE else OperationType.CREATE
      handleFirestoreError(e, op, docPath)
      Result.failure(e)
    }
  }

  suspend fun addChannel(
    name: String,
    nameKu: String,
    category: ChannelCategory,
    streamUrl: String,
    logoUrl: String?,
    qualityBadge: String,
    tagline: String,
    accentColorHex: Long,
    status: String,
  ): Result<String> {
    var docPath = "channels"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim()
      val cleanNameKu = nameKu.trim().ifEmpty { cleanName }
      val cleanUrl = streamUrl.trim()
      val cleanLogo = logoUrl?.trim()?.takeIf { it.isNotEmpty() }
      val cleanQuality = qualityBadge.trim().ifEmpty { "FHD" }
      val cleanTagline = tagline.trim()

      require(cleanName.length in 1..80) { "Channel name must be 1..80 characters" }
      require(cleanNameKu.length in 1..80) { "Kurdish name must be 1..80 characters" }
      require(ChannelFirestorePayloads.isValidHttpUrl(cleanUrl)) {
        "Stream URL must start with http:// or https://"
      }
      if (cleanLogo != null) {
        require(ChannelFirestorePayloads.isValidHttpUrl(cleanLogo)) {
          "Logo URL must start with http:// or https://"
        }
      }
      require(cleanQuality.length in 1..16) { "Quality badge must be 1..16 characters" }
      require(cleanTagline.length <= 120) { "Tagline must be at most 120 characters" }

      val docRef = db.collection("channels").document()
      docPath = docRef.path
      val payload =
        ChannelFirestorePayloads.toCreateMap(
          name = cleanName,
          nameKu = cleanNameKu,
          category = category,
          streamUrl = cleanUrl,
          logoUrl = cleanLogo,
          qualityBadge = cleanQuality,
          tagline = cleanTagline,
          accentColorHex = accentColorHex,
          status = status,
          createdBy = uid,
        )
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateChannel(
    channelId: String,
    name: String,
    nameKu: String,
    category: ChannelCategory,
    streamUrl: String,
    logoUrl: String?,
    qualityBadge: String,
    tagline: String,
    accentColorHex: Long,
    status: String,
  ): Result<Unit> {
    var docPath = "channels/$channelId"
    return try {
      requireUserId()
      require(ChannelFirestorePayloads.isValidChannelId(channelId)) {
        "Invalid channel ID"
      }
      val cleanName = name.trim()
      val cleanNameKu = nameKu.trim().ifEmpty { cleanName }
      val cleanUrl = streamUrl.trim()
      val cleanLogo = logoUrl?.trim()?.takeIf { it.isNotEmpty() }
      val cleanQuality = qualityBadge.trim().ifEmpty { "FHD" }
      val cleanTagline = tagline.trim()

      require(cleanName.length in 1..80) { "Channel name must be 1..80 characters" }
      require(cleanNameKu.length in 1..80) { "Kurdish name must be 1..80 characters" }
      require(ChannelFirestorePayloads.isValidHttpUrl(cleanUrl)) {
        "Stream URL must start with http:// or https://"
      }
      if (cleanLogo != null) {
        require(ChannelFirestorePayloads.isValidHttpUrl(cleanLogo)) {
          "Logo URL must start with http:// or https://"
        }
      }
      require(cleanQuality.length in 1..16) { "Quality badge must be 1..16 characters" }
      require(cleanTagline.length <= 120) { "Tagline must be at most 120 characters" }

      val docRef = db.collection("channels").document(channelId)
      docPath = docRef.path
      val updates =
        ChannelFirestorePayloads.toUpdateMap(
          name = cleanName,
          nameKu = cleanNameKu,
          category = category,
          streamUrl = cleanUrl,
          logoUrl = cleanLogo,
          qualityBadge = cleanQuality,
          tagline = cleanTagline,
          accentColorHex = accentColorHex,
          status = status,
        )
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleChannelStatus(channelId: String, currentStatus: String): Result<Unit> {
    var docPath = "channels/$channelId"
    return try {
      requireUserId()
      require(ChannelFirestorePayloads.isValidChannelId(channelId)) { "Invalid channel ID" }
      val nextStatus = if (currentStatus == "published") "hidden" else "published"
      val docRef = db.collection("channels").document(channelId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "status" to nextStatus,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteChannel(channelId: String): Result<Unit> {
    var docPath = "channels/$channelId"
    return try {
      requireUserId()
      require(ChannelFirestorePayloads.isValidChannelId(channelId)) { "Invalid channel ID" }
      val docRef = db.collection("channels").document(channelId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}
