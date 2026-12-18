package com.monogrid.ttangradar.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.monogrid.ttangradar.BuildConfig

/**
 * 전면(Interstitial) 광고 매니저.
 *
 *  · 딜 상세 열기 / 새로고침 같은 "전환 이벤트"가 [BuildConfig.INTERSTITIAL_FREQUENCY]회
 *    (기본 3회) 누적될 때마다 1회만 노출한다. (빈도 제한)
 *  · 광고 단위 ID: BuildConfig.ADMOB_INTERSTITIAL_ID
 *    (기본값은 Google AdMob 공식 테스트 ID, 배포 전 local.properties 에서 교체)
 */
class InterstitialAdManager {

    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var eventCount = 0

    /** 딜 상세 열기·새로고침 시 호출한다. 3회당 1회만 광고를 노출한다. */
    fun onUserEvent(activity: Activity) {
        eventCount += 1
        val shouldShow = eventCount % BuildConfig.INTERSTITIAL_FREQUENCY == 0
        val ad = interstitialAd
        if (shouldShow && ad != null) {
            interstitialAd = null
            ad.show(activity)
        }
        preload(activity.applicationContext)
    }

    /** 다음 노출을 위해 미리 로드해 둔다. */
    fun preload(context: Context) {
        if (interstitialAd != null || isLoading) return
        val appContext = context.applicationContext
        isLoading = true
        InterstitialAd.load(
            appContext,
            BuildConfig.ADMOB_INTERSTITIAL_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoading = false
                    interstitialAd = ad
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            interstitialAd = null
                            preload(appContext)
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            interstitialAd = null
                            preload(appContext)
                        }
                    }
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoading = false
                    interstitialAd = null
                }
            }
        )
    }
}
