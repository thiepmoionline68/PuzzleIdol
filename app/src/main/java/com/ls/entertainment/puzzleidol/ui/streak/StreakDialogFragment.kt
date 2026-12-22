package com.ls.entertainment.puzzleidol.ui.streak

import android.os.Bundle
import android.view.View
import androidx.fragment.app.DialogFragment
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.DialogStreakBinding

class StreakDialogFragment : DialogFragment(R.layout.dialog_streak) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = DialogStreakBinding.bind(view)
        binding.closeButton.setOnClickListener { dismiss() }
    }
}
