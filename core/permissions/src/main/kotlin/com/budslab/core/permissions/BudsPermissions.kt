package com.budslab.core.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class PermissionDescriptor(
    val permission: String,
    val title: String,
    val rationale: String,
    val isGranted: Boolean
)

object BudsPermissions {
    fun requiredBluetoothPermissions(): List<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
        } else {
            listOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN)
        }

    fun requiredMediaPermissions(): List<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    fun requiredNotificationPermissions(): List<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyList()
        }

    fun hasBluetoothConnect(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true

    fun hasBluetoothScan(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else true

    fun hasMediaPermission(context: Context): Boolean =
        requiredMediaPermissions().all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    fun inspectAll(context: Context): List<PermissionDescriptor> {
        val items = mutableListOf<PermissionDescriptor>()
        requiredBluetoothPermissions().forEach { perm ->
            items += PermissionDescriptor(
                permission = perm,
                title = perm.substringAfterLast('.'),
                rationale = "Required to detect paired Galaxy Buds Core (SM-R410), inspect A2DP codec/battery, and open RFCOMM diagnostics.",
                isGranted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
            )
        }
        requiredMediaPermissions().forEach { perm ->
            items += PermissionDescriptor(
                permission = perm,
                title = perm.substringAfterLast('.'),
                rationale = "Required to scan and play your local FLAC, WAV, MP3, and AAC music files through the Buds Lab DSP engine.",
                isGranted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
            )
        }
        requiredNotificationPermissions().forEach { perm ->
            items += PermissionDescriptor(
                permission = perm,
                title = perm.substringAfterLast('.'),
                rationale = "Required on Android 13+ to display playback notification and lock-screen media controls.",
                isGranted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
            )
        }
        return items
    }
}
