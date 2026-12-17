package com.example.contactexplorer.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class ContactPermissionState(
    val canRead: Boolean,
    val canWrite: Boolean,
    val canCall: Boolean = true,
    val canReadCallLog: Boolean = false,
    val canWriteCallLog: Boolean = false,
    val canRecordAudio: Boolean = false,
    val canPostNotifications: Boolean = true,
)

class ContactPermissions(context: Context) {
    private val appContext = context.applicationContext

    fun currentState() = ContactPermissionState(
        canRead = granted(Manifest.permission.READ_CONTACTS),
        canWrite = granted(Manifest.permission.WRITE_CONTACTS),
        canCall = granted(Manifest.permission.CALL_PHONE),
        canReadCallLog = granted(Manifest.permission.READ_CALL_LOG),
        canWriteCallLog = granted(Manifest.permission.WRITE_CALL_LOG),
        canRecordAudio = granted(Manifest.permission.RECORD_AUDIO),
        canPostNotifications = canPostNotifications(),
    )

    fun canCall(): Boolean = granted(Manifest.permission.CALL_PHONE)
    fun canReadCallLog(): Boolean = granted(Manifest.permission.READ_CALL_LOG)
    fun canWriteCallLog(): Boolean = granted(Manifest.permission.WRITE_CALL_LOG)
    fun canRecordAudio(): Boolean = granted(Manifest.permission.RECORD_AUDIO)

    fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            granted(Manifest.permission.POST_NOTIFICATIONS)

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
}
