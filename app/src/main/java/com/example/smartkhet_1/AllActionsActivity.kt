package com.example.smartkhet_1

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ActionData(val t: String, val d: String, val tm: String)

class AllActionsActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private var list = mutableListOf<ActionData>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_actions)

        container = findViewById(R.id.action_list_container)

        findViewById<View>(R.id.backBtn).setOnClickListener { finish() }

        findViewById<View>(R.id.fab_add_action).setOnClickListener {
            showPopup()
        }

        load()

        for (a in list) {
            render(a)
        }
    }

    private fun showPopup() {
        val popup = AlertDialog.Builder(this)
        popup.setTitle("Create New Action")

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 40, 50, 10)

        val title = EditText(this)
        title.hint = "Task Name"
        layout.addView(title)

        val desc = EditText(this)
        desc.hint = "Details"
        layout.addView(desc)

        popup.setView(layout)

        popup.setPositiveButton("Add") { dialog, _ ->
            val t = title.text.toString().trim()
            val d = desc.text.toString().trim()

            if (t.isNotEmpty()) {
                val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                add(t, d, "Today, $time")
                Toast.makeText(this, "Task Added!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }

        popup.setNegativeButton("Cancel") { dialog, _ -> dialog.cancel() }
        popup.show()
    }

    private fun add(t: String, d: String, tm: String) {
        val a = ActionData(t, d, tm)
        list.add(a)
        save()
        render(a)
    }

    private fun render(a: ActionData) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_action_row, container, false)

        row.findViewById<TextView>(R.id.action_title).text = a.t
        row.findViewById<TextView>(R.id.action_desc).text = a.d
        row.findViewById<TextView>(R.id.action_time).text = a.tm

        val cb = row.findViewById<CheckBox>(R.id.action_checkbox)

        cb.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                container.removeView(row)
                list.remove(a)
                save()
                Toast.makeText(this, "Action Completed!", Toast.LENGTH_SHORT).show()
            }
        }

        container.addView(row, 0)
    }

    private fun save() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val arr = JSONArray()

        for (a in list) {
            val obj = JSONObject()
            obj.put("t", a.t)
            obj.put("d", a.d)
            obj.put("tm", a.tm)
            arr.put(obj)
        }

        prefs.edit().putString("saved_actions", arr.toString()).apply()
    }

    private fun load() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val str = prefs.getString("saved_actions", null)
        list.clear()

        if (str != null) {
            try {
                val arr = JSONArray(str)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        ActionData(
                            obj.getString("t"),
                            obj.getString("d"),
                            obj.getString("tm")
                        )
                    )
                }
            } catch (e: Exception) {}
        }
    }
}