package dev.badalab.airside

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import dev.badalab.airside.ui.AirsideTheme
import dev.badalab.airside.ui.ChatScreen
import dev.badalab.airside.ui.PermissionGuideScreen

class MainActivity : ComponentActivity() {
    private var pendingAction: (() -> Unit)? = null
    private var onDismissGuideAction: (() -> Unit)? = null
    private var showPermissionGuide by mutableStateOf(false)
    private var permissionDeniedHint by mutableStateOf<String?>(null)
    private var askedOptionalNotifInSession = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val essentialMissing = missingEssentialPermissions()
        val essentialGranted = results
            .filterKeys { it != Manifest.permission.POST_NOTIFICATIONS }
            .values
            .all { it } && essentialMissing.isEmpty()

        if (essentialGranted) {
            val action = pendingAction
            pendingAction = null
            onDismissGuideAction = null
            showPermissionGuide = false
            permissionDeniedHint = null
            action?.invoke()
        } else {
            permissionDeniedHint = getString(R.string.perm_denied_hint)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ChatSession.init(applicationContext)
        setContent {
            AirsideTheme {
                Box(Modifier.fillMaxSize()) {
                    ChatScreen(
                        session = ChatSession,
                        onRequestPermissions = ::runWithPermissions,
                        onOobeStart = ::handleOobeStart,
                    )

                    AnimatedVisibility(
                        visible = showPermissionGuide,
                        enter = slideInVertically(tween(260)) { it / 8 } + fadeIn(tween(220)),
                        exit = slideOutVertically(tween(220)) { it / 8 } + fadeOut(tween(180)),
                    ) {
                        PermissionGuideScreen(
                            deniedHint = permissionDeniedHint,
                            onContinue = ::launchSystemPermissionRequest,
                            onOpenSettings = ::openAppSettings,
                            onDismiss = {
                                val dismissAction = onDismissGuideAction
                                showPermissionGuide = false
                                permissionDeniedHint = null
                                pendingAction = null
                                onDismissGuideAction = null
                                dismissAction?.invoke()
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ChatSession.onUiVisible(true)
    }

    override fun onResume() {
        super.onResume()
        // If user returned from Android App Settings after granting essential permissions, continue seamlessly.
        if (showPermissionGuide && missingEssentialPermissions().isEmpty() && pendingAction != null) {
            val action = pendingAction
            pendingAction = null
            onDismissGuideAction = null
            showPermissionGuide = false
            permissionDeniedHint = null
            action?.invoke()
        }
    }

    override fun onStop() {
        super.onStop()
        ChatSession.onUiVisible(false)
    }

    private fun handleOobeStart(onDone: () -> Unit) {
        if (missingAllPermissions().isEmpty()) {
            onDone()
            return
        }
        pendingAction = onDone
        onDismissGuideAction = onDone
        permissionDeniedHint = null
        showPermissionGuide = true
    }

    private fun runWithPermissions(onGranted: () -> Unit) {
        val missingAll = missingAllPermissions()
        val missingEssential = missingEssentialPermissions()
        val shouldShowGuide = missingEssential.isNotEmpty() ||
            (!askedOptionalNotifInSession && missingAll.isNotEmpty())

        if (!shouldShowGuide) {
            onGranted()
            return
        }
        pendingAction = onGranted
        onDismissGuideAction = null
        permissionDeniedHint = null
        showPermissionGuide = true
    }

    private fun launchSystemPermissionRequest() {
        val missing = missingAllPermissions()
        if (missing.isEmpty()) {
            val action = pendingAction
            pendingAction = null
            onDismissGuideAction = null
            showPermissionGuide = false
            permissionDeniedHint = null
            action?.invoke()
            return
        }
        if (missing.contains(Manifest.permission.POST_NOTIFICATIONS)) {
            askedOptionalNotifInSession = true
        }
        permissionLauncher.launch(missing.toTypedArray())
    }

    private fun openAppSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null),
            )
            startActivity(intent)
        }
    }

    private fun missingAllPermissions(): List<String> = requiredPermissions().filter {
        ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
    }

    private fun missingEssentialPermissions(): List<String> = missingAllPermissions().filter {
        it != Manifest.permission.POST_NOTIFICATIONS
    }

    private fun requiredPermissions(): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_ADVERTISE)
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }
}
