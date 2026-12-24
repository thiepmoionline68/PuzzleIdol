package com.ls.entertainment.puzzleidol.ads

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Google's consent form (UMP). The SDK keeps the answer; it is never cached here. */
class AdConsent @Inject constructor(@ApplicationContext context: Context) {
    private val information = UserMessagingPlatform.getConsentInformation(context)

    val canRequestAds: Boolean get() = information.canRequestAds()
    val privacyOptionsRequired: Boolean
        get() = information.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    /** [onChange] runs at once with last launch's answer and again when this launch's is known. */
    fun gather(activity: Activity, onChange: () -> Unit) {
        information.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            { UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { onChange() } },
            { onChange() },
        )
        onChange()
    }

    fun showPrivacyOptions(activity: Activity, onClosed: () -> Unit) =
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { onClosed() }
}
