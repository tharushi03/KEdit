package com.example.kedit

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.util.Stack
import kotlinx.coroutines.*
import android.util.Log

class Third_activity : AppCompatActivity() {

    private lateinit var editText: EditText
    private lateinit var saveButton: Button
    private lateinit var undoButton: Button
    private lateinit var redoButton: Button
    private lateinit var copyButton: Button
    private lateinit var pasteButton: Button
    private lateinit var charCountText: TextView
    private lateinit var wordCountText: TextView
    private lateinit var compileButton: Button // Add compile button

    // Add syntax highlighter
    private lateinit var syntaxHighlighter: SyntaxHighlighter

    private var currentFileName: String? = null
    private var isAutoSaveEnabled = true
    private val undoStack = Stack<String>()
    private val redoStack = Stack<String>()
    private var isUserEdit = true
    private var isHighlighting = false // Prevent infinite loops

    // ADB related constants
    private val PHONE_CODE_DIR get() = File(getExternalFilesDir(null), "codes").absolutePath

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_third)

        // Initialize views
        editText = findViewById(R.id.editText)
        saveButton = findViewById(R.id.btnsave)
        undoButton = findViewById(R.id.btnundo)
        redoButton = findViewById(R.id.btnredo)
        copyButton = findViewById(R.id.btncopy)
        pasteButton = findViewById(R.id.button4)
        charCountText = findViewById(R.id.countcharacter)
        wordCountText = findViewById(R.id.countword)
        compileButton = findViewById(R.id.btncompile) // Initialize compile button

        // Initialize syntax highlighter
        syntaxHighlighter = SyntaxHighlighter(editText)

        // Get filename
        currentFileName = intent.getStringExtra("filename")
        if (currentFileName == null) {
            Toast.makeText(this, "No file found", Toast.LENGTH_SHORT).show()
            finish()
            return
        } else {
            // Show a toast with the current file name for debugging
            Toast.makeText(this, "Opened file: $currentFileName", Toast.LENGTH_SHORT).show()
        }

        // Load file content
        loadFileContent(currentFileName!!)

        // Manual Save
        saveButton.setOnClickListener {
            saveFileContent(currentFileName!!, editText.text.toString())
            Toast.makeText(this, "Saved!", Toast.LENGTH_SHORT).show()
        }

        // Compile Button
        compileButton.setOnClickListener {
            compileCode()
        }

        // Copy
        copyButton.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val selectedText = editText.text.substring(editText.selectionStart, editText.selectionEnd)
            if (selectedText.isNotEmpty()) {
                val clip = ClipData.newPlainText("Copied Text", selectedText)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "No text selected", Toast.LENGTH_SHORT).show()
            }
        }

        // Paste
        pasteButton.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            if (clipboard.hasPrimaryClip()) {
                val pasteData = clipboard.primaryClip?.getItemAt(0)?.text
                pasteData?.let {
                    val start = editText.selectionStart.coerceAtLeast(0)
                    val end = editText.selectionEnd.coerceAtLeast(0)
                    editText.text.replace(start.coerceAtMost(end), end.coerceAtLeast(start), it)
                }
            }
        }

        // Undo
        undoButton.setOnClickListener {
            if (undoStack.isNotEmpty()) {
                redoStack.push(editText.text.toString())
                setEditText(undoStack.pop())
            } else {
                Toast.makeText(this, "Nothing to undo", Toast.LENGTH_SHORT).show()
            }
        }

        // Redo
        redoButton.setOnClickListener {
            if (redoStack.isNotEmpty()) {
                undoStack.push(editText.text.toString())
                setEditText(redoStack.pop())
            } else {
                Toast.makeText(this, "Nothing to redo", Toast.LENGTH_SHORT).show()
            }
        }

        // Find the views by their IDs
        val findEditText = findViewById<EditText>(R.id.edit_find)
        val replaceEditText = findViewById<EditText>(R.id.edit_replace)
        val findButton = findViewById<Button>(R.id.btnfind)
        val replaceButton = findViewById<Button>(R.id.btnreplace)

        // Handle Find button click
        findButton.setOnClickListener {
            val findText = findEditText.text.toString()
            if (findText.isEmpty()) {
                Toast.makeText(this, "Enter text to find", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fullText = editText.text.toString()
            val index = fullText.indexOf(findText)

            if (index == -1) {
                Toast.makeText(this, "Text not found", Toast.LENGTH_SHORT).show()
            } else {
                // Select the found text in editText
                editText.requestFocus()
                editText.setSelection(index, index + findText.length)
                Toast.makeText(this, "Found at position $index", Toast.LENGTH_SHORT).show()
            }
        }

        // Handle Replace All button click
        replaceButton.setOnClickListener {
            val findText = findEditText.text.toString()
            val replaceText = replaceEditText.text.toString()

            if (findText.isEmpty()) {
                Toast.makeText(this, "Enter text to find", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val originalText = editText.text.toString()
            // Replace all whole word occurrences (you can customize regex if needed)
            val regex = Regex("\\b${Regex.escape(findText)}\\b")
            val replacedText = regex.replace(originalText, replaceText)

            if (originalText == replacedText) {
                Toast.makeText(this, "No matches found", Toast.LENGTH_SHORT).show()
            } else {
                // Update EditText content and move cursor to end
                editText.setText(replacedText)
                editText.setSelection(replacedText.length)
                Toast.makeText(this, "Replaced all occurrences", Toast.LENGTH_SHORT).show()
            }
        }

        editText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                if (isAutoSaveEnabled && isUserEdit && !isHighlighting) {
                    saveFileContent(currentFileName!!, s.toString())
                }

                val text = s.toString()
                val charCount = text.length
                val wordCount = text.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }.size

                charCountText.text = "Characters: $charCount"
                wordCountText.text = "Words: $wordCount"

                // Apply syntax highlighting without delay - let the highlighter handle performance
                if (isUserEdit && !isHighlighting) {
                    applySyntaxHighlighting()
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                if (isUserEdit && !isHighlighting) {
                    undoStack.push(s.toString())
                    redoStack.clear()
                }
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    // ADB Compilation Functions
    private fun compileCode() {
        val code = editText.text.toString()
        if (code.isEmpty()) {
            Toast.makeText(this, "No code to compile", Toast.LENGTH_SHORT).show()
            return
        }

        // Ensure file is saved before compiling
        saveFileContent(currentFileName!!, code)

        try {
            val codeDir = File(PHONE_CODE_DIR)
            if (!codeDir.exists()) {
                codeDir.mkdirs()
                Log.d("CompileCode", "Created directory: $PHONE_CODE_DIR")
            }

            // Write the main code file using the current filename
            val codeFile = File(codeDir, currentFileName!!)
            codeFile.writeText(code)

            // Create request.txt file containing the filename
            val requestFile = File(codeDir, "request.txt")
            requestFile.writeText(currentFileName!!)

            Toast.makeText(this, "🔄 Compiling ${currentFileName}...", Toast.LENGTH_SHORT).show()

            // Start output monitoring
            startOutputMonitoring(currentFileName!!)

        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun startOutputMonitoring(fileName: String) {
        val nameOnly = fileName.substringBeforeLast(".")
        val outputFileName = "$nameOnly.txt"

        CoroutineScope(Dispatchers.Main).launch {
            repeat(30) {
                delay(4000)
                val outputFile = File(PHONE_CODE_DIR, outputFileName)
                if (outputFile.exists()) {
                    try {
                        val output = outputFile.readText()
                        displayOutput(output, fileName)
                        return@launch
                    } catch (e: Exception) {
                        Toast.makeText(this@Third_activity, "Error reading output", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                }
            }
            Toast.makeText(this@Third_activity, "⏱️ Compilation timeout", Toast.LENGTH_SHORT).show()
        }
    }

    private fun displayOutput(output: String, fileName: String) {
        // You can display this in a dialog or another TextView
        val status = when {
            output.contains("❌") || output.contains("error", ignoreCase = true) -> "🔴 COMPILATION FAILED"
            output.contains("💥") || output.contains("exception", ignoreCase = true) -> "🔴 RUNTIME ERROR"
            else -> "✅ COMPILATION SUCCESSFUL"
        }

        // Show result in a dialog
        android.app.AlertDialog.Builder(this)
            .setTitle("Compilation Result")
            .setMessage("$status:\n\n$output")
            .setPositiveButton("OK", null)
            .show()
    }

    // Improved syntax highlighting function
    private fun applySyntaxHighlighting() {
        if (isHighlighting) return

        currentFileName?.let { fileName ->
            isHighlighting = true

            // Store cursor position and scroll position
            val cursorPosition = editText.selectionStart
            val scrollX = editText.scrollX
            val scrollY = editText.scrollY

            try {
                syntaxHighlighter.applySyntaxHighlighting(fileName)
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Restore cursor and scroll position
            try {
                val textLength = editText.text?.length ?: 0
                val safePosition = cursorPosition.coerceIn(0, textLength)
                editText.setSelection(safePosition)
                editText.scrollTo(scrollX, scrollY)
            } catch (e: Exception) {
                e.printStackTrace()
            }

            isHighlighting = false
        }
    }

    private fun setEditText(text: String) {
        isUserEdit = false
        editText.setText(text)
        editText.setSelection(text.length)
        isUserEdit = true
        // Apply syntax highlighting when setting text programmatically
        applySyntaxHighlighting()
    }

    private fun loadFileContent(fileName: String) {
        try {
            openFileInput(fileName).bufferedReader().use {
                val content = it.readText()
                isAutoSaveEnabled = false
                setEditText(content)
                undoStack.push(content)
                isAutoSaveEnabled = true
                // Apply initial syntax highlighting
                applySyntaxHighlighting()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to load: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun saveFileContent(fileName: String, content: String) {
        try {
            // Ensure .txt is not being forcefully appended
            val correctedName = if (fileName.endsWith(".txt") && !fileName.matches(Regex(".*\\.[a-zA-Z0-9]{1,5}\\.txt$"))) {
                fileName.removeSuffix(".txt")
            } else {
                fileName
            }

            openFileOutput(correctedName, MODE_PRIVATE).use {
                it.write(content.toByteArray())
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to save: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}