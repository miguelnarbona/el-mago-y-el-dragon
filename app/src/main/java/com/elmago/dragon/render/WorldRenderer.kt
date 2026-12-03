

package com.elmago.dragon.render

import android.graphics.*
import com.elmago.dragon.engine.GameState
import com.elmago.dragon.engine.InputController
import com.elmago.dragon.engine.WorldEngine
import com.elmago.dragon.model.*
import com.elmago.dragon.world.CastleLevelFactory
import kotlin.math.*
import kotlin.random.Random

class WorldRenderer(
    private val engine: WorldEngine,
    private val input: InputController
) {
    companion object {
        const val TILE_SIZE = 20f
        const val GRID_COLS = 64 // 1280 / 20
        const val GRID_ROWS = 36 // 720 / 20

        const val TILE_AIR = 0
        const val TILE_GRASS = 1
        const val TILE_DIRT = 2
        const val TILE_STONE = 3
        const val TILE_MOSS_STONE = 4
        const val TILE_OBSIDIAN = 5
        const val TILE_ORE = 6
        const val TILE_STONE_BRICK = 7
        const val TILE_WOOD_PLATFORM = 8
        const val TILE_RUNIC_WALL = 9
    }

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        isDither = false
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    private val btnMenuNew = RectF()
    private val btnMenuContinue = RectF()
    private val btnMenuLeaderboard = RectF()
    private val btnOverlayPrimary = RectF()
    private val btnOverlaySecondary = RectF()
    private val btnOverlayTertiary = RectF()
    private val btnRankTabLevel = RectF()
    private val btnRankTabScore = RectF()
    private val btnRankTabPower = RectF()

    private var trailingHpRatio = 1f
    private var trailingManaRatio = 1f
    private var trailingBossHpRatio = 1f

    // Terraria-style tile map & cellular illumination buffers
    private var cachedLevelNumber = -1
    private var cachedRoomIndex = -1
    private var cachedSecretCount = -1
    private val tileGrid = IntArray(GRID_COLS * GRID_ROWS)
    private val staticLight = FloatArray(GRID_COLS * GRID_ROWS)
    private val lightR = FloatArray(GRID_COLS * GRID_ROWS)
    private val lightG = FloatArray(GRID_COLS * GRID_ROWS)
    private val lightB = FloatArray(GRID_COLS * GRID_ROWS)

    fun render(canvas: Canvas, screenW: Float, screenH: Float) {
        if (screenW <= 0f || screenH <= 0f) return

        val targetHp = (engine.wizard.hp / engine.wizard.maxHp).coerceIn(0f, 1f)
        val targetMana = (engine.wizard.mana / engine.wizard.maxMana).coerceIn(0f, 1f)
        trailingHpRatio += (targetHp - trailingHpRatio) * 0.14f
        trailingManaRatio += (targetMana - trailingManaRatio) * 0.18f

        engine.dragonBoss?.takeIf { it.alive }?.let { boss ->
            val targetBossHp = (boss.hp / boss.maxHp).coerceIn(0f, 1f)
            trailingBossHpRatio += (targetBossHp - trailingBossHpRatio) * 0.14f
        } ?: run {
            trailingBossHpRatio = 1f
        }

        canvas.save()
        val scaleX = screenW / CastleLevelFactory.VIRTUAL_WIDTH
        val scaleY = screenH / CastleLevelFactory.VIRTUAL_HEIGHT
        canvas.scale(scaleX, scaleY)

        if (engine.screenShakeTimer > 0f) {
            val mag = engine.screenShakeMagnitude
            canvas.translate(
                floor(Random.nextFloat() * mag * 2f - mag),
                floor(Random.nextFloat() * mag * 2f - mag)
            )
        }

        // Rebuild Terraria tile grid and update multi-source lighting
        ensureTileGridBuilt()
        updateDynamicLighting()

        drawRoomAtmosphere(canvas)
        drawBackgroundColumns(canvas)
        drawPlatformsAndSecrets(canvas)
        drawHazards(canvas)
        drawPortals(canvas)
        drawCollectibles(canvas)
        drawPrincessIfPresent(canvas)
        drawEnemies(canvas)
        drawDragonBoss(canvas)
        drawWizard(canvas)
        drawProjectiles(canvas)
        drawParticles(canvas)
        drawAmbientEmbers(canvas)
        drawVignetteAndFog(canvas)

        canvas.restore()

        when (engine.state) {
            GameState.MAIN_MENU -> drawMainMenuOverlay(canvas, screenW, screenH)
            GameState.PLAYING -> drawHudAndControls(canvas, screenW, screenH)
            GameState.PAUSED -> drawPauseOverlay(canvas, screenW, screenH)
            GameState.GAME_OVER -> drawGameOverOverlay(canvas, screenW, screenH)
            GameState.VICTORY_LEVEL -> drawVictoryOverlay(canvas, screenW, screenH, false)
            GameState.PRINCESS_RESCUED -> drawVictoryOverlay(canvas, screenW, screenH, true)
            GameState.LEADERBOARD -> drawLeaderboardOverlay(canvas, screenW, screenH)
            GameState.DRAGON_INTRO -> drawHudAndControls(canvas, screenW, screenH)
        }
    }

    private fun ensureTileGridBuilt() {
        val level = engine.currentLevelNumber
        val roomIdx = engine.currentRoomIndex
        val secretCount = engine.openedSecretIds.size
        if (level == cachedLevelNumber && roomIdx == cachedRoomIndex && secretCount == cachedSecretCount) return

        cachedLevelNumber = level
        cachedRoomIndex = roomIdx
        cachedSecretCount = secretCount
        tileGrid.fill(TILE_AIR)

        val room = engine.currentRoom
        for (plat in room.platforms) {
            if (plat.isSecretWall && plat.secretId != null && engine.openedSecretIds.contains(plat.secretId)) {
                continue
            }
            val startC = (floor(plat.x / TILE_SIZE).toInt()).coerceIn(0, GRID_COLS - 1)
            val endC = (floor((plat.x + plat.width - 1f) / TILE_SIZE).toInt()).coerceIn(0, GRID_COLS - 1)
            val startR = (floor(plat.y / TILE_SIZE).toInt()).coerceIn(0, GRID_ROWS - 1)
            val endR = (floor((plat.y + plat.height - 1f) / TILE_SIZE).toInt()).coerceIn(0, GRID_ROWS - 1)

            for (r in startR..endR) {
                for (c in startC..endC) {
                    val idx = r * GRID_COLS + c
                    val tile = when {
                        plat.isSecretWall -> TILE_RUNIC_WALL
                        plat.oneWay -> TILE_WOOD_PLATFORM
                        plat.y >= 580f -> {
                            if (r == startR) {
                                when (level) {
                                    1 -> TILE_GRASS
                                    2 -> TILE_MOSS_STONE
                                    else -> TILE_OBSIDIAN
                                }
                            } else if (r == startR + 1) {
                                TILE_DIRT
                            } else {
                                val hash = (c * 31 + r * 17 + level * 7) and 0x7FFFFFFF
                                if (hash % 11 == 0) TILE_ORE else if (hash % 4 == 0) TILE_STONE else TILE_DIRT
                            }
                        }
                        else -> TILE_STONE_BRICK
                    }
                    tileGrid[idx] = tile
                }
            }
        }

        // Precompute static cellular ambient light decay
        for (c in 0 until GRID_COLS) {
            var light = 0.95f
            for (r in 0 until GRID_ROWS) {
                val idx = r * GRID_COLS + c
                val t = tileGrid[idx]
                if (t != TILE_AIR && t != TILE_WOOD_PLATFORM) {
                    light *= 0.52f
                } else {
                    light = max(0.38f, light * 0.94f)
                }
                staticLight[idx] = light.coerceIn(0.18f, 1f)
            }
        }
        // 3-pass cellular blur
        for (pass in 0 until 3) {
            for (r in 1 until GRID_ROWS - 1) {
                for (c in 1 until GRID_COLS - 1) {
                    val idx = r * GRID_COLS + c
                    val avg = (staticLight[idx] * 2f +
                            staticLight[idx - 1] + staticLight[idx + 1] +
                            staticLight[idx - GRID_COLS] + staticLight[idx + GRID_COLS]) / 6f
                    staticLight[idx] = avg
                }
            }
        }
    }

    private fun updateDynamicLighting() {
        // Copy static ambient light to RGB light grids
        val ambientBaseR = 0.28f
        val ambientBaseG = 0.32f
        val ambientBaseB = 0.45f
        for (i in 0 until GRID_COLS * GRID_ROWS) {
            val amb = staticLight[i]
            lightR[i] = amb * ambientBaseR
            lightG[i] = amb * ambientBaseG
            lightB[i] = amb * ambientBaseB
        }

        fun injectLight(x: Float, y: Float, radiusTiles: Int, rCol: Float, gCol: Float, bCol: Float, intensity: Float) {
            val tc = (x / TILE_SIZE).toInt()
            val tr = (y / TILE_SIZE).toInt()
            val minC = max(0, tc - radiusTiles)
            val maxC = min(GRID_COLS - 1, tc + radiusTiles)
            val minR = max(0, tr - radiusTiles)
            val maxR = min(GRID_ROWS - 1, tr + radiusTiles)
            val radF = radiusTiles.toFloat()
            for (r in minR..maxR) {
                for (c in minC..maxC) {
                    val d = hypot((c - tc).toFloat(), (r - tr).toFloat())
                    if (d <= radF) {
                        val falloff = (1f - d / radF) * intensity
                        val idx = r * GRID_COLS + c
                        lightR[idx] = min(1f, lightR[idx] + rCol * falloff)
                        lightG[idx] = min(1f, lightG[idx] + gCol * falloff)
                        lightB[idx] = min(1f, lightB[idx] + bCol * falloff)
                    }
                }
            }
        }

        val room = engine.currentRoom
        for (torch in room.torches) {
            val flicker = sin(engine.worldTime * 14f + torch.x * 0.08f) * 0.12f
            val pwr = (0.95f + flicker).coerceIn(0.6f, 1.2f)
            if (torch.isArcaneBlue) {
                injectLight(torch.x, torch.y, 8, 0.25f, 0.85f, 1f, pwr)
            } else {
                injectLight(torch.x, torch.y, 8, 1f, 0.68f, 0.22f, pwr)
            }
        }

        // Wizard lantern light
        val w = engine.wizard
        injectLight(w.x + w.width * 0.5f, w.y + w.height * 0.4f, 6, 0.55f, 0.85f, 1f, 0.85f)

        // Dynamic projectile glow
        for (p in engine.projectiles) {
            if (p.fromPlayer) {
                when (p.spellType) {
                    SpellType.METEOR_LANCE -> injectLight(p.x, p.y, 7, 1f, 0.55f, 0.15f, 0.95f)
                    SpellType.ARCANE_NOVA -> injectLight(p.x, p.y, 8, 0.85f, 0.35f, 1f, 1f)
                    else -> injectLight(p.x, p.y, 6, 0.35f, 0.92f, 1f, 0.85f)
                }
            } else {
                injectLight(p.x, p.y, 6, 1f, 0.28f, 0.15f, 0.9f)
            }
        }
    }

    private fun drawRoomAtmosphere(canvas: Canvas) {
        val vw = CastleLevelFactory.VIRTUAL_WIDTH
        val vh = CastleLevelFactory.VIRTUAL_HEIGHT
        val level = engine.currentLevelNumber

        // Stepped pixel sky / background cave gradient
        val bands = 18
        val bandH = vh / bands
        val topColor = when (level) {
            1 -> intArrayOf(16, 20, 38)
            2 -> intArrayOf(26, 14, 42)
            else -> intArrayOf(38, 12, 18)
        }
        val botColor = when (level) {
            1 -> intArrayOf(8, 6, 16)
            2 -> intArrayOf(12, 8, 22)
            else -> intArrayOf(18, 6, 8)
        }
        for (b in 0 until bands) {
            val t = b.toFloat() / bands
            val r = (topColor[0] + (botColor[0] - topColor[0]) * t).toInt()
            val g = (topColor[1] + (botColor[1] - topColor[1]) * t).toInt()
            val bl = (topColor[2] + (botColor[2] - topColor[2]) * t).toInt()
            paint.color = Color.rgb(r, g, bl)
            canvas.drawRect(0f, floor(b * bandH), vw, floor((b + 1) * bandH), paint)
        }

        // Terraria deep parallax cavern backdrop (repeating pixel mountain teeth)
        val camX = engine.wizard.x * 0.08f
        paint.color = Color.argb(45, 12, 10, 24)
        var px = - (camX % 40f) - 40f
        while (px < vw + 40f) {
            val toothH = 140f + sin(px * 0.03f) * 45f
            canvas.drawRect(px, vh - toothH, px + 26f, vh, paint)
            px += 30f
        }

        // Distant pixel stained-glass gothic lancets
        val winParallax = -(engine.wizard.x * 0.12f)
        for (i in -1..6) {
            val wx = floor(i * 300f + winParallax)
            val wy = 60f
            val ww = 80f
            val wh = 240f
            // Dark stone lancet outline
            paint.color = Color.argb(120, 8, 6, 16)
            canvas.drawRect(wx - 4f, wy - 4f, wx + ww + 4f, wy + wh + 4f, paint)
            // Pixel stained mosaic blocks
            for (pyi in 0 until 12) {
                for (pxi in 0 until 4) {
                    val bx = wx + pxi * 20f
                    val by = wy + pyi * 20f
                    val cVal = (pxi * 7 + pyi * 13 + level) % 4
                    paint.color = when (cVal) {
                        0 -> Color.argb(85, 45, 120, 235)
                        1 -> Color.argb(85, 185, 65, 220)
                        2 -> Color.argb(85, 65, 215, 230)
                        else -> Color.argb(85, 240, 165, 45)
                    }
                    canvas.drawRect(bx, by, bx + 18f, by + 18f, paint)
                }
            }
        }
    }

    private fun drawBackgroundColumns(canvas: Canvas) {
        val vh = CastleLevelFactory.VIRTUAL_HEIGHT
        val colParallax = -(engine.wizard.x * 0.18f)
        for (i in -1..5) {
            val px = floor(i * 380f + colParallax + 40f)
            val pw = 40f
            // Main pillar body with pixel bricks
            paint.color = Color.argb(70, 14, 12, 26)
            canvas.drawRect(px, 0f, px + pw, vh, paint)
            paint.color = Color.argb(45, 110, 125, 180)
            canvas.drawRect(px + 2f, 0f, px + 6f, vh, paint)
            paint.color = Color.argb(80, 4, 3, 10)
            canvas.drawRect(px + pw - 6f, 0f, px + pw, vh, paint)
            // Horizontal mortar seams
            var my = 0f
            while (my < vh) {
                canvas.drawRect(px, my, px + pw, my + 2f, paint)
                my += 20f
            }
        }
    }

    private fun drawPlatformsAndSecrets(canvas: Canvas) {
        // Render the 64x36 Terraria tile grid with autotiling & cellular illumination
        for (r in 0 until GRID_ROWS) {
            for (c in 0 until GRID_COLS) {
                val idx = r * GRID_COLS + c
                val tile = tileGrid[idx]
                if (tile == TILE_AIR) continue

                val x = c * TILE_SIZE
                val y = r * TILE_SIZE
                val lr = lightR[idx]
                val lg = lightG[idx]
                val lb = lightB[idx]

                // Neighbor check for 4-bit autotiling
                val hasTop = r > 0 && tileGrid[idx - GRID_COLS] != TILE_AIR && tileGrid[idx - GRID_COLS] != TILE_WOOD_PLATFORM
                val hasBottom = r < GRID_ROWS - 1 && tileGrid[idx + GRID_COLS] != TILE_AIR && tileGrid[idx + GRID_COLS] != TILE_WOOD_PLATFORM
                val hasLeft = c > 0 && tileGrid[idx - 1] != TILE_AIR && tileGrid[idx - 1] != TILE_WOOD_PLATFORM
                val hasRight = c < GRID_COLS - 1 && tileGrid[idx + 1] != TILE_AIR && tileGrid[idx + 1] != TILE_WOOD_PLATFORM

                fun applyLighting(baseR: Int, baseG: Int, baseB: Int): Int {
                    val finR = (baseR * lr).toInt().coerceIn(10, 255)
                    val finG = (baseG * lg).toInt().coerceIn(10, 255)
                    val finB = (baseB * lb).toInt().coerceIn(10, 255)
                    return Color.rgb(finR, finG, finB)
                }

                when (tile) {
                    TILE_GRASS -> {
                        // Terraria classic Dirt Block with Top Grass & Overhang pixel blades
                        paint.color = applyLighting(134, 88, 52) // Dirt base
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        // Dirt flecks
                        paint.color = applyLighting(98, 62, 36)
                        canvas.drawRect(x + 3f, y + 10f, x + 7f, y + 14f, paint)
                        canvas.drawRect(x + 12f, y + 12f, x + 16f, y + 16f, paint)
                        // Grass crust on top
                        paint.color = applyLighting(42, 172, 54)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 6f, paint)
                        paint.color = applyLighting(78, 218, 86)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                        // Overhang blades
                        val seed = (c * 7) % 5
                        paint.color = applyLighting(36, 142, 45)
                        canvas.drawRect(x + seed * 2f, y + 6f, x + seed * 2f + 4f, y + 9f, paint)
                        canvas.drawRect(x + 11f, y + 6f, x + 14f, y + 8f, paint)
                    }
                    TILE_MOSS_STONE -> {
                        paint.color = applyLighting(75, 82, 85)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(46, 138, 92)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 5f, paint)
                        paint.color = applyLighting(72, 192, 124)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                    }
                    TILE_OBSIDIAN -> {
                        paint.color = applyLighting(28, 22, 36)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(72, 45, 95)
                        canvas.drawRect(x + 2f, y + 2f, x + 7f, y + 7f, paint)
                        canvas.drawRect(x + 11f, y + 9f, x + 17f, y + 15f, paint)
                        paint.color = applyLighting(195, 42, 28)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                    }
                    TILE_DIRT -> {
                        paint.color = applyLighting(134, 88, 52)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(98, 62, 36)
                        canvas.drawRect(x + 2f, y + 3f, x + 6f, y + 7f, paint)
                        canvas.drawRect(x + 10f, y + 9f, x + 15f, y + 14f, paint)
                    }
                    TILE_STONE -> {
                        paint.color = applyLighting(86, 90, 96)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(60, 64, 70)
                        canvas.drawRect(x + 2f, y + 3f, x + 9f, y + 10f, paint)
                    }
                    TILE_ORE -> {
                        paint.color = applyLighting(86, 90, 96)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        // Glowing sapphire/gold vein sparkle
                        paint.color = applyLighting(60, 215, 255)
                        canvas.drawRect(x + 4f, y + 4f, x + 8f, y + 8f, paint)
                        canvas.drawRect(x + 10f, y + 10f, x + 15f, y + 15f, paint)
                        paint.color = Color.WHITE
                        canvas.drawRect(x + 5f, y + 5f, x + 7f, y + 7f, paint)
                    }
                    TILE_STONE_BRICK -> {
                        // Terraria Gray Brick block with mortar lines
                        paint.color = applyLighting(95, 96, 110)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(140, 142, 162)
                        canvas.drawRect(x + 1f, y + 1f, x + TILE_SIZE - 2f, y + 4f, paint)
                        // Mortar grid (inner 2px dark lines)
                        paint.color = applyLighting(38, 36, 48)
                        canvas.drawRect(x, y + 9f, x + TILE_SIZE, y + 11f, paint)
                        val offsetSeam = if (r % 2 == 0) 10f else 0f
                        canvas.drawRect(x + offsetSeam, y, x + offsetSeam + 2f, y + 9f, paint)
                        canvas.drawRect(x + ((offsetSeam + 10f) % 20f), y + 11f, x + ((offsetSeam + 10f) % 20f) + 2f, y + TILE_SIZE, paint)
                    }
                    TILE_WOOD_PLATFORM -> {
                        // Terraria Wood Platform with iron bracket
                        paint.color = applyLighting(145, 98, 56)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 5f, paint)
                        paint.color = applyLighting(195, 145, 85)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                        paint.color = applyLighting(55, 38, 25)
                        canvas.drawRect(x, y + 4f, x + TILE_SIZE, y + 5f, paint)
                        // Iron nail / bracket
                        paint.color = applyLighting(180, 190, 205)
                        canvas.drawRect(x + 2f, y + 1f, x + 4f, y + 3f, paint)
                        canvas.drawRect(x + TILE_SIZE - 4f, y + 1f, x + TILE_SIZE - 2f, y + 3f, paint)
                    }
                    TILE_RUNIC_WALL -> {
                        // Pulsing runic secret wall
                        paint.color = applyLighting(38, 30, 56)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        val pulse = (sin(engine.worldTime * 5f + c + r) * 0.5f + 0.5f)
                        val alpha = (120 + pulse * 135).toInt().coerceIn(0, 255)
                        paint.color = Color.argb(alpha, 70, 235, 255)
                        // Rune cross & diamond
                        canvas.drawRect(x + 9f, y + 4f, x + 11f, y + 16f, paint)
                        canvas.drawRect(x + 4f, y + 9f, x + 16f, y + 11f, paint)
                        canvas.drawRect(x + 8f, y + 8f, x + 12f, y + 12f, paint)
                    }
                }

                // Terraria 2px solid dark block edge borders on exposed sides
                if (tile != TILE_WOOD_PLATFORM) {
                    paint.color = applyLighting(22, 18, 28)
                    if (!hasTop) canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                    if (!hasBottom) canvas.drawRect(x, y + TILE_SIZE - 2f, x + TILE_SIZE, y + TILE_SIZE, paint)
                    if (!hasLeft) canvas.drawRect(x, y, x + 2f, y + TILE_SIZE, paint)
                    if (!hasRight) canvas.drawRect(x + TILE_SIZE - 2f, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                }
            }
        }

        // Terraria-style wall torches (wood stick with flickering pixel flame)
        val room = engine.currentRoom
        for (torch in room.torches) {
            val tx = floor(torch.x)
            val ty = floor(torch.y)
            // Angled wood stick
            paint.color = Color.rgb(96, 62, 34)
            canvas.drawRect(tx - 3f, ty, tx + 3f, ty + 18f, paint)
            paint.color = Color.rgb(52, 34, 18)
            canvas.drawRect(tx - 1f, ty, tx + 1f, ty + 18f, paint)
            // Pixel torch flame
            val flicker = ((engine.worldTime * 16f + tx).toInt() % 3)
            val flameH = 10f + flicker * 2f
            if (torch.isArcaneBlue) {
                paint.color = Color.rgb(35, 115, 245)
                canvas.drawRect(tx - 5f, ty - flameH, tx + 5f, ty, paint)
                paint.color = Color.rgb(115, 230, 255)
                canvas.drawRect(tx - 3f, ty - flameH + 2f, tx + 3f, ty - 2f, paint)
                paint.color = Color.WHITE
                canvas.drawRect(tx - 1f, ty - flameH + 4f, tx + 1f, ty - 4f, paint)
            } else {
                paint.color = Color.rgb(240, 75, 25)
                canvas.drawRect(tx - 5f, ty - flameH, tx + 5f, ty, paint)
                paint.color = Color.rgb(255, 205, 55)
                canvas.drawRect(tx - 3f, ty - flameH + 2f, tx + 3f, ty - 2f, paint)
                paint.color = Color.WHITE
                canvas.drawRect(tx - 1f, ty - flameH + 4f, tx + 1f, ty - 4f, paint)
            }
        }
    }

    private fun drawHazards(canvas: Canvas) {
        for (haz in engine.currentRoom.hazards) {
            val spikes = (haz.width / 16f).toInt().coerceAtLeast(1)
            val step = haz.width / spikes
            for (i in 0 until spikes) {
                val sx = floor(haz.x + i * step)
                val botY = floor(haz.y + haz.height)
                val tipX = sx + step * 0.5f
                val tipY = floor(haz.y)

                // Base wooden/stone mount
                paint.color = Color.rgb(38, 36, 46)
                canvas.drawRect(sx, botY - 4f, sx + step, botY, paint)
                // Iron spike triangle
                val spikePath = Path().apply {
                    moveTo(sx + 1f, botY - 3f)
                    lineTo(tipX, tipY)
                    lineTo(sx + step - 1f, botY - 3f)
                    close()
                }
                paint.color = Color.rgb(125, 130, 145)
                canvas.drawPath(spikePath, paint)
                // Highlight edge
                paint.color = Color.rgb(205, 215, 230)
                canvas.drawLine(sx + 1f, botY - 3f, tipX, tipY, paint)
                // Crimson blood tip
                paint.color = Color.rgb(195, 25, 35)
                canvas.drawRect(tipX - 2f, tipY, tipX + 2f, tipY + 6f, paint)
            }
        }
    }

    private fun drawPortals(canvas: Canvas) {
        textPaint.textSize = 15f
        textPaint.textAlign = Paint.Align.CENTER
        for (portal in engine.currentRoom.portals) {
            val px = floor(portal.x)
            val py = floor(portal.y)
            val pw = floor(portal.width)
            val ph = floor(portal.height)
            val locked = portal.requiredKeyId != null && !engine.wizard.collectedKeys.contains(portal.requiredKeyId)
            val frameColor = when {
                locked -> Color.rgb(195, 38, 48)
                portal.destinationType == DoorDestinationType.SECRET_ROOM -> Color.rgb(45, 220, 245)
                portal.destinationType == DoorDestinationType.DRAGON_LAIR -> Color.rgb(255, 135, 35)
                else -> Color.rgb(155, 95, 245)
            }
            // Terraria dungeon door frame
            paint.color = Color.rgb(22, 18, 32)
            canvas.drawRect(px - 4f, py - 4f, px + pw + 4f, py + ph, paint)
            paint.color = frameColor
            canvas.drawRect(px, py, px + pw, py + ph, paint)
            paint.color = Color.rgb(12, 10, 20)
            canvas.drawRect(px + 4f, py + 4f, px + pw - 4f, py + ph, paint)

            // Swirling pixel portal energy
            for (i in 0 until 8) {
                val sy = py + 8f + i * ((ph - 16f) / 8f)
                val sw = (sin(engine.worldTime * 6f + i) * 6f).toFloat()
                paint.color = frameColor
                canvas.drawRect(px + 8f - sw, sy, px + pw - 8f + sw, sy + 3f, paint)
            }

            textPaint.color = if (locked) Color.rgb(255, 140, 140) else Color.rgb(240, 245, 255)
            val labelText = if (locked) "BLOQUEADO" else portal.label
            canvas.drawText(labelText, px + pw * 0.5f, py - 10f, textPaint)
        }
    }

    private fun drawCollectibles(canvas: Canvas) {
        val bob = (sin(engine.worldTime * 6f) * 4f).toInt()
        for (item in engine.currentRoom.collectibles) {
            if (item.collected) continue
            val cx = floor(item.x)
            val cy = floor(item.y + bob)
            val (mainColor, glowColor) = when (item.type) {
                CollectibleType.MANA_ORB -> Color.rgb(45, 225, 255) to Color.rgb(180, 245, 255)
                CollectibleType.HEALTH_CRYSTAL -> Color.rgb(255, 55, 95) to Color.rgb(255, 185, 205)
                CollectibleType.ARCANE_TOME_POWER -> Color.rgb(255, 215, 55) to Color.rgb(255, 245, 175)
                CollectibleType.KEY_ARCANE -> Color.rgb(255, 235, 85) to Color.rgb(255, 255, 195)
                CollectibleType.SPELL_NOVA_SCROLL -> Color.rgb(215, 105, 255) to Color.rgb(245, 195, 255)
                CollectibleType.FATIGUE_ELIXIR -> Color.rgb(85, 245, 145) to Color.rgb(195, 255, 215)
            }
            // 16x16 Terraria inventory-item pixel sprite
            paint.color = Color.rgb(20, 16, 28) // Outer outline
            canvas.drawRect(cx - 9f, cy - 9f, cx + 9f, cy + 9f, paint)
            paint.color = mainColor
            canvas.drawRect(cx - 7f, cy - 7f, cx + 7f, cy + 7f, paint)
            paint.color = glowColor
            canvas.drawRect(cx - 4f, cy - 4f, cx + 1f, cy + 1f, paint)
            paint.color = Color.WHITE
            canvas.drawRect(cx - 3f, cy - 3f, cx - 1f, cy - 1f, paint)
        }
    }

    private fun drawPrincessIfPresent(canvas: Canvas) {
        if (!engine.currentRoom.hasPrincess) return
        val px = 1160f
        val py = 548f
        // Terraria NPC Princess sprite
        // Dark pixel boundary
        paint.color = Color.rgb(24, 18, 30)
        canvas.drawRect(px - 2f, py, px + 34f, py + 74f, paint)
        // Blonde hair
        paint.color = Color.rgb(255, 215, 65)
        canvas.drawRect(px + 4f, py + 2f, px + 28f, py + 24f, paint)
        // Golden tiara & ruby
        paint.color = Color.rgb(255, 235, 120)
        canvas.drawRect(px + 6f, py + 2f, px + 26f, py + 8f, paint)
        paint.color = Color.rgb(235, 45, 65)
        canvas.drawRect(px + 14f, py + 4f, px + 18f, py + 8f, paint)
        // Face
        paint.color = Color.rgb(255, 222, 195)
        canvas.drawRect(px + 8f, py + 12f, px + 24f, py + 24f, paint)
        // Royal pink gown
        paint.color = Color.rgb(242, 95, 168)
        canvas.drawRect(px + 4f, py + 24f, px + 28f, py + 70f, paint)
        // Gold trim hem
        paint.color = Color.rgb(255, 215, 75)
        canvas.drawRect(px + 2f, py + 64f, px + 30f, py + 70f, paint)
    }

    private fun drawWizard(canvas: Canvas) {
        val w = engine.wizard
        if (w.invulnerableTimer > 0f && ((engine.worldTime * 24f).toInt() % 2 == 0)) return

        val wx = floor(w.x)
        val wy = floor(w.y)
        val ww = floor(w.width)
        val wh = floor(w.height)
        val right = w.facingRight
        val walkBob = if (abs(w.vx) > 15f) ((engine.worldTime * 14f).toInt() % 2) * 2f else 0f

        // Terraria Archmage Sprite Geometry (32x48 pixel grid)
        // Outer dark silhouette stroke
        paint.color = Color.rgb(18, 14, 28)
        canvas.drawRect(wx - 2f, wy - 8f + walkBob, wx + ww + 2f, wy + wh, paint)

        // Flowing wizard robe
        val robeColor = if (w.isExhausted) Color.rgb(65, 72, 88) else Color.rgb(42, 105, 225)
        paint.color = robeColor
        canvas.drawRect(wx + 2f, wy + 16f + walkBob, wx + ww - 2f, wy + wh - 2f, paint)
        // Gold trim & belt
        paint.color = Color.rgb(245, 195, 55)
        canvas.drawRect(wx + 4f, wy + 26f + walkBob, wx + ww - 4f, wy + 30f + walkBob, paint)
        canvas.drawRect(wx + 2f, wy + wh - 4f, wx + ww - 2f, wy + wh, paint)

        // Face & glowing mana eyes
        paint.color = Color.rgb(255, 222, 195)
        canvas.drawRect(wx + 6f, wy + 12f + walkBob, wx + ww - 6f, wy + 22f + walkBob, paint)
        paint.color = Color.rgb(85, 235, 255)
        val eyeX = if (right) wx + ww - 8f else wx + 6f
        canvas.drawRect(eyeX, wy + 14f + walkBob, eyeX + 3f, wy + 17f + walkBob, paint)

        // White wizard beard
        paint.color = Color.rgb(240, 244, 250)
        canvas.drawRect(wx + 6f, wy + 20f + walkBob, wx + ww - 6f, wy + 32f + walkBob, paint)

        // Pointed Archmage Hat with buckle
        paint.color = Color.rgb(28, 65, 185)
        canvas.drawRect(wx - 2f, wy + 8f + walkBob, wx + ww + 2f, wy + 12f + walkBob, paint)
        canvas.drawRect(wx + 4f, wy + 2f + walkBob, wx + ww - 4f, wy + 8f + walkBob, paint)
        canvas.drawRect(wx + 8f, wy - 6f + walkBob, wx + ww - 8f, wy + 2f + walkBob, paint)
        paint.color = Color.rgb(245, 195, 55)
        canvas.drawRect(wx + 2f, wy + 7f + walkBob, wx + ww - 2f, wy + 9f + walkBob, paint)

        // Pixel Magic Staff
        val stX = if (right) wx + ww + 4f else wx - 6f
        paint.color = Color.rgb(105, 68, 38)
        canvas.drawRect(stX - 1f, wy + 4f + walkBob, stX + 2f, wy + wh, paint)
        // Head crystal orb
        paint.color = Color.rgb(75, 225, 255)
        canvas.drawRect(stX - 4f, wy - 4f + walkBob, stX + 5f, wy + 4f + walkBob, paint)
        paint.color = Color.WHITE
        canvas.drawRect(stX - 2f, wy - 2f + walkBob, stX + 1f, wy + 1f + walkBob, paint)

        // Terraria Hexagonal Barrier Shield
        if (w.shieldActive) {
            val cx = wx + ww * 0.5f
            val cy = wy + wh * 0.5f
            paint.color = Color.argb(165, 60, 220, 255)
            canvas.drawRect(cx - 28f, cy - 28f, cx + 28f, cy + 28f, paint)
            paint.color = Color.rgb(180, 245, 255)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            canvas.drawRect(cx - 30f, cy - 30f, cx + 30f, cy + 30f, paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawEnemies(canvas: Canvas) {
        for (e in engine.currentRoom.enemies) {
            if (!e.alive) continue
            val ex = floor(e.x)
            val ey = floor(e.y)
            val ew = floor(e.archetype.width)
            val eh = floor(e.archetype.height)
            val right = e.facingRight

            if (e.hurtFlashTimer > 0f) {
                paint.color = Color.WHITE
                canvas.drawRect(ex, ey, ex + ew, ey + eh, paint)
            } else {
                // Dark pixel outline
                paint.color = Color.rgb(20, 16, 28)
                canvas.drawRect(ex - 2f, ey - 2f, ex + ew + 2f, ey + eh + 2f, paint)

                when (e.archetype) {
                    EnemyArchetype.ELF -> {
                        // Forest green archer
                        paint.color = Color.rgb(38, 115, 62)
                        canvas.drawRect(ex + 2f, ey + 4f, ex + ew - 2f, ey + eh, paint)
                        paint.color = Color.rgb(240, 205, 55)
                        val eyeOff = if (right) ew - 6f else 2f
                        canvas.drawRect(ex + eyeOff, ey + 8f, ex + eyeOff + 3f, ey + 11f, paint)
                        // Wooden bow
                        val bowX = if (right) ex + ew + 2f else ex - 4f
                        paint.color = Color.rgb(125, 78, 42)
                        canvas.drawRect(bowX, ey + 2f, bowX + 3f, ey + eh - 2f, paint)
                    }
                    EnemyArchetype.DWARF -> {
                        // Iron helmet & copper armor
                        paint.color = Color.rgb(175, 185, 200)
                        canvas.drawRect(ex + 2f, ey + 2f, ex + ew - 2f, ey + 14f, paint)
                        paint.color = Color.rgb(215, 115, 42)
                        canvas.drawRect(ex + 4f, ey + 14f, ex + ew - 4f, ey + 28f, paint)
                        paint.color = Color.rgb(125, 85, 55)
                        canvas.drawRect(ex + 2f, ey + 28f, ex + ew - 2f, ey + eh, paint)
                    }
                    EnemyArchetype.TROLL -> {
                        // Bulky cavern troll with club
                        paint.color = Color.rgb(75, 115, 82)
                        canvas.drawRect(ex + 2f, ey + 2f, ex + ew - 2f, ey + eh, paint)
                        paint.color = Color.rgb(225, 45, 45)
                        val eyeOff = if (right) ew - 8f else 4f
                        canvas.drawRect(ex + eyeOff, ey + 10f, ex + eyeOff + 4f, ey + 14f, paint)
                        // Spiked club
                        val clubX = if (right) ex + ew + 2f else ex - 8f
                        paint.color = Color.rgb(95, 62, 35)
                        canvas.drawRect(clubX, ey - 6f, clubX + 6f, ey + eh - 4f, paint)
                    }
                    EnemyArchetype.WARG -> {
                        // Shadow beast hound
                        paint.color = Color.rgb(52, 38, 62)
                        canvas.drawRect(ex + 2f, ey + 6f, ex + ew - 2f, ey + eh, paint)
                        paint.color = Color.rgb(255, 215, 45)
                        val eyeOff = if (right) ew - 8f else 4f
                        canvas.drawRect(ex + eyeOff, ey + 8f, ex + eyeOff + 3f, ey + 11f, paint)
                    }
                }
            }

            // Enemy HP bar
            val barW = ew + 8f
            val barH = 5f
            val barX = ex - 4f
            val barY = ey - 12f
            val hpRatio = (e.hp / e.archetype.maxHp).coerceIn(0f, 1f)
            paint.color = Color.rgb(20, 16, 28)
            canvas.drawRect(barX - 1f, barY - 1f, barX + barW + 1f, barY + barH + 1f, paint)
            paint.color = Color.rgb(45, 42, 55)
            canvas.drawRect(barX, barY, barX + barW, barY + barH, paint)
            paint.color = Color.rgb(235, 45, 55)
            canvas.drawRect(barX, barY, barX + barW * hpRatio, barY + barH, paint)
        }
    }

    private fun drawDragonBoss(canvas: Canvas) {
        val boss = engine.dragonBoss ?: return
        if (!boss.alive) return

        val bx = floor(boss.x)
        val by = floor(boss.y)
        val bw = floor(boss.width)
        val bh = floor(boss.height)

        val isTelegraph = boss.phase == DragonAttackPhase.TELEGRAPH_BREATH || boss.phase == DragonAttackPhase.TELEGRAPH_SWOOP
        val baseColor = when {
            boss.hurtFlashTimer > 0f -> Color.WHITE
            boss.levelNumber == 1 -> Color.rgb(195, 38, 32)
            boss.levelNumber == 2 -> Color.rgb(125, 38, 195)
            else -> Color.rgb(175, 22, 65)
        }

        // Terraria Boss Giant Pixel Wyrm / Dragon
        // Heavy black outline
        paint.color = Color.rgb(18, 12, 24)
        canvas.drawRect(bx - 6f, by - 6f, bx + bw + 6f, by + bh + 6f, paint)

        // Massive main scaled body
        paint.color = baseColor
        canvas.drawRect(bx, by, bx + bw, by + bh, paint)

        // Golden underbelly scutes
        paint.color = Color.rgb(235, 175, 55)
        var scY = by + 20f
        while (scY < by + bh - 20f) {
            canvas.drawRect(bx + 12f, scY, bx + 45f, scY + 12f, paint)
            scY += 16f
        }

        // Horns & jagged spine
        paint.color = Color.rgb(42, 26, 34)
        canvas.drawRect(bx + bw - 20f, by - 24f, bx + bw, by, paint)
        canvas.drawRect(bx + bw - 48f, by - 16f, bx + bw - 32f, by, paint)

        // Glowing eyes
        paint.color = Color.rgb(255, 230, 45)
        canvas.drawRect(bx + 8f, by + 18f, bx + 18f, by + 26f, paint)
        paint.color = Color.BLACK
        canvas.drawRect(bx + 12f, by + 18f, bx + 15f, by + 26f, paint)

        // Breath telegraph maw glow
        if (isTelegraph) {
            val glowCol = if (boss.levelNumber == 2) Color.rgb(215, 85, 255) else Color.rgb(255, 140, 35)
            paint.color = glowCol
            canvas.drawRect(bx - 24f, by + bh * 0.4f, bx, by + bh * 0.7f, paint)
        }
    }

    private fun drawProjectiles(canvas: Canvas) {
        for (p in engine.projectiles) {
            val px = floor(p.x)
            val py = floor(p.y)
            val r = floor(p.radius)
            val (coreColor, glowColor) = if (p.fromPlayer) {
                when (p.spellType) {
                    SpellType.METEOR_LANCE -> Color.rgb(255, 140, 40) to Color.rgb(255, 215, 115)
                    SpellType.ARCANE_NOVA -> Color.rgb(215, 110, 255) to Color.rgb(245, 195, 255)
                    else -> Color.rgb(65, 225, 255) to Color.rgb(195, 250, 255)
                }
            } else {
                Color.rgb(255, 65, 35) to Color.rgb(255, 195, 85)
            }
            // Terraria pixel projectile
            paint.color = Color.rgb(18, 12, 24)
            canvas.drawRect(px - r - 2f, py - r - 2f, px + r + 2f, py + r + 2f, paint)
            paint.color = coreColor
            canvas.drawRect(px - r, py - r, px + r, py + r, paint)
            paint.color = glowColor
            canvas.drawRect(px - r * 0.5f, py - r * 0.5f, px + r * 0.5f, py + r * 0.5f, paint)
            paint.color = Color.WHITE
            canvas.drawRect(px - 1f, py - 1f, px + 1f, py + 1f, paint)
        }
    }

    private fun drawParticles(canvas: Canvas) {
        for (pt in engine.particles) {
            val x = floor(pt.x)
            val y = floor(pt.y)
            val size = max(2f, floor(pt.radius * 1.5f))
            paint.color = pt.color
            paint.alpha = pt.alpha
            canvas.drawRect(x, y, x + size, y + size, paint)
        }
        paint.alpha = 255
    }

    private fun drawAmbientEmbers(canvas: Canvas) {
        val vw = CastleLevelFactory.VIRTUAL_WIDTH
        val vh = CastleLevelFactory.VIRTUAL_HEIGHT
        for (i in 0..18) {
            val seed = i * 73.1f
            val ex = floor(((seed * 19f + engine.worldTime * (14f + (i % 5) * 4f)) % vw))
            val ey = floor(vh - (((seed * 31f + engine.worldTime * (28f + (i % 4) * 9f)) % vh)))
            val alpha = (95 + sin(engine.worldTime * 4f + i) * 75).toInt().coerceIn(25, 210)
            paint.color = if (i % 3 == 0) Color.argb(alpha, 110, 225, 255) else Color.argb(alpha, 255, 185, 80)
            canvas.drawRect(ex, ey, ex + 3f, ey + 3f, paint)
        }
    }

    private fun drawVignetteAndFog(canvas: Canvas) {
        val vw = CastleLevelFactory.VIRTUAL_WIDTH
        val vh = CastleLevelFactory.VIRTUAL_HEIGHT
        // Subtle stepped subterranean border tint
        paint.color = Color.argb(60, 4, 3, 10)
        canvas.drawRect(0f, 0f, vw, 4f, paint)
        canvas.drawRect(0f, vh - 4f, vw, vh, paint)
        canvas.drawRect(0f, 0f, 4f, vh, paint)
        canvas.drawRect(vw - 4f, 0f, vw, vh, paint)
    }

    private fun drawHudAndControls(canvas: Canvas, screenW: Float, screenH: Float) {
        val pad = screenW * 0.02f
        val barW = screenW * 0.22f
        val barH = screenH * 0.028f
        val w = engine.wizard
        drawStatusBar(canvas, pad, pad, barW, barH, w.hp / w.maxHp, trailingHpRatio, Color.rgb(230, 45, 65), "VIDA")
        drawStatusBar(canvas, pad, pad + barH * 1.45f, barW, barH, w.mana / w.maxMana, trailingManaRatio, Color.rgb(45, 175, 255), "MANÁ")
        drawStatusBar(canvas, pad, pad + barH * 2.9f, barW, barH, w.fatigue / 100f, w.fatigue / 100f, Color.rgb(250, 165, 40), "FATIGA")

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = screenH * 0.028f
        textPaint.color = Color.rgb(255, 235, 140)
        canvas.drawText(
            "Nv.${engine.currentLevelNumber} | Poder:${w.arcanePower} | Pts:${engine.score} | Llaves:${w.collectedKeys.size}",
            pad + barW + pad,
            pad + barH * 1.15f,
            textPaint
        )

        textPaint.color = Color.rgb(130, 235, 255)
        canvas.drawText(
            "${engine.currentRoom.name} [${w.selectedSpecialSpell.displayName}]",
            pad + barW + pad,
            pad + barH * 2.7f,
            textPaint
        )

        engine.dragonBoss?.takeIf { it.alive }?.let { boss ->
            val dW = screenW * 0.46f
            val dX = (screenW - dW) / 2f
            val dY = screenH * 0.12f
            drawStatusBar(canvas, dX, dY, dW, barH * 1.3f, boss.hp / boss.maxHp, trailingBossHpRatio, Color.rgb(255, 65, 30), boss.title)
        }

        if (engine.bannerTimer > 0f && engine.bannerMessage.isNotEmpty()) {
            val bannerW = screenW * 0.65f
            val bannerH = screenH * 0.075f
            val bx = (screenW - bannerW) / 2f
            val by = screenH * 0.19f

            paint.color = Color.argb(215, 18, 12, 32)
            canvas.drawRoundRect(bx, by, bx + bannerW, by + bannerH, 16f, 16f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.5f
            paint.color = Color.rgb(255, 215, 80)
            canvas.drawRoundRect(bx, by, bx + bannerW, by + bannerH, 16f, 16f, paint)
            paint.style = Paint.Style.FILL

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = screenH * 0.033f
            textPaint.color = Color.rgb(255, 240, 150)
            canvas.drawText(engine.bannerMessage, screenW / 2f, by + bannerH * 0.62f, textPaint)
        }

        drawTouchButton(canvas, input.btnLeft, "◄", input.moveLeftPressed)
        drawTouchButton(canvas, input.btnRight, "►", input.moveRightPressed)
        drawTouchButton(canvas, input.btnJump, "SALTO", false)
        drawTouchButton(canvas, input.btnDash, "DASH", false)
        drawTouchButton(canvas, input.btnBasicAttack, "CHISPA", false)
        drawTouchButton(canvas, input.btnSpecialSpell, "MAGIA", false)
        drawTouchButton(canvas, input.btnCycleSpell, "CAMBIAR", false)
        drawTouchButton(canvas, input.btnShield, "ESCUDO", input.shieldHeld)
        drawTouchButton(canvas, input.btnInteract, "USAR", false)
        drawTouchButton(canvas, input.btnPause, "II", false)
    }

    private fun drawStatusBar(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        ratio: Float,
        trailingRatio: Float,
        color: Int,
        label: String
    ) {
        paint.color = Color.argb(215, 15, 12, 26)
        canvas.drawRoundRect(x - 2f, y - 2f, x + w + 2f, y + h + 2f, 8f, 8f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.argb(170, 105, 95, 140)
        canvas.drawRoundRect(x - 2f, y - 2f, x + w + 2f, y + h + 2f, 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.argb(185, 28, 24, 38)
        canvas.drawRoundRect(x, y, x + w, y + h, 6f, 6f, paint)

        val trailW = w * trailingRatio.coerceIn(0f, 1f)
        if (trailW > 0f) {
            paint.color = Color.argb(175, 255, 235, 165)
            canvas.drawRoundRect(x, y, x + trailW, y + h, 6f, 6f, paint)
        }

        val fillW = w * ratio.coerceIn(0f, 1f)
        if (fillW > 0f) {
            val barGrad = LinearGradient(
                x, y, x, y + h,
                Color.rgb(min(255, Color.red(color) + 45), min(255, Color.green(color) + 45), min(255, Color.blue(color) + 45)),
                color,
                Shader.TileMode.CLAMP
            )
            paint.shader = barGrad
            canvas.drawRoundRect(x, y, x + fillW, y + h, 6f, 6f, paint)
            paint.shader = null

            paint.color = Color.argb(95, 255, 255, 255)
            canvas.drawRect(x + 2f, y + 1f, x + fillW - 2f, y + h * 0.35f, paint)
        }

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = h * 0.78f
        textPaint.color = Color.WHITE
        canvas.drawText(label, x + 8f, y + h * 0.78f, textPaint)
    }

    private fun drawTouchButton(canvas: Canvas, rect: RectF, label: String, active: Boolean) {
        paint.color = if (active) Color.argb(185, 70, 195, 255) else Color.argb(95, 28, 32, 60)
        canvas.drawRoundRect(rect, 18f, 18f, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = if (active) 3.5f else 2f
        paint.color = if (active) Color.rgb(185, 238, 255) else Color.argb(145, 145, 180, 240)
        canvas.drawRoundRect(rect, 18f, 18f, paint)
        paint.style = Paint.Style.FILL

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = rect.height() * 0.28f
        textPaint.color = if (active) Color.BLACK else Color.WHITE
        canvas.drawText(label, rect.centerX(), rect.centerY() + textPaint.textSize * 0.35f, textPaint)
    }

    private fun drawMainMenuOverlay(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(205, 8, 6, 18)
        canvas.drawRect(0f, 0f, w, h, paint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = h * 0.088f
        textPaint.color = Color.rgb(255, 215, 85)
        canvas.drawText("EL MAGO Y EL DRAGÓN", w / 2f, h * 0.23f, textPaint)

        textPaint.textSize = h * 0.033f
        textPaint.color = Color.rgb(170, 220, 255)
        canvas.drawText(
            "Mago: ${engine.persistence.getWizardName()}  |  Récord: Nv.${engine.persistence.getBestLevel()} - ${engine.persistence.getBestScore()} pts",
            w / 2f, h * 0.32f, textPaint
        )

        val bw = w * 0.35f
        val bh = h * 0.11f
        val cx = (w - bw) / 2f

        btnMenuNew.set(cx, h * 0.41f, cx + bw, h * 0.41f + bh)
        btnMenuContinue.set(cx, h * 0.55f, cx + bw, h * 0.55f + bh)
        btnMenuLeaderboard.set(cx, h * 0.69f, cx + bw, h * 0.69f + bh)

        drawMenuButton(canvas, btnMenuNew, "NUEVA AVENTURA", Color.rgb(55, 125, 235))
        drawMenuButton(canvas, btnMenuContinue, if (engine.persistence.hasSavedGame()) "CONTINUAR PARTIDA" else "SIN PARTIDA GUARDADA", Color.rgb(55, 175, 125))
        drawMenuButton(canvas, btnMenuLeaderboard, "RANKING DE ARCHIMAGOS", Color.rgb(155, 85, 215))
    }

    private fun drawPauseOverlay(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(205, 10, 8, 24)
        canvas.drawRect(0f, 0f, w, h, paint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = h * 0.075f
        textPaint.color = Color.WHITE
        canvas.drawText("JUEGO EN PAUSA", w / 2f, h * 0.24f, textPaint)

        val bw = w * 0.36f
        val bh = h * 0.11f
        val cx = (w - bw) / 2f

        btnOverlayPrimary.set(cx, h * 0.36f, cx + bw, h * 0.36f + bh)
        btnOverlaySecondary.set(cx, h * 0.50f, cx + bw, h * 0.50f + bh)
        btnOverlayTertiary.set(cx, h * 0.64f, cx + bw, h * 0.64f + bh)

        drawMenuButton(canvas, btnOverlayPrimary, "REANUDAR", Color.rgb(55, 130, 235))
        drawMenuButton(canvas, btnOverlaySecondary, "SALVAR PARTIDA Y SINCRONIZAR", Color.rgb(55, 180, 120))
        drawMenuButton(canvas, btnOverlayTertiary, "MENÚ PRINCIPAL", Color.rgb(185, 65, 75))
    }

    private fun drawGameOverOverlay(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(215, 24, 6, 12)
        canvas.drawRect(0f, 0f, w, h, paint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = h * 0.075f
        textPaint.color = Color.rgb(255, 85, 85)
        canvas.drawText("EL MAGO HA CAÍDO", w / 2f, h * 0.25f, textPaint)

        val inDragonRoom = engine.currentRoom.isDragonRoom
        textPaint.textSize = h * 0.034f
        textPaint.color = Color.WHITE
        val subtitle = if (inDragonRoom) {
            "Reintentos ante el Dragón restantes: ${engine.dragonRetriesLeft} (cada reintento reduce tu poder)"
        } else {
            "Administra tu maná y evita la fatiga antes de enfrentar al Dragón"
        }
        canvas.drawText(subtitle, w / 2f, h * 0.34f, textPaint)

        val bw = w * 0.38f
        val bh = h * 0.11f
        val cx = (w - bw) / 2f

        btnOverlayPrimary.set(cx, h * 0.44f, cx + bw, h * 0.44f + bh)
        btnOverlaySecondary.set(cx, h * 0.59f, cx + bw, h * 0.59f + bh)

        if (inDragonRoom && engine.dragonRetriesLeft > 0) {
            drawMenuButton(canvas, btnOverlayPrimary, "REINTENTAR DRAGÓN (${engine.dragonRetriesLeft})", Color.rgb(225, 125, 45))
        } else {
            drawMenuButton(canvas, btnOverlayPrimary, "CARGAR ÚLTIMO GUARDADO", Color.rgb(55, 145, 225))
        }
        drawMenuButton(canvas, btnOverlaySecondary, "VOLVER AL MENÚ", Color.rgb(145, 55, 75))
    }

    private fun drawVictoryOverlay(canvas: Canvas, w: Float, h: Float, rescuedPrincess: Boolean) {
        paint.color = Color.argb(210, 14, 10, 32)
        canvas.drawRect(0f, 0f, w, h, paint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = h * 0.072f
        textPaint.color = Color.rgb(255, 225, 95)
        canvas.drawText(
            if (rescuedPrincess) "¡PRINCESA RESCATADA! GESTA COMPLETADA" else "¡DRAGÓN GUARDIÁN DERROTADO!",
            w / 2f, h * 0.26f, textPaint
        )

        textPaint.textSize = h * 0.036f
        textPaint.color = Color.CYAN
        canvas.drawText("Puntuación: ${engine.score}  |  Poder Arcano: ${engine.wizard.arcanePower}", w / 2f, h * 0.36f, textPaint)

        val bw = w * 0.38f
        val bh = h * 0.11f
        val cx = (w - bw) / 2f

        btnOverlayPrimary.set(cx, h * 0.48f, cx + bw, h * 0.48f + bh)
        btnOverlaySecondary.set(cx, h * 0.63f, cx + bw, h * 0.63f + bh)

        drawMenuButton(
            canvas,
            btnOverlayPrimary,
            if (rescuedPrincess) "VER RANKING COMPETITIVO" else "SIGUIENTE NIVEL DEL CASTILLO",
            Color.rgb(55, 175, 120)
        )
        drawMenuButton(canvas, btnOverlaySecondary, "MENÚ PRINCIPAL", Color.rgb(75, 105, 195))
    }

    private fun drawLeaderboardOverlay(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(225, 10, 8, 22)
        canvas.drawRect(0f, 0f, w, h, paint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = h * 0.062f
        textPaint.color = Color.rgb(255, 215, 95)
        canvas.drawText("CLASIFICACIÓN DE ARCHIMAGOS", w / 2f, h * 0.13f, textPaint)

        textPaint.textSize = h * 0.026f
        textPaint.color = Color.CYAN
        canvas.drawText(engine.leaderboardService.statusMessage, w / 2f, h * 0.19f, textPaint)

        val tabW = w * 0.22f
        val tabH = h * 0.075f
        btnRankTabLevel.set(w * 0.16f, h * 0.23f, w * 0.16f + tabW, h * 0.23f + tabH)
        btnRankTabScore.set(w * 0.39f, h * 0.23f, w * 0.39f + tabW, h * 0.23f + tabH)
        btnRankTabPower.set(w * 0.62f, h * 0.23f, w * 0.62f + tabW, h * 0.23f + tabH)

        drawMenuButton(canvas, btnRankTabLevel, "MAYOR NIVEL", if (engine.leaderboardSortMode == 0) Color.rgb(220, 145, 45) else Color.rgb(55, 65, 105))
        drawMenuButton(canvas, btnRankTabScore, "MAYOR PUNTUACIÓN", if (engine.leaderboardSortMode == 1) Color.rgb(220, 145, 45) else Color.rgb(55, 65, 105))
        drawMenuButton(canvas, btnRankTabPower, "MAYOR PODER", if (engine.leaderboardSortMode == 2) Color.rgb(220, 145, 45) else Color.rgb(55, 65, 105))

        val sorted = when (engine.leaderboardSortMode) {
            0 -> engine.leaderboardEntries.sortedByDescending { it.maxLevel }
            1 -> engine.leaderboardEntries.sortedByDescending { it.maxScore }
            else -> engine.leaderboardEntries.sortedByDescending { it.maxPower }
        }.take(6)

        var rowY = h * 0.37f
        sorted.forEachIndexed { idx, entry ->
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = h * 0.033f
            textPaint.color = if (entry.isLocalPlayer) Color.rgb(110, 255, 165) else Color.WHITE
            canvas.drawText(
                "#${idx + 1}  ${entry.wizardName}   |   Nv.${entry.maxLevel}   |   ${entry.maxScore} pts   |   Poder ${entry.maxPower}",
                w * 0.18f,
                rowY,
                textPaint
            )
            rowY += h * 0.072f
        }

        val bw = w * 0.28f
        val bh = h * 0.09f
        btnOverlayPrimary.set((w - bw) / 2f, h * 0.84f, (w + bw) / 2f, h * 0.84f + bh)
        drawMenuButton(canvas, btnOverlayPrimary, "VOLVER", Color.rgb(75, 110, 205))
    }

    private fun drawMenuButton(canvas: Canvas, rect: RectF, text: String, bgColor: Int) {
        paint.color = bgColor
        canvas.drawRoundRect(rect, 16f, 16f, paint)

        paint.color = Color.argb(60, 255, 255, 255)
        canvas.drawRoundRect(rect.left + 2f, rect.top + 2f, rect.right - 2f, rect.top + rect.height() * 0.35f, 14f, 14f, paint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = rect.height() * 0.34f
        textPaint.color = Color.WHITE
        canvas.drawText(text, rect.centerX(), rect.centerY() + textPaint.textSize * 0.35f, textPaint)
    }

    fun handleOverlayTap(x: Float, y: Float, w: Float, h: Float) {
        when (engine.state) {
            GameState.MAIN_MENU -> {
                when {
                    btnMenuNew.contains(x, y) -> engine.startNewGame()
                    btnMenuContinue.contains(x, y) -> engine.continueSavedGame()
                    btnMenuLeaderboard.contains(x, y) -> {
                        engine.refreshLeaderboard()
                        engine.state = GameState.LEADERBOARD
                    }
                }
            }
            GameState.PAUSED -> {
                when {
                    btnOverlayPrimary.contains(x, y) -> engine.state = GameState.PLAYING
                    btnOverlaySecondary.contains(x, y) -> engine.saveCurrentProgress()
                    btnOverlayTertiary.contains(x, y) -> engine.state = GameState.MAIN_MENU
                }
            }
            GameState.GAME_OVER -> {
                when {
                    btnOverlayPrimary.contains(x, y) -> {
                        if (engine.currentRoom.isDragonRoom && engine.dragonRetriesLeft > 0) {
                            engine.retryDragonBoss()
                        } else {
                            engine.continueSavedGame()
                        }
                    }
                    btnOverlaySecondary.contains(x, y) -> engine.state = GameState.MAIN_MENU
                }
            }
            GameState.VICTORY_LEVEL -> {
                when {
                    btnOverlayPrimary.contains(x, y) -> engine.advanceToNextLevel()
                    btnOverlaySecondary.contains(x, y) -> engine.state = GameState.MAIN_MENU
                }
            }
            GameState.PRINCESS_RESCUED -> {
                when {
                    btnOverlayPrimary.contains(x, y) -> {
                        engine.refreshLeaderboard()
                        engine.state = GameState.LEADERBOARD
                    }
                    btnOverlaySecondary.contains(x, y) -> engine.state = GameState.MAIN_MENU
                }
            }
            GameState.LEADERBOARD -> {
                when {
                    btnRankTabLevel.contains(x, y) -> engine.leaderboardSortMode = 0
                    btnRankTabScore.contains(x, y) -> engine.leaderboardSortMode = 1
                    btnRankTabPower.contains(x, y) -> engine.leaderboardSortMode = 2
                    btnOverlayPrimary.contains(x, y) -> engine.state = GameState.MAIN_MENU
                }
            }
            else -> {}
        }
    }
}

