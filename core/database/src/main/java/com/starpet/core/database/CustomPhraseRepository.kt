package com.starpet.core.database

import com.google.gson.Gson
import com.starpet.core.model.CustomPhraseSource
import com.starpet.core.model.LanguageEvent
import com.starpet.core.model.Phrase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 自定义台词仓库：用户添加的台词统一管理（Room 持久化）。
 */
class CustomPhraseRepository(private val dao: CustomPhraseDao) : CustomPhraseSource {

    private val gson = Gson()

    /** 观察全部自定义台词（按事件分组，供设置页展示） */
    val phrases: Flow<List<CustomPhraseEntity>> = dao.observeAll()

    /** 按事件取全部自定义台词（领域模型） */
    suspend fun phrasesFor(event: LanguageEvent): List<Phrase> =
        dao.getAll()
            .filter { it.event == event.file }
            .map { it.toPhrase() }

    /** 全部自定义台词（领域模型，按事件分组） */
    override suspend fun allPhrases(): Map<String, List<Phrase>> =
        dao.getAll().groupBy({ it.event }, { it.toPhrase() })

    /** 添加自定义台词 */
    suspend fun add(event: LanguageEvent, text: String, weight: Int = 1, minLevel: Int = 1) {
        if (text.isBlank()) return
        dao.insert(
            CustomPhraseEntity(
                event = event.file,
                phraseText = text.trim().take(60),
                weight = weight.coerceIn(1, 10),
                minLevel = minLevel.coerceIn(1, 100),
            ),
        )
    }

    /** 删除自定义台词 */
    suspend fun remove(entity: CustomPhraseEntity) = dao.delete(entity)

    /** 清空全部自定义台词 */
    suspend fun clearAll() = dao.clear()

    private fun CustomPhraseEntity.toPhrase(): Phrase {
        val tags = runCatching {
            @Suppress("UNCHECKED_CAST")
            (gson.fromJson(tagsJson, Map::class.java) as? Map<String, Double>)
                ?.mapValues { it.value.toInt() }
                .orEmpty()
        }.getOrDefault(emptyMap())
        return Phrase(
            text = phraseText,
            weight = weight.coerceAtLeast(1),
            tags = tags,
            minLevel = minLevel.coerceAtLeast(1),
        )
    }
}
