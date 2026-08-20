package com.starpet.core.model

import kotlin.random.Random

/**
 * 离线单元测试运行器。
 *
 * 沙箱无网络，无法引入 JUnit；这里用极简断言实现同样可靠的纯逻辑测试。
 * 运行方式：
 *   ./gradlew :core:model:runLogicTests
 *
 * 联网环境可平滑迁移：把各 testXxx 函数体放入标准 JUnit 类即可。
 */

// ---------- 微型断言工具 ----------
private fun assertTrue(cond: Boolean, msg: String = "断言失败") {
    if (!cond) throw AssertionError(msg)
}

private fun assertEquals(expected: Any?, actual: Any?, msg: String = "") {
    if (expected != actual) {
        throw AssertionError("$msg 期望=$expected 实际=$actual")
    }
}

private fun assertInRange(value: Int, lo: Int, hi: Int, msg: String = "") {
    if (value !in lo..hi) throw AssertionError("$msg 数值 $value 不在 $lo..$hi 内")
}

// ---------- 1. 养成系统 ----------
private fun testGrowthLevelUp() {
    val pet = Pet()
    val r = GrowthManager.addExperience(pet, 100, ExpSource.TAP)
    assertEquals(true, r.leveledUp, "100 经验应升级")
    assertEquals(2, r.newLevel, "升到 2 级")
    assertEquals(0, r.pet.experience, "经验清零")
    assertEquals(1, r.levelsGained, "只升 1 级")
}

private fun testGrowthExpOverflow() {
    val pet = Pet(experience = 90)
    val r = GrowthManager.addExperience(pet, 30, ExpSource.TAP)
    assertEquals(2, r.newLevel)
    assertEquals(20, r.pet.experience, "溢出经验保留 20")
}

private fun testGrowthMultiLevel() {
    val pet = Pet(experience = 250)
    val r = GrowthManager.addExperience(pet, 150, ExpSource.TAP)
    assertEquals(5, r.newLevel, "250+150=400 经验 → 5 级")
    assertEquals(0, r.pet.experience)
    assertEquals(4, r.levelsGained)
}

private fun testGrowthMaxLevel() {
    val pet = Pet(level = 100, experience = 90)
    val r = GrowthManager.addExperience(pet, 50, ExpSource.TAP)
    assertEquals(100, r.newLevel, "满级不再升级")
    assertEquals(0, r.pet.experience, "满级经验清零")
}

private fun testGrowthStatClamp() {
    val pet = Pet()
    assertEquals(100, GrowthManager.addLove(pet, 999).love)
    assertEquals(0, GrowthManager.addLove(pet, -999).love)
    assertEquals(100, GrowthManager.addMood(pet, 999).mood)
    assertEquals(0, GrowthManager.addEnergy(pet, -999).energy)
}

private fun testGrowthCompanyTick() {
    val pet = Pet()
    val after = GrowthManager.companionshipTick(pet, 3)
    assertEquals(6, after.experience, "3 分钟陪伴 +6 经验")
    assertEquals(23, after.love, "3 分钟陪伴 +3 亲密度")
}

private fun testGrowthTimeDecay() {
    val now = System.currentTimeMillis()
    val old = Pet(updatedTime = now - 5 * 60 * 60 * 1000L, mood = 70, energy = 85)
    val decayed = GrowthManager.applyTimeDecay(old, now)
    assertEquals(66, decayed.mood, "超出 1h 宽限后 4h × -1 心情")
    assertEquals(77, decayed.energy, "4h × -2 精力")
    // 宽限期内不衰减
    val fresh = Pet(updatedTime = now - 30 * 60 * 1000L)
    assertEquals(fresh.mood, GrowthManager.applyTimeDecay(fresh, now).mood)
}

// ---------- 2. 性格系统 ----------
private fun testPersonalityDominant() {
    assertEquals(PersonalityType.GENTLE, PetPersonality(gentle = 90, active = 30, proud = 20, cool = 10).dominant())
    assertEquals(PersonalityType.ACTIVE, PetPersonality(gentle = 10, active = 95, proud = 5, cool = 5).dominant())
    assertEquals(PersonalityType.PROUD, PetPersonality(gentle = 20, active = 20, proud = 88, cool = 20).dominant())
    assertEquals(PersonalityType.COOL, PetPersonality(gentle = 10, active = 10, proud = 10, cool = 92).dominant())
    assertEquals(PersonalityType.BALANCED, PetPersonality(50, 50, 50, 50).dominant())
}

private fun testPersonalityDim() {
    val p = PetPersonality(gentle = 80, active = 10, proud = 5, cool = 5)
    assertEquals(80, p.dim("gentle"))
    assertEquals(10, p.dim("active"))
    assertEquals(0, p.dim("unknown"))
    assertEquals(PetPersonality(gentle = 90, active = 30, proud = 20, cool = 10), PetPersonality.of(PersonalityType.GENTLE))
}

private fun testPersonalityRandom() {
    repeat(50) {
        val p = PetPersonality.random(Random(it))
        assertInRange(p.gentle, 0, 100, "gentle 越界")
        assertInRange(p.active, 0, 100, "active 越界")
        assertInRange(p.proud, 0, 100, "proud 越界")
        assertInRange(p.cool, 0, 100, "cool 越界")
    }
}

// ---------- 3. 互动系统 ----------
private fun testInteractionTapHead() {
    val pet = Pet()
    val out = PetInteractionManager.handle(pet, InteractionType.TAP_HEAD, Random(1))
    assertEquals(22, out.pet.love, "点击头部亲密度 +2")
    assertEquals(73, out.pet.mood, "点击头部心情 +3")
    assertEquals(84, out.pet.energy, "点击头部精力 -1")
    assertEquals(1, out.pet.experience, "点击 +1 经验")
    assertEquals(LanguageEvent.HAPPY, out.event)
    assertEquals(AnimationType.HAPPY, out.animation)
    assertEquals(1, out.pet.interactionCount)
}

private fun testInteractionTapBody() {
    val pet = Pet()
    val out = PetInteractionManager.handle(pet, InteractionType.TAP_BODY, Random(2))
    assertEquals(21, out.pet.love, "点击身体亲密度 +1")
    assertEquals(LanguageEvent.TOUCH, out.event, "身体 → 害羞台词")
    assertEquals(AnimationType.TOUCH, out.animation)
}

private fun testInteractionLongPress() {
    val pet = Pet()
    val out = PetInteractionManager.handle(pet, InteractionType.LONG_PRESS, Random(3))
    assertEquals(23, out.pet.love, "长按亲密度 +3")
    assertEquals(2, out.pet.experience, "长按 +2 经验")
    assertEquals(AnimationType.HAPPY, out.animation, "长按特殊动作")
}

// ---------- 4. 语言系统 ----------
private fun testLanguagePick() {
    val pool = listOf(
        Phrase("你好", weight = 1),
        Phrase("等级 3 才能说", weight = 100, minLevel = 3),
    )
    // 1 级时高权重台词因等级不足被过滤
    val picked = LanguagePicker.pick(pool, PetPersonality.default(), 1, Random(0))
    assertEquals("你好", picked, "未达等级台词必须被过滤")
}

private fun testLanguageEmptyPool() {
    assertEquals("", LanguagePicker.pick(emptyList(), PetPersonality.default(), 1, Random(0)))
}

private fun testLanguageDeterministic() {
    val pool = listOf(
        Phrase("A", weight = 1),
        Phrase("B", weight = 1),
        Phrase("C", weight = 1),
    )
    val p = PetPersonality.default()
    val r1 = LanguagePicker.pick(pool, p, 5, Random(42))
    val r2 = LanguagePicker.pick(pool, p, 5, Random(42))
    assertEquals(r1, r2, "相同种子应返回相同结果")
}

private fun testLanguageScoreWeighting() {
    val phrase = Phrase("傲娇台词", weight = 1, tags = mapOf("proud" to 10))
    val proud = PetPersonality(gentle = 10, active = 10, proud = 90, cool = 10)
    val gentle = PetPersonality(gentle = 90, active = 10, proud = 10, cool = 10)
    assertTrue(
        LanguagePicker.score(phrase, proud) > LanguagePicker.score(phrase, gentle),
        "傲娇性格应对傲娇标签台词给更高分"
    )
}

// ---------- 5. 解锁目录 ----------
private fun testUnlockCatalog() {
    assertTrue(UnlockCatalog.isUnlocked("hair1", 1), "初始外观应解锁")
    assertTrue(!UnlockCatalog.isUnlocked("hair2", 2), "hair2 需 3 级")
    assertTrue(UnlockCatalog.isUnlocked("hair2", 3), "3 级解锁 hair2")
    assertTrue(!UnlockCatalog.isUnlocked("accessory3", 15), "耳机需 16 级")
    val ups = UnlockCatalog.unlocksBetween(1, 5)
    assertEquals(1, ups.count { it.itemId == "clothes2" }, "1→5 级应解锁宇航服")
    assertEquals(0, ups.count { it.itemId == "hair3" }, "hair3 需 8 级，不应在 1→5 内")
    assertTrue(UnlockCatalog.unlocked(50).size < UnlockCatalog.items.size, "50 级仍未满解锁")
    assertTrue(UnlockCatalog.unlocked(100).size == UnlockCatalog.items.size, "100 级全部解锁")
}

// ---------- 运行器 ----------
fun main(args: Array<String>) {
    val tests: List<Pair<String, () -> Unit>> = listOf(
        "成长·100经验升级" to ::testGrowthLevelUp,
        "成长·经验溢出保留" to ::testGrowthExpOverflow,
        "成长·连升多级" to ::testGrowthMultiLevel,
        "成长·满级封顶" to ::testGrowthMaxLevel,
        "成长·属性夹紧" to ::testGrowthStatClamp,
        "成长·陪伴结算" to ::testGrowthCompanyTick,
        "成长·离线衰减" to ::testGrowthTimeDecay,
        "性格·主导类型" to ::testPersonalityDominant,
        "性格·维度取值与预设" to ::testPersonalityDim,
        "性格·随机生成边界" to ::testPersonalityRandom,
        "互动·点击头部" to ::testInteractionTapHead,
        "互动·点击身体" to ::testInteractionTapBody,
        "互动·长按特殊" to ::testInteractionLongPress,
        "语言·等级过滤" to ::testLanguagePick,
        "语言·空池容错" to ::testLanguageEmptyPool,
        "语言·种子确定性" to ::testLanguageDeterministic,
        "语言·性格加权" to ::testLanguageScoreWeighting,
        "解锁·等级门槛" to ::testUnlockCatalog,
    )

    println("==========================================")
    println(" StarPet 领域逻辑单元测试（离线断言运行器）")
    println("==========================================")
    var passed = 0
    val failed = mutableListOf<String>()
    for ((name, fn) in tests) {
        try {
            fn()
            passed++
            println("  PASS  $name")
        } catch (e: Throwable) {
            failed += name
            println("  FAIL  $name  →  ${e.message}")
        }
    }
    println("------------------------------------------")
    println("结果：通过 $passed / ${tests.size}")
    if (failed.isEmpty()) {
        println("全部通过 ✔")
    } else {
        println("失败项：${failed.joinToString("、")}")
        kotlin.system.exitProcess(1)
    }
}
