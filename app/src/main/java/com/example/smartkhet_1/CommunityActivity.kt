package com.example.smartkhet_1

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class CommunityActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: PostAdapter
    private lateinit var postList: ArrayList<Post>

    private lateinit var editPost: EditText
    private lateinit var btnPost: Button
    private lateinit var btnConsult: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_community)

        // Initialize Firestore
        db = FirebaseFirestore.getInstance()

        // Link UI elements
        recyclerView = findViewById(R.id.recyclerView)
        editPost = findViewById(R.id.editPost)
        btnPost = findViewById(R.id.btnPost)
        btnConsult = findViewById(R.id.btn_consult)

        // Setup RecyclerView
        postList = ArrayList()
        adapter = PostAdapter(postList)

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Load posts from Firestore
        loadPosts()

        // Post button click
        // Open the new Experts Page
        btnConsult.setOnClickListener {
            val intent = Intent(this, ExpertsActivity::class.java)
            startActivity(intent)
        }

        btnPost.setOnClickListener {
            val text = editPost.text.toString().trim()

            if (text.isNotEmpty()) {
                postToFirestore(text)
                editPost.text.clear()
            } else {
                Toast.makeText(this, "Please write something", Toast.LENGTH_SHORT).show()
            }
        }

        // --- SETUP NAVIGATION FOR COMMUNITY PAGE ---
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)

        // Highlight the Community icon because we are here
        bottomNav.selectedItemId = R.id.nav_community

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
                R.id.nav_community -> true // Already here, do nothing
                else -> false
            }
        }
    }

    // Upload post to Firestore
    private fun postToFirestore(text: String) {
        val post = hashMapOf(
            "text" to text,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("posts")
            .add(post)
            .addOnSuccessListener {
                Toast.makeText(this, "Posted successfully", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to post", Toast.LENGTH_SHORT).show()
            }
    }

    // Fetch posts in real-time
    private fun loadPosts() {
        db.collection("posts")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->

                if (error != null) {
                    Toast.makeText(this, "Error loading posts", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    postList.clear()

                    for (doc in snapshots.documents) {
                        val text = doc.getString("text") ?: ""
                        val timestamp = doc.getLong("timestamp") ?: 0

                        postList.add(Post(text, timestamp))
                    }

                    adapter.notifyDataSetChanged()
                }
            }
    }
}