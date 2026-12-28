package com.example.util

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * 노인필수 AdMob 전면광고 ("노인필수_이야기하기_전면광고").
 * 앱이 시작되면 미리 불러 두고, 이야기하기 대화가 1분 이상 이어진 뒤 앱으로 돌아왔을 때
 * 한 번만 보여 준다. 준비된 광고가 없으면 그냥 넘어간다.
 */
object SeniorInterstitialAdManager {
    internal const val PRODUCTION_ADMOB_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-2281115817010682/1700102505"

    private const val TAG = "SeniorInterstitialAd"
    // AdMob 전면광고는 미리 불러 둔 뒤 오래 지나면 만료되므로 넉넉히 55분이 지난 광고는 버린다.
    private const val AD_EXPIRY_MS = 55 * 60 * 1000L
    private const val RETRY_COOLDOWN_MS = 60 * 1000L

    private var interstitialAd: InterstitialAd? = null
    private var loadedAtElapsedMs: Long = 0L
    private var isLoading: Boolean = false
    private var lastFailedAtElapsedMs: Long = 0L

    fun preload(context: Context) {
        if (isLoading) return
        if (!AdMobInitializer.isInitialized.value) return

        val now = SystemClock.elapsedRealtime()
        val loaded = interstitialAd
        if (loaded != null) {
            if (now - loadedAtElapsedMs <= AD_EXPIRY_MS) return
            interstitialAd = null
        }
        if (lastFailedAtElapsedMs != 0L && now - lastFailedAtElapsedMs < RETRY_COOLDOWN_MS) return

        val appContext = context.applicationContext
        isLoading = true
        InterstitialAd.load(
            appContext,
            PRODUCTION_ADMOB_INTERSTITIAL_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoading = false
                    interstitialAd = ad
                    loadedAtElapsedMs = SystemClock.elapsedRealtime()
                    lastFailedAtElapsedMs = 0L
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    isLoading = false
                    interstitialAd = null
                    lastFailedAtElapsedMs = SystemClock.elapsedRealtime()
                    Log.w(TAG, "전면광고 로드 실패: ${adError.code} ${adError.message}")
                }
            }
        )
    }

    /**
     * 준비돼 있고 아직 신선한 전면광고가 있으면 한 번 보여 주고 true를 반환한다.
     * 준비되지 않았으면 다음을 미리 불러 두고 false를 반환한다 (광고 없이 그냥 넘어감).
     */
    fun showIfReady(activity: Activity): Boolean {
        val ad = interstitialAd
        if (ad == null) {
            preload(activity)
            return false
        }
        interstitialAd = null
        val age = SystemClock.elapsedRealtime() - loadedAtElapsedMs
        if (age > AD_EXPIRY_MS) {
            preload(activity)
            return false
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preload(activity)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "전면광고 표시 실패: ${adError.code} ${adError.message}")
                preload(activity)
            }
        }
        return try {
            ad.show(activity)
            true
        } catch (e: Exception) {
            Log.w(TAG, "전면광고 표시 중 오류", e)
            preload(activity)
            false
        }
    }
}
