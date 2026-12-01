package vn.edu.vlsc.lab7.ui

import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import vn.edu.vlsc.lab7.R
import vn.edu.vlsc.lab7.data.local.NoteEntity
import vn.edu.vlsc.lab7.databinding.ActivityMainBinding
import vn.edu.vlsc.lab7.viewmodel.NoteViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: NoteViewModel by viewModels()

    private val noteAdapter = NoteAdapter(
        onEditClick = { note -> showEditDialog(note) },
        onDeleteClick = { note -> viewModel.deleteNote(note) }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyWindowInsets()
        setupRecyclerView()
        setupListeners()
        observeNotes()
    }

    private fun applyWindowInsets() {
        val basePadding = resources.displayMetrics.density.let { (16 * it).toInt() }
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left + basePadding,
                systemBars.top + basePadding,
                systemBars.right + basePadding,
                systemBars.bottom + basePadding
            )
            insets
        }
    }

    private fun setupRecyclerView() {
        binding.recyclerNotes.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = noteAdapter
        }
    }

    private fun setupListeners() {
        binding.btnSave.setOnClickListener {
            val title = binding.edtTitle.text.toString().trim()
            val content = binding.edtContent.text.toString().trim()
            if (title.isNotBlank() && content.isNotBlank()) {
                viewModel.addNote(title, content)
                binding.edtTitle.text?.clear()
                binding.edtContent.text?.clear()
            } else {
                Toast.makeText(this, R.string.msg_empty_input, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun observeNotes() {
        // Lắng nghe dữ liệu realtime từ Room DB qua StateFlow
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.notesFlow.collect { notes ->
                    noteAdapter.submitList(notes)
                    binding.tvStatus.text = getString(R.string.status_count, notes.size)
                }
            }
        }
    }

    private fun showEditDialog(note: NoteEntity) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, 0)
        }
        val edtEditTitle = EditText(this).apply {
            hint = getString(R.string.hint_title)
            setText(note.title)
        }
        val edtEditContent = EditText(this).apply {
            hint = getString(R.string.hint_content)
            setText(note.content)
        }
        container.addView(edtEditTitle)
        container.addView(edtEditContent)

        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_edit_title)
            .setView(container)
            .setPositiveButton(R.string.dialog_save) { _, _ ->
                val newTitle = edtEditTitle.text.toString().trim()
                val newContent = edtEditContent.text.toString().trim()
                if (newTitle.isNotBlank() && newContent.isNotBlank()) {
                    viewModel.updateNote(
                        note.copy(
                            title = newTitle,
                            content = newContent,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                }
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }
}
