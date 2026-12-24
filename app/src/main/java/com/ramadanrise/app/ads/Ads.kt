package com.ramadanrise.app.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.ramadanrise.app.BuildConfig
import com.ramadanrise.app.data.Repo
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AdMob with Google's consent form (required for UK/EEA users).
 *
 * House rules, stricter than AdMob's: banners only on the Timetable and Tools tabs (never
 * near the check-in buttons), and an interstitial only when leaving a calculator, at most
 * 3 a day, 4 minutes apart, and never on the day the app was installed.
 */
object Ads {
    private const val TAG = "Ads"
    private const val MAX_PER_DAY = 3
    private const val MIN_GAP_MS = 4 * 60_000L

    var ready by mutableStateOf(false)
        private set

    private val started = AtomicBoolean(false)
    private var interstitial: InterstitialAd? = null
    private var loading = false

    fun consent(ctx: Context): ConsentInformation = UserMessagingPlatform.getConsentInformation(ctx)

    /** Call from the activity's onCreate. Shows the consent form only where the law needs it. */
    fun start(activity: Activity) {
        val info = consent(activity)
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Consent form: ${error.message}")
                    if (info.canRequestAds()) initialise(activity)
                }
            },
            { error ->
                Log.w(TAG, "Consent info: ${error.message}")
                if (info.canRequestAds()) initialise(activity)
            },
        )
        // Consent from a previous session lets ads start straight away.
        if (info.canRequestAds()) initialise(activity)
    }

    fun privacyOptionsRequired(ctx: Context): Boolean =
        consent(ctx).privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w(TAG, "Privacy options: ${error.message}")
        }
    }

    private fun initialise(activity: Activity) {
        if (!started.compareAndSet(false, true)) return
        val app = activity.applicationContext
        Thread {
            MobileAds.initialize(app) {
                activity.runOnUiThread {
                    ready = true
                    preload(app)
                }
            }
        }.start()
    }

    private fun preload(ctx: Context) {
        if (loading || interstitial != null) return
        loading = true
        InterstitialAd.load(
            ctx, BuildConfig.ADMOB_INTERSTITIAL_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    loading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    loading = false
                }
            },
        )
    }

    /** Shows an interstitial if every house rule allows it. Call when leaving a calculator. */
    fun maybeShowInterstitial(activity: Activity) {
        val ad = interstitial ?: return
        if (!ready) return
        val today = LocalDate.now().toEpochDay()
        if (Repo.installDay == today) return
        val countDay = Repo.getLong("adDay")
        val count = if (countDay == today) Repo.getInt("adCount") else 0
        if (count >= MAX_PER_DAY) return
        if (System.currentTimeMillis() - Repo.getLong("adLast") < MIN_GAP_MS) return

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                preload(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null
                preload(activity.applicationContext)
            }
        }
        Repo.putLong("adDay", today)
        Repo.putInt("adCount", count + 1)
        Repo.putLong("adLast", System.currentTimeMillis())
        ad.show(activity)
    }
}

/** An anchored adaptive banner. Renders nothing until ads are initialised (and consented). */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    if (!Ads.ready) return
    val density = LocalDensity.current
    val widthDp = with(density) { LocalWindowInfo.current.containerSize.width.toDp().value.toInt() }
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            AdView(ctx).apply {
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp))
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() },
    )
}
