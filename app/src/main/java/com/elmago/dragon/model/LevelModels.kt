package com.elmago.dragon.model

data class PlatformBlock(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val oneWay: Boolean = false,
    val isSecretWall: Boolean = false,
    val secretId: String? = null,
    val isCrumbling: Boolean = false,
    val moveRangeX: Float = 0f,
    val moveRangeY: Float = 0f,
    val moveSpeed: Float = 1.4f,
    val movePhase: Float = 0f
)

data class HazardZone(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val dps: Float = 26f
)

data class WindCurrentZone(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val upwardAccel: Float = 2150f,
    val maxUpwardSpeed: Float = -540f
)

data class RunicPylon(
    val uid: String,
    val x: Float,
    val y: Float,
    val requiredSpell: SpellType? = null,
    val label: String = "Altar Rúnico"
)

data class WallTrap(
    val uid: String,
    val x: Float,
    val y: Float,
    val dirX: Float,
    val dirY: Float = 0f,
    val interval: Float = 2.4f,
    val phaseOffset: Float = 0f,
    val damage: Float = 16f
)

enum class CollectibleType {
    MANA_ORB,
    HEALTH_CRYSTAL,
    ARCANE_TOME_POWER,
    KEY_ARCANE,
    SPELL_NOVA_SCROLL,
    SPELL_FROST_SCROLL,
    SPELL_LIGHTNING_SCROLL,
    RELIC_ARTIFACT,
    FATIGUE_ELIXIR
}

data class CollectibleItem(
    val uid: String,
    val type: CollectibleType,
    val x: Float,
    val y: Float,
    val value: Int = 10,
    val keyId: String? = null,
    val relicType: RelicType? = null,
    var collected: Boolean = false
)

enum class DoorDestinationType {
    NEXT_ROOM,
    PREV_ROOM,
    SECRET_ROOM,
    DRAGON_LAIR,
    PRINCESS_CHAMBER
}

data class RoomPortal(
    val uid: String,
    val x: Float,
    val y: Float,
    val width: Float = 54f,
    val height: Float = 86f,
    val targetRoomIndex: Int,
    val spawnX: Float,
    val spawnY: Float,
    val destinationType: DoorDestinationType,
    val requiredKeyId: String? = null,
    val requiredPylonIds: List<String> = emptyList(),
    val label: String = "Pasaje"
)

data class TorchLight(
    val x: Float,
    val y: Float,
    val radius: Float = 170f,
    val isArcaneBlue: Boolean = false
)

data class RoomDefinition(
    val roomIndex: Int,
    val name: String,
    val isSecretRoom: Boolean = false,
    val isDragonRoom: Boolean = false,
    val hasPrincess: Boolean = false,
    val requiredArcanePowerForDragon: Int = 15,
    val requiredKeyForDragon: String? = null,
    val darkVisibilityMode: Boolean = false,
    val ambientTopColor: Int,
    val ambientBottomColor: Int,
    val platforms: List<PlatformBlock>,
    val hazards: List<HazardZone>,
    val enemies: List<EnemyEntity>,
    val collectibles: List<CollectibleItem>,
    val portals: List<RoomPortal>,
    val torches: List<TorchLight>,
    val pylons: List<RunicPylon> = emptyList(),
    val windZones: List<WindCurrentZone> = emptyList(),
    val wallTraps: List<WallTrap> = emptyList()
)

data class LevelDefinition(
    val levelNumber: Int,
    val title: String,
    val rooms: List<RoomDefinition>,
    val seasonNumber: Int = 1,
    val biomeTheme: String = "CASTLE_ASH",
    val dragonName: String = "Dragón Guardián",
    val princessName: String = "Princesa del Alba"
)

data class SeasonDefinition(
    val seasonNumber: Int,
    val title: String,
    val subtitle: String,
    val levels: List<LevelDefinition>
)
