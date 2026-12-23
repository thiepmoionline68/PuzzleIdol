package com.ls.entertainment.puzzleidol.ui.webimport

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.data.custom.addressFor
import com.ls.entertainment.puzzleidol.data.custom.searchUrl
import com.ls.entertainment.puzzleidol.databinding.FragmentImportFormBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely

class ImportFormFragment : Fragment(R.layout.fragment_import_form) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentImportFormBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.openButton.setOnClickListener {
            val name = binding.nameInput.text.toString().trim()
            if (name.isEmpty()) {
                binding.nameInput.showError(R.string.import_name_missing)
            } else {
                // Without an address, start from a search for what the collection is about.
                val url = addressFor(binding.urlInput.text.toString()) ?: searchUrl(name)
                navigateSafely(ImportFormFragmentDirections.actionImportFormToWeb(name, url))
            }
        }
    }

    private fun android.widget.EditText.showError(message: Int) {
        error = getString(message)
        requestFocus()
    }
}
