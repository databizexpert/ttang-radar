package com.monogrid.ttangradar.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * 땡처리 딜 1건.
 * 원격 피드 `https://databizexpert.github.io/ttang-radar/deals.json` 및
 * 번들 `assets/deals.json` 과 동일한 JSON 스키마를 사용한다.
 */
data class Deal(
    val id: String,
    val category: String,
    val title: String,
    val stars: String = "",
    val location: String = "",
    val dealPrice: String = "",
    val origPrice: String = "",
    val discount: String = "",
    val schedule: String = "",
    val source: String = "",
    val url: String = "",
    val note: String = ""
) {
    val categoryLabel: String
        get() = categoryLabelOf(category)

    val starCount: Int
        get() = stars.filter { it.isDigit() }.toIntOrNull() ?: 0

    val isHotelCategory: Boolean
        get() = category == CATEGORY_OVERSEAS_HOTEL || category == CATEGORY_HOTEL

    /** 숙소 탭은 "3성+" 조건이므로, 별점 표기가 있으면서 3성 미만인 딜은 제외한다. */
    val passesStarFilter: Boolean
        get() = !isHotelCategory || stars.isBlank() || starCount >= 3

    companion object {
        fun fromJson(o: JSONObject): Deal = Deal(
            id = o.readString("id"),
            category = o.readString("category").lowercase(),
            title = o.readString("title"),
            stars = o.readString("stars"),
            location = o.readString("location"),
            dealPrice = o.readString("deal_price"),
            origPrice = o.readString("orig_price"),
            discount = o.readString("discount"),
            schedule = o.readString("schedule"),
            source = o.readString("source"),
            url = o.readString("url"),
            note = o.readString("note")
        )

        /** JSON 배열 문자열 파싱. id/title/url 이 비어 있는 항목은 건너뛴다. */
        fun listFromJson(json: String): List<Deal> {
            val root = JSONArray(json)
            val result = ArrayList<Deal>(root.length())
            for (i in 0 until root.length()) {
                val obj = root.optJSONObject(i) ?: continue
                val deal = fromJson(obj)
                if (deal.id.isNotEmpty() && deal.title.isNotEmpty() && deal.url.isNotEmpty()) {
                    result.add(deal)
                }
            }
            return result
        }
    }
}

private fun JSONObject.readString(key: String): String =
    if (isNull(key)) "" else optString(key, "").trim()

const val CATEGORY_ALL = "all"
const val CATEGORY_SAVED = "saved"
const val CATEGORY_OVERSEAS_HOTEL = "overseas_hotel"
const val CATEGORY_HOTEL = "hotel"
const val CATEGORY_FLIGHT = "flight"
const val CATEGORY_TICKET = "ticket"
const val CATEGORY_ETC = "etc"

fun categoryLabelOf(category: String): String = when (category) {
    CATEGORY_OVERSEAS_HOTEL -> "해외숙소 3성+"
    CATEGORY_HOTEL -> "국내숙소 3성+"
    CATEGORY_FLIGHT -> "항공권"
    CATEGORY_TICKET -> "입장권"
    CATEGORY_ETC -> "기타"
    else -> "기타"
}
