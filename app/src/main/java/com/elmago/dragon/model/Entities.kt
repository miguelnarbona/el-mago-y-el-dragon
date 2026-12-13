package com.elmago.dragon.model

enum class SpellType(
    val displayName: String,
    val manaCost: Float,
    val fatigueCost: Float,
    val baseDamage: Float,
    val speed: Float,
    val radius: Float,
    val accentColorHex: Int
) {
    SPARK_BOLT("Chispa Arcana", 4f, 1.5f, 18f, 780f, 12f, 0xFF41E1FF.toInt()),
    METEOR_LANCE("Lanza Ígnea", 24f, 15f, 72f, 940f, 22f, 0xFFFF8C28.toInt()),
    ARCANE_NOVA("Nova Astral", 40f, 26f, 128f, 560f, 48f, 0xFFD76EFF.toInt()),
    FROST_SHARD("Lanza Glacial", 16f, 9f, 44f, 840f, 16f, 0xFF70F5FF.toInt()),
    CHAIN_LIGHTNING("Rayo Encadenado", 30f, 19f, 58f, 1080f, 15f, 0xFFFFE650.toInt())
}

enum class RelicType(
    val title: String,
    val subtitle: String,
    val colorRgb: Int
) {
    EYE_OF_THOTH("Ojo de Thoth", "Revela muros secretos y aumenta +15% daño crítico", 0xFF50F0FF.toInt()),
    DRAGON_SCALE_AMULET("Amuleto de Escama", "-25% daño recibido y +20 HP máximo", 0xFFFF9632.toInt()),
    BOOTS_OF_ZEPHYR("Botas del Céfiro", "Triple salto aéreo y Dash con enfriamiento -30%", 0xFF64FFAA.toInt()),
    CHRONO_CRYSTAL("Cronocristal", "Regeneración de maná +35% y ventana de Parry ampliada", 0xFFD278FF.toInt()),
    VAMPIRIC_RUNE("Runa Carmesí", "Absorbe +6 HP al derrotar enemigos o ejecutar Parry", 0xFFFF466E.toInt())
}

enum class EnemyArchetype(
    val title: String,
    val maxHp: Float,
    val speed: Float,
    val damage: Float,
    val scoreReward: Int,
    val width: Float,
    val height: Float
) {
    ELF("Elfo Centinela", 58f, 255f, 14f, 180, 42f, 68f),
    DWARF("Enano Acorazado", 115f, 118f, 22f, 260, 48f, 56f),
    TROLL("Troll de Piedra", 215f, 84f, 32f, 420, 68f, 94f),
    WARG("Huargo Sombrío", 78f, 330f, 20f, 230, 66f, 44f)
}

enum class EnemyAIState {
    PATROL,
    ALERT,
    ATTACK_WINDUP,
    ATTACK_STRIKE,
    STUNNED
}

data class GhostAfterimage(
    var x: Float,
    var y: Float,
    var facingRight: Boolean,
    var alpha: Float,
    val tintColor: Int
)

data class DamageNumber(
    var x: Float,
    var y: Float,
    var vy: Float,
    val text: String,
    val color: Int,
    val isCritical: Boolean = false,
    var life: Float = 0.85f,
    val maxLife: Float = 0.85f
)

data class WizardEntity(
    var x: Float = 120f,
    var y: Float = 420f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val width: Float = 42f,
    val height: Float = 66f,
    var facingRight: Boolean = true,
    var onGround: Boolean = false,
    var jumpsRemaining: Int = 2,
    var hp: Float = 100f,
    var maxHp: Float = 100f,
    var mana: Float = 100f,
    var maxMana: Float = 100f,
    var fatigue: Float = 0f,
    var arcanePower: Int = 10,
    var shieldActive: Boolean = false,
    var shieldActivatedTimer: Float = 0f,
    var dashTimer: Float = 0f,
    var dashCooldown: Float = 0f,
    var invulnerableTimer: Float = 0f,
    var castCooldown: Float = 0f,
    // Game Feel & Kinematics
    var coyoteTimeTimer: Float = 0f,
    var jumpBufferTimer: Float = 0f,
    var squashScaleX: Float = 1f,
    var squashScaleY: Float = 1f,
    var castRecoilOffset: Float = 0f,
    // Combo & Mastery
    var comboCount: Int = 0,
    var comboTimer: Float = 0f,
    var maxComboReached: Int = 0,
    var selectedSpecialSpell: SpellType = SpellType.METEOR_LANCE,
    val unlockedSpells: MutableSet<SpellType> = mutableSetOf(SpellType.SPARK_BOLT, SpellType.METEOR_LANCE),
    val unlockedRelics: MutableSet<RelicType> = mutableSetOf(),
    val collectedKeys: MutableSet<String> = mutableSetOf(),
    val afterimages: MutableList<GhostAfterimage> = mutableListOf()
) {
    val isExhausted: Boolean get() = fatigue >= 70f

    val maxJumpsAllowed: Int
        get() = if (unlockedRelics.contains(RelicType.BOOTS_OF_ZEPHYR)) 3 else 2

    val isParryWindowActive: Boolean
        get() {
            val window = if (unlockedRelics.contains(RelicType.CHRONO_CRYSTAL)) 0.34f else 0.25f
            return shieldActive && shieldActivatedTimer <= window
        }

    val speedMultiplier: Float
        get() {
            val relicBonus = if (unlockedRelics.contains(RelicType.BOOTS_OF_ZEPHYR)) 1.12f else 1.0f
            val base = when {
                fatigue >= 85f -> 0.58f
                fatigue >= 60f -> 0.76f
                fatigue >= 35f -> 0.90f
                else -> 1.0f
            }
            return base * relicBonus
        }

    val powerMultiplier: Float
        get() {
            val comboBonus = 1f + (comboCount.coerceAtMost(20) * 0.025f)
            return (1f + arcanePower * 0.035f) * comboBonus * if (isExhausted) 0.72f else 1f
        }
}

data class ProjectileEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val damage: Float,
    var fromPlayer: Boolean,
    val spellType: SpellType? = null,
    val piercing: Boolean = false,
    var lifeSeconds: Float = 2.6f,
    var reflected: Boolean = false,
    var chainsRemaining: Int = 0,
    val hitEntityIds: MutableSet<String> = mutableSetOf()
)

data class EnemyEntity(
    val uid: String,
    val archetype: EnemyArchetype,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Float = archetype.maxHp,
    var facingRight: Boolean = false,
    var aiTimer: Float = 0f,
    var aiState: EnemyAIState = EnemyAIState.PATROL,
    var stateTimer: Float = 0f,
    var attackCooldown: Float = 1.2f,
    var hurtFlashTimer: Float = 0f,
    var chillTimer: Float = 0f,
    var alive: Boolean = true
)
data class BossCrystalEntity(
    val uid: String,
    var x: Float,
    var y: Float,
    var hp: Float = 65f,
    val maxHp: Float = 65f,
    var hurtFlashTimer: Float = 0f,
    var alive: Boolean = true
)
enum class DragonAttackPhase {
    IDLE_HOVER,
    TELEGRAPH_BREATH,
    FIRE_BREATH,
    TELEGRAPH_SWOOP,
    SWOOP_CHARGE,
    METEOR_RAIN,
    SUMMON_CRYSTALS,
    STUNNED_EXHAUSTED
}

data class DragonBossEntity(
    val levelNumber: Int,
    val title: String,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val width: Float = 165f,
    val height: Float = 135f,
    var hp: Float,
    val maxHp: Float,
    var phase: DragonAttackPhase = DragonAttackPhase.IDLE_HOVER,
    var phaseTimer: Float = 1.8f,
    var hurtFlashTimer: Float = 0f,
    var punishedForUnpreparedness: Boolean = false,
    var combatStage: Int = 1,
    var crystalsSummonedForStage2: Boolean = false,
    var alive: Boolean = true
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var color: Int,
    var alpha: Int = 255,
    var life: Float = 0.6f,
    val maxLife: Float = 0.6f,
    val gravityScale: Float = 0f
)
