package com.example.ecopark

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class RekapActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private lateinit var rvRekap: RecyclerView
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rekap)
        val pref = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val tema = pref.getInt("TEMA_WARNA", 0)
        val bahasa = pref.getInt("PILIHAN_BAHASA", 0)
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbarRekap)
        if (tema == 1) {
            toolbar?.setBackgroundColor(android.graphics.Color.parseColor("#87CEEB")) // Biru
        } else {
            toolbar?.setBackgroundColor(android.graphics.Color.parseColor("#EE82EE")) // Ungu
        }
        val tvJudul = findViewById<TextView>(R.id.tvJudulRekap)
        if (bahasa == 1) {
            tvJudul?.text = "Summary"
            findViewById<Button>(R.id.btnRealtime)?.text = "Real-time"
            findViewById<Button>(R.id.btnBulanan)?.text = "Monthly"
            findViewById<TextView>(R.id.tvRentangTanggal)?.text = "Transaction History"
            findViewById<TextView>(R.id.tvLabelRekapKeluar)?.text = "Expense"
            findViewById<TextView>(R.id.tvLabelRekapMasuk)?.text = "Income"
        } else {
            tvJudul?.text = "Rekap"
            findViewById<Button>(R.id.btnRealtime)?.text = "Realtime"
            findViewById<Button>(R.id.btnBulanan)?.text = "Bulanan"
            findViewById<TextView>(R.id.tvRentangTanggal)?.text = "Riwayat Transaksi"
            findViewById<TextView>(R.id.tvLabelRekapKeluar)?.text = "Pengeluaran"
            findViewById<TextView>(R.id.tvLabelRekapMasuk)?.text = "Pemasukan"
        }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        db = AppDatabase.getDatabase(this)
        rvRekap = findViewById(R.id.rvRekap)
        tvEmpty = findViewById(R.id.tvEmpty)

        val btnRealtime = findViewById<Button>(R.id.btnRealtime)
        val btnBulanan = findViewById<Button>(R.id.btnBulanan)
        rvRekap.layoutManager = LinearLayoutManager(this)

        tampilkanRekap("REALTIME")

        btnRealtime.setOnClickListener {
            btnRealtime.setTextColor(android.graphics.Color.parseColor("#FF5C8D"))
            btnBulanan.setTextColor(android.graphics.Color.GRAY)
            tampilkanRekap("REALTIME")
        }

        btnBulanan.setOnClickListener {
            btnBulanan.setTextColor(android.graphics.Color.parseColor("#FF5C8D"))
            btnRealtime.setTextColor(android.graphics.Color.GRAY)
            tampilkanRekap("BULANAN")
        }

        val bottomNav = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigationRekap)
        bottomNav.selectedItemId = R.id.nav_rekap

        // Terjemahkan Menu Bawah Jika Bahasa Inggris
        if (bahasa == 1) {
            val menu = bottomNav.menu
            menu.findItem(R.id.nav_transaksi).title = "Transaction"
            menu.findItem(R.id.nav_rekap).title = "Report"
            menu.findItem(R.id.nav_setting).title = "Setting"
        }

        val prefWarna = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val temaWarna = prefWarna.getInt("TEMA_WARNA", 0)
        val warnaPilihan = if (temaWarna == 1) android.graphics.Color.parseColor("#87CEEB") else android.graphics.Color.parseColor("#EE82EE")
        val colorList = android.content.res.ColorStateList.valueOf(warnaPilihan)

        bottomNav?.itemIconTintList = colorList
        bottomNav?.itemTextColor = colorList

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_transaksi -> { finish(); true }
                R.id.nav_rekap -> true
                R.id.nav_setting -> {
                    startActivity(Intent(this, SettingActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun tampilkanRekap(tipe: String) {
        val pref = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val bahasa = pref.getInt("PILIHAN_BAHASA", 0)

        val semuaData = db.pengeluaranDao().getAll()
        val sdfHari = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val sdfBulan = SimpleDateFormat("MM/yyyy", Locale.getDefault())
        val sekarang = Date()

        val dataTerfilter = when (tipe) {
            "REALTIME" -> semuaData.filter { it.tanggal == sdfHari.format(sekarang) }
            "BULANAN" -> semuaData.filter { it.tanggal.endsWith(sdfBulan.format(sekarang)) }
            else -> semuaData
        }

        val totalMasuk = dataTerfilter.filter { it.jenis == "MASUK" }.sumOf { it.nominal }.toFloat()
        val totalKeluar = dataTerfilter.filter { it.jenis == "KELUAR" }.sumOf { it.nominal }.toFloat()

        findViewById<TextView>(R.id.rekapMasuk).text = "+ Rp ${String.format("%,.0f", totalMasuk)}"
        findViewById<TextView>(R.id.rekapKeluar).text = "Rp ${String.format("%,.0f", totalKeluar)}"

        updatePieChart(totalMasuk, totalKeluar, bahasa) // Kirim variabel bahasa ke chart

        if (dataTerfilter.isEmpty()) {
            tvEmpty.text = if (bahasa == 1) "No Data Available" else "Tidak ada data"
            tvEmpty.visibility = View.VISIBLE
            rvRekap.visibility = View.GONE
        } else {
            tvEmpty.visibility = View.GONE
            rvRekap.visibility = View.VISIBLE
            rvRekap.adapter = PengeluaranAdapter(dataTerfilter)
        }
    }

    private fun updatePieChart(masuk: Float, keluar: Float, bahasa: Int) {
        val pieChart = findViewById<com.github.mikephil.charting.charts.PieChart>(R.id.pieChart)
        val entries = ArrayList<com.github.mikephil.charting.data.PieEntry>()
        val colorList = ArrayList<Int>()

        val labelMasuk = if (bahasa == 1) "Income" else "Masuk"
        val labelKeluar = if (bahasa == 1) "Expense" else "Keluar"
        val centerText = if (bahasa == 1) "Summary" else "Ringkasan"

        if (masuk > 0){
            entries.add(com.github.mikephil.charting.data.PieEntry(masuk, labelMasuk))
            colorList.add(android.graphics.Color.parseColor("#2E7D32"))
        }
        if (keluar > 0){
            entries.add(com.github.mikephil.charting.data.PieEntry(keluar, labelKeluar))
            colorList.add(android.graphics.Color.parseColor("#C62828"))
        }

        if (entries.isEmpty()) {
            pieChart.clear()
            return
        }

        val dataSet = com.github.mikephil.charting.data.PieDataSet(entries, "")
        dataSet.colors = colorList
        dataSet.valueTextColor = android.graphics.Color.WHITE
        dataSet.valueTextSize = 14f

        val data = com.github.mikephil.charting.data.PieData(dataSet)
        pieChart.data = data
        pieChart.centerText = centerText
        pieChart.setCenterTextSize(18f)
        pieChart.description.isEnabled = false
        pieChart.animateY(1000)
        pieChart.invalidate()
    }
}