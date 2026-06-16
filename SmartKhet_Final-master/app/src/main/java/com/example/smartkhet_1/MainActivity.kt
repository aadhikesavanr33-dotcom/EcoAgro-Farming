package com.example.smartkhet_1

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt
import com.google.android.material.bottomnavigation.BottomNavigationView
import org.json.JSONArray

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (isUsbDebuggingEnabled() && !isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        findViewById<TextView>(R.id.weather_temp_text).setText(R.string.weather_temp_default)
        findViewById<TextView>(R.id.weather_desc_text).setText(R.string.weather_desc_default)

        findViewById<TextView>(R.id.sustainabilityDetailsBtn).setOnClickListener {
            startActivity(Intent(this, CropsActivity::class.java))
        }

        findViewById<TextView>(R.id.viewAllBtn).setOnClickListener {
            // startActivity(Intent(this, AllActionsActivity::class.java))
            Toast.makeText(this, "Action history coming soon!", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btn_add_crop).setOnClickListener {
            val intent = Intent(this, CropsActivity::class.java)
            intent.putExtra("SHOW_ADD_POPUP", true)
            startActivity(intent)
        }

        findViewById<View>(R.id.btn_view_sensors).setOnClickListener {
            startActivity(Intent(this, SensorsActivity::class.java))
        }

        findViewById<View>(R.id.btn_ask_expert).setOnClickListener {
            // startActivity(Intent(this, ExpertsActivity::class.java))
            Toast.makeText(this, "Experts feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btn_marketplace).setOnClickListener {
            // startActivity(Intent(this, MarketplaceActivity::class.java))
            Toast.makeText(this, "Marketplace feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        setupNavigation()
    }

    private fun isUsbDebuggingEnabled(): Boolean {
        return try {
            Settings.Global.getInt(contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        } catch (_: Exception) {
            false
        }
    }

    private fun isLoggedIn(): Boolean {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        return prefs.getBoolean("is_logged_in", false)
    }

    private fun setupNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        bottomNav.selectedItemId = R.id.nav_home

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_crops -> {
                    val intent = Intent(this, CropsActivity::class.java)
                    startActivity(intent)
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    true
                }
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

    override fun onResume() {
        super.onResume()
        findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId = R.id.nav_home
        updateSustainabilityFromSensors()
        updateFarmHealthFromSensors()
        updateActionsFromMemory()
        updateGreeting()
        updateWeather()
    }

    private fun updateWeather() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val location = prefs.getString("farmer_location", "Vellore, TamilNadu") ?: "Vellore"

        WeatherManager.fetchWeather(location, object : WeatherManager.WeatherCallback {
            override fun onSuccess(temp: String, desc: String) {
                findViewById<TextView>(R.id.weather_temp_text).text = temp
                findViewById<TextView>(R.id.weather_desc_text).text = desc
            }

            override fun onError(error: String) {
                Log.e("WeatherError", error)
                runOnUiThread {
                    Toast.makeText(this@MainActivity, getString(R.string.weather_error_msg, error), Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    private fun updateGreeting() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val name = prefs.getString("farmer_name", null)
        val phone = prefs.getString("farmer_phone", null)
        val location = prefs.getString("farmer_location", "Vellore, TamilNadu")
        
        if (phone.isNullOrBlank()) {
            Toast.makeText(this, R.string.session_issue_msg, Toast.LENGTH_LONG).show()
        }
        
        val greetingTxt = findViewById<TextView>(R.id.greeting_text)
        greetingTxt.text = if (name.isNullOrBlank()) getString(R.string.greeting_farmer) else getString(R.string.greeting_name, name)
        
        findViewById<TextView>(R.id.location_text_header).text = location
    }

    private fun updateActionsFromMemory() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val str = prefs.getString("saved_actions", null)
        val list = mutableListOf<Array<String>>()

        if (str != null) {
            try {
                val arr = JSONArray(str)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(arrayOf(obj.getString("t"), obj.getString("d"), obj.getString("tm")))
                }
            } catch (_: Exception) {}
        }

        val t1 = findViewById<TextView>(R.id.act1_title)
        val d1 = findViewById<TextView>(R.id.act1_desc)
        val tm1 = findViewById<TextView>(R.id.act1_time)

        val t2 = findViewById<TextView>(R.id.act2_title)
        val d2 = findViewById<TextView>(R.id.act2_desc)
        val tm2 = findViewById<TextView>(R.id.act2_time)

        val row1 = (t1.parent as View).parent as View
        val row2 = (t2.parent as View).parent as View

        if (list.isEmpty()) {
            row1.visibility = View.VISIBLE
            t1.setText(R.string.all_caught_up)
            d1.setText(R.string.no_pending_actions)
            tm1.text = ""

            row2.visibility = View.GONE
        } else if (list.size == 1) {
            row1.visibility = View.VISIBLE
            t1.text = list[0][0]
            d1.text = list[0][1]
            tm1.text = list[0][2]

            row2.visibility = View.GONE
        } else {
            row1.visibility = View.VISIBLE
            t1.text = list[0][0]
            d1.text = list[0][1]
            tm1.text = list[0][2]

            row2.visibility = View.VISIBLE
            t2.text = list[1][0]
            d2.text = list[1][1]
            tm2.text = list[1][2]
        }
    }

    private fun updateFarmHealthFromSensors() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val m = prefs.getInt("live_moisture", 0)
        val t = prefs.getFloat("live_temp", 0.0f)
        val ph = prefs.getFloat("live_ph", 0.0f)

        findViewById<TextView>(R.id.soil_moisture_text).text = getString(R.string.soil_moisture_format, m)
        findViewById<TextView>(R.id.temp_text_home).text = getString(R.string.temp_format, t)
        findViewById<TextView>(R.id.ph_text_home).text = ph.toString()

        val badge = findViewById<TextView>(R.id.farm_health_badge)

        if (m == 0) {
            badge.setText(R.string.status_waiting)
            badge.setTextColor("#9e9e9e".toColorInt())
        } else {
            val bad = when {
                m !in 40..70 -> 1
                t !in 20f..35f -> 1
                ph !in 6.0f..7.5f -> 1
                else -> 0
            }

            when (bad) {
                0 -> {
                    badge.setText(R.string.status_good)
                    badge.setTextColor(resources.getColor(android.R.color.holo_green_dark, theme))
                }
                1 -> {
                    badge.setText(R.string.status_fair)
                    badge.setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
                }
                else -> {
                    badge.setText(R.string.status_critical)
                    badge.setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
                }
            }
        }
    }

    private fun updateSustainabilityFromSensors() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val moisture = prefs.getInt("live_moisture", 0)

        val scoreText = findViewById<TextView>(R.id.score_text)
        val scoreProg = findViewById<ProgressBar>(R.id.score_progress)
        val waterText = findViewById<TextView>(R.id.water_efficiency_text)

        if (moisture == 0) {
            scoreText.text = "0"
            scoreProg.progress = 0
            waterText.setText(R.string.score_waiting)
            scoreText.setTextColor("#9e9e9e".toColorInt())
            waterText.setTextColor("#9e9e9e".toColorInt())
        } else {
            var score = 0
            var waterResId = 0

            if (moisture in 40..70) {
                score = 88
                waterResId = R.string.water_excellent
                scoreText.setTextColor(resources.getColor(android.R.color.holo_green_dark, theme))
                waterText.setTextColor(resources.getColor(android.R.color.holo_green_dark, theme))
            } else if (moisture > 70) {
                score = 55
                waterResId = R.string.water_wasting
                scoreText.setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
                waterText.setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
            } else {
                score = 72
                waterResId = R.string.water_needs_attention
                scoreText.setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
                waterText.setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
            }

            scoreText.text = score.toString()
            scoreProg.progress = score
            waterText.setText(waterResId)
        }
    }
}

