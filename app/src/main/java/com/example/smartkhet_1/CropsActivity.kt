package com.example.smartkhet_1

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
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

        // 1. Check and automatically increment days before loading!
        autoIncrementDays()

        // 2. Load the updated data
        load()

        for (c in list) {
            render(c)
        }

        if (intent.getBooleanExtra("SHOW_ADD_POPUP", false)) {
            showPopup()
        }

        val nav = findViewById<BottomNavigationView>(R.id.bottom_nav)
        nav.selectedItemId = R.id.nav_crops

        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.nav_crops -> true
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

    private fun autoIncrementDays() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)

        // Calculate current day using Epoch time (milliseconds since 1970 divided by milliseconds in a day)
        val today = (System.currentTimeMillis() / (1000 * 60 * 60 * 24)).toLong()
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
                        var currentD = obj.getInt("d")
                        val totalD = obj.getInt("tot")

                        // Add the passed days, but cap it so it doesn't go past the total harvest days
                        currentD += diff
                        if (currentD > totalD) currentD = totalD

                        obj.put("d", currentD)
                        newArr.put(obj)
                    }
                    prefs.edit().putString("saved_crops", newArr.toString()).apply()
                } catch (e: Exception) {}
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

        val name = EditText(this)
        name.hint = "Crop Name"
        layout.addView(name)

        val loc = EditText(this)
        loc.hint = "Location"
        layout.addView(loc)

        val curDay = EditText(this)
        curDay.hint = "Current Day (e.g., 14)"
        curDay.inputType = InputType.TYPE_CLASS_NUMBER
        layout.addView(curDay)

        val totDay = EditText(this)
        totDay.hint = "Total Days to Harvest (e.g., 90)"
        totDay.inputType = InputType.TYPE_CLASS_NUMBER
        layout.addView(totDay)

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
            val n = name.text.toString().trim()
            val l = loc.text.toString().trim()
            val s = spinner.selectedItem.toString()
            val cStr = curDay.text.toString().trim()
            val tStr = totDay.text.toString().trim()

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
        save()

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
        row.findViewById<TextView>(R.id.crop_growth_stage).text = "Stage: ${c.stg}"

        if (moisture == 0) {
            row.findViewById<TextView>(R.id.crop_live_moisture).text = "Soil Moisture: Waiting..."
            row.findViewById<TextView>(R.id.crop_live_moisture).setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        } else {
            row.findViewById<TextView>(R.id.crop_live_moisture).text = "Soil Moisture: $moisture%"
        }

        val prog = if (c.tot > 0) (c.d.toFloat() / c.tot.toFloat() * 100).toInt() else 0
        row.findViewById<ProgressBar>(R.id.crop_progress).progress = prog
        row.findViewById<TextView>(R.id.crop_stage_text).text = "Day ${c.d} of ${c.tot}"

        if (c.stat == "Needs Water" || (moisture in 1..29)) {
            row.findViewById<TextView>(R.id.crop_status).setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
            row.findViewById<TextView>(R.id.crop_live_moisture).setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
            row.findViewById<TextView>(R.id.crop_status).text = "Needs Water"
        }

        row.setOnLongClickListener {
            val confirm = AlertDialog.Builder(this)
            confirm.setTitle("Delete Crop")
            confirm.setMessage("Remove ${c.n} from active crops?")
            confirm.setPositiveButton("Yes") { _, _ ->
                list.remove(c)
                save()
                container.removeAllViews()
                for (item in list) {
                    render(item)
                }
                Toast.makeText(this, "Crop Removed", Toast.LENGTH_SHORT).show()
            }
            confirm.setNegativeButton("No", null)
            confirm.show()
            true
        }

        container.addView(row)
    }

    private fun save() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val arr = JSONArray()

        for (c in list) {
            val obj = JSONObject()
            obj.put("n", c.n)
            obj.put("l", c.l)
            obj.put("stat", c.stat)
            obj.put("stg", c.stg)
            obj.put("d", c.d)
            obj.put("tot", c.tot)
            arr.put(obj)
        }

        prefs.edit().putString("saved_crops", arr.toString()).apply()
    }

    private fun load() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val str = prefs.getString("saved_crops", null)
        list.clear()

        if (str != null) {
            try {
                val arr = JSONArray(str)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        CropData(
                            obj.getString("n"),
                            obj.getString("l"),
                            obj.getString("stat"),
                            obj.getString("stg"),
                            obj.getInt("d"),
                            obj.getInt("tot")
                        )
                    )
                }
            } catch (e: Exception) {}
        }
    }
}