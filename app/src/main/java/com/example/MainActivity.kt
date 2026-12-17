package com.example

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AdminPolicy
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.ui.TvViewModel
import com.example.ui.screens.ChannelBrowserScreen
import com.example.ui.screens.LivePlayerScreen
import com.example.ui.theme.Z9fohTvTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      Z9fohTvTheme {
        Z9fohTvRoot()
      }
    }
  }
}

@Composable
private fun Z9fohTvRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  val uid = user?.uid ?: "guest_user"
  val isAdmin = AdminPolicy.isVerifiedAdmin(user)
  val userEmail = user?.email.orEmpty()
  val userDisplayName = user?.displayName.orEmpty()

  key(uid, isAdmin) {
    val viewModel: TvViewModel =
      viewModel(
        key = "$uid:$isAdmin",
        factory = TvViewModel.factory(context = context, currentUserId = uid, isAdmin = isAdmin),
      )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Crossfade(
      targetState = uiState.activeChannel != null,
      label = "screen_crossfade",
    ) { isPlaying ->
      val active = uiState.activeChannel
      if (isPlaying && active != null) {
        LivePlayerScreen(
          channel = active,
          allChannels = uiState.allChannels,
          favoriteIds = uiState.favoriteIds,
          isFullscreen = uiState.isFullscreen,
          onToggleFullscreen = viewModel::toggleFullscreen,
          onSetFullscreen = viewModel::setFullscreen,
          onBack = viewModel::closePlayer,
          onSelectChannel = viewModel::playChannel,
          onToggleFavorite = viewModel::toggleFavorite,
          onNextChannel = viewModel::playNextChannel,
          onPreviousChannel = viewModel::playPreviousChannel,
        )
      } else {
        ChannelBrowserScreen(
          uiState = uiState,
          userDisplayName = userDisplayName,
          userEmail = userEmail,
          onSelectTab = viewModel::selectTab,
          onOpenGuideCategory = viewModel::openGuideWithCategory,
          onSelectCategory = viewModel::selectCategory,
          onSearchQueryChange = viewModel::onSearchQueryChange,
          onPlayChannel = viewModel::playChannel,
          onToggleFavorite = viewModel::toggleFavorite,
          onSaveAdminChannel = viewModel::saveAdminChannel,
          onToggleAdminChannelStatus = viewModel::toggleAdminChannelStatus,
          onDeleteAdminChannel = viewModel::deleteAdminChannel,
          onCheckHealth = viewModel::checkStreamsHealth,
          onClearFeedback = viewModel::clearFeedback,
          onSignInClick = {
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = { currentUser = Firebase.auth.currentUser },
              onAuthError = { msg -> Log.e("Auth", msg) },
              scope = scope,
            )
          },
          onSignOut = {
            signOut(
              credentialManager = credentialManager,
              scope = scope,
              onSignOutComplete = { currentUser = null },
            )
          },
        )
      }
    }
  }
}
