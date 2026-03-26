package com.example.contact_view

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.ArrayList

class MainActivity : AppCompatActivity(), ContactAdapter.OnContactActionListener {
    private lateinit var etName: EditText
    private lateinit var etPhone: EditText
    private lateinit var btnSave: Button
    private lateinit var btnShowAll: Button
    private lateinit var ivProfileSelect: ImageView
    private lateinit var recyclerViewRecentContacts: RecyclerView

    private lateinit var contactAdapter: ContactAdapter
    private val contactList = mutableListOf<Contact>()
    private var selectedImageUri: Uri? = null
    
    // For editing
    private var editingPosition: Int = -1
    private var tempEditImageUri: Uri? = null
    private var ivEditDialogRef: ImageView? = null

    private val selectImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            ivProfileSelect.setImageURI(it)
        }
    }

    private val editImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            tempEditImageUri = it
            ivEditDialogRef?.setImageURI(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        etName = findViewById(R.id.etName)
        etPhone = findViewById(R.id.etPhone)
        btnSave = findViewById(R.id.btnSave)
        btnShowAll = findViewById(R.id.btnShowAll)
        ivProfileSelect = findViewById(R.id.ivProfileSelect)
        recyclerViewRecentContacts = findViewById(R.id.recyclerViewRecentContacts)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        contactAdapter = ContactAdapter(contactList, this)
        recyclerViewRecentContacts.layoutManager = LinearLayoutManager(this)
        recyclerViewRecentContacts.adapter = contactAdapter

        findViewById<Button>(R.id.btnSelectImage).setOnClickListener {
            selectImageLauncher.launch("image/*")
        }

        btnSave.setOnClickListener {
            saveContact()
        }

        btnShowAll.setOnClickListener {
            val intent = Intent(this, AllContactsActivity::class.java)
            val bundle = Bundle()
            bundle.putParcelableArrayList("contacts", ArrayList(contactList))
            intent.putExtras(bundle)
            startActivity(intent)
        }
    }

    override fun onRestart() {
        super.onRestart()
        contactList.clear()
        contactAdapter.updateList(ArrayList(contactList))
    }

    private fun saveContact() {
        val name = etName.text.toString().trim()
        val phone = etPhone.text.toString().trim()

        if (name.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val newContact = Contact(name, phone, selectedImageUri?.toString())
        contactList.add(0, newContact)
        contactAdapter.updateList(ArrayList(contactList))
        recyclerViewRecentContacts.scrollToPosition(0)

        Toast.makeText(this, "Contact saved", Toast.LENGTH_SHORT).show()

        etName.text.clear()
        etPhone.text.clear()
        ivProfileSelect.setImageResource(android.R.drawable.ic_menu_camera)
        selectedImageUri = null
    }

    override fun onItemClick(position: Int) {}

    override fun onEditClick(position: Int) {
        editingPosition = position
        val contact = contactList[position]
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
                    contactList[editingPosition] = contact.copy(
                        name = newName, 
                        phone = newPhone, 
                        imageUri = tempEditImageUri?.toString()
                    )
                    contactAdapter.updateList(ArrayList(contactList))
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
        AlertDialog.Builder(this)
            .setTitle("Delete Contact")
            .setMessage("Are you sure you want to delete this contact?")
            .setPositiveButton("Delete") { _, _ ->
                contactList.removeAt(position)
                contactAdapter.updateList(ArrayList(contactList))
                Toast.makeText(this, "Contact deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
