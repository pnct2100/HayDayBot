package com.haydaybot.ui

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.haydaybot.R
import com.haydaybot.service.BotAccessibilityService
import com.haydaybot.utils.TemplateConfigStore
import java.io.File

class TemplateConfigActivity : AppCompatActivity() {

    private lateinit var categorySpinner: Spinner
    private lateinit var sequenceInput: EditText
    private lateinit var sequenceSaveButton: Button
    private lateinit var requiredTemplates: TextView
    private lateinit var importedTemplates: TextView
    private var importCategory = TemplateConfigStore.categories.first().id

    private val imagePicker = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) importImages(importCategory, uris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val padding = (16 * resources.displayMetrics.density).toInt()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }
        val scrollView = ScrollView(this).apply { addView(content) }
        setContentView(scrollView)

        content.addView(text(getString(R.string.template_config_title), 22f))
        content.addView(text(
            getString(R.string.template_config_description),
            14f
        ))

        categorySpinner = Spinner(this)
        categorySpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            TemplateConfigStore.categories.map { it.title }
        )
        content.addView(categorySpinner)

        requiredTemplates = text("", 13f)
        content.addView(requiredTemplates)

        sequenceInput = EditText(this).apply {
            hint = getString(R.string.template_sequence_hint)
            setSingleLine(false)
            minLines = 2
            gravity = Gravity.TOP
        }
        content.addView(sequenceInput, matchWrap())

        sequenceSaveButton = Button(this).apply {
            text = getString(R.string.template_save_sequence)
            setOnClickListener { saveSequence() }
        }
        content.addView(sequenceSaveButton)

        val importButton = Button(this).apply {
            text = getString(R.string.template_import_images)
            setOnClickListener {
                importCategory = selectedCategory().id
                imagePicker.launch(arrayOf("image/*"))
            }
        }
        content.addView(importButton)

        content.addView(text(getString(R.string.template_imported_label), 16f))
        importedTemplates = text("", 13f)
        content.addView(importedTemplates)

        categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: android.view.View?,
                position: Int,
                id: Long,
            ) {
                refreshCategory()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        refreshCategory()
    }

    private fun refreshCategory() {
        val category = selectedCategory()
        requiredTemplates.text = buildString {
            append(getString(R.string.template_required_label)).append('\n')
            append(
                if (category.requiredTemplates.isEmpty()) {
                    getString(R.string.template_custom_names)
                } else {
                    category.requiredTemplates.joinToString(", ")
                }
            )
            if (category.supportsSequence) {
                append('\n').append(getString(R.string.template_sequence_order_note))
            }
        }
        sequenceInput.visibility = if (category.supportsSequence) EditText.VISIBLE else EditText.GONE
        sequenceSaveButton.visibility =
            if (category.supportsSequence) Button.VISIBLE else Button.GONE
        sequenceInput.setText(
            getSharedPreferences("template_configuration", MODE_PRIVATE)
                .getString("steps_${category.id}", "")
        )
        val files = TemplateConfigStore.templateDirectory(this, category.id)
            .listFiles()
            ?.filter { it.isFile && it.extension.equals("png", ignoreCase = true) }
            ?.map { it.nameWithoutExtension }
            .orEmpty()
        importedTemplates.text = if (files.isEmpty()) {
            getString(R.string.template_no_images)
        } else {
            files.joinToString(", ")
        }
    }

    private fun saveSequence() {
        val category = selectedCategory()
        if (!category.supportsSequence) return

        val steps = sequenceInput.text.toString()
            .split(',')
            .map(String::trim)
            .filter(String::isNotEmpty)
        if (steps.any { !it.matches(Regex("[A-Za-z0-9_-]+")) }) {
            Toast.makeText(this, R.string.template_invalid_name, Toast.LENGTH_LONG).show()
            return
        }
        TemplateConfigStore.saveFeatureSteps(this, category.id, steps)
        Toast.makeText(this, R.string.template_sequence_saved, Toast.LENGTH_SHORT).show()
    }

    private fun importImages(category: String, uris: List<Uri>) {
        val directory = TemplateConfigStore.templateDirectory(this, category)
        var imported = 0
        val errors = mutableListOf<String>()
        try {
            if (!directory.exists() && !directory.mkdirs()) {
                error("Không tạo được thư mục ảnh mẫu.")
            }
            for (uri in uris) {
                try {
                    val displayName = displayName(uri)
                    val name = displayName.substringBeforeLast('.', displayName)
                    if (!name.matches(Regex("[A-Za-z0-9_-]+"))) {
                        error("Tên file không hợp lệ: $displayName")
                    }
                    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Không đọc được file: $displayName")
                    if (bytes.size > MAX_IMAGE_BYTES) error("Ảnh quá lớn: $displayName")
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                        error("File không phải ảnh hợp lệ: $displayName")
                    }
                    File(directory, "$name.png").writeBytes(bytes)
                    BotAccessibilityService.instance?.invalidateTemplateCache(category, name)
                    imported++
                } catch (e: Exception) {
                    errors += e.message ?: "Không nhập được ảnh."
                }
            }
        } catch (e: Exception) {
            errors += e.message ?: "Không thể lưu ảnh mẫu."
        }
        refreshCategory()
        val message = buildString {
            append(getString(R.string.template_import_summary, imported))
            if (errors.isNotEmpty()) append('\n').append(errors.joinToString("\n"))
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun displayName(uri: Uri): String =
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "template"

    private fun selectedCategory() =
        TemplateConfigStore.categories[categorySpinner.selectedItemPosition]

    private fun text(value: String, size: Float) = TextView(this).apply {
        text = value
        textSize = size
        setPadding(0, 0, 0, (12 * resources.displayMetrics.density).toInt())
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    companion object {
        private const val MAX_IMAGE_BYTES = 12 * 1024 * 1024
    }
}
