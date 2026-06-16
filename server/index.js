import express from "express";
import cors from "cors";
import bcrypt from "bcryptjs";
import { MongoClient } from "mongodb";

const app = express();
app.use(cors());
app.use(express.json());

const url = "mongodb://localhost:27017";
const client = new MongoClient(url);

let isConnected = false;

// Function to generate a random 6-digit OTP
function generateOTP() {
  return Math.floor(100000 + Math.random() * 900000).toString();
}

async function connectToMongo() {
  try {
    await client.connect();
    console.log("Connected to MongoDB at " + url);
    isConnected = true;
  } catch (err) {
    console.error("MongoDB Connection Error:", err.message);
    setTimeout(connectToMongo, 5000); // Retry in 5s
  }
}

connectToMongo();

app.post("/api/register", async (req, res) => {
  if (!isConnected) return res.status(500).json({ ok: false, message: "DB not ready" });
  try {
    const { name, phone, password, otp } = req.body;
    if (!name || !phone || !password || !otp) return res.status(400).json({ ok: false, message: "Missing fields" });

    const db = client.db("smartkhet");
    const users = db.collection("users");
    const otpsCollection = db.collection("otps");

    // Verify OTP
    const otpRecord = await otpsCollection.findOne({ phone, otp, type: "register" });
    if (!otpRecord || otpRecord.expiresAt < new Date()) {
      return res.status(400).json({ ok: false, message: "Invalid or expired OTP" });
    }
    // OTP is valid, remove it
    await otpsCollection.deleteOne({ _id: otpRecord._id });

    // Check if user exists
    const existing = await users.findOne({ phone });
    if (existing) return res.status(400).json({ ok: false, message: "User exists" });

    const hashed = await bcrypt.hash(password, 10);
    await users.insertOne({ name, phone, password: hashed });
    console.log(`Registered user: ${name} (${phone})`);
    res.json({ ok: true });
  } catch (err) {
    console.error("Register Error:", err);
    res.status(500).json({ ok: false, message: "Internal server error" });
  }
});

app.post("/api/send-otp", async (req, res) => {
  if (!isConnected) return res.status(500).json({ ok: false, message: "DB not ready" });
  try {
    const { phone, type } = req.body; // type can be "register" or "login"
    if (!phone || !type) return res.status(400).json({ ok: false, message: "Phone and type are required" });

    const db = client.db("smartkhet");
    const otpsCollection = db.collection("otps");

    // Generate OTP
    const otp = generateOTP();
    const expiresAt = new Date(Date.now() + 5 * 60 * 1000); // OTP valid for 5 minutes

    // Store OTP
    await otpsCollection.insertOne({ phone, otp, type, expiresAt });

    console.log(`OTP for ${phone} (${type}): ${otp}`); // Log OTP for testing purposes

    res.json({ ok: true, message: "OTP sent successfully" });
  } catch (err) {
    console.error("Send OTP Error:", err);
    res.status(500).json({ ok: false, message: "Internal server error" });
  }
});

app.post("/api/login", async (req, res) => {
  if (!isConnected) return res.status(500).json({ ok: false, message: "DB not ready" });
  try {
    const { phone, password, otp } = req.body;
    if (!phone || !password || !otp) return res.status(400).json({ ok: false, message: "Missing fields" });

    const db = client.db("smartkhet");
    const users = db.collection("users");
    const otpsCollection = db.collection("otps");

    // Verify OTP
    const otpRecord = await otpsCollection.findOne({ phone, otp, type: "login" });
    if (!otpRecord || otpRecord.expiresAt < new Date()) {
      return res.status(400).json({ ok: false, message: "Invalid or expired OTP" });
    }
    // OTP is valid, remove it
    await otpsCollection.deleteOne({ _id: otpRecord._id });

    const u = await users.findOne({ phone });

    if (u && (await bcrypt.compare(password, u.password))) {
      console.log(`Login success: ${u.name}`);
      res.json({ ok: true, name: u.name });
    } else {
      console.log(`Login failed for: ${phone}`);
      res.status(401).json({ ok: false, message: "Invalid credentials" });
    }
  } catch (err) {
    console.error("Login Error:", err);
    res.status(500).json({ ok: false, message: "Internal server error" });
  }
});

// --- Crop Routes ---
app.post("/api/crops", async (req, res) => {
  if (!isConnected) return res.status(500).json({ ok: false, message: "DB not ready" });
  try {
    const { phone, farmerName, crops } = req.body;
    console.log(`[SYNC] Received crops for: ${phone} (${farmerName || "Unknown"})`);
    console.log(`[SYNC] Crop count: ${crops ? crops.length : 0}`);

    if (!phone) {
      console.warn("[SYNC] Phone number missing in request body");
      return res.status(400).json({ ok: false, message: "Phone required" });
    }

    const db = client.db("smartkhet");
    const collection = db.collection("crops");

    // Upsert crops for this phone
    const result = await collection.updateOne(
      { phone },
      { $set: { phone, farmerName, crops, updatedAt: new Date() } },
      { upsert: true }
    );

    console.log(`[SYNC] Database updated. Matched: ${result.matchedCount}, Upserted: ${result.upsertedCount}`);
    res.json({ ok: true });
  } catch (err) {
    console.error("[SYNC] Save Crops Error:", err);
    res.status(500).json({ ok: false, message: "Internal server error" });
  }
});

app.get("/api/crops/:phone", async (req, res) => {
  if (!isConnected) return res.status(500).json({ ok: false, message: "DB not ready" });
  try {
    const { phone } = req.params;
    const db = client.db("smartkhet");
    const collection = db.collection("crops");

    const data = await collection.findOne({ phone });
    res.json({ ok: true, crops: data ? data.crops : [] });
  } catch (err) {
    console.error("Get Crops Error:", err);
    res.status(500).json({ ok: false, message: "Internal server error" });
  }
});

const port = process.env.PORT || 3000;
// Explicitly listen on all interfaces to avoid 127.0.0.1/::1 issues
app.listen(port, "0.0.0.0", () => {
  console.log(`Server running at http://0.0.0.0:${port}`);
  console.log(`Local machine IP may be needed if adb reverse fails.`);
});
