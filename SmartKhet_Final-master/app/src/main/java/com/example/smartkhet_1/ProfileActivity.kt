package com.example.smartkhet_1

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class ProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val name = prefs.getString("farmer_name", "Farmer")
        val phone = prefs.getString("farmer_phone", "Not Set") // Added to prefs in login/register later
        val location = prefs.getString("farmer_location", "Vellore, TamilNadu")

        findViewById<TextView>(R.id.profile_name).text = name
        findViewById<TextView>(R.id.profile_phone).text = phone
        findViewById<TextView>(R.id.current_location_text).text = location

        findViewById<android.view.View>(R.id.btn_change_location).setOnClickListener {
            showLocationDialog()
        }

        findViewById<android.view.View>(R.id.btn_logout).setOnClickListener {
            logout()
        }

        setupNavigation()
    }

    private fun setupNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        bottomNav.selectedItemId = R.id.nav_profile

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.nav_crops -> {
                    startActivity(Intent(this, CropsActivity::class.java))
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.nav_sensors -> {
                    startActivity(Intent(this, SensorsActivity::class.java))
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.nav_community -> {
                    startActivity(Intent(this, CommunityActivity::class.java))
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    finish()
                    true
                }
                R.id.nav_profile -> true
                else -> false
            }
        }
    }

    private fun showLocationDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_text, null)
        val editText = dialogView.findViewById<EditText>(R.id.dialog_input)
        
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        editText.setText(prefs.getString("farmer_location", "Vellore, TamilNadu"))

        AlertDialog.Builder(this)
            .setTitle("Change Location")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val newLocation = editText.text.toString().trim()
                if (newLocation.isNotEmpty()) {
                    prefs.edit().putString("farmer_location", newLocation).apply()
                    findViewById<TextView>(R.id.current_location_text).text = newLocation
                    Toast.makeText(this, R.string.location_updated_msg, Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun logout() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes") { _, _ ->
                val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
                prefs.edit().clear().apply()
                
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton("No", null)
            .show()
    }
}