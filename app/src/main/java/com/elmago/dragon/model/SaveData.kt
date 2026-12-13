package com.elmago.dragon.model

data class GameSaveSnapshot(
    val wizardName: String = "Mago Errante",
    val levelNumber: Int = 1,
    val roomIndex: Int = 0,
    val wizardX: Float = 120f,
    val wizardY: Float = 420f,
    val hp: Float = 100f,
    val mana: Float = 100f,
    val fatigue: Float = 0f,
    val arcanePower: Int = 10,
    val score: Int = 0,
    val dragonRetriesLeft: Int = 3,
    val dragonDefeated: Boolean = false,
    val keys: Set<String> = emptySet(),
    val unlockedSpells: Set<String> = setOf(SpellType.SPARK_BOLT.name, SpellType.METEOR_LANCE.name),
    val unlockedRelics: Set<String> = emptySet(),
    val activatedPylonIds: Set<String> = emptySet(),
    val collectedItemIds: Set<String> = emptySet(),
    val openedSecretIds: Set<String> = emptySet(),
    val defeatedEnemyIds: Set<String> = emptySet(),
    val highestLevelReached: Int = 1,
    val highestScoreReached: Int = 0,
    val highestPowerReached: Int = 10
)

data class LeaderboardEntry(
    val wizardName: String,
    val maxLevel: Int,
    val maxScore: Int,
    val maxPower: Int,
    val isLocalPlayer: Boolean = false
)
