package com.monogrid.ttangradar.data

import android.content.Context

/** "찜한 딜" 로컬 저장소 (SharedPreferences 문자열 Set) */
class SavedDealsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ids(): Set<String> =
        prefs.getStringSet(KEY_IDS, emptySet())?.toSet() ?: emptySet()

    /** 찜 상태를 토글하고 변경된 전체 id 집합을 반환한다. */
    fun toggle(id: String): Set<String> {
        val next = ids().toMutableSet()
        if (!next.add(id)) next.remove(id)
        prefs.edit().putStringSet(KEY_IDS, next).apply()
        return next
    }

    companion object {
        private const val PREFS_NAME = "ttangradar_saved"
        private const val KEY_IDS = "saved_deal_ids"
    }
}
