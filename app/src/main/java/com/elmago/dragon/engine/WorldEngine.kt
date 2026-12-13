


package com.elmago.dragon.engine

import android.graphics.Color
import com.elmago.dragon.audio.HapticFeedbackManager
import com.elmago.dragon.audio.RetroAudioEngine
import com.elmago.dragon.data.GamePersistenceManager
import com.elmago.dragon.data.OnlineLeaderboardService
import com.elmago.dragon.model.*
import com.elmago.dragon.world.CastleLevelFactory
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class WorldEngine(
    val persistence: GamePersistenceManager,
    val leaderboardService: OnlineLeaderboardService,
    val audio: RetroAudioEngine,
    val haptics: HapticFeedbackManager
) {
    @Volatile
    var state: GameState = GameState.MAIN_MENU

    @Volatile
    var currentLevelNumber: Int = 1

    @Volatile
    var level: LevelDefinition = CastleLevelFactory.buildLevel(1)

    @Volatile
    var currentRoomIndex: Int = 0

    val currentRoom: RoomDefinition
        get() {
            val rooms = level.rooms
            if (rooms.isEmpty()) return CastleLevelFactory.buildLevel(1).rooms[0]
            return rooms[currentRoomIndex.coerceIn(0, rooms.lastIndex)]
        }

    val darkVisibilityMode: Boolean
        get() = currentRoom.darkVisibilityMode

    val wizard = WizardEntity()
    var dragonBoss: DragonBossEntity? = null
    val bossCrystals = mutableListOf<BossCrystalEntity>()
    var dragonRetriesLeft: Int = 3
    var score: Int = 0

    val projectiles = mutableListOf<ProjectileEntity>()
    val particles = mutableListOf<Particle>()
    val damageNumbers = mutableListOf<DamageNumber>()
    private var nextProjectileId = 1

    val collectedItemIds = mutableSetOf<String>()
    val openedSecretIds = mutableSetOf<String>()
    val defeatedEnemyIds = mutableSetOf<String>()
    val activatedPylonIds = mutableSetOf<String>()

    val crumblingPlatformTimers = mutableMapOf<Int, Float>()
    val brokenPlatformRespawnTimers = mutableMapOf<Int, Float>()
    private val wallTrapCooldowns = mutableMapOf<String, Float>()

    var bannerMessage: String = ""
    var bannerTimer: Float = 0f
    var screenShakeTimer: Float = 0f
    var screenShakeMagnitude: Float = 0f
    var screenShakeMaxDuration: Float = 0.001f
    var worldTime: Float = 0f
    private var hitstopTimer: Float = 0f

    var roomTransitionTimer: Float = 0f
    var roomTransitionMax: Float = 0.38f
    var roomTransitionTitle: String = ""
    var portalCooldown: Float = 0f
    var activeNearbyPortal: RoomPortal? = null

    var leaderboardEntries: List<LeaderboardEntry> = emptyList()
    var leaderboardSortMode: Int = 0

    init {
        refreshLeaderboard()
    }

    fun startNewGame() {
        currentLevelNumber = 1
        score = 0
        dragonRetriesLeft = 3
        collectedItemIds.clear()
        openedSecretIds.clear()
        defeatedEnemyIds.clear()
        activatedPylonIds.clear()

        wizard.apply {
            x = 120f
            y = 514f
            vx = 0f
            vy = 0f
            hp = 100f
            maxHp = 100f
            mana = 100f
            maxMana = 100f
            fatigue = 0f
            arcanePower = 12
            comboCount = 0
            comboTimer = 0f
            maxComboReached = 0
            collectedKeys.clear()
            unlockedRelics.clear()
            afterimages.clear()
            unlockedSpells.clear()
            unlockedSpells.add(SpellType.SPARK_BOLT)
            unlockedSpells.add(SpellType.METEOR_LANCE)
            selectedSpecialSpell = SpellType.METEOR_LANCE
        }
        loadLevelAndRoom(1, 0, 120f, 514f, playTransition = true)
        state = GameState.PLAYING
        showBanner("Nivel 1: ${level.title}")
    }

    fun continueSavedGame() {
        if (!persistence.hasSavedGame()) {
            startNewGame()
            return
        }
        val snap = persistence.loadGame()
        currentLevelNumber = snap.levelNumber
        score = snap.score
        dragonRetriesLeft = snap.dragonRetriesLeft
        collectedItemIds.clear()
        collectedItemIds.addAll(snap.collectedItemIds)
        openedSecretIds.clear()
        openedSecretIds.addAll(snap.openedSecretIds)
        defeatedEnemyIds.clear()
        defeatedEnemyIds.addAll(snap.defeatedEnemyIds)

        activatedPylonIds.clear()
        activatedPylonIds.addAll(snap.activatedPylonIds)

        wizard.apply {
            x = snap.wizardX
            y = snap.wizardY
            vx = 0f
            vy = 0f

            unlockedRelics.clear()
            snap.unlockedRelics.mapNotNull { runCatching { RelicType.valueOf(it) }.getOrNull() }
                .forEach { unlockedRelics.add(it) }
            maxHp = if (unlockedRelics.contains(RelicType.DRAGON_SCALE_AMULET)) 120f else 100f
            hp = snap.hp.coerceAtMost(maxHp)
            mana = snap.mana
            fatigue = snap.fatigue
            arcanePower = snap.arcanePower
            comboCount = 0
            comboTimer = 0f
            collectedKeys.clear()
            collectedKeys.addAll(snap.keys)
            unlockedSpells.clear()
            snap.unlockedSpells.mapNotNull { runCatching { SpellType.valueOf(it) }.getOrNull() }
                .forEach { unlockedSpells.add(it) }
            if (unlockedSpells.isEmpty()) unlockedSpells.add(SpellType.SPARK_BOLT)
            selectedSpecialSpell = unlockedSpells.last()
        }
        loadLevelAndRoom(snap.levelNumber, snap.roomIndex, snap.wizardX, snap.wizardY, playTransition = true)
        state = GameState.PLAYING
        showBanner("Partida restaurada - ${currentRoom.name}")
    }

    fun saveCurrentProgress() {
        val snap = GameSaveSnapshot(
            wizardName = persistence.getWizardName(),
            levelNumber = currentLevelNumber,
            roomIndex = currentRoomIndex,
            wizardX = wizard.x,
            wizardY = wizard.y,
            hp = wizard.hp,
            mana = wizard.mana,
            fatigue = wizard.fatigue,
            arcanePower = wizard.arcanePower,
            score = score,
            dragonRetriesLeft = dragonRetriesLeft,
            dragonDefeated = dragonBoss?.alive == false,
            keys = wizard.collectedKeys.toSet(),
            unlockedSpells = wizard.unlockedSpells.map { it.name }.toSet(),
            collectedItemIds = collectedItemIds.toSet(),
            openedSecretIds = openedSecretIds.toSet(),
            defeatedEnemyIds = defeatedEnemyIds.toSet()

            unlockedRelics = wizard.unlockedRelics.map { it.name }.toSet(),
            activatedPylonIds = activatedPylonIds.toSet(),
        )
        persistence.saveGame(snap)
        leaderboardService.submitScore { leaderboardEntries = it }
        showBanner("Progreso guardado en el Grimorio")
    }

    fun refreshLeaderboard() {
        leaderboardService.fetchEntries { list ->
            leaderboardEntries = list
        }
    }

    fun getPlatformBounds(index: Int, plat: PlatformBlock): FloatArray {
        val ox = if (plat.moveRangeX != 0f) sin(worldTime * plat.moveSpeed + plat.movePhase) * plat.moveRangeX else 0f
        val oy = if (plat.moveRangeY != 0f) sin(worldTime * plat.moveSpeed + plat.movePhase) * plat.moveRangeY else 0f
        return floatArrayOf(plat.x + ox, plat.y + oy, plat.width, plat.height)
    }

    fun isPlatformSolidNow(index: Int, plat: PlatformBlock): Boolean {
        if (plat.isSecretWall && plat.secretId != null && openedSecretIds.contains(plat.secretId)) return false
        if (plat.isCrumbling && brokenPlatformRespawnTimers.containsKey(index)) return false
        return true
    }

    private fun loadLevelAndRoom(
        lvl: Int,
        roomIdx: Int,
        spawnX: Float,
        spawnY: Float,
        playTransition: Boolean = true
    ) {
        currentLevelNumber = lvl
        level = CastleLevelFactory.buildLevel(lvl)
        currentRoomIndex = roomIdx.coerceIn(0, level.rooms.lastIndex)
        projectiles.clear()
        particles.clear()
        damageNumbers.clear()
        bossCrystals.clear()
        crumblingPlatformTimers.clear()
        brokenPlatformRespawnTimers.clear()
        wallTrapCooldowns.clear()
        activeNearbyPortal = null
        portalCooldown = 0.45f

        val room = currentRoom
        room.enemies.forEach { if (defeatedEnemyIds.contains(it.uid)) it.alive = false }
        room.collectibles.forEach { if (collectedItemIds.contains(it.uid)) it.collected = true }
        room.wallTraps.forEach { trap ->
            wallTrapCooldowns[trap.uid] = trap.phaseOffset
        }

        wizard.x = spawnX.coerceIn(48f, CastleLevelFactory.VIRTUAL_WIDTH - wizard.width - 48f)
        wizard.y = spawnY.coerceIn(60f, CastleLevelFactory.VIRTUAL_HEIGHT - wizard.height - 102f)
        wizard.vx = 0f
        wizard.vy = 0f
        wizard.onGround = false
        wizard.jumpsRemaining = wizard.maxJumpsAllowed
        wizard.invulnerableTimer = max(wizard.invulnerableTimer, 0.5f)
        wizard.afterimages.clear()

        if (playTransition) {
            roomTransitionMax = 0.38f
            roomTransitionTimer = roomTransitionMax
            roomTransitionTitle = "Nv.$lvl • ${room.name}"
            spawnBurst(
                wizard.x + wizard.width * 0.5f,
                wizard.y + wizard.height * 0.5f,
                Color.rgb(110, 235, 255),
                26, 70f, 260f, 2.5f, 6f, 0.25f, 0.5f, true
            )
        }

        if (room.isDragonRoom) {
            setupDragonEncounter()
        } else {
            dragonBoss = null
        }
    }

    private fun setupDragonEncounter() {

        val bossName = level.dragonName
        val maxHp = 420f + currentLevelNumber * 190f
        val boss = DragonBossEntity(
            levelNumber = currentLevelNumber,
            title = bossName,
            x = 960f,
            y = 430f,
            hp = maxHp,
            maxHp = maxHp
        )
        bossCrystals.clear()
        val lacksPower = wizard.arcanePower < currentRoom.requiredArcanePowerForDragon
        val lacksKey = currentRoom.requiredKeyForDragon != null && !wizard.collectedKeys.contains(currentRoom.requiredKeyForDragon)
        val exhausted = wizard.isExhausted || wizard.mana < 25f

        if (lacksPower || lacksKey || exhausted) {
            boss.punishedForUnpreparedness = true
            wizard.hp = (wizard.hp * 0.72f).coerceAtLeast(18f)
            wizard.fatigue = min(100f, wizard.fatigue + 20f)
            showBanner("¡ADVERTENCIA! Llegas sin preparación: el Dragón castiga tu debilidad")
        } else {
            showBanner("¡$bossName despierta! Duelo de 3 Fases")
        }
        dragonBoss = boss
        audio.playDragonRoar()
        haptics.pulseDragonRoar()
        triggerShake(0.45f, 12f)
    }

    fun retryDragonBoss() {
        if (dragonRetriesLeft <= 0) {
            startNewGame()
            return
        }
        dragonRetriesLeft--
        wizard.arcanePower = max(6, (wizard.arcanePower * 0.75f).toInt())
        wizard.hp = wizard.maxHp * 0.85f
        wizard.mana = wizard.maxMana * 0.80f
        wizard.fatigue = 25f
        wizard.x = 120f
        wizard.y = 514f
        wizard.vx = 0f
        wizard.vy = 0f
        projectiles.clear()
        setupDragonEncounter()
        state = GameState.PLAYING
        showBanner("Reintento ante el Dragón ($dragonRetriesLeft restantes) - Poder reducido a ${wizard.arcanePower}")
    }

    fun update(dt: Float, input: InputController) {
        worldTime += dt
        if (bannerTimer > 0f) bannerTimer = max(0f, bannerTimer - dt)
        if (roomTransitionTimer > 0f) roomTransitionTimer = max(0f, roomTransitionTimer - dt)
        if (portalCooldown > 0f) portalCooldown = max(0f, portalCooldown - dt)

        if (screenShakeTimer > 0f) {
            screenShakeTimer = max(0f, screenShakeTimer - dt)
            val factor = (screenShakeTimer / screenShakeMaxDuration).coerceIn(0f, 1f)
            screenShakeMagnitude *= factor
            if (screenShakeTimer <= 0f) screenShakeMagnitude = 0f
        }

        if (state == GameState.DRAGON_INTRO) {
            state = GameState.PLAYING
        }

        if (state != GameState.PLAYING) return

        if (input.pauseJustPressed) {
            state = GameState.PAUSED
            return
        }

        if (hitstopTimer > 0f) {
            hitstopTimer = max(0f, hitstopTimer - dt)
            updateParticles(dt * 0.35f)
            updateDamageNumbers(dt)
            return
        }

        updateInteractivePlatformsAndTraps(dt)
        updateWizard(dt, input)
        updateEnemies(dt)
        updateDragonBoss(dt)
        updateProjectiles(dt)
        updateCollectiblesAndPortals(input)
        updateParticles(dt)
        updateDamageNumbers(dt)
    }

    private fun updateInteractivePlatformsAndTraps(dt: Float) {
        val crumbleIt = crumblingPlatformTimers.iterator()
        while (crumbleIt.hasNext()) {
            val entry = crumbleIt.next()
            val nextVal = entry.value - dt
            if (nextVal <= 0f) {
                val idx = entry.key
                crumbleIt.remove()
                brokenPlatformRespawnTimers[idx] = 3.8f
                val plat = currentRoom.platforms.getOrNull(idx)
                if (plat != null) {
                    val b = getPlatformBounds(idx, plat)
                    audio.playHitEnemy()
                    triggerShake(0.14f, 4.5f)
                    spawnBurst(b[0] + b[2] * 0.5f, b[1] + b[3] * 0.5f, Color.rgb(175, 130, 85), 16, 40f, 170f, 2f, 5f, 0.25f, 0.5f, false)
                }
            } else {
                entry.setValue(nextVal)
            }
        }

        val respawnIt = brokenPlatformRespawnTimers.iterator()
        while (respawnIt.hasNext()) {
            val entry = respawnIt.next()
            val nextVal = entry.value - dt
            if (nextVal <= 0f) {
                val idx = entry.key
                respawnIt.remove()
                val plat = currentRoom.platforms.getOrNull(idx)
                if (plat != null) {
                    val b = getPlatformBounds(idx, plat)
                    spawnBurst(b[0] + b[2] * 0.5f, b[1] + b[3] * 0.5f, Color.rgb(95, 225, 255), 12, 30f, 130f, 2f, 4f, 0.2f, 0.4f, true)
                }
            } else {
                entry.setValue(nextVal)
            }
        }

        for (trap in currentRoom.wallTraps) {
            val cd = (wallTrapCooldowns[trap.uid] ?: 0f) - dt
            if (cd <= 0f) {
                wallTrapCooldowns[trap.uid] = trap.interval
                val len = hypot(trap.dirX.toDouble(), trap.dirY.toDouble()).toFloat().coerceAtLeast(0.01f)
                val nx = trap.dirX / len
                val ny = trap.dirY / len
                projectiles.add(
                    ProjectileEntity(
                        id = nextProjectileId++,
                        x = trap.x + nx * 16f,
                        y = trap.y + ny * 16f,
                        vx = nx * 510f,
                        vy = ny * 510f,
                        radius = 9f,
                        damage = trap.damage,
                        fromPlayer = false,
                        lifeSeconds = 3.2f
                    )
                )
                spawnDirectionalBurst(trap.x, trap.y, Color.rgb(255, 125, 45), 6, nx, ny, 0.35f, 60f, 160f)
            } else {
                wallTrapCooldowns[trap.uid] = cd
            }
        }
    }

    private fun updateWizard(dt: Float, input: InputController) {
        if (wizard.invulnerableTimer > 0f) wizard.invulnerableTimer = max(0f, wizard.invulnerableTimer - dt)
        if (wizard.castCooldown > 0f) wizard.castCooldown = max(0f, wizard.castCooldown - dt)
        if (wizard.dashCooldown > 0f) wizard.dashCooldown = max(0f, wizard.dashCooldown - dt)
        if (wizard.coyoteTimeTimer > 0f) wizard.coyoteTimeTimer = max(0f, wizard.coyoteTimeTimer - dt)
        if (wizard.jumpBufferTimer > 0f) wizard.jumpBufferTimer = max(0f, wizard.jumpBufferTimer - dt)

        // Recuperar proporciones de Squash & Stretch y retroceso
        wizard.squashScaleX += (1f - wizard.squashScaleX) * min(1f, dt * 14f)
        wizard.squashScaleY += (1f - wizard.squashScaleY) * min(1f, dt * 14f)
        wizard.castRecoilOffset = max(0f, wizard.castRecoilOffset - dt * 28f)

        // Decaimiento del combo
        if (wizard.comboCount > 0) {
            wizard.comboTimer -= dt
            if (wizard.comboTimer <= 0f) {
                wizard.comboCount = 0
                wizard.comboTimer = 0f
            }
        }

        // Actualizar estelas espectrales del Dash
        val aiIt = wizard.afterimages.iterator()
        while (aiIt.hasNext()) {
            val ai = aiIt.next()
            ai.alpha -= dt * 4.5f
            if (ai.alpha <= 0f) aiIt.remove()
        }

        val chronoBonus = if (wizard.unlockedRelics.contains(RelicType.CHRONO_CRYSTAL)) 1.35f else 1.0f
        val manaRegenRate = (if (wizard.isExhausted) 4.5f else 10.2f) * chronoBonus
        val fatigueRecoveryRate = if (wizard.shieldActive || wizard.dashTimer > 0f) 1.4f else 5.2f
        wizard.mana = min(wizard.maxMana, wizard.mana + manaRegenRate * dt)
        wizard.fatigue = max(0f, wizard.fatigue - fatigueRecoveryRate * dt)

        if (input.shieldHeld && wizard.mana > 4f) {
            if (!wizard.shieldActive) {
                wizard.shieldActivatedTimer = 0f
                audio.playShield()
            } else {
                wizard.shieldActivatedTimer += dt
            }
            wizard.shieldActive = true
            wizard.mana = max(0f, wizard.mana - 10.5f * dt)
            wizard.fatigue = min(100f, wizard.fatigue + 4.2f * dt)
        } else {
            wizard.shieldActive = false
            wizard.shieldActivatedTimer = 0f
        }

        if (input.dashJustPressed && wizard.dashCooldown <= 0f && wizard.mana >= 8f) {
            val cdMult = if (wizard.unlockedRelics.contains(RelicType.BOOTS_OF_ZEPHYR)) 0.70f else 1.0f
            wizard.dashTimer = 0.19f
            wizard.dashCooldown = 0.72f * cdMult
            wizard.invulnerableTimer = 0.25f
            wizard.mana -= 8f
            wizard.fatigue = min(100f, wizard.fatigue + 5.5f)
            wizard.squashScaleX = 1.28f
            wizard.squashScaleY = 0.76f
            audio.playDash()
            val dashDir = if (wizard.facingRight) -1f else 1f
            spawnDirectionalBurst(wizard.x + wizard.width / 2f, wizard.y + wizard.height / 2f, Color.rgb(80, 235, 255), 18, dashDir, 0f, 0.65f, 160f, 380f)
        }

        val moveSpeed = 350f * wizard.speedMultiplier
        if (wizard.dashTimer > 0f) {
            wizard.dashTimer = max(0f, wizard.dashTimer - dt)
            wizard.afterimages.add(
                GhostAfterimage(
                    x = wizard.x,
                    y = wizard.y,
                    facingRight = wizard.facingRight,
                    alpha = 0.85f,
                    tintColor = Color.rgb(80, 235, 255)
                )
            )
            if (Random.nextFloat() < 0.7f) {
                spawnBurst(wizard.x + Random.nextFloat() * wizard.width, wizard.y + Random.nextFloat() * wizard.height, Color.rgb(100, 240, 255), 2, 20f, 90f, 1.8f, 3.8f, 0.15f, 0.3f, false)
            }
            val dir = if (wizard.facingRight) 1f else -1f
            wizard.vx = dir * 850f
            wizard.vy = 0f
        } else {
            wizard.vx = when {
                input.moveLeftPressed && !input.moveRightPressed -> {
                    wizard.facingRight = false
                    -moveSpeed
                }
                input.moveRightPressed && !input.moveLeftPressed -> {
                    wizard.facingRight = true
                    moveSpeed
                }
                else -> wizard.vx * 0.72f
            }

            if (input.jumpJustPressed) {
                wizard.jumpBufferTimer = 0.14f
            }

            val canCoyoteJump = wizard.coyoteTimeTimer > 0f && wizard.jumpsRemaining == wizard.maxJumpsAllowed
            if (wizard.jumpBufferTimer > 0f && (wizard.jumpsRemaining > 0 || canCoyoteJump)) {
                wizard.jumpBufferTimer = 0f
                val isAirJump = !wizard.onGround && !canCoyoteJump
                val jumpImpulse = -650f * if (wizard.isExhausted) 0.85f else 1f
                wizard.vy = jumpImpulse
                wizard.onGround = false
                wizard.coyoteTimeTimer = 0f
                wizard.jumpsRemaining = max(0, wizard.jumpsRemaining - 1)
                wizard.fatigue = min(100f, wizard.fatigue + 2.0f)
                wizard.squashScaleX = 0.78f
                wizard.squashScaleY = 1.26f
                if (isAirJump) audio.playDoubleJump() else audio.playJump()
                spawnDirectionalBurst(wizard.x + wizard.width / 2f, wizard.y + wizard.height, Color.rgb(160, 220, 255), 12, 0f, 1f, 0.9f, 60f, 210f)
            }

            wizard.vy += 1520f * dt

            for (wind in currentRoom.windZones) {
                if (overlaps(wizard.x, wizard.y, wizard.width, wizard.height, wind.x, wind.y, wind.width, wind.height)) {
                    wizard.vy = max(wind.maxUpwardSpeed, wizard.vy - wind.upwardAccel * dt)
                    wizard.jumpsRemaining = max(wizard.jumpsRemaining, 1)
                    if (Random.nextFloat() < 0.35f) {
                        spawnDirectionalBurst(wizard.x + Random.nextFloat() * wizard.width, wizard.y + wizard.height, Color.rgb(150, 245, 255), 2, 0f, -1f, 0.25f, 90f, 210f)
                    }
                }
            }
        }

        if (input.cycleSpellJustPressed) {
            val list = wizard.unlockedSpells.filter { it != SpellType.SPARK_BOLT }
            if (list.isNotEmpty()) {
                val idx = list.indexOf(wizard.selectedSpecialSpell)
                wizard.selectedSpecialSpell = list[(idx + 1) % list.size]
                showBanner("Hechizo preparado: ${wizard.selectedSpecialSpell.displayName}")
            }
        }

        if (input.basicAttackJustPressed && wizard.castCooldown <= 0f) {
            castSpell(SpellType.SPARK_BOLT)
        }

        if (input.specialSpellJustPressed && wizard.castCooldown <= 0f) {
            castSpell(wizard.selectedSpecialSpell)
        }

        val wasGrounded = wizard.onGround
        moveAndCollideEntity(wizard.x, wizard.y, wizard.width, wizard.height, wizard.vx, wizard.vy, dt, isWizard = true) { nx, ny, nvx, nvy, grounded ->
            wizard.x = nx
            wizard.y = ny
            wizard.vx = nvx
            wizard.vy = nvy
            if (grounded) {
                if (!wasGrounded) {
                    wizard.squashScaleX = 1.22f
                    wizard.squashScaleY = 0.80f
                }
                wizard.onGround = true
                wizard.coyoteTimeTimer = 0.12f
                wizard.jumpsRemaining = wizard.maxJumpsAllowed
            } else {
                wizard.onGround = false
            }
        }

        for (haz in currentRoom.hazards) {
            if (overlaps(wizard.x, wizard.y, wizard.width, wizard.height, haz.x, haz.y, haz.width, haz.height)) {
                damageWizard(haz.dps * dt * 2.2f)
            }
        }
    }

    private fun castSpell(spell: SpellType) {
        if (wizard.mana < spell.manaCost) {
            showBanner("Maná insuficiente para ${spell.displayName}")
            return
        }
        val wasExhausted = wizard.isExhausted
        wizard.mana -= spell.manaCost
        wizard.fatigue = min(100f, wizard.fatigue + spell.fatigueCost)
        wizard.castCooldown = if (spell == SpellType.SPARK_BOLT) 0.20f else 0.42f
        wizard.castRecoilOffset = if (spell == SpellType.SPARK_BOLT) 3.5f else 7.5f

        if (!wasExhausted && wizard.isExhausted) {
            haptics.pulseFatigueWarning()
            showBanner("¡Fatiga crítica! Tu velocidad y poder disminuyen")
        }

        val dir = if (wizard.facingRight) 1f else -1f
        val startX = if (wizard.facingRight) wizard.x + wizard.width + 6f else wizard.x - 6f
        val startY = wizard.y + wizard.height * 0.44f
        val dmg = spell.baseDamage * wizard.powerMultiplier

        projectiles.add(
            ProjectileEntity(
                id = nextProjectileId++,
                x = startX,
                y = startY,
                vx = dir * spell.speed,
                vy = 0f,
                radius = spell.radius,
                damage = dmg,
                fromPlayer = true,
                spellType = spell,
                piercing = spell == SpellType.ARCANE_NOVA || spell == SpellType.FROST_SHARD,
                chainsRemaining = if (spell == SpellType.CHAIN_LIGHTNING) 3 else 0
            )
        )

        when (spell) {
            SpellType.SPARK_BOLT -> {
                audio.playBasicBolt()
                haptics.pulseSpellCast()
            }
            SpellType.FROST_SHARD -> {
                audio.playFrostCast()
                haptics.pulseHeavySpell()
                triggerShake(0.14f, 4.5f)
                spawnDirectionalBurst(startX, startY, Color.rgb(110, 240, 255), 14, dir, 0f, 0.40f, 110f, 260f)
            }
            SpellType.CHAIN_LIGHTNING -> {
                audio.playLightningCast()
                haptics.pulseHeavySpell()
                triggerShake(0.18f, 6.0f)
                spawnDirectionalBurst(startX, startY, Color.rgb(255, 235, 80), 16, dir, 0f, 0.45f, 130f, 290f)
            }
            SpellType.ARCANE_NOVA -> {
                audio.playArcaneBlast()
                haptics.pulseHeavySpell()
                triggerShake(0.28f, 9.5f)
                spawnBurst(startX, startY, Color.rgb(215, 110, 255), 20, 90f, 320f, 3f, 7f, 0.25f, 0.55f, true)
            }
            else -> {
                audio.playArcaneBlast()
                haptics.pulseHeavySpell()
                triggerShake(0.16f, 5.5f)
                spawnDirectionalBurst(startX, startY, Color.rgb(255, 140, 40), 14, dir, 0f, 0.45f, 120f, 280f)
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        for (enemy in currentRoom.enemies) {
            if (!enemy.alive) continue
            if (enemy.hurtFlashTimer > 0f) enemy.hurtFlashTimer = max(0f, enemy.hurtFlashTimer - dt)
            if (enemy.chillTimer > 0f) enemy.chillTimer = max(0f, enemy.chillTimer - dt)

            val chillMult = if (enemy.chillTimer > 0f) 0.45f else 1.0f
            val effDt = dt * chillMult

            enemy.aiTimer += effDt
            enemy.attackCooldown = max(0f, enemy.attackCooldown - effDt)

            val dx = (wizard.x + wizard.width / 2f) - (enemy.x + enemy.archetype.width / 2f)
            val dist = abs(dx)
            val dir = if (dx >= 0f) 1f else -1f

            if (enemy.aiState == EnemyAIState.STUNNED) {
                enemy.stateTimer -= dt
                enemy.vx *= 0.8f
                if (enemy.stateTimer <= 0f) {
                    enemy.aiState = EnemyAIState.ALERT
                }
            } else {
                enemy.facingRight = dx >= 0f
                when (enemy.archetype) {
                    EnemyArchetype.ELF -> {
                        val desiredSign = if (dist < 230f) -1f else if (dist > 390f) 1f else 0f
                        enemy.vx = dir * desiredSign * enemy.archetype.speed * chillMult
                        if (enemy.aiState == EnemyAIState.ATTACK_WINDUP) {
                            enemy.stateTimer -= effDt
                            enemy.vx = 0f
                            if (enemy.stateTimer <= 0f) {
                                enemy.aiState = EnemyAIState.ALERT
                                enemy.attackCooldown = 1.65f
                                projectiles.add(
                                    ProjectileEntity(
                                        id = nextProjectileId++,
                                        x = enemy.x + enemy.archetype.width / 2f,
                                        y = enemy.y + enemy.archetype.height * 0.4f,
                                        vx = dir * 580f,
                                        vy = 0f,
                                        radius = 10f,
                                        damage = enemy.archetype.damage,
                                        fromPlayer = false
                                    )
                                )
                            }
                        } else if (enemy.attackCooldown <= 0f && dist < 580f) {
                            enemy.aiState = EnemyAIState.ATTACK_WINDUP
                            enemy.stateTimer = 0.35f
                        } else {
                            enemy.aiState = if (dist < 580f) EnemyAIState.ALERT else EnemyAIState.PATROL
                        }
                    }
                    EnemyArchetype.DWARF -> {
                        enemy.aiState = if (dist < 440f) EnemyAIState.ALERT else EnemyAIState.PATROL
                        enemy.vx = if (dist < 440f) dir * enemy.archetype.speed * chillMult else 0f
                    }
                    EnemyArchetype.TROLL -> {
                        when (enemy.aiState) {
                            EnemyAIState.ATTACK_WINDUP -> {
                                enemy.vx = 0f
                                enemy.stateTimer -= effDt
                                if (enemy.stateTimer <= 0f) {
                                    enemy.aiState = EnemyAIState.ATTACK_STRIKE
                                    enemy.stateTimer = 0.28f
                                    enemy.vx = dir * 240f * chillMult
                                    triggerShake(0.18f, 6f)
                                }
                            }
                            EnemyAIState.ATTACK_STRIKE -> {
                                enemy.stateTimer -= effDt
                                if (enemy.stateTimer <= 0f) {
                                    enemy.aiState = EnemyAIState.ALERT
                                    enemy.attackCooldown = 1.8f
                                }
                            }
                            else -> {
                                if (dist < 140f && enemy.attackCooldown <= 0f) {
                                    enemy.aiState = EnemyAIState.ATTACK_WINDUP
                                    enemy.stateTimer = 0.48f
                                } else {
                                    enemy.aiState = if (dist < 480f) EnemyAIState.ALERT else EnemyAIState.PATROL
                                    enemy.vx = if (dist < 480f) dir * enemy.archetype.speed * chillMult else sin(enemy.aiTimer * 1.5f) * 40f
                                }
                            }
                        }
                    }
                    EnemyArchetype.WARG -> {
                        when (enemy.aiState) {
                            EnemyAIState.ATTACK_WINDUP -> {
                                enemy.vx = 0f
                                enemy.stateTimer -= effDt
                                if (enemy.stateTimer <= 0f) {
                                    enemy.aiState = EnemyAIState.ATTACK_STRIKE
                                    enemy.stateTimer = 0.35f
                                    enemy.vx = dir * enemy.archetype.speed * 1.75f * chillMult
                                    enemy.vy = -260f
                                }
                            }
                            EnemyAIState.ATTACK_STRIKE -> {
                                enemy.stateTimer -= effDt
                                if (enemy.stateTimer <= 0f) {
                                    enemy.aiState = EnemyAIState.ALERT
                                    enemy.attackCooldown = 1.5f
                                }
                            }
                            else -> {
                                if (dist < 300f && enemy.attackCooldown <= 0f) {
                                    enemy.aiState = EnemyAIState.ATTACK_WINDUP
                                    enemy.stateTimer = 0.32f
                                } else {
                                    enemy.aiState = if (dist < 540f) EnemyAIState.ALERT else EnemyAIState.PATROL
                                    enemy.vx = if (dist < 540f) dir * enemy.archetype.speed * chillMult else 0f
                                }
                            }
                        }
                    }
                }
            }

            enemy.vy += 1500f * dt
            moveAndCollideEntity(enemy.x, enemy.y, enemy.archetype.width, enemy.archetype.height, enemy.vx, enemy.vy, dt, isWizard = false) { nx, ny, nvx, nvy, _ ->
                enemy.x = nx
                enemy.y = ny
                enemy.vx = nvx
                enemy.vy = nvy
            }

            if (overlaps(wizard.x, wizard.y, wizard.width, wizard.height, enemy.x, enemy.y, enemy.archetype.width, enemy.archetype.height)) {
                val strikeMult = if (enemy.aiState == EnemyAIState.ATTACK_STRIKE) 1.35f else 1.0f
                damageWizard(enemy.archetype.damage * strikeMult)
            }
        }
    }

    private fun updateDragonBoss(dt: Float) {
        val boss = dragonBoss ?: return
        if (!boss.alive) return
        if (boss.hurtFlashTimer > 0f) boss.hurtFlashTimer = max(0f, boss.hurtFlashTimer - dt)

        for (crystal in bossCrystals) {
            if (crystal.hurtFlashTimer > 0f) crystal.hurtFlashTimer = max(0f, crystal.hurtFlashTimer - dt)
        }

        val hpRatio = boss.hp / boss.maxHp
        if (hpRatio <= 0.65f && boss.combatStage == 1) {
            boss.combatStage = 2
            if (!boss.crystalsSummonedForStage2) {
                boss.crystalsSummonedForStage2 = true
                boss.phase = DragonAttackPhase.SUMMON_CRYSTALS
                boss.phaseTimer = 1.1f
                bossCrystals.clear()
                bossCrystals.add(BossCrystalEntity("CRYS_1", 210f, 340f, 60f + currentLevelNumber * 18f, 60f + currentLevelNumber * 18f))
                bossCrystals.add(BossCrystalEntity("CRYS_2", 780f, 240f, 60f + currentLevelNumber * 18f, 60f + currentLevelNumber * 18f))
                audio.playDragonRoar()
                haptics.pulseDragonRoar()
                triggerShake(0.45f, 11f)
                showBanner("¡FASE 2! Destruye los Cristales Rúnicos para romper su barrera")
            }
        } else if (hpRatio <= 0.30f && boss.combatStage == 2) {
            boss.combatStage = 3
            audio.playDragonRoar()
            haptics.pulseDragonRoar()
            triggerShake(0.55f, 13f)
            showBanner("¡FASE 3: FRENESÍ DRACÓNICO! Esquiva las embestidas")
        }

        boss.phaseTimer -= dt
        val stageSpeedMult = when (boss.combatStage) {
            1 -> 1.0f
            2 -> 1.18f
            else -> 1.38f
        }
        val mult = (if (boss.punishedForUnpreparedness) 1.30f else 1.0f) * stageSpeedMult

        when (boss.phase) {
            DragonAttackPhase.SUMMON_CRYSTALS -> {
                boss.y = 360f + sin(worldTime * 6f) * 20f
                for (c in bossCrystals) {
                    spawnBurst(c.x + 18f, c.y + 24f, Color.rgb(95, 235, 255), 3, 20f, 110f, 2f, 4.5f, 0.2f, 0.4f, true)
                }
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.FIRE_BREATH
                    boss.phaseTimer = 1.35f
                }
            }
            DragonAttackPhase.STUNNED_EXHAUSTED -> {
                boss.y = min(475f, boss.y + 180f * dt)
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.IDLE_HOVER
                    boss.phaseTimer = 1.1f
                }
            }
            DragonAttackPhase.IDLE_HOVER -> {
                boss.y = 410f + sin(worldTime * (3.1f * stageSpeedMult)) * 48f
                boss.x = 950f + cos(worldTime * (1.6f * stageSpeedMult)) * 60f
                if (boss.phaseTimer <= 0f) {
                    boss.phase = listOf(
                        DragonAttackPhase.TELEGRAPH_BREATH,
                        DragonAttackPhase.TELEGRAPH_SWOOP,
                        DragonAttackPhase.METEOR_RAIN
                    ).random()
                    boss.phaseTimer = if (boss.combatStage == 3) 0.62f else 0.85f
                    audio.playDragonRoar()
                    val auraColor = if (currentLevelNumber == 2) Color.rgb(180, 60, 255) else Color.rgb(255, 120, 30)
                    spawnBurst(boss.x + boss.width * 0.45f, boss.y + boss.height * 0.45f, auraColor, 26, 80f, 300f, 3.5f, 7.5f, 0.3f, 0.6f, true)
                }
            }
            DragonAttackPhase.TELEGRAPH_BREATH -> {
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.FIRE_BREATH
                    boss.phaseTimer = if (boss.combatStage == 3) 1.45f else 1.25f
                    triggerShake(0.14f, 4f)
                }
            }
            DragonAttackPhase.FIRE_BREATH -> {
                val fireChance = if (boss.combatStage == 3) 0.46f else 0.35f
                if (Random.nextFloat() < fireChance) {
                    val targetAngleY = ((wizard.y - boss.y) * 0.48f).coerceIn(-180f, 180f)
                    projectiles.add(
                        ProjectileEntity(
                            id = nextProjectileId++,
                            x = boss.x,
                            y = boss.y + boss.height * 0.48f,
                            vx = -540f * mult,
                            vy = targetAngleY + Random.nextFloat() * 95f - 47f,
                            radius = 18f,
                            damage = (18f + currentLevelNumber * 4f) * (if (boss.punishedForUnpreparedness) 1.25f else 1f),
                            fromPlayer = false
                        )
                    )
                    spawnDirectionalBurst(boss.x, boss.y + boss.height * 0.48f, Color.rgb(255, 100, 30), 5, -1f, 0f, 0.4f, 120f, 260f)
                }
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.IDLE_HOVER
                    boss.phaseTimer = if (boss.combatStage == 3) 1.15f else 1.65f
                }
            }
            DragonAttackPhase.TELEGRAPH_SWOOP -> {
                boss.y = max(245f, boss.y - 140f * dt)
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.SWOOP_CHARGE
                    boss.phaseTimer = 1.05f
                    boss.vx = -710f * mult
                    boss.vy = 200f
                    triggerShake(0.24f, 8.5f)
                    spawnDirectionalBurst(boss.x + boss.width * 0.7f, boss.y + boss.height * 0.5f, Color.rgb(255, 120, 40), 18, 1f, -0.2f, 0.5f, 150f, 320f)
                }
            }
            DragonAttackPhase.SWOOP_CHARGE -> {
                boss.x = max(120f, boss.x + boss.vx * dt)
                boss.y = min(475f, boss.y + boss.vy * dt)
                if (boss.phaseTimer <= 0f) {
                    boss.x = 960f
                    boss.y = 420f
                    boss.vx = 0f
                    boss.vy = 0f
                    if (boss.combatStage == 3) {
                        boss.phase = DragonAttackPhase.STUNNED_EXHAUSTED
                        boss.phaseTimer = 1.35f
                        showBanner("¡El Dragón queda exhausto tras embestir! Ataca ahora")
                    } else {
                        boss.phase = DragonAttackPhase.IDLE_HOVER
                        boss.phaseTimer = 1.45f
                    }
                }
            }
            DragonAttackPhase.METEOR_RAIN -> {
                val meteorChance = if (boss.combatStage >= 2) 0.23f else 0.16f
                if (Random.nextFloat() < meteorChance) {
                    val dropX = Random.nextFloat() * 1020f + 70f
                    projectiles.add(
                        ProjectileEntity(
                            id = nextProjectileId++,
                            x = dropX,
                            y = 30f,
                            vx = -80f,
                            vy = 470f * mult,
                            radius = 20f,
                            damage = (20f + currentLevelNumber * 4f) * (if (boss.punishedForUnpreparedness) 1.25f else 1f),
                            fromPlayer = false
                        )
                    )
                    triggerShake(0.12f, 3.5f)
                    spawnBurst(dropX, 30f, Color.rgb(255, 140, 40), 8, 40f, 160f, 2.5f, 5.5f, 0.2f, 0.4f, true)
                }
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.IDLE_HOVER
                    boss.phaseTimer = if (boss.combatStage == 3) 1.2f else 1.7f
                }
            }
        }

        if (overlaps(wizard.x, wizard.y, wizard.width, wizard.height, boss.x, boss.y, boss.width, boss.height)) {
            damageWizard((24f + currentLevelNumber * 5f) * (if (boss.punishedForUnpreparedness) 1.25f else 1f))
        }
    }

    private fun updateProjectiles(dt: Float) {
        val iterator = projectiles.iterator()
        val pendingChains = mutableListOf<ProjectileEntity>()

        while (iterator.hasNext()) {
            val p = iterator.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.lifeSeconds -= dt
            if (Random.nextFloat() < 0.48f) {
                val trailColor = when {
                    p.reflected -> Color.rgb(120, 255, 185)
                    !p.fromPlayer -> Color.rgb(255, 80, 45)
                    p.spellType == SpellType.ARCANE_NOVA -> Color.rgb(215, 110, 255)
                    p.spellType == SpellType.METEOR_LANCE -> Color.rgb(255, 140, 40)
                    p.spellType == SpellType.FROST_SHARD -> Color.rgb(95, 230, 255)
                    p.spellType == SpellType.CHAIN_LIGHTNING -> Color.rgb(255, 240, 90)
                    else -> Color.rgb(80, 235, 255)
                }
                particles.add(
                    Particle(
                        x = p.x + (Random.nextFloat() - 0.5f) * p.radius,
                        y = p.y + (Random.nextFloat() - 0.5f) * p.radius,
                        vx = -p.vx * 0.12f + (Random.nextFloat() - 0.5f) * 30f,
                        vy = -p.vy * 0.12f + (Random.nextFloat() - 0.5f) * 30f,
                        radius = Random.nextFloat() * 2.2f + 1.2f,
                        color = trailColor,
                        life = 0.22f,
                        maxLife = 0.22f
                    )
                )
            }

            if (p.lifeSeconds <= 0f || p.x < -50f || p.x > CastleLevelFactory.VIRTUAL_WIDTH + 50f || p.y > CastleLevelFactory.VIRTUAL_HEIGHT + 50f) {
                iterator.remove()
                continue
            }

            if (p.fromPlayer) {
                var hitPylon = false
                for (pylon in currentRoom.pylons) {
                    if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, pylon.x - 18f, pylon.y - 38f, 36f, 54f)) {
                        hitPylon = true
                        if (activatedPylonIds.contains(pylon.uid)) {
                            spawnBurst(pylon.x, pylon.y - 16f, Color.rgb(95, 240, 255), 8)
                        } else if (pylon.requiredSpell == null || pylon.requiredSpell == p.spellType) {
                            activatedPylonIds.add(pylon.uid)
                            score += 250
                            audio.playSecretFound()
                            haptics.pulseSecretDiscovered()
                            triggerShake(0.22f, 7f)
                            spawnBurst(pylon.x, pylon.y - 16f, Color.rgb(80, 255, 195), 26, 50f, 250f, 2.5f, 6f, 0.25f, 0.55f, true)
                            showBanner("¡${pylon.label} sintonizado!")
                        } else {
                            audio.playHitEnemy()
                            spawnBurst(pylon.x, pylon.y - 16f, Color.rgb(255, 95, 95), 10)
                            showBanner("Requiere ${pylon.requiredSpell.displayName} para activar este altar")
                        }
                        break
                    }
                }
                if (hitPylon) {
                    iterator.remove()
                    continue
                }
            }

            var hitSolid = false
            currentRoom.platforms.forEachIndexed { idx, plat ->
                if (hitSolid) return@forEachIndexed
                if (plat.oneWay) return@forEachIndexed
                if (!isPlatformSolidNow(idx, plat)) return@forEachIndexed

                val b = getPlatformBounds(idx, plat)
                if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, b[0], b[1], b[2], b[3])) {
                    if (p.fromPlayer && plat.isSecretWall && plat.secretId != null) {
                        openedSecretIds.add(plat.secretId)
                        score += 350
                        audio.playSecretFound()
                        haptics.pulseSecretDiscovered()
                        triggerShake(0.3f, 9f)
                        spawnBurst(b[0] + b[2] / 2f, b[1] + b[3] / 2f, Color.CYAN, 28)
                        showBanner("¡Muro arcano revelado! Pasaje secreto abierto")
                    }
                    hitSolid = true
                    val sparkColor = if (p.fromPlayer) Color.rgb(120, 240, 255) else Color.rgb(255, 120, 50)
                    spawnBurst(p.x, p.y, sparkColor, 8, 40f, 180f, 1.8f, 4.2f, 0.15f, 0.35f, true)
                }
            }
            if (hitSolid) {
                iterator.remove()
                continue
            }

            if (p.fromPlayer) {
                var consumed = false

                for (crystal in bossCrystals) {
                    if (!crystal.alive) continue
                    if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, crystal.x, crystal.y, 36f, 48f)) {
                        crystal.hp -= p.damage
                        crystal.hurtFlashTimer = 0.14f
                        registerComboHit()
                        spawnDamageNumber(crystal.x + 18f, crystal.y - 6f, p.damage.toInt(), false)
                        audio.playHitEnemy()
                        spawnBurst(p.x, p.y, Color.rgb(95, 240, 255), 14)
                        if (crystal.hp <= 0f) {
                            crystal.alive = false
                            score += 400
                            hitstopTimer = 0.045f
                            audio.playSecretFound()
                            haptics.pulseSecretDiscovered()
                            triggerShake(0.28f, 8.5f)
                            spawnBurst(crystal.x + 18f, crystal.y + 24f, Color.rgb(80, 255, 220), 30)
                            val remaining = bossCrystals.count { it.alive }
                            if (remaining == 0) {
                                dragonBoss?.let { b ->
                                    b.phase = DragonAttackPhase.STUNNED_EXHAUSTED
                                    b.phaseTimer = 2.0f
                                }
                                showBanner("¡Barrera dracónica destruida! El Dragón queda vulnerable")
                            } else {
                                showBanner("Cristal destruido (Resta $remaining)")
                            }
                        }
                        if (!p.piercing) {
                            consumed = true
                            break
                        }
                    }
                }

                if (!consumed) {
                    for (enemy in currentRoom.enemies) {
                        if (!enemy.alive || p.hitEntityIds.contains(enemy.uid)) continue
                        if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, enemy.x, enemy.y, enemy.archetype.width, enemy.archetype.height)) {
                            p.hitEntityIds.add(enemy.uid)
                            val isFrontHit = (p.vx > 0f && !enemy.facingRight) || (p.vx < 0f && enemy.facingRight)
                            val critChance = 0.14f + if (wizard.unlockedRelics.contains(RelicType.EYE_OF_THOTH)) 0.15f else 0f
                            val isCrit = Random.nextFloat() < critChance || p.reflected
                            val baseFinalDmg = if (enemy.archetype == EnemyArchetype.DWARF && isFrontHit && p.spellType == SpellType.SPARK_BOLT && !p.reflected) {
                                p.damage * 0.25f
                            } else {
                                p.damage
                            }
                            val finalDmg = if (isCrit) baseFinalDmg * 1.45f else baseFinalDmg

                            enemy.hp -= finalDmg
                            enemy.hurtFlashTimer = 0.14f
                            if (p.spellType == SpellType.FROST_SHARD) {
                                enemy.chillTimer = 3.2f
                            }
                            registerComboHit()
                            spawnDamageNumber(enemy.x + enemy.archetype.width * 0.5f, enemy.y - 10f, finalDmg.toInt(), isCrit)

                            if (isCrit) {
                                audio.playCriticalHit()
                                hitstopTimer = 0.032f
                            } else {
                                audio.playHitEnemy()
                            }
                            spawnBurst(p.x, p.y, if (isCrit) Color.rgb(255, 225, 65) else Color.YELLOW, 12)

                            // Rebote de Rayo Encadenado
                            if (p.spellType == SpellType.CHAIN_LIGHTNING && p.chainsRemaining > 0) {
                                val nextTarget = currentRoom.enemies.firstOrNull {
                                    it.alive && !p.hitEntityIds.contains(it.uid) &&
                                    hypot((it.x - enemy.x).toDouble(), (it.y - enemy.y).toDouble()) < 340.0
                                }
                                if (nextTarget != null) {
                                    val tx = nextTarget.x + nextTarget.archetype.width * 0.5f
                                    val ty = nextTarget.y + nextTarget.archetype.height * 0.5f
                                    val ang = atan2((ty - p.y).toDouble(), (tx - p.x).toDouble()).toFloat()
                                    pendingChains.add(
                                        ProjectileEntity(
                                            id = nextProjectileId++,
                                            x = p.x,
                                            y = p.y,
                                            vx = cos(ang) * SpellType.CHAIN_LIGHTNING.speed,
                                            vy = sin(ang) * SpellType.CHAIN_LIGHTNING.speed,
                                            radius = p.radius,
                                            damage = p.damage * 0.85f,
                                            fromPlayer = true,
                                            spellType = SpellType.CHAIN_LIGHTNING,
                                            lifeSeconds = 0.65f,
                                            chainsRemaining = p.chainsRemaining - 1,
                                            hitEntityIds = p.hitEntityIds.toMutableSet()
                                        )
                                    )
                                }
                            }

                            if (enemy.hp <= 0f) {
                                enemy.alive = false
                                defeatedEnemyIds.add(enemy.uid)
                                score += enemy.archetype.scoreReward
                                wizard.arcanePower += 1
                                hitstopTimer = 0.042f
                                if (wizard.unlockedRelics.contains(RelicType.VAMPIRIC_RUNE)) {
                                    wizard.hp = min(wizard.maxHp, wizard.hp + 6f)
                                }
                                triggerShake(0.16f, if (enemy.archetype == EnemyArchetype.TROLL) 7.5f else 4.5f)
                                spawnBurst(enemy.x + enemy.archetype.width / 2f, enemy.y + enemy.archetype.height / 2f, Color.MAGENTA, 22)
                            }
                            if (!p.piercing) {
                                consumed = true
                                break
                            }
                        }
                    }
                }

                val boss = dragonBoss
                if (!consumed && boss != null && boss.alive && !p.hitEntityIds.contains("BOSS_${boss.levelNumber}")) {
                    if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, boss.x, boss.y, boss.width, boss.height)) {
                        if (p.piercing) p.hitEntityIds.add("BOSS_${boss.levelNumber}")
                        val activeCrystals = bossCrystals.count { it.alive }
                        val damageMultiplier = when {
                            activeCrystals > 0 -> 0.20f
                            boss.phase == DragonAttackPhase.STUNNED_EXHAUSTED -> 1.45f
                            else -> 1.0f
                        }
                        val totalBossDmg = p.damage * damageMultiplier
                        boss.hp -= totalBossDmg
                        boss.hurtFlashTimer = 0.14f
                        registerComboHit()
                        spawnDamageNumber(boss.x + boss.width * 0.4f, boss.y + 16f, totalBossDmg.toInt(), damageMultiplier > 1.2f)
                        audio.playHitEnemy()
                        spawnBurst(
                            p.x, p.y,
                            if (activeCrystals > 0) Color.rgb(95, 225, 255) else Color.rgb(255, 160, 40),
                            14
                        )

                        if (boss.hp <= 0f) {
                            boss.alive = false
                            bossCrystals.clear()
                            hitstopTimer = 0.09f
                            score += 1500 * currentLevelNumber
                            wizard.arcanePower += 8
                            audio.playVictory()
                            haptics.pulseSecretDiscovered()
                            triggerShake(0.6f, 15f)
                            spawnBurst(boss.x + boss.width / 2f, boss.y + boss.height / 2f, Color.rgb(255, 215, 0), 48)
                            saveCurrentProgress()

                            state = if (currentLevelNumber >= CastleLevelFactory.TOTAL_LEVELS) GameState.PRINCESS_RESCUED else GameState.VICTORY_LEVEL
                        }
                        if (!p.piercing) consumed = true
                    }
                }

                if (consumed) iterator.remove()
            } else {
                if (wizard.isParryWindowActive && overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, wizard.x - 12f, wizard.y - 12f, wizard.width + 24f, wizard.height + 24f)) {
                    val boosted = p.damage * 2.35f
                    pendingChains.add(
                        ProjectileEntity(
                            id = nextProjectileId++,
                            x = p.x,
                            y = p.y,
                            vx = -p.vx * 1.45f,
                            vy = -p.vy * 1.25f,
                            radius = p.radius + 3f,
                            damage = boosted,
                            fromPlayer = true,
                            spellType = SpellType.METEOR_LANCE,
                            piercing = false,
                            lifeSeconds = 2.6f,
                            reflected = true
                        )
                    )
                    iterator.remove()
                    hitstopTimer = 0.055f
                    wizard.mana = min(wizard.maxMana, wizard.mana + 15f)
                    if (wizard.unlockedRelics.contains(RelicType.VAMPIRIC_RUNE)) {
                        wizard.hp = min(wizard.maxHp, wizard.hp + 6f)
                    }
                    registerComboHit()
                    score += 150
                    audio.playParrySuccess()
                    haptics.pulseHeavySpell()
                    triggerShake(0.20f, 7.0f)
                    spawnBurst(p.x, p.y, Color.rgb(110, 255, 195), 24, 60f, 260f, 2.5f, 6f, 0.2f, 0.45f, true)
                    showBanner("¡REFLEJO ARCANO PERFECTO! (+15 Maná)")
                    continue
                }

                if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, wizard.x, wizard.y, wizard.width, wizard.height)) {
                    damageWizard(p.damage)
                    iterator.remove()
                }
            }
        }

        if (pendingChains.isNotEmpty()) {
            projectiles.addAll(pendingChains)
        }
    }

    private fun registerComboHit() {
        wizard.comboCount++
        wizard.comboTimer = 3.5f
        if (wizard.comboCount > wizard.maxComboReached) {
            wizard.maxComboReached = wizard.comboCount
        }
        if (wizard.comboCount > 0 && wizard.comboCount % 5 == 0) {
            score += wizard.comboCount * 15
            audio.playComboMilestone()
        }
    }

    private fun spawnDamageNumber(x: Float, y: Float, amount: Int, isCritical: Boolean) {
        damageNumbers.add(
            DamageNumber(
                x = x + (Random.nextFloat() - 0.5f) * 14f,
                y = y,
                vy = -58f,
                text = if (isCritical) "¡$amount!" else "$amount",
                color = if (isCritical) Color.rgb(255, 225, 55) else Color.WHITE,
                isCritical = isCritical
            )
        )
    }

    private fun updateDamageNumbers(dt: Float) {
        val it = damageNumbers.iterator()
        while (it.hasNext()) {
            val dn = it.next()
            dn.y += dn.vy * dt
            dn.vy *= (1f - 2.0f * dt)
            dn.life -= dt
            if (dn.life <= 0f) it.remove()
        }
    }

    private fun updateCollectiblesAndPortals(input: InputController) {
        for (item in currentRoom.collectibles) {
            if (item.collected) continue
            if (overlaps(wizard.x, wizard.y, wizard.width, wizard.height, item.x - 18f, item.y - 18f, 36f, 36f)) {
                item.collected = true
                collectedItemIds.add(item.uid)
                score += item.value * 15
                when (item.type) {
                    CollectibleType.MANA_ORB -> {
                        wizard.mana = min(wizard.maxMana, wizard.mana + item.value)
                        spawnBurst(item.x, item.y, Color.rgb(40, 230, 255), 18, 50f, 240f, 2.5f, 6f, 0.25f, 0.5f, true)
                        showBanner("+${item.value} Maná Arcano")
                    }
                    CollectibleType.HEALTH_CRYSTAL -> {
                        wizard.hp = min(wizard.maxHp, wizard.hp + item.value)
                        spawnBurst(item.x, item.y, Color.rgb(255, 60, 105), 18, 50f, 240f, 2.5f, 6f, 0.25f, 0.5f, true)
                        showBanner("+${item.value} Vitalidad")
                    }
                    CollectibleType.ARCANE_TOME_POWER -> {
                        wizard.arcanePower += item.value
                        spawnBurst(item.x, item.y, Color.rgb(255, 215, 60), 22, 60f, 260f, 2.8f, 6.5f, 0.3f, 0.55f, true)
                        showBanner("+${item.value} Poder Arcano (Total: ${wizard.arcanePower})")
                    }
                    CollectibleType.KEY_ARCANE -> {
                        item.keyId?.let { wizard.collectedKeys.add(it) }
                        audio.playSecretFound()
                        haptics.pulseSecretDiscovered()
                        triggerShake(0.20f, 6f)
                        spawnBurst(item.x, item.y, Color.rgb(255, 240, 100), 24, 60f, 270f, 3f, 6.5f, 0.3f, 0.6f, true)
                        showBanner("¡Llave Arcana obtenida! Cámara del Dragón desbloqueable")
                    }
                    CollectibleType.SPELL_NOVA_SCROLL -> {
                        wizard.unlockedSpells.add(SpellType.ARCANE_NOVA)
                        wizard.selectedSpecialSpell = SpellType.ARCANE_NOVA
                        wizard.arcanePower += item.value
                        audio.playSecretFound()
                        haptics.pulseSecretDiscovered()
                        triggerShake(0.20f, 6f)
                        spawnBurst(item.x, item.y, Color.rgb(205, 115, 255), 28, 70f, 300f, 3f, 7f, 0.35f, 0.65f, true)
                        showBanner("¡Pergamino antiguo! Nuevo hechizo: Nova Astral")
                    }
                    CollectibleType.SPELL_FROST_SCROLL -> {
                        wizard.unlockedSpells.add(SpellType.FROST_SHARD)
                        wizard.selectedSpecialSpell = SpellType.FROST_SHARD
                        wizard.arcanePower += item.value
                        audio.playSecretFound()
                        haptics.pulseSecretDiscovered()
                        triggerShake(0.20f, 6f)
                        spawnBurst(item.x, item.y, Color.rgb(90, 235, 255), 28, 70f, 300f, 3f, 7f, 0.35f, 0.65f, true)
                        showBanner("¡Grimorio Glacial! Nuevo hechizo: Lanza Glacial")
                    }
                    CollectibleType.SPELL_LIGHTNING_SCROLL -> {
                        wizard.unlockedSpells.add(SpellType.CHAIN_LIGHTNING)
                        wizard.selectedSpecialSpell = SpellType.CHAIN_LIGHTNING
                        wizard.arcanePower += item.value
                        audio.playSecretFound()
                        haptics.pulseSecretDiscovered()
                        triggerShake(0.20f, 6f)
                        spawnBurst(item.x, item.y, Color.rgb(255, 235, 75), 28, 70f, 300f, 3f, 7f, 0.35f, 0.65f, true)
                        showBanner("¡Códice de Tormenta! Nuevo hechizo: Rayo Encadenado")
                    }
                    CollectibleType.RELIC_ARTIFACT -> {
                        item.relicType?.let { relic ->
                            wizard.unlockedRelics.add(relic)
                            if (relic == RelicType.DRAGON_SCALE_AMULET) {
                                wizard.maxHp += 20f
                                wizard.hp = min(wizard.maxHp, wizard.hp + 20f)
                            }
                            audio.playRelicFound()
                            haptics.pulseSecretDiscovered()
                            triggerShake(0.24f, 7.5f)
                            spawnBurst(item.x, item.y, Color.rgb(255, 215, 80), 32, 70f, 310f, 3f, 7f, 0.35f, 0.7f, true)
                            showBanner("¡Reliquia: ${relic.title}! ${relic.subtitle}")
                        }
                    }
                    CollectibleType.FATIGUE_ELIXIR -> {
                        wizard.fatigue = max(0f, wizard.fatigue - item.value)
                        wizard.mana = min(wizard.maxMana, wizard.mana + 25f)
                        spawnBurst(item.x, item.y, Color.rgb(90, 255, 160), 20, 50f, 250f, 2.5f, 6f, 0.25f, 0.5f, true)
                        showBanner("Elixir vigorizante: Fatiga reducida")
                    }
                }
            }
        }

        var foundPortal: RoomPortal? = null
        for (portal in currentRoom.portals) {
            if (overlaps(wizard.x, wizard.y, wizard.width, wizard.height, portal.x - 24f, portal.y - 24f, portal.width + 48f, portal.height + 48f)) {
                foundPortal = portal
                break
            }
        }
        activeNearbyPortal = foundPortal

        if (foundPortal != null && portalCooldown <= 0f) {
            val isRightPortal = foundPortal.x > CastleLevelFactory.VIRTUAL_WIDTH * 0.5f
            val isLeftPortal = foundPortal.x < CastleLevelFactory.VIRTUAL_WIDTH * 0.5f
            val pushingIntoPortal =
                (isRightPortal && input.moveRightPressed && wizard.x + wizard.width >= foundPortal.x + foundPortal.width * 0.45f) ||
                (isLeftPortal && input.moveLeftPressed && wizard.x <= foundPortal.x + foundPortal.width * 0.55f)
            val stickUpTriggered = input.joystickNormY < -0.78f && abs(wizard.vx) < 60f

            if (input.interactJustPressed || pushingIntoPortal || stickUpTriggered) {
                if (foundPortal.requiredKeyId != null && !wizard.collectedKeys.contains(foundPortal.requiredKeyId)) {
                    portalCooldown = 0.8f


                    val startRoomNum = ((currentLevelNumber - 1) * 5) + 1
                    val formattedRoom = startRoomNum.toString().padStart(2, '0')
                    val keyHint = "Cerradura sellada: busca la Llave Arcana tras el muro secreto en la sala $formattedRoom"
                    showBanner(keyHint)
                    return
                }
                val missingPylons = foundPortal.requiredPylonIds.count { !activatedPylonIds.contains(it) }
                if (missingPylons > 0) {
                    portalCooldown = 0.8f
                    showBanner("Sello rúnico activo: faltan $missingPylons altar(es) por sintonizar")
                    return
                }
                audio.playShield()
                haptics.pulseSpellCast()
                loadLevelAndRoom(currentLevelNumber, foundPortal.targetRoomIndex, foundPortal.spawnX, foundPortal.spawnY, playTransition = true)
                if (!currentRoom.isDragonRoom) {
                    showBanner(currentRoom.name)
                }
            }
        }
    }

    private fun damageWizard(rawAmount: Float) {
        if (wizard.invulnerableTimer > 0f) return
        val scaleReduction = if (wizard.unlockedRelics.contains(RelicType.DRAGON_SCALE_AMULET)) 0.75f else 1.0f
        val baseDmg = rawAmount * scaleReduction
        val mitigated = if (wizard.shieldActive) {
            spawnBurst(wizard.x + wizard.width / 2f, wizard.y + wizard.height / 2f, Color.rgb(100, 230, 255), 14, 70f, 240f, 2.5f, 5.5f, 0.2f, 0.45f, true)
            baseDmg * 0.28f
        } else baseDmg

        wizard.hp = max(0f, wizard.hp - mitigated)
        wizard.invulnerableTimer = 0.65f
        wizard.comboCount = 0
        audio.playPlayerHurt()
        haptics.pulseDamageTaken()
        if (wizard.shieldActive) triggerShake(0.14f, 4.5f) else triggerShake(0.22f, 8f)
        spawnBurst(wizard.x + wizard.width / 2f, wizard.y + wizard.height / 2f, Color.RED, 16)

        if (wizard.hp <= 0f) {
            state = GameState.GAME_OVER
        }
    }

    private fun moveAndCollideEntity(
        startX: Float,
        startY: Float,
        w: Float,
        h: Float,
        vx: Float,
        vy: Float,
        dt: Float,
        isWizard: Boolean = false,
        onComplete: (Float, Float, Float, Float, Boolean) -> Unit
    ) {
        var nx = (startX + vx * dt).coerceIn(0f, CastleLevelFactory.VIRTUAL_WIDTH - w)
        var ny = startY
        var nvx = vx
        var nvy = vy
        var grounded = false

        currentRoom.platforms.forEachIndexed { idx, plat ->
            if (plat.oneWay) return@forEachIndexed
            if (!isPlatformSolidNow(idx, plat)) return@forEachIndexed
            val b = getPlatformBounds(idx, plat)
            if (overlaps(nx, ny, w, h, b[0], b[1], b[2], b[3])) {
                if (vx > 0f) nx = b[0] - w
                else if (vx < 0f) nx = b[0] + b[2]
                nvx = 0f
            }
        }

        val prevBottom = startY + h
        ny += vy * dt
        currentRoom.platforms.forEachIndexed { idx, plat ->
            if (!isPlatformSolidNow(idx, plat)) return@forEachIndexed
            val b = getPlatformBounds(idx, plat)
            if (plat.oneWay) {
                if (vy >= 0f && prevBottom <= b[1] + 10f && overlaps(nx, ny, w, h, b[0], b[1], b[2], b[3])) {
                    ny = b[1] - h
                    nvy = 0f
                    grounded = true
                    if (isWizard && plat.isCrumbling && !crumblingPlatformTimers.containsKey(idx)) {
                        crumblingPlatformTimers[idx] = 0.75f
                    }
                }
            } else if (overlaps(nx, ny, w, h, b[0], b[1], b[2], b[3])) {
                if (vy > 0f) {
                    ny = b[1] - h
                    nvy = 0f
                    grounded = true
                    if (isWizard && plat.isCrumbling && !crumblingPlatformTimers.containsKey(idx)) {
                        crumblingPlatformTimers[idx] = 0.75f
                    }
                } else if (vy < 0f) {
                    ny = b[1] + b[3]
                    nvy = 0f
                }
            }
        }

        onComplete(nx, ny, nvx, nvy, grounded)
    }

    fun advanceToNextLevel() {

        val next = (currentLevelNumber + 1).coerceAtMost(CastleLevelFactory.TOTAL_LEVELS)
        wizard.hp = min(wizard.maxHp, wizard.hp + 45f)
        wizard.mana = wizard.maxMana
        wizard.fatigue = max(0f, wizard.fatigue - 40f)
        dragonRetriesLeft = 3
        loadLevelAndRoom(next, 0, 120f, 514f, playTransition = true)
        saveCurrentProgress()
        state = GameState.PLAYING

        val season = CastleLevelFactory.getSeasonForLevel(next)
        showBanner("T${season.seasonNumber} • Nivel $next: ${level.title}")
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val pt = it.next()
            pt.vx *= (1f - 2.4f * dt)
            pt.vy = (pt.vy - 38f * dt) * (1f - 2.4f * dt)
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.radius = max(0.6f, pt.radius - 3.2f * dt)
            pt.life -= dt
            pt.alpha = ((pt.life / pt.maxLife).coerceIn(0f, 1f) * 255).toInt()
            if (pt.life <= 0f) it.remove()
        }
    }

    private fun spawnBurst(
        cx: Float,
        cy: Float,
        color: Int,
        count: Int,
        minSpeed: Float = 55f,
        maxSpeed: Float = 260f,
        minRadius: Float = 2.5f,
        maxRadius: Float = 6.5f,
        minLife: Float = 0.25f,
        maxLife: Float = 0.55f,
        includeWhiteCore: Boolean = true
    ) {
        repeat(count) {
            val angle = Random.nextFloat() * 6.283f
            val spd = Random.nextFloat() * (maxSpeed - minSpeed) + minSpeed
            val lifeSpan = Random.nextFloat() * (maxLife - minLife) + minLife
            val sparkColor = if (includeWhiteCore && Random.nextFloat() < 0.28f) Color.WHITE else color
            particles.add(
                Particle(
                    x = cx,
                    y = cy,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    radius = Random.nextFloat() * (maxRadius - minRadius) + minRadius,
                    color = sparkColor,
                    life = lifeSpan,
                    maxLife = lifeSpan
                )
            )
        }
    }

    private fun spawnDirectionalBurst(
        cx: Float,
        cy: Float,
        color: Int,
        count: Int,
        dirX: Float,
        dirY: Float,
        spread: Float = 0.5f,
        minSpeed: Float = 80f,
        maxSpeed: Float = 300f
    ) {
        val baseAngle = atan2(dirY.toDouble(), dirX.toDouble()).toFloat()
        repeat(count) {
            val angle = baseAngle + (Random.nextFloat() - 0.5f) * spread * 2f
            val spd = Random.nextFloat() * (maxSpeed - minSpeed) + minSpeed
            val lifeSpan = Random.nextFloat() * 0.25f + 0.18f
            val sparkColor = if (Random.nextFloat() < 0.35f) Color.WHITE else color
            particles.add(
                Particle(
                    x = cx,
                    y = cy,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    radius = Random.nextFloat() * 3.5f + 1.8f,
                    color = sparkColor,
                    life = lifeSpan,
                    maxLife = lifeSpan
                )
            )
        }
    }

    private fun showBanner(text: String) {
        bannerMessage = text
        bannerTimer = 3.2f
    }

    private fun triggerShake(duration: Float, mag: Float) {
        if (mag >= screenShakeMagnitude || screenShakeTimer <= 0f) {
            screenShakeTimer = duration
            screenShakeMaxDuration = max(duration, 0.001f)
            screenShakeMagnitude = mag
        }
    }

    private fun overlaps(ax: Float, ay: Float, aw: Float, ah: Float, bx: Float, by: Float, bw: Float, bh: Float): Boolean {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
    }
}

