package com.raka.volumeedge

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.raka.volumeedge.data.EdgePreferences
import com.raka.volumeedge.data.EdgeSettings
import com.raka.volumeedge.ui.MainScreen
import com.raka.volumeedge.ui.theme.VolumeEdgeTheme

class MainActivity : ComponentActivity() {

    private lateinit var prefs: EdgePreferences

    private var settingsState by mutableStateOf(EdgeSettings())
    private var hasOverlayPermission by mutableStateOf(false)
    private var hasNotificationPermission by mutableStateOf(false)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasNotificationPermission = granted
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = EdgePreferences(this)
        settingsState = prefs.load()
        refreshPermissions()

        setContent {
            VolumeEdgeTheme {
                MainScreen(
                    settings = settingsState,
                    hasOverlayPermission = hasOverlayPermission,
                    hasNotificationPermission = hasNotificationPermission,
                    onToggleService = ::handleToggleService,
                    onTestPanel = ::openTestPanel,
                    onRequestOverlayPermission = ::requestOverlayPermission,
                    onRequestNotificationPermission = ::requestNotificationPermission,
                    onUpdateSettings = ::updateSettings,
                    onResetSettings = ::resetSettings
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
        settingsState = prefs.load()
    }

    private fun refreshPermissions() {
        hasOverlayPermission = Settings.canDrawOverlays(this)
        hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun handleToggleService(enable: Boolean) {
        if (enable && !Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Izinkan tampil di atas aplikasi lain, lalu aktifkan kembali",
                Toast.LENGTH_LONG
            ).show()
            requestOverlayPermission()
            return
        }

        val updated = settingsState.copy(isEnabled = enable)
        settingsState = updated
        prefs.setEnabled(enable)

        if (enable) {
            startForegroundService(Intent(this, EdgeService::class.java))
        } else {
            stopService(Intent(this, EdgeService::class.java))
        }
    }

    private fun openTestPanel() {
        if (!Settings.canDrawOverlays(this)) return
        startForegroundService(
            Intent(this, EdgeService::class.java).apply {
                action = EdgeService.ACTION_OPEN_PANEL
            }
        )
    }

    private fun updateSettings(updated: EdgeSettings) {
        settingsState = updated
        prefs.save(updated)
        if (updated.isEnabled && Settings.canDrawOverlays(this)) {
            startForegroundService(
                Intent(this, EdgeService::class.java).apply {
                    action = EdgeService.ACTION_REFRESH_HANDLE
                }
            )
        }
    }

    private fun resetSettings() {
        val reset = EdgeSettings(isEnabled = settingsState.isEnabled)
        updateSettings(reset)
    }

    private fun requestOverlayPermission() {
        startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
        )
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
