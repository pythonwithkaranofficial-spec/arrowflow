package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.Date

/**
 * Manages AdMob ad lifecycles, caching, preloading, and policy-compliant presentation.
 */
object AdMobManager {
    private const val TAG = "AdMobManager"

    private var isInitialized = false

    // App Open Ad State
    private var appOpenAd: AppOpenAd? = null
    private var isLoadingAppOpenAd = false
    private var appOpenAdLoadTime: Long = 0
    private var isShowingAppOpenAd = false

    // Interstitial Ad State
    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false
    private var lastInterstitialShowTime: Long = 0
    private var levelCompletionsSinceLastAd = 0
    private const val INTERSTITIAL_MIN_INTERVAL_MS = 40_000L // At least 40s between interstitials (Policy rule: no rapid ad spam)
    private const val LEVELS_BETWEEN_INTERSTITIALS = 2 // Show every 2 completed levels

    // Rewarded Ad State
    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false

    fun initialize(context: Context, onInitialized: () -> Unit = {}) {
        if (isInitialized) return
        try {
            MobileAds.initialize(context) { initStatus ->
                Log.d(TAG, "AdMob MobileAds initialized: $initStatus")
                isInitialized = true
                preloadAds(context)
                onInitialized()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize AdMob", e)
        }
    }

    private fun preloadAds(context: Context) {
        loadAppOpenAd(context)
        loadInterstitialAd(context)
        loadRewardedAd(context)
    }

    // ==========================================
    // APP OPEN AD
    // ==========================================

    fun loadAppOpenAd(context: Context) {
        if (isLoadingAppOpenAd || isAppOpenAdAvailable()) return

        isLoadingAppOpenAd = true
        val request = AdRequest.Builder().build()
        AppOpenAd.load(
            context,
            AdMobConstants.APP_OPEN_AD_ID,
            request,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    Log.d(TAG, "AppOpenAd successfully loaded")
                    appOpenAd = ad
                    isLoadingAppOpenAd = false
                    appOpenAdLoadTime = Date().time
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.w(TAG, "AppOpenAd failed to load: ${loadAdError.message}")
                    isLoadingAppOpenAd = false
                    appOpenAd = null
                }
            }
        )
    }

    private fun isAppOpenAdAvailable(): Boolean {
        val wasLoadedRecently = (Date().time - appOpenAdLoadTime) < (4 * 3600 * 1000L) // 4 hours validity
        return appOpenAd != null && wasLoadedRecently
    }

    fun showAppOpenAdIfAvailable(activity: Activity, onAdDismissed: () -> Unit = {}) {
        if (isShowingAppOpenAd) {
            onAdDismissed()
            return
        }

        if (!isAppOpenAdAvailable()) {
            loadAppOpenAd(activity.applicationContext)
            onAdDismissed()
            return
        }

        appOpenAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "AppOpenAd dismissed")
                appOpenAd = null
                isShowingAppOpenAd = false
                loadAppOpenAd(activity.applicationContext)
                onAdDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.e(TAG, "AppOpenAd failed to show: ${adError.message}")
                appOpenAd = null
                isShowingAppOpenAd = false
                loadAppOpenAd(activity.applicationContext)
                onAdDismissed()
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "AppOpenAd showed full screen")
                isShowingAppOpenAd = true
            }
        }

        appOpenAd?.show(activity)
    }

    // ==========================================
    // INTERSTITIAL AD
    // ==========================================

    fun loadInterstitialAd(context: Context) {
        if (isLoadingInterstitial || interstitialAd != null) return

        isLoadingInterstitial = true
        val request = AdRequest.Builder().build()
        InterstitialAd.load(
            context,
            AdMobConstants.INTERSTITIAL_AD_ID,
            request,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    Log.d(TAG, "InterstitialAd loaded")
                    interstitialAd = ad
                    isLoadingInterstitial = false
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.w(TAG, "InterstitialAd failed to load: ${loadAdError.message}")
                    interstitialAd = null
                    isLoadingInterstitial = false
                }
            }
        )
    }

    /**
     * Call this when a level is completed to manage policy-compliant interstitial cadence.
     */
    fun onLevelCompleted(activity: Activity, onFinished: () -> Unit) {
        levelCompletionsSinceLastAd++
        val now = System.currentTimeMillis()
        val timeSinceLast = now - lastInterstitialShowTime

        if (levelCompletionsSinceLastAd >= LEVELS_BETWEEN_INTERSTITIALS && timeSinceLast >= INTERSTITIAL_MIN_INTERVAL_MS) {
            showInterstitialAd(activity, force = false, onAdClosed = {
                levelCompletionsSinceLastAd = 0
                lastInterstitialShowTime = System.currentTimeMillis()
                onFinished()
            })
        } else {
            onFinished()
        }
    }

    fun showInterstitialAd(activity: Activity, force: Boolean = false, onAdClosed: () -> Unit) {
        val ad = interstitialAd
        if (ad == null) {
            loadInterstitialAd(activity.applicationContext)
            onAdClosed()
            return
        }

        val now = System.currentTimeMillis()
        if (!force && (now - lastInterstitialShowTime < INTERSTITIAL_MIN_INTERVAL_MS)) {
            onAdClosed()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Interstitial ad dismissed")
                interstitialAd = null
                lastInterstitialShowTime = System.currentTimeMillis()
                loadInterstitialAd(activity.applicationContext)
                onAdClosed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.e(TAG, "Interstitial ad failed to show: ${adError.message}")
                interstitialAd = null
                loadInterstitialAd(activity.applicationContext)
                onAdClosed()
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Interstitial ad showed")
            }
        }

        ad.show(activity)
    }

    // ==========================================
    // REWARDED AD
    // ==========================================

    fun loadRewardedAd(context: Context) {
        if (isLoadingRewarded || rewardedAd != null) return

        isLoadingRewarded = true
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            AdMobConstants.REWARD_AD_ID,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    Log.d(TAG, "RewardedAd loaded")
                    rewardedAd = ad
                    isLoadingRewarded = false
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.w(TAG, "RewardedAd failed to load: ${loadAdError.message}")
                    rewardedAd = null
                    isLoadingRewarded = false
                }
            }
        )
    }

    fun isRewardedAdReady(): Boolean = rewardedAd != null

    fun showRewardedAd(
        activity: Activity,
        onUserEarnedReward: (RewardItem) -> Unit,
        onAdDismissed: () -> Unit = {}
    ) {
        val ad = rewardedAd
        if (ad == null) {
            // Load for next time and alert user
            loadRewardedAd(activity.applicationContext)
            onAdDismissed()
            return
        }

        var rewardGranted = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Rewarded ad dismissed")
                rewardedAd = null
                loadRewardedAd(activity.applicationContext)
                onAdDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.e(TAG, "Rewarded ad failed to show: ${adError.message}")
                rewardedAd = null
                loadRewardedAd(activity.applicationContext)
                onAdDismissed()
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Rewarded ad showed")
            }
        }

        ad.show(activity) { rewardItem ->
            Log.d(TAG, "User earned reward: ${rewardItem.type} amount=${rewardItem.amount}")
            rewardGranted = true
            onUserEarnedReward(rewardItem)
        }
    }

    // ==========================================
    // NATIVE AD LOADER
    // ==========================================

    fun loadNativeAd(
        context: Context,
        onLoaded: (NativeAd) -> Unit,
        onFailed: (LoadAdError) -> Unit = {}
    ) {
        val adLoader = AdLoader.Builder(context, AdMobConstants.NATIVE_AD_ID)
            .forNativeAd { nativeAd ->
                onLoaded(nativeAd)
            }
            .withAdListener(object : com.google.android.gms.ads.AdListener() {
                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.w(TAG, "Native ad failed to load: ${loadAdError.message}")
                    onFailed(loadAdError)
                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                    .build()
            )
            .build()

        adLoader.loadAd(AdRequest.Builder().build())
    }
}
