package com.sekolah.panicbutton // PASTIKAN NAMA PACKAGE INI SESUAI DENGAN PROJECT ANDA

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class MainActivity : AppCompatActivity() {

    // Deklarasi Variabel UI & Location
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var btnPanic: CardView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Inisialisasi Komponen UI
        btnPanic = findViewById(R.id.btnPanic)
        progressBar = findViewById(R.id.progressBar)
        tvStatus = findViewById(R.id.tvStatus)

        // Inisialisasi Location Client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // 1. Cek Izin Lokasi saat aplikasi baru dibuka
        mintaIzinLokasi()

        // 2. Event Listener Tombol Panic
        btnPanic.setOnClickListener {
            // Efek animasi saat ditekan
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()

                // Jalankan fungsi darurat
                prosesKirimSinyal()
            }.start()
        }
    }

    private fun prosesKirimSinyal() {
        // Cek lagi apakah izin lokasi sudah diberikan
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            mintaIzinLokasi()
            return
        }

        // Tampilkan Loading
        progressBar.visibility = View.VISIBLE
        tvStatus.text = "Mengambil titik koordinat..."
        btnPanic.isEnabled = false // Matikan tombol sementara

        // Ambil Lokasi Terakhir (High Accuracy)
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    val lat = location.latitude
                    val long = location.longitude
                    val acc = location.accuracy // Tingkat akurasi (meter)

                    tvStatus.text = "Lokasi didapat! Mengirim Alert..."

                    // Panggil fungsi kirim API dengan data lokasi
                    kirimKeApi(lat, long, acc)
                } else {
                    resetTampilan()
                    Toast.makeText(this, "Lokasi null. Coba nyalakan GPS/Maps dulu.", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener {
                resetTampilan()
                Toast.makeText(this, "Gagal akses GPS: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun kirimKeApi(lat: Double, long: Double, accuracy: Float) {
        val client = OkHttpClient()

        // URL API BARU
        val url = "https://api-hacktown.rusnandapurnama.com/alert"

        // SIAPKAN JSON SESUAI STRUKTUR PERMINTAAN
        // { "long": "...", "lat": "...", "accuracy": "..." }
        val jsonObject = JSONObject()
        jsonObject.put("long", long.toString())       // Convert ke String
        jsonObject.put("lat", lat.toString())         // Convert ke String
        jsonObject.put("accuracy", accuracy.toString()) // Convert ke String

        // Jika API butuh token (Bearer), tambahkan di header nanti.
        // Saat ini setup sesuai JSON structure yg diminta.

        val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
        val requestBody = jsonObject.toString().toRequestBody(mediaType)

        // Build Request
        val requestBuilder = Request.Builder()
            .url(url)
            .post(requestBody)

        // OPSIONAL: Jika API butuh Token Login Siswa, uncomment baris ini:
        // requestBuilder.addHeader("Authorization", "Bearer TOKEN_SISWA_DISINI")

        val request = requestBuilder.build()

        // Eksekusi Asynchronous (Background)
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    resetTampilan()
                    tvStatus.text = "Gagal koneksi internet."
                    Log.e("API_ERROR", e.message.toString())
                    Toast.makeText(this@MainActivity, "Gagal mengirim: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string() // Baca respon server

                runOnUiThread {
                    resetTampilan()
                    if (response.isSuccessful) {
                        tvStatus.text = "SINYAL SOS TERKIRIM!"
                        Toast.makeText(this@MainActivity, "Bantuan segera datang!", Toast.LENGTH_LONG).show()
                    } else {
                        tvStatus.text = "Gagal mengirim alert."
                        Toast.makeText(this@MainActivity, "Error ${response.code}: $responseBody", Toast.LENGTH_LONG).show()
                    }
                }
            }
        })
    }

    private fun mintaIzinLokasi() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                100
            )
        }
    }

    private fun resetTampilan() {
        progressBar.visibility = View.GONE
        btnPanic.isEnabled = true
    }
}