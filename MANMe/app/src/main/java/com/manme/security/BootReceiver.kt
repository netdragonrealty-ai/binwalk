package com.manme.security

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Worker
import androidx.work.WorkManager
import androidx.work.WorkerParameters

/**
 * BootReceiver: Ensures security services restart after device boot
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "Device boot completed, starting security services")
            context?.let {
                startSecurityServices(it)
            }
        }
    }

    private fun startSecurityServices(context: Context) {
        // Start surveillance blocker
        val surveillanceIntent = Intent(context, SurveillanceBlockerService::class.java)
        context.startService(surveillanceIntent)

        // Start data exfiltration guard
        val exfiltrationIntent = Intent(context, DataExfiltrationGuardService::class.java)
        context.startService(exfiltrationIntent)

        // Start multi-device sync
        val syncIntent = Intent(context, com.manme.network.MultiDeviceSync::class.java)
        context.startService(syncIntent)

        Log.d(TAG, "Security services started")
    }
}
