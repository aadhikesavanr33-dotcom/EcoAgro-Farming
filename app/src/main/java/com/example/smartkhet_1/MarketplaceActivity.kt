package com.example.smartkhet_1

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import org.json.JSONArray
import org.json.JSONObject

data class MarketItem(val t: String, val p: String, val s: String, val l: String, val ph: String, val c: String)

class MarketplaceActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private var list = mutableListOf<MarketItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_marketplace)

        container = findViewById(R.id.market_list_container)

        findViewById<View>(R.id.backBtn).setOnClickListener { finish() }

        findViewById<FloatingActionButton>(R.id.fab_add_product).setOnClickListener {
            showPopup()
        }

        load()

        if (list.isEmpty()) {
            add("Tomatoes", "₹30/kg", "Ramesh", "Vellore", "9876543210", "Crops")
            add("Tractor Rental", "₹500/hr", "Suresh", "Katpadi", "9123456780", "Equipment")
            add("Hybrid Wheat Seeds", "₹800/bag", "Kisan Store", "Vellore", "9988776655", "Seeds")
        } else {
            renderAll(list)
        }

        findViewById<TextView>(R.id.filter_all).setOnClickListener { renderAll(list) }
        findViewById<TextView>(R.id.filter_crops).setOnClickListener { filter("Crops") }
        findViewById<TextView>(R.id.filter_equip).setOnClickListener { filter("Equipment") }
        findViewById<TextView>(R.id.filter_seeds).setOnClickListener { filter("Seeds") }

        val nav = findViewById<BottomNavigationView>(R.id.bottom_nav)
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

    private fun filter(cat: String) {
        val filtered = list.filter { it.c == cat }
        renderAll(filtered)
    }

    private fun renderAll(items: List<MarketItem>) {
        container.removeAllViews()
        for (i in items) {
            render(i)
        }
    }

    private fun showPopup() {
        val popup = AlertDialog.Builder(this)
        popup.setTitle("Sell an Item")

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(50, 40, 50, 10)

        val title = EditText(this)
        title.hint = "Item Name (e.g., Onions)"
        layout.addView(title)

        val price = EditText(this)
        price.hint = "Price (e.g., ₹25/kg)"
        layout.addView(price)

        val seller = EditText(this)
        seller.hint = "Your Name"
        layout.addView(seller)

        val loc = EditText(this)
        loc.hint = "Location"
        layout.addView(loc)

        val phone = EditText(this)
        phone.hint = "Phone Number"
        layout.addView(phone)

        val spinner = Spinner(this)
        val cats = arrayOf("Crops", "Equipment", "Seeds")
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, cats)
        layout.addView(spinner)

        popup.setView(layout)

        popup.setPositiveButton("Post") { dialog, _ ->
            val t = title.text.toString().trim()
            val p = price.text.toString().trim()
            val s = seller.text.toString().trim()
            val l = loc.text.toString().trim()
            val ph = phone.text.toString().trim()
            val c = spinner.selectedItem.toString()

            if (t.isNotEmpty() && ph.isNotEmpty()) {
                add(t, p, s, l, ph, c)
                Toast.makeText(this, "Item Posted!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Title and Phone are required", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }

        popup.setNegativeButton("Cancel") { dialog, _ -> dialog.cancel() }
        popup.show()
    }

    private fun add(t: String, p: String, s: String, l: String, ph: String, c: String) {
        val item = MarketItem(t, p, s, l, ph, c)
        list.add(0, item)
        save()
        renderAll(list)
    }

    private fun render(i: MarketItem) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_market_card, container, false)

        row.findViewById<TextView>(R.id.item_title).text = i.t
        row.findViewById<TextView>(R.id.item_price).text = i.p
        row.findViewById<TextView>(R.id.item_seller).text = "Seller: ${i.s} • ${i.l}"

        row.findViewById<View>(R.id.btn_call).setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${i.ph}"))
            startActivity(intent)
        }

        row.setOnLongClickListener {
            val confirm = AlertDialog.Builder(this)
            confirm.setTitle("Delete Post")
            confirm.setMessage("Remove ${i.t}?")
            confirm.setPositiveButton("Yes") { _, _ ->
                list.remove(i)
                save()
                renderAll(list)
                Toast.makeText(this, "Post Removed", Toast.LENGTH_SHORT).show()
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

        for (i in list) {
            val obj = JSONObject()
            obj.put("t", i.t)
            obj.put("p", i.p)
            obj.put("s", i.s)
            obj.put("l", i.l)
            obj.put("ph", i.ph)
            obj.put("c", i.c)
            arr.put(obj)
        }

        prefs.edit().putString("saved_market", arr.toString()).apply()
    }

    private fun load() {
        val prefs = getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
        val str = prefs.getString("saved_market", null)
        list.clear()

        if (str != null) {
            try {
                val arr = JSONArray(str)
                for (j in 0 until arr.length()) {
                    val obj = arr.getJSONObject(j)
                    list.add(
                        MarketItem(
                            obj.getString("t"),
                            obj.getString("p"),
                            obj.getString("s"),
                            obj.getString("l"),
                            obj.getString("ph"),
                            obj.getString("c")
                        )
                    )
                }
            } catch (e: Exception) {}
        }
    }
}