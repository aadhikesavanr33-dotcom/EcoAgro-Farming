package com.example.smartkhet_1

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class CropData(val n: String, val l: String, val stat: String, val stg: String, val d: Int, val tot: Int)

class CropsActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private var moisture: Int = 0
    private var list = mutableListOf<CropData>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_crops)

        container = findViewById(R.id.crop_list_container)

        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        moisture = prefs.getInt("live_moisture", 0)

        findViewById<View>(R.id.backBtn).setOnClickListener { finish() }

        findViewById<FloatingActionButton>(R.id.fab_add_crop).setOnClickListener {
            showPopup()
        }

        findViewById<View>(R.id.sync_retry_btn).setOnClickListener {
            saveToServer()
            loadFromServer()
        }

        // 0. Auto-increment days based on time passed
        autoIncrementDays()

        // 1. Load locally first
        loadLocal()
        refreshList()

        // 2. Load from server
        loadFromServer()

        if (intent.getBooleanExtra("SHOW_ADD_POPUP", false)) {
            showPopup()
        }

        val nav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        nav.selectedItemId = R.id.nav_crops

        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    val intent = Intent(this, MainActivity::class.java)
                    startActivity(intent)
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.nav_crops -> true
                R.id.nav_sensors -> {
                    val intent = Intent(this, SensorsActivity::class.java)
                    startActivity(intent)
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.nav_community -> {
                    val intent = Intent(this, CommunityActivity::class.java)
                    startActivity(intent)
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.nav_profile -> {
                    val intent = Intent(this, ProfileActivity::class.java)
                    startActivity(intent)
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    true
                }
                else -> false
            }
        }
    }

    private fun autoIncrementDays() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)

        // Calculate current day using Epoch time (milliseconds since 1970 divided by milliseconds in a day)
        val today = (System.currentTimeMillis() / (1000 * 60 * 60 * 24))
        val lastDay = prefs.getLong("last_opened_day", today)

        if (today > lastDay) {
            val diff = (today - lastDay).toInt()
            val str = prefs.getString("saved_crops", null)

            if (str != null) {
                try {
                    val arr = JSONArray(str)
                    val newArr = JSONArray()

                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        var currentD = obj.optInt("currentDay", obj.optInt("d", 1))
                        val totalD = obj.optInt("totalDays", obj.optInt("tot", 90))

                        // Add the passed days, but cap it so it doesn't go past the total harvest days
                        currentD += diff
                        if (currentD > totalD) currentD = totalD

                        obj.put("currentDay", currentD)
                        newArr.put(obj)
                    }
                    prefs.edit().putString("saved_crops", newArr.toString()).apply()
                } catch (_: Exception) {}
            }
            // Update the memory so we don't double-count tomorrow
            prefs.edit().putLong("last_opened_day", today).apply()

        } else if (!prefs.contains("last_opened_day")) {
            // First time opening the app, set the baseline day
            prefs.edit().putLong("last_opened_day", today).apply()
        }
    }

    private fun showPopup() {
        val popup = AlertDialog.Builder(this)
        popup.setTitle("Add New Crop")

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 40, 50, 10)

        val nameInput = EditText(this)
        nameInput.hint = "Crop Name"
        layout.addView(nameInput)

        val locInput = EditText(this)
        locInput.hint = "Location"
        layout.addView(locInput)

        val curDayInput = EditText(this)
        curDayInput.hint = "Current Day (e.g., 14)"
        curDayInput.inputType = InputType.TYPE_CLASS_NUMBER
        layout.addView(curDayInput)

        val totDayInput = EditText(this)
        totDayInput.hint = "Total Days to Harvest (e.g., 90)"
        totDayInput.inputType = InputType.TYPE_CLASS_NUMBER
        layout.addView(totDayInput)

        val label = TextView(this)
        label.text = "Select Growth Stage:"
        label.setPadding(0, 20, 0, 5)
        layout.addView(label)

        val spinner = Spinner(this)
        val stages = arrayOf("Seeding", "Vegetative", "Flowering", "Fruiting", "Harvesting")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, stages)
        spinner.adapter = adapter
        layout.addView(spinner)

        popup.setView(layout)

        popup.setPositiveButton("Add") { dialog, _ ->
            val n = nameInput.text.toString().trim()
            val l = locInput.text.toString().trim()
            val s = spinner.selectedItem.toString()
            val cStr = curDayInput.text.toString().trim()
            val tStr = totDayInput.text.toString().trim()

            if (n.isNotEmpty() && tStr.isNotEmpty()) {
                val d = if (cStr.isNotEmpty()) cStr.toInt() else 1
                val tot = tStr.toInt()
                add(n, l, "Healthy", s, d, tot)
                Toast.makeText(this, "Crop Added!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Name and Total Days required", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }

        popup.setNegativeButton("Cancel") { dialog, _ -> dialog.cancel() }
        popup.show()
    }

    private fun add(n: String, l: String, stat: String, stg: String, d: Int, tot: Int) {
        val c = CropData(n, l, stat, stg, d, tot)
        list.add(0, c)
        saveLocal()
        saveToServer()
        refreshList()
    }

    private fun refreshList() {
        container.removeAllViews()
        for (item in list) {
            render(item)
        }
    }

    private fun render(c: CropData) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_crop_card, container, false)

        row.findViewById<TextView>(R.id.crop_name).text = c.n
        row.findViewById<TextView>(R.id.crop_location).text = c.l
        row.findViewById<TextView>(R.id.crop_status).text = c.stat
        row.findViewById<TextView>(R.id.crop_growth_stage).text = getString(R.string.stage_format, c.stg)

        val moistureTxt = row.findViewById<TextView>(R.id.crop_live_moisture)
        if (moisture == 0) {
            moistureTxt.setText(R.string.soil_moisture_waiting)
            moistureTxt.setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        } else {
            moistureTxt.text = getString(R.string.soil_moisture_value, moisture)
        }

        val prog = if (c.tot > 0) (c.d.toFloat() / c.tot.toFloat() * 100).toInt() else 0
        row.findViewById<ProgressBar>(R.id.crop_progress).progress = prog
        row.findViewById<TextView>(R.id.crop_stage_text).text = getString(R.string.day_progress_format, c.d, c.tot)

        if (c.stat == "Needs Water" || (moisture in 1..29)) {
            val orange = resources.getColor(android.R.color.holo_orange_dark, theme)
            row.findViewById<TextView>(R.id.crop_status).let {
                it.setTextColor(orange)
                it.setText(R.string.water_needs_attention)
            }
            moistureTxt.setTextColor(orange)
        }

        row.setOnLongClickListener {
            val confirm = AlertDialog.Builder(this)
            confirm.setTitle("Delete Crop")
            confirm.setMessage("Remove ${c.n} from active crops?")
            confirm.setPositiveButton("Yes") { _, _ ->
                list.remove(c)
                saveLocal()
                saveToServer()
                refreshList()
                Toast.makeText(this, "Crop Removed", Toast.LENGTH_SHORT).show()
            }
            confirm.setNegativeButton("No", null)
            confirm.show()
            true
        }

        container.addView(row)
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

    private fun saveLocal() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val arr = JSONArray()

        for (c in list) {
            val obj = JSONObject()
            obj.put("cropName", c.n)
            obj.put("location", c.l)
            obj.put("status", c.stat)
            obj.put("stage", c.stg)
            obj.put("currentDay", c.d)
            obj.put("totalDays", c.tot)
            arr.put(obj)
        }

        prefs.edit().putString("saved_crops", arr.toString()).apply()
    }

    private fun saveToServer() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val phone = prefs.getString("farmer_phone", null)
        val farmerName = prefs.getString("farmer_name", "Farmer")
        
        val syncIcon = findViewById<View>(R.id.sync_status_icon)
        
        if (phone.isNullOrBlank()) {
            Log.e("CropsSync", "No farmer_phone found, cannot sync to server.")
            runOnUiThread {
                Toast.makeText(this, "Session issue: Please Logout and Login again to enable sync.", Toast.LENGTH_LONG).show()
            }
            return
        }
        
        runOnUiThread { syncIcon.visibility = View.VISIBLE }
        
        Thread {
            try {
                val url = URL("${apiBase()}/api/crops")
                Log.d("CropsSync", "CRITICAL: Saving to URL: $url")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 10000 // Increased timeout
                conn.readTimeout = 10000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("Accept", "application/json")
                conn.doOutput = true

                val payload = JSONObject()
                payload.put("phone", phone)
                payload.put("farmerName", farmerName)
                
                val cropsArr = JSONArray()
                for (c in list) {
                    val obj = JSONObject()
                    obj.put("cropName", c.n)
                    obj.put("location", c.l)
                    obj.put("status", c.stat)
                    obj.put("stage", c.stg)
                    obj.put("currentDay", c.d)
                    obj.put("totalDays", c.tot)
                    cropsArr.put(obj)
                }
                payload.put("crops", cropsArr)

                Log.d("CropsSync", "Sending payload: ${payload.toString()}")

                val out = BufferedWriter(OutputStreamWriter(conn.outputStream, "UTF-8"))
                out.write(payload.toString())
                out.flush()
                out.close()
                
                val code = conn.responseCode
                Log.d("CropsSync", "Response Code: $code")
                
                val responseMsg = if (code in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "No error details"
                }
                Log.d("CropsSync", "Server Response: $responseMsg")
                
                conn.disconnect()
                
                runOnUiThread {
                    syncIcon.visibility = View.GONE
                    if (code in 200..299) {
                        Toast.makeText(this, R.string.crops_synced_msg, Toast.LENGTH_SHORT).show()
                    } else {
                        val errorDetail = if (code == 404) "Endpoint not found on server (404). Check if server is running the latest code." else "Failed ($code)"
                        Toast.makeText(this, errorDetail, Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    syncIcon.visibility = View.GONE
                    Toast.makeText(this, getString(R.string.sync_error_msg, e.message ?: "Unknown"), Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun loadLocal() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val str = prefs.getString("saved_crops", null)
        list.clear()

        if (str != null) {
            try {
                val arr = JSONArray(str)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    // Support both old short keys and new descriptive keys for transition
                    val name = if (obj.has("cropName")) obj.getString("cropName") else obj.optString("n", "")
                    val loc = if (obj.has("location")) obj.getString("location") else obj.optString("l", "")
                    val stat = if (obj.has("status")) obj.getString("status") else obj.optString("stat", "Healthy")
                    val stg = if (obj.has("stage")) obj.getString("stage") else obj.optString("stg", "")
                    val day = if (obj.has("currentDay")) obj.getInt("currentDay") else obj.optInt("d", 1)
                    val tot = if (obj.has("totalDays")) obj.getInt("totalDays") else obj.optInt("tot", 90)
                    
                    list.add(CropData(name, loc, stat, stg, day, tot))
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun loadFromServer() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val phone = prefs.getString("farmer_phone", null) ?: return

        Thread {
            try {
                val url = URL("${apiBase()}/api/crops/$phone")
                Log.d("CropsSync", "Loading crops from: $url")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                
                val code = conn.responseCode
                if (code == 200) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream))
                    val resp = reader.readText()
                    reader.close()

                    val json = JSONObject(resp)
                    val cropsArr = json.getJSONArray("crops")
                    val newList = mutableListOf<CropData>()
                    for (i in 0 until cropsArr.length()) {
                        val obj = cropsArr.getJSONObject(i)
                        // Handle descriptive keys from server
                        val name = obj.optString("cropName", obj.optString("n", ""))
                        val loc = obj.optString("location", obj.optString("l", ""))
                        val stat = obj.optString("status", obj.optString("stat", "Healthy"))
                        val stg = obj.optString("stage", obj.optString("stg", ""))
                        val day = obj.optInt("currentDay", obj.optInt("d", 1))
                        val tot = obj.optInt("totalDays", obj.optInt("tot", 90))
                        
                        newList.add(CropData(name, loc, stat, stg, day, tot))
                    }

                    runOnUiThread {
                        list.clear()
                        list.addAll(newList)
                        saveLocal()
                        refreshList()
                    }
                } else if (code != 404) {
                    runOnUiThread {
                        Toast.makeText(this, getString(R.string.failed_load_crops_msg, code), Toast.LENGTH_SHORT).show()
                    }
                }
                conn.disconnect()
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this, getString(R.string.load_error_msg, e.message ?: "Unknown"), Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }
}