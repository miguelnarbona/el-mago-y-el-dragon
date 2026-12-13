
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

        const val WALL_NONE = 0
        const val WALL_STONE_BRICK = 1
        const val WALL_DUNGEON_TILE = 2
        const val WALL_OBSIDIAN = 3
    }

    private class PixelSpriteAtlas {
        private val spriteCache = mutableMapOf<String, Bitmap>()

        fun createBitmap(w: Int, h: Int, drawer: (Canvas, Paint) -> Unit): Bitmap {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val p = Paint().apply { isAntiAlias = false }
            drawer(c, p)
            return bmp
        }

        fun getOrCreateMatrix(
            key: String,
            rows: List<String>,
            palette: Map<Char, Int>,
            pixelSize: Float = 2f
        ): Bitmap {
            return spriteCache.getOrPut(key) {
                val h = rows.size
                val w = rows.maxOfOrNull { it.length } ?: 1
                val bmpW = max(1, ceil(w * pixelSize).toInt())
                val bmpH = max(1, ceil(h * pixelSize).toInt())
                createBitmap(bmpW, bmpH) { c, p ->
                    for (r in 0 until h) {
                        val line = rows[r]
                        for (col in line.indices) {
                            val ch = line[col]
                            if (ch == '.' || ch == ' ') continue
                            val color = palette[ch] ?: continue
                            p.color = color
                            c.drawRect(
                                col * pixelSize,
                                r * pixelSize,
                                (col + 1) * pixelSize,
                                (r + 1) * pixelSize,
                                p
                            )
                        }
                    }
                }
            }
        }

        fun getMirrored(key: String, source: Bitmap): Bitmap {
            return spriteCache.getOrPut("${key}_flip") {
                val m = Matrix().apply { preScale(-1f, 1f) }
                Bitmap.createBitmap(source, 0, 0, source.width, source.height, m, false)
            }
        }
    }

    private val atlas = PixelSpriteAtlas()

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        isDither = false
    }
    private val uiPaint = Paint(Paint.ANTI_ALIAS_FLAG)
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

    private data class TrailSample(val x: Float, val y: Float, val time: Float)
    private val projectileTrails = mutableMapOf<Int, ArrayDeque<TrailSample>>()

    private var cachedLevelNumber = -1
    private var cachedRoomIndex = -1
    private var cachedSecretCount = -1
    private val tileGrid = IntArray(GRID_COLS * GRID_ROWS)
    private val bgWallGrid = IntArray(GRID_COLS * GRID_ROWS)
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

        ensureTileGridBuilt()
        updateDynamicLighting()

        drawRoomAtmosphere(canvas)
        drawBackgroundColumns(canvas)
        drawBackgroundWalls(canvas)
        drawTorchHalos(canvas)

        drawPlatformsAndSecrets(canvas)
        drawTreesAndFoliage(canvas)
        drawDynamicPlatforms(canvas)
        drawWindZonesAndWallTraps(canvas)
        drawRunicPylons(canvas)
        drawHazards(canvas)
        drawPortals(canvas)
        drawCollectibles(canvas)
        drawPrincessIfPresent(canvas)
        drawEnemies(canvas)

        drawBossCrystals(canvas)
        drawDragonBoss(canvas)
        drawWizard(canvas)
        drawProjectiles(canvas)
        drawParticles(canvas)
        drawAmbientEmbers(canvas)
        drawDamageNumbers(canvas)
        drawVignetteAndFog(canvas)

        canvas.restore()

        drawRoomTransitionFade(canvas, screenW, screenH)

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

    private fun drawRoomTransitionFade(canvas: Canvas, screenW: Float, screenH: Float) {
        if (engine.roomTransitionTimer <= 0f) return
        val ratio = (engine.roomTransitionTimer / engine.roomTransitionMax).coerceIn(0f, 1f)
        val alpha = (ratio * 225f).toInt().coerceIn(0, 225)
        paint.color = Color.argb(alpha, 8, 6, 18)
        canvas.drawRect(0f, 0f, screenW, screenH, paint)

        if (engine.roomTransitionTitle.isNotEmpty() && ratio > 0.25f) {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = screenH * 0.048f
            textPaint.color = Color.argb(alpha, 255, 225, 110)
            canvas.drawText(engine.roomTransitionTitle, screenW * 0.5f, screenH * 0.5f, textPaint)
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
        projectileTrails.clear()
        tileGrid.fill(TILE_AIR)
        bgWallGrid.fill(WALL_NONE)

        val room = engine.currentRoom
        for (plat in room.platforms) {
            if (plat.isSecretWall && plat.secretId != null && engine.openedSecretIds.contains(plat.secretId)) {
                continue
            }
            if (plat.isCrumbling || plat.moveRangeX != 0f || plat.moveRangeY != 0f) {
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
                        plat.y >= 575f -> {
                            val aboveIsAir = r == 0 || tileGrid[(r - 1) * GRID_COLS + c] == TILE_AIR
                            if (r == startR && aboveIsAir) {
                                when (level) {
                                    1 -> TILE_GRASS
                                    2 -> TILE_MOSS_STONE
                                    else -> TILE_OBSIDIAN
                                }
                            } else if (r == startR + 1) {
                                if (level == 3) TILE_OBSIDIAN else TILE_DIRT
                            } else {
                                val hash = (c * 31 + r * 17 + level * 7) and 0x7FFFFFFF
                                if (hash % 9 == 0) TILE_ORE else if (hash % 3 == 0) TILE_STONE else TILE_DIRT
                            }
                        }
                        else -> TILE_STONE_BRICK
                    }
                    tileGrid[idx] = tile
                }
            }
        }

        for (r in 1 until GRID_ROWS) {
            for (c in 0 until GRID_COLS) {
                val idx = r * GRID_COLS + c
                val above = tileGrid[(r - 1) * GRID_COLS + c]
                if (tileGrid[idx] == TILE_DIRT && (above == TILE_AIR || above == TILE_WOOD_PLATFORM)) {
                    tileGrid[idx] = when (level) {
                        1 -> TILE_GRASS
                        2 -> TILE_MOSS_STONE
                        else -> TILE_OBSIDIAN
                    }
                }
            }
        }

        for (r in 4 until GRID_ROWS - 1) {
            for (c in 1 until GRID_COLS - 1) {
                val idx = r * GRID_COLS + c
                if (tileGrid[idx] == TILE_AIR) {
                    val hasGroundNearby = (r >= 20) || (c in 8..56 && r in 10..30)
                    if (hasGroundNearby) {
                        bgWallGrid[idx] = when (level) {
                            1 -> WALL_STONE_BRICK
                            2 -> WALL_DUNGEON_TILE
                            else -> WALL_OBSIDIAN
                        }
                    }
                }
            }
        }

        for (c in 0 until GRID_COLS) {
            var light = 0.96f
            for (r in 0 until GRID_ROWS) {
                val idx = r * GRID_COLS + c
                val t = tileGrid[idx]
                val w = bgWallGrid[idx]
                if (t != TILE_AIR && t != TILE_WOOD_PLATFORM) {
                    light *= 0.54f
                } else if (w != WALL_NONE) {
                    light = max(0.35f, light * 0.90f)
                } else {
                    light = max(0.44f, light * 0.96f)
                }
                staticLight[idx] = light.coerceIn(0.20f, 1f)
            }
        }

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
        val ambientBaseR = 0.34f
        val ambientBaseG = 0.38f
        val ambientBaseB = 0.52f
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
            val pwr = (1.05f + flicker).coerceIn(0.7f, 1.3f)
            if (torch.isArcaneBlue) {
                injectLight(torch.x, torch.y, 9, 0.25f, 0.88f, 1f, pwr)
            } else {
                injectLight(torch.x, torch.y, 9, 1f, 0.72f, 0.26f, pwr)
            }
        }

        val w = engine.wizard
        injectLight(w.x + w.width * 0.5f, w.y + w.height * 0.4f, 7, 0.6f, 0.88f, 1f, 0.9f)

        for (p in engine.projectiles) {
            if (p.fromPlayer) {
                when (p.spellType) {
                    SpellType.METEOR_LANCE -> injectLight(p.x, p.y, 8, 1f, 0.58f, 0.18f, 1f)
                    SpellType.ARCANE_NOVA -> injectLight(p.x, p.y, 9, 0.88f, 0.38f, 1f, 1.05f)
                    SpellType.FROST_SHARD -> injectLight(p.x, p.y, 7, 0.5f, 0.85f, 1f, 0.85f)
                    SpellType.CHAIN_LIGHTNING -> injectLight(p.x, p.y, 8, 0.95f, 0.9f, 0.3f, 1.1f)
                    else -> injectLight(p.x, p.y, 7, 0.38f, 0.94f, 1f, 0.9f)
                }
            } else {
                injectLight(p.x, p.y, 7, 1f, 0.32f, 0.18f, 0.95f)
            }
        }

        for (pylon in room.pylons) {
            val isTuned = engine.activatedPylonIds.contains(pylon.uid)
            val pwr = if (isTuned) 1.2f else 0.85f
            val (pr, pg, pb) = when (pylon.requiredSpell) {
                SpellType.METEOR_LANCE -> Triple(1f, 0.45f, 0.15f)
                SpellType.ARCANE_NOVA -> Triple(0.9f, 0.35f, 1f)
                SpellType.FROST_SHARD -> Triple(0.4f, 0.8f, 1f)
                SpellType.CHAIN_LIGHTNING -> Triple(1f, 0.9f, 0.25f)
                else -> Triple(0.25f, 0.9f, 1f)
            }
            injectLight(pylon.x, pylon.y - 16f, 8, pr, pg, pb, pwr)
        }

        for (crystal in engine.bossCrystals) {
            if (!crystal.alive) continue
            injectLight(crystal.x + 18f, crystal.y + 24f, 9, 0.35f, 0.85f, 1f, 1.15f)
        }
    }

    private fun drawRoomAtmosphere(canvas: Canvas) {
        val vw = CastleLevelFactory.VIRTUAL_WIDTH
        val vh = CastleLevelFactory.VIRTUAL_HEIGHT
        val level = engine.currentLevelNumber

        val bands = 24
        val bandH = vh / bands
        val topColor = when (level) {
            1 -> intArrayOf(14, 22, 48)
            2 -> intArrayOf(26, 12, 46)
            else -> intArrayOf(42, 10, 18)
        }
        val botColor = when (level) {
            1 -> intArrayOf(8, 10, 22)
            2 -> intArrayOf(12, 8, 24)
            else -> intArrayOf(18, 6, 10)
        }
        for (b in 0 until bands) {
            val t = b.toFloat() / bands
            val r = (topColor[0] + (botColor[0] - topColor[0]) * t).toInt()
            val g = (topColor[1] + (botColor[1] - topColor[1]) * t).toInt()
            val bl = (topColor[2] + (botColor[2] - topColor[2]) * t).toInt()
            paint.color = Color.rgb(r, g, bl)
            canvas.drawRect(0f, floor(b * bandH), vw, floor((b + 1) * bandH), paint)
        }

        val moonX = floor(980f - engine.wizard.x * 0.025f)
        val moonY = 115f
        val moonRows = listOf(
            ".......GGGGGG.......",
            ".....GGGGGGGGGG.....",
            "...GGGGMMMMMMGGGG...",
            "..GGGMMMMMMMMMMGGG..",
            ".GGGMMMMCCCCMMMMGGG.",
            ".GGMMMCCCCCCCCMMMGG.",
            "GGMMMCCCCCCCCCCMMMGG",
            "GGMMCCCCKCCCCKCCMMGG",
            "GGMMCCCKKKCCCCCCMMGG",
            "GGMMCCCCKCCCCCCCcMGG",
            "GGMMCCCCCCCCCCcKKMGG",
            "GGMMCCCCKCCCCCCcKMGG",
            "GGMMMCCCCCCCCCCMMMGG",
            ".GGMMMCCCCCCCCMMMGG.",
            ".GGGMMMMCCCCMMMMGGG.",
            "..GGGMMMMMMMMMMGGG..",
            "...GGGGMMMMMMGGGG...",
            ".....GGGGGGGGGG.....",
            ".......GGGGGG......."
        )
        val (cOuter, cMid, cCore) = when (level) {
            1 -> Triple(Color.argb(85, 175, 215, 255), Color.rgb(215, 235, 255), Color.rgb(248, 252, 255))
            2 -> Triple(Color.argb(95, 175, 110, 255), Color.rgb(210, 155, 255), Color.rgb(246, 228, 255))
            else -> Triple(Color.argb(105, 255, 70, 40), Color.rgb(255, 130, 70), Color.rgb(255, 220, 140))
        }
        val moonBmp = atlas.getOrCreateMatrix(
            "celestial_mat_l$level",
            moonRows,
            mapOf(
                'G' to cOuter,
                'M' to cMid,
                'C' to cCore,
                'K' to Color.argb(55, 20, 24, 42),
                'c' to Color.argb(35, 20, 24, 42)
            ),
            4f
        )
        canvas.drawBitmap(moonBmp, moonX - moonBmp.width * 0.5f, moonY - moonBmp.height * 0.5f, paint)

        for (s in 0 until 32) {
            val sx = floor(((s * 91f + level * 37f) % vw))
            val sy = floor(36f + ((s * 49f) % 250f))
            val twinkle = (sin(engine.worldTime * 3.8f + s * 1.5f) * 0.5f + 0.5f)
            val alpha = (60 + twinkle * 155).toInt().coerceIn(30, 225)
            paint.color = if (s % 5 == 0) Color.argb(alpha, 120, 225, 255) else Color.argb(alpha, 255, 245, 210)
            canvas.drawRect(sx, sy, sx + 2f, sy + 2f, paint)
            if (twinkle > 0.75f) {
                canvas.drawRect(sx - 1f, sy, sx + 3f, sy + 1f, paint)
                canvas.drawRect(sx, sy - 1f, sx + 1f, sy + 3f, paint)
            }
        }

        val farCamX = engine.wizard.x * 0.05f
        paint.color = Color.argb(55, 10, 12, 26)
        var fx = -(farCamX % 64f) - 64f
        while (fx < vw + 64f) {
            val peakH = 220f + sin(fx * 0.016f + level) * 70f
            canvas.drawRect(fx, vh - peakH, fx + 52f, vh, paint)
            paint.color = Color.argb(35, 255, 255, 255)
            canvas.drawRect(fx + 6f, vh - peakH, fx + 26f, vh - peakH + 8f, paint)
            paint.color = Color.argb(55, 10, 12, 26)
            fx += 56f
        }

        val camX = engine.wizard.x * 0.10f
        paint.color = Color.argb(78, 14, 14, 32)
        var px = -(camX % 48f) - 48f
        while (px < vw + 48f) {
            val toothH = 155f + sin(px * 0.030f) * 50f
            canvas.drawRect(px, vh - toothH, px + 36f, vh, paint)
            canvas.drawRect(px + 4f, vh - toothH - 8f, px + 12f, vh - toothH, paint)
            canvas.drawRect(px + 24f, vh - toothH - 8f, px + 32f, vh - toothH, paint)
            px += 40f
        }

        val winParallax = -(engine.wizard.x * 0.14f)
        for (i in -1..6) {
            val wx = floor(i * 300f + winParallax)
            val wy = 68f
            val ww = 80f
            val wh = 230f
            paint.color = Color.argb(140, 8, 6, 16)
            canvas.drawRect(wx - 4f, wy - 4f, wx + ww + 4f, wy + wh + 4f, paint)
            for (pyi in 0 until 11) {
                for (pxi in 0 until 4) {
                    val bx = wx + pxi * 20f
                    val by = wy + pyi * 20f
                    val cVal = (pxi * 7 + pyi * 13 + level) % 4
                    paint.color = when (cVal) {
                        0 -> Color.argb(98, 45, 125, 240)
                        1 -> Color.argb(98, 190, 70, 225)
                        2 -> Color.argb(98, 70, 220, 235)
                        else -> Color.argb(98, 245, 170, 50)
                    }
                    canvas.drawRect(bx, by, bx + 18f, by + 18f, paint)
                }
            }
        }
    }

    private fun drawBackgroundColumns(canvas: Canvas) {
        val vh = CastleLevelFactory.VIRTUAL_HEIGHT
        val level = engine.currentLevelNumber
        val colParallax = -(engine.wizard.x * 0.20f)
        for (i in -1..5) {
            val px = floor(i * 380f + colParallax + 40f)
            val pw = 40f
            paint.color = Color.argb(85, 16, 14, 30)
            canvas.drawRect(px, 0f, px + pw, vh, paint)
            paint.color = Color.argb(55, 115, 130, 190)
            canvas.drawRect(px + 2f, 0f, px + 6f, vh, paint)
            paint.color = Color.argb(90, 4, 3, 10)
            canvas.drawRect(px + pw - 6f, 0f, px + pw, vh, paint)
            var my = 0f
            while (my < vh) {
                canvas.drawRect(px, my, px + pw, my + 2f, paint)
                my += 20f
            }

            val bannerX = px + pw + 150f
            paint.color = Color.rgb(34, 36, 48)
            canvas.drawRect(bannerX + 10f, 38f, bannerX + 14f, 64f, paint)
            paint.color = when (level) {
                1 -> Color.argb(145, 165, 35, 45)
                2 -> Color.argb(145, 85, 45, 175)
                else -> Color.argb(145, 185, 115, 25)
            }
            canvas.drawRect(bannerX, 64f, bannerX + 24f, 132f, paint)
            canvas.drawRect(bannerX + 4f, 132f, bannerX + 20f, 148f, paint)
            paint.color = Color.argb(165, 245, 200, 75)
            canvas.drawRect(bannerX + 10f, 76f, bannerX + 14f, 120f, paint)
            canvas.drawRect(bannerX + 5f, 92f, bannerX + 19f, 96f, paint)
        }
    }

    private fun drawBackgroundWalls(canvas: Canvas) {
        for (r in 0 until GRID_ROWS) {
            for (c in 0 until GRID_COLS) {
                val idx = r * GRID_COLS + c
                val wall = bgWallGrid[idx]
                if (wall == WALL_NONE || tileGrid[idx] != TILE_AIR) continue

                val x = c * TILE_SIZE
                val y = r * TILE_SIZE
                val lr = lightR[idx] * 0.48f
                val lg = lightG[idx] * 0.48f
                val lb = lightB[idx] * 0.48f
                val cellHash = (c * 37 + r * 53 + engine.currentLevelNumber * 11) and 0x7FFFFFFF

                fun applyWallLighting(baseR: Int, baseG: Int, baseB: Int): Int {
                    val finR = (baseR * lr).toInt().coerceIn(6, 255)
                    val finG = (baseG * lg).toInt().coerceIn(6, 255)
                    val finB = (baseB * lb).toInt().coerceIn(6, 255)
                    return Color.rgb(finR, finG, finB)
                }

                when (wall) {
                    WALL_STONE_BRICK -> {
                        val shadeVar = (cellHash % 7) - 3
                        paint.color = applyWallLighting(58 + shadeVar, 60 + shadeVar, 72 + shadeVar)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyWallLighting(72, 75, 88)
                        canvas.drawRect(x + 2f, y + 1f, x + TILE_SIZE - 2f, y + 3f, paint)
                        paint.color = applyWallLighting(26, 26, 36)
                        canvas.drawRect(x, y + 9f, x + TILE_SIZE, y + 11f, paint)
                        val seam = if (r % 2 == 0) 10f else 0f
                        canvas.drawRect(x + seam, y, x + seam + 2f, y + 9f, paint)
                        if (cellHash % 7 == 0) {
                            paint.color = applyWallLighting(20, 20, 28)
                            canvas.drawRect(x + 4f, y + 3f, x + 6f, y + 7f, paint)
                            canvas.drawRect(x + 6f, y + 6f, x + 8f, y + 9f, paint)
                        }
                        if (engine.currentLevelNumber == 1 && cellHash % 11 == 0) {
                            paint.color = applyWallLighting(36, 118, 52)
                            canvas.drawRect(x + 12f, y, x + 14f, y + 12f, paint)
                            canvas.drawRect(x + 14f, y + 4f, x + 16f, y + 9f, paint)
                        }
                    }
                    WALL_DUNGEON_TILE -> {
                        val shadeVar = (cellHash % 6) - 3
                        paint.color = applyWallLighting(48 + shadeVar, 38 + shadeVar, 70 + shadeVar)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyWallLighting(22, 18, 36)
                        canvas.drawRect(x, y + 9f, x + TILE_SIZE, y + 11f, paint)
                        canvas.drawRect(x + 9f, y, x + 11f, y + TILE_SIZE, paint)
                        if (cellHash % 9 == 0) {
                            paint.color = applyWallLighting(75, 58, 115)
                            canvas.drawRect(x + 3f, y + 3f, x + 7f, y + 7f, paint)
                        }
                    }
                    else -> {
                        val shadeVar = (cellHash % 6) - 3
                        paint.color = applyWallLighting(34 + shadeVar, 22 + shadeVar, 42 + shadeVar)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        if (cellHash % 8 == 0) {
                            paint.color = applyWallLighting(130, 35, 25)
                            canvas.drawRect(x + 6f, y + 4f, x + 10f, y + 14f, paint)
                        }
                    }
                }
            }
        }
    }

    private fun drawTorchHalos(canvas: Canvas) {
        val room = engine.currentRoom
        for (torch in room.torches) {
            val flicker = sin(engine.worldTime * 12f + torch.x * 0.05f) * 6f
            val radius = 115f + flicker
            val haloColor = if (torch.isArcaneBlue) {
                Color.argb(52, 55, 210, 255)
            } else {
                Color.argb(52, 255, 155, 45)
            }
            uiPaint.shader = RadialGradient(
                torch.x, torch.y - 4f, radius,
                haloColor, Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(torch.x, torch.y - 4f, radius, uiPaint)
            uiPaint.shader = null
        }

        val wx = engine.wizard.x + engine.wizard.width * 0.5f
        val wy = engine.wizard.y + engine.wizard.height * 0.45f
        uiPaint.shader = RadialGradient(
            wx, wy, 95f,
            Color.argb(38, 110, 215, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(wx, wy, 95f, uiPaint)
        uiPaint.shader = null
    }

    private fun drawPlatformsAndSecrets(canvas: Canvas) {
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

                val hasTop = r > 0 && tileGrid[idx - GRID_COLS] != TILE_AIR && tileGrid[idx - GRID_COLS] != TILE_WOOD_PLATFORM
                val hasBottom = r < GRID_ROWS - 1 && tileGrid[idx + GRID_COLS] != TILE_AIR && tileGrid[idx + GRID_COLS] != TILE_WOOD_PLATFORM
                val hasLeft = c > 0 && tileGrid[idx - 1] != TILE_AIR && tileGrid[idx - 1] != TILE_WOOD_PLATFORM
                val hasRight = c < GRID_COLS - 1 && tileGrid[idx + 1] != TILE_AIR && tileGrid[idx + 1] != TILE_WOOD_PLATFORM

                fun applyLighting(baseR: Int, baseG: Int, baseB: Int): Int {
                    val finR = (baseR * lr).toInt().coerceIn(14, 255)
                    val finG = (baseG * lg).toInt().coerceIn(14, 255)
                    val finB = (baseB * lb).toInt().coerceIn(14, 255)
                    return Color.rgb(finR, finG, finB)
                }

                when (tile) {
                    TILE_GRASS -> {
                        paint.color = applyLighting(128, 82, 48)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(92, 58, 34)
                        canvas.drawRect(x + 3f, y + 10f, x + 7f, y + 14f, paint)
                        canvas.drawRect(x + 12f, y + 12f, x + 16f, y + 16f, paint)
                        paint.color = applyLighting(38, 168, 52)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 6f, paint)
                        paint.color = applyLighting(82, 222, 88)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                        val seed = (c * 7) % 5
                        paint.color = applyLighting(32, 142, 42)
                        canvas.drawRect(x + seed * 2f, y + 6f, x + seed * 2f + 4f, y + 9f, paint)
                        canvas.drawRect(x + 11f, y + 6f, x + 14f, y + 8f, paint)
                        if (!hasTop && (c % 2 == 0)) {
                            val sway = (sin(engine.worldTime * 3.2f + c * 0.7f) * 2f).toInt()
                            paint.color = applyLighting(50, 192, 65)
                            canvas.drawRect(x + 4f + sway, y - 6f, x + 6f + sway, y, paint)
                            canvas.drawRect(x + 12f + sway, y - 4f, x + 14f + sway, y, paint)
                            if (c % 6 == 0) {
                                paint.color = applyLighting(255, 215, 65)
                                canvas.drawRect(x + 4f + sway, y - 8f, x + 7f + sway, y - 6f, paint)
                            }
                        }
                        if (!hasBottom && (c % 4 == 1)) {
                            val vineH = 6f + ((c * 3) % 8)
                            paint.color = applyLighting(42, 155, 58)
                            canvas.drawRect(x + 8f, y + TILE_SIZE, x + 10f, y + TILE_SIZE + vineH, paint)
                        }
                    }
                    TILE_MOSS_STONE -> {
                        paint.color = applyLighting(74, 82, 88)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(44, 146, 98)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 5f, paint)
                        paint.color = applyLighting(78, 206, 138)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                        if (!hasTop && (c % 3 == 0)) {
                            paint.color = applyLighting(65, 220, 160)
                            canvas.drawRect(x + 6f, y - 5f, x + 9f, y, paint)
                        }
                    }
                    TILE_OBSIDIAN -> {
                        paint.color = applyLighting(30, 22, 40)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(78, 44, 105)
                        canvas.drawRect(x + 2f, y + 2f, x + 7f, y + 7f, paint)
                        canvas.drawRect(x + 11f, y + 9f, x + 17f, y + 15f, paint)
                        paint.color = applyLighting(210, 48, 30)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                    }
                    TILE_DIRT -> {
                        paint.color = applyLighting(128, 82, 48)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(92, 58, 34)
                        canvas.drawRect(x + 2f, y + 3f, x + 6f, y + 7f, paint)
                        canvas.drawRect(x + 10f, y + 9f, x + 15f, y + 14f, paint)
                    }
                    TILE_STONE -> {
                        paint.color = applyLighting(84, 88, 96)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(58, 62, 70)
                        canvas.drawRect(x + 2f, y + 3f, x + 9f, y + 10f, paint)
                    }
                    TILE_ORE -> {
                        paint.color = applyLighting(84, 88, 96)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        val isGold = (c + r) % 2 == 0
                        paint.color = if (isGold) applyLighting(255, 205, 55) else applyLighting(65, 225, 255)
                        canvas.drawRect(x + 4f, y + 4f, x + 8f, y + 8f, paint)
                        canvas.drawRect(x + 10f, y + 10f, x + 15f, y + 15f, paint)
                        paint.color = Color.WHITE
                        canvas.drawRect(x + 5f, y + 5f, x + 7f, y + 7f, paint)
                    }
                    TILE_STONE_BRICK -> {
                        paint.color = applyLighting(94, 96, 112)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        paint.color = applyLighting(140, 144, 164)
                        canvas.drawRect(x + 1f, y + 1f, x + TILE_SIZE - 2f, y + 4f, paint)
                        paint.color = applyLighting(36, 34, 46)
                        canvas.drawRect(x, y + 9f, x + TILE_SIZE, y + 11f, paint)
                        val offsetSeam = if (r % 2 == 0) 10f else 0f
                        canvas.drawRect(x + offsetSeam, y, x + offsetSeam + 2f, y + 9f, paint)
                        canvas.drawRect(x + ((offsetSeam + 10f) % 20f), y + 11f, x + ((offsetSeam + 10f) % 20f) + 2f, y + TILE_SIZE, paint)
                        if (!hasBottom && (c % 3 == 1)) {
                            val hangLen = 4f + ((c * 5) % 6)
                            paint.color = applyLighting(58, 64, 78)
                            canvas.drawRect(x + 8f, y + TILE_SIZE, x + 12f, y + TILE_SIZE + hangLen, paint)
                        }
                    }
                    TILE_WOOD_PLATFORM -> {
                        paint.color = applyLighting(146, 98, 54)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 6f, paint)
                        paint.color = applyLighting(200, 148, 84)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                        paint.color = applyLighting(52, 36, 24)
                        canvas.drawRect(x, y + 5f, x + TILE_SIZE, y + 6f, paint)
                        paint.color = applyLighting(180, 190, 205)
                        canvas.drawRect(x + 2f, y + 1f, x + 4f, y + 4f, paint)
                        canvas.drawRect(x + TILE_SIZE - 4f, y + 1f, x + TILE_SIZE - 2f, y + 4f, paint)
                        if (!hasLeft || !hasRight) {
                            paint.color = applyLighting(92, 60, 34)
                            canvas.drawRect(x + 8f, y + 6f, x + 12f, y + 16f, paint)
                        }
                    }
                    TILE_RUNIC_WALL -> {
                        paint.color = applyLighting(40, 30, 60)
                        canvas.drawRect(x, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                        val pulse = (sin(engine.worldTime * 5f + c + r) * 0.5f + 0.5f)
                        val alpha = (130 + pulse * 125).toInt().coerceIn(0, 255)
                        paint.color = Color.argb(alpha, 75, 240, 255)
                        canvas.drawRect(x + 9f, y + 4f, x + 11f, y + 16f, paint)
                        canvas.drawRect(x + 4f, y + 9f, x + 16f, y + 11f, paint)
                        canvas.drawRect(x + 8f, y + 8f, x + 12f, y + 12f, paint)
                    }
                }

                if (tile != TILE_WOOD_PLATFORM) {
                    paint.color = applyLighting(20, 16, 26)
                    if (!hasTop) canvas.drawRect(x, y, x + TILE_SIZE, y + 2f, paint)
                    if (!hasBottom) canvas.drawRect(x, y + TILE_SIZE - 2f, x + TILE_SIZE, y + TILE_SIZE, paint)
                    if (!hasLeft) canvas.drawRect(x, y, x + 2f, y + TILE_SIZE, paint)
                    if (!hasRight) canvas.drawRect(x + TILE_SIZE - 2f, y, x + TILE_SIZE, y + TILE_SIZE, paint)
                }
            }
        }

        val room = engine.currentRoom
        for (torch in room.torches) {
            val tx = floor(torch.x)
            val ty = floor(torch.y)
            paint.color = Color.rgb(38, 36, 44)
            canvas.drawRect(tx - 4f, ty + 4f, tx + 4f, ty + 8f, paint)
            canvas.drawLine(tx - 3f, ty + 8f, tx + 1f, ty + 16f, paint)
            paint.color = Color.rgb(96, 62, 34)
            canvas.drawRect(tx - 3f, ty, tx + 3f, ty + 18f, paint)
            paint.color = Color.rgb(52, 34, 18)
            canvas.drawRect(tx - 1f, ty, tx + 1f, ty + 18f, paint)
            val flickerFrame = ((engine.worldTime * 14f + tx * 0.1f).toInt() % 4)
            val flameH = 10f + (flickerFrame % 3) * 2f
            val sway = if (flickerFrame == 1) 1f else if (flickerFrame == 3) -1f else 0f
            if (torch.isArcaneBlue) {
                paint.color = Color.rgb(35, 115, 245)
                canvas.drawRect(tx - 5f + sway, ty - flameH, tx + 5f + sway, ty, paint)
                paint.color = Color.rgb(115, 230, 255)
                canvas.drawRect(tx - 3f + sway, ty - flameH + 2f, tx + 3f + sway, ty - 2f, paint)
                paint.color = Color.WHITE
                canvas.drawRect(tx - 1f + sway, ty - flameH + 4f, tx + 1f + sway, ty - 4f, paint)
            } else {
                paint.color = Color.rgb(240, 75, 25)
                canvas.drawRect(tx - 5f + sway, ty - flameH, tx + 5f + sway, ty, paint)
                paint.color = Color.rgb(255, 205, 55)
                canvas.drawRect(tx - 3f + sway, ty - flameH + 2f, tx + 3f + sway, ty - 2f, paint)
                paint.color = Color.WHITE
                canvas.drawRect(tx - 1f + sway, ty - flameH + 4f, tx + 1f + sway, ty - 4f, paint)
            }
        }
    }

    private fun drawTreesAndFoliage(canvas: Canvas) {
        val level = engine.currentLevelNumber
        val treeRows = listOf(
            "..........OOOOOO..........",
            "........OOHHHHHHOO........",
            "......OOHHLLLLLLHHOO......",
            ".....OHHLLLLLLLLLLHHO.....",
            "....OHLLLLLLLLLLLLLLHO....",
            "...OOHLLLLLLMMLLLLLLHOO...",
            "..OOHHLLLLMMMMMMLLLLHHOO..",
            ".OOHHHLLLMMMMMMMMLLLHHHOO.",
            ".OHHHHLLMMMMMMMMMMLLHHHHO.",
            ".OOHHHLLMMMMMMMMMMLLHHHOO.",
            "..OOHHHLLMMMMMMMMLLHHHOO..",
            "...OOHHHLLMMMMMMLLHHHOO...",
            ".....OOOHHLLMMLLHHOOO.....",
            ".......OOOOOTTOOOOO.......",
            "...........OTTO...........",
            "..........OBTTBO..........",
            "..........OTTTTO..........",
            "...........OTTO...........",
            "...........OTTO...........",
            "..........OBTTBO..........",
            "..........OTTTTO..........",
            "...........OTTO...........",
            "..........OTTTTO..........",
            ".........OOBTTBOO.........",
            "........OOOTTTTOOO........",
            ".......OOOOTTTTOOOO......."
        )
        val shrubRows = listOf(
            "....OOOOOO....",
            "..OOHHHHHHOO..",
            ".OHHLLLLLLHHO.",
            "OHLLLLMMLLLLHO",
            "OHLLLMMMMLLLHO",
            "OOHHLLMMLLHHOO",
            ".OOOOOOOOOOOO."
        )
        val (leafHi, leafMid, leafShade, barkMain, barkShade) = when (level) {
            1 -> listOf(
                Color.rgb(92, 218, 86),
                Color.rgb(46, 166, 56),
                Color.rgb(26, 108, 38),
                Color.rgb(122, 76, 42),
                Color.rgb(78, 46, 24)
            )
            2 -> listOf(
                Color.rgb(86, 215, 195),
                Color.rgb(42, 154, 158),
                Color.rgb(24, 96, 112),
                Color.rgb(86, 74, 102),
                Color.rgb(52, 42, 66)
            )
            else -> listOf(
                Color.rgb(255, 138, 52),
                Color.rgb(205, 62, 34),
                Color.rgb(126, 32, 24),
                Color.rgb(58, 44, 52),
                Color.rgb(34, 24, 30)
            )
        }
        val outline = Color.rgb(18, 14, 24)
        val treeBmp = atlas.getOrCreateMatrix(
            "env_tree_l$level",
            treeRows,
            mapOf('O' to outline, 'H' to leafHi, 'L' to leafMid, 'M' to leafShade, 'T' to barkMain, 'B' to barkShade),
            3f
        )
        val shrubBmp = atlas.getOrCreateMatrix(
            "env_shrub_l$level",
            shrubRows,
            mapOf('O' to outline, 'H' to leafHi, 'L' to leafMid, 'M' to leafShade),
            2.5f
        )

        val roomIdx = engine.currentRoomIndex
        for (c in 4 until GRID_COLS - 4) {
            val hash = (c * 29 + roomIdx * 13 + level * 19) and 0x7FFFFFFF
            if (hash % 11 != 0 && hash % 7 != 0) continue

            var surfaceRow = -1
            for (r in 6 until GRID_ROWS - 1) {
                val t = tileGrid[r * GRID_COLS + c]
                val above = tileGrid[(r - 1) * GRID_COLS + c]
                if ((t == TILE_GRASS || t == TILE_MOSS_STONE || t == TILE_OBSIDIAN) && above == TILE_AIR) {
                    surfaceRow = r
                    break
                }
            }
            if (surfaceRow == -1) continue

            var clearHeadroom = true
            for (hr in max(1, surfaceRow - 4) until surfaceRow) {
                if (tileGrid[hr * GRID_COLS + c] != TILE_AIR) {
                    clearHeadroom = false
                    break
                }
            }
            if (!clearHeadroom) continue

            val groundX = c * TILE_SIZE + TILE_SIZE * 0.5f
            val groundY = surfaceRow * TILE_SIZE
            if (hash % 11 == 0) {
                val sway = sin(engine.worldTime * 2.2f + c) * 1.2f
                canvas.drawBitmap(
                    treeBmp,
                    groundX - treeBmp.width * 0.5f + sway,
                    groundY - treeBmp.height + 2f,
                    paint
                )
            } else {
                canvas.drawBitmap(
                    shrubBmp,
                    groundX - shrubBmp.width * 0.5f,
                    groundY - shrubBmp.height + 2f,
                    paint
                )
            }
        }
    }

    private fun drawDynamicPlatforms(canvas: Canvas) {
        val room = engine.currentRoom
        room.platforms.forEachIndexed { idx, plat ->
            if (!plat.isCrumbling && plat.moveRangeX == 0f && plat.moveRangeY == 0f) return@forEachIndexed
            val b = engine.getPlatformBounds(idx, plat)
            var px = b[0]
            val py = b[1]
            val pw = b[2]
            val ph = b[3]
            val isBroken = engine.brokenPlatformRespawnTimers.containsKey(idx)
            val crumbleTimer = engine.crumblingPlatformTimers[idx] ?: 0f
            if (plat.isCrumbling) {
                if (isBroken) return@forEachIndexed
                if (crumbleTimer > 0f) {
                    val shake = sin(engine.worldTime * 48f) * 2.5f
                    px += shake
                }
            }
            paint.color = Color.rgb(18, 14, 24)
            canvas.drawRect(px - 1f, py - 1f, px + pw + 1f, py + ph + 1f, paint)
            if (plat.isCrumbling) {
                paint.color = Color.rgb(118, 92, 75)
                canvas.drawRect(px, py, px + pw, py + ph, paint)
                paint.color = Color.rgb(75, 55, 42)
                canvas.drawRect(px, py + ph - 3f, px + pw, py + ph, paint)
                if (crumbleTimer > 0f) {
                    paint.color = Color.rgb(38, 26, 20)
                    var crackX = px + 6f
                    while (crackX < px + pw - 4f) {
                        canvas.drawLine(crackX, py + 1f, crackX + 3f, py + ph - 2f, paint)
                        canvas.drawLine(crackX + 3f, py + ph - 2f, crackX + 6f, py + 3f, paint)
                        crackX += 16f
                    }
                }
            } else {
                paint.color = Color.rgb(112, 118, 136)
                canvas.drawRect(px, py, px + pw, py + ph, paint)
                paint.color = Color.rgb(165, 172, 195)
                canvas.drawRect(px + 1f, py + 1f, px + pw - 1f, py + 3f, paint)
                paint.color = Color.rgb(56, 52, 68)
                canvas.drawRect(px, py + ph - 3f, px + pw, py + ph, paint)
                val gearPulse = sin(engine.worldTime * 8f) * 0.5f + 0.5f
                paint.color = Color.argb((120 + gearPulse * 130).toInt(), 85, 225, 255)
                canvas.drawRect(px + 3f, py + ph * 0.5f - 2f, px + 7f, py + ph * 0.5f + 2f, paint)
                canvas.drawRect(px + pw - 7f, py + ph * 0.5f - 2f, px + pw - 3f, py + ph * 0.5f + 2f, paint)
            }
        }
    }

    private fun drawWindZonesAndWallTraps(canvas: Canvas) {
        val room = engine.currentRoom
        for (wz in room.windZones) {
            paint.color = Color.argb(32, 120, 220, 255)
            canvas.drawRect(wz.x, wz.y, wz.x + wz.width, wz.y + wz.height, paint)
            val particleCount = ((wz.width * wz.height) / 900f).toInt().coerceIn(4, 18)
            for (i in 0 until particleCount) {
                val seed = i * 47.3f
                val curY = wz.y + ((wz.height - ((engine.worldTime * 95f + seed * 23f) % wz.height)))
                val curX = wz.x + ((seed * 17f + sin(engine.worldTime * 5f + i) * 6f) % wz.width).coerceIn(0f, wz.width - 3f)
                val alpha = (60 + sin(engine.worldTime * 6f + i) * 50).toInt().coerceIn(30, 160)
                paint.color = Color.argb(alpha, 185, 245, 255)
                canvas.drawRect(curX, curY, curX + 2f, curY + 6f, paint)
            }
        }
        for (trap in room.wallTraps) {
            val tx = trap.x
            val ty = trap.y
            val tw = 24f
            val th = 32f
            val facingRight = trap.dirX >= 0f
            paint.color = Color.rgb(20, 16, 28)
            canvas.drawRect(tx - 1f, ty - 1f, tx + tw + 1f, ty + th + 1f, paint)
            paint.color = Color.rgb(72, 75, 88)
            canvas.drawRect(tx, ty, tx + tw, ty + th, paint)
            paint.color = Color.rgb(42, 45, 56)
            canvas.drawRect(tx + 2f, ty + 2f, tx + tw - 2f, ty + th - 2f, paint)
            val isPrimed = sin(engine.worldTime * 4f + trap.phaseOffset) > 0.5f
            paint.color = if (isPrimed) Color.rgb(255, 60, 40) else Color.rgb(180, 40, 30)
            val eyeX = if (facingRight) tx + tw - 5f else tx + 3f
            canvas.drawRect(eyeX, ty + 4f, eyeX + 2f, ty + 6f, paint)
            paint.color = Color.rgb(16, 12, 22)
            val mouthX = if (facingRight) tx + tw - 4f else tx + 1f
            canvas.drawRect(mouthX, ty + th * 0.5f - 2f, mouthX + 3f, ty + th * 0.5f + 2f, paint)
        }
    }

    private fun drawRunicPylons(canvas: Canvas) {
        for (pylon in engine.currentRoom.pylons) {
            val pw = 28f
            val ph = 44f
            val px = pylon.x - pw * 0.5f
            val py = pylon.y - ph
            val isTuned = engine.activatedPylonIds.contains(pylon.uid)
            val (runeColor, auraColor) = when (pylon.requiredSpell) {
                SpellType.METEOR_LANCE -> Color.rgb(255, 120, 45) to Color.argb(90, 255, 100, 30)
                SpellType.ARCANE_NOVA -> Color.rgb(225, 95, 255) to Color.argb(90, 210, 80, 255)
                SpellType.FROST_SHARD -> Color.rgb(90, 210, 255) to Color.argb(90, 60, 180, 255)
                SpellType.CHAIN_LIGHTNING -> Color.rgb(255, 235, 75) to Color.argb(90, 255, 220, 45)
                else -> Color.rgb(65, 225, 255) to Color.argb(90, 50, 210, 255)
            }
            paint.color = Color.rgb(18, 14, 26)
            canvas.drawRect(px - 2f, py - 2f, px + pw + 2f, py + ph + 2f, paint)
            paint.color = Color.rgb(58, 52, 74)
            canvas.drawRect(px, py, px + pw, py + ph, paint)
            paint.color = Color.rgb(88, 80, 110)
            canvas.drawRect(px + 2f, py + 2f, px + pw - 2f, py + 6f, paint)
            canvas.drawRect(px + 2f, py + ph - 6f, px + pw - 2f, py + ph - 2f, paint)
            if (isTuned) {
                val pulse = sin(engine.worldTime * 6f) * 0.5f + 0.5f
                paint.color = auraColor
                canvas.drawRect(px - 4f, py - 4f, px + pw + 4f, py + ph + 4f, paint)
                paint.color = runeColor
                val midX = px + pw * 0.5f
                val midY = py + ph * 0.5f
                val rSize = 5f + pulse * 2f
                canvas.drawRect(midX - rSize, midY - rSize, midX + rSize, midY + rSize, paint)
                paint.color = Color.WHITE
                canvas.drawRect(midX - 2f, midY - 2f, midX + 2f, midY + 2f, paint)
            } else {
                paint.color = runeColor
                val midX = px + pw * 0.5f
                val midY = py + ph * 0.5f
                canvas.drawRect(midX - 3f, midY - 6f, midX + 3f, midY + 6f, paint)
                canvas.drawRect(midX - 6f, midY - 2f, midX + 6f, midY + 2f, paint)
            }
        }
    }

    private fun drawBossCrystals(canvas: Canvas) {
        val boss = engine.dragonBoss
        val targetBoss = boss?.takeIf { it.alive }
        for (c in engine.bossCrystals) {
            if (!c.alive) continue
            val cx = c.x
            val cy = c.y
            val cw = 36f
            val ch = 48f
            val bob = sin(engine.worldTime * 5f + cx * 0.05f) * 3f
            val my = cy + bob
            val midX = cx + cw * 0.5f
            val midY = my + ch * 0.5f
            if (targetBoss != null) {
                val bx = targetBoss.x + targetBoss.width * 0.5f
                val by = targetBoss.y + targetBoss.height * 0.45f
                val jitter = sin(engine.worldTime * 32f + cx) * 2f
                paint.color = Color.argb(95, 75, 230, 255)
                paint.strokeWidth = 3f
                canvas.drawLine(midX, midY + jitter, bx, by - jitter, paint)
                paint.color = Color.WHITE
                paint.strokeWidth = 1.2f
                canvas.drawLine(midX, midY, bx, by, paint)
            }
            val crystalRows = listOf(
                ".....OO.....",
                "....OCCO....",
                "...OCWWCO...",
                "..OCCWWCCO..",
                ".OCCCWWCCCO.",
                "OCCCCWWCCCCO",
                "OCCCCWWCCCCO",
                "OCCCCWWCCCCO",
                ".OCCCWWCCCO.",
                "..OCCWWCCO..",
                "...OCWWCO...",
                "....OCCO....",
                ".....OO....."
            )
            val crysBmp = atlas.getOrCreateMatrix(
                "boss_crystal_mat",
                crystalRows,
                mapOf(
                    'O' to Color.rgb(18, 14, 28),
                    'C' to Color.rgb(45, 215, 255),
                    'W' to Color.rgb(215, 250, 255)
                ),
                3f
            )
            canvas.drawBitmap(crysBmp, cx, my, paint)
            val barW = cw + 4f
            val barH = 4f
            val hpRatio = (c.hp / c.maxHp).coerceIn(0f, 1f)
            paint.color = Color.rgb(20, 16, 28)
            canvas.drawRect(cx - 2f, my - 8f, cx - 2f + barW, my - 8f + barH, paint)
            paint.color = Color.rgb(75, 225, 255)
            canvas.drawRect(cx - 2f, my - 8f, cx - 2f + barW * hpRatio, my - 8f + barH, paint)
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
                paint.color = Color.rgb(38, 36, 46)
                canvas.drawRect(sx, botY - 4f, sx + step, botY, paint)
                val spikePath = Path().apply {
                    moveTo(sx + 1f, botY - 3f)
                    lineTo(tipX, tipY)
                    lineTo(sx + step - 1f, botY - 3f)
                    close()
                }
                paint.color = Color.rgb(125, 130, 145)
                canvas.drawPath(spikePath, paint)
                paint.color = Color.rgb(205, 215, 230)
                canvas.drawLine(sx + 1f, botY - 3f, tipX, tipY, paint)
                paint.color = Color.rgb(195, 25, 35)
                canvas.drawRect(tipX - 2f, tipY, tipX + 2f, tipY + 6f, paint)
            }
        }
    }

    private fun drawPortals(canvas: Canvas) {
        textPaint.textSize = 15f
        textPaint.textAlign = Paint.Align.CENTER
        val nearbyUid = engine.activeNearbyPortal?.uid
        for (portal in engine.currentRoom.portals) {
            val px = floor(portal.x)
            val py = floor(portal.y)
            val pw = floor(portal.width)
            val ph = floor(portal.height)
            val isNear = portal.uid == nearbyUid
            val locked = portal.requiredKeyId != null && !engine.wizard.collectedKeys.contains(portal.requiredKeyId)
            val frameColor = when {
                locked -> Color.rgb(195, 38, 48)
                isNear -> Color.rgb(255, 230, 80)
                portal.destinationType == DoorDestinationType.SECRET_ROOM -> Color.rgb(45, 220, 245)
                portal.destinationType == DoorDestinationType.DRAGON_LAIR -> Color.rgb(255, 135, 35)
                else -> Color.rgb(155, 95, 245)
            }
            paint.color = Color.rgb(22, 18, 32)
            canvas.drawRect(px - 6f, py - 6f, px + pw + 6f, py + ph, paint)
            paint.color = frameColor
            canvas.drawRect(px, py, px + pw, py + ph, paint)
            paint.color = Color.rgb(12, 10, 20)
            canvas.drawRect(px + 4f, py + 4f, px + pw - 4f, py + ph, paint)
            for (i in 0 until 8) {
                val sy = py + 8f + i * ((ph - 16f) / 8f)
                val sw = (sin(engine.worldTime * 6f + i) * 6f).toFloat()
                paint.color = frameColor
                canvas.drawRect(px + 8f - sw, sy, px + pw - 8f + sw, sy + 3f, paint)
            }
            textPaint.color = when {
                locked -> Color.rgb(255, 140, 140)
                isNear -> Color.rgb(255, 240, 120)
                else -> Color.rgb(240, 245, 255)
            }
            val labelText = when {
                locked -> "BLOQUEADO"
                isNear -> "▲ ${portal.label}"
                else -> portal.label
            }
            canvas.drawText(labelText, px + pw * 0.5f, py - 10f, textPaint)
        }
    }

    private fun drawCollectibles(canvas: Canvas) {
        val bob = (sin(engine.worldTime * 6f) * 4f).toInt()
        for (item in engine.currentRoom.collectibles) {
            if (item.collected) continue
            val cx = floor(item.x)
            val cy = floor(item.y + bob)
            val key = if (item.type == CollectibleType.RELIC_ARTIFACT) "item_mat_relic_${item.relicType?.name}" else "item_mat_${item.type.name}"

            val (rows, mc, gc) = when (item.type) {
                CollectibleType.KEY_ARCANE -> Triple(
                    listOf(
                        "...OOOO...",
                        "..OGGGGO..",
                        ".OGG..GGO.",
                        ".OGG..GGO.",
                        "..OGGGGO..",
                        "...OGGO...",
                        "...OGGO...",
                        "...OGGGO..",
                        "...OGGO...",
                        "...OGGGO..",
                        "....OO...."
                    ),
                    Color.rgb(255, 210, 55),
                    Color.rgb(255, 250, 185)
                )
                CollectibleType.ARCANE_TOME_POWER,
                CollectibleType.SPELL_NOVA_SCROLL,
                CollectibleType.SPELL_FROST_SCROLL,
                CollectibleType.SPELL_LIGHTNING_SCROLL -> {
                    val col = when (item.type) {
                        CollectibleType.SPELL_NOVA_SCROLL -> Color.rgb(215, 105, 255) to Color.rgb(245, 195, 255)
                        CollectibleType.SPELL_FROST_SCROLL -> Color.rgb(80, 215, 255) to Color.rgb(215, 245, 255)
                        CollectibleType.SPELL_LIGHTNING_SCROLL -> Color.rgb(255, 230, 50) to Color.rgb(255, 250, 180)
                        else -> Color.rgb(235, 165, 45) to Color.rgb(255, 240, 165)
                    }
                    Triple(
                        listOf(
                            "..OOOOOOO.",
                            ".OMMMMMMMO",
                            ".OMGGGGMMO",
                            ".OMMMMMMMO",
                            ".OMGGGGMMO",
                            ".OMMMMMMMO",
                            ".OMMMMMMMO",
                            "..OOOOOOO."
                        ),
                        col.first,
                        col.second
                    )
                }
                CollectibleType.FATIGUE_ELIXIR -> Triple(
                    listOf(
                        "....OO....",
                        "...OGGO...",
                        "....OO....",
                        "..OOMMOO..",
                        ".OMMMMMMO.",
                        "OMMGMMMMMO",
                        "OMMGMMMMMO",
                        ".OMMMMMMO.",
                        "..OOOOOO.."
                    ),
                    Color.rgb(75, 235, 135),
                    Color.rgb(205, 255, 220)
                )
                else -> {
                    val col = when (item.type) {
                        CollectibleType.MANA_ORB -> Color.rgb(45, 225, 255) to Color.rgb(185, 248, 255)
                        CollectibleType.HEALTH_CRYSTAL -> Color.rgb(255, 55, 95) to Color.rgb(255, 190, 210)
                        else -> when (item.relicType) {
                            RelicType.EYE_OF_THOTH -> Color.rgb(255, 195, 60) to Color.rgb(255, 240, 170)
                            RelicType.DRAGON_SCALE_AMULET -> Color.rgb(65, 185, 255) to Color.rgb(205, 240, 255)
                            RelicType.BOOTS_OF_ZEPHYR -> Color.rgb(225, 85, 255) to Color.rgb(250, 200, 255)
                            RelicType.CHRONO_CRYSTAL -> Color.rgb(255, 85, 45) to Color.rgb(255, 200, 120)
                            RelicType.VAMPIRIC_RUNE -> Color.rgb(95, 235, 160) to Color.rgb(205, 255, 230)
                            else -> Color.rgb(255, 215, 80) to Color.rgb(255, 250, 190)
                        }
                    }
                    Triple(
                        listOf(
                            "....OO....",
                            "...OMMO...",
                            "..OMGGMO..",
                            ".OMGWWGMO.",
                            "OMGGWWGGMO",
                            ".OMGGGGMO.",
                            "..OMMMMO..",
                            "...OMMO...",
                            "....OO...."
                        ),
                        col.first,
                        col.second
                    )
                }
            }

            val itemBmp = atlas.getOrCreateMatrix(
                key,
                rows,
                mapOf(
                    'O' to Color.rgb(20, 16, 28),
                    'M' to mc,
                    'G' to gc,
                    'W' to Color.WHITE
                ),
                2f
            )
            canvas.drawBitmap(itemBmp, cx - itemBmp.width * 0.5f, cy - itemBmp.height * 0.5f, paint)
        }
    }

    private fun drawPrincessIfPresent(canvas: Canvas) {
        if (!engine.currentRoom.hasPrincess) return
        val px = 1160f
        val py = 548f
        val princessRows = listOf(
            "......OO..OO..OO......",
            ".....OGGGOOOGGGGO.....",
            ".....OGGRGGOOGGGO.....",
            "....OYYYYYYYYYYYYO....",
            "...OYYYYLLLLLLYYYYO...",
            "..OYYYLLSSSSSSLLYYYO..",
            "..OYYLSSESSSSEESLYYO..",
            "..OYYLSSSSSSSSSSLYYO..",
            "..OYYYLSSSMMSSSLLYYO..",
            "...OYYYLLSSSSLLYYYO...",
            "....OYYYOOOOOOYYYO....",
            ".....OOOPPPPPPOOO.....",
            "....OOPPPWWWWPPPOO....",
            "...OOPPPPWWWWPPPPOO...",
            "..OOSPPPPPPPPPPPPSOO..",
            "..OOSPPPPDDDDPPPPSOO..",
            "...OOPPPPDDDDPPPPOO...",
            "....OPPPPDDDDPPPPO....",
            "...OPPPPPDDDDPPPPPO...",
            "...OPPPDDDDDDDDPPPO...",
            "..OPPPPDDDDDDDDPPPPO..",
            "..OPPPDDDDDDDDDDPPPO..",
            ".OPPPPDDDDDDDDDDPPPPO.",
            ".OPPPDDDDDDDDDDDDPPPO.",
            "OPPPPDDDDDDDDDDDDPPPPO",
            "OGGGGGGGGGGGGGGGGGGGGO",
            ".OOOOOOOOOOOOOOOOOOOO."
        )
        val princessBmp = atlas.getOrCreateMatrix(
            "npc_princess_mat",
            princessRows,
            mapOf(
                'O' to Color.rgb(24, 18, 32),
                'G' to Color.rgb(255, 215, 65),
                'R' to Color.rgb(235, 45, 75),
                'Y' to Color.rgb(255, 224, 82),
                'L' to Color.rgb(245, 186, 48),
                'S' to Color.rgb(255, 224, 198),
                'E' to Color.rgb(45, 138, 242),
                'M' to Color.rgb(235, 110, 130),
                'P' to Color.rgb(244, 102, 174),
                'D' to Color.rgb(198, 54, 128),
                'W' to Color.rgb(255, 245, 250)
            ),
            2.6f
        )
        val bob = sin(engine.worldTime * 3.5f) * 1.5f
        canvas.drawBitmap(princessBmp, px - 6f, py + bob, paint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 14f
        textPaint.color = Color.rgb(255, 235, 140)
        canvas.drawText(engine.level.princessName, px + 18f, py - 10f, textPaint)
    }

    private fun drawWizard(canvas: Canvas) {
        val w = engine.wizard
        if (w.invulnerableTimer > 0f && ((engine.worldTime * 24f).toInt() % 2 == 0)) return

        val wx = floor(w.x)
        val wy = floor(w.y)
        val ww = floor(w.width).toInt()
        val wh = floor(w.height).toInt()
        val right = w.facingRight
        val moving = abs(w.vx) > 15f
        val walkFrame = if (moving) ((engine.worldTime * 11f).toInt() % 4) else 0
        val stateKey = when {
            input.dashHeld -> "dash"
            input.specialSpellHeld || input.basicAttackHeld -> "cast"
            abs(w.vy) > 30f -> "jump"
            moving -> "walk_$walkFrame"
            else -> "idle"
        }
        val cacheId = "wiz_mat_${stateKey}_${w.isExhausted}"

        val legRows = when (stateKey) {
            "walk_1" -> listOf(
                "....OOBBBO.OOBBBO.....",
                "...OOBBO.....OOBBO...."
            )
            "walk_3" -> listOf(
                ".....OOBBBO.OOBBBO....",
                "....OOBBO.....OOBBO..."
            )
            "jump", "dash" -> listOf(
                "...OOBBBO...OOBBBO....",
                "..OOBBO.......OOBBO..."
            )
            else -> listOf(
                "....OOBBO...OOBBO.....",
                "....OOBBO...OOBBO....."
            )
        }

        val staffTopRows = if (stateKey == "cast") {
            listOf(
                "..........OO.......OOO",
                ".........OHHO.....OCCC",
                "........OHHHHO...OCCWC",
                ".......OHHHHHHO..OCCCW",
                "......OHHHHHHHHO..OOOT",
                ".....OOHHHHHHHHOO...OT",
                "....OOGGGGGGGGGGOO..OT"
            )
        } else {
            listOf(
                "..........OO.......OO.",
                ".........OHHO.....OCCO",
                "........OHHHHO...OCCWC",
                ".......OHHHHHHO..OCCCO",
                "......OHHHHHHHHO..OOT.",
                ".....OOHHHHHHHHOO..OT.",
                "....OOGGGGGGGGGGOO.OT."
            )
        }

        val wizardRows = staffTopRows + listOf(
            "..OOOHHHHHHHHHHHHOOOOT",
            ".OOHHHHHHHHHHHHHHHOOOT",
            "..OOOOSSSSSSSSSSOOOOOT",
            ".....OSSSSSSSSESOO..OT",
            ".....OSSSSSSSSEEOO..OT",
            ".....OSSSSSSSSSSOO.OOT",
            ".....OOWWWWWWWWOO.OSSO",
            "....OOWWWWWWWWWWOOSSOO",
            "...OORRRRRRRRRRRROOOOT",
            "..OODRRRRRRRRRRRRO..OT",
            ".OODDRRRRRRRRRRRRO..OT",
            ".OODDRRGGGGGGGGRRO..OT",
            ".OODDRRRRRRRRRRRRO..OT",
            "..OODRRRRRRRRRRRRO..OT",
            "...OORRRRRRRRRRRRO..OT",
            "....OORRRRRRRRRRO...OT",
            "....OOGGGGGGGGGGO...OT"
        ) + legRows

        val robeMain = if (w.isExhausted) Color.rgb(72, 82, 102) else Color.rgb(44, 112, 235)
        val robeDark = if (w.isExhausted) Color.rgb(46, 54, 70) else Color.rgb(26, 68, 168)
        val hatMain = if (w.isExhausted) Color.rgb(56, 64, 84) else Color.rgb(32, 76, 198)

        val wizBmp = atlas.getOrCreateMatrix(
            cacheId,
            wizardRows,
            mapOf(
                'O' to Color.rgb(18, 14, 28),
                'H' to hatMain,
                'G' to Color.rgb(248, 200, 58),
                'S' to Color.rgb(255, 222, 195),
                'E' to Color.rgb(85, 240, 255),
                'W' to Color.rgb(242, 246, 252),
                'R' to robeMain,
                'D' to robeDark,
                'T' to Color.rgb(118, 74, 42),
                'C' to Color.rgb(65, 225, 255),
                'B' to Color.rgb(74, 48, 30)
            ),
            2.15f
        )

        val finalWizBmp = if (right) wizBmp else atlas.getMirrored(cacheId, wizBmp)
        val drawOffsetX = if (right) -6f else -(finalWizBmp.width - ww - 6f)
        val drawOffsetY = -(finalWizBmp.height - wh)

        for (ai in w.afterimages) {
            paint.alpha = (ai.alpha * 160f).toInt().coerceIn(0, 255)
            val aiBmp = if (ai.facingRight) wizBmp else atlas.getMirrored(cacheId, wizBmp)
            val aiOffsetX = if (ai.facingRight) -6f else -(aiBmp.width - ww - 6f)
            canvas.drawBitmap(aiBmp, ai.x + aiOffsetX, ai.y + drawOffsetY, paint)
        }
        paint.alpha = 255

        canvas.save()
        val pivotX = wx + ww * 0.5f
        val pivotY = wy + wh
        val recoil = if (right) -w.castRecoilOffset else w.castRecoilOffset
        canvas.translate(recoil, 0f)
        canvas.scale(w.squashScaleX, w.squashScaleY, pivotX, pivotY)
        canvas.drawBitmap(finalWizBmp, wx + drawOffsetX, wy + drawOffsetY, paint)
        canvas.restore()

        if (w.shieldActive) {
            val cx = wx + w.width * 0.5f
            val cy = wy + w.height * 0.5f
            paint.color = Color.argb(65, 60, 220, 255)
            canvas.drawCircle(cx, cy, 30f, paint)
            paint.color = Color.rgb(180, 245, 255)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            canvas.drawCircle(cx, cy, 30f, paint)
            paint.style = Paint.Style.FILL
        }

        if (w.isParryWindowActive) {
            val cx = wx + w.width * 0.5f
            val cy = wy + w.height * 0.5f
            val parryPulse = sin(engine.worldTime * 24f) * 4f
            paint.color = Color.argb(190, 255, 230, 85)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            canvas.drawCircle(cx, cy, 32f + parryPulse, paint)
            paint.color = Color.argb(120, 255, 255, 200)
            paint.strokeWidth = 1.5f
            canvas.drawCircle(cx, cy, 36f + parryPulse, paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawEnemies(canvas: Canvas) {
        for (e in engine.currentRoom.enemies) {
            if (!e.alive) continue
            val ex = floor(e.x)
            val ey = floor(e.y)
            val ew = floor(e.archetype.width).toInt()
            val eh = floor(e.archetype.height).toInt()
            val right = e.facingRight
            val frame = ((engine.worldTime * 9f).toInt() % 2)
            val cacheKey = "enemy_mat_${e.archetype.name}_f$frame"

            val enemyBmp = when (e.archetype) {
                EnemyArchetype.ELF -> {
                    val rows = if (frame == 0) listOf(
                        "....OOOOOO......",
                        "...OGGGGGGO.....",
                        "..OGGSSSSGGO....",
                        ".OOGGSSEESGO....",
                        "..OOSSSSSSOO....",
                        "...OOGGGGOO..OO.",
                        "..OOGGGGGGO.OBO.",
                        ".OOSGGGGGGSOBO..",
                        ".OOSGGGGGGSOBO..",
                        "..OOGGGGGGO.OBO.",
                        "...OOBBBBO..OBO.",
                        "...OOG..GO...OO.",
                        "..OOBO..OBO.....",
                        ".OOBO....OBO...."
                    ) else listOf(
                        "....OOOOOO......",
                        "...OGGGGGGO.....",
                        "..OGGSSSSGGO....",
                        ".OOGGSSEESGO....",
                        "..OOSSSSSSOO....",
                        "...OOGGGGOO..OO.",
                        "..OOGGGGGGO.OBO.",
                        ".OOSGGGGGGSOBO..",
                        ".OOSGGGGGGSOBO..",
                        "..OOGGGGGGO.OBO.",
                        "...OOBBBBO..OBO.",
                        "....OOGGO....OO.",
                        "...OOBOOBO......",
                        "...OOBOOBO......"
                    )
                    atlas.getOrCreateMatrix(
                        cacheKey,
                        rows,
                        mapOf(
                            'O' to Color.rgb(18, 14, 24),
                            'G' to Color.rgb(42, 138, 68),
                            'S' to Color.rgb(245, 212, 182),
                            'E' to Color.rgb(250, 210, 55),
                            'B' to Color.rgb(128, 78, 40)
                        ),
                        2.5f
                    )
                }
                EnemyArchetype.DWARF -> {
                    val rows = if (frame == 0) listOf(
                        "...OOOOOOOO.....",
                        "..OHHHHHHHHO....",
                        ".OHHLLLLLLHHO...",
                        ".OHSSSSSSSSHO...",
                        ".OHSSSEESSSHO...",
                        "..OOWWWWWWWOO...",
                        ".OOWWWWWWWWWOO..",
                        "OOAAWWWWWWWAAOO.",
                        "OAAAAWWWWWAAAAOO",
                        "OAAAAAGGGAAAAAOO",
                        ".OOAAAAAAAAAOO..",
                        "..OOBBBO.OOBBBO.",
                        ".OOBBO.....OOBBO"
                    ) else listOf(
                        "...OOOOOOOO.....",
                        "..OHHHHHHHHO....",
                        ".OHHLLLLLLHHO...",
                        ".OHSSSSSSSSHO...",
                        ".OHSSSEESSSHO...",
                        "..OOWWWWWWWOO...",
                        ".OOWWWWWWWWWOO..",
                        "OOAAWWWWWWWAAOO.",
                        "OAAAAWWWWWAAAAOO",
                        "OAAAAAGGGAAAAAOO",
                        ".OOAAAAAAAAAOO..",
                        "...OOBBO.OOBBO..",
                        "...OOBBO.OOBBO.."
                    )
                    atlas.getOrCreateMatrix(
                        cacheKey,
                        rows,
                        mapOf(
                            'O' to Color.rgb(18, 14, 24),
                            'H' to Color.rgb(165, 178, 198),
                            'L' to Color.rgb(218, 228, 245),
                            'S' to Color.rgb(245, 205, 175),
                            'E' to Color.rgb(65, 215, 255),
                            'W' to Color.rgb(218, 112, 38),
                            'A' to Color.rgb(112, 122, 142),
                            'G' to Color.rgb(245, 195, 55),
                            'B' to Color.rgb(110, 72, 42)
                        ),
                        2.6f
                    )
                }
                EnemyArchetype.TROLL -> {
                    val rows = if (frame == 0) listOf(
                        ".....OOOOOOOO........",
                        "....OGGGGGGGGO.......",
                        "...OGGGEEEEGGGO......",
                        "...OGGWWGGWWGGO..OOO.",
                        "..OOGGGGGGGGGGOOOBBBO",
                        ".OOGGGGGGGGGGGGGOOBBO",
                        "OOGGGDDDDDDDDGGGGOOBO",
                        "OOGGGDDDDDDDDGGGGOOBO",
                        "OOGGGGGGGGGGGGGGGGOOO",
                        ".OOGGGGGGGGGGGGGGO...",
                        "..OOGGGGGGGGGGGGO....",
                        "..OOGGGGO.OOGGGGO....",
                        ".OOGGGO.....OOGGGO...",
                        "OOGGGO.......OOGGGO.."
                    ) else listOf(
                        ".....OOOOOOOO........",
                        "....OGGGGGGGGO.......",
                        "...OGGGEEEEGGGO......",
                        "...OGGWWGGWWGGO..OOO.",
                        "..OOGGGGGGGGGGOOOBBBO",
                        ".OOGGGGGGGGGGGGGOOBBO",
                        "OOGGGDDDDDDDDGGGGOOBO",
                        "OOGGGDDDDDDDDGGGGOOBO",
                        "OOGGGGGGGGGGGGGGGGOOO",
                        ".OOGGGGGGGGGGGGGGO...",
                        "..OOGGGGGGGGGGGGO....",
                        "...OOGGGO.OOGGGO.....",
                        "...OOGGGO.OOGGGO.....",
                        "..OOGGGO...OOGGGO...."
                    )
                    atlas.getOrCreateMatrix(
                        cacheKey,
                        rows,
                        mapOf(
                            'O' to Color.rgb(18, 14, 24),
                            'G' to Color.rgb(78, 124, 84),
                            'D' to Color.rgb(54, 88, 60),
                            'E' to Color.rgb(240, 48, 48),
                            'W' to Color.rgb(245, 238, 210),
                            'B' to Color.rgb(108, 68, 36)
                        ),
                        3.1f
                    )
                }
                EnemyArchetype.WARG -> {
                    val rows = if (frame == 0) listOf(
                        ".............OO.OO....",
                        "............OFFOFFO...",
                        "..OO.......OFFFFFFFO..",
                        ".OFFO.....OFFFEEFFFFO.",
                        "OFFFO....OFFFFFFFFFFFO",
                        ".OFFFFFFFFFFFFFFWWWWWO",
                        "..OFFFFFFFFFFFFFFFOOO.",
                        "..OFFFFFFFFFFFFFFO....",
                        "...OFFFFFOOOFFFFFO....",
                        "..OFFFO.......OFFFO...",
                        ".OFFFO.........OFFFO..",
                        "OFFFO...........OFFFO."
                    ) else listOf(
                        ".............OO.OO....",
                        "............OFFOFFO...",
                        "...OO......OFFFFFFFO..",
                        "..OFFO....OFFFEEFFFFO.",
                        ".OFFFO...OFFFFFFFFFFFO",
                        "..OFFFFFFFFFFFFFWWWWWO",
                        "..OFFFFFFFFFFFFFFFOOO.",
                        "..OFFFFFFFFFFFFFFO....",
                        "...OFFFFFOOOFFFFFO....",
                        "....OFFFO...OFFFO.....",
                        ".....OFFFO.OFFFO......",
                        "....OFFFO...OFFFO....."
                    )
                    atlas.getOrCreateMatrix(
                        cacheKey,
                        rows,
                        mapOf(
                            'O' to Color.rgb(16, 12, 22),
                            'F' to Color.rgb(64, 48, 78),
                            'E' to Color.rgb(255, 215, 45),
                            'W' to Color.rgb(248, 245, 235)
                        ),
                        2.5f
                    )
                }
            }

            val finalBmp = if (right) enemyBmp else atlas.getMirrored(cacheKey, enemyBmp)
            val drawX = ex + (ew - finalBmp.width) * 0.5f
            val drawY = ey + (eh - finalBmp.height)

            if (e.hurtFlashTimer > 0f) {
                paint.colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP)
                canvas.drawBitmap(finalBmp, drawX, drawY, paint)
                paint.colorFilter = null
            } else {
                canvas.drawBitmap(finalBmp, drawX, drawY, paint)
            }

            if (e.chillTimer > 0f) {
                paint.color = Color.argb(85, 110, 220, 255)
                canvas.drawRect(ex, ey, ex + ew, ey + eh, paint)
            }

            if (e.aiState == EnemyAIState.ATTACK_WINDUP) {
                val flash = (sin(engine.worldTime * 28f) * 0.5f + 0.5f)
                paint.color = Color.argb((180 + flash * 75).toInt(), 255, 45, 45)
                canvas.drawCircle(ex + ew * 0.5f, ey - 10f, 6f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(ex + ew * 0.5f, ey - 10f, 2.5f, paint)
            } else if (e.aiState == EnemyAIState.ATTACK_STRIKE) {
                paint.color = Color.argb(175, 255, 225, 75)
                val slashX = if (right) ex + ew else ex - 14f
                canvas.drawArc(
                    RectF(slashX - 6f, ey + 2f, slashX + 18f, ey + eh - 2f),
                    if (right) -75f else 105f,
                    150f,
                    false,
                    paint
                )
            } else if (e.aiState == EnemyAIState.STUNNED) {
                for (st in 0 until 3) {
                    val ang = engine.worldTime * 8f + st * (PI.toFloat() * 2f / 3f)
                    val starX = ex + ew * 0.5f + cos(ang) * 12f
                    val starY = ey - 8f + sin(ang) * 5f
                    paint.color = Color.rgb(255, 240, 75)
                    canvas.drawRect(starX - 2f, starY - 2f, starX + 2f, starY + 2f, paint)
                }
            }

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
        val hpRatio = (boss.hp / boss.maxHp).coerceIn(0f, 1f)
        val isEnraged = hpRatio < 0.5f

        val (scaleMain, scaleDark, bellyCol, wingCol) = when (boss.levelNumber) {
            1 -> listOf(
                Color.rgb(204, 42, 34),
                Color.rgb(132, 22, 24),
                Color.rgb(242, 182, 62),
                Color.rgb(156, 30, 32)
            )
            2 -> listOf(
                Color.rgb(132, 42, 206),
                Color.rgb(78, 22, 136),
                Color.rgb(185, 130, 245),
                Color.rgb(98, 32, 162)
            )
            else -> listOf(
                Color.rgb(184, 24, 72),
                Color.rgb(112, 14, 44),
                Color.rgb(250, 145, 55),
                Color.rgb(138, 18, 54)
            )
        }

        if (isEnraged) {
            val auraPulse = sin(engine.worldTime * 14f) * 8f
            uiPaint.shader = RadialGradient(
                bx + bw * 0.5f, by + bh * 0.5f, max(bw, bh) * 0.72f + auraPulse,
                Color.argb(85, 255, 55, 45), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bx + bw * 0.5f, by + bh * 0.5f, max(bw, bh) * 0.72f + auraPulse, uiPaint)
            uiPaint.shader = null
        }

        val wingFlap = sin(engine.worldTime * (if (isEnraged) 16f else 9.5f)) * 28f
        val wingTipX = bx + bw * 0.78f
        val wingTipY = by - 36f + wingFlap
        val wingShoulderX = bx + bw * 0.45f
        val wingShoulderY = by + 18f
        val wingPath = Path().apply {
            moveTo(wingShoulderX, wingShoulderY)
            lineTo(wingTipX, wingTipY)
            lineTo(bx + bw * 0.95f, by + 8f + wingFlap * 0.65f)
            lineTo(bx + bw * 0.72f, by + 16f + wingFlap * 0.35f)
            lineTo(bx + bw * 0.58f, by + 26f)
            close()
        }
        paint.color = wingCol
        canvas.drawPath(wingPath, paint)
        paint.color = Color.rgb(22, 14, 26)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawPath(wingPath, paint)
        paint.style = Paint.Style.FILL

        var prevTailX = bx + bw * 0.85f
        var prevTailY = by + bh * 0.72f
        for (ti in 1..5) {
            val segW = 24f - ti * 3f
            val segH = 18f - ti * 2f
            val wave = sin(engine.worldTime * 7f + ti * 0.85f) * 9f
            val segX = prevTailX + 12f
            val segY = prevTailY + wave
            paint.color = Color.rgb(18, 12, 24)
            canvas.drawRect(segX - 2f, segY - 2f, segX + segW + 2f, segY + segH + 2f, paint)
            paint.color = if (ti % 2 == 0) scaleDark else scaleMain
            canvas.drawRect(segX, segY, segX + segW, segY + segH, paint)
            paint.color = Color.rgb(245, 225, 165)
            canvas.drawRect(segX + segW * 0.35f, segY - 5f, segX + segW * 0.65f, segY, paint)
            prevTailX = segX
            prevTailY = segY
        }

        val dragonRows = listOf(
            ".......OOOO..OOOO.................",
            "......OHHHHOOHHHHO................",
            ".....OHHLLLLOHHLLHO...............",
            "....OOOOOOOOOOOOOO................",
            "...OORRRRRRRRRRRRRO...............",
            "..OORRRRRRRRRRRRRRRO....OO........",
            ".OORRRREERRRRRRRRRRRO..OSSO.......",
            "OORRRRREERRRRRRRRRRRROOSSO........",
            "OORRRRRRRRRRRRRRRRRRRRRRO.........",
            "OOWWWRRRRRRRRRRRRRRRRRRO..........",
            ".OOOOORRRRRRRRRRRRRRRRO...........",
            "....OORRRRRRRRRRRRRRRO............",
            "...OOBBBBRRRRRRRRRRRRO............",
            "..OOBBBBBBRRRRRRRRRRRO............",
            "..OOBBBBBBRRRRRRRRRRRO............",
            "..OOBBBBBBRRRRRRRRRRRO............",
            "...OOBBBBRRRRRRRRRRRO.............",
            "....OOBBBRRRRRRRRRRO..............",
            ".....OORRRRO...OORRRO.............",
            "....OORRRRO.....OORRRO............",
            "...OOWWWWO.......OOWWWO..........."
        )
        val dragonBmp = atlas.getOrCreateMatrix(
            "boss_dragon_mat_l${boss.levelNumber}",
            dragonRows,
            mapOf(
                'O' to Color.rgb(18, 12, 24),
                'H' to Color.rgb(54, 34, 44),
                'L' to Color.rgb(195, 175, 145),
                'R' to scaleMain,
                'S' to Color.rgb(245, 225, 165),
                'E' to Color.rgb(255, 232, 52),
                'W' to Color.rgb(248, 240, 225),
                'B' to bellyCol
            ),
            4.2f
        )

        val drawX = bx + (bw - dragonBmp.width) * 0.5f
        val drawY = by + (bh - dragonBmp.height) * 0.5f
        if (boss.hurtFlashTimer > 0f) {
            paint.colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP)
            canvas.drawBitmap(dragonBmp, drawX, drawY, paint)
            paint.colorFilter = null
        } else {
            canvas.drawBitmap(dragonBmp, drawX, drawY, paint)
        }

        if (isTelegraph) {
            val glowCol = if (boss.levelNumber == 2) Color.rgb(215, 85, 255) else Color.rgb(255, 145, 35)
            val pulse = sin(engine.worldTime * 30f) * 6f
            uiPaint.shader = RadialGradient(
                bx - 6f, by + bh * 0.45f, 26f + pulse,
                Color.WHITE, glowCol, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bx - 6f, by + bh * 0.45f, 26f + pulse, uiPaint)
            uiPaint.shader = null
        }
    }

    private fun drawProjectiles(canvas: Canvas) {
        val activeIds = HashSet<Int>(engine.projectiles.size)

        for (p in engine.projectiles) {
            val id = System.identityHashCode(p)
            activeIds.add(id)
            val trail = projectileTrails.getOrPut(id) { ArrayDeque() }
            if (trail.isEmpty() || hypot(p.x - trail.last().x, p.y - trail.last().y) > 2f) {
                trail.addLast(TrailSample(p.x, p.y, engine.worldTime))
                while (trail.size > 9) trail.removeFirst()
            }

            val (coreColor, glowColor) = if (p.fromPlayer) {
                when (p.spellType) {
                    SpellType.METEOR_LANCE -> Color.rgb(255, 130, 35) to Color.rgb(255, 225, 110)
                    SpellType.ARCANE_NOVA -> Color.rgb(215, 95, 255) to Color.rgb(248, 195, 255)
                    SpellType.FROST_SHARD -> Color.rgb(75, 205, 255) to Color.rgb(205, 248, 255)
                    SpellType.CHAIN_LIGHTNING -> Color.rgb(255, 235, 65) to Color.rgb(255, 252, 195)
                    else -> Color.rgb(55, 220, 255) to Color.rgb(195, 250, 255)
                }
            } else {
                Color.rgb(255, 60, 35) to Color.rgb(255, 195, 85)
            }

            if (trail.size >= 2) {
                val pts = trail.toList()
                for (i in 0 until pts.size - 1) {
                    val tRatio = (i + 1).toFloat() / pts.size
                    val a = pts[i]
                    val b = pts[i + 1]
                    paint.color = Color.argb(
                        (tRatio * 140f).toInt().coerceIn(0, 255),
                        Color.red(coreColor),
                        Color.green(coreColor),
                        Color.blue(coreColor)
                    )
                    paint.strokeWidth = max(1.5f, p.radius * 1.45f * tRatio)
                    paint.strokeCap = Paint.Cap.ROUND
                    canvas.drawLine(a.x, a.y, b.x, b.y, paint)

                    paint.color = Color.argb(
                        (tRatio * 190f).toInt().coerceIn(0, 255),
                        Color.red(glowColor),
                        Color.green(glowColor),
                        Color.blue(glowColor)
                    )
                    paint.strokeWidth = max(1f, p.radius * 0.65f * tRatio)
                    canvas.drawLine(a.x, a.y, b.x, b.y, paint)
                }
                paint.strokeWidth = 1f
            }

            val px = floor(p.x)
            val py = floor(p.y)
            val r = floor(p.radius)

            uiPaint.shader = RadialGradient(
                px, py, r * 2.4f,
                Color.argb(95, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(px, py, r * 2.4f, uiPaint)
            uiPaint.shader = null

            if (p.spellType == SpellType.FROST_SHARD) {
                val icePath = Path().apply {
                    moveTo(px - r * 1.35f, py)
                    lineTo(px, py - r * 0.85f)
                    lineTo(px + r * 1.35f, py)
                    lineTo(px, py + r * 0.85f)
                    close()
                }
                paint.color = coreColor
                canvas.drawPath(icePath, paint)
                paint.color = Color.WHITE
                canvas.drawRect(px - 1.5f, py - 1.5f, px + 1.5f, py + 1.5f, paint)
            } else if (p.spellType == SpellType.CHAIN_LIGHTNING) {
                val zig1 = sin(engine.worldTime * 48f + px) * 5f
                val zig2 = cos(engine.worldTime * 52f + py) * 5f
                paint.color = coreColor
                paint.strokeWidth = 3.2f
                canvas.drawLine(px - r * 1.3f, py + zig1, px, py - zig2, paint)
                canvas.drawLine(px, py - zig2, px + r * 1.3f, py + zig1, paint)
                paint.color = Color.WHITE
                paint.strokeWidth = 1.4f
                canvas.drawLine(px - r * 1.3f, py + zig1, px, py - zig2, paint)
                canvas.drawLine(px, py - zig2, px + r * 1.3f, py + zig1, paint)
                paint.strokeWidth = 1f
            } else {
                paint.color = Color.rgb(18, 12, 24)
                canvas.drawCircle(px, py, r + 1.5f, paint)
                paint.color = coreColor
                canvas.drawCircle(px, py, r, paint)
                paint.color = glowColor
                canvas.drawCircle(px, py, r * 0.6f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(px, py, max(1.5f, r * 0.3f), paint)
            }
        }

        val it = projectileTrails.keys.iterator()
        while (it.hasNext()) {
            if (!activeIds.contains(it.next())) it.remove()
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

    private fun drawDamageNumbers(canvas: Canvas) {
        textPaint.textAlign = Paint.Align.CENTER
        for (dn in engine.damageNumbers) {
            val alpha = (((dn.life / dn.maxLife).coerceIn(0f, 1f)) * 255f).toInt().coerceIn(0, 255)
            textPaint.textSize = if (dn.isCritical) 19f else 14f
            textPaint.color = if (dn.isCritical) Color.argb(alpha, 255, 225, 45) else Color.argb(alpha, 255, 240, 240)
            canvas.drawText(dn.text, dn.x, dn.y, textPaint)
        }
    }

    private fun drawVignetteAndFog(canvas: Canvas) {
        val vw = CastleLevelFactory.VIRTUAL_WIDTH
        val vh = CastleLevelFactory.VIRTUAL_HEIGHT

        if (engine.darkVisibilityMode) {
            val wx = engine.wizard.x + engine.wizard.width * 0.5f
            val wy = engine.wizard.y + engine.wizard.height * 0.5f
            uiPaint.shader = RadialGradient(
                wx, wy, 160f,
                Color.TRANSPARENT, Color.argb(230, 4, 3, 10), Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, vw, vh, uiPaint)
            uiPaint.shader = null
        }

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

        val globalRoom = (engine.currentLevelNumber - 1) * 5 + engine.currentRoomIndex + 1
        val season = CastleLevelFactory.getSeasonForLevel(engine.currentLevelNumber)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = screenH * 0.028f
        textPaint.color = Color.rgb(255, 235, 140)
        canvas.drawText(
            "T${season.seasonNumber} • Nv.${engine.currentLevelNumber}/${CastleLevelFactory.TOTAL_LEVELS} • Sala $globalRoom/15 | Poder:${w.arcanePower} | Pts:${engine.score}",
            pad + barW + pad,
            pad + barH * 1.15f,
            textPaint
        )

        textPaint.color = Color.rgb(130, 235, 255)
        canvas.drawText(
            "${engine.currentRoom.name} [${w.selectedSpecialSpell.displayName}] | Llaves:${w.collectedKeys.size}",
            pad + barW + pad,
            pad + barH * 2.7f,
            textPaint
        )

        var rx = pad + barW + pad
        val ry = pad + barH * 3.3f
        for (relic in w.unlockedRelics) {
            uiPaint.color = Color.rgb(25, 20, 35)
            canvas.drawRect(rx, ry, rx + 16f, ry + 16f, uiPaint)
            uiPaint.color = Color.rgb(255, 215, 80)
            canvas.drawRect(rx + 2f, ry + 2f, rx + 14f, ry + 14f, uiPaint)
            rx += 20f
        }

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

            uiPaint.color = Color.argb(215, 18, 12, 32)
            canvas.drawRoundRect(bx, by, bx + bannerW, by + bannerH, 16f, 16f, uiPaint)
            uiPaint.style = Paint.Style.STROKE
            uiPaint.strokeWidth = 2.5f
            uiPaint.color = Color.rgb(255, 215, 80)
            canvas.drawRoundRect(bx, by, bx + bannerW, by + bannerH, 16f, 16f, uiPaint)
            uiPaint.style = Paint.Style.FILL

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = screenH * 0.033f
            textPaint.color = Color.rgb(255, 240, 150)
            canvas.drawText(engine.bannerMessage, screenW / 2f, by + bannerH * 0.62f, textPaint)
        }

        drawVirtualJoystick(canvas)

        val nearbyPortal = engine.activeNearbyPortal
        val interactAccent = if (nearbyPortal != null) Color.rgb(255, 235, 90) else Color.rgb(255, 205, 85)
        drawModernActionButton(canvas, input.btnJump, "SALTO", "JUMP", Color.rgb(72, 225, 145), input.jumpHeld)
        drawModernActionButton(canvas, input.btnBasicAttack, "CHISPA", "SPARK", Color.rgb(65, 215, 255), input.basicAttackHeld)
        drawModernActionButton(canvas, input.btnSpecialSpell, "MAGIA", "SPELL", Color.rgb(195, 110, 255), input.specialSpellHeld)
        drawModernActionButton(canvas, input.btnShield, "ESCUDO", "SHIELD", Color.rgb(95, 175, 255), input.shieldHeld)
        drawModernActionButton(canvas, input.btnDash, "DASH", "DASH", Color.rgb(255, 185, 65), input.dashHeld)
        drawModernActionButton(canvas, input.btnInteract, if (nearbyPortal != null) "ENTRAR" else "USAR", "USE", interactAccent, input.interactHeld || nearbyPortal != null)
        drawModernActionButton(canvas, input.btnCycleSpell, "HECHIZO", "CYCLE", Color.rgb(165, 235, 255), input.cycleSpellHeld)
        drawModernActionButton(canvas, input.btnPause, "", "PAUSE", Color.rgb(210, 220, 245), input.pauseHeld)
    }

    private fun drawVirtualJoystick(canvas: Canvas) {
        val bx = input.joystickBaseX
        val by = input.joystickBaseY
        val r = input.joystickRadius
        if (r <= 0f) return
        val active = input.joystickPointerId != -1

        uiPaint.style = Paint.Style.FILL
        uiPaint.color = if (active) Color.argb(85, 22, 34, 58) else Color.argb(55, 18, 22, 38)
        canvas.drawCircle(bx, by, r, uiPaint)

        uiPaint.style = Paint.Style.STROKE
        uiPaint.strokeWidth = if (active) 3f else 2f
        uiPaint.color = if (active) Color.argb(195, 90, 225, 255) else Color.argb(110, 140, 175, 225)
        canvas.drawCircle(bx, by, r, uiPaint)

        uiPaint.strokeWidth = 2.5f
        uiPaint.color = if (input.moveLeftPressed) Color.rgb(95, 235, 255) else Color.argb(90, 180, 205, 240)
        canvas.drawLine(bx - r * 0.78f, by - 7f, bx - r * 0.88f, by, uiPaint)
        canvas.drawLine(bx - r * 0.88f, by, bx - r * 0.78f, by + 7f, uiPaint)

        uiPaint.color = if (input.moveRightPressed) Color.rgb(95, 235, 255) else Color.argb(90, 180, 205, 240)
        canvas.drawLine(bx + r * 0.78f, by - 7f, bx + r * 0.88f, by, uiPaint)
        canvas.drawLine(bx + r * 0.88f, by, bx + r * 0.78f, by + 7f, uiPaint)

        uiPaint.color = if (input.joystickNormY < -0.55f) Color.rgb(95, 245, 165) else Color.argb(75, 180, 205, 240)
        canvas.drawLine(bx - 7f, by - r * 0.78f, bx, by - r * 0.88f, uiPaint)
        canvas.drawLine(bx, by - r * 0.88f, bx + 7f, by - r * 0.78f, uiPaint)

        val kx = input.joystickKnobX
        val ky = input.joystickKnobY
        val knobR = r * 0.42f

        uiPaint.style = Paint.Style.FILL
        uiPaint.shader = RadialGradient(
            kx - knobR * 0.25f, ky - knobR * 0.25f, knobR * 1.25f,
            if (active) Color.argb(230, 130, 235, 255) else Color.argb(165, 145, 175, 220),
            if (active) Color.argb(210, 35, 115, 195) else Color.argb(145, 45, 60, 95),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(kx, ky, knobR, uiPaint)
        uiPaint.shader = null

        uiPaint.style = Paint.Style.STROKE
        uiPaint.strokeWidth = 2f
        uiPaint.color = if (active) Color.WHITE else Color.argb(150, 210, 230, 255)
        canvas.drawCircle(kx, ky, knobR, uiPaint)
        uiPaint.style = Paint.Style.FILL
    }

    private fun drawModernActionButton(
        canvas: Canvas,
        rect: RectF,
        label: String,
        iconType: String,
        accentColor: Int,
        active: Boolean
    ) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val baseR = rect.width() * 0.5f
        val r = if (active) baseR * 0.93f else baseR

        if (active) {
            uiPaint.style = Paint.Style.FILL
            uiPaint.color = Color.argb(85, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            canvas.drawCircle(cx, cy, r * 1.22f, uiPaint)
        }

        uiPaint.style = Paint.Style.FILL
        uiPaint.shader = RadialGradient(
            cx, cy - r * 0.3f, r * 1.35f,
            if (active) Color.argb(215, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            else Color.argb(135, 24, 30, 52),
            if (active) Color.argb(225, 25, 35, 65)
            else Color.argb(155, 12, 15, 28),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r, uiPaint)
        uiPaint.shader = null

        uiPaint.style = Paint.Style.STROKE
        uiPaint.strokeWidth = if (active) 3.2f else 2.2f
        uiPaint.color = if (active) Color.WHITE else Color.argb(200, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawCircle(cx, cy, r, uiPaint)

        val iconColor = if (active) Color.WHITE else accentColor
        uiPaint.color = iconColor
        uiPaint.strokeWidth = max(2.4f, r * 0.085f)
        uiPaint.strokeCap = Paint.Cap.ROUND
        uiPaint.strokeJoin = Paint.Join.ROUND

        val iconOffsetY = if (label.isNotEmpty()) -r * 0.14f else 0f
        val icy = cy + iconOffsetY
        val ir = r * 0.36f

        when (iconType) {
            "JUMP" -> {
                uiPaint.style = Paint.Style.STROKE
                canvas.drawLine(cx - ir * 0.75f, icy + ir * 0.25f, cx, icy - ir * 0.55f, uiPaint)
                canvas.drawLine(cx, icy - ir * 0.55f, cx + ir * 0.75f, icy + ir * 0.25f, uiPaint)
                canvas.drawLine(cx - ir * 0.45f, icy + ir * 0.65f, cx, icy + ir * 0.15f, uiPaint)
                canvas.drawLine(cx, icy + ir * 0.15f, cx + ir * 0.45f, icy + ir * 0.65f, uiPaint)
            }
            "SPARK" -> {
                uiPaint.style = Paint.Style.FILL
                val star = Path().apply {
                    moveTo(cx, icy - ir)
                    lineTo(cx + ir * 0.28f, icy - ir * 0.28f)
                    lineTo(cx + ir, icy)
                    lineTo(cx + ir * 0.28f, icy + ir * 0.28f)
                    lineTo(cx, icy + ir)
                    lineTo(cx - ir * 0.28f, icy + ir * 0.28f)
                    lineTo(cx - ir, icy)
                    lineTo(cx - ir * 0.28f, icy - ir * 0.28f)
                    close()
                }
                canvas.drawPath(star, uiPaint)
            }
            "SPELL" -> {
                uiPaint.style = Paint.Style.STROKE
                val diamond = Path().apply {
                    moveTo(cx, icy - ir)
                    lineTo(cx + ir * 0.85f, icy)
                    lineTo(cx, icy + ir)
                    lineTo(cx - ir * 0.85f, icy)
                    close()
                }
                canvas.drawPath(diamond, uiPaint)
                uiPaint.style = Paint.Style.FILL
                canvas.drawCircle(cx, icy, ir * 0.34f, uiPaint)
            }
            "SHIELD" -> {
                uiPaint.style = Paint.Style.STROKE
                val shieldPath = Path().apply {
                    moveTo(cx - ir * 0.7f, icy - ir * 0.75f)
                    lineTo(cx + ir * 0.7f, icy - ir * 0.75f)
                    lineTo(cx + ir * 0.7f, icy + ir * 0.05f)
                    lineTo(cx, icy + ir * 0.9f)
                    lineTo(cx - ir * 0.7f, icy + ir * 0.05f)
                    close()
                }
                canvas.drawPath(shieldPath, uiPaint)
            }
            "DASH" -> {
                uiPaint.style = Paint.Style.STROKE
                canvas.drawLine(cx - ir * 0.65f, icy - ir * 0.55f, cx - ir * 0.05f, icy, uiPaint)
                canvas.drawLine(cx - ir * 0.05f, icy, cx - ir * 0.65f, icy + ir * 0.55f, uiPaint)
                canvas.drawLine(cx + ir * 0.05f, icy - ir * 0.55f, cx + ir * 0.65f, icy, uiPaint)
                canvas.drawLine(cx + ir * 0.65f, icy, cx + ir * 0.05f, icy + ir * 0.55f, uiPaint)
            }
            "USE" -> {
                uiPaint.style = Paint.Style.STROKE
                canvas.drawCircle(cx, icy - ir * 0.25f, ir * 0.42f, uiPaint)
                canvas.drawLine(cx, icy + ir * 0.18f, cx, icy + ir * 0.85f, uiPaint)
                canvas.drawLine(cx, icy + ir * 0.58f, cx + ir * 0.38f, icy + ir * 0.58f, uiPaint)
            }
            "CYCLE" -> {
                uiPaint.style = Paint.Style.STROKE
                val arcRect = RectF(cx - ir * 0.72f, icy - ir * 0.72f, cx + ir * 0.72f, icy + ir * 0.72f)
                canvas.drawArc(arcRect, -30f, 230f, false, uiPaint)
                canvas.drawLine(cx + ir * 0.55f, icy - ir * 0.55f, cx + ir * 0.72f, icy - ir * 0.15f, uiPaint)
                canvas.drawLine(cx + ir * 0.32f, icy - ir * 0.32f, cx + ir * 0.72f, icy - ir * 0.15f, uiPaint)
            }
            "PAUSE" -> {
                uiPaint.style = Paint.Style.FILL
                canvas.drawRoundRect(cx - ir * 0.55f, icy - ir * 0.65f, cx - ir * 0.18f, icy + ir * 0.65f, 3f, 3f, uiPaint)
                canvas.drawRoundRect(cx + ir * 0.18f, icy - ir * 0.65f, cx + ir * 0.55f, icy + ir * 0.65f, 3f, 3f, uiPaint)
            }
        }

        uiPaint.style = Paint.Style.FILL

        if (label.isNotEmpty()) {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = (r * 0.29f).coerceIn(11f, 20f)
            textPaint.color = if (active) Color.WHITE else Color.rgb(235, 242, 255)
            canvas.drawText(label, cx, cy + r * 0.66f, textPaint)
        }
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
            w / 2f, h * 0.24f, textPaint
        )

        textPaint.textSize = h * 0.032f
        textPaint.color = Color.rgb(255, 240, 180)
        canvas.drawText(
            if (rescuedPrincess) "¡Las 3 Temporadas y 9 Niveles completados! Todas las princesas han sido liberadas."
            else "¡${engine.level.princessName} rescatada! • ${engine.level.dragonName} derrotado",
            w / 2f, h * 0.31f, textPaint
        )

        textPaint.textSize = h * 0.036f
        textPaint.color = Color.CYAN
        canvas.drawText("Puntuación: ${engine.score}  |  Poder Arcano: ${engine.wizard.arcanePower}", w / 2f, h * 0.38f, textPaint)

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
        btnRankTabPower.set(w * 0.62f, h * 0.23f, w * 0.62f + tabW, h * 0.62f + tabH)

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
        uiPaint.color = bgColor
        canvas.drawRoundRect(rect, 16f, 16f, uiPaint)

        uiPaint.color = Color.argb(60, 255, 255, 255)
        canvas.drawRoundRect(rect.left + 2f, rect.top + 2f, rect.right - 2f, rect.top + rect.height() * 0.35f, 14f, 14f, uiPaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = rect.height() * 0.34f
        textPaint.color = Color.WHITE
        canvas.drawText(text, rect.centerX(), rect.centerY() + textPaint.textSize * 0.35f, textPaint)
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
        uiPaint.color = Color.argb(215, 15, 12, 26)
        canvas.drawRoundRect(x - 2f, y - 2f, x + w + 2f, y + h + 2f, 8f, 8f, uiPaint)
        uiPaint.style = Paint.Style.STROKE
        uiPaint.strokeWidth = 2f
        uiPaint.color = Color.argb(170, 105, 95, 140)
        canvas.drawRoundRect(x - 2f, y - 2f, x + w + 2f, y + h + 2f, 8f, 8f, uiPaint)
        uiPaint.style = Paint.Style.FILL

        uiPaint.color = Color.argb(185, 28, 24, 38)
        canvas.drawRoundRect(x, y, x + w, y + h, 6f, 6f, uiPaint)

        val trailW = w * trailingRatio.coerceIn(0f, 1f)
        if (trailW > 0f) {
            uiPaint.color = Color.argb(175, 255, 235, 165)
            canvas.drawRoundRect(x, y, x + trailW, y + h, 6f, 6f, uiPaint)
        }

        val fillW = w * ratio.coerceIn(0f, 1f)
        if (fillW > 0f) {
            val barGrad = LinearGradient(
                x, y, x, y + h,
                Color.rgb(min(255, Color.red(color) + 45), min(255, Color.green(color) + 45), min(255, Color.blue(color) + 45)),
                color,
                Shader.TileMode.CLAMP
            )
            uiPaint.shader = barGrad
            canvas.drawRoundRect(x, y, x + fillW, y + h, 6f, 6f, uiPaint)
            uiPaint.shader = null

            uiPaint.color = Color.argb(95, 255, 255, 255)
            canvas.drawRect(x + 2f, y + 1f, x + fillW - 2f, y + h * 0.35f, uiPaint)
        }

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = h * 0.78f
        textPaint.color = Color.WHITE
        canvas.drawText(label, x + 8f, y + h * 0.78f, textPaint)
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
