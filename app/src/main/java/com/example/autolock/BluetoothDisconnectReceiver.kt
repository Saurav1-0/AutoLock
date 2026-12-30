package com.example.autolock

import android.app.admin.DevicePolicyManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

class BluetoothDisconnectReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_DISCONNECTED) return

        val prefs = context.getSharedPreferences("bt_lock_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("lock_enabled", false)) return

        val savedSet = prefs.getStringSet("trusted_macs", null)
        val trustedMacs: Set<String> = when {
            savedSet != null -> savedSet.map { it.uppercase() }.toSet()
            else -> prefs.getString("target_mac", null)
                ?.let { setOf(it.uppercase()) }
                ?: emptySet()
        }

        if (trustedMacs.isEmpty()) return

        val device: BluetoothDevice? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(
                    BluetoothDevice.EXTRA_DEVICE,
                    BluetoothDevice::class.java
                )
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }

        val disconnectedMac = try {
            device?.address?.uppercase()
        } catch (_: SecurityException) {
            return
        } ?: return

        if (disconnectedMac !in trustedMacs) return

        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(context, DeviceAdminLockReceiver::class.java)
        if (dpm.isAdminActive(admin)) {
            dpm.lockNow()
        }
    }
}