package com.bignerdranch.android.prakt17_3_romanov

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract


import android.text.Editable
import android.text.TextWatcher
import android.text.format.DateFormat
import android.view.LayoutInflater
import androidx.fragment.app.Fragment
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.UUID
import kotlin.concurrent.thread

private const val REQUEST_DATE = 0
private const val REQUEST_CONTACT = 1
private const val DATE_FORMAT = "EEE, MMM, dd"
private const val REQUEST_PHONE = 2
private const val REQUEST_CONTACTS_PERMISSION_PICK = 101
private const val REQUEST_CONTACTS_PERMISSION_CALL = 100

class CrimeFragment : Fragment() {



    class FragmentCrime : Fragment() {
        private lateinit var spinner: Spinner
        private lateinit var crime: Crime
        private lateinit var titleField: EditText
        private lateinit var dateButton: Button
        private lateinit var reportButton: Button
        private lateinit var suspectButton: Button
        private lateinit var callSuspectButton: Button

        private lateinit var backButton: Button
        private lateinit var saveButton: Button

        private lateinit var solvedCheckBox: CheckBox


        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)

            val crimeId = arguments?.getSerializable(ARG_CRIME_ID) as? UUID

            crime = if (crimeId != null) {

                Crime(id = crimeId)
            } else {
                Crime().also { newCrime ->
                    thread { CrimeRepository.get().upsertCrime(newCrime) }
                }
            }
        }

        override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
        ): View? {


            val view = inflater.inflate(R.layout.fragment_crime, container, false)

            titleField = view.findViewById(R.id.crime_title) as EditText
            titleField.setText(crime.title)

            dateButton = view.findViewById(R.id.crime_date) as Button
            dateButton.text = DateFormat.format(DATE_FORMAT, crime.date).toString()

            reportButton = view.findViewById(R.id.send_crime_report) as Button
            suspectButton = view.findViewById(R.id.choose_suspect) as Button
            callSuspectButton = view.findViewById(R.id.call_suspect_btn) as Button

            solvedCheckBox = view.findViewById(R.id.status) as CheckBox
            solvedCheckBox.isChecked = crime.isSolved

            saveButton = view.findViewById(R.id.saveBtn) as Button
            backButton = view.findViewById(R.id.backBtn) as Button

            dateButton.apply {
                text = crime.date.toString()
                isEnabled = false
            }
            reportButton.text = getString(R.string.sendBtn)

            spinner = view.findViewById(R.id.chooseCategory)
            val categories = listOf("administrative", "criminal")
            val categoryAdapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_item,
                categories
            )
            categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinner.adapter = categoryAdapter
            spinner.setSelection(categories.indexOf(crime.category).coerceAtLeast(0))

            updateUI()


            return view
        }

        fun openContacts()
        {
            val pickContactIntent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
            val packageManager = requireActivity().packageManager
            val resolvedActivity = packageManager.resolveActivity(pickContactIntent,PackageManager.MATCH_DEFAULT_ONLY)

            if (resolvedActivity == null)
            {
                val alert = AlertDialog.Builder(requireContext())
                    .setMessage("На устройстве нет приложения Контакты")
                    .setTitle("Ошибка")
                    .setPositiveButton("ОК") {dialog, which -> null}
                    .create()
                    .show()
                return
            }
            startActivityForResult(pickContactIntent, REQUEST_CONTACT)
        }
        override fun onStart() {
            super.onStart()

            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?, v: View?, position: Int, id: Long
                ) {
                    crime.category = (parent?.getItemAtPosition(position) as String)
                }
                override fun onNothingSelected(parent: AdapterView<*>?) { /* no-op */ }
            }

            saveButton.setOnClickListener {
                crime.title = titleField.text.toString()
                crime.isSolved = solvedCheckBox.isChecked


                thread {
                    CrimeRepository.get().upsertCrime(crime)
                    activity?.runOnUiThread {
                        Toast.makeText(context, "Сохранено", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            backButton.setOnClickListener {
                parentFragmentManager.popBackStack()
            }

            fun checkButton() {
                val isTitleEmpty = titleField.text.toString().isEmpty()
                val isSolved = solvedCheckBox.isChecked
                dateButton.isEnabled = isSolved && !isTitleEmpty
            }

            val titleWatcher = object: TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    crime.title = s.toString()
                }
                override fun afterTextChanged(s: Editable?){}
            }
            titleField.addTextChangedListener(titleWatcher)
            solvedCheckBox.setOnCheckedChangeListener{_, isChecked ->
                crime.isSolved = isChecked
                checkButton()
            }

            checkButton()

            dateButton.setOnClickListener {
                var message: String
                when {
                    titleField.text.toString().isNotEmpty() && solvedCheckBox.isChecked -> {
                        message = "данные готовы к отправке!"
                    }
                    titleField.text.toString().isNotEmpty() -> {
                        message = "Укажите, что преступление раскрыто!"
                    }
                    solvedCheckBox.isChecked -> {
                        message = "Укажите название преступления!"
                    }
                    else -> {
                        message = "Укажите, что преступление раскрыто и его название!"
                    }
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }

            reportButton.setOnClickListener {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, getCrimeReport())
                    putExtra(
                        Intent.EXTRA_SUBJECT,
                        getString(R.string.criminalIntent))
                }.also { intent ->
                    val chooserIntent =
                        Intent.createChooser(
                            intent,
                            getString(R.string.sendCrime))
                    startActivity(chooserIntent)
                }
            }

            suspectButton.setOnClickListener {
                val permission = android.Manifest.permission.READ_CONTACTS

                if (ContextCompat.checkSelfPermission(
                    requireContext(),permission
                ) == PackageManager.PERMISSION_GRANTED)
                {
                    openContacts()
                }
                else
                {
                    requestPermissions(arrayOf(permission), REQUEST_CONTACTS_PERMISSION_PICK)
                }
            }



            callSuspectButton.setOnClickListener {
                if (crime.suspectPhoneId.isBlank()) {
                    Toast.makeText(
                        context,
                        getString(R.string.crime_call_no_number),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                val permission = android.Manifest.permission.READ_CONTACTS
                if (ContextCompat.checkSelfPermission(
                        requireContext(), permission
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    dialSuspect(crime.suspectPhoneId)
                } else {
                    requestPermissions(arrayOf(permission), REQUEST_CONTACTS_PERMISSION_CALL)
                }
            }
        }

        override fun onActivityResult(
            requestCode: Int,
            resultCode: Int,
            data: Intent?
        ) {
            super.onActivityResult(requestCode, resultCode, data)

            when {
                resultCode != Activity.RESULT_OK -> return

                requestCode == REQUEST_CONTACT && data != null -> {
                    val contactUri = data.data ?: return

                    val queryFields = arrayOf(
                        ContactsContract.Contacts.DISPLAY_NAME,
                        ContactsContract.Contacts._ID
                    )

                    val cursor = requireActivity().contentResolver.query(
                        contactUri,
                        queryFields,
                        null, null, null
                    )

                    cursor?.use {
                        if (it.count == 0) return
                        it.moveToFirst()
                        val suspect = it.getString(0)

                        crime.suspect = suspect
                        crime.suspectPhoneId = it.getString(1)

                        thread {
                            CrimeRepository.get().upsertCrime(crime)
                        }

                        updateUI()
                    }
                }
            }
        }

        private fun updateUI() {
            if (crime.suspect.isNotBlank()) {
                suspectButton.text = crime.suspect
            } else {
                suspectButton.text = getString(R.string.suspectBtn)
            }
        }

        override fun onRequestPermissionsResult(
            requestCode: Int,
            permissions: Array<out String>,
            grantResults: IntArray
        ) {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults)

            if (requestCode == REQUEST_CONTACTS_PERMISSION_PICK) {
                if (grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED
                )
                {
                    openContacts()
                }
                else {
                    Toast.makeText(
                        context,
                        getString(R.string.crime_call_no_permission),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            else if (requestCode == REQUEST_CONTACTS_PERMISSION_CALL)
            {
                if (grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED &&
                    crime.suspectPhoneId.isNotBlank()
                ) {
                    dialSuspect(crime.suspectPhoneId)
                } else {
                    Toast.makeText(
                        context,
                        getString(R.string.crime_call_no_permission),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

        }

        fun getCrimeReport(): String {
            val solvedString = if (crime.isSolved) {
                getString(R.string.solved)
            } else {
                getString(R.string.notSolved)
            }

            val dateString =
                DateFormat.format(DATE_FORMAT, crime.date).toString()

            val suspect = if (crime.suspect.isBlank()) {
                getString(R.string.noSuspect)
            } else {
                getString(R.string.suspect, crime.suspect)
            }

            return getString(
                R.string.discovery,
                crime.title,
                dateString,
                solvedString,
                suspect
            )
        }
        fun dialSuspect(contactId: String)
        {


            val phoneQueryFields = arrayOf(
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )

            val whereClause =
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?"
            val whereArgs = arrayOf(contactId)

            val phoneCursor = requireActivity().contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                phoneQueryFields,
                whereClause,
                whereArgs,
                null
            )

            phoneCursor?.use {
                if (it.count == 0) {
                    Toast.makeText(
                        context,
                        getString(R.string.crime_call_no_number),
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }

                it.moveToFirst()
                val phoneNumber = it.getString(0)

                val phoneUri = Uri.parse("tel:$phoneNumber")

                val dialIntent = Intent(Intent.ACTION_DIAL, phoneUri)
                startActivity(dialIntent)
            }
        }

        companion object {
            private const val ARG_CRIME_ID = "crime_id"

            fun newInstance(crimeId: UUID): FragmentCrime = FragmentCrime().apply {
                arguments = Bundle().apply { putSerializable(ARG_CRIME_ID, crimeId) }
            }
        }


    }

}