package com.starpet.core.utils

import android.content.Context
import com.starpet.core.model.CustomPhraseSource
import com.starpet.core.model.LanguageEvent
import com.starpet.core.model.LanguagePicker
import com.starpet.core.model.PetPersonality
import com.starpet.core.model.Phrase
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.json.JSONObject

/**
 * 本地语言管理器：加载 assets/language 目录下的 JSON 语言库（禁止 AI / 网络），
 * 并合并用户在设置页自定义添加的台词，委托纯逻辑 [LanguagePicker]
 * 按"事件 + 性格权重 + 等级"返回台词。
 *
 * 语言库文件结构：
 * {
 *   "event": "touch",
 *   "phrases": [
 *     { "text": "……不要突然摸我啦！", "weight": 1, "tags": { "proud": 2 }, "minLevel": 1 },
 *     ...
 *   ]
 * }
 */
class LanguageManager(
    context: Context,
    private val customPhraseSource: CustomPhraseSource? = null,
) {

    /** 事件 -> 台词池（懒加载：内置语言库 + 用户自定义台词合并） */
    private val pools: Map<String, List<Phrase>> by lazy {
        val base = loadAll(context)
        val custom = customPhraseSource?.let { source ->
            runCatching { runBlocking { source.allPhrases() } }.getOrDefault(emptyMap())
        }.orEmpty()
        val merged = base.toMutableMap()
        custom.forEach { (event, phrases) ->
            merged[event] = (merged[event].orEmpty() + phrases)
        }
        merged
    }

    /**
     * 按事件取一条台词。
     */
    fun pick(
        event: LanguageEvent,
        personality: PetPersonality,
        level: Int,
        random: Random = Random.Default,
    ): String {
        val pool = pools[event.file].orEmpty()
        return LanguagePicker.pick(pool, personality, level, random)
    }

    /** 某事件是否有可用台词 */
    fun has(event: LanguageEvent): Boolean = !pools[event.file].isNullOrEmpty()

    /** 全部事件名（调试用） */
    fun loadedEvents(): Set<String> = pools.keys

    private fun loadAll(context: Context): Map<String, List<Phrase>> {
        val result = mutableMapOf<String, List<Phrase>>()
        runCatching {
            val files = context.assets.list("language")?.filter { it.endsWith(".json") }.orEmpty()
            files.forEach { file ->
                val text = context.assets.open("language/$file").bufferedReader(Charsets.UTF_8).use { it.readText() }
                runCatching {
                    val root = JSONObject(text)
                    val event = root.optString("event", file.removeSuffix(".json"))
                    val phrases = parsePhrases(root.optJSONArray("phrases"))
                    if (phrases.isNotEmpty()) result[event] = phrases
                }
            }
        }
        return result
    }

    private fun parsePhrases(array: org.json.JSONArray?): List<Phrase> {
        if (array == null) return emptyList()
        val out = mutableListOf<Phrase>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val text = obj.optString("text").takeIf { it.isNotBlank() } ?: continue
            val tags = mutableMapOf<String, Int>()
            obj.optJSONObject("tags")?.let { tagsObj ->
                tagsObj.keys().forEach { key ->
                    tags[key] = tagsObj.optInt(key, 0)
                }
            }
            out += Phrase(
                text = text,
                weight = obj.optInt("weight", 1).coerceAtLeast(1),
                tags = tags,
                minLevel = obj.optInt("minLevel", 1).coerceAtLeast(1),
            )
        }
        return out
    }
}
