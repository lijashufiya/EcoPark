package com.example.ecopark

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class SettingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setting)

        val pref = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)


        findViewById<LinearLayout>(R.id.btnWarnaTema).setOnClickListener {
            val listWarna = arrayOf("Ungu Muda", "Biru Langit")
            AlertDialog.Builder(this)
                .setTitle("Pilih Warna Tema")
                .setItems(listWarna) { _, which ->
                    pref.edit().putInt("TEMA_WARNA", which).apply()

                    val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbarSetting)
                    if (which == 0) {
                        toolbar?.setBackgroundColor(android.graphics.Color.parseColor("#EE82EE")) // Ungu
                    } else {
                        toolbar?.setBackgroundColor(android.graphics.Color.parseColor("#87CEEB")) // Biru Langit
                    }
                    Toast.makeText(this, "Tema berhasil diganti", Toast.LENGTH_SHORT).show()

                    recreate()
                }.show()
        }

        findViewById<LinearLayout>(R.id.btnBahasa).setOnClickListener {
            val listBahasa = arrayOf("Bahasa Indonesia", "English")
            AlertDialog.Builder(this)
                .setTitle("Select Language")
                .setItems(listBahasa) { _, which ->
                    pref.edit().putInt("PILIHAN_BAHASA", which).apply()

                    Toast.makeText(this, "Bahasa diganti ke ${listBahasa[which]}", Toast.LENGTH_SHORT).show()
                    recreate()
                }
                .show()
        }

        val prefWarnaSet = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val temaWarnaSet = prefWarnaSet.getInt("TEMA_WARNA", 0)
        val warnaPilihanSet = if (temaWarnaSet == 1) android.graphics.Color.parseColor("#87CEEB") else android.graphics.Color.parseColor("#EE82EE")
        val colorListSet = android.content.res.ColorStateList.valueOf(warnaPilihanSet)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigationSetting)
        bottomNav?.itemIconTintList = colorListSet
        bottomNav?.itemTextColor = colorListSet
        bottomNav.selectedItemId = R.id.nav_setting
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_transaksi -> {
                    finish()
                    true
                }
                R.id.nav_rekap -> {
                    val intent = Intent(this, RekapActivity::class.java)
                    startActivity(intent)
                    finish()
                    true
                }
                R.id.nav_setting -> true
                else -> false
            }
        }

        val switchDesimal = findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchDesimal)
        switchDesimal.isChecked = pref.getBoolean("PAKAI_DESIMAL", false)

        switchDesimal.setOnCheckedChangeListener { _, isChecked ->
            pref.edit().putBoolean("PAKAI_DESIMAL", isChecked).apply()
            Toast.makeText(this, "Setting disimpan, silakan cek di halaman utama", Toast.LENGTH_SHORT).show()
        }

        val temaSekarang = pref.getInt("TEMA_WARNA", 0) // Perhatikan 'S' besar
        val toolbarSetting = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbarSetting)

        if (temaSekarang == 1) {
            toolbarSetting?.setBackgroundColor(android.graphics.Color.parseColor("#87CEEB")) // Biru
        } else {
            toolbarSetting?.setBackgroundColor(android.graphics.Color.parseColor("#EE82EE")) // Ungu
        }
    }
}