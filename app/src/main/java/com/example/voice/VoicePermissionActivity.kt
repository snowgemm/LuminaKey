package com.example.voice

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Activity nền trong suốt nổi trực tiếp trên khung chat để xin quyền micro hoặc máy ảnh
 * mà không đẩy người dùng rời cuộc trò chuyện vào màn hình chính ứng dụng.
 */
class VoicePermissionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val requested = intent?.getStringExtra(EXTRA_PERMISSION)
        val permission = if (requested != null && isAllowedPermission(requested)) {
            requested
        } else {
            Manifest.permission.RECORD_AUDIO
        }
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            if (permission == Manifest.permission.RECORD_AUDIO) {
                pendingVoiceAutoStart.set(true)
            } else if (permission == Manifest.permission.CAMERA) {
                pendingCameraAutoOpen.set(true)
            }
            finishNoAnim()
            return
        }
        ActivityCompat.requestPermissions(this, arrayOf(permission), REQ_PERMISSION)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_PERMISSION) {
            val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
            val permission = permissions.firstOrNull() ?: intent?.getStringExtra(EXTRA_PERMISSION)
            if (granted) {
                if (permission == Manifest.permission.RECORD_AUDIO) {
                    pendingVoiceAutoStart.set(true)
                } else if (permission == Manifest.permission.CAMERA) {
                    pendingCameraAutoOpen.set(true)
                }
            }
        }
        finishNoAnim()
    }

    private fun finishNoAnim() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        private const val REQ_PERMISSION = 4401
        private const val EXTRA_PERMISSION = "extra_permission"
        private val ALLOWED_PERMISSIONS = setOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA
        )

        private val pendingVoiceAutoStart = AtomicBoolean(false)
        private val pendingCameraAutoOpen = AtomicBoolean(false)

        fun isAllowedPermission(permission: String): Boolean = permission in ALLOWED_PERMISSIONS

        fun consumePendingVoiceAutoStart(): Boolean = pendingVoiceAutoStart.getAndSet(false)

        fun consumePendingCameraAutoOpen(): Boolean = pendingCameraAutoOpen.getAndSet(false)

        fun requestMic(context: Context): Boolean = request(context, Manifest.permission.RECORD_AUDIO)

        fun requestCamera(context: Context): Boolean = request(context, Manifest.permission.CAMERA)

        private fun request(context: Context, permission: String): Boolean {
            if (!isAllowedPermission(permission)) return false
            return runCatching {
                val intent = Intent(context, VoicePermissionActivity::class.java).apply {
                    putExtra(EXTRA_PERMISSION, permission)
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
    }
}
