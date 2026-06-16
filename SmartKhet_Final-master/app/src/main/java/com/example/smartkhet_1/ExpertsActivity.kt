package com.example.smartkhet_1

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class ExpertsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_experts)

        // 1. Back Button
        findViewById<ImageView>(R.id.backBtn).setOnClickListener {
            finish() // Goes back to previous screen
        }

        // 2. Call Expert 1 Logic (Opens Dialer)
        findViewById<ImageView>(R.id.call_expert_1).setOnClickListener {
            val callIntent = Intent(Intent.ACTION_DIAL)
            callIntent.data = Uri.parse("tel:+919876543210") // Dummy number
            startActivity(callIntent)
        }

        // 3. Call Expert 2 Logic
        findViewById<ImageView>(R.id.call_expert_2).setOnClickListener {
            val callIntent = Intent(Intent.ACTION_DIAL)
            callIntent.data = Uri.parse("tel:+919988776655")
            startActivity(callIntent)
        }

        // 4. Setup Navigation Loop
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)

        // We leave nothing selected here because it's a sub-page, but the buttons still work
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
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
}