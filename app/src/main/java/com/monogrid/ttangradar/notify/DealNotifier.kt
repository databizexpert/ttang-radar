package com.monogrid.ttangradar.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.monogrid.ttangradar.MainActivity
import com.monogrid.ttangradar.R
import com.monogrid.ttangradar.data.Deal

/**
 * 새 딜 로컬 알림(NotificationCompat) 생성·발송 + 이미 알린 딜 id 관리.
 *  · 알림 채널: "새 땡처리 딜 알림" (IMPORTANCE_DEFAULT)
 *  · 처음 확인된 피드는 "기준선"으로만 저장하고 알림을 보내지 않는다 (첫 설치 직후 20건 폭탄 방지)
 *  · 그 이후 피드에 새 id 가 등장하면 1건의 요약 알림으로 알린다.
 */
object DealNotifier {

    const val CHANNEL_ID = "ttangradar_new_deals"
    private const val CHANNEL_NAME = "새 땡처리 딜 알림"
    private const val CHANNEL_DESCRIPTION = "새로운 땡처리 딜이 등록되면 알려드립니다."
    private const val NOTIFICATION_ID = 2001

    private const val PREFS_NAME = "ttangradar_notify_state"
    private const val KEY_SEEN_IDS = "seen_deal_ids"
    private const val MAX_SEEN_IDS = 800

    /** 알림 채널 생성 (O 이상). Application.onCreate 및 워커에서 호출해도 안전(idempotent). */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = CHANNEL_DESCRIPTION
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * 피드에서 받은 딜 목록을 기준선(이미 본 딜 id)과 비교해 새 딜이 있으면 알림을 보낸다.
     * @return 이번에 새로 알린 딜 목록
     */
    fun processDeals(context: Context, deals: List<Deal>): List<Deal> {
        if (deals.isEmpty()) return emptyList()
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val currentIds = deals.map { it.id }.toSet()
        val previous = prefs.getStringSet(KEY_SEEN_IDS, null)

        // 첫 확인: 기준선만 저장하고 알림 없음
        if (previous == null) {
            prefs.edit().putStringSet(KEY_SEEN_IDS, currentIds).apply()
            return emptyList()
        }

        val seen = previous.toMutableSet()
        val newDeals = deals.filter { it.id !in seen }

        if (seen.size + newDeals.size > MAX_SEEN_IDS) {
            // 오래된 id 정리: 현재 피드에 있는 id 는 유지
            seen.retainAll(currentIds)
        }
        seen.addAll(currentIds)
        prefs.edit().putStringSet(KEY_SEEN_IDS, seen).apply()

        if (newDeals.isNotEmpty()) {
            notifyNewDeals(appContext, newDeals)
        }
        return newDeals
    }

    private fun notifyNewDeals(context: Context, newDeals: List<Deal>) {
        ensureChannel(context)

        val notificationManager = NotificationManagerCompat.from(context)
        if (!notificationManager.areNotificationsEnabled()) return

        val first = newDeals.first()
        val title = if (newDeals.size == 1) {
            "새 땡처리 딜이 떴어요!"
        } else {
            "새 땡처리 딜 ${newDeals.size}건이 떴어요!"
        }
        val summary = buildString {
            append(first.title)
            if (first.dealPrice.isNotBlank()) append(" · ").append(first.dealPrice)
            if (newDeals.size > 1) append(" 외 ").append(newDeals.size - 1).append("건")
        }
        val bigText = newDeals.take(5).joinToString("\n") { deal ->
            val price = if (deal.dealPrice.isNotBlank()) " · ${deal.dealPrice}" else ""
            "• ${deal.title}$price"
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_deal)
            .setContentTitle(title)
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Android 13+ POST_NOTIFICATIONS 권한이 없는 경우 — 조용히 무시
        }
    }
}
