package com.monogrid.ttangradar.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.monogrid.ttangradar.data.DealRepository
import com.monogrid.ttangradar.data.NotificationSettings

/**
 * WorkManager 주기 작업: FEED_URL 을 확인해 새 딜이 있으면 로컬 알림을 띄운다.
 *
 *  · 리포팅 주기가 "끄기"면 아무 것도 하지 않는다.
 *  · 방해 금지 시간대(자정 걸침 포함)에는 피드 확인·알림을 모두 건너뛴다.
 *    → 시간대가 끝난 뒤 첫 주기 실행에서 그동안 새로 등록된 딜을 모아서 알린다.
 *  · 네트워크 오류 등으로 피드를 못 불러오면 다음 주기에 다시 시도한다.
 */
class DealCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val settings = NotificationSettings(context)

        if (!settings.isReportingEnabled) {
            return Result.success(workDataOf(KEY_RESULT to "disabled"))
        }
        if (settings.isInDoNotDisturbNow()) {
            return Result.success(workDataOf(KEY_RESULT to "do_not_disturb"))
        }

        val deals = DealRepository(context).fetchRemoteOnly()
            ?: return Result.success(workDataOf(KEY_RESULT to "fetch_failed"))

        val newDeals = DealNotifier.processDeals(context, deals)
        return Result.success(workDataOf(KEY_RESULT to "checked", KEY_NEW_DEALS to newDeals.size))
    }

    companion object {
        const val KEY_RESULT = "result"
        const val KEY_NEW_DEALS = "new_deals"
    }
}
