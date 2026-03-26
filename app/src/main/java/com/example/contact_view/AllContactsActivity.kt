package com.example.contact_view

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.*

// making the comment









class AllContactsActivity : AppCompatActivity(), ContactAdapter.OnContactActionListener {

    private lateinit var etSearch: EditText
    private lateinit var rvAllContacts: RecyclerView
    private lateinit var btnSortAsc: ImageButton
    private lateinit var btnSortDesc: ImageButton
    private lateinit var btnLoadMore: Button

    private lateinit var adapter: ContactAdapter
    private var fullList = mutableListOf<Contact>()
    private var filteredList = mutableListOf<Contact>()

    private var tempEditImageUri: Uri? = null
    private var ivEditDialogRef: ImageView? = null

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) loadContactsFromPhone()
            else Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
        }

    private val editImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            tempEditImageUri = it
            ivEditDialogRef?.setImageURI(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_contacts)

        etSearch = findViewById(R.id.etSearch)
        rvAllContacts = findViewById(R.id.rvAllContacts)
        btnSortAsc = findViewById(R.id.btnSortAsc)
        btnSortDesc = findViewById(R.id.btnSortDesc)
        btnLoadMore = findViewById(R.id.btnLoadMore)

        val initialContacts = intent.getParcelableArrayListExtra<Contact>("contacts") ?: arrayListOf()
        fullList.addAll(initialContacts)
        filteredList.addAll(fullList)

        adapter = ContactAdapter(filteredList, this)
        rvAllContacts.layoutManager = LinearLayoutManager(this)
        rvAllContacts.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filter(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnSortAsc.setOnClickListener { sortList(true) }
        btnSortDesc.setOnClickListener { sortList(false) }
        btnLoadMore.setOnClickListener { checkPermissionAndLoad() }
    }

    private fun filter(text: String) {
        filteredList.clear()
        val query = text.lowercase(Locale.ROOT)
        for (contact in fullList) {
            if (contact.name.lowercase(Locale.ROOT).contains(query) || 
                contact.phone.contains(query)) {
                filteredList.add(contact)
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun sortList(ascending: Boolean) {
        if (ascending) {
            filteredList.sortBy { it.name.lowercase(Locale.ROOT) }
        } else {
            filteredList.sortByDescending { it.name.lowercase(Locale.ROOT) }
        }
        adapter.notifyDataSetChanged()
    }

    private fun checkPermissionAndLoad() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            loadContactsFromPhone()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    private fun loadContactsFromPhone() {
        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            null, null, null, null
        )
        cursor?.use {
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val phoneIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (it.moveToNext()) {
                val name = it.getString(nameIndex) ?: ""
                val phone = it.getString(phoneIndex) ?: ""
                val newContact = Contact(name, phone)
                if (!fullList.any { c -> c.phone == phone }) {
                    fullList.add(newContact)
                }
            }
        }
        filter(etSearch.text.toString())
        Toast.makeText(this, "Contacts Loaded", Toast.LENGTH_SHORT).show()
    }

    override fun onItemClick(position: Int) {}

    override fun onEditClick(position: Int) {
        val contact = filteredList[position]
        val dialogView = LayoutInflater.from(this).inflate(R.layout.activity_dialog_edit_item, null)
        val etEditName = dialogView.findViewById<EditText>(R.id.etEditName)
        val etEditPhone = dialogView.findViewById<EditText>(R.id.etEditPhone)
        ivEditDialogRef = dialogView.findViewById<ImageView>(R.id.ivEditProfile)
        val btnEditSelectImage = dialogView.findViewById<Button>(R.id.btnEditSelectImage)

        etEditName.setText(contact.name)
        etEditPhone.setText(contact.phone)
        tempEditImageUri = contact.imageUri?.let { Uri.parse(it) }

        if (tempEditImageUri != null) {
            ivEditDialogRef?.setImageURI(tempEditImageUri)
        } else {
            ivEditDialogRef?.setImageResource(android.R.drawable.ic_menu_camera)
        }

        btnEditSelectImage.setOnClickListener {
            editImageLauncher.launch("image/*")
        }

        AlertDialog.Builder(this)
            .setTitle("Edit Contact")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val newName = etEditName.text.toString().trim()
                val newPhone = etEditPhone.text.toString().trim()

                if (newName.isNotEmpty() && newPhone.isNotEmpty()) {
                    val updatedContact = contact.copy(
                        name = newName,
                        phone = newPhone,
                        imageUri = tempEditImageUri?.toString()
                    )

                    val indexInFull = fullList.indexOf(contact)
                    if (indexInFull != -1) {
                        fullList[indexInFull] = updatedContact
                    }
                    
                    filteredList[position] = updatedContact
                    adapter.notifyItemChanged(position)
                    Toast.makeText(this, "Contact updated", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Fields cannot be empty", Toast.LENGTH_SHORT).show()
                }
                ivEditDialogRef = null
            }
            .setNegativeButton("Cancel") { _, _ -> ivEditDialogRef = null }
            .setOnCancelListener { ivEditDialogRef = null }
            .show()
    }

    override fun onDeleteClick(position: Int) {
        val contact = filteredList[position]
        AlertDialog.Builder(this)
            .setTitle("Delete Contact")
            .setMessage("Are you sure you want to delete this contact?")
            .setPositiveButton("Delete") { _, _ ->
                fullList.remove(contact)
                filteredList.removeAt(position)
                adapter.notifyItemRemoved(position)
                Toast.makeText(this, "Contact deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
