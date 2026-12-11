package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object AdMobConfig {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_REWARDED_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    val appId: String get() = BuildConfig.ADMOB_APP_ID
    val bannerUnitId: String get() = BuildConfig.ADMOB_BANNER_UNIT_ID
    val rewardedUnitId: String get() = BuildConfig.ADMOB_REWARDED_UNIT_ID

    val isUsingTestIds: Boolean
        get() = isUsingOfficialTestIds(appId, bannerUnitId, rewardedUnitId)

    fun isUsingOfficialTestIds(
        appId: String,
        bannerUnitId: String,
        rewardedUnitId: String
    ): Boolean {
        return appId == TEST_APP_ID ||
            bannerUnitId == TEST_BANNER_UNIT_ID ||
            rewardedUnitId == TEST_REWARDED_UNIT_ID
    }

    /**
     * Policy-enforced gate controlling whether an Adaptive Banner may render.
     * Banners never render if consent does not permit ad requests or while a 24h Ad-Free Pass is active.
     */
    fun shouldRenderBanner(
        canRequestAds: Boolean,
        isAdFreeActive: Boolean
    ): Boolean = canRequestAds && !isAdFreeActive
}

enum class RewardedPerkType(
    val title: String,
    val grantedMessage: String
) {
    STREAK_SHIELD(
        title = "Streak Shield",
        grantedMessage = "+1 Streak Shield added! It will automatically protect your streak if you miss 1 morning."
    ),
    AD_FREE_24H(
        title = "24-Hour Ad-Free Pass",
        grantedMessage = "Ad-Free Pass active! Banners are hidden across Morrow for the next 24 hours."
    )
}

enum class RewardedAdUiState {
    IDLE,
    LOADING,
    READY,
    SHOWING,
    UNAVAILABLE
}

data class AdMonetizationState(
    val consentChecked: Boolean = false,
    val canRequestAds: Boolean = false,
    val isPrivacyOptionsRequired: Boolean = false,
    val consentStatusLabel: String = "Checking privacy settings…",
    val sdkInitialized: Boolean = false,
    val rewardedStatus: RewardedAdUiState = RewardedAdUiState.IDLE,
    val isUsingTestAds: Boolean = AdMobConfig.isUsingTestIds
)

/**
 * Policy-compliant Google Mobile Ads + UMP Consent coordinator for Morrow.
 *
 * Strictly scoped to non-critical main app surfaces (Missions, Routine, Settings).
 * Never invoked from AlarmRingActivity, AlarmForegroundService, or lock-screen flows.
 */
object MorrowAdMobManager {
    private const val TAG = "MorrowAdMob"

    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val isMobileAdsInitialized = AtomicBoolean(false)
    private val isLoadingRewarded = AtomicBoolean(false)

    @Volatile
    private var preloadedRewardedAd: RewardedAd? = null

    private val _state = MutableStateFlow(AdMonetizationState())
    val state: StateFlow<AdMonetizationState> = _state.asStateFlow()

    fun gatherConsentAndInitialize(activity: Activity) {
        val appContext = activity.applicationContext
        val consentInfo = try {
            UserMessagingPlatform.getConsentInformation(activity)
        } catch (t: Throwable) {
            Log.w(TAG, "UMP unavailable in this environment: ${t.message}")
            _state.update {
                it.copy(
                    consentChecked = true,
                    canRequestAds = false,
                    isPrivacyOptionsRequired = false,
                    consentStatusLabel = "Privacy service unavailable"
                )
            }
            return
        }

        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                if (activity.isFinishing || activity.isDestroyed) return@requestConsentInfoUpdate
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.w(TAG, "UMP consent form notice: ${formError.message}")
                    }
                    syncConsentState(consentInfo)
                    if (consentInfo.canRequestAds()) {
                        initializeMobileAdsIfAllowed(appContext)
                    }
                }
            },
            { requestError ->
                Log.w(TAG, "UMP consent update failed (likely offline): ${requestError.message}")
                syncConsentState(consentInfo)
                if (consentInfo.canRequestAds()) {
                    initializeMobileAdsIfAllowed(appContext)
                }
            }
        )

        // Immediately honor previously cached consent so returning users don't wait unnecessarily
        if (consentInfo.canRequestAds()) {
            syncConsentState(consentInfo)
            initializeMobileAdsIfAllowed(appContext)
        }
    }

    fun showPrivacyOptionsForm(
        activity: Activity,
        onFinished: (shownForm: Boolean, errorMessage: String?) -> Unit
    ) {
        val consentInfo = try {
            UserMessagingPlatform.getConsentInformation(activity)
        } catch (_: Throwable) {
            onFinished(false, null)
            return
        }

        val required = consentInfo.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (!required) {
            syncConsentState(consentInfo)
            onFinished(false, null)
            return
        }

        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            syncConsentState(consentInfo)
            if (consentInfo.canRequestAds()) {
                initializeMobileAdsIfAllowed(activity.applicationContext)
            }
            onFinished(true, formError?.message)
        }
    }

    private fun syncConsentState(consentInfo: ConsentInformation) {
        val canRequest = consentInfo.canRequestAds()
        val privacyRequired = consentInfo.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        val label = when (consentInfo.consentStatus) {
            ConsentInformation.ConsentStatus.OBTAINED -> "Consent recorded"
            ConsentInformation.ConsentStatus.NOT_REQUIRED -> "Not required in your region"
            ConsentInformation.ConsentStatus.REQUIRED -> "Privacy choice needed"
            else -> if (canRequest) "Ready" else "Pending connection"
        }

        _state.update {
            it.copy(
                consentChecked = true,
                canRequestAds = canRequest,
                isPrivacyOptionsRequired = privacyRequired,
                consentStatusLabel = label
            )
        }
    }

    private fun initializeMobileAdsIfAllowed(appContext: Context) {
        if (!isMobileAdsInitialized.compareAndSet(false, true)) {
            if (preloadedRewardedAd == null) {
                preloadRewardedAd(appContext)
            }
            return
        }

        backgroundScope.launch {
            try {
                val requestConfig = RequestConfiguration.Builder()
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
                    .build()
                MobileAds.setRequestConfiguration(requestConfig)
                MobileAds.initialize(appContext) {
                    _state.update { it.copy(sdkInitialized = true) }
                    preloadRewardedAd(appContext)
                }
            } catch (t: Throwable) {
                isMobileAdsInitialized.set(false)
                Log.w(TAG, "MobileAds initialization failed: ${t.message}")
            }
        }
    }

    fun preloadRewardedAd(
        context: Context,
        onLoaded: ((RewardedAd?) -> Unit)? = null
    ) {
        if (!_state.value.canRequestAds) {
            onLoaded?.invoke(null)
            return
        }
        val existing = preloadedRewardedAd
        if (existing != null) {
            _state.update { it.copy(rewardedStatus = RewardedAdUiState.READY) }
            onLoaded?.invoke(existing)
            return
        }
        if (!isLoadingRewarded.compareAndSet(false, true)) {
            return
        }

        _state.update { it.copy(rewardedStatus = RewardedAdUiState.LOADING) }
        val appContext = context.applicationContext

        mainHandler.post {
            try {
                RewardedAd.load(
                    appContext,
                    AdMobConfig.rewardedUnitId,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            preloadedRewardedAd = ad
                            isLoadingRewarded.set(false)
                            _state.update { it.copy(rewardedStatus = RewardedAdUiState.READY) }
                            onLoaded?.invoke(ad)
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            preloadedRewardedAd = null
                            isLoadingRewarded.set(false)
                            Log.w(TAG, "Rewarded ad failed to load: ${error.message}")
                            _state.update { it.copy(rewardedStatus = RewardedAdUiState.UNAVAILABLE) }
                            onLoaded?.invoke(null)
                        }
                    }
                )
            } catch (t: Throwable) {
                isLoadingRewarded.set(false)
                Log.w(TAG, "Rewarded ad load error: ${t.message}")
                _state.update { it.copy(rewardedStatus = RewardedAdUiState.UNAVAILABLE) }
                onLoaded?.invoke(null)
            }
        }
    }

    fun showRewardedAd(
        activity: Activity,
        perkType: RewardedPerkType,
        onEarned: (RewardedPerkType) -> Unit,
        onMessage: (String) -> Unit
    ) {
        if (!_state.value.canRequestAds) {
            onMessage("Connect to the internet and accept privacy settings to watch an optional ad.")
            return
        }

        val readyAd = preloadedRewardedAd
        if (readyAd != null) {
            presentRewardedAd(activity, readyAd, perkType, onEarned, onMessage)
            return
        }

        // Load on demand when user explicitly taps the perk button
        preloadRewardedAd(activity.applicationContext) { loadedAd ->
            if (loadedAd != null && !activity.isFinishing && !activity.isDestroyed) {
                presentRewardedAd(activity, loadedAd, perkType, onEarned, onMessage)
            } else {
                onMessage("Couldn't load a test ad right now. Check your connection and try again.")
            }
        }
    }

    private fun presentRewardedAd(
        activity: Activity,
        ad: RewardedAd,
        perkType: RewardedPerkType,
        onEarned: (RewardedPerkType) -> Unit,
        onMessage: (String) -> Unit
    ) {
        preloadedRewardedAd = null
        var earnedReward = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _state.update { it.copy(rewardedStatus = RewardedAdUiState.SHOWING) }
            }

            override fun onAdDismissedFullScreenContent() {
                _state.update { it.copy(rewardedStatus = RewardedAdUiState.IDLE) }
                if (!earnedReward) {
                    onMessage("Ad closed early — finish the full ad to earn ${perkType.title}.")
                }
                preloadRewardedAd(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                _state.update { it.copy(rewardedStatus = RewardedAdUiState.UNAVAILABLE) }
                onMessage("Ad couldn't open right now. Please try again in a moment.")
                preloadRewardedAd(activity.applicationContext)
            }
        }

        mainHandler.post {
            if (activity.isFinishing || activity.isDestroyed) return@post
            ad.show(activity) {
                earnedReward = true
                onEarned(perkType)
            }
        }
    }
}
