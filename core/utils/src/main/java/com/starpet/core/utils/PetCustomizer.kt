package com.starpet.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import com.starpet.core.model.Pet
import com.starpet.core.model.UnlockCatalog

/**
 * 换装图层类型。
 */
enum class LayerType(val label: String, val order: Int) {
    BASE("角色", 0),
    HAIR("头饰", 1),
    CLOTHES("服装", 2),
    ACCESSORY("配饰", 3),
}

/**
 * 一个像素角色（base 图层选择）。
 *
 * @param id    角色 id（入库保存用）
 * @param label 角色名
 * @param emoji 列表图标
 * @param desc  一句话描述
 */
data class CharacterSpec(
    val id: String,
    val label: String,
    val emoji: String,
    val desc: String,
)

/**
 * 角色的一个形态（活动姿势）。
 *
 * @param id    形态 id（form1/form2/form3，入库保存用）
 * @param label 形态名
 * @param emoji 图标
 * @param dir   动画目录（idle/act1/act2）
 */
data class FormSpec(
    val id: String,
    val label: String,
    val emoji: String,
    val dir: String,
)

/**
 * 角色目录：5 个像素风形象（素材由 tools/generate_assets.ps1 生成）。
 */
object CharacterCatalog {

    val characters = listOf(
        CharacterSpec("boy", "小男孩", "👦", "阳光短发小骑士"),
        CharacterSpec("girl", "小女孩", "👧", "长裙小甜心"),
        CharacterSpec("chick", "小鸡", "🐥", "元气蛋黄团"),
        CharacterSpec("puppy", "小狗", "🐶", "奶油小柴犬"),
        CharacterSpec("kitty", "小猫咪", "🐱", "橘色小奶猫"),
    )

    /** 按 id 查找（未知 id 回退小男孩） */
    fun find(id: String): CharacterSpec = characters.firstOrNull { it.id == id } ?: characters.first()

    /** 角色 base 素材路径 */
    fun baseAssetPath(characterId: String): String = "character/$characterId/base.png"

    /** 每个角色的 3 种形态（form1 默认 + 两种活动） */
    fun forms(characterId: String): List<FormSpec> = when (characterId) {
        "boy" -> listOf(
            FormSpec("form1", "默认形态", "🧍", "idle"),
            FormSpec("form2", "举哑铃", "🏋️", "act1"),
            FormSpec("form3", "办公", "🖥️", "act2"),
        )
        "girl" -> listOf(
            FormSpec("form1", "默认形态", "🧍", "idle"),
            FormSpec("form2", "跳绳", "🪢", "act1"),
            FormSpec("form3", "唱歌", "🎤", "act2"),
        )
        "chick" -> listOf(
            FormSpec("form1", "默认形态", "🐥", "idle"),
            FormSpec("form2", "吃玉米", "🌽", "act1"),
            FormSpec("form3", "太阳鸣叫", "🌅", "act2"),
        )
        "puppy" -> listOf(
            FormSpec("form1", "默认形态", "🐶", "idle"),
            FormSpec("form2", "啃骨头", "🦴", "act1"),
            FormSpec("form3", "追小球", "⚽", "act2"),
        )
        "kitty" -> listOf(
            FormSpec("form1", "默认形态", "🐱", "idle"),
            FormSpec("form2", "玩毛线", "🧶", "act1"),
            FormSpec("form3", "打盹", "💤", "act2"),
        )
        else -> listOf(FormSpec("form1", "默认形态", "🧍", "idle"))
    }

    /** 形态 id → 动画目录 */
    fun formDir(form: String): String = when (form) {
        "form2" -> "act1"
        "form3" -> "act2"
        else -> "idle"
    }
}

/**
 * 一件换装物品。
 *
 * @param id          唯一 id（入库保存用）
 * @param label       展示名
 * @param layer       所属图层
 * @param assetPath   素材路径（assets/character/...）
 * @param unlockLevel 解锁等级（0 表示默认解锁）
 * @param emoji       列表图标
 */
data class CosmeticItem(
    val id: String,
    val label: String,
    val layer: LayerType,
    val assetPath: String,
    val unlockLevel: Int,
    val emoji: String,
)

/**
 * 换装目录：全部可用外观（示例素材由 tools/generate_assets.ps1 生成）。
 */
object CosmeticCatalog {

    /** 角色（base 图层）由 [CharacterCatalog] 管理，此处不再重复列出 */
    val base: CosmeticItem? = null

    val hairs = listOf(
        CosmeticItem("hair1", "兔子耳朵", LayerType.HAIR, "character/hair/hair1.png", 0, "🐰"),
        CosmeticItem("hair2", "小帽子", LayerType.HAIR, "character/hair/hair2.png", 3, "🎩"),
        CosmeticItem("hair3", "狐狸耳朵", LayerType.HAIR, "character/hair/hair3.png", 8, "🦊"),
    )

    val clothes = listOf(
        CosmeticItem("clothes1", "蓝色上衣", LayerType.CLOTHES, "character/clothes/clothes1.png", 0, "🔵"),
        CosmeticItem("clothes2", "黄色上衣", LayerType.CLOTHES, "character/clothes/clothes2.png", 5, "🟡"),
        CosmeticItem("clothes3", "绿色上衣", LayerType.CLOTHES, "character/clothes/clothes3.png", 12, "🟢"),
    )

    val accessories = listOf(
        CosmeticItem("accessory1", "星辉耳机", LayerType.ACCESSORY, "character/accessory/accessory1.png", 0, "🎧"),
        CosmeticItem("accessory2", "爱心", LayerType.ACCESSORY, "character/accessory/accessory2.png", 6, "💗"),
        CosmeticItem("accessory3", "魔法棒", LayerType.ACCESSORY, "character/accessory/accessory3.png", 16, "✨"),
    )

    /** 全部换装项（头饰/服装/配饰） */
    val all: List<CosmeticItem> = hairs + clothes + accessories

    /** 按 id 查找 */
    fun find(id: String): CosmeticItem? = all.firstOrNull { it.id == id }

    /** 某图层全部物品 */
    fun ofLayer(layer: LayerType): List<CosmeticItem> = all.filter { it.layer == layer }

    /** 是否解锁 */
    fun isUnlocked(item: CosmeticItem, petLevel: Int): Boolean =
        item.unlockLevel == 0 || UnlockCatalog.isUnlocked(item.id, petLevel)

    /** 默认换装组合 id */
    fun defaultIds(): Map<LayerType, String> = mapOf(
        LayerType.HAIR to "hair1",
        LayerType.CLOTHES to "clothes1",
        LayerType.ACCESSORY to "accessory1",
    )
}

/**
 * 换装系统：图片图层合成（base → hair → clothes → accessory）。
 *
 * 换装预览与头像生成共用同一套合成逻辑：
 * 各图层素材均为 256×256 透明 PNG，按固定顺序叠加即可得到最终形象。
 */
object PetCustomizer {

    /** 合成尺寸（96×96 网格 × 3 渲染） */
    const val CANVAS_SIZE = 288

    /**
     * 加载某换装项的图层位图。
     */
    fun loadLayerBitmap(context: Context, item: CosmeticItem): Bitmap? =
        BitmapUtils.decodeAsset(context, item.assetPath)

    /**
     * 按宠物当前外观合成完整形象位图。
     * 图层顺序：角色 base → 头饰 → 服装 → 配饰。
     */
    fun composite(context: Context, pet: Pet): Bitmap {
        val canvas = Bitmap.createBitmap(CANVAS_SIZE, CANVAS_SIZE, Bitmap.Config.ARGB_8888)
        val draw = Canvas(canvas)
        val layers = listOfNotNull(
            BitmapUtils.decodeAsset(context, CharacterCatalog.baseAssetPath(pet.character)),
            CosmeticCatalog.find(pet.hair)?.let { loadLayerBitmap(context, it) },
            CosmeticCatalog.find(pet.clothes)?.let { loadLayerBitmap(context, it) },
            CosmeticCatalog.find(pet.accessory)?.let { loadLayerBitmap(context, it) },
        )
        layers.forEach { bmp -> draw.drawBitmap(bmp, 0f, 0f, null) }
        return canvas
    }

    /**
     * 解析宠物头像位图：
     * - "file:/xxx"  → 自定义图片
     * - "asset:xxx"  → 内置素材
     * - 其他/空      → 默认形象（按当前外观实时合成，保证换装后头像同步）
     */
    fun resolveAvatar(context: Context, pet: Pet): Bitmap {
        return when {
            pet.avatar.startsWith("file:") -> {
                BitmapUtils.decodeFile(pet.avatar.removePrefix("file:")) ?: composite(context, pet)
            }
            pet.avatar.startsWith("asset:") -> {
                BitmapUtils.decodeAsset(context, pet.avatar.removePrefix("asset:")) ?: composite(context, pet)
            }
            else -> composite(context, pet)
        }
    }

    /**
     * 生成并保存头像：合成形象 → 保存 PNG → 返回 "file:" 路径。
     */
    fun buildAndSaveAvatar(context: Context, pet: Pet): String {
        val bmp = composite(context, pet)
        val path = BitmapUtils.savePng(context, bmp, dir = "avatars", name = "avatar_${System.currentTimeMillis()}.png")
        if (!bmp.isRecycled) bmp.recycle()
        return path
    }
}
