package com.example.kedit

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class Second_activity : AppCompatActivity() {

    private lateinit var createButton: Button
    private lateinit var filesListView: ListView
    private lateinit var filesAdapter: ArrayAdapter<String>


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_second)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        createButton = findViewById(R.id.btncreate)
        filesListView = findViewById(R.id.filesListView)

        filesAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf())
        filesListView.adapter = filesAdapter

        loadSavedFiles()

        filesListView.setOnItemClickListener { _, _, position, _ ->
            val selectedFile = filesAdapter.getItem(position)
            if (selectedFile != null) {
                openFileInThirdActivity(selectedFile)
            }
        }

        filesListView.setOnItemLongClickListener { _, _, position, _ ->
            val selectedFile = filesAdapter.getItem(position)
            if (selectedFile != null) {
                showDeleteConfirmationDialog(selectedFile)
            }
            true
        }

        createButton.setOnClickListener {
            showCreateFileDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        loadSavedFiles()
    }

    private fun showCreateFileDialog() {
        val filenameInput = EditText(this).apply {
            hint = "Enter file name"
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Create Project")
            .setView(filenameInput)
            .setPositiveButton("Create", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val enteredName = filenameInput.text.toString().trim()

            if (enteredName.isBlank()) {
                Toast.makeText(this, "Name cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val cleanedName = enteredName.replace(Regex("""\s+\."""), ".")
            val fileName = if (cleanedName.contains(".")) {
                cleanedName
            } else {
                "$cleanedName.txt"
            }

            createNewFile(fileName, dialog)
        }
    }


    private fun createNewFile(fileName: String, dialog: AlertDialog) {
        val projectContent = "" // Placeholder for content

        try {
            openFileOutput(fileName, Context.MODE_PRIVATE).use { output ->
                output.write(projectContent.toByteArray())
            }

            Toast.makeText(this, "Created: $fileName", Toast.LENGTH_SHORT).show()
            dialog.dismiss()

            loadSavedFiles()
            openFileInThirdActivity(fileName)

        } catch (e: Exception) {
            Toast.makeText(this, "Error saving file: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadSavedFiles() {
        try {
            val savedFiles = fileList().toList()
            filesAdapter.clear()
            filesAdapter.addAll(savedFiles)
            filesAdapter.notifyDataSetChanged()
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to load files", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openFileInThirdActivity(fileName: String) {
        val intent = Intent(this, Third_activity::class.java)
        intent.putExtra("filename", fileName)
        startActivity(intent)
    }

    private fun showDeleteConfirmationDialog(fileName: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete File")
            .setMessage("Are you sure you want to delete \"$fileName\"?")
            .setPositiveButton("Delete") { _, _ ->
                deleteFileAndRefresh(fileName)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteFileAndRefresh(fileName: String) {
        val deleted = deleteFile(fileName)

        if (deleted) {
            Toast.makeText(this, "Deleted: $fileName", Toast.LENGTH_SHORT).show()
            loadSavedFiles()
        } else {
            Toast.makeText(this, "Failed to delete: $fileName", Toast.LENGTH_SHORT).show()
        }
    }
}
