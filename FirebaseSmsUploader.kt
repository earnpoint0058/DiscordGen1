package com.example.proxystore

import android.content.Context
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FirebaseSmsUploader {
    private const val PREFS_NAME = "auto_deposit_prefs"
    private const val KEY_FB_URL = "firebase_url"
    private const val KEY_AUTH = "auth_token"
    private const val KEY_LOGS = "logs"

    fun saveConfig(context: Context, firebaseUrl: String, authToken: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_FB_URL, firebaseUrl.trim().trimEnd('/'))
            .putString(KEY_AUTH, authToken.trim()).apply()
    }
    fun getFirebaseUrl(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_FB_URL, "") ?: ""
    fun getAuthToken(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_AUTH, "") ?: ""
    fun appendLog(context: Context, line: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val prev = prefs.getString(KEY_LOGS, "") ?: ""
        val updated = ("[$ts] $line\n$prev").lines().take(40).joinToString("\n")
        prefs.edit().putString(KEY_LOGS, updated).apply()
    }
    fun getLogs(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LOGS, "No logs yet.") ?: "No logs yet."
    fun pushPayment(context: Context, parsed: PaymentParser.ParsedPayment, onResult: (Boolean, String) -> Unit) {
        val baseUrl = getFirebaseUrl(context)
        if (baseUrl.isBlank()) { appendLog(context, "ERR: Firebase URL not set"); onResult(false, "Firebase URL not set"); return }
        Thread {
            try {
                val auth = getAuthToken(context)
                val query = if (auth.isNotBlank()) "?auth=$auth" else ""
                val endpoint = "$baseUrl/incoming_sms/${parsed.trxId}.json$query"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "PUT"; connectTimeout = 10000; readTimeout = 10000; doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                val payload = JSONObject().apply {
                    put("platform", parsed.platform); put("trx_id", parsed.trxId); put("amount", parsed.amount)
                    put("source", "AndroidApp"); put("timestamp", System.currentTimeMillis() / 1000)
                }.toString()
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
                val code = conn.responseCode; conn.disconnect()
                val ok = code in 200..299
                val msg = if (ok) "Pushed ${parsed.platform} ${parsed.trxId} (${parsed.amount} BDT)" else "HTTP $code"
                appendLog(context, if (ok) "OK: $msg" else "ERR: $msg")
                onResult(ok, msg)
            } catch (e: Exception) {
                val err = e.message ?: "Network error"
                appendLog(context, "ERR: $err"); onResult(false, err)
            }
        }.start()
    }
}
