package com.elmago.dragon.model

data class PlatformBlock(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val oneWay: Boolean = false,
    val isSecretWall: Boolean = false,
    val secretId: String? = null
)

data class HazardZone(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val dps: Float = 26f
)

enum class CollectibleType {
    MANA_ORB,
    HEALTH_CRYSTAL,
    ARCANE_TOME_POWER,
    KEY_ARCANE,
    SPELL_NOVA_SCROLL,
    FATIGUE_ELIXIR
}

data class CollectibleItem(
    val uid: String,
    val type: CollectibleType,
    val x: Float,
    val y: Float,
    val value: Int = 10,
    val keyId: String? = null,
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
    val ambientTopColor: Int,
    val ambientBottomColor: Int,
    val platforms: List<PlatformBlock>,
    val hazards: List<HazardZone>,
    val enemies: List<EnemyEntity>,
    val collectibles: List<CollectibleItem>,
    val portals: List<RoomPortal>,
    val torches: List<TorchLight>
)

data class LevelDefinition(
    val levelNumber: Int,
    val title: String,
    val rooms: List<RoomDefinition>
)
