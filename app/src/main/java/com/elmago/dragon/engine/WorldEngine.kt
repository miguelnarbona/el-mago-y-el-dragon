package com.elmago.dragon.engine

import android.graphics.Color
import com.elmago.dragon.audio.HapticFeedbackManager
import com.elmago.dragon.audio.RetroAudioEngine
import com.elmago.dragon.data.GamePersistenceManager
import com.elmago.dragon.data.OnlineLeaderboardService
import com.elmago.dragon.model.*
import com.elmago.dragon.world.CastleLevelFactory
import kotlin.math.abs
import kotlin.math.cos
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
    var state: GameState = GameState.MAIN_MENU
    var currentLevelNumber: Int = 1
    var level: LevelDefinition = CastleLevelFactory.buildLevel(1)
    var currentRoomIndex: Int = 0
    val currentRoom: RoomDefinition get() = level.rooms[currentRoomIndex]

    val wizard = WizardEntity()
    var dragonBoss: DragonBossEntity? = null
    var dragonRetriesLeft: Int = 3
    var score: Int = 0

    val projectiles = mutableListOf<ProjectileEntity>()
    val particles = mutableListOf<Particle>()
    private var nextProjectileId = 1

    val collectedItemIds = mutableSetOf<String>()
    val openedSecretIds = mutableSetOf<String>()
    val defeatedEnemyIds = mutableSetOf<String>()

    var bannerMessage: String = ""
    var bannerTimer: Float = 0f
    var screenShakeTimer: Float = 0f
    var screenShakeMagnitude: Float = 0f
    var screenShakeMaxDuration: Float = 0.001f
    var worldTime: Float = 0f

    var leaderboardEntries: List<LeaderboardEntry> = emptyList()
    var leaderboardSortMode: Int = 0 // 0=Nivel, 1=Puntuacion, 2=Poder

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

        wizard.apply {
            x = 120f
            y = 540f
            vx = 0f
            vy = 0f
            hp = 100f
            maxHp = 100f
            mana = 100f
            maxMana = 100f
            fatigue = 0f
            arcanePower = 12
            collectedKeys.clear()
            unlockedSpells.clear()
            unlockedSpells.add(SpellType.SPARK_BOLT)
            unlockedSpells.add(SpellType.METEOR_LANCE)
            selectedSpecialSpell = SpellType.METEOR_LANCE
        }
        loadLevelAndRoom(1, 0, 120f, 540f)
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

        wizard.apply {
            x = snap.wizardX
            y = snap.wizardY
            vx = 0f
            vy = 0f
            hp = snap.hp
            mana = snap.mana
            fatigue = snap.fatigue
            arcanePower = snap.arcanePower
            collectedKeys.clear()
            collectedKeys.addAll(snap.keys)
            unlockedSpells.clear()
            snap.unlockedSpells.mapNotNull { runCatching { SpellType.valueOf(it) }.getOrNull() }
                .forEach { unlockedSpells.add(it) }
            if (unlockedSpells.isEmpty()) unlockedSpells.add(SpellType.SPARK_BOLT)
            selectedSpecialSpell = unlockedSpells.last()
        }
        loadLevelAndRoom(snap.levelNumber, snap.roomIndex, snap.wizardX, snap.wizardY)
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

    private fun loadLevelAndRoom(lvl: Int, roomIdx: Int, spawnX: Float, spawnY: Float) {
        currentLevelNumber = lvl
        level = CastleLevelFactory.buildLevel(lvl)
        currentRoomIndex = roomIdx.coerceIn(0, level.rooms.lastIndex)
        projectiles.clear()
        particles.clear()

        currentRoom.enemies.forEach { if (defeatedEnemyIds.contains(it.uid)) it.alive = false }
        currentRoom.collectibles.forEach { if (collectedItemIds.contains(it.uid)) it.collected = true }

        wizard.x = spawnX
        wizard.y = spawnY
        wizard.vx = 0f
        wizard.vy = 0f

        if (currentRoom.isDragonRoom) {
            setupDragonEncounter()
        } else {
            dragonBoss = null
        }
    }

    private fun setupDragonEncounter() {
        val bossName = when (currentLevelNumber) {
            1 -> "Ignis, Dragón de Ceniza"
            2 -> "Vaelgor, Dragón del Eclipse"
            else -> "Malakor, Dragón Ancestral"
        }
        val maxHp = 320f + currentLevelNumber * 140f
        val boss = DragonBossEntity(
            levelNumber = currentLevelNumber,
            title = bossName,
            x = 960f,
            y = 430f,
            hp = maxHp,
            maxHp = maxHp
        )
        val lacksPower = wizard.arcanePower < currentRoom.requiredArcanePowerForDragon
        val lacksKey = currentRoom.requiredKeyForDragon != null && !wizard.collectedKeys.contains(currentRoom.requiredKeyForDragon)
        val exhausted = wizard.isExhausted || wizard.mana < 25f

        if (lacksPower || lacksKey || exhausted) {
            boss.punishedForUnpreparedness = true
            wizard.hp = (wizard.hp * 0.72f).coerceAtLeast(18f)
            wizard.fatigue = min(100f, wizard.fatigue + 20f)
            showBanner("¡ADVERTENCIA! Llegas sin preparación: el Dragón castiga tu debilidad")
        } else {
            showBanner("¡$bossName despierta! Duelo decisivo")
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
        wizard.y = 540f
        projectiles.clear()
        setupDragonEncounter()
        state = GameState.PLAYING
        showBanner("Reintento ante el Dragón ($dragonRetriesLeft restantes) - Poder reducido a ${wizard.arcanePower}")
    }

    fun update(dt: Float, input: InputController) {
        worldTime += dt
        if (bannerTimer > 0f) bannerTimer = max(0f, bannerTimer - dt)
        if (screenShakeTimer > 0f) {
            screenShakeTimer = max(0f, screenShakeTimer - dt)
            val factor = (screenShakeTimer / screenShakeMaxDuration).coerceIn(0f, 1f)
            screenShakeMagnitude *= factor
            if (screenShakeTimer <= 0f) screenShakeMagnitude = 0f
        }

        if (state != GameState.PLAYING) return

        if (input.pauseJustPressed) {
            state = GameState.PAUSED
            return
        }

        updateWizard(dt, input)
        updateEnemies(dt)
        updateDragonBoss(dt)
        updateProjectiles(dt)
        updateCollectiblesAndPortals(input)
        updateParticles(dt)
    }

    private fun updateWizard(dt: Float, input: InputController) {
        if (wizard.invulnerableTimer > 0f) wizard.invulnerableTimer = max(0f, wizard.invulnerableTimer - dt)
        if (wizard.castCooldown > 0f) wizard.castCooldown = max(0f, wizard.castCooldown - dt)
        if (wizard.dashCooldown > 0f) wizard.dashCooldown = max(0f, wizard.dashCooldown - dt)

        // Regeneración de maná y recuperación gradual de fatiga según estado
        val manaRegenRate = if (wizard.isExhausted) 4.2f else 9.5f
        val fatigueRecoveryRate = if (wizard.shieldActive || wizard.dashTimer > 0f) 1.2f else 4.8f
        wizard.mana = min(wizard.maxMana, wizard.mana + manaRegenRate * dt)
        wizard.fatigue = max(0f, wizard.fatigue - fatigueRecoveryRate * dt)

        // Escudo mágico
        if (input.shieldHeld && wizard.mana > 4f) {
            wizard.shieldActive = true
            wizard.mana = max(0f, wizard.mana - 11f * dt)
            wizard.fatigue = min(100f, wizard.fatigue + 4.5f * dt)
        } else {
            wizard.shieldActive = false
        }

        // Dash / Esquiva
        if (input.dashJustPressed && wizard.dashCooldown <= 0f && wizard.mana >= 8f) {
            wizard.dashTimer = 0.18f
            wizard.dashCooldown = 0.75f
            wizard.invulnerableTimer = 0.24f
            wizard.mana -= 8f
            wizard.fatigue = min(100f, wizard.fatigue + 6f)
            audio.playDash()
            val dashDir = if (wizard.facingRight) -1f else 1f
            spawnDirectionalBurst(wizard.x + wizard.width / 2f, wizard.y + wizard.height / 2f, Color.rgb(80, 235, 255), 16, dashDir, 0f, 0.65f, 160f, 380f)
        }

        val moveSpeed = 340f * wizard.speedMultiplier
        if (wizard.dashTimer > 0f) {
            wizard.dashTimer = max(0f, wizard.dashTimer - dt)
            if (Random.nextFloat() < 0.65f) {
                spawnBurst(wizard.x + Random.nextFloat() * wizard.width, wizard.y + Random.nextFloat() * wizard.height, Color.rgb(100, 240, 255), 2, 20f, 90f, 1.8f, 3.8f, 0.15f, 0.3f, false)
            }
            val dir = if (wizard.facingRight) 1f else -1f
            wizard.vx = dir * 820f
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

            if (input.jumpJustPressed && wizard.jumpsRemaining > 0) {
                val jumpImpulse = -640f * if (wizard.isExhausted) 0.84f else 1f
                wizard.vy = jumpImpulse
                wizard.onGround = false
                wizard.jumpsRemaining--
                wizard.fatigue = min(100f, wizard.fatigue + 2.2f)
                audio.playJump()
                spawnDirectionalBurst(wizard.x + wizard.width / 2f, wizard.y + wizard.height, Color.rgb(160, 220, 255), 10, 0f, 1f, 0.9f, 60f, 210f)
            }

            wizard.vy += 1520f * dt
        }

        // Cambio de hechizo especial
        if (input.cycleSpellJustPressed) {
            val list = wizard.unlockedSpells.filter { it != SpellType.SPARK_BOLT }
            if (list.isNotEmpty()) {
                val idx = list.indexOf(wizard.selectedSpecialSpell)
                wizard.selectedSpecialSpell = list[(idx + 1) % list.size]
                showBanner("Hechizo preparado: ${wizard.selectedSpecialSpell.displayName}")
            }
        }

        // Ataque básico
        if (input.basicAttackJustPressed && wizard.castCooldown <= 0f) {
            castSpell(SpellType.SPARK_BOLT)
        }

        // Hechizo especial de alto impacto
        if (input.specialSpellJustPressed && wizard.castCooldown <= 0f) {
            castSpell(wizard.selectedSpecialSpell)
        }

        moveAndCollideEntity(wizard.x, wizard.y, wizard.width, wizard.height, wizard.vx, wizard.vy, dt) { nx, ny, nvx, nvy, grounded ->
            wizard.x = nx
            wizard.y = ny
            wizard.vx = nvx
            wizard.vy = nvy
            if (grounded) {
                wizard.onGround = true
                wizard.jumpsRemaining = 2
            } else {
                wizard.onGround = false
            }
        }

        // Peligros ambientales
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
        wizard.castCooldown = if (spell == SpellType.SPARK_BOLT) 0.22f else 0.45f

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
                piercing = spell == SpellType.ARCANE_NOVA
            )
        )

        if (spell == SpellType.SPARK_BOLT) {
            audio.playBasicBolt()
            haptics.pulseSpellCast()
        } else {
            audio.playArcaneBlast()
            haptics.pulseHeavySpell()
            if (spell == SpellType.ARCANE_NOVA) {
                triggerShake(0.28f, 9.5f)
                spawnBurst(startX, startY, Color.rgb(215, 110, 255), 18, 90f, 320f, 3f, 7f, 0.25f, 0.55f, true)
            } else {
                triggerShake(0.16f, 5.5f)
                spawnDirectionalBurst(startX, startY, Color.rgb(255, 140, 40), 12, dir, 0f, 0.45f, 120f, 280f)
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        for (enemy in currentRoom.enemies) {
            if (!enemy.alive) continue
            if (enemy.hurtFlashTimer > 0f) enemy.hurtFlashTimer = max(0f, enemy.hurtFlashTimer - dt)
            enemy.aiTimer += dt
            enemy.attackCooldown = max(0f, enemy.attackCooldown - dt)

            val dx = (wizard.x + wizard.width / 2f) - (enemy.x + enemy.archetype.width / 2f)
            val dist = abs(dx)
            enemy.facingRight = dx >= 0f

            when (enemy.archetype) {
                EnemyArchetype.ELF -> {
                    // Ágil y evasivo: mantiene distancia media y dispara flechas arcanas rápidas
                    val desiredSign = if (dist < 230f) -1f else if (dist > 390f) 1f else 0f
                    val dir = if (dx >= 0f) 1f else -1f
                    enemy.vx = dir * desiredSign * enemy.archetype.speed
                    if (enemy.attackCooldown <= 0f && dist < 560f) {
                        enemy.attackCooldown = 1.65f
                        projectiles.add(
                            ProjectileEntity(
                                id = nextProjectileId++,
                                x = enemy.x + enemy.archetype.width / 2f,
                                y = enemy.y + enemy.archetype.height * 0.4f,
                                vx = dir * 560f,
                                vy = 0f,
                                radius = 10f,
                                damage = enemy.archetype.damage,
                                fromPlayer = false
                            )
                        )
                    }
                }
                EnemyArchetype.DWARF -> {
                    // Guardia robusta y lenta: avanza firme y bloquea disparos frontales débiles
                    val dir = if (dx >= 0f) 1f else -1f
                    enemy.vx = if (dist < 420f) dir * enemy.archetype.speed else 0f
                }
                EnemyArchetype.TROLL -> {
                    // Gran envergadura y golpe pesado
                    val dir = if (dx >= 0f) 1f else -1f
                    enemy.vx = if (dist < 460f) dir * enemy.archetype.speed else sin(enemy.aiTimer * 1.5f) * 40f
                }
                EnemyArchetype.WARG -> {
                    // Depredador veloz con embestidas agresivas
                    val dir = if (dx >= 0f) 1f else -1f
                    val surge = if (dist < 380f && enemy.attackCooldown <= 0f) 1.55f else 1.0f
                    enemy.vx = if (dist < 520f) dir * enemy.archetype.speed * surge else 0f
                }
            }

            enemy.vy += 1500f * dt
            moveAndCollideEntity(enemy.x, enemy.y, enemy.archetype.width, enemy.archetype.height, enemy.vx, enemy.vy, dt) { nx, ny, nvx, nvy, _ ->
                enemy.x = nx
                enemy.y = ny
                enemy.vx = nvx
                enemy.vy = nvy
            }

            if (overlaps(wizard.x, wizard.y, wizard.width, wizard.height, enemy.x, enemy.y, enemy.archetype.width, enemy.archetype.height)) {
                damageWizard(enemy.archetype.damage)
            }
        }
    }

    private fun updateDragonBoss(dt: Float) {
        val boss = dragonBoss ?: return
        if (!boss.alive) return
        if (boss.hurtFlashTimer > 0f) boss.hurtFlashTimer = max(0f, boss.hurtFlashTimer - dt)

        boss.phaseTimer -= dt
        val mult = if (boss.punishedForUnpreparedness) 1.35f else 1.0f

        when (boss.phase) {
            DragonAttackPhase.IDLE_HOVER -> {
                boss.y = 410f + sin(worldTime * 3.1f) * 45f
                boss.x = 950f + cos(worldTime * 1.6f) * 55f
                if (boss.phaseTimer <= 0f) {
                    boss.phase = listOf(
                        DragonAttackPhase.TELEGRAPH_BREATH,
                        DragonAttackPhase.TELEGRAPH_SWOOP,
                        DragonAttackPhase.METEOR_RAIN
                    ).random()
                    boss.phaseTimer = 0.85f
                    audio.playDragonRoar()
                    val auraColor = if (currentLevelNumber == 2) Color.rgb(180, 60, 255) else Color.rgb(255, 120, 30)
                    spawnBurst(boss.x + boss.width * 0.45f, boss.y + boss.height * 0.45f, auraColor, 26, 80f, 300f, 3.5f, 7.5f, 0.3f, 0.6f, true)
                }
            }
            DragonAttackPhase.TELEGRAPH_BREATH -> {
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.FIRE_BREATH
                    boss.phaseTimer = 1.25f
                    triggerShake(0.12f, 3.5f)
                }
            }
            DragonAttackPhase.FIRE_BREATH -> {
                if (Random.nextFloat() < 0.35f) {
                    val targetAngleY = ((wizard.y - boss.y) * 0.45f).coerceIn(-160f, 160f)
                    projectiles.add(
                        ProjectileEntity(
                            id = nextProjectileId++,
                            x = boss.x,
                            y = boss.y + boss.height * 0.48f,
                            vx = -540f * mult,
                            vy = targetAngleY + Random.nextFloat() * 90f - 45f,
                            radius = 18f,
                            damage = (18f + currentLevelNumber * 4f) * mult,
                            fromPlayer = false
                        )
                    )
                    spawnDirectionalBurst(boss.x, boss.y + boss.height * 0.48f, Color.rgb(255, 100, 30), 5, -1f, 0f, 0.4f, 120f, 260f)
                }
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.IDLE_HOVER
                    boss.phaseTimer = 1.65f
                }
            }
            DragonAttackPhase.TELEGRAPH_SWOOP -> {
                boss.y = max(260f, boss.y - 120f * dt)
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.SWOOP_CHARGE
                    boss.phaseTimer = 1.1f
                    boss.vx = -690f * mult
                    boss.vy = 190f
                    triggerShake(0.24f, 8.5f)
                    spawnDirectionalBurst(boss.x + boss.width * 0.7f, boss.y + boss.height * 0.5f, Color.rgb(255, 120, 40), 18, 1f, -0.2f, 0.5f, 150f, 320f)
                    boss.vy = 190f
                }
            }
            DragonAttackPhase.SWOOP_CHARGE -> {
                boss.x = max(140f, boss.x + boss.vx * dt)
                boss.y = min(475f, boss.y + boss.vy * dt)
                if (boss.phaseTimer <= 0f) {
                    boss.x = 960f
                    boss.y = 420f
                    boss.vx = 0f
                    boss.vy = 0f
                    boss.phase = DragonAttackPhase.IDLE_HOVER
                    boss.phaseTimer = 1.55f
                }
            }
            DragonAttackPhase.METEOR_RAIN -> {
                if (Random.nextFloat() < 0.16f) {
                    val dropX = Random.nextFloat() * 980f + 80f
                    projectiles.add(
                        ProjectileEntity(
                            id = nextProjectileId++,
                            x = dropX,
                            y = 30f,
                            vx = -80f,
                            vy = 470f * mult,
                            radius = 20f,
                            damage = (20f + currentLevelNumber * 4f) * mult,
                            fromPlayer = false
                        )
                    triggerShake(0.12f, 3.5f)
                    spawnBurst(dropX, 30f, Color.rgb(255, 140, 40), 8, 40f, 160f, 2.5f, 5.5f, 0.2f, 0.4f, true)
                }
                }
                if (boss.phaseTimer <= 0f) {
                    boss.phase = DragonAttackPhase.IDLE_HOVER
                    boss.phaseTimer = 1.7f
                }
            }
        }

        if (overlaps(wizard.x, wizard.y, wizard.width, wizard.height, boss.x, boss.y, boss.width, boss.height)) {
            damageWizard((24f + currentLevelNumber * 5f) * mult)
        }
    }

    private fun updateProjectiles(dt: Float) {
        val iterator = projectiles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.lifeSeconds -= dt
            if (Random.nextFloat() < 0.48f) {
                val trailColor = when {
                    !p.fromPlayer -> Color.rgb(255, 80, 45)
                    p.spellType == SpellType.ARCANE_NOVA -> Color.rgb(215, 110, 255)
                    p.spellType == SpellType.METEOR_LANCE -> Color.rgb(255, 140, 40)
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

            // Impacto contra muros secretos frágiles
            var hitSolid = false
            for (plat in currentRoom.platforms) {
                if (plat.oneWay) continue
                if (plat.isSecretWall && plat.secretId != null && openedSecretIds.contains(plat.secretId)) continue

                if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, plat.x, plat.y, plat.width, plat.height)) {
                    if (p.fromPlayer && plat.isSecretWall && plat.secretId != null) {
                        openedSecretIds.add(plat.secretId)
                        score += 350
                        audio.playSecretFound()
                        haptics.pulseSecretDiscovered()
                        triggerShake(0.3f, 9f)
                        spawnBurst(plat.x + plat.width / 2f, plat.y + plat.height / 2f, Color.CYAN, 28)
                        showBanner("¡Muro arcano revelado! Pasaje secreto abierto")
                    }
                    hitSolid = true
                    val sparkColor = if (p.fromPlayer) Color.rgb(120, 240, 255) else Color.rgb(255, 120, 50)
                    spawnBurst(p.x, p.y, sparkColor, 8, 40f, 180f, 1.8f, 4.2f, 0.15f, 0.35f, true)
                    break
                }
            }
            if (hitSolid) {
                iterator.remove()
                continue
            }

            if (p.fromPlayer) {
                var consumed = false
                for (enemy in currentRoom.enemies) {
                    if (!enemy.alive) continue
                    if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, enemy.x, enemy.y, enemy.archetype.width, enemy.archetype.height)) {
                        // Enano bloquea disparos frontales básicos si mira hacia el jugador
                        val isFrontHit = (p.vx > 0f && !enemy.facingRight) || (p.vx < 0f && enemy.facingRight)
                        val finalDmg = if (enemy.archetype == EnemyArchetype.DWARF && isFrontHit && p.spellType == SpellType.SPARK_BOLT) {
                            p.damage * 0.25f
                        } else {
                            p.damage
                        }
                        enemy.hp -= finalDmg
                        enemy.hurtFlashTimer = 0.14f
                        audio.playHitEnemy()
                        spawnBurst(p.x, p.y, Color.YELLOW, 10)

                        if (enemy.hp <= 0f) {
                            enemy.alive = false
                            defeatedEnemyIds.add(enemy.uid)
                            score += enemy.archetype.scoreReward
                            score += enemy.archetype.scoreReward
                            wizard.arcanePower += 1
                            triggerShake(0.16f, if (enemy.archetype == EnemyArchetype.TROLL) 7.5f else 4.5f)
                            spawnBurst(enemy.x + enemy.archetype.width / 2f, enemy.y + enemy.archetype.height / 2f, Color.MAGENTA, 20)
                        }
                        if (!p.piercing) {
                            consumed = true
                            break
                        }
                    }
                }

                val boss = dragonBoss
                if (!consumed && boss != null && boss.alive) {
                    if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, boss.x, boss.y, boss.width, boss.height)) {
                        boss.hp -= p.damage
                        boss.hurtFlashTimer = 0.14f
                        audio.playHitEnemy()
                        spawnBurst(p.x, p.y, Color.rgb(255, 160, 40), 14)

                        if (boss.hp <= 0f) {
                            boss.alive = false
                            score += 1500 * currentLevelNumber
                            wizard.arcanePower += 8
                            audio.playVictory()
                            haptics.pulseSecretDiscovered()
                            triggerShake(0.6f, 15f)
                            spawnBurst(boss.x + boss.width / 2f, boss.y + boss.height / 2f, Color.rgb(255, 215, 0), 45)
                            saveCurrentProgress()
                            state = if (currentLevelNumber >= 3) GameState.PRINCESS_RESCUED else GameState.VICTORY_LEVEL
                        }
                        if (!p.piercing) consumed = true
                    }
                }

                if (consumed) iterator.remove()
            } else {
                if (overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2f, p.radius * 2f, wizard.x, wizard.y, wizard.width, wizard.height)) {
                    damageWizard(p.damage)
                    iterator.remove()
                }
            }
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
                        wizard.mana = min(wizard.maxMana, wizard.mana + item.value)
                        spawnBurst(item.x, item.y, Color.rgb(40, 230, 255), 18, 50f, 240f, 2.5f, 6f, 0.25f, 0.5f, true)
                        showBanner("+${item.value} Maná Arcano")
                    }
                    CollectibleType.HEALTH_CRYSTAL -> {
                        wizard.hp = min(wizard.maxHp, wizard.hp + item.value)
                        wizard.hp = min(wizard.maxHp, wizard.hp + item.value)
                        spawnBurst(item.x, item.y, Color.rgb(255, 60, 105), 18, 50f, 240f, 2.5f, 6f, 0.25f, 0.5f, true)
                        showBanner("+${item.value} Vitalidad")
                    }
                    CollectibleType.ARCANE_TOME_POWER -> {
                        wizard.arcanePower += item.value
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
                    CollectibleType.FATIGUE_ELIXIR -> {
                        wizard.fatigue = max(0f, wizard.fatigue - item.value)
                        wizard.mana = min(wizard.maxMana, wizard.mana + 25f)
                        wizard.mana = min(wizard.maxMana, wizard.mana + 25f)
                        spawnBurst(item.x, item.y, Color.rgb(90, 255, 160), 20, 50f, 250f, 2.5f, 6f, 0.25f, 0.5f, true)
                        showBanner("Elixir vigorizante: Fatiga reducida")
                    }
                }
            }
        }

        if (input.interactJustPressed) {
            for (portal in currentRoom.portals) {
                if (overlaps(wizard.x, wizard.y, wizard.width, wizard.height, portal.x - 16f, portal.y - 16f, portal.width + 32f, portal.height + 32f)) {
                    if (portal.requiredKeyId != null && !wizard.collectedKeys.contains(portal.requiredKeyId)) {
                        showBanner("Cerradura sellada: requiere una Llave Arcana secreta")
                        return
                    }
                    loadLevelAndRoom(currentLevelNumber, portal.targetRoomIndex, portal.spawnX, portal.spawnY)
                    if (!currentRoom.isDragonRoom) {
                        showBanner(currentRoom.name)
                    }
                    break
                }
            }
        }
    }

    private fun damageWizard(rawAmount: Float) {
        if (wizard.invulnerableTimer > 0f) return
        val mitigated = if (wizard.shieldActive) {
            spawnBurst(wizard.x + wizard.width / 2f, wizard.y + wizard.height / 2f, Color.rgb(100, 230, 255), 14, 70f, 240f, 2.5f, 5.5f, 0.2f, 0.45f, true)
            rawAmount * 0.28f
        } else rawAmount
        wizard.hp = max(0f, wizard.hp - mitigated)
        wizard.invulnerableTimer = 0.65f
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
        onComplete: (Float, Float, Float, Float, Boolean) -> Unit
    ) {
        var nx = (startX + vx * dt).coerceIn(0f, CastleLevelFactory.VIRTUAL_WIDTH - w)
        var ny = startY
        var nvx = vx
        var nvy = vy
        var grounded = false

        // Colisión horizontal
        for (plat in currentRoom.platforms) {
            if (plat.oneWay) continue
            if (plat.isSecretWall && plat.secretId != null && openedSecretIds.contains(plat.secretId)) continue
            if (overlaps(nx, ny, w, h, plat.x, plat.y, plat.width, plat.height)) {
                if (vx > 0f) nx = plat.x - w
                else if (vx < 0f) nx = plat.x + plat.width
                nvx = 0f
            }
        }

        // Colisión vertical
        val prevBottom = startY + h
        ny += vy * dt
        for (plat in currentRoom.platforms) {
            if (plat.isSecretWall && plat.secretId != null && openedSecretIds.contains(plat.secretId)) continue
            if (plat.oneWay) {
                if (vy >= 0f && prevBottom <= plat.y + 8f && overlaps(nx, ny, w, h, plat.x, plat.y, plat.width, plat.height)) {
                    ny = plat.y - h
                    nvy = 0f
                    grounded = true
                }
            } else if (overlaps(nx, ny, w, h, plat.x, plat.y, plat.width, plat.height)) {
                if (vy > 0f) {
                    ny = plat.y - h
                    nvy = 0f
                    grounded = true
                } else if (vy < 0f) {
                    ny = plat.y + plat.height
                    nvy = 0f
                }
            }
        }

        onComplete(nx, ny, nvx, nvy, grounded)
    }

    fun advanceToNextLevel() {
        val next = currentLevelNumber + 1
        wizard.hp = min(wizard.maxHp, wizard.hp + 45f)
        wizard.mana = wizard.maxMana
        wizard.fatigue = max(0f, wizard.fatigue - 40f)
        dragonRetriesLeft = 3
        loadLevelAndRoom(next, 0, 120f, 540f)
        saveCurrentProgress()
        state = GameState.PLAYING
        showBanner("Nivel $next: ${level.title}")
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
            pt.y += pt.vy * dt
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
        val baseAngle = kotlin.math.atan2(dirY.toDouble(), dirX.toDouble()).toFloat()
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
