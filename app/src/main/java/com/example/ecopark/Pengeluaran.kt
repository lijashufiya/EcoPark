package com.example.ecopark

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tabel_pengeluaran")
data class Pengeluaran(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val judul: String,
    val nominal: Int,
    val jenis: String,
    val kategori: String,
    val tanggal: String
)