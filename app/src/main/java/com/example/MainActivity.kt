package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromFirebase
import com.example.ui.navigation.BajadFlixRoot
import com.example.ui.theme.BajadFlixTheme
import com.example.ui.viewmodel.BajadViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val app = application as BajadFlixApp
        setContent {
            BajadFlixTheme {
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                } else {
                    val uid = user.uid
                    val context = LocalContext.current
                    val scope = rememberCoroutineScope()
                    val credentialManager = remember(context) { CredentialManager.create(context) }

                    key(uid) {
                        val vm: BajadViewModel = viewModel(
                            key = uid,
                            factory = BajadViewModel.Factory(
                                repository = app.repository,
                                cloudRepository = app.cloudRepository,
                                currentUserId = uid,
                                currentUserName = user.displayName ?: "BAJAD FLIX Viewer",
                                currentUserEmail = user.email.orEmpty(),
                                currentUserPhotoUrl = user.photoUrl?.toString()
                            )
                        )
                        BajadFlixRoot(
                            viewModel = vm,
                            onSignOut = {
                                signOutFromFirebase(credentialManager, scope) {
                                    currentUser = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
