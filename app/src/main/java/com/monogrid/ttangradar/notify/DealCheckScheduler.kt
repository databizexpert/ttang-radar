package com.monogrid.ttangradar.notify

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.monogrid.ttangradar.data.NotificationSettings
import java.util.concurrent.TimeUnit

/**
 * 리포팅 주기 설정에 따라 WorkManager 주기 작업을 등록/갱신/취소한다.
 *  · "끄기" → 기존 작업 취소
 *  · 그 외   → PeriodicWorkRequest(주기 분) 로 고유 작업(UNIQUE_WORK_NAME) 등록
 *
 * [forceUpdate]
 *  · false (앱 시작 시): 이미 예약된 작업이 있으면 그대로 유지(KEEP) — 앱을 열 때마다 다음 알림 시각이 밀리지 않게 함
 *  · true  (설정 변경 시): 주기가 바뀌었을 수 있으므로 작업을 새 사양으로 갱신(UPDATE)
 */
object DealCheckScheduler {

    const val UNIQUE_WORK_NAME = "ttangradar_deal_check"

    fun apply(context: Context, forceUpdate: Boolean = false) {
        val appContext = context.applicationContext
        val settings = NotificationSettings(appContext)
        val workManager = WorkManager.getInstance(appContext)

        val minutes = settings.interval.minutes
        if (minutes == null) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val request = PeriodicWorkRequestBuilder<DealCheckWorker>(minutes, TimeUnit.MINUTES)
            .setInitialDelay(minutes, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .addTag(UNIQUE_WORK_NAME)
            .build()

        val policy = if (forceUpdate) {
            ExistingPeriodicWorkPolicy.UPDATE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }

        workManager.enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, policy, request)
    }
}
