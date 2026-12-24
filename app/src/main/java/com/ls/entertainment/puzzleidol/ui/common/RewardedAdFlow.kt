package com.ls.entertainment.puzzleidol.ui.common

import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.ads.AdsManager
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

/**
 * Shows a rewarded ad, behind a progress dialog for as long as it is still loading.
 * [onReward] runs only when the ad was watched to the end.
 */
fun Fragment.watchRewardedAd(ads: AdsManager, root: View, onReward: () -> Unit) {
    // Leaving while it loads must not be greeted by an app open ad on top of this one.
    ads.skipNextAppOpen()
    val owner = viewLifecycleOwner
    owner.lifecycleScope.launch {
        var loading: AlertDialog? = null
        val job = coroutineContext.job
        val available = try {
            if (!ads.hasRewarded()) {
                loading = MaterialAlertDialogBuilder(requireContext())
                    .setView(R.layout.dialog_ad_loading)
                    .setNegativeButton(R.string.cancel) { _, _ -> job.cancel() }
                    .setOnCancelListener { job.cancel() }
                    .show()
            }
            ads.awaitRewarded()
        } finally {
            loading?.dismiss()
        }
        if (!available) {
            Snackbar.make(root, R.string.ad_unavailable, Snackbar.LENGTH_LONG).show()
            return@launch
        }
        // Never over another app: wait until this screen is in front again.
        owner.lifecycle.withResumed { ads.rewarded(requireActivity(), onReward) }
    }
}
