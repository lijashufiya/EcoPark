package com.example.ecopark

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private lateinit var tvTotal: TextView
    private lateinit var tts: android.speech.tts.TextToSpeech
    private lateinit var tvTotalMasuk: TextView
    private lateinit var tvTotalKeluar: TextView

    private var currentCalendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val prefSetting = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)

        val tema = prefSetting.getInt("TEMA_WARNA", 0)
        val layoutHeader = findViewById<android.widget.LinearLayout>(R.id.layoutHeaderAtas)
        if (tema == 1) {
            layoutHeader?.setBackgroundColor(android.graphics.Color.parseColor("#87CEEB")) // Biru Langit
        } else {
            layoutHeader?.setBackgroundColor(android.graphics.Color.parseColor("#EE82EE")) // Ungu Muda
        }

        val bahasa = prefSetting.getInt("PILIHAN_BAHASA", 0)
        val tvLabelSaldo = findViewById<TextView>(R.id.tvLabelSaldo)
        if (bahasa == 1) { // English
            tvLabelSaldo?.text = "Your Current Balance"
            findViewById<TextView>(R.id.tvLabelRiwayat)?.text = "Transaction History"
        } else { // Indonesia
            tvLabelSaldo?.text = "Saldo Kamu Saat Ini"
            findViewById<TextView>(R.id.tvLabelRiwayat)?.text = "Riwayat Transaksi"
        }

        tvTotal = findViewById(R.id.tvTotalSaldo)
        tvTotalMasuk = findViewById(R.id.tvTotalMasuk)
        tvTotalKeluar = findViewById(R.id.tvTotalKeluar)

        val tvTanggalAtas = findViewById<TextView>(R.id.tvTanggalAtas)
        val btnPrev = findViewById<ImageView>(R.id.btnPrevDate)
        val btnNext = findViewById<ImageView>(R.id.btnNextDate)

        updateLabelTanggal(tvTanggalAtas)

        btnPrev?.setOnClickListener {
            currentCalendar.add(Calendar.DATE, -1)
            updateLabelTanggal(tvTanggalAtas)
            updateTotal()
        }

        btnNext?.setOnClickListener {
            currentCalendar.add(Calendar.DATE, 1)
            updateLabelTanggal(tvTanggalAtas)
            updateTotal()
        }

        tvTanggalAtas?.setOnClickListener {
            showDatePicker(tvTanggalAtas)
        }

        val btnHistory = findViewById<ImageView>(R.id.btnHistory)
        btnHistory?.setOnClickListener {
            showDatePicker(tvTanggalAtas)
        }

        val btnDeleteAll = findViewById<ImageButton>(R.id.btnDeleteAll)
        btnDeleteAll?.setOnClickListener {
            val titleHapus = if (bahasa == 1) "Delete All Data?" else "Hapus Semua Data?"
            val msgHapus =
                if (bahasa == 1) "Are you sure you want to clear all history?" else "Yakin ingin mengosongkan semua riwayat transaksi?"

            AlertDialog.Builder(this)
                .setTitle(titleHapus)
                .setMessage(msgHapus)
                .setPositiveButton(if (bahasa == 1) "Yes" else "Ya, Hapus") { _, _ ->
                    Thread {
                        db.pengeluaranDao().deleteAll()
                        runOnUiThread { updateTotal() }
                    }.start()
                }
                .setNegativeButton(if (bahasa == 1) "Cancel" else "Batal", null).show()
        }

        val chipGroup = findViewById<ChipGroup>(R.id.chipGroup)
        chipGroup?.setOnCheckedStateChangeListener { _, _ ->
            updateTotal()
        }

        tts = android.speech.tts.TextToSpeech(this) { status ->
            if (status != android.speech.tts.TextToSpeech.ERROR) {
                tts.language = Locale("id", "ID")
            }
        }

        val namaTersimpan = prefSetting.getString("USER_NAME", "")
        if (namaTersimpan.isNullOrEmpty()) {
            val builder = AlertDialog.Builder(this)
            val titleWelcome =
                if (bahasa == 1) "Welcome to EcoPark" else "Selamat Datang di EcoPark Liza"
            builder.setTitle(titleWelcome)
            val input = EditText(this)
            input.hint = if (bahasa == 1) "Enter your name" else "Masukkan nama kamu"
            builder.setView(input)
            builder.setPositiveButton(if (bahasa == 1) "Enter" else "Masuk") { _, _ ->
                val namaUser = input.text.toString()
                if (namaUser.isNotEmpty()) {
                    prefSetting.edit().putString("USER_NAME", namaUser).apply()
                    findViewById<TextView>(R.id.tv_salam).text =
                        if (bahasa == 1) "Hi $namaUser," else "Hai $namaUser,"
                }
            }
            builder.setCancelable(false)
            builder.show()
        } else {
            findViewById<TextView>(R.id.tv_salam).text =
                if (bahasa == 1) "Hi $namaTersimpan," else "Hai $namaTersimpan,"
        }

        db = AppDatabase.getDatabase(this)
        val fabAdd = findViewById<ExtendedFloatingActionButton>(R.id.fabAdd)
        if (bahasa == 1) fabAdd.text = "Add" else fabAdd.text = "Tambah"

        updateTotal()

        val itemTouchHelperCallback = object :
            androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback(
                0,
                androidx.recyclerview.widget.ItemTouchHelper.LEFT
            ) {
            override fun onMove(
                rv: RecyclerView,
                vh: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val posisi = viewHolder.adapterPosition
                val dataTampil = filterDataSesuaiTanggal(db.pengeluaranDao().getAll())
                val itemYangDihapus = dataTampil[posisi]
                db.pengeluaranDao().delete(itemYangDihapus)
                updateTotal()
            }
        }


        val itemTouchHelper = androidx.recyclerview.widget.ItemTouchHelper(itemTouchHelperCallback)
        val rv = findViewById<RecyclerView>(R.id.rvPengeluaran)
        itemTouchHelper.attachToRecyclerView(rv)

        fabAdd.setOnClickListener { showDialogTambah() }

        val bottomNav =
            findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigation)
        bottomNav.selectedItemId = R.id.nav_transaksi

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_transaksi -> true
                R.id.nav_rekap -> {
                    startActivity(Intent(this, RekapActivity::class.java))
                    true
                }

                R.id.nav_setting -> {
                    startActivity(Intent(this, SettingActivity::class.java))
                    true
                }

                else -> false
            }
        }
        findViewById<ImageView>(R.id.btnDownload)?.setOnClickListener {
            val ringkasan =
                "Laporan EcoPark\nSaldo: ${tvTotal.text}\n${tvTotalMasuk.text}\n${tvTotalKeluar.text}"
            val intent = Intent(Intent.ACTION_SEND)
            intent.type = "text/plain"
            intent.putExtra(Intent.EXTRA_TEXT, ringkasan)
            startActivity(Intent.createChooser(intent, "Bagikan Laporan"))
        }
        // TAMBAHKAN DI DALAM onCreate atau di bawahnya
        findViewById<ImageView>(R.id.btnDownload)?.setOnClickListener {
            eksporDataKePDF() // Memanggil fungsi di bawah
        }
    }

    private fun eksporDataKePDF() {
        val semuaData = db.pengeluaranDao().getAll()
        val pref = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val bahasa = pref.getInt("PILIHAN_BAHASA", 0)

        if (semuaData.isEmpty()) {
            val pesan = if (bahasa == 1) "No data to export" else "Tidak ada data untuk diekspor"
            android.widget.Toast.makeText(this, pesan, android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        val judulLaporan =
            if (bahasa == 1) "ECOPARK FINANCIAL REPORT" else "LAPORAN KEUANGAN ECOPARK"
        val strBuilder = StringBuilder()
        strBuilder.append("$judulLaporan\n")
        strBuilder.append("-------------------------------------------\n\n")

        for (item in semuaData) {
            val tanda = if (item.jenis == "MASUK") "(+)" else "(-)"
            strBuilder.append(
                "${item.tanggal} | ${item.judul} | $tanda Rp ${
                    String.format(
                        "%,d",
                        item.nominal
                    )
                }\n"
            )
        }

        strBuilder.append("\n-------------------------------------------\n")
        strBuilder.append("Total Balance: ${tvTotal.text}\n")
        strBuilder.append(
            "Generated on: ${
                SimpleDateFormat(
                    "dd/MM/yyyy HH:mm",
                    Locale.getDefault()
                ).format(Date())
            }"
        )

        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_SUBJECT, judulLaporan)
        intent.putExtra(Intent.EXTRA_TEXT, strBuilder.toString())

        val chooserTitle = if (bahasa == 1) "Export Report via..." else "Ekspor Laporan via..."
        startActivity(Intent.createChooser(intent, chooserTitle))
    }

    override fun onStart() {
        super.onStart()
        val pref = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val tema = pref.getInt("TEMA_WARNA", 0)
        val bahasa = pref.getInt("PILIHAN_BAHASA", 0)

        val fabAdd = findViewById<com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton>(R.id.fabAdd)
        if (bahasa == 1) {
            fabAdd?.text = "Add"
        } else {
            fabAdd?.text = "Tambah"
        }

        val warnaTema = if (tema == 1) {
            android.graphics.Color.parseColor("#87CEEB")
        } else {
            android.graphics.Color.parseColor("#EE82EE")
        }
        val colorStateList = android.content.res.ColorStateList.valueOf(warnaTema)

        findViewById<com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton>(R.id.fabAdd)?.backgroundTintList = colorStateList

        val layoutHeader = findViewById<android.widget.LinearLayout>(R.id.layoutHeaderAtas)
        if (tema == 1) {
            layoutHeader?.setBackgroundColor(android.graphics.Color.parseColor("#87CEEB"))
        } else {
            layoutHeader?.setBackgroundColor(android.graphics.Color.parseColor("#EE82EE"))
        }

        val chipSemua = findViewById<com.google.android.material.chip.Chip>(R.id.chipSemua)
        if (bahasa == 1) {
            findViewById<TextView>(R.id.tvLabelSaldo)?.text = "Your Current Balance"
            findViewById<TextView>(R.id.tvLabelRiwayat)?.text = "Transaction History"
            chipSemua?.text = "All"
        } else {
            findViewById<TextView>(R.id.tvLabelSaldo)?.text = "Saldo Kamu Saat Ini"
            findViewById<TextView>(R.id.tvLabelRiwayat)?.text = "Riwayat Transaksi"
            chipSemua?.text = "Semua"
        }

        val chipMakan = findViewById<com.google.android.material.chip.Chip>(R.id.chipMakan)
        val chipTransport = findViewById<com.google.android.material.chip.Chip>(R.id.chipTransport)

        if (bahasa == 1) {
            findViewById<com.google.android.material.chip.Chip>(R.id.chipSemua)?.text = "All"
            chipMakan?.text = "Food"
            chipTransport?.text = "Transport"
        } else {
            findViewById<com.google.android.material.chip.Chip>(R.id.chipSemua)?.text = "Semua"
            chipMakan?.text = "Makan"
            chipTransport?.text = "Transport"
        }


        val bottomNav = findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigation)
        bottomNav?.itemIconTintList = colorStateList
        bottomNav?.itemTextColor = colorStateList
        val menu = bottomNav.menu
        if (bahasa == 1) {
            menu.findItem(R.id.nav_transaksi).title = "Transaction"
            menu.findItem(R.id.nav_rekap).title = "Report"
            menu.findItem(R.id.nav_setting).title = "Setting"
        } else {
            menu.findItem(R.id.nav_transaksi).title = "Transaksi"
            menu.findItem(R.id.nav_rekap).title = "Rekap"
            menu.findItem(R.id.nav_setting).title = "Setting"
        }

        updateLabelTanggal(findViewById(R.id.tvTanggalAtas))
        updateTotal()
    }

    private fun showDatePicker(tvTanggalAtas: TextView?) {
        val datePicker = android.app.DatePickerDialog(this, { _, year, month, day ->
            currentCalendar.set(year, month, day)
            updateLabelTanggal(tvTanggalAtas)
            updateTotal()
        }, currentCalendar.get(Calendar.YEAR), currentCalendar.get(Calendar.MONTH), currentCalendar.get(Calendar.DAY_OF_MONTH))
        datePicker.show()
    }

    private fun updateLabelTanggal(tv: TextView?) {
        val prefSetting = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val bahasa = prefSetting.getInt("PILIHAN_BAHASA", 0)
        val locale = if (bahasa == 1) Locale.ENGLISH else Locale("id", "ID")
        val sdf = SimpleDateFormat("EEE, dd MMM yyyy", locale)
        tv?.text = sdf.format(currentCalendar.time)
    }

    private fun filterDataSesuaiTanggal(semuaData: List<Pengeluaran>): List<Pengeluaran> {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val tanggalTerpilih = sdf.format(currentCalendar.time)
        return semuaData.filter { it.tanggal == tanggalTerpilih }
    }

    private fun showDialogTambah() {
        val prefSetting = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val bahasa = prefSetting.getInt("PILIHAN_BAHASA", 0)

        val view = LayoutInflater.from(this).inflate(R.layout.dialog_tambah_pengeluaran, null)
        val etNama = view.findViewById<EditText>(R.id.etNama)
        val etNominal = view.findViewById<EditText>(R.id.etNominal)

        val chipGroup = findViewById<ChipGroup>(R.id.chipGroup)
        val selectedChipId = chipGroup.checkedChipId
        val selectedChip = findViewById<Chip>(selectedChipId)
        val kategoriOtomatis = if (selectedChipId != -1 && selectedChip?.text != "Semua" && selectedChip?.text != "All") {
            selectedChip.text.toString()
        } else {
            "Umum"
        }

        AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton(if (bahasa == 1) "Save" else "Simpan") { _, _ ->
                val rgJenis = view.findViewById<android.widget.RadioGroup>(R.id.rgJenis)
                val jenisTerpilih = if (rgJenis?.checkedRadioButtonId == R.id.rbMasuk) "MASUK" else "KELUAR"
                val nama = etNama.text.toString()
                val nominal = etNominal.text.toString().toIntOrNull() ?: 0

                val dataBaru = Pengeluaran(
                    judul = nama,
                    nominal = nominal,
                    jenis = jenisTerpilih,
                    kategori = kategoriOtomatis,
                    tanggal = getTanggalOtomatis()
                )
                db.pengeluaranDao().insert(dataBaru)
                updateTotal()
            }
            .setNegativeButton(if (bahasa == 1) "Cancel" else "Batal", null).show()
    }

    fun showDialogEdit(item: Pengeluaran) {
        val prefSetting = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val bahasa = prefSetting.getInt("PILIHAN_BAHASA", 0)

        val view = LayoutInflater.from(this).inflate(R.layout.dialog_tambah_pengeluaran, null)
        val etNama = view.findViewById<EditText>(R.id.etNama)
        val etNominal = view.findViewById<EditText>(R.id.etNominal)
        val rgJenis = view.findViewById<android.widget.RadioGroup>(R.id.rgJenis)
        etNama.setText(item.judul)
        etNominal.setText(item.nominal.toString())
        if (item.jenis == "MASUK") rgJenis.check(R.id.rbMasuk) else rgJenis.check(R.id.rbKeluar)

        AlertDialog.Builder(this)
            .setTitle(if (bahasa == 1) "Edit Transaction" else "Edit Transaksi")
            .setView(view)
            .setPositiveButton(if (bahasa == 1) "Update" else "Update") { _, _ ->
                val namaBaru = etNama.text.toString()
                val nominalBaru = etNominal.text.toString().toIntOrNull() ?: 0
                val jenisBaru = if (rgJenis.checkedRadioButtonId == R.id.rbMasuk) "MASUK" else "KELUAR"
                val dataUpdate = item.copy(judul = namaBaru, nominal = nominalBaru, jenis = jenisBaru, tanggal = item.tanggal)
                Thread {
                    db.pengeluaranDao().update(dataUpdate)
                    runOnUiThread { updateTotal() }
                }.start()
            }.setNegativeButton(if (bahasa == 1) "Cancel" else "Batal", null).show()
    }

    private fun updateTotal() {
        val semuaData = db.pengeluaranDao().getAll()
        val dataSesuaiTanggal = filterDataSesuaiTanggal(semuaData)
        val pref = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val pakaiDesimal = pref.getBoolean("PAKAI_DESIMAL", false)
        val bahasa = pref.getInt("PILIHAN_BAHASA", 0)

        val chipGroup = findViewById<ChipGroup>(R.id.chipGroup)
        val selectedChipId = chipGroup?.checkedChipId ?: -1
        val selectedChip = findViewById<Chip>(selectedChipId)
        val kategoriFilter = selectedChip?.text.toString()

        val dataFinal = if (selectedChipId == -1 || kategoriFilter == "Semua" || kategoriFilter == "All") {
            dataSesuaiTanggal
        } else {
            dataSesuaiTanggal.filter {
                it.judul.contains(kategoriFilter, ignoreCase = true) ||
                        it.kategori.contains(kategoriFilter, ignoreCase = true)
            }
        }

        val totalMasuk = semuaData.filter { it.jenis == "MASUK" }.sumOf { it.nominal }
        val totalKeluar = semuaData.filter { it.jenis == "KELUAR" }.sumOf { it.nominal }
        val saldoSisa = totalMasuk - totalKeluar

        if (pakaiDesimal) {
            tvTotal.text = "Rp ${String.format("%,.2f", saldoSisa.toDouble())}"
        } else {
            tvTotal.text = "Rp ${String.format("%,d", saldoSisa)}"
        }

        tvTotalMasuk.text = if (bahasa == 1) "Income: Rp ${String.format("%,d", totalMasuk)}" else "Masuk: Rp ${String.format("%,d", totalMasuk)}"
        tvTotalKeluar.text = if (bahasa == 1) "Expense: Rp ${String.format("%,d", totalKeluar)}" else "Keluar: Rp ${String.format("%,d", totalKeluar)}"

        val rv = findViewById<RecyclerView>(R.id.rvPengeluaran)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = PengeluaranAdapter(dataFinal)

        cekBatasPengeluaran(totalKeluar)
    }

    private fun cekBatasPengeluaran(totalSekarang: Int) {
        val prefSetting = getSharedPreferences("SETTING_ECOPARK", MODE_PRIVATE)
        val bahasa = prefSetting.getInt("PILIHAN_BAHASA", 0)

        val batasMaksimal = 1000000
        if (totalSekarang > batasMaksimal) {
            val pesan = if (bahasa == 1) "Warning! Your expenses have exceeded one million rupiah." else "Peringatan! Pengeluaran kamu sudah melebihi satu juta rupiah."
            tts.speak(pesan, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    private fun getTanggalOtomatis(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return sdf.format(currentCalendar.time)
    }

    override fun onDestroy() {
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        super.onDestroy()
    }
}