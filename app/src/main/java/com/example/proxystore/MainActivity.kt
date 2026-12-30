package com.example.proxystore

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.proxystore.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.etFirebaseUrl.setText(FirebaseSmsUploader.getFirebaseUrl(this))
        binding.etAuthToken.setText(FirebaseSmsUploader.getAuthToken(this))
        binding.btnSaveConfig.setOnClickListener {
            val url = binding.etFirebaseUrl.text.toString().trim()
            val auth = binding.etAuthToken.text.toString().trim()
            if (!url.startsWith("https://")) {
                Toast.makeText(this, "Enter valid https:// Firebase URL", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            FirebaseSmsUploader.saveConfig(this, url, auth)
            Toast.makeText(this, "Saved!", Toast.LENGTH_SHORT).show(); refreshUi()
        }
        binding.btnGrantAccess.setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        binding.btnTestSend.setOnClickListener {
            val parsed = PaymentParser.parse(binding.etTestSms.text.toString().trim())
            if (parsed == null) { Toast.makeText(this, "Could not parse TrxID & Amount", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
            FirebaseSmsUploader.pushPayment(this, parsed) { ok, msg -> runOnUiThread { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show(); refreshUi() } }
        }
        refreshUi()
    }
    override fun onResume() { super.onResume(); refreshUi() }
    private fun isNotificationListenerEnabled(): Boolean {
        val cn = ComponentName(this, PaymentNotificationListener::class.java)
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return flat.contains(cn.flattenToString())
    }
    private fun refreshUi() {
        binding.tvListenerStatus.text = if (isNotificationListenerEnabled()) "Listener: ACTIVE (Auto-Deposit Enabled)" else "Listener: OFF (Tap Notification Access)"
        binding.tvLogs.text = FirebaseSmsUploader.getLogs(this)
    }
}
