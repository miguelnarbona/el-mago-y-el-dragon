package com.elmago.dragon.model

enum class SpellType(
    val displayName: String,
    val manaCost: Float,
    val fatigueCost: Float,
    val baseDamage: Float,
    val speed: Float,
    val radius: Float
) {
    SPARK_BOLT("Chispa Arcana", 4f, 1.5f, 18f, 760f, 12f),
    METEOR_LANCE("Lanza Ígnea", 26f, 16f, 68f, 920f, 22f),
    ARCANE_NOVA("Nova Astral", 42f, 28f, 120f, 540f, 46f)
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
    ELF("Elfo Centinela", 55f, 250f, 14f, 180, 42f, 68f),
    DWARF("Enano Acorazado", 110f, 115f, 22f, 260, 48f, 56f),
    TROLL("Troll de Piedra", 210f, 82f, 32f, 420, 68f, 94f),
    WARG("Huargo Sombrío", 75f, 325f, 20f, 230, 66f, 44f)
}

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
    var dashTimer: Float = 0f,
    var dashCooldown: Float = 0f,
    var invulnerableTimer: Float = 0f,
    var castCooldown: Float = 0f,
    var selectedSpecialSpell: SpellType = SpellType.METEOR_LANCE,
    val unlockedSpells: MutableSet<SpellType> = mutableSetOf(SpellType.SPARK_BOLT, SpellType.METEOR_LANCE),
    val collectedKeys: MutableSet<String> = mutableSetOf()
) {
    val isExhausted: Boolean get() = fatigue >= 70f
    val speedMultiplier: Float get() = when {
        fatigue >= 85f -> 0.58f
        fatigue >= 60f -> 0.76f
        fatigue >= 35f -> 0.90f
        else -> 1.0f
    }
    val powerMultiplier: Float get() = (1f + arcanePower * 0.035f) * if (isExhausted) 0.72f else 1f
}

data class ProjectileEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val damage: Float,
    val fromPlayer: Boolean,
    val spellType: SpellType? = null,
    val piercing: Boolean = false,
    var lifeSeconds: Float = 2.6f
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
    var attackCooldown: Float = 1.2f,
    var hurtFlashTimer: Float = 0f,
    var alive: Boolean = true
)

enum class DragonAttackPhase {
    IDLE_HOVER,
    TELEGRAPH_BREATH,
    FIRE_BREATH,
    TELEGRAPH_SWOOP,
    SWOOP_CHARGE,
    METEOR_RAIN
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
    val maxLife: Float = 0.6f
)
