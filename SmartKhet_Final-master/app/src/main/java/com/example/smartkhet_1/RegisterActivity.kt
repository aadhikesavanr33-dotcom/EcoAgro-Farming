package com.example.smartkhet_1

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Build
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import android.view.View

import android.util.Log

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val inputName = findViewById<EditText>(R.id.input_name)
        val inputPhone = findViewById<EditText>(R.id.input_phone)
        val inputPassword = findViewById<EditText>(R.id.input_password)
        val btnRegister = findViewById<Button>(R.id.btn_register)
        val linkLogin = findViewById<TextView>(R.id.link_login)
        val btnSendOtp = findViewById<Button>(R.id.btn_send_otp)
        val inputOtp = findViewById<EditText>(R.id.input_otp)

        btnSendOtp.setOnClickListener {
            val phone = inputPhone.text.toString().trim()
            if (phone.length == 10) {
                sendOtp(phone, "register", inputOtp)
            } else {
                Toast.makeText(this, "Please enter a 10-digit phone number", Toast.LENGTH_SHORT).show()
            }
        }

        btnRegister.setOnClickListener {
            val name = inputName.text.toString().trim()
            val phone = inputPhone.text.toString().trim()
            val pwd = inputPassword.text.toString().trim()
            val otp = inputOtp.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty() || pwd.isEmpty() || otp.isEmpty()) {
                Toast.makeText(this, R.string.register_hint, Toast.LENGTH_SHORT).show()
            } else {
                doRegister(name, phone, pwd, otp)
            }
        }

        linkLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }
    }

    private fun apiBase(): String {
        return if (isEmulator()) "http://10.0.2.2:3000" else "http://127.0.0.1:3000"
    }

    private fun isEmulator(): Boolean {
        val fp = Build.FINGERPRINT
        val model = Build.MODEL
        val product = Build.PRODUCT
        return fp.startsWith("generic")
                || fp.startsWith("unknown")
                || model.contains("google_sdk")
                || model.contains("Emulator")
                || model.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || product.contains("sdk_google")
                || product.contains("google_sdk")
                || product.contains("sdk")
                || product.contains("sdk_x86")
                || product.contains("vbox86p")
                || product.contains("emulator")
                || product.contains("simulator")
    }

    private fun doRegister(name: String, phone: String, pwd: String, otp: String) {
        Thread {
            try {
                val url = URL("${apiBase()}/api/register")
                Log.d("SmartKhetDebug", "Connecting to: $url")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true

                val payload = JSONObject()
                payload.put("name", name)
                payload.put("phone", phone)
                payload.put("password", pwd)
                payload.put("otp", otp)

                val out = BufferedWriter(OutputStreamWriter(conn.outputStream))
                out.write(payload.toString())
                out.flush()
                out.close()

                val code = conn.responseCode
                val success = code in 200..299
                val stream = if (success) conn.inputStream else conn.errorStream
                val message = stream?.bufferedReader()?.use { it.readText() } ?: getString(R.string.no_response)
                conn.disconnect()

                runOnUiThread {
                    if (success) {
                        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
                        prefs.edit()
                            .putBoolean("is_logged_in", true)
                            .putString("farmer_name", name)
                            .putString("farmer_phone", phone)
                            .apply()
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    } else {
                        val json = try { JSONObject(message) } catch(_: Exception) { null }
                        val errorText = json?.optString("message") ?: getString(R.string.register_failed_format, code)
                        Toast.makeText(this, errorText, Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    val help = if (!isEmulator()) getString(R.string.adb_tip) else ""
                    Toast.makeText(this, getString(R.string.network_error_format, (e.message ?: "Unknown") + help), Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun sendOtp(phone: String, type: String, inputOtp: EditText) {
        Thread {
            try {
                val url = URL("${apiBase()}/api/send-otp")
                Log.d("SmartKhetDebug", "Sending OTP to: $phone for $type")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true

                val payload = JSONObject()
                payload.put("phone", phone)
                payload.put("type", type)

                val out = BufferedWriter(OutputStreamWriter(conn.outputStream))
                out.write(payload.toString())
                out.flush()
                out.close()

                val code = conn.responseCode
                val success = code in 200..299
                val stream = if (success) conn.inputStream else conn.errorStream
                val message = stream?.bufferedReader()?.use { it.readText() } ?: getString(R.string.no_response)
                conn.disconnect()

                runOnUiThread {
                    if (success) {
                        Toast.makeText(this, "OTP sent to $phone", Toast.LENGTH_SHORT).show()
                        inputOtp.visibility = View.VISIBLE
                    } else {
                        val json = try { JSONObject(message) } catch(_: Exception) { null }
                        val errorText = json?.optString("message") ?: "Failed to send OTP"
                        Toast.makeText(this, errorText, Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    val help = if (!isEmulator()) getString(R.string.adb_tip) else ""
                    Toast.makeText(this, getString(R.string.network_error_format, (e.message ?: "Unknown") + help), Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }
}
