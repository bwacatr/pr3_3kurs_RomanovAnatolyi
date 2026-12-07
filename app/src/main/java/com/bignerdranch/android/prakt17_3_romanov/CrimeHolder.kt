package com.bignerdranch.android.prakt17_3_romanov

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CrimeHolder(
    itemView: View,
    private val onItemClick: (Crime) -> Unit
) : RecyclerView.ViewHolder(itemView) {

    private val titleTextView: TextView = itemView.findViewById(R.id.crimeTitle)
    private val dateTextView: TextView = itemView.findViewById(R.id.crimeDate)
    private val solvedCheckBox: CheckBox = itemView.findViewById(R.id.crimeSolvedCheckBox)
    private val categoryTextView: TextView = itemView.findViewById(R.id.crimeCategory)
    private var currentCrime: Crime? = null

    init {
        itemView.setOnClickListener {
            currentCrime?.let(onItemClick)
        }
    }

    fun bind(crime: Crime) {
        currentCrime = crime
        titleTextView.text = crime.title.ifBlank { "(без названия)" }
        dateTextView.text = formatDate(crime.date)
        solvedCheckBox.isChecked = crime.isSolved
        categoryTextView.text = crime.category
    }

    private fun formatDate(date: Date): String =
        SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault()).format(date)
}