package com.elmago.dragon.data

import android.content.Context
import com.elmago.dragon.model.GameSaveSnapshot
import com.elmago.dragon.model.SpellType

class GamePersistenceManager(context: Context) {

    private val prefs = context.getSharedPreferences("el_mago_dragon_save_v1", Context.MODE_PRIVATE)

    fun saveGame(snapshot: GameSaveSnapshot) {
        val currentBestLevel = maxOf(snapshot.highestLevelReached, snapshot.levelNumber, getBestLevel())
        val currentBestScore = maxOf(snapshot.highestScoreReached, snapshot.score, getBestScore())
        val currentBestPower = maxOf(snapshot.highestPowerReached, snapshot.arcanePower, getBestPower())

        prefs.edit()
            .putBoolean("has_save", true)
            .putString("wizard_name", snapshot.wizardName)
            .putInt("level_number", snapshot.levelNumber)
            .putInt("room_index", snapshot.roomIndex)
            .putFloat("wizard_x", snapshot.wizardX)
            .putFloat("wizard_y", snapshot.wizardY)
            .putFloat("hp", snapshot.hp)
            .putFloat("mana", snapshot.mana)
            .putFloat("fatigue", snapshot.fatigue)
            .putInt("arcane_power", snapshot.arcanePower)
            .putInt("score", snapshot.score)
            .putInt("dragon_retries", snapshot.dragonRetriesLeft)
            .putBoolean("dragon_defeated", snapshot.dragonDefeated)
            .putStringSet("keys", snapshot.keys)
            .putStringSet("unlocked_spells", snapshot.unlockedSpells)
            .putStringSet("unlocked_relics", snapshot.unlockedRelics)
            .putStringSet("activated_pylons", snapshot.activatedPylonIds)
            .putStringSet("collected_items", snapshot.collectedItemIds)
            .putStringSet("opened_secrets", snapshot.openedSecretIds)
            .putStringSet("defeated_enemies", snapshot.defeatedEnemyIds)
            .putInt("best_level", currentBestLevel)
            .putInt("best_score", currentBestScore)
            .putInt("best_power", currentBestPower)
            .apply()
    }

    fun hasSavedGame(): Boolean = prefs.getBoolean("has_save", false)

    fun loadGame(): GameSaveSnapshot {
        return GameSaveSnapshot(
            wizardName = prefs.getString("wizard_name", "Mago Errante") ?: "Mago Errante",
            levelNumber = prefs.getInt("level_number", 1),
            roomIndex = prefs.getInt("room_index", 0),
            wizardX = prefs.getFloat("wizard_x", 120f),
            wizardY = prefs.getFloat("wizard_y", 420f),
            hp = prefs.getFloat("hp", 100f),
            mana = prefs.getFloat("mana", 100f),
            fatigue = prefs.getFloat("fatigue", 0f),
            arcanePower = prefs.getInt("arcane_power", 10),
            score = prefs.getInt("score", 0),
            dragonRetriesLeft = prefs.getInt("dragon_retries", 3),
            dragonDefeated = prefs.getBoolean("dragon_defeated", false),
            keys = prefs.getStringSet("keys", emptySet())?.toSet() ?: emptySet(),
            unlockedSpells = prefs.getStringSet(
                "unlocked_spells",
                setOf(SpellType.SPARK_BOLT.name, SpellType.METEOR_LANCE.name)
            )?.toSet() ?: setOf(SpellType.SPARK_BOLT.name, SpellType.METEOR_LANCE.name),
            unlockedRelics = prefs.getStringSet("unlocked_relics", emptySet())?.toSet() ?: emptySet(),
            activatedPylonIds = prefs.getStringSet("activated_pylons", emptySet())?.toSet() ?: emptySet(),
            collectedItemIds = prefs.getStringSet("collected_items", emptySet())?.toSet() ?: emptySet(),
            openedSecretIds = prefs.getStringSet("opened_secrets", emptySet())?.toSet() ?: emptySet(),
            defeatedEnemyIds = prefs.getStringSet("defeated_enemies", emptySet())?.toSet() ?: emptySet(),
            highestLevelReached = getBestLevel(),
            highestScoreReached = getBestScore(),
            highestPowerReached = getBestPower()
        )
    }

    fun updateWizardName(name: String) {
        val clean = name.trim().ifEmpty { "Mago Errante" }.take(18)
        prefs.edit().putString("wizard_name", clean).apply()
    }

    fun getWizardName(): String = prefs.getString("wizard_name", "Mago Errante") ?: "Mago Errante"
    fun getBestLevel(): Int = prefs.getInt("best_level", 1)
    fun getBestScore(): Int = prefs.getInt("best_score", 0)
    fun getBestPower(): Int = prefs.getInt("best_power", 10)
}
