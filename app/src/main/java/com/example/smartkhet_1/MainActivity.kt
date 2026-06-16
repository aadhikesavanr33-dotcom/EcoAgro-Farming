package com.example.smartkhet_1

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import org.json.JSONArray

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<TextView>(R.id.weather_temp_text).text = "31°C"
        findViewById<TextView>(R.id.weather_desc_text).text = "Partly cloudy • 40% rain"

        findViewById<TextView>(R.id.sustainabilityDetailsBtn).setOnClickListener {
            startActivity(Intent(this, CropsActivity::class.java))
        }

        findViewById<TextView>(R.id.viewAllBtn).setOnClickListener {
            startActivity(Intent(this, AllActionsActivity::class.java))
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
            startActivity(Intent(this, ExpertsActivity::class.java))
        }

        findViewById<View>(R.id.btn_marketplace).setOnClickListener {
            startActivity(Intent(this, MarketplaceActivity::class.java))
        }

        setupNavigation()
    }

    private fun setupNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        bottomNav.selectedItemId = R.id.nav_home

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_crops -> {
                    startActivity(Intent(this, CropsActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.nav_sensors -> {
                    startActivity(Intent(this, SensorsActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.nav_community -> {
                    startActivity(Intent(this, CommunityActivity::class.java))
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
            } catch (e: Exception) {}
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
            t1.text = "All Caught Up!"
            d1.text = "No pending actions right now."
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

        findViewById<TextView>(R.id.soil_moisture_text).text = "$m%"
        findViewById<TextView>(R.id.temp_text_home).text = "${t}°C"
        findViewById<TextView>(R.id.ph_text_home).text = ph.toString()

        val badge = findViewById<TextView>(R.id.farm_health_badge)

        if (m == 0) {
            badge.text = "● Waiting..."
            badge.setTextColor(Color.parseColor("#9e9e9e"))
        } else {
            var bad = 0
            if (m !in 40..70) bad++
            if (t > 35f || t < 20f) bad++
            if (ph < 6.0f || ph > 7.5f) bad++

            if (bad == 0) {
                badge.text = "● Good"
                badge.setTextColor(resources.getColor(android.R.color.holo_green_dark, theme))
            } else if (bad == 1) {
                badge.text = "● Fair"
                badge.setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
            } else {
                badge.text = "● Critical"
                badge.setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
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
            waterText.text = "Waiting..."
            scoreText.setTextColor(Color.parseColor("#9e9e9e"))
            waterText.setTextColor(Color.parseColor("#9e9e9e"))
        } else {
            var score = 0
            var water = ""

            if (moisture in 40..70) {
                score = 88
                water = "Excellent"
                scoreText.setTextColor(resources.getColor(android.R.color.holo_green_dark, theme))
                waterText.setTextColor(resources.getColor(android.R.color.holo_green_dark, theme))
            } else if (moisture > 70) {
                score = 55
                water = "Wasting Water"
                scoreText.setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
                waterText.setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
            } else {
                score = 72
                water = "Needs Attention"
                scoreText.setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
                waterText.setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
            }

            scoreText.text = score.toString()
            scoreProg.progress = score
            waterText.text = water
        }
    }
}