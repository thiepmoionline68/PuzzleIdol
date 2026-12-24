package com.ls.entertainment.puzzleidol.ui.streak

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.DialogStreakBinding
import com.ls.entertainment.puzzleidol.databinding.ItemStreakDayBinding
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class StreakDialogFragment : DialogFragment(R.layout.dialog_streak) {
    private val viewModel: StreakViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = DialogStreakBinding.bind(view)
        dialog?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        if (savedInstanceState == null) {
            view.scaleX = 0.7f
            view.scaleY = 0.7f
            view.animate().scaleX(1f).scaleY(1f).setDuration(300)
                .setInterpolator(OvershootInterpolator())
        }
        val cells = with(binding) { listOf(day1, day2, day3, day4, day5, day6, day7) }
        binding.day7.icon.setImageResource(R.drawable.ic_chest)

        collectWhenStarted(viewModel.uiState) { state ->
            val data = (state as? UiState.Success)?.data
            binding.button.isEnabled = state !is UiState.Loading
            binding.button.setOnClickListener { dismiss() }
            if (data == null) return@collectWhenStarted
            binding.title.text =
                if (data.streak == 0) getString(R.string.streak_none)
                else resources.getQuantityString(R.plurals.streak_title, data.streak, data.streak)
            data.days.forEachIndexed { index, day -> cells[index].show(index + 1, day) }
            binding.hint.setText(
                when {
                    data.streak == 0 -> R.string.streak_hint_start
                    data.wonToday -> R.string.streak_hint_tomorrow
                    else -> R.string.streak_hint_keep
                }
            )
            if (data.claimable > 0) {
                binding.button.text = resources.getQuantityString(R.plurals.claim, data.claimable, data.claimable)
                binding.button.setOnClickListener {
                    // Before claiming: Home must hold the old balance until the coins land on it.
                    setFragmentResult(CLAIMED, bundleOf(CLAIMED to data.claimable))
                    viewModel.claim()
                    dismiss()
                }
            } else {
                binding.button.setText(R.string.close_caps)
            }
        }
    }

    private fun ItemStreakDayBinding.show(number: Int, day: StreakDay) {
        label.text = getString(
            if (day.state == DayState.CLAIMED) R.string.day_claimed else R.string.day_number, number,
        )
        reward.text = getString(R.string.reward, day.reward)
        root.setBackgroundResource(
            when (day.state) {
                DayState.CLAIMED -> R.drawable.bg_day_claimed
                DayState.READY -> R.drawable.bg_day_ready
                DayState.FUTURE -> R.drawable.bg_day_future
            }
        )
    }

    companion object {
        /** Result key, and the key of the number of coins in it. */
        const val CLAIMED = "streak_claimed"
    }
}
