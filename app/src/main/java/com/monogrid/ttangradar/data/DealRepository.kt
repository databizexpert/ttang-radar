package com.monogrid.ttangradar.data

import android.content.Context
import com.monogrid.ttangradar.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/** 피드 로드 결과 */
sealed class FeedResult {
    data class Success(val deals: List<Deal>, val fromRemote: Boolean) : FeedResult()
    data class Error(val message: String, val fallback: List<Deal>) : FeedResult()
}

/**
 * 딜 데이터 저장소.
 *   1) 원격 JSON 피드(BuildConfig.FEED_URL) 요청 → 성공 시 SharedPreferences 캐시에 저장
 *   2) 실패 시 캐시 → 3) 캐시도 없으면 번들 assets/deals.json 사용
 */
class DealRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun load(forceRemote: Boolean = true): FeedResult = withContext(Dispatchers.IO) {
        val cached = readCache()
        val bundled = readBundled()
        val fallback = cached.ifEmpty { bundled }

        if (!forceRemote && fallback.isNotEmpty()) {
            return@withContext FeedResult.Success(fallback, fromRemote = false)
        }

        try {
            val remoteDeals = fetchRemote()
            if (remoteDeals.isNotEmpty()) {
                prefs.edit()
                    .putString(KEY_CACHE_JSON, dealsToJson(remoteDeals))
                    .putLong(KEY_CACHE_AT, System.currentTimeMillis())
                    .apply()
                FeedResult.Success(remoteDeals, fromRemote = true)
            } else {
                FeedResult.Error("피드에 표시할 딜이 없습니다.", fallback)
            }
        } catch (e: Exception) {
            FeedResult.Error(friendlyError(e), fallback)
        }
    }

    /** 원격 피드를 마지막으로 성공 저장한 시각(ms). 0 이면 번들 데이터만 있는 상태 */
    fun lastUpdated(): Long = prefs.getLong(KEY_CACHE_AT, 0L)

    /**
     * 알림 워커 전용: 원격 피드만 조회한다(캐시된 실패 fallback 없음).
     * 네트워크 오류·응답 오류 시 null 을 돌려준다.
     */
    suspend fun fetchRemoteOnly(): List<Deal>? = withContext(Dispatchers.IO) {
        runCatching { fetchRemote() }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    private fun readCache(): List<Deal> {
        val raw = prefs.getString(KEY_CACHE_JSON, null) ?: return emptyList()
        return runCatching { Deal.listFromJson(raw) }.getOrDefault(emptyList())
    }

    private fun readBundled(): List<Deal> {
        val raw = runCatching {
            appContext.assets.open(ASSET_DEALS)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        }.getOrNull() ?: return emptyList()
        return runCatching { Deal.listFromJson(raw) }.getOrDefault(emptyList())
    }

    private fun fetchRemote(): List<Deal> {
        val connection = (URL(BuildConfig.FEED_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "TtangRadar/${BuildConfig.VERSION_NAME} (Android)")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return Deal.listFromJson(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is UnknownHostException -> "인터넷 연결을 확인해 주세요."
        is SocketTimeoutException -> "서버 응답이 늦습니다. 잠시 후 다시 시도해 주세요."
        else -> e.message ?: "피드를 불러오지 못했습니다."
    }

    private fun dealsToJson(deals: List<Deal>): String {
        val array = JSONArray()
        for (d in deals) {
            array.put(JSONObject().apply {
                put("id", d.id)
                put("category", d.category)
                put("title", d.title)
                put("stars", d.stars)
                put("location", d.location)
                put("deal_price", d.dealPrice)
                put("orig_price", d.origPrice)
                put("discount", d.discount)
                put("schedule", d.schedule)
                put("source", d.source)
                put("url", d.url)
                put("note", d.note)
            })
        }
        return array.toString()
    }

    companion object {
        private const val PREFS_NAME = "ttangradar_prefs"
        private const val KEY_CACHE_JSON = "deals_cache_json"
        private const val KEY_CACHE_AT = "deals_cache_at"
        private const val ASSET_DEALS = "deals.json"
    }
}
