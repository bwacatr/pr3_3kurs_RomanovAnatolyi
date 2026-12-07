package com.bignerdranch.android.prakt17_3_romanov

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

class CrimeAdapter(
    private var crimes: List<Crime>,
    private val onItemClick: (Crime) -> Unit
) : RecyclerView.Adapter<CrimeHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CrimeHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.element, parent, false)
        return CrimeHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: CrimeHolder, position: Int) {
        holder.bind(crimes[position])
    }

    override fun getItemCount(): Int = crimes.size

    fun submitList(newCrimes: List<Crime>) {
        crimes = newCrimes
        notifyDataSetChanged()
    }
}