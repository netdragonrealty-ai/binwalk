package com.manme.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import android.widget.Button
import android.widget.TextView
import android.widget.ToggleButton
import android.util.Log
import com.manme.R
import com.manme.security.SurveillanceBlockerService
import com.manme.security.DataExfiltrationGuardService
import com.manme.network.MultiDeviceSync
import android.content.Intent

/**
 * MainActivity: Main UI for MANMe security app
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    private lateinit var surveillanceToggle: ToggleButton
    private lateinit var dataGuardToggle: ToggleButton
    private lateinit var syncToggle: ToggleButton
    private lateinit var statusText: TextView
    private lateinit var logsButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initializeUI()
        startSecurityServices()
    }

    private fun initializeUI() {
        surveillanceToggle = findViewById(R.id.toggle_surveillance)
        dataGuardToggle = findViewById(R.id.toggle_data_guard)
        syncToggle = findViewById(R.id.toggle_sync)
        statusText = findViewById(R.id.status_text)
        logsButton = findViewById(R.id.button_view_logs)

        // Set up toggle listeners
        surveillanceToggle.setOnCheckedChangeListener { _, isChecked ->
            toggleSurveillanceService(isChecked)
        }

        dataGuardToggle.setOnCheckedChangeListener { _, isChecked ->
            toggleDataGuardService(isChecked)
        }

        syncToggle.setOnCheckedChangeListener { _, isChecked ->
            toggleSyncService(isChecked)
        }

        logsButton.setOnClickListener {
            openAuthLogs()
        }

        updateStatus()
    }

    private fun startSecurityServices() {
        Log.d(TAG, "Starting security services")

        // Start surveillance blocker
        val surveillanceIntent = Intent(this, SurveillanceBlockerService::class.java)
        startService(surveillanceIntent)
        surveillanceToggle.isChecked = true

        // Start data exfiltration guard
        val exfiltrationIntent = Intent(this, DataExfiltrationGuardService::class.java)
        startService(exfiltrationIntent)
        dataGuardToggle.isChecked = true

        // Start multi-device sync
        val syncIntent = Intent(this, MultiDeviceSync::class.java)
        startService(syncIntent)
        syncToggle.isChecked = true
    }

    private fun toggleSurveillanceService(enable: Boolean) {
        val intent = Intent(this, SurveillanceBlockerService::class.java)
        if (enable) {
            startService(intent)
            Log.d(TAG, "Surveillance Blocker enabled")
        } else {
            stopService(intent)
            Log.d(TAG, "Surveillance Blocker disabled")
        }
        updateStatus()
    }

    private fun toggleDataGuardService(enable: Boolean) {
        val intent = Intent(this, DataExfiltrationGuardService::class.java)
        if (enable) {
            startService(intent)
            Log.d(TAG, "Data Guard enabled")
        } else {
            stopService(intent)
            Log.d(TAG, "Data Guard disabled")
        }
        updateStatus()
    }

    private fun toggleSyncService(enable: Boolean) {
        val intent = Intent(this, MultiDeviceSync::class.java)
        if (enable) {
            startService(intent)
            Log.d(TAG, "Device Sync enabled")
        } else {
            stopService(intent)
            Log.d(TAG, "Device Sync disabled")
        }
        updateStatus()
    }

    private fun updateStatus() {
        val statusBuilder = StringBuilder()
        statusBuilder.append("MANMe Security Status\n")
        statusBuilder.append("====================\n\n")
        statusBuilder.append("Surveillance Blocker: ${if (surveillanceToggle.isChecked) "ACTIVE" else "INACTIVE"}\n")
        statusBuilder.append("Data Guard: ${if (dataGuardToggle.isChecked) "ACTIVE" else "INACTIVE"}\n")
        statusBuilder.append("Multi-Device Sync: ${if (syncToggle.isChecked) "ACTIVE" else "INACTIVE"}\n\n")
        statusBuilder.append("Last Update: ${java.text.SimpleDateFormat("HH:mm:ss").format(java.util.Date())}")
        statusText.text = statusBuilder.toString()
    }

    private fun openAuthLogs() {
        Log.d(TAG, "Opening authentication logs")
        // TODO: Implement logs viewer activity
    }
}
