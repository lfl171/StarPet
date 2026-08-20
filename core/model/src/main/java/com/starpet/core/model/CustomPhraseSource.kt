package com.starpet.core.model

/**
 * 自定义台词数据源（由数据层实现，语言管理器只依赖本接口，避免模块循环依赖）。
 */
interface CustomPhraseSource {

    /** 全部自定义台词，按语言事件（file 名）分组 */
    suspend fun allPhrases(): Map<String, List<Phrase>>
}
