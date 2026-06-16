package com.example.smartkhet_1

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class SensorsActivity : AppCompatActivity() {

    private lateinit var progM: ProgressBar
    private lateinit var txtM: TextView
    private lateinit var txtT: TextView
    private lateinit var txtPh: TextView
    private lateinit var progN: ProgressBar
    private lateinit var progP: ProgressBar
    private lateinit var progK: ProgressBar

    private lateinit var statM: TextView
    private lateinit var statT: TextView
    private lateinit var statPh: TextView
    private lateinit var statN: TextView
    private lateinit var statP: TextView
    private lateinit var statK: TextView

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var runner: Runnable

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sensors)

        progM = findViewById(R.id.moisture_progress)
        txtM = findViewById(R.id.moisture_text)
        txtT = findViewById(R.id.temp_text)
        txtPh = findViewById(R.id.ph_text)
        progN = findViewById(R.id.progress_n)
        progP = findViewById(R.id.progress_p)
        progK = findViewById(R.id.progress_k)

        statM = findViewById(R.id.stat_moist)
        statT = findViewById(R.id.stat_temp)
        statPh = findViewById(R.id.stat_ph)
        statN = findViewById(R.id.stat_n)
        statP = findViewById(R.id.stat_p)
        statK = findViewById(R.id.stat_k)

        val nav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        nav.selectedItemId = R.id.nav_sensors

        nav.setOnItemSelectedListener { item ->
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
                R.id.nav_sensors -> true
                R.id.nav_community -> {
                    startActivity(Intent(this, CommunityActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                else -> false
            }
        }

        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager
        val adapter = manager.adapter

        if (adapter != null) {
            BluetoothManager.connect(this, adapter)
        }

        startLoop()
    }

    private fun startLoop() {
        runner = Runnable {
            val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
            val m = prefs.getInt("live_moisture", 0)
            val t = prefs.getFloat("live_temp", 0.0f)
            val ph = prefs.getFloat("live_ph", 0.0f)
            val n = prefs.getInt("live_n", 0)
            val p = prefs.getInt("live_p", 0)
            val k = prefs.getInt("live_k", 0)

            if (BluetoothManager.isConnected) {
                progM.progress = m
                txtM.text = "$m%"
                txtT.text = "$t°C"
                txtPh.text = ph.toString()
                progN.progress = n
                progP.progress = p
                progK.progress = k

                check(statM, m.toFloat(), 30f, 70f)
                check(statT, t, 20f, 35f)
                check(statPh, ph, 6.0f, 7.5f)
                check(statN, n.toFloat(), 30f, 80f)
                check(statP, p.toFloat(), 30f, 80f)
                check(statK, k.toFloat(), 30f, 80f)
            } else {
                statM.text = BluetoothManager.status
                statT.text = BluetoothManager.status
                statPh.text = BluetoothManager.status
                statN.text = BluetoothManager.status
                statP.text = BluetoothManager.status
                statK.text = BluetoothManager.status

                statM.setTextColor(Color.parseColor("#9e9e9e"))
                statT.setTextColor(Color.parseColor("#9e9e9e"))
                statPh.setTextColor(Color.parseColor("#9e9e9e"))
                statN.setTextColor(Color.parseColor("#9e9e9e"))
                statP.setTextColor(Color.parseColor("#9e9e9e"))
                statK.setTextColor(Color.parseColor("#9e9e9e"))
            }

            handler.postDelayed(runner, 500)
        }
        handler.post(runner)
    }

    private fun check(view: TextView, value: Float, low: Float, high: Float) {
        if (value < low) {
            view.text = "Low"
            view.setTextColor(Color.RED)
        } else if (value > high) {
            view.text = "High"
            view.setTextColor(Color.RED)
        } else {
            view.text = "Okay"
            view.setTextColor(Color.parseColor("#4caf50"))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(runner)
    }
}