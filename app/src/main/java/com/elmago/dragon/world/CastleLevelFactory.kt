package com.elmago.dragon.world

import android.graphics.Color
import com.elmago.dragon.model.*

object CastleLevelFactory {

    const val VIRTUAL_WIDTH = 1280f
    const val VIRTUAL_HEIGHT = 720f

    fun buildLevel(levelNumber: Int): LevelDefinition {
        return when (levelNumber) {
            1 -> buildLevelOne()
            2 -> buildLevelTwo()
            else -> buildLevelThree()
        }
    }

    private fun buildLevelOne(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "Patio de las Antorchas",
            ambientTopColor = Color.rgb(16, 14, 34),
            ambientBottomColor = Color.rgb(34, 24, 52),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(190f, 500f, 190f, 24f, oneWay = true),
                PlatformBlock(470f, 410f, 210f, 24f, oneWay = true),
                PlatformBlock(820f, 480f, 220f, 24f, oneWay = true),
                PlatformBlock(990f, 340f, 200f, 24f, oneWay = true),
                PlatformBlock(1210f, 210f, 70f, 140f, isSecretWall = true, secretId = "L1_WALL_SECRET_1")
            ),
            hazards = listOf(
                HazardZone(410f, 602f, 120f, 18f, 24f)
            ),
            enemies = listOf(
                EnemyEntity("L1_R0_ELF1", EnemyArchetype.ELF, 540f, 342f),
                EnemyEntity("L1_R0_WARG1", EnemyArchetype.WARG, 880f, 576f)
            ),
            collectibles = listOf(
                CollectibleItem("L1_R0_ORB1", CollectibleType.MANA_ORB, 265f, 455f, 25),
                CollectibleItem("L1_R0_TOME1", CollectibleType.ARCANE_TOME_POWER, 1070f, 295f, 6)
            ),
            portals = listOf(
                RoomPortal("P_L1_0_1", 1170f, 534f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "Galería"),
                RoomPortal("P_L1_0_SEC", 1222f, 254f, targetRoomIndex = 2, spawnX = 100f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "Cripta Oculta")
            ),
            torches = listOf(
                TorchLight(140f, 470f),
                TorchLight(640f, 360f),
                TorchLight(1140f, 290f, isArcaneBlue = true)
            )
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "Galería de los Guardianes",
            ambientTopColor = Color.rgb(20, 15, 38),
            ambientBottomColor = Color.rgb(44, 24, 48),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(160f, 490f, 220f, 24f, oneWay = true),
                PlatformBlock(480f, 370f, 240f, 24f, oneWay = true),
                PlatformBlock(830f, 460f, 230f, 24f, oneWay = true),
                PlatformBlock(930f, 270f, 250f, 24f, oneWay = true)
            ),
            hazards = listOf(
                HazardZone(690f, 602f, 140f, 18f, 28f)
            ),
            enemies = listOf(
                EnemyEntity("L1_R1_DWARF1", EnemyArchetype.DWARF, 430f, 564f),
                EnemyEntity("L1_R1_TROLL1", EnemyArchetype.TROLL, 920f, 526f),
                EnemyEntity("L1_R1_ELF2", EnemyArchetype.ELF, 560f, 302f)
            ),
            collectibles = listOf(
                CollectibleItem("L1_R1_HP1", CollectibleType.HEALTH_CRYSTAL, 240f, 445f, 30),
                CollectibleItem("L1_R1_ELIXIR1", CollectibleType.FATIGUE_ELIXIR, 1030f, 225f, 35)
            ),
            portals = listOf(
                RoomPortal("P_L1_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1090f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "Patio"),
                RoomPortal("P_L1_1_BOSS", 1175f, 534f, targetRoomIndex = 3, spawnX = 110f, spawnY = 540f, destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_RUBY_L1", label = "Guarida Ignis")
            ),
            torches = listOf(
                TorchLight(220f, 430f),
                TorchLight(600f, 310f),
                TorchLight(1120f, 480f, isArcaneBlue = true)
            )
        )

        val room2Secret = RoomDefinition(
            roomIndex = 2,
            name = "Santuario Arcano Secreto",
            isSecretRoom = true,
            ambientTopColor = Color.rgb(10, 26, 46),
            ambientBottomColor = Color.rgb(18, 52, 74),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(320f, 470f, 260f, 24f, oneWay = true),
                PlatformBlock(700f, 360f, 280f, 24f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L1_R2_ELF_GUARD", EnemyArchetype.ELF, 780f, 292f)
            ),
            collectibles = listOf(
                CollectibleItem("L1_R2_KEY", CollectibleType.KEY_ARCANE, 830f, 312f, 50, keyId = "KEY_RUBY_L1"),
                CollectibleItem("L1_R2_TOME", CollectibleType.ARCANE_TOME_POWER, 430f, 422f, 10),
                CollectibleItem("L1_R2_ORB", CollectibleType.MANA_ORB, 500f, 422f, 40)
            ),
            portals = listOf(
                RoomPortal("P_L1_2_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1140f, spawnY = 270f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(350f, 410f, isArcaneBlue = true),
                TorchLight(850f, 300f, isArcaneBlue = true)
            )
        )

        val room3Dragon = RoomDefinition(
            roomIndex = 3,
            name = "Fauces de Ignis el Rojo",
            isDragonRoom = true,
            requiredArcanePowerForDragon = 18,
            requiredKeyForDragon = "KEY_RUBY_L1",
            ambientTopColor = Color.rgb(42, 10, 14),
            ambientBottomColor = Color.rgb(78, 22, 18),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(180f, 470f, 230f, 22f, oneWay = true),
                PlatformBlock(520f, 370f, 230f, 22f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(
                CollectibleItem("L1_R3_ORB", CollectibleType.MANA_ORB, 260f, 425f, 30)
            ),
            portals = emptyList(),
            torches = listOf(
                TorchLight(160f, 420f),
                TorchLight(640f, 310f),
                TorchLight(1100f, 420f)
            )
        )

        return LevelDefinition(
            levelNumber = 1,
            title = "Bastión de las Cenizas",
            rooms = listOf(room0, room1, room2Secret, room3Dragon)
        )
    }

    private fun buildLevelTwo(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "Torre del Crepúsculo",
            ambientTopColor = Color.rgb(18, 12, 36),
            ambientBottomColor = Color.rgb(38, 20, 58),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(180f, 490f, 200f, 24f, oneWay = true),
                PlatformBlock(480f, 380f, 210f, 24f, oneWay = true),
                PlatformBlock(790f, 280f, 230f, 24f, oneWay = true),
                PlatformBlock(0f, 230f, 65f, 140f, isSecretWall = true, secretId = "L2_WALL_SECRET_1")
            ),
            hazards = listOf(
                HazardZone(360f, 602f, 160f, 18f, 30f),
                HazardZone(780f, 602f, 160f, 18f, 30f)
            ),
            enemies = listOf(
                EnemyEntity("L2_R0_WARG1", EnemyArchetype.WARG, 560f, 576f),
                EnemyEntity("L2_R0_ELF1", EnemyArchetype.ELF, 850f, 212f)
            ),
            collectibles = listOf(
                CollectibleItem("L2_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 890f, 235f, 8),
                CollectibleItem("L2_R0_ORB", CollectibleType.MANA_ORB, 540f, 335f, 30)
            ),
            portals = listOf(
                RoomPortal("P_L2_0_1", 1175f, 534f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "Forja"),
                RoomPortal("P_L2_0_SEC", 14f, 274f, targetRoomIndex = 2, spawnX = 1140f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "Archivo Astral")
            ),
            torches = listOf(
                TorchLight(120f, 260f, isArcaneBlue = true),
                TorchLight(600f, 330f),
                TorchLight(1080f, 490f)
            )
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "Forja de los Enanos",
            ambientTopColor = Color.rgb(24, 16, 30),
            ambientBottomColor = Color.rgb(52, 28, 34),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(220f, 470f, 240f, 24f, oneWay = true),
                PlatformBlock(580f, 360f, 240f, 24f, oneWay = true),
                PlatformBlock(920f, 470f, 240f, 24f, oneWay = true)
            ),
            hazards = listOf(
                HazardZone(490f, 602f, 140f, 18f, 32f)
            ),
            enemies = listOf(
                EnemyEntity("L2_R1_DWARF1", EnemyArchetype.DWARF, 340f, 564f),
                EnemyEntity("L2_R1_DWARF2", EnemyArchetype.DWARF, 760f, 564f),
                EnemyEntity("L2_R1_TROLL1", EnemyArchetype.TROLL, 990f, 376f)
            ),
            collectibles = listOf(
                CollectibleItem("L2_R1_HP", CollectibleType.HEALTH_CRYSTAL, 680f, 315f, 35),
                CollectibleItem("L2_R1_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 290f, 425f, 40)
            ),
            portals = listOf(
                RoomPortal("P_L2_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1090f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "Torre"),
                RoomPortal("P_L2_1_BOSS", 1175f, 534f, targetRoomIndex = 3, spawnX = 110f, spawnY = 540f, destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_SAPPHIRE_L2", label = "Trono Abisal")
            ),
            torches = listOf(
                TorchLight(240f, 410f),
                TorchLight(680f, 300f),
                TorchLight(1120f, 480f, isArcaneBlue = true)
            )
        )

        val room2Secret = RoomDefinition(
            roomIndex = 2,
            name = "Archivo Astral Sellado",
            isSecretRoom = true,
            ambientTopColor = Color.rgb(12, 22, 54),
            ambientBottomColor = Color.rgb(24, 44, 88),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(260f, 460f, 260f, 24f, oneWay = true),
                PlatformBlock(640f, 350f, 280f, 24f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L2_R2_WARG_GUARD", EnemyArchetype.WARG, 450f, 576f)
            ),
            collectibles = listOf(
                CollectibleItem("L2_R2_KEY", CollectibleType.KEY_ARCANE, 340f, 412f, 60, keyId = "KEY_SAPPHIRE_L2"),
                CollectibleItem("L2_R2_SCROLL", CollectibleType.SPELL_NOVA_SCROLL, 760f, 302f, 12),
                CollectibleItem("L2_R2_ORB", CollectibleType.MANA_ORB, 830f, 302f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L2_2_0", 1180f, 534f, targetRoomIndex = 0, spawnX = 120f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(340f, 390f, isArcaneBlue = true),
                TorchLight(780f, 290f, isArcaneBlue = true)
            )
        )

        val room3Dragon = RoomDefinition(
            roomIndex = 3,
            name = "Sima de Vaelgor el Sombrío",
            isDragonRoom = true,
            requiredArcanePowerForDragon = 30,
            requiredKeyForDragon = "KEY_SAPPHIRE_L2",
            ambientTopColor = Color.rgb(24, 10, 44),
            ambientBottomColor = Color.rgb(54, 18, 72),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(150f, 470f, 220f, 22f, oneWay = true),
                PlatformBlock(460f, 350f, 240f, 22f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(
                CollectibleItem("L2_R3_ORB", CollectibleType.MANA_ORB, 540f, 305f, 35)
            ),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f, isArcaneBlue = true),
                TorchLight(640f, 290f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 2,
            title = "Ciudadela del Eclipse",
            rooms = listOf(room0, room1, room2Secret, room3Dragon)
        )
    }

    private fun buildLevelThree(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "Salón de los Ecos Reales",
            ambientTopColor = Color.rgb(22, 14, 42),
            ambientBottomColor = Color.rgb(46, 24, 66),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(180f, 490f, 210f, 24f, oneWay = true),
                PlatformBlock(490f, 380f, 230f, 24f, oneWay = true),
                PlatformBlock(840f, 470f, 230f, 24f, oneWay = true),
                PlatformBlock(550f, 220f, 180f, 24f, oneWay = true),
                PlatformBlock(1210f, 180f, 70f, 150f, isSecretWall = true, secretId = "L3_WALL_SECRET_1")
            ),
            hazards = listOf(
                HazardZone(410f, 602f, 180f, 18f, 35f)
            ),
            enemies = listOf(
                EnemyEntity("L3_R0_TROLL1", EnemyArchetype.TROLL, 760f, 526f),
                EnemyEntity("L3_R0_ELF1", EnemyArchetype.ELF, 580f, 152f),
                EnemyEntity("L3_R0_WARG1", EnemyArchetype.WARG, 930f, 426f)
            ),
            collectibles = listOf(
                CollectibleItem("L3_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 620f, 175f, 10),
                CollectibleItem("L3_R0_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 240f, 445f, 45)
            ),
            portals = listOf(
                RoomPortal("P_L3_0_SEC", 1222f, 234f, targetRoomIndex = 1, spawnX = 110f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "Relicario Real"),
                RoomPortal("P_L3_0_BOSS", 1175f, 534f, targetRoomIndex = 2, spawnX = 110f, spawnY = 540f, destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_CROWN_L3", label = "Cámara Imperial")
            ),
            torches = listOf(
                TorchLight(200f, 430f, isArcaneBlue = true),
                TorchLight(640f, 180f, isArcaneBlue = true),
                TorchLight(1130f, 230f, isArcaneBlue = true)
            )
        )

        val room1Secret = RoomDefinition(
            roomIndex = 1,
            name = "Relicario de la Corona",
            isSecretRoom = true,
            ambientTopColor = Color.rgb(28, 22, 54),
            ambientBottomColor = Color.rgb(58, 44, 86),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(350f, 460f, 250f, 24f, oneWay = true),
                PlatformBlock(720f, 350f, 260f, 24f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L3_R1_DWARF_ELITE", EnemyArchetype.DWARF, 480f, 564f)
            ),
            collectibles = listOf(
                CollectibleItem("L3_R1_KEY", CollectibleType.KEY_ARCANE, 840f, 302f, 80, keyId = "KEY_CROWN_L3"),
                CollectibleItem("L3_R1_TOME", CollectibleType.ARCANE_TOME_POWER, 450f, 412f, 14),
                CollectibleItem("L3_R1_HP", CollectibleType.HEALTH_CRYSTAL, 770f, 302f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L3_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1120f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(450f, 390f, isArcaneBlue = true),
                TorchLight(850f, 290f, isArcaneBlue = true)
            )
        )

        val room2Dragon = RoomDefinition(
            roomIndex = 2,
            name = "Altar de Malakor el Ancestral",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 44,
            requiredKeyForDragon = "KEY_CROWN_L3",
            ambientTopColor = Color.rgb(46, 12, 26),
            ambientBottomColor = Color.rgb(86, 22, 42),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(140f, 470f, 220f, 22f, oneWay = true),
                PlatformBlock(450f, 350f, 240f, 22f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(
                CollectibleItem("L3_R2_ORB", CollectibleType.MANA_ORB, 530f, 305f, 45)
            ),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f),
                TorchLight(640f, 290f, isArcaneBlue = true),
                TorchLight(1140f, 460f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 3,
            title = "Cumbre del Dragón Ancestral",
            rooms = listOf(room0, room1Secret, room2Dragon)
        )
    }
}
