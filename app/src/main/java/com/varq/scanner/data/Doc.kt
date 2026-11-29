package com.varq.scanner.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * One scanned document. Pages are JPEG files stored in the document's own folder,
 * and [pageText] holds the recognised text of each page (empty until OCR has run).
 */
data class Doc(
    val id: String,
    val name: String,
    val folder: String?,
    val createdAt: Long,
    val pages: List<String>,
    val pageText: List<String?>,
    val nameIsAuto: Boolean,
) {
    val pageCount: Int get() = pages.size

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("folder", folder ?: JSONObject.NULL)
        put("createdAt", createdAt)
        put("pages", JSONArray(pages))
        put("pageText", JSONArray(pageText.map { it ?: JSONObject.NULL }))
        put("nameIsAuto", nameIsAuto)
    }

    companion object {
        fun fromJson(json: JSONObject): Doc {
            val pages = json.getJSONArray("pages").let { arr -> List(arr.length()) { arr.getString(it) } }
            val texts = json.optJSONArray("pageText")
            val pageText = List(pages.size) { i ->
                if (texts == null || i >= texts.length() || texts.isNull(i)) null else texts.getString(i)
            }
            return Doc(
                id = json.getString("id"),
                name = json.getString("name"),
                folder = if (json.isNull("folder")) null else json.getString("folder"),
                createdAt = json.getLong("createdAt"),
                pages = pages,
                pageText = pageText,
                nameIsAuto = json.optBoolean("nameIsAuto", false),
            )
        }
    }
}

/** One place a search word was found. */
data class SearchHit(
    val doc: Doc,
    val pageIndex: Int,
    val before: String,
    val match: String,
    val after: String,
)

/** Share size presets. The numbers are the longest side in pixels and the JPEG quality. */
enum class SizePreset(val maxSide: Int, val quality: Int) {
    WHATSAPP(1400, 55),
    EMAIL(2000, 72),
    BEST(Int.MAX_VALUE, 90),
}
