package com.skilllab.mlbb

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.skilllab.mlbb.capture.CaptureService
import com.skilllab.mlbb.overlay.FloatingAssistantService

class MainActivity : ComponentActivity() {
    private val captureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            if (result.resultCode == Activity.RESULT_OK && data != null) {
                val serviceIntent = Intent(this, CaptureService::class.java).apply {
                    action = CaptureService.ACTION_START
                    putExtra(CaptureService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(CaptureService.EXTRA_RESULT_DATA, data)
                }
                ContextCompat.startForegroundService(this, serviceIntent)
                Toast.makeText(this, "Screen capture started", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Screen capture permission was not granted", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SkillLabApp(
                onEnableOverlay = {
                    if (Settings.canDrawOverlays(this)) {
                        ContextCompat.startForegroundService(this, Intent(this, FloatingAssistantService::class.java))
                    } else {
                        startActivity(
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                        )
                    }
                },
                onStopOverlay = { stopService(Intent(this, FloatingAssistantService::class.java)) },
                onStartCapture = {
                    val manager = getSystemService(MediaProjectionManager::class.java)
                    captureLauncher.launch(manager.createScreenCaptureIntent())
                },
                onStopCapture = { stopService(Intent(this, CaptureService::class.java)) }
            )
        }
    }
}
