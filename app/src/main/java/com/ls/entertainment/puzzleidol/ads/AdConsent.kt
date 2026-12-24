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
        adLog("consent: requesting update, from last launch ${state()}")
        information.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                adLog("consent: updated, ${state()}")
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error == null) adLog("consent: form done or not required, ${state()}")
                    else adWarn("consent: form error ${error.errorCode} ${error.message}")
                    onChange()
                }
            },
            { error ->
                adWarn("consent: update failed ${error.errorCode} ${error.message}")
                onChange()
            },
        )
        onChange()
    }

    private fun status() = when (information.consentStatus) {
        ConsentInformation.ConsentStatus.NOT_REQUIRED -> "NOT_REQUIRED"
        ConsentInformation.ConsentStatus.REQUIRED -> "REQUIRED"
        ConsentInformation.ConsentStatus.OBTAINED -> "OBTAINED"
        else -> "UNKNOWN"
    }

    private fun state() = "status=${status()} canRequestAds=$canRequestAds " +
        "privacyOptionsRequired=$privacyOptionsRequired"

    fun showPrivacyOptions(activity: Activity, onClosed: () -> Unit) =
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error == null) adLog("consent: privacy options closed, ${state()}")
            else adWarn("consent: privacy options error ${error.errorCode} ${error.message}")
            onClosed()
        }
}
