package com.monogrid.ttangradar

import android.app.Application
import com.google.android.gms.ads.MobileAds
import com.monogrid.ttangradar.notify.DealCheckScheduler
import com.monogrid.ttangradar.notify.DealNotifier

/**
 * 땡처리 레이더 Application.
 * 앱 시작 시 Google Mobile Ads SDK(AdMob)를 1회 초기화한다.
 *
 * 참고: 광고 단위 ID 가 Google 공식 "테스트 ID"(기본값)이면
 * 어느 기기·에뮬레이터에서나 자동으로 테스트 광고가 표시된다.
 */
class TtangRadarApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // ★ AdMob 초기화 — 매니페스트의 com.google.android.gms.ads.APPLICATION_ID 사용
        MobileAds.initialize(this) {
            // 초기화 완료 콜백 (필요 시 여기서 광고 미리 로드)
        }

        // 알림 채널 생성 + 저장된 리포팅 주기 설정으로 WorkManager 주기 작업 반영
        DealNotifier.ensureChannel(this)
        DealCheckScheduler.apply(this)
    }
}
