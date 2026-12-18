package com.monogrid.ttangradar.data

import android.content.Context
import java.util.Calendar
import java.util.Locale

/** 새 딜 리포팅 주기. minutes == null 이면 "끄기". */
enum class ReportInterval(val key: String, val label: String, val minutes: Long?) {
    MIN30("30m", "30분", 30L),
    HOUR1("1h", "1시간", 60L),
    HOUR3("3h", "3시간", 180L),
    HOUR6("6h", "6시간", 360L),
    OFF("off", "끄기", null);

    companion object {
        val DEFAULT: ReportInterval = HOUR1
        fun fromKey(key: String?): ReportInterval = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/**
 * 알림/리포팅 설정 (SharedPreferences 저장).
 *  · 리포팅 주기: 30분 / 1시간(기본) / 3시간 / 6시간 / 끄기
 *  · 방해 금지 시간대: ON/OFF + 시작 시각 ~ 종료 시각 (자정 걸침 지원, 예: 23:00~07:00)
 */
class NotificationSettings(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var interval: ReportInterval
        get() = ReportInterval.fromKey(prefs.getString(KEY_INTERVAL, null))
        set(value) = prefs.edit().putString(KEY_INTERVAL, value.key).apply()

    val isReportingEnabled: Boolean
        get() = interval.minutes != null

    var dndEnabled: Boolean
        get() = prefs.getBoolean(KEY_DND_ENABLED, DEFAULT_DND_ENABLED)
        set(value) = prefs.edit().putBoolean(KEY_DND_ENABLED, value).apply()

    /** 방해 금지 시작 시각 (0~1439, 자정부터 분) */
    var dndStartMinute: Int
        get() = prefs.getInt(KEY_DND_START, DEFAULT_DND_START).coerceIn(0, 1439)
        set(value) = prefs.edit().putInt(KEY_DND_START, value.coerceIn(0, 1439)).apply()

    /** 방해 금지 종료 시각 (0~1439, 자정부터 분) */
    var dndEndMinute: Int
        get() = prefs.getInt(KEY_DND_END, DEFAULT_DND_END).coerceIn(0, 1439)
        set(value) = prefs.edit().putInt(KEY_DND_END, value.coerceIn(0, 1439)).apply()

    val dndStartLabel: String get() = formatMinute(dndStartMinute)
    val dndEndLabel: String get() = formatMinute(dndEndMinute)

    /**
     * [minuteOfDay] 가 방해 금지 시간대에 포함되는지.
     *  · start == end  → 조용한 시간 없음
     *  · start <  end  → 같은 날 구간 [start, end)
     *  · start >  end  → 자정을 걸친 구간 [start, 24:00) ∪ [00:00, end)  (예: 23:00~07:00)
     */
    fun isInDoNotDisturb(minuteOfDay: Int): Boolean {
        if (!dndEnabled) return false
        val m = minuteOfDay.coerceIn(0, 1439)
        val start = dndStartMinute
        val end = dndEndMinute
        if (start == end) return false
        return if (start < end) {
            m in start until end
        } else {
            m >= start || m < end
        }
    }

    fun isInDoNotDisturbNow(): Boolean {
        val cal = Calendar.getInstance()
        return isInDoNotDisturb(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
    }

    companion object {
        private const val PREFS_NAME = "ttangradar_settings"
        private const val KEY_INTERVAL = "report_interval"
        private const val KEY_DND_ENABLED = "dnd_enabled"
        private const val KEY_DND_START = "dnd_start_minute"
        private const val KEY_DND_END = "dnd_end_minute"

        const val DEFAULT_DND_ENABLED = true
        const val DEFAULT_DND_START = 23 * 60   // 23:00
        const val DEFAULT_DND_END = 7 * 60      // 07:00

        fun formatMinute(minuteOfDay: Int): String {
            val m = minuteOfDay.coerceIn(0, 1439)
            return String.format(Locale.KOREA, "%02d:%02d", m / 60, m % 60)
        }
    }
}
