package com.example.ecopark

import androidx.room.*

@Dao
interface PengeluaranDao {

    @Query("SELECT * FROM tabel_pengeluaran ORDER BY id DESC")
    fun getAll(): List<Pengeluaran>

    @Insert
    fun insert(pengeluaran: Pengeluaran)

    @Update
    fun update(pengeluaran: Pengeluaran)

    @Delete
    fun delete(pengeluaran: Pengeluaran)

    @Query("DELETE FROM tabel_pengeluaran")
    fun deleteAll()
}