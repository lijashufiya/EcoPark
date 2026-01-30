package com.example.ecopark

import android.content.Context // TAMBAHAN IMPORT
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PengeluaranAdapter(private val list: List<Pengeluaran>) :
    RecyclerView.Adapter<PengeluaranAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvJudul: TextView = view.findViewById(R.id.tvJudul)
        val tvNominal: TextView = view.findViewById(R.id.tvNominal)
        val tvTanggal: TextView = view.findViewById(R.id.tvTanggal)
        val viewStatus: View = view.findViewById(R.id.viewStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaksi, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        val context = holder.itemView.context

        val pref = context.getSharedPreferences("SETTING_ECOPARK", Context.MODE_PRIVATE)
        val pakaiDesimal = pref.getBoolean("PAKAI_DESIMAL", false)

        val formatAngka = if (pakaiDesimal) {
            String.format("%,.2f", item.nominal.toDouble())
        } else {
            String.format("%,d", item.nominal)
        }

        holder.itemView.setOnClickListener {
            if (context is MainActivity) {
                context.showDialogEdit(item)
            }
        }

        holder.tvJudul.text = item.judul
        holder.tvTanggal.text = item.tanggal

        if (item.jenis == "MASUK") {
            holder.tvNominal.text = "+ Rp $formatAngka"
            holder.tvNominal.setTextColor(android.graphics.Color.parseColor("#2E7D32"))
            holder.viewStatus.setBackgroundColor(android.graphics.Color.parseColor("#2E7D32"))
        } else {
            holder.tvNominal.text = "- Rp $formatAngka"
            holder.tvNominal.setTextColor(android.graphics.Color.parseColor("#C62828"))
            holder.viewStatus.setBackgroundColor(android.graphics.Color.parseColor("#C62828"))
        }
    }

    override fun getItemCount(): Int = list.size
}