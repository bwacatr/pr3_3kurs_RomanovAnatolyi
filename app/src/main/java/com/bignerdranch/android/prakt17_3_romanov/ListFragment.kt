package com.bignerdranch.android.prakt17_3_romanov




import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.concurrent.thread

class ListFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var spinner: Spinner
    private lateinit var adapter: CrimeAdapter

    private var allCrimes: List<Crime> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_list, container, false)

        recyclerView = view.findViewById(R.id.crime_list_recycler)
        spinner = view.findViewById(R.id.listSpinner)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = CrimeAdapter(emptyList()) { crime ->
            parentFragmentManager.beginTransaction()
                .replace(
                    R.id.fragment_container,
                    CrimeFragment.FragmentCrime.newInstance(crime.id)
                )
                .addToBackStack(null)
                .commit()
        }
        recyclerView.adapter = adapter

        setupSpinner()
        setupAddButton(view)

        return view
    }

    private fun setupSpinner() {
        val options = listOf(
            getString(R.string.sort_administrative),
            getString(R.string.sort_criminal)
        )
        val spinnerAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            options
        )
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = spinnerAdapter

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?, v: View?,
                position: Int, id: Long
            ) {
                applyFilter(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) { /* no-op */ }
        }
    }

    private fun setupAddButton(root: View) {
        root.findViewById<View>(R.id.addCrime).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(
                    R.id.fragment_container,
                    CrimeFragment.FragmentCrime()
                )
                .addToBackStack(null)
                .commit()
        }
    }

    override fun onResume() {
        super.onResume()
        loadCrimes()
    }

    private fun loadCrimes() {
        thread {
            val crimes = CrimeRepository.get().getCrimes()
            activity?.runOnUiThread {
                allCrimes = crimes
                applyFilter(spinner.selectedItemPosition)
            }
        }
    }

    private fun applyFilter(position: Int) {
        val targetCategory = when (position) {
            0 -> "administrative"
            1 -> "criminal"
            else -> null
        }

        val filtered = if (targetCategory != null) {
            allCrimes.filter { it.category == targetCategory }
        } else {
            allCrimes
        }


        adapter.submitList(filtered.sortedByDescending { it.date })
    }
}