



package com.elmago.dragon.world

import android.graphics.Color
import com.elmago.dragon.model.*

object CastleLevelFactory {

    const val VIRTUAL_WIDTH = 1280f
    const val VIRTUAL_HEIGHT = 720f
    const val TOTAL_LEVELS = 9
    const val LEVELS_PER_SEASON = 3

    fun getSeasonForLevel(levelNumber: Int): SeasonDefinition {
        val clampedLevel = levelNumber.coerceIn(1, TOTAL_LEVELS)
        val seasonNum = ((clampedLevel - 1) / LEVELS_PER_SEASON) + 1
        return buildSeason(seasonNum)
    }

    fun buildSeason(seasonNumber: Int): SeasonDefinition {
        return when (seasonNumber) {
            1 -> SeasonDefinition(
                seasonNumber = 1,
                title = "Temporada I: Bastión y Eclipse",
                subtitle = "El despertar del mago en las fortalezas malditas",
                levels = listOf(buildLevelOne(), buildLevelTwo(), buildLevelThree())
            )
            2 -> SeasonDefinition(
                seasonNumber = 2,
                title = "Temporada II: Tormenta y Vacío",
                subtitle = "Vientos arcanos, altares encadenados y simas de cristal",
                levels = listOf(buildLevelFour(), buildLevelFive(), buildLevelSix())
            )
            else -> SeasonDefinition(
                seasonNumber = 3,
                title = "Temporada III: Trono Dracónico Eterno",
                subtitle = "Pruebas de maestría suprema hasta el corazón del dragón",
                levels = listOf(buildLevelSeven(), buildLevelEight(), buildLevelNine())
            )
        }
    }

    fun buildLevel(levelNumber: Int): LevelDefinition {
        return when (levelNumber.coerceIn(1, TOTAL_LEVELS)) {
            1 -> buildLevelOne()
            2 -> buildLevelTwo()
            3 -> buildLevelThree()
            4 -> buildLevelFour()
            5 -> buildLevelFive()
            6 -> buildLevelSix()
            7 -> buildLevelSeven()
            8 -> buildLevelEight()
            else -> buildLevelNine()
        }
    }

    private fun buildLevelOne(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "01. Patio de las Antorchas",
            ambientTopColor = Color.rgb(16, 22, 46),
            ambientBottomColor = Color.rgb(34, 28, 56),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 350f, 40f, 170f),
                PlatformBlock(0f, 580f, 160f, 40f),
                PlatformBlock(560f, 580f, 220f, 40f),
                PlatformBlock(1100f, 580f, 180f, 40f),
                PlatformBlock(190f, 500f, 190f, 20f, oneWay = true),
                PlatformBlock(470f, 410f, 210f, 20f, oneWay = true, moveRangeX = 52f, moveSpeed = 1.3f),
                PlatformBlock(820f, 480f, 220f, 20f, oneWay = true),
                PlatformBlock(990f, 340f, 200f, 20f, oneWay = true),
                PlatformBlock(1150f, 260f, 60f, 20f, oneWay = true),
                PlatformBlock(1210f, 210f, 70f, 140f, isSecretWall = true, secretId = "L1_WALL_SECRET_1")
            ),
            hazards = listOf(HazardZone(410f, 602f, 120f, 18f, 24f)),
            enemies = listOf(
                EnemyEntity("L1_R0_ELF1", EnemyArchetype.ELF, 540f, 342f),
                EnemyEntity("L1_R0_WARG1", EnemyArchetype.WARG, 880f, 576f)
            ),
            collectibles = listOf(
                CollectibleItem("L1_R0_ORB1", CollectibleType.MANA_ORB, 265f, 455f, 25),
                CollectibleItem("L1_R0_TOME1", CollectibleType.ARCANE_TOME_POWER, 1070f, 295f, 6)
            ),
            portals = listOf(
                RoomPortal("P_L1_0_1", 1170f, 494f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "02. Galería"),
                RoomPortal("P_L1_0_SEC", 1222f, 254f, targetRoomIndex = 3, spawnX = 100f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "04. Cripta Oculta")
            ),
            torches = listOf(
                TorchLight(140f, 470f),
                TorchLight(380f, 530f),
                TorchLight(640f, 360f),
                TorchLight(920f, 430f),
                TorchLight(1140f, 290f, isArcaneBlue = true)
            ),
            windZones = listOf(WindCurrentZone(1035f, 240f, 90f, 340f, upwardAccel = 1950f, maxUpwardSpeed = -460f))
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "02. Galería de los Guardianes",
            ambientTopColor = Color.rgb(20, 18, 44),
            ambientBottomColor = Color.rgb(44, 26, 52),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(340f, 580f, 320f, 40f),
                PlatformBlock(860f, 580f, 260f, 40f),
                PlatformBlock(160f, 490f, 220f, 20f, oneWay = true),
                PlatformBlock(480f, 370f, 240f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(830f, 460f, 230f, 20f, oneWay = true),
                PlatformBlock(930f, 270f, 250f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(690f, 602f, 140f, 18f, 28f)),
            enemies = listOf(
                EnemyEntity("L1_R1_DWARF1", EnemyArchetype.DWARF, 430f, 524f),
                EnemyEntity("L1_R1_TROLL1", EnemyArchetype.TROLL, 920f, 486f),
                EnemyEntity("L1_R1_ELF2", EnemyArchetype.ELF, 560f, 302f)
            ),
            collectibles = listOf(
                CollectibleItem("L1_R1_HP1", CollectibleType.HEALTH_CRYSTAL, 240f, 445f, 30),
                CollectibleItem("L1_R1_FROST_SCROLL", CollectibleType.SPELL_FROST_SCROLL, 590f, 320f, 10),
                CollectibleItem("L1_R1_ELIXIR1", CollectibleType.FATIGUE_ELIXIR, 1030f, 225f, 35)
            ),
            portals = listOf(
                RoomPortal("P_L1_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1090f, spawnY = 500f, destinationType = DoorDestinationType.PREV_ROOM, label = "01. Patio"),
                RoomPortal("P_L1_1_2", 1175f, 534f, targetRoomIndex = 2, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "03. Bastión Sur")
            ),
            torches = listOf(
                TorchLight(220f, 430f),
                TorchLight(480f, 520f),
                TorchLight(600f, 310f),
                TorchLight(960f, 520f),
                TorchLight(1120f, 480f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L1_1", 1060f, 254f, requiredSpell = SpellType.SPARK_BOLT, label = "Altar de Chispa")),
            wallTraps = listOf(WallTrap("TRAP_L1_1", 1235f, 430f, dirX = -1f, interval = 2.6f, phaseOffset = 0.6f, damage = 15f))
        )

        val room2 = RoomDefinition(
            roomIndex = 2,
            name = "03. Bastión de las Almenas",
            ambientTopColor = Color.rgb(24, 16, 42),
            ambientBottomColor = Color.rgb(52, 24, 48),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(200f, 580f, 240f, 40f),
                PlatformBlock(840f, 580f, 260f, 40f),
                PlatformBlock(160f, 470f, 200f, 20f, oneWay = true),
                PlatformBlock(450f, 390f, 190f, 20f, oneWay = true, moveRangeY = 55f, moveSpeed = 1.4f),
                PlatformBlock(740f, 320f, 210f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(980f, 240f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(470f, 602f, 320f, 18f, 30f)),
            enemies = listOf(
                EnemyEntity("L1_R2_WARG1", EnemyArchetype.WARG, 260f, 536f),
                EnemyEntity("L1_R2_DWARF1", EnemyArchetype.DWARF, 920f, 524f),
                EnemyEntity("L1_R2_ELF1", EnemyArchetype.ELF, 1040f, 172f)
            ),
            collectibles = listOf(
                CollectibleItem("L1_R2_ORB_MAIN", CollectibleType.MANA_ORB, 535f, 320f, 35),
                CollectibleItem("L1_R2_TOME_MAIN", CollectibleType.ARCANE_TOME_POWER, 1110f, 195f, 7)
            ),
            portals = listOf(
                RoomPortal("P_L1_2_1", 40f, 534f, targetRoomIndex = 1, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "02. Galería"),
                RoomPortal(
                    "P_L1_2_BOSS", 1175f, 534f, targetRoomIndex = 4, spawnX = 110f, spawnY = 540f,
                    destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_RUBY_L1",
                    requiredPylonIds = listOf("PYLON_L1_1", "PYLON_L1_2"), label = "05. Guarida Ignis"
                )
            ),
            torches = listOf(
                TorchLight(180f, 420f),
                TorchLight(540f, 320f, isArcaneBlue = true),
                TorchLight(920f, 520f),
                TorchLight(1140f, 470f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L1_2", 260f, 454f, requiredSpell = SpellType.METEOR_LANCE, label = "Altar de Lanza")),
            windZones = listOf(WindCurrentZone(630f, 220f, 95f, 360f, upwardAccel = 2050f, maxUpwardSpeed = -490f)),
            wallTraps = listOf(WallTrap("TRAP_L1_2", 1235f, 210f, dirX = -1f, interval = 2.4f, phaseOffset = 1.1f, damage = 16f))
        )

        val room3Secret = RoomDefinition(
            roomIndex = 3,
            name = "04. Santuario Arcano Secreto",
            isSecretRoom = true,
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(10, 28, 52),
            ambientBottomColor = Color.rgb(18, 54, 78),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(1220f, 40f, 60f, 580f),
                PlatformBlock(260f, 580f, 760f, 40f),
                PlatformBlock(320f, 470f, 260f, 20f, oneWay = true),
                PlatformBlock(700f, 360f, 280f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L1_R3_ELF_GUARD", EnemyArchetype.ELF, 780f, 292f),
                EnemyEntity("L1_R3_WARG_GUARD", EnemyArchetype.WARG, 450f, 536f)
            ),
            collectibles = listOf(
                CollectibleItem("L1_R3_KEY", CollectibleType.KEY_ARCANE, 830f, 312f, 50, keyId = "KEY_RUBY_L1"),
                CollectibleItem("L1_R3_RELIC_THOTH", CollectibleType.RELIC_ARTIFACT, 380f, 422f, 100, relicType = RelicType.EYE_OF_THOTH),
                CollectibleItem("L1_R3_TOME", CollectibleType.ARCANE_TOME_POWER, 460f, 422f, 10),
                CollectibleItem("L1_R3_ORB", CollectibleType.MANA_ORB, 530f, 422f, 40)
            ),
            portals = listOf(
                RoomPortal("P_L1_3_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1140f, spawnY = 270f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(240f, 520f, isArcaneBlue = true),
                TorchLight(350f, 410f, isArcaneBlue = true),
                TorchLight(850f, 300f, isArcaneBlue = true),
                TorchLight(1060f, 520f, isArcaneBlue = true)
            )
        )

        val room4Dragon = RoomDefinition(
            roomIndex = 4,
            name = "05. Fauces de Ignis y Princesa Aurelia",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 22,
            requiredKeyForDragon = "KEY_RUBY_L1",
            ambientTopColor = Color.rgb(46, 12, 16),
            ambientBottomColor = Color.rgb(82, 24, 20),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 40f, 40f, 580f),
                PlatformBlock(180f, 470f, 230f, 20f, oneWay = true),
                PlatformBlock(520f, 370f, 230f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(CollectibleItem("L1_R4_ORB", CollectibleType.MANA_ORB, 260f, 425f, 35)),
            portals = emptyList(),
            torches = listOf(
                TorchLight(160f, 420f),
                TorchLight(420f, 540f),
                TorchLight(640f, 310f),
                TorchLight(880f, 540f),
                TorchLight(1100f, 420f)
            )
        )

        return LevelDefinition(
            levelNumber = 1,
            title = "Bastión de las Cenizas",
            rooms = listOf(room0, room1, room2, room3Secret, room4Dragon),
            seasonNumber = 1,
            biomeTheme = "CASTLE_ASH",
            dragonName = "Ignis, Dragón de Ceniza",
            princessName = "Princesa Aurelia"
        )
    }

    private fun buildLevelTwo(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "06. Torre del Crepúsculo",
            ambientTopColor = Color.rgb(20, 14, 42),
            ambientBottomColor = Color.rgb(42, 22, 64),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 370f, 65f, 250f),
                PlatformBlock(120f, 580f, 220f, 40f),
                PlatformBlock(960f, 580f, 320f, 40f),
                PlatformBlock(180f, 490f, 200f, 20f, oneWay = true),
                PlatformBlock(480f, 380f, 210f, 20f, oneWay = true, moveRangeY = 48f, moveSpeed = 1.5f),
                PlatformBlock(790f, 280f, 230f, 20f, oneWay = true),
                PlatformBlock(0f, 230f, 65f, 140f, isSecretWall = true, secretId = "L2_WALL_SECRET_1")
            ),
            hazards = listOf(
                HazardZone(360f, 602f, 160f, 18f, 30f),
                HazardZone(780f, 602f, 160f, 18f, 30f)
            ),
            enemies = listOf(
                EnemyEntity("L2_R0_WARG1", EnemyArchetype.WARG, 560f, 576f),
                EnemyEntity("L2_R0_ELF1", EnemyArchetype.ELF, 850f, 212f),
                EnemyEntity("L2_R0_DWARF1", EnemyArchetype.DWARF, 1020f, 524f)
            ),
            collectibles = listOf(
                CollectibleItem("L2_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 890f, 235f, 8),
                CollectibleItem("L2_R0_RELIC_ZEPHYR", CollectibleType.RELIC_ARTIFACT, 240f, 445f, 120, relicType = RelicType.BOOTS_OF_ZEPHYR),
                CollectibleItem("L2_R0_ORB", CollectibleType.MANA_ORB, 540f, 335f, 30)
            ),
            portals = listOf(
                RoomPortal("P_L2_0_1", 1175f, 494f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "07. Forja"),
                RoomPortal("P_L2_0_SEC", 14f, 274f, targetRoomIndex = 3, spawnX = 1140f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "09. Archivo Astral")
            ),
            torches = listOf(
                TorchLight(120f, 260f, isArcaneBlue = true),
                TorchLight(340f, 520f),
                TorchLight(600f, 330f),
                TorchLight(1080f, 490f)
            )
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "07. Forja de los Enanos",
            ambientTopColor = Color.rgb(26, 18, 34),
            ambientBottomColor = Color.rgb(54, 30, 36),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(260f, 580f, 200f, 40f),
                PlatformBlock(680f, 580f, 240f, 40f),
                PlatformBlock(220f, 470f, 240f, 20f, oneWay = true),
                PlatformBlock(580f, 360f, 240f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(920f, 470f, 240f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(490f, 602f, 160f, 18f, 32f)),
            enemies = listOf(
                EnemyEntity("L2_R1_DWARF1", EnemyArchetype.DWARF, 340f, 524f),
                EnemyEntity("L2_R1_DWARF2", EnemyArchetype.DWARF, 760f, 524f),
                EnemyEntity("L2_R1_TROLL1", EnemyArchetype.TROLL, 990f, 376f)
            ),
            collectibles = listOf(
                CollectibleItem("L2_R1_HP", CollectibleType.HEALTH_CRYSTAL, 680f, 315f, 35),
                CollectibleItem("L2_R1_LIGHTNING", CollectibleType.SPELL_LIGHTNING_SCROLL, 740f, 535f, 12),
                CollectibleItem("L2_R1_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 290f, 425f, 40)
            ),
            portals = listOf(
                RoomPortal("P_L2_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1090f, spawnY = 500f, destinationType = DoorDestinationType.PREV_ROOM, label = "06. Torre"),
                RoomPortal("P_L2_1_2", 1175f, 534f, targetRoomIndex = 2, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "08. Puente Eclipse")
            ),
            torches = listOf(
                TorchLight(240f, 410f),
                TorchLight(440f, 520f),
                TorchLight(680f, 300f),
                TorchLight(920f, 520f),
                TorchLight(1120f, 480f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L2_1", 1040f, 454f, requiredSpell = SpellType.METEOR_LANCE, label = "Altar de la Fragua")),
            wallTraps = listOf(WallTrap("TRAP_L2_1", 1235f, 340f, dirX = -1f, interval = 2.2f, phaseOffset = 0.4f, damage = 18f))
        )

        val room2 = RoomDefinition(
            roomIndex = 2,
            name = "08. Puente del Eclipse",
            ambientTopColor = Color.rgb(18, 12, 46),
            ambientBottomColor = Color.rgb(44, 18, 68),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(80f, 580f, 240f, 40f),
                PlatformBlock(940f, 580f, 300f, 40f),
                PlatformBlock(360f, 480f, 180f, 20f, oneWay = true, moveRangeX = 65f, moveSpeed = 1.55f),
                PlatformBlock(640f, 390f, 180f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(420f, 260f, 220f, 20f, oneWay = true),
                PlatformBlock(840f, 290f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(340f, 602f, 580f, 18f, 34f)),
            enemies = listOf(
                EnemyEntity("L2_R2_ELF_SNIPER", EnemyArchetype.ELF, 920f, 222f),
                EnemyEntity("L2_R2_WARG_BRIDGE", EnemyArchetype.WARG, 1020f, 536f),
                EnemyEntity("L2_R2_DWARF_BRIDGE", EnemyArchetype.DWARF, 160f, 524f)
            ),
            collectibles = listOf(
                CollectibleItem("L2_R2_TOME_BRIDGE", CollectibleType.ARCANE_TOME_POWER, 510f, 215f, 9),
                CollectibleItem("L2_R2_ELIXIR_BRIDGE", CollectibleType.FATIGUE_ELIXIR, 950f, 245f, 40)
            ),
            portals = listOf(
                RoomPortal("P_L2_2_1", 40f, 534f, targetRoomIndex = 1, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "07. Forja"),
                RoomPortal(
                    "P_L2_2_BOSS", 1175f, 534f, targetRoomIndex = 4, spawnX = 110f, spawnY = 540f,
                    destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_SAPPHIRE_L2",
                    requiredPylonIds = listOf("PYLON_L2_1", "PYLON_L2_2"), label = "10. Trono Abisal"
                )
            ),
            torches = listOf(
                TorchLight(180f, 510f, isArcaneBlue = true),
                TorchLight(520f, 210f, isArcaneBlue = true),
                TorchLight(940f, 230f, isArcaneBlue = true),
                TorchLight(1120f, 490f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L2_2", 480f, 244f, requiredSpell = SpellType.FROST_SHARD, label = "Altar Glacial")),
            windZones = listOf(
                WindCurrentZone(280f, 230f, 100f, 350f, upwardAccel = 2150f, maxUpwardSpeed = -520f),
                WindCurrentZone(750f, 240f, 95f, 340f, upwardAccel = 2150f, maxUpwardSpeed = -520f)
            ),
            wallTraps = listOf(
                WallTrap("TRAP_L2_2A", 1235f, 450f, dirX = -1f, interval = 2.1f, phaseOffset = 0.2f, damage = 18f),
                WallTrap("TRAP_L2_2B", 45f, 260f, dirX = 1f, interval = 2.5f, phaseOffset = 1.2f, damage = 18f)
            )
        )

        val room3Secret = RoomDefinition(
            roomIndex = 3,
            name = "09. Archivo Astral Sellado",
            isSecretRoom = true,
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(12, 24, 58),
            ambientBottomColor = Color.rgb(24, 46, 92),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 60f, 580f),
                PlatformBlock(220f, 580f, 780f, 40f),
                PlatformBlock(260f, 460f, 260f, 20f, oneWay = true),
                PlatformBlock(640f, 350f, 280f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L2_R3_WARG_GUARD", EnemyArchetype.WARG, 450f, 536f),
                EnemyEntity("L2_R3_TROLL_GUARD", EnemyArchetype.TROLL, 720f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L2_R3_KEY", CollectibleType.KEY_ARCANE, 340f, 412f, 60, keyId = "KEY_SAPPHIRE_L2"),
                CollectibleItem("L2_R3_SCROLL", CollectibleType.SPELL_NOVA_SCROLL, 760f, 302f, 12),
                CollectibleItem("L2_R3_RELIC_CHRONO", CollectibleType.RELIC_ARTIFACT, 690f, 302f, 140, relicType = RelicType.CHRONO_CRYSTAL),
                CollectibleItem("L2_R3_ORB", CollectibleType.MANA_ORB, 830f, 302f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L2_3_0", 1180f, 534f, targetRoomIndex = 0, spawnX = 120f, spawnY = 500f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(240f, 520f, isArcaneBlue = true),
                TorchLight(340f, 390f, isArcaneBlue = true),
                TorchLight(780f, 290f, isArcaneBlue = true),
                TorchLight(980f, 520f, isArcaneBlue = true)
            )
        )

        val room4Dragon = RoomDefinition(
            roomIndex = 4,
            name = "10. Sima de Vaelgor y Princesa Selene",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 34,
            requiredKeyForDragon = "KEY_SAPPHIRE_L2",
            ambientTopColor = Color.rgb(26, 12, 48),
            ambientBottomColor = Color.rgb(56, 20, 76),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 40f, 40f, 580f),
                PlatformBlock(150f, 470f, 220f, 20f, oneWay = true),
                PlatformBlock(460f, 350f, 240f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(CollectibleItem("L2_R4_ORB", CollectibleType.MANA_ORB, 540f, 305f, 40)),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f, isArcaneBlue = true),
                TorchLight(440f, 540f, isArcaneBlue = true),
                TorchLight(640f, 290f, isArcaneBlue = true),
                TorchLight(920f, 540f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 2,
            title = "Ciudadela del Eclipse",
            rooms = listOf(room0, room1, room2, room3Secret, room4Dragon),
            seasonNumber = 1,
            biomeTheme = "ECLIPSE_CITADEL",
            dragonName = "Vaelgor, Dragón del Eclipse",
            princessName = "Princesa Selene"
        )
    }

    private fun buildLevelThree(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "11. Salón de los Ecos Reales",
            ambientTopColor = Color.rgb(24, 16, 46),
            ambientBottomColor = Color.rgb(48, 26, 70),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 330f, 40f, 190f),
                PlatformBlock(120f, 580f, 240f, 40f),
                PlatformBlock(640f, 580f, 320f, 40f),
                PlatformBlock(180f, 490f, 210f, 20f, oneWay = true),
                PlatformBlock(490f, 380f, 230f, 20f, oneWay = true, moveRangeX = 55f, moveSpeed = 1.5f),
                PlatformBlock(840f, 470f, 230f, 20f, oneWay = true),
                PlatformBlock(550f, 220f, 180f, 20f, oneWay = true),
                PlatformBlock(1110f, 250f, 95f, 20f, oneWay = true),
                PlatformBlock(1210f, 180f, 70f, 150f, isSecretWall = true, secretId = "L3_WALL_SECRET_1")
            ),
            hazards = listOf(HazardZone(410f, 602f, 180f, 18f, 35f)),
            enemies = listOf(
                EnemyEntity("L3_R0_TROLL1", EnemyArchetype.TROLL, 760f, 486f),
                EnemyEntity("L3_R0_ELF1", EnemyArchetype.ELF, 580f, 152f),
                EnemyEntity("L3_R0_WARG1", EnemyArchetype.WARG, 930f, 426f)
            ),
            collectibles = listOf(
                CollectibleItem("L3_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 620f, 175f, 10),
                CollectibleItem("L3_R0_RELIC_SCALE", CollectibleType.RELIC_ARTIFACT, 920f, 425f, 160, relicType = RelicType.DRAGON_SCALE_AMULET),
                CollectibleItem("L3_R0_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 240f, 445f, 45)
            ),
            portals = listOf(
                RoomPortal("P_L3_0_1", 1175f, 534f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "12. Galería Real"),
                RoomPortal("P_L3_0_SEC", 1222f, 234f, targetRoomIndex = 3, spawnX = 110f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "14. Relicario Real")
            ),
            torches = listOf(
                TorchLight(200f, 430f, isArcaneBlue = true),
                TorchLight(440f, 530f),
                TorchLight(640f, 180f, isArcaneBlue = true),
                TorchLight(880f, 530f),
                TorchLight(1130f, 230f, isArcaneBlue = true)
            )
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "12. Galería de los Reyes Caídos",
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(32, 14, 44),
            ambientBottomColor = Color.rgb(66, 22, 58),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(200f, 580f, 260f, 40f),
                PlatformBlock(740f, 580f, 280f, 40f),
                PlatformBlock(170f, 460f, 210f, 20f, oneWay = true),
                PlatformBlock(480f, 370f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(800f, 450f, 220f, 20f, oneWay = true),
                PlatformBlock(920f, 260f, 240f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(490f, 602f, 220f, 18f, 36f)),
            enemies = listOf(
                EnemyEntity("L3_R1_DWARF1", EnemyArchetype.DWARF, 280f, 524f),
                EnemyEntity("L3_R1_DWARF2", EnemyArchetype.DWARF, 820f, 524f),
                EnemyEntity("L3_R1_TROLL_GUARD", EnemyArchetype.TROLL, 900f, 486f),
                EnemyEntity("L3_R1_ELF_HIGH", EnemyArchetype.ELF, 990f, 192f)
            ),
            collectibles = listOf(
                CollectibleItem("L3_R1_HP_MAIN", CollectibleType.HEALTH_CRYSTAL, 240f, 415f, 45),
                CollectibleItem("L3_R1_ORB_MAIN", CollectibleType.MANA_ORB, 580f, 325f, 45)
            ),
            portals = listOf(
                RoomPortal("P_L3_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "11. Salón Real"),
                RoomPortal("P_L3_1_2", 1175f, 534f, targetRoomIndex = 2, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "13. Antesala Trono")
            ),
            torches = listOf(
                TorchLight(210f, 400f, isArcaneBlue = true),
                TorchLight(580f, 310f),
                TorchLight(880f, 520f),
                TorchLight(1100f, 210f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L3_1", 1070f, 244f, requiredSpell = SpellType.ARCANE_NOVA, label = "Altar Astral")),
            wallTraps = listOf(WallTrap("TRAP_L3_1", 1235f, 410f, dirX = -1f, interval = 2.0f, phaseOffset = 0.5f, damage = 20f))
        )

        val room2 = RoomDefinition(
            roomIndex = 2,
            name = "13. Antesala del Trono Ancestral",
            ambientTopColor = Color.rgb(38, 12, 36),
            ambientBottomColor = Color.rgb(76, 20, 50),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(80f, 580f, 220f, 40f),
                PlatformBlock(960f, 580f, 280f, 40f),
                PlatformBlock(350f, 470f, 190f, 20f, oneWay = true, moveRangeY = 60f, moveSpeed = 1.65f),
                PlatformBlock(640f, 380f, 190f, 20f, oneWay = true, moveRangeX = 65f, moveSpeed = 1.6f),
                PlatformBlock(260f, 250f, 230f, 20f, oneWay = true),
                PlatformBlock(860f, 260f, 230f, 20f, oneWay = true, isCrumbling = true)
            ),
            hazards = listOf(HazardZone(320f, 602f, 620f, 18f, 38f)),
            enemies = listOf(
                EnemyEntity("L3_R2_WARG1", EnemyArchetype.WARG, 1030f, 536f),
                EnemyEntity("L3_R2_ELF1", EnemyArchetype.ELF, 330f, 182f),
                EnemyEntity("L3_R2_DWARF_GUARD", EnemyArchetype.DWARF, 920f, 204f),
                EnemyEntity("L3_R2_TROLL_FINAL", EnemyArchetype.TROLL, 1110f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L3_R2_TOME_FINAL", CollectibleType.ARCANE_TOME_POWER, 380f, 205f, 12),
                CollectibleItem("L3_R2_ELIXIR_FINAL", CollectibleType.FATIGUE_ELIXIR, 960f, 215f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L3_2_1", 40f, 534f, targetRoomIndex = 1, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "12. Galería Real"),
                RoomPortal(
                    "P_L3_2_BOSS", 1175f, 534f, targetRoomIndex = 4, spawnX = 110f, spawnY = 540f,
                    destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_CROWN_L3",
                    requiredPylonIds = listOf("PYLON_L3_1", "PYLON_L3_2"), label = "15. Cámara Malakor"
                )
            ),
            torches = listOf(
                TorchLight(180f, 510f, isArcaneBlue = true),
                TorchLight(360f, 190f, isArcaneBlue = true),
                TorchLight(960f, 200f, isArcaneBlue = true),
                TorchLight(1130f, 480f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L3_2", 310f, 234f, requiredSpell = SpellType.CHAIN_LIGHTNING, label = "Altar del Rayo")),
            windZones = listOf(WindCurrentZone(550f, 210f, 100f, 370f, upwardAccel = 2250f, maxUpwardSpeed = -540f)),
            wallTraps = listOf(
                WallTrap("TRAP_L3_2A", 1235f, 440f, dirX = -1f, interval = 1.9f, phaseOffset = 0.3f, damage = 22f),
                WallTrap("TRAP_L3_2B", 45f, 240f, dirX = 1f, interval = 2.3f, phaseOffset = 1.1f, damage = 20f)
            )
        )

        val room3Secret = RoomDefinition(
            roomIndex = 3,
            name = "14. Relicario de la Corona",
            isSecretRoom = true,
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(30, 24, 58),
            ambientBottomColor = Color.rgb(60, 46, 90),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(1220f, 40f, 60f, 580f),
                PlatformBlock(320f, 580f, 660f, 40f),
                PlatformBlock(350f, 460f, 250f, 20f, oneWay = true),
                PlatformBlock(720f, 350f, 260f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L3_R3_DWARF_ELITE", EnemyArchetype.DWARF, 480f, 524f),
                EnemyEntity("L3_R3_TROLL_ELITE", EnemyArchetype.TROLL, 760f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L3_R3_KEY", CollectibleType.KEY_ARCANE, 840f, 302f, 80, keyId = "KEY_CROWN_L3"),
                CollectibleItem("L3_R3_RELIC_VAMP", CollectibleType.RELIC_ARTIFACT, 390f, 412f, 180, relicType = RelicType.VAMPIRIC_RUNE),
                CollectibleItem("L3_R3_TOME", CollectibleType.ARCANE_TOME_POWER, 480f, 412f, 14),
                CollectibleItem("L3_R3_HP", CollectibleType.HEALTH_CRYSTAL, 770f, 302f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L3_3_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1125f, spawnY = 195f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(260f, 520f, isArcaneBlue = true),
                TorchLight(450f, 390f, isArcaneBlue = true),
                TorchLight(850f, 290f, isArcaneBlue = true),
                TorchLight(1040f, 520f, isArcaneBlue = true)
            )
        )

        val room4Dragon = RoomDefinition(
            roomIndex = 4,
            name = "15. Altar de Malakor y Princesa Lyra",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 52,
            requiredKeyForDragon = "KEY_CROWN_L3",
            ambientTopColor = Color.rgb(48, 14, 28),
            ambientBottomColor = Color.rgb(88, 24, 44),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 40f, 40f, 580f),
                PlatformBlock(140f, 470f, 220f, 20f, oneWay = true),
                PlatformBlock(450f, 350f, 240f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(CollectibleItem("L3_R4_ORB", CollectibleType.MANA_ORB, 530f, 305f, 45)),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f),
                TorchLight(420f, 540f),
                TorchLight(640f, 290f, isArcaneBlue = true),
                TorchLight(920f, 540f, isArcaneBlue = true),
                TorchLight(1140f, 460f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 3,
            title = "Cumbre del Dragón Ancestral",
            rooms = listOf(room0, room1, room2, room3Secret, room4Dragon),
            seasonNumber = 1,
            biomeTheme = "ANCIENT_PEAK",
            dragonName = "Malakor, Dragón Ancestral",
            princessName = "Princesa Lyra"
        )
    }

    private fun buildLevelFour(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "16. Cascadas de Cristal Azul",
            ambientTopColor = Color.rgb(8, 30, 58),
            ambientBottomColor = Color.rgb(18, 72, 108),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 340f, 40f, 180f),
                PlatformBlock(120f, 580f, 220f, 40f),
                PlatformBlock(620f, 580f, 260f, 40f),
                PlatformBlock(200f, 480f, 200f, 20f, oneWay = true, moveRangeY = 42f, moveSpeed = 1.6f),
                PlatformBlock(480f, 370f, 220f, 20f, oneWay = true),
                PlatformBlock(820f, 440f, 200f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(1020f, 290f, 180f, 20f, oneWay = true),
                PlatformBlock(1210f, 190f, 70f, 150f, isSecretWall = true, secretId = "L4_WALL_SECRET_1")
            ),
            hazards = listOf(HazardZone(360f, 602f, 240f, 18f, 36f)),
            enemies = listOf(
                EnemyEntity("L4_R0_ELF1", EnemyArchetype.ELF, 540f, 302f),
                EnemyEntity("L4_R0_TROLL1", EnemyArchetype.TROLL, 690f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L4_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 1080f, 245f, 12),
                CollectibleItem("L4_R0_ORB", CollectibleType.MANA_ORB, 260f, 420f, 35)
            ),
            portals = listOf(
                RoomPortal("P_L4_0_1", 1175f, 534f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "17. Gruta Helada"),
                RoomPortal("P_L4_0_SEC", 1222f, 244f, targetRoomIndex = 3, spawnX = 105f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "19. Cámara Glaciar")
            ),
            torches = listOf(
                TorchLight(180f, 430f, isArcaneBlue = true),
                TorchLight(560f, 310f, isArcaneBlue = true),
                TorchLight(920f, 390f, isArcaneBlue = true),
                TorchLight(1130f, 240f, isArcaneBlue = true)
            ),
            windZones = listOf(WindCurrentZone(930f, 230f, 90f, 350f, upwardAccel = 2200f, maxUpwardSpeed = -530f))
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "17. Gruta de los Espejos Helados",
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(10, 24, 52),
            ambientBottomColor = Color.rgb(22, 58, 94),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(180f, 580f, 220f, 40f),
                PlatformBlock(820f, 580f, 260f, 40f),
                PlatformBlock(240f, 460f, 210f, 20f, oneWay = true, moveRangeX = 55f, moveSpeed = 1.7f),
                PlatformBlock(540f, 350f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(860f, 260f, 230f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(430f, 602f, 360f, 18f, 38f)),
            enemies = listOf(
                EnemyEntity("L4_R1_WARG1", EnemyArchetype.WARG, 880f, 536f),
                EnemyEntity("L4_R1_DWARF1", EnemyArchetype.DWARF, 260f, 524f),
                EnemyEntity("L4_R1_ELF1", EnemyArchetype.ELF, 940f, 192f)
            ),
            collectibles = listOf(
                CollectibleItem("L4_R1_HP", CollectibleType.HEALTH_CRYSTAL, 620f, 305f, 45),
                CollectibleItem("L4_R1_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 980f, 215f, 45)
            ),
            portals = listOf(
                RoomPortal("P_L4_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "16. Cascadas"),
                RoomPortal("P_L4_1_2", 1175f, 534f, targetRoomIndex = 2, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "18. Puente de Hielo")
            ),
            torches = listOf(
                TorchLight(240f, 410f, isArcaneBlue = true),
                TorchLight(620f, 290f, isArcaneBlue = true),
                TorchLight(1040f, 210f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L4_1", 960f, 244f, requiredSpell = SpellType.FROST_SHARD, label = "Altar de Escarcha")),
            wallTraps = listOf(WallTrap("TRAP_L4_1", 1235f, 420f, dirX = -1f, interval = 2.0f, phaseOffset = 0.4f, damage = 20f))
        )

        val room2 = RoomDefinition(
            roomIndex = 2,
            name = "18. Puente Suspendido de Glacius",
            ambientTopColor = Color.rgb(12, 22, 48),
            ambientBottomColor = Color.rgb(28, 52, 88),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(100f, 580f, 220f, 40f),
                PlatformBlock(960f, 580f, 280f, 40f),
                PlatformBlock(350f, 470f, 180f, 20f, oneWay = true, moveRangeX = 65f, moveSpeed = 1.75f),
                PlatformBlock(620f, 360f, 180f, 20f, oneWay = true, moveRangeY = 50f, moveSpeed = 1.65f),
                PlatformBlock(880f, 270f, 220f, 20f, oneWay = true, isCrumbling = true)
            ),
            hazards = listOf(HazardZone(350f, 602f, 580f, 18f, 40f)),
            enemies = listOf(
                EnemyEntity("L4_R2_TROLL1", EnemyArchetype.TROLL, 1020f, 486f),
                EnemyEntity("L4_R2_WARG1", EnemyArchetype.WARG, 180f, 536f),
                EnemyEntity("L4_R2_ELF1", EnemyArchetype.ELF, 940f, 202f)
            ),
            collectibles = listOf(
                CollectibleItem("L4_R2_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 225f, 12),
                CollectibleItem("L4_R2_ORB", CollectibleType.MANA_ORB, 700f, 305f, 45)
            ),
            portals = listOf(
                RoomPortal("P_L4_2_1", 40f, 534f, targetRoomIndex = 1, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "17. Gruta Helada"),
                RoomPortal(
                    "P_L4_2_BOSS", 1175f, 534f, targetRoomIndex = 4, spawnX = 110f, spawnY = 540f,
                    destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_SAPPHIRE_L4",
                    requiredPylonIds = listOf("PYLON_L4_1", "PYLON_L4_2"), label = "20. Guarida Glacius"
                )
            ),
            torches = listOf(
                TorchLight(200f, 510f, isArcaneBlue = true),
                TorchLight(680f, 300f, isArcaneBlue = true),
                TorchLight(1120f, 490f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L4_2", 220f, 564f, requiredSpell = SpellType.CHAIN_LIGHTNING, label = "Altar Boreal")),
            windZones = listOf(WindCurrentZone(470f, 220f, 95f, 360f, upwardAccel = 2250f, maxUpwardSpeed = -540f)),
            wallTraps = listOf(
                WallTrap("TRAP_L4_2A", 1235f, 430f, dirX = -1f, interval = 1.9f, phaseOffset = 0.2f, damage = 21f),
                WallTrap("TRAP_L4_2B", 45f, 250f, dirX = 1f, interval = 2.2f, phaseOffset = 1.0f, damage = 21f)
            )
        )

        val room3Secret = RoomDefinition(
            roomIndex = 3,
            name = "19. Cámara Glaciar Oculta",
            isSecretRoom = true,
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(6, 26, 56),
            ambientBottomColor = Color.rgb(14, 64, 98),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(1220f, 40f, 60f, 580f),
                PlatformBlock(280f, 580f, 720f, 40f),
                PlatformBlock(340f, 450f, 260f, 20f, oneWay = true),
                PlatformBlock(720f, 340f, 260f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L4_R3_DWARF1", EnemyArchetype.DWARF, 440f, 524f),
                EnemyEntity("L4_R3_WARG1", EnemyArchetype.WARG, 800f, 536f)
            ),
            collectibles = listOf(
                CollectibleItem("L4_R3_KEY", CollectibleType.KEY_ARCANE, 820f, 292f, 80, keyId = "KEY_SAPPHIRE_L4"),
                CollectibleItem("L4_R3_TOME", CollectibleType.ARCANE_TOME_POWER, 420f, 402f, 14),
                CollectibleItem("L4_R3_HP", CollectibleType.HEALTH_CRYSTAL, 500f, 402f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L4_3_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1125f, spawnY = 205f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(260f, 520f, isArcaneBlue = true),
                TorchLight(440f, 390f, isArcaneBlue = true),
                TorchLight(820f, 280f, isArcaneBlue = true)
            )
        )

        val room4Dragon = RoomDefinition(
            roomIndex = 4,
            name = "20. Dominio de Glacius y Princesa Vespera",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 64,
            requiredKeyForDragon = "KEY_SAPPHIRE_L4",
            ambientTopColor = Color.rgb(12, 24, 58),
            ambientBottomColor = Color.rgb(24, 58, 98),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 40f, 40f, 580f),
                PlatformBlock(160f, 470f, 220f, 20f, oneWay = true),
                PlatformBlock(480f, 350f, 240f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(CollectibleItem("L4_R4_ORB", CollectibleType.MANA_ORB, 540f, 305f, 50)),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f, isArcaneBlue = true),
                TorchLight(520f, 290f, isArcaneBlue = true),
                TorchLight(920f, 540f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 4,
            title = "Cavernas del Zafiro Vivo",
            rooms = listOf(room0, room1, room2, room3Secret, room4Dragon),
            seasonNumber = 2,
            biomeTheme = "CRYSTAL_CAVERN",
            dragonName = "Glacius, Sierpe de Escarcha",
            princessName = "Princesa Vespera"
        )
    }

    private fun buildLevelFive(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "21. Pararrayos de la Cumbre",
            ambientTopColor = Color.rgb(18, 20, 48),
            ambientBottomColor = Color.rgb(42, 36, 78),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 330f, 40f, 190f),
                PlatformBlock(120f, 580f, 220f, 40f),
                PlatformBlock(640f, 580f, 280f, 40f),
                PlatformBlock(210f, 480f, 200f, 20f, oneWay = true),
                PlatformBlock(500f, 370f, 220f, 20f, oneWay = true, moveRangeX = 60f, moveSpeed = 1.75f),
                PlatformBlock(840f, 280f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(1210f, 180f, 70f, 150f, isSecretWall = true, secretId = "L5_WALL_SECRET_1")
            ),
            hazards = listOf(HazardZone(380f, 602f, 220f, 18f, 40f)),
            enemies = listOf(
                EnemyEntity("L5_R0_ELF1", EnemyArchetype.ELF, 560f, 302f),
                EnemyEntity("L5_R0_WARG1", EnemyArchetype.WARG, 720f, 536f),
                EnemyEntity("L5_R0_DWARF1", EnemyArchetype.DWARF, 920f, 224f)
            ),
            collectibles = listOf(
                CollectibleItem("L5_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 235f, 14),
                CollectibleItem("L5_R0_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 260f, 435f, 45)
            ),
            portals = listOf(
                RoomPortal("P_L5_0_1", 1175f, 534f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "22. Turbina Arcana"),
                RoomPortal("P_L5_0_SEC", 1222f, 234f, targetRoomIndex = 3, spawnX = 105f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "24. Nido de Rayos")
            ),
            torches = listOf(
                TorchLight(200f, 420f, isArcaneBlue = true),
                TorchLight(600f, 310f, isArcaneBlue = true),
                TorchLight(1130f, 230f, isArcaneBlue = true)
            ),
            windZones = listOf(WindCurrentZone(740f, 220f, 95f, 360f, upwardAccel = 2300f, maxUpwardSpeed = -550f))
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "22. Turbina de la Tempestad",
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(16, 18, 46),
            ambientBottomColor = Color.rgb(38, 32, 74),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(180f, 580f, 220f, 40f),
                PlatformBlock(840f, 580f, 260f, 40f),
                PlatformBlock(260f, 450f, 210f, 20f, oneWay = true, moveRangeY = 48f, moveSpeed = 1.8f),
                PlatformBlock(560f, 340f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 250f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(440f, 602f, 360f, 18f, 42f)),
            enemies = listOf(
                EnemyEntity("L5_R1_TROLL1", EnemyArchetype.TROLL, 920f, 486f),
                EnemyEntity("L5_R1_ELF1", EnemyArchetype.ELF, 960f, 182f),
                EnemyEntity("L5_R1_DWARF1", EnemyArchetype.DWARF, 260f, 524f)
            ),
            collectibles = listOf(
                CollectibleItem("L5_R1_HP", CollectibleType.HEALTH_CRYSTAL, 640f, 295f, 50),
                CollectibleItem("L5_R1_ORB", CollectibleType.MANA_ORB, 980f, 205f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L5_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "21. Pararrayos"),
                RoomPortal("P_L5_1_2", 1175f, 534f, targetRoomIndex = 2, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "23. Pasarela Ciclón")
            ),
            torches = listOf(
                TorchLight(260f, 400f, isArcaneBlue = true),
                TorchLight(640f, 280f, isArcaneBlue = true),
                TorchLight(1040f, 200f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L5_1", 980f, 234f, requiredSpell = SpellType.CHAIN_LIGHTNING, label = "Altar del Trueno")),
            wallTraps = listOf(WallTrap("TRAP_L5_1", 1235f, 410f, dirX = -1f, interval = 1.85f, phaseOffset = 0.3f, damage = 22f))
        )

        val room2 = RoomDefinition(
            roomIndex = 2,
            name = "23. Pasarela del Ciclón Eléctrico",
            ambientTopColor = Color.rgb(20, 16, 44),
            ambientBottomColor = Color.rgb(48, 28, 68),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(100f, 580f, 220f, 40f),
                PlatformBlock(960f, 580f, 280f, 40f),
                PlatformBlock(350f, 470f, 180f, 20f, oneWay = true, moveRangeX = 70f, moveSpeed = 1.8f),
                PlatformBlock(620f, 350f, 180f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 260f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(340f, 602f, 580f, 18f, 44f)),
            enemies = listOf(
                EnemyEntity("L5_R2_WARG1", EnemyArchetype.WARG, 1020f, 536f),
                EnemyEntity("L5_R2_DWARF1", EnemyArchetype.DWARF, 180f, 524f),
                EnemyEntity("L5_R2_TROLL1", EnemyArchetype.TROLL, 940f, 166f)
            ),
            collectibles = listOf(
                CollectibleItem("L5_R2_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 215f, 14),
                CollectibleItem("L5_R2_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 690f, 305f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L5_2_1", 40f, 534f, targetRoomIndex = 1, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "22. Turbina"),
                RoomPortal(
                    "P_L5_2_BOSS", 1175f, 534f, targetRoomIndex = 4, spawnX = 110f, spawnY = 540f,
                    destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_LIGHTNING_L5",
                    requiredPylonIds = listOf("PYLON_L5_1", "PYLON_L5_2"), label = "25. Trono Thalor"
                )
            ),
            torches = listOf(
                TorchLight(200f, 510f, isArcaneBlue = true),
                TorchLight(680f, 290f, isArcaneBlue = true),
                TorchLight(1120f, 490f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L5_2", 220f, 564f, requiredSpell = SpellType.ARCANE_NOVA, label = "Altar Voltaico")),
            windZones = listOf(WindCurrentZone(470f, 210f, 95f, 370f, upwardAccel = 2320f, maxUpwardSpeed = -555f)),
            wallTraps = listOf(
                WallTrap("TRAP_L5_2A", 1235f, 420f, dirX = -1f, interval = 1.8f, phaseOffset = 0.25f, damage = 22f),
                WallTrap("TRAP_L5_2B", 45f, 240f, dirX = 1f, interval = 2.1f, phaseOffset = 1.0f, damage = 22f)
            )
        )

        val room3Secret = RoomDefinition(
            roomIndex = 3,
            name = "24. Nido de Rayos Oculto",
            isSecretRoom = true,
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(14, 18, 52),
            ambientBottomColor = Color.rgb(34, 42, 92),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(1220f, 40f, 60f, 580f),
                PlatformBlock(280f, 580f, 720f, 40f),
                PlatformBlock(340f, 450f, 260f, 20f, oneWay = true),
                PlatformBlock(720f, 340f, 260f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L5_R3_ELF1", EnemyArchetype.ELF, 440f, 382f),
                EnemyEntity("L5_R3_TROLL1", EnemyArchetype.TROLL, 780f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L5_R3_KEY", CollectibleType.KEY_ARCANE, 820f, 292f, 90, keyId = "KEY_LIGHTNING_L5"),
                CollectibleItem("L5_R3_TOME", CollectibleType.ARCANE_TOME_POWER, 420f, 402f, 15),
                CollectibleItem("L5_R3_ORB", CollectibleType.MANA_ORB, 500f, 402f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L5_3_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1125f, spawnY = 195f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(260f, 520f, isArcaneBlue = true),
                TorchLight(440f, 390f, isArcaneBlue = true),
                TorchLight(820f, 280f, isArcaneBlue = true)
            )
        )

        val room4Dragon = RoomDefinition(
            roomIndex = 4,
            name = "25. Cumbre de Thalor y Princesa Astra",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 78,
            requiredKeyForDragon = "KEY_LIGHTNING_L5",
            ambientTopColor = Color.rgb(22, 18, 54),
            ambientBottomColor = Color.rgb(54, 34, 86),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 40f, 40f, 580f),
                PlatformBlock(160f, 470f, 220f, 20f, oneWay = true),
                PlatformBlock(480f, 350f, 240f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(CollectibleItem("L5_R4_ORB", CollectibleType.MANA_ORB, 540f, 305f, 55)),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f, isArcaneBlue = true),
                TorchLight(520f, 290f, isArcaneBlue = true),
                TorchLight(920f, 540f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 5,
            title = "Forja de los Relámpagos",
            rooms = listOf(room0, room1, room2, room3Secret, room4Dragon),
            seasonNumber = 2,
            biomeTheme = "STORM_FORGE",
            dragonName = "Thalor, Titán de la Tempestad",
            princessName = "Princesa Astra"
        )
    }

    private fun buildLevelSix(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "26. Portal de las Estrellas Caídas",
            ambientTopColor = Color.rgb(14, 10, 38),
            ambientBottomColor = Color.rgb(36, 18, 72),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 330f, 40f, 190f),
                PlatformBlock(120f, 580f, 220f, 40f),
                PlatformBlock(640f, 580f, 280f, 40f),
                PlatformBlock(210f, 480f, 200f, 20f, oneWay = true, moveRangeX = 55f, moveSpeed = 1.85f),
                PlatformBlock(500f, 370f, 220f, 20f, oneWay = true, moveRangeY = 48f, moveSpeed = 1.75f),
                PlatformBlock(840f, 270f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(1210f, 180f, 70f, 150f, isSecretWall = true, secretId = "L6_WALL_SECRET_1")
            ),
            hazards = listOf(HazardZone(380f, 602f, 220f, 18f, 44f)),
            enemies = listOf(
                EnemyEntity("L6_R0_ELF1", EnemyArchetype.ELF, 560f, 302f),
                EnemyEntity("L6_R0_WARG1", EnemyArchetype.WARG, 720f, 536f),
                EnemyEntity("L6_R0_TROLL1", EnemyArchetype.TROLL, 920f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L6_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 225f, 16),
                CollectibleItem("L6_R0_HP", CollectibleType.HEALTH_CRYSTAL, 260f, 435f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L6_0_1", 1175f, 534f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "27. Esfera Astral"),
                RoomPortal("P_L6_0_SEC", 1222f, 234f, targetRoomIndex = 3, spawnX = 105f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "29. Sanctum del Vacío")
            ),
            torches = listOf(
                TorchLight(200f, 420f, isArcaneBlue = true),
                TorchLight(600f, 310f, isArcaneBlue = true),
                TorchLight(1130f, 230f, isArcaneBlue = true)
            ),
            windZones = listOf(WindCurrentZone(740f, 220f, 95f, 360f, upwardAccel = 2350f, maxUpwardSpeed = -560f))
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "27. Esfera de los Constelaciones Rotas",
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(12, 8, 34),
            ambientBottomColor = Color.rgb(32, 16, 68),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(180f, 580f, 220f, 40f),
                PlatformBlock(840f, 580f, 260f, 40f),
                PlatformBlock(260f, 450f, 210f, 20f, oneWay = true, moveRangeX = 65f, moveSpeed = 1.85f),
                PlatformBlock(560f, 340f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 250f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(440f, 602f, 360f, 18f, 46f)),
            enemies = listOf(
                EnemyEntity("L6_R1_TROLL1", EnemyArchetype.TROLL, 920f, 486f),
                EnemyEntity("L6_R1_ELF1", EnemyArchetype.ELF, 960f, 182f),
                EnemyEntity("L6_R1_DWARF1", EnemyArchetype.DWARF, 260f, 524f)
            ),
            collectibles = listOf(
                CollectibleItem("L6_R1_ORB", CollectibleType.MANA_ORB, 640f, 295f, 55),
                CollectibleItem("L6_R1_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 980f, 205f, 50)
            ),
            portals = listOf(
                RoomPortal("P_L6_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "26. Portal Estelar"),
                RoomPortal("P_L6_1_2", 1175f, 534f, targetRoomIndex = 2, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "28. Abismo Estelar")
            ),
            torches = listOf(
                TorchLight(260f, 400f, isArcaneBlue = true),
                TorchLight(640f, 280f, isArcaneBlue = true),
                TorchLight(1040f, 200f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L6_1", 980f, 234f, requiredSpell = SpellType.ARCANE_NOVA, label = "Altar Cósmico")),
            wallTraps = listOf(WallTrap("TRAP_L6_1", 1235f, 410f, dirX = -1f, interval = 1.75f, phaseOffset = 0.3f, damage = 24f))
        )

        val room2 = RoomDefinition(
            roomIndex = 2,
            name = "28. Abismo de los Ecos Astrales",
            ambientTopColor = Color.rgb(16, 10, 42),
            ambientBottomColor = Color.rgb(42, 18, 76),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(100f, 580f, 220f, 40f),
                PlatformBlock(960f, 580f, 280f, 40f),
                PlatformBlock(350f, 470f, 180f, 20f, oneWay = true, moveRangeX = 75f, moveSpeed = 1.9f),
                PlatformBlock(620f, 350f, 180f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 260f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(340f, 602f, 580f, 18f, 48f)),
            enemies = listOf(
                EnemyEntity("L6_R2_WARG1", EnemyArchetype.WARG, 1020f, 536f),
                EnemyEntity("L6_R2_DWARF1", EnemyArchetype.DWARF, 180f, 524f),
                EnemyEntity("L6_R2_TROLL1", EnemyArchetype.TROLL, 940f, 166f)
            ),
            collectibles = listOf(
                CollectibleItem("L6_R2_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 215f, 16),
                CollectibleItem("L6_R2_HP", CollectibleType.HEALTH_CRYSTAL, 690f, 305f, 55)
            ),
            portals = listOf(
                RoomPortal("P_L6_2_1", 40f, 534f, targetRoomIndex = 1, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "27. Esfera Astral"),
                RoomPortal(
                    "P_L6_2_BOSS", 1175f, 534f, targetRoomIndex = 4, spawnX = 110f, spawnY = 540f,
                    destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_VOID_L6",
                    requiredPylonIds = listOf("PYLON_L6_1", "PYLON_L6_2"), label = "30. Trono Nyxaroth"
                )
            ),
            torches = listOf(
                TorchLight(200f, 510f, isArcaneBlue = true),
                TorchLight(680f, 290f, isArcaneBlue = true),
                TorchLight(1120f, 490f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L6_2", 220f, 564f, requiredSpell = SpellType.CHAIN_LIGHTNING, label = "Altar del Vacío")),
            windZones = listOf(WindCurrentZone(470f, 210f, 95f, 370f, upwardAccel = 2380f, maxUpwardSpeed = -565f)),
            wallTraps = listOf(
                WallTrap("TRAP_L6_2A", 1235f, 420f, dirX = -1f, interval = 1.75f, phaseOffset = 0.2f, damage = 24f),
                WallTrap("TRAP_L6_2B", 45f, 240f, dirX = 1f, interval = 2.0f, phaseOffset = 0.9f, damage = 24f)
            )
        )

        val room3Secret = RoomDefinition(
            roomIndex = 3,
            name = "29. Sanctum del Vacío Sellado",
            isSecretRoom = true,
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(10, 6, 30),
            ambientBottomColor = Color.rgb(28, 14, 62),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(1220f, 40f, 60f, 580f),
                PlatformBlock(280f, 580f, 720f, 40f),
                PlatformBlock(340f, 450f, 260f, 20f, oneWay = true),
                PlatformBlock(720f, 340f, 260f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L6_R3_ELF1", EnemyArchetype.ELF, 440f, 382f),
                EnemyEntity("L6_R3_TROLL1", EnemyArchetype.TROLL, 780f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L6_R3_KEY", CollectibleType.KEY_ARCANE, 820f, 292f, 100, keyId = "KEY_VOID_L6"),
                CollectibleItem("L6_R3_TOME", CollectibleType.ARCANE_TOME_POWER, 420f, 402f, 18),
                CollectibleItem("L6_R3_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 500f, 402f, 55)
            ),
            portals = listOf(
                RoomPortal("P_L6_3_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1125f, spawnY = 195f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(260f, 520f, isArcaneBlue = true),
                TorchLight(440f, 390f, isArcaneBlue = true),
                TorchLight(820f, 280f, isArcaneBlue = true)
            )
        )

        val room4Dragon = RoomDefinition(
            roomIndex = 4,
            name = "30. Trono de Nyxaroth y Princesa Elowen",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 94,
            requiredKeyForDragon = "KEY_VOID_L6",
            ambientTopColor = Color.rgb(18, 10, 46),
            ambientBottomColor = Color.rgb(46, 20, 82),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 40f, 40f, 580f),
                PlatformBlock(160f, 470f, 220f, 20f, oneWay = true),
                PlatformBlock(480f, 350f, 240f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(CollectibleItem("L6_R4_ORB", CollectibleType.MANA_ORB, 540f, 305f, 60)),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f, isArcaneBlue = true),
                TorchLight(520f, 290f, isArcaneBlue = true),
                TorchLight(920f, 540f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 6,
            title = "Observatorio del Vacío",
            rooms = listOf(room0, room1, room2, room3Secret, room4Dragon),
            seasonNumber = 2,
            biomeTheme = "VOID_OBSERVATORY",
            dragonName = "Nyxaroth, Devorador Astral",
            princessName = "Princesa Elowen"
        )
    }

    private fun buildLevelSeven(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "31. Fosa de Obsidiana Ardiente",
            ambientTopColor = Color.rgb(42, 10, 14),
            ambientBottomColor = Color.rgb(86, 22, 18),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 330f, 40f, 190f),
                PlatformBlock(120f, 580f, 220f, 40f),
                PlatformBlock(640f, 580f, 280f, 40f),
                PlatformBlock(210f, 480f, 200f, 20f, oneWay = true, moveRangeX = 65f, moveSpeed = 1.9f),
                PlatformBlock(500f, 370f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(840f, 270f, 220f, 20f, oneWay = true),
                PlatformBlock(1210f, 180f, 70f, 150f, isSecretWall = true, secretId = "L7_WALL_SECRET_1")
            ),
            hazards = listOf(HazardZone(380f, 602f, 220f, 18f, 48f)),
            enemies = listOf(
                EnemyEntity("L7_R0_TROLL1", EnemyArchetype.TROLL, 560f, 276f),
                EnemyEntity("L7_R0_WARG1", EnemyArchetype.WARG, 720f, 536f),
                EnemyEntity("L7_R0_DWARF1", EnemyArchetype.DWARF, 920f, 214f)
            ),
            collectibles = listOf(
                CollectibleItem("L7_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 225f, 18),
                CollectibleItem("L7_R0_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 260f, 435f, 55)
            ),
            portals = listOf(
                RoomPortal("P_L7_0_1", 1175f, 534f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "32. Galería Magma"),
                RoomPortal("P_L7_0_SEC", 1222f, 234f, targetRoomIndex = 3, spawnX = 105f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "34. Cripta de Basalto")
            ),
            torches = listOf(
                TorchLight(200f, 420f),
                TorchLight(600f, 310f),
                TorchLight(1130f, 230f, isArcaneBlue = true)
            ),
            windZones = listOf(WindCurrentZone(740f, 220f, 95f, 360f, upwardAccel = 2400f, maxUpwardSpeed = -570f))
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "32. Galería de los Ríos de Magma",
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(48, 12, 12),
            ambientBottomColor = Color.rgb(92, 26, 16),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(180f, 580f, 220f, 40f),
                PlatformBlock(840f, 580f, 260f, 40f),
                PlatformBlock(260f, 450f, 210f, 20f, oneWay = true, moveRangeY = 52f, moveSpeed = 1.95f),
                PlatformBlock(560f, 340f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 250f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(440f, 602f, 360f, 18f, 50f)),
            enemies = listOf(
                EnemyEntity("L7_R1_TROLL1", EnemyArchetype.TROLL, 920f, 486f),
                EnemyEntity("L7_R1_ELF1", EnemyArchetype.ELF, 960f, 182f),
                EnemyEntity("L7_R1_DWARF1", EnemyArchetype.DWARF, 260f, 524f)
            ),
            collectibles = listOf(
                CollectibleItem("L7_R1_HP", CollectibleType.HEALTH_CRYSTAL, 640f, 295f, 60),
                CollectibleItem("L7_R1_ORB", CollectibleType.MANA_ORB, 980f, 205f, 60)
            ),
            portals = listOf(
                RoomPortal("P_L7_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "31. Fosa Obsidiana"),
                RoomPortal("P_L7_1_2", 1175f, 534f, targetRoomIndex = 2, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "33. Puente de Ceniza")
            ),
            torches = listOf(
                TorchLight(260f, 400f),
                TorchLight(640f, 280f),
                TorchLight(1040f, 200f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L7_1", 980f, 234f, requiredSpell = SpellType.METEOR_LANCE, label = "Altar Ígneo")),
            wallTraps = listOf(WallTrap("TRAP_L7_1", 1235f, 410f, dirX = -1f, interval = 1.7f, phaseOffset = 0.25f, damage = 25f))
        )

        val room2 = RoomDefinition(
            roomIndex = 2,
            name = "33. Puente de Basalto Incandescente",
            ambientTopColor = Color.rgb(52, 14, 14),
            ambientBottomColor = Color.rgb(98, 30, 18),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(100f, 580f, 220f, 40f),
                PlatformBlock(960f, 580f, 280f, 40f),
                PlatformBlock(350f, 470f, 180f, 20f, oneWay = true, moveRangeX = 75f, moveSpeed = 1.95f),
                PlatformBlock(620f, 350f, 180f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 260f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(340f, 602f, 580f, 18f, 52f)),
            enemies = listOf(
                EnemyEntity("L7_R2_WARG1", EnemyArchetype.WARG, 1020f, 536f),
                EnemyEntity("L7_R2_DWARF1", EnemyArchetype.DWARF, 180f, 524f),
                EnemyEntity("L7_R2_TROLL1", EnemyArchetype.TROLL, 940f, 166f)
            ),
            collectibles = listOf(
                CollectibleItem("L7_R2_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 215f, 18),
                CollectibleItem("L7_R2_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 690f, 305f, 60)
            ),
            portals = listOf(
                RoomPortal("P_L7_2_1", 40f, 534f, targetRoomIndex = 1, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "32. Galería Magma"),
                RoomPortal(
                    "P_L7_2_BOSS", 1175f, 534f, targetRoomIndex = 4, spawnX = 110f, spawnY = 540f,
                    destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_MAGMA_L7",
                    requiredPylonIds = listOf("PYLON_L7_1", "PYLON_L7_2"), label = "35. Caldera Kragor"
                )
            ),
            torches = listOf(
                TorchLight(200f, 510f),
                TorchLight(680f, 290f),
                TorchLight(1120f, 490f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L7_2", 220f, 564f, requiredSpell = SpellType.FROST_SHARD, label = "Altar de Enfriamiento")),
            windZones = listOf(WindCurrentZone(470f, 210f, 95f, 370f, upwardAccel = 2400f, maxUpwardSpeed = -575f)),
            wallTraps = listOf(
                WallTrap("TRAP_L7_2A", 1235f, 420f, dirX = -1f, interval = 1.7f, phaseOffset = 0.2f, damage = 25f),
                WallTrap("TRAP_L7_2B", 45f, 240f, dirX = 1f, interval = 1.95f, phaseOffset = 0.9f, damage = 25f)
            )
        )

        val room3Secret = RoomDefinition(
            roomIndex = 3,
            name = "34. Cripta de Basalto Secreta",
            isSecretRoom = true,
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(36, 12, 18),
            ambientBottomColor = Color.rgb(78, 24, 24),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(1220f, 40f, 60f, 580f),
                PlatformBlock(280f, 580f, 720f, 40f),
                PlatformBlock(340f, 450f, 260f, 20f, oneWay = true),
                PlatformBlock(720f, 340f, 260f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L7_R3_DWARF1", EnemyArchetype.DWARF, 440f, 524f),
                EnemyEntity("L7_R3_TROLL1", EnemyArchetype.TROLL, 780f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L7_R3_KEY", CollectibleType.KEY_ARCANE, 820f, 292f, 110, keyId = "KEY_MAGMA_L7"),
                CollectibleItem("L7_R3_TOME", CollectibleType.ARCANE_TOME_POWER, 420f, 402f, 20),
                CollectibleItem("L7_R3_HP", CollectibleType.HEALTH_CRYSTAL, 500f, 402f, 60)
            ),
            portals = listOf(
                RoomPortal("P_L7_3_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1125f, spawnY = 195f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(260f, 520f, isArcaneBlue = true),
                TorchLight(440f, 390f, isArcaneBlue = true),
                TorchLight(820f, 280f, isArcaneBlue = true)
            )
        )

        val room4Dragon = RoomDefinition(
            roomIndex = 4,
            name = "35. Caldera de Kragor y Princesa Morgana",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 110,
            requiredKeyForDragon = "KEY_MAGMA_L7",
            ambientTopColor = Color.rgb(54, 12, 14),
            ambientBottomColor = Color.rgb(98, 28, 18),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 40f, 40f, 580f),
                PlatformBlock(160f, 470f, 220f, 20f, oneWay = true),
                PlatformBlock(480f, 350f, 240f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(CollectibleItem("L7_R4_ORB", CollectibleType.MANA_ORB, 540f, 305f, 65)),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f),
                TorchLight(520f, 290f),
                TorchLight(920f, 540f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 7,
            title = "Catacumbas de Obsidiana",
            rooms = listOf(room0, room1, room2, room3Secret, room4Dragon),
            seasonNumber = 3,
            biomeTheme = "OBSIDIAN_CATACOMBS",
            dragonName = "Kragor, Coloso de Magma",
            princessName = "Princesa Morgana"
        )
    }

    private fun buildLevelEight(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "36. Claustro de las Sombras",
            ambientTopColor = Color.rgb(22, 12, 42),
            ambientBottomColor = Color.rgb(54, 22, 74),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 330f, 40f, 190f),
                PlatformBlock(120f, 580f, 220f, 40f),
                PlatformBlock(640f, 580f, 280f, 40f),
                PlatformBlock(210f, 480f, 200f, 20f, oneWay = true, moveRangeX = 70f, moveSpeed = 2.0f),
                PlatformBlock(500f, 370f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(840f, 270f, 220f, 20f, oneWay = true),
                PlatformBlock(1210f, 180f, 70f, 150f, isSecretWall = true, secretId = "L8_WALL_SECRET_1")
            ),
            hazards = listOf(HazardZone(380f, 602f, 220f, 18f, 52f)),
            enemies = listOf(
                EnemyEntity("L8_R0_ELF1", EnemyArchetype.ELF, 560f, 302f),
                EnemyEntity("L8_R0_TROLL1", EnemyArchetype.TROLL, 720f, 486f),
                EnemyEntity("L8_R0_WARG1", EnemyArchetype.WARG, 920f, 226f)
            ),
            collectibles = listOf(
                CollectibleItem("L8_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 225f, 20),
                CollectibleItem("L8_R0_HP", CollectibleType.HEALTH_CRYSTAL, 260f, 435f, 60)
            ),
            portals = listOf(
                RoomPortal("P_L8_0_1", 1175f, 534f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "37. Sala Ocaso"),
                RoomPortal("P_L8_0_SEC", 1222f, 234f, targetRoomIndex = 3, spawnX = 105f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "39. Archivo Umbrío")
            ),
            torches = listOf(
                TorchLight(200f, 420f, isArcaneBlue = true),
                TorchLight(600f, 310f, isArcaneBlue = true),
                TorchLight(1130f, 230f, isArcaneBlue = true)
            ),
            windZones = listOf(WindCurrentZone(740f, 220f, 95f, 360f, upwardAccel = 2450f, maxUpwardSpeed = -580f))
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "37. Sala de los Ecos del Ocaso",
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(24, 10, 44),
            ambientBottomColor = Color.rgb(58, 20, 78),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(180f, 580f, 220f, 40f),
                PlatformBlock(840f, 580f, 260f, 40f),
                PlatformBlock(260f, 450f, 210f, 20f, oneWay = true, moveRangeY = 55f, moveSpeed = 2.0f),
                PlatformBlock(560f, 340f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 250f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(440f, 602f, 360f, 18f, 54f)),
            enemies = listOf(
                EnemyEntity("L8_R1_TROLL1", EnemyArchetype.TROLL, 920f, 486f),
                EnemyEntity("L8_R1_ELF1", EnemyArchetype.ELF, 960f, 182f),
                EnemyEntity("L8_R1_DWARF1", EnemyArchetype.DWARF, 260f, 524f)
            ),
            collectibles = listOf(
                CollectibleItem("L8_R1_ORB", CollectibleType.MANA_ORB, 640f, 295f, 65),
                CollectibleItem("L8_R1_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 980f, 205f, 60)
            ),
            portals = listOf(
                RoomPortal("P_L8_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "36. Claustro"),
                RoomPortal("P_L8_1_2", 1175f, 534f, targetRoomIndex = 2, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "38. Abismo Umbrax")
            ),
            torches = listOf(
                TorchLight(260f, 400f, isArcaneBlue = true),
                TorchLight(640f, 280f, isArcaneBlue = true),
                TorchLight(1040f, 200f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L8_1", 980f, 234f, requiredSpell = SpellType.CHAIN_LIGHTNING, label = "Altar del Crepúsculo")),
            wallTraps = listOf(WallTrap("TRAP_L8_1", 1235f, 410f, dirX = -1f, interval = 1.65f, phaseOffset = 0.25f, damage = 26f))
        )

        val room2 = RoomDefinition(
            roomIndex = 2,
            name = "38. Abismo del Ocaso Eterno",
            ambientTopColor = Color.rgb(28, 12, 48),
            ambientBottomColor = Color.rgb(64, 24, 82),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(100f, 580f, 220f, 40f),
                PlatformBlock(960f, 580f, 280f, 40f),
                PlatformBlock(350f, 470f, 180f, 20f, oneWay = true, moveRangeX = 80f, moveSpeed = 2.0f),
                PlatformBlock(620f, 350f, 180f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 260f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(340f, 602f, 580f, 18f, 56f)),
            enemies = listOf(
                EnemyEntity("L8_R2_WARG1", EnemyArchetype.WARG, 1020f, 536f),
                EnemyEntity("L8_R2_DWARF1", EnemyArchetype.DWARF, 180f, 524f),
                EnemyEntity("L8_R2_TROLL1", EnemyArchetype.TROLL, 940f, 166f)
            ),
            collectibles = listOf(
                CollectibleItem("L8_R2_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 215f, 20),
                CollectibleItem("L8_R2_HP", CollectibleType.HEALTH_CRYSTAL, 690f, 305f, 65)
            ),
            portals = listOf(
                RoomPortal("P_L8_2_1", 40f, 534f, targetRoomIndex = 1, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "37. Sala Ocaso"),
                RoomPortal(
                    "P_L8_2_BOSS", 1175f, 534f, targetRoomIndex = 4, spawnX = 110f, spawnY = 540f,
                    destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_DUSK_L8",
                    requiredPylonIds = listOf("PYLON_L8_1", "PYLON_L8_2"), label = "40. Sima Umbrax"
                )
            ),
            torches = listOf(
                TorchLight(200f, 510f, isArcaneBlue = true),
                TorchLight(680f, 290f, isArcaneBlue = true),
                TorchLight(1120f, 490f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L8_2", 220f, 564f, requiredSpell = SpellType.ARCANE_NOVA, label = "Altar de Sombras")),
            windZones = listOf(WindCurrentZone(470f, 210f, 95f, 370f, upwardAccel = 2450f, maxUpwardSpeed = -585f)),
            wallTraps = listOf(
                WallTrap("TRAP_L8_2A", 1235f, 420f, dirX = -1f, interval = 1.65f, phaseOffset = 0.2f, damage = 26f),
                WallTrap("TRAP_L8_2B", 45f, 240f, dirX = 1f, interval = 1.9f, phaseOffset = 0.85f, damage = 26f)
            )
        )

        val room3Secret = RoomDefinition(
            roomIndex = 3,
            name = "39. Archivo Umbrío Secreto",
            isSecretRoom = true,
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(18, 8, 38),
            ambientBottomColor = Color.rgb(44, 16, 70),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(1220f, 40f, 60f, 580f),
                PlatformBlock(280f, 580f, 720f, 40f),
                PlatformBlock(340f, 450f, 260f, 20f, oneWay = true),
                PlatformBlock(720f, 340f, 260f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L8_R3_ELF1", EnemyArchetype.ELF, 440f, 382f),
                EnemyEntity("L8_R3_TROLL1", EnemyArchetype.TROLL, 780f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L8_R3_KEY", CollectibleType.KEY_ARCANE, 820f, 292f, 120, keyId = "KEY_DUSK_L8"),
                CollectibleItem("L8_R3_TOME", CollectibleType.ARCANE_TOME_POWER, 420f, 402f, 22),
                CollectibleItem("L8_R3_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 500f, 402f, 60)
            ),
            portals = listOf(
                RoomPortal("P_L8_3_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1125f, spawnY = 195f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(260f, 520f, isArcaneBlue = true),
                TorchLight(440f, 390f, isArcaneBlue = true),
                TorchLight(820f, 280f, isArcaneBlue = true)
            )
        )

        val room4Dragon = RoomDefinition(
            roomIndex = 4,
            name = "40. Sima de Umbrax y Princesa Isolde",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 128,
            requiredKeyForDragon = "KEY_DUSK_L8",
            ambientTopColor = Color.rgb(30, 12, 52),
            ambientBottomColor = Color.rgb(68, 26, 88),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 40f, 40f, 580f),
                PlatformBlock(160f, 470f, 220f, 20f, oneWay = true),
                PlatformBlock(480f, 350f, 240f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(CollectibleItem("L8_R4_ORB", CollectibleType.MANA_ORB, 540f, 305f, 70)),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f, isArcaneBlue = true),
                TorchLight(520f, 290f, isArcaneBlue = true),
                TorchLight(920f, 540f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 8,
            title = "Santuario de los Ecos Perdidos",
            rooms = listOf(room0, room1, room2, room3Secret, room4Dragon),
            seasonNumber = 3,
            biomeTheme = "DUSK_SANCTUARY",
            dragonName = "Umbrax, Dragón del Ocaso",
            princessName = "Princesa Isolde"
        )
    }

    private fun buildLevelNine(): LevelDefinition {
        val room0 = RoomDefinition(
            roomIndex = 0,
            name = "41. Puerta del Emperador Dracónico",
            ambientTopColor = Color.rgb(46, 12, 24),
            ambientBottomColor = Color.rgb(96, 28, 36),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 330f, 40f, 190f),
                PlatformBlock(120f, 580f, 220f, 40f),
                PlatformBlock(640f, 580f, 280f, 40f),
                PlatformBlock(210f, 480f, 200f, 20f, oneWay = true, moveRangeX = 80f, moveSpeed = 2.1f),
                PlatformBlock(500f, 370f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(840f, 270f, 220f, 20f, oneWay = true),
                PlatformBlock(1210f, 180f, 70f, 150f, isSecretWall = true, secretId = "L9_WALL_SECRET_1")
            ),
            hazards = listOf(HazardZone(380f, 602f, 220f, 18f, 60f)),
            enemies = listOf(
                EnemyEntity("L9_R0_TROLL1", EnemyArchetype.TROLL, 560f, 276f),
                EnemyEntity("L9_R0_WARG1", EnemyArchetype.WARG, 720f, 536f),
                EnemyEntity("L9_R0_ELF1", EnemyArchetype.ELF, 920f, 202f)
            ),
            collectibles = listOf(
                CollectibleItem("L9_R0_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 225f, 24),
                CollectibleItem("L9_R0_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 260f, 435f, 70)
            ),
            portals = listOf(
                RoomPortal("P_L9_0_1", 1175f, 534f, targetRoomIndex = 1, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "42. Bastión Supremo"),
                RoomPortal("P_L9_0_SEC", 1222f, 234f, targetRoomIndex = 3, spawnX = 105f, spawnY = 540f, destinationType = DoorDestinationType.SECRET_ROOM, label = "44. Cámara Imperial")
            ),
            torches = listOf(
                TorchLight(200f, 420f),
                TorchLight(600f, 310f, isArcaneBlue = true),
                TorchLight(1130f, 230f, isArcaneBlue = true)
            ),
            windZones = listOf(WindCurrentZone(740f, 220f, 95f, 360f, upwardAccel = 2500f, maxUpwardSpeed = -595f))
        )

        val room1 = RoomDefinition(
            roomIndex = 1,
            name = "42. Galería de los Centinelas Supremos",
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(52, 14, 22),
            ambientBottomColor = Color.rgb(102, 32, 34),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(180f, 580f, 220f, 40f),
                PlatformBlock(840f, 580f, 260f, 40f),
                PlatformBlock(260f, 450f, 210f, 20f, oneWay = true, moveRangeY = 58f, moveSpeed = 2.1f),
                PlatformBlock(560f, 340f, 220f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 250f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(440f, 602f, 360f, 18f, 62f)),
            enemies = listOf(
                EnemyEntity("L9_R1_TROLL1", EnemyArchetype.TROLL, 920f, 486f),
                EnemyEntity("L9_R1_ELF1", EnemyArchetype.ELF, 960f, 182f),
                EnemyEntity("L9_R1_DWARF1", EnemyArchetype.DWARF, 260f, 524f)
            ),
            collectibles = listOf(
                CollectibleItem("L9_R1_HP", CollectibleType.HEALTH_CRYSTAL, 640f, 295f, 75),
                CollectibleItem("L9_R1_ORB", CollectibleType.MANA_ORB, 980f, 205f, 75)
            ),
            portals = listOf(
                RoomPortal("P_L9_1_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "41. Puerta Imperial"),
                RoomPortal("P_L9_1_2", 1175f, 534f, targetRoomIndex = 2, spawnX = 95f, spawnY = 540f, destinationType = DoorDestinationType.NEXT_ROOM, label = "43. Escalera Trono")
            ),
            torches = listOf(
                TorchLight(260f, 400f),
                TorchLight(640f, 280f, isArcaneBlue = true),
                TorchLight(1040f, 200f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L9_1", 980f, 234f, requiredSpell = SpellType.ARCANE_NOVA, label = "Altar Solar")),
            wallTraps = listOf(WallTrap("TRAP_L9_1", 1235f, 410f, dirX = -1f, interval = 1.6f, phaseOffset = 0.2f, damage = 28f))
        )

        val room2 = RoomDefinition(
            roomIndex = 2,
            name = "43. Escalera del Trono Dracónico",
            ambientTopColor = Color.rgb(58, 16, 20),
            ambientBottomColor = Color.rgb(108, 36, 30),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(100f, 580f, 220f, 40f),
                PlatformBlock(960f, 580f, 280f, 40f),
                PlatformBlock(350f, 470f, 180f, 20f, oneWay = true, moveRangeX = 85f, moveSpeed = 2.1f),
                PlatformBlock(620f, 350f, 180f, 20f, oneWay = true, isCrumbling = true),
                PlatformBlock(880f, 260f, 220f, 20f, oneWay = true)
            ),
            hazards = listOf(HazardZone(340f, 602f, 580f, 18f, 65f)),
            enemies = listOf(
                EnemyEntity("L9_R2_WARG1", EnemyArchetype.WARG, 1020f, 536f),
                EnemyEntity("L9_R2_DWARF1", EnemyArchetype.DWARF, 180f, 524f),
                EnemyEntity("L9_R2_TROLL1", EnemyArchetype.TROLL, 940f, 166f)
            ),
            collectibles = listOf(
                CollectibleItem("L9_R2_TOME", CollectibleType.ARCANE_TOME_POWER, 980f, 215f, 25),
                CollectibleItem("L9_R2_ELIXIR", CollectibleType.FATIGUE_ELIXIR, 690f, 305f, 75)
            ),
            portals = listOf(
                RoomPortal("P_L9_2_1", 40f, 534f, targetRoomIndex = 1, spawnX = 1100f, spawnY = 540f, destinationType = DoorDestinationType.PREV_ROOM, label = "42. Galería Suprema"),
                RoomPortal(
                    "P_L9_2_BOSS", 1175f, 534f, targetRoomIndex = 4, spawnX = 110f, spawnY = 540f,
                    destinationType = DoorDestinationType.DRAGON_LAIR, requiredKeyId = "KEY_SUPREME_L9",
                    requiredPylonIds = listOf("PYLON_L9_1", "PYLON_L9_2"), label = "45. Altar Drakkon"
                )
            ),
            torches = listOf(
                TorchLight(200f, 510f),
                TorchLight(680f, 290f, isArcaneBlue = true),
                TorchLight(1120f, 490f, isArcaneBlue = true)
            ),
            pylons = listOf(RunicPylon("PYLON_L9_2", 220f, 564f, requiredSpell = SpellType.CHAIN_LIGHTNING, label = "Altar Imperial")),
            windZones = listOf(WindCurrentZone(470f, 210f, 95f, 370f, upwardAccel = 2500f, maxUpwardSpeed = -600f)),
            wallTraps = listOf(
                WallTrap("TRAP_L9_2A", 1235f, 420f, dirX = -1f, interval = 1.55f, phaseOffset = 0.2f, damage = 28f),
                WallTrap("TRAP_L9_2B", 45f, 240f, dirX = 1f, interval = 1.85f, phaseOffset = 0.85f, damage = 28f)
            )
        )

        val room3Secret = RoomDefinition(
            roomIndex = 3,
            name = "44. Cámara Imperial Secreta",
            isSecretRoom = true,
            darkVisibilityMode = true,
            ambientTopColor = Color.rgb(42, 14, 26),
            ambientBottomColor = Color.rgb(88, 30, 38),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(1220f, 40f, 60f, 580f),
                PlatformBlock(280f, 580f, 720f, 40f),
                PlatformBlock(340f, 450f, 260f, 20f, oneWay = true),
                PlatformBlock(720f, 340f, 260f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = listOf(
                EnemyEntity("L9_R3_DWARF1", EnemyArchetype.DWARF, 440f, 524f),
                EnemyEntity("L9_R3_TROLL1", EnemyArchetype.TROLL, 780f, 486f)
            ),
            collectibles = listOf(
                CollectibleItem("L9_R3_KEY", CollectibleType.KEY_ARCANE, 820f, 292f, 150, keyId = "KEY_SUPREME_L9"),
                CollectibleItem("L9_R3_TOME", CollectibleType.ARCANE_TOME_POWER, 420f, 402f, 28),
                CollectibleItem("L9_R3_HP", CollectibleType.HEALTH_CRYSTAL, 500f, 402f, 80)
            ),
            portals = listOf(
                RoomPortal("P_L9_3_0", 40f, 534f, targetRoomIndex = 0, spawnX = 1125f, spawnY = 195f, destinationType = DoorDestinationType.PREV_ROOM, label = "Volver")
            ),
            torches = listOf(
                TorchLight(260f, 520f, isArcaneBlue = true),
                TorchLight(440f, 390f, isArcaneBlue = true),
                TorchLight(820f, 280f, isArcaneBlue = true)
            )
        )

        val room4Dragon = RoomDefinition(
            roomIndex = 4,
            name = "45. Altar de Drakkon y Princesa Solenne",
            isDragonRoom = true,
            hasPrincess = true,
            requiredArcanePowerForDragon = 150,
            requiredKeyForDragon = "KEY_SUPREME_L9",
            ambientTopColor = Color.rgb(64, 14, 24),
            ambientBottomColor = Color.rgb(112, 34, 32),
            platforms = listOf(
                PlatformBlock(0f, 620f, 1280f, 100f),
                PlatformBlock(0f, 0f, 1280f, 40f),
                PlatformBlock(0f, 40f, 40f, 580f),
                PlatformBlock(1240f, 40f, 40f, 580f),
                PlatformBlock(160f, 470f, 220f, 20f, oneWay = true),
                PlatformBlock(480f, 350f, 240f, 20f, oneWay = true)
            ),
            hazards = emptyList(),
            enemies = emptyList(),
            collectibles = listOf(CollectibleItem("L9_R4_ORB", CollectibleType.MANA_ORB, 540f, 305f, 80)),
            portals = emptyList(),
            torches = listOf(
                TorchLight(180f, 410f),
                TorchLight(520f, 290f, isArcaneBlue = true),
                TorchLight(920f, 540f, isArcaneBlue = true)
            )
        )

        return LevelDefinition(
            levelNumber = 9,
            title = "Ciudadela del Dragón Supremo",
            rooms = listOf(room0, room1, room2, room3Secret, room4Dragon),
            seasonNumber = 3,
            biomeTheme = "SUPREME_CITADEL",
            dragonName = "Drakkon, Emperador Dracónico",
            princessName = "Princesa Solenne"
        )
    }
}

