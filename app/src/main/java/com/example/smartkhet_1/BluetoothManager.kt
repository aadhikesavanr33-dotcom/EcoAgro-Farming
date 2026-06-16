package com.example.smartkhet_1

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import java.io.IOException
import java.io.InputStream
import java.util.UUID

object BluetoothManager {
    var isConnected = false
    var status = "Waiting..."

    private var sock: BluetoothSocket? = null
    private var stream: InputStream? = null
    private var thread: Thread? = null
    private val uuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val dev = "SmartFarm_ESP32"

    @SuppressLint("MissingPermission")
    fun connect(ctx: Context, adapter: BluetoothAdapter?) {
        if (isConnected) return

        var esp: BluetoothDevice? = null
        adapter?.bondedDevices?.forEach { d ->
            if (d.name == dev) esp = d
        }

        if (esp != null) {
            status = "Connecting..."
            Thread {
                try {
                    sock = esp?.createRfcommSocketToServiceRecord(uuid)
                    sock?.connect()
                    stream = sock?.inputStream
                    isConnected = true
                    status = "Connected"

                    listen(ctx.applicationContext)
                } catch (e: IOException) {
                    isConnected = false
                    status = "Failed"
                    try { sock?.close() } catch (ignored: IOException) { }
                }
            }.start()
        } else {
            status = "Pair ESP32 first"
        }
    }

    private fun listen(ctx: Context) {
        val buffer = ByteArray(1024)
        var bytes: Int
        val builder = StringBuilder()

        thread = Thread {
            while (isConnected && !Thread.currentThread().isInterrupted) {
                try {
                    bytes = stream?.read(buffer) ?: 0
                    if (bytes > 0) {
                        val msg = String(buffer, 0, bytes)
                        builder.append(msg)

                        val end = builder.indexOf("\n")
                        if (end > 0) {
                            val data = builder.substring(0, end).trim()
                            builder.delete(0, end + 1)

                            if (data.contains(",")) {
                                val vals = data.split(",").map { it.trim() }
                                if (vals.size >= 6) {
                                    val prefs = ctx.getSharedPreferences("SmartKhetData", Context.MODE_PRIVATE)
                                    prefs.edit()
                                        .putInt("live_moisture", vals[0].toIntOrNull() ?: 0)
                                        .putFloat("live_temp", vals[1].toFloatOrNull() ?: 0f)
                                        .putInt("live_n", vals[2].toIntOrNull() ?: 0)
                                        .putInt("live_p", vals[3].toIntOrNull() ?: 0)
                                        .putInt("live_k", vals[4].toIntOrNull() ?: 0)
                                        .putFloat("live_ph", vals[5].toFloatOrNull() ?: 0f)
                                        .apply()
                                }
                            }
                        }
                    }
                } catch (e: IOException) {
                    isConnected = false
                    status = "Disconnected"
                    break
                }
            }
        }
        thread?.start()
    }
}