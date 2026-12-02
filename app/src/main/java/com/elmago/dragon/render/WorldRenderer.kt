package com.elmago.dragon.render

import android.graphics.*
import com.elmago.dragon.engine.GameState
import com.elmago.dragon.engine.InputController
import com.elmago.dragon.engine.WorldEngine
import com.elmago.dragon.model.*
import com.elmago.dragon.world.CastleLevelFactory
import kotlin.math.sin
import kotlin.random.Random

class WorldRenderer(
    private val engine: WorldEngine,
    private val input: InputController
) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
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

    fun render(canvas: Canvas, screenW: Float, screenH: Float) {
        if (screenW <= 0f || screenH <= 0f) return

        canvas.save()
        val scaleX = screenW / CastleLevelFactory.VIRTUAL_WIDTH
        val scaleY = screenH / CastleLevelFactory.VIRTUAL_HEIGHT
        canvas.scale(scaleX, scaleY)

        if (engine.screenShakeTimer > 0f) {
            val mag = engine.screenShakeMagnitude
            canvas.translate(Random.nextFloat() * mag * 2f - mag, Random.nextFloat() * mag * 2f - mag)
        }

        drawRoomAtmosphere(canvas)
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

    private fun drawRoomAtmosphere(canvas: Canvas) {
        val room = engine.currentRoom
        paint.shader = LinearGradient(
            0f, 0f, 0f, CastleLevelFactory.VIRTUAL_HEIGHT,
            room.ambientTopColor, room.ambientBottomColor, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, CastleLevelFactory.VIRTUAL_WIDTH, CastleLevelFactory.VIRTUAL_HEIGHT, paint)
        paint.shader = null

        // Paralaje sutil de arcos góticos del castillo
        val parallaxOffset = -(engine.wizard.x * 0.08f)
        paint.color = Color.argb(38, 255, 255, 255)
        for (i in 0..5) {
            val archX = i * 260f + parallaxOffset
            canvas.drawRoundRect(archX, 90f, archX + 140f, 620f, 70f, 70f, paint)
        }

        // Iluminación dinámica de antorchas
        for (torch in room.torches) {
            val flicker = sin(engine.worldTime * 11f + torch.x) * 14f
            val r = torch.radius + flicker
            val coreColor = if (torch.isArcaneBlue) Color.argb(95, 70, 210, 255) else Color.argb(95, 255, 165, 55)
            paint.shader = RadialGradient(torch.x, torch.y, r, coreColor, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawCircle(torch.x, torch.y, r, paint)
            paint.shader = null

            paint.color = Color.rgb(90, 62, 42)
            canvas.drawRect(torch.x - 4f, torch.y, torch.x + 4f, torch.y + 24f, paint)
            paint.color = if (torch.isArcaneBlue) Color.CYAN else Color.rgb(255, 190, 60)
            canvas.drawCircle(torch.x, torch.y - 4f, 8f + flicker * 0.15f, paint)
        }
    }

    private fun drawPlatformsAndSecrets(canvas: Canvas) {
        for (plat in engine.currentRoom.platforms) {
            if (plat.isSecretWall && plat.secretId != null && engine.openedSecretIds.contains(plat.secretId)) {
                continue
            }
            if (plat.isSecretWall) {
                paint.color = Color.rgb(58, 48, 86)
                canvas.drawRect(plat.x, plat.y, plat.x + plat.width, plat.y + plat.height, paint)
                paint.color = Color.argb(140, 110, 240, 255)
                canvas.drawCircle(plat.x + plat.width / 2f, plat.y + plat.height / 2f, 8f, paint)
            } else if (plat.oneWay) {
                paint.color = Color.rgb(86, 74, 118)
                canvas.drawRoundRect(plat.x, plat.y, plat.x + plat.width, plat.y + plat.height, 8f, 8f, paint)
                paint.color = Color.rgb(145, 128, 190)
                canvas.drawRect(plat.x + 4f, plat.y, plat.x + plat.width - 4f, plat.y + 5f, paint)
            } else {
                paint.color = Color.rgb(42, 36, 62)
                canvas.drawRect(plat.x, plat.y, plat.x + plat.width, plat.y + plat.height, paint)
                paint.color = Color.rgb(95, 84, 130)
                canvas.drawRect(plat.x, plat.y, plat.x + plat.width, plat.y + 8f, paint)
            }
        }
    }

    private fun drawHazards(canvas: Canvas) {
        paint.color = Color.rgb(235, 65, 55)
        for (haz in engine.currentRoom.hazards) {
            val spikes = (haz.width / 16f).toInt().coerceAtLeast(1)
            val step = haz.width / spikes
            for (i in 0 until spikes) {
                val sx = haz.x + i * step
                val path = Path().apply {
                    moveTo(sx, haz.y + haz.height)
                    lineTo(sx + step * 0.5f, haz.y)
                    lineTo(sx + step, haz.y + haz.height)
                    close()
                }
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun drawPortals(canvas: Canvas) {
        textPaint.textSize = 18f
        textPaint.textAlign = Paint.Align.CENTER
        for (portal in engine.currentRoom.portals) {
            val locked = portal.requiredKeyId != null && !engine.wizard.collectedKeys.contains(portal.requiredKeyId)
            paint.color = when {
                locked -> Color.rgb(175, 45, 55)
                portal.destinationType == DoorDestinationType.SECRET_ROOM -> Color.rgb(55, 215, 235)
                portal.destinationType == DoorDestinationType.DRAGON_LAIR -> Color.rgb(245, 125, 35)
                else -> Color.rgb(135, 110, 225)
            }
            canvas.drawRoundRect(portal.x, portal.y, portal.x + portal.width, portal.y + portal.height, 24f, 24f, paint)
            paint.color = Color.rgb(20, 16, 32)
            canvas.drawRoundRect(portal.x + 8f, portal.y + 10f, portal.x + portal.width - 8f, portal.y + portal.height, 18f, 18f, paint)

            textPaint.color = if (locked) Color.rgb(255, 130, 130) else Color.WHITE
            canvas.drawText(if (locked) "SELLADA" else portal.label, portal.x + portal.width / 2f, portal.y - 10f, textPaint)
        }
    }

    private fun drawCollectibles(canvas: Canvas) {
        val bob = sin(engine.worldTime * 5f) * 5f
        for (item in engine.currentRoom.collectibles) {
            if (item.collected) continue
            paint.color = when (item.type) {
                CollectibleType.MANA_ORB -> Color.CYAN
                CollectibleType.HEALTH_CRYSTAL -> Color.rgb(255, 75, 110)
                CollectibleType.ARCANE_TOME_POWER -> Color.rgb(255, 210, 65)
                CollectibleType.KEY_ARCANE -> Color.rgb(255, 235, 95)
                CollectibleType.SPELL_NOVA_SCROLL -> Color.rgb(195, 115, 255)
                CollectibleType.FATIGUE_ELIXIR -> Color.rgb(95, 245, 155)
            }
            canvas.drawCircle(item.x, item.y + bob, 14f, paint)
            paint.color = Color.WHITE
            canvas.drawCircle(item.x - 4f, item.y + bob - 4f, 4f, paint)
        }
    }

    private fun drawPrincessIfPresent(canvas: Canvas) {
        if (!engine.currentRoom.hasPrincess) return
        val px = 1160f
        val py = 548f
        // Vestido real rosado/dorado y corona
        paint.color = Color.rgb(245, 120, 185)
        val dress = Path().apply {
            moveTo(px + 20f, py + 18f)
            lineTo(px, py + 72f)
            lineTo(px + 40f, py + 72f)
            close()
        }
        canvas.drawPath(dress, paint)
        paint.color = Color.rgb(255, 224, 195)
        canvas.drawCircle(px + 20f, py + 12f, 11f, paint)
        paint.color = Color.rgb(255, 215, 0)
        canvas.drawRect(px + 12f, py - 2f, px + 28f, py + 4f, paint)
    }

    private fun drawWizard(canvas: Canvas) {
        val w = engine.wizard
        if (w.invulnerableTimer > 0f && ((engine.worldTime * 20f).toInt() % 2 == 0)) return

        // Túnica azul arcana
        paint.color = if (w.isExhausted) Color.rgb(75, 85, 130) else Color.rgb(55, 110, 235)
        val robe = Path().apply {
            moveTo(w.x + w.width * 0.5f, w.y + 18f)
            lineTo(w.x + 4f, w.y + w.height)
            lineTo(w.x + w.width - 4f, w.y + w.height)
            close()
        }
        canvas.drawPath(robe, paint)

        // Cabeza
        paint.color = Color.rgb(255, 220, 185)
        canvas.drawCircle(w.x + w.width * 0.5f, w.y + 20f, 10f, paint)

        // Sombrero puntiagudo clásico
        paint.color = Color.rgb(42, 78, 195)
        val hat = Path().apply {
            moveTo(w.x + w.width * 0.5f, w.y - 10f)
            lineTo(w.x + 4f, w.y + 14f)
            lineTo(w.x + w.width - 4f, w.y + 14f)
            close()
        }
        canvas.drawPath(hat, paint)

        // Báculo mágico
        val staffX = if (w.facingRight) w.x + w.width + 2f else w.x - 2f
        paint.color = Color.rgb(155, 105, 55)
        canvas.drawRect(staffX - 2f, w.y + 12f, staffX + 2f, w.y + w.height, paint)
        paint.color = Color.CYAN
        canvas.drawCircle(staffX, w.y + 10f, 6f, paint)

        // Escudo mágico activo
        if (w.shieldActive) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 4f
            paint.color = Color.argb(200, 90, 240, 255)
            canvas.drawCircle(w.x + w.width / 2f, w.y + w.height / 2f, 44f, paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawEnemies(canvas: Canvas) {
        for (e in engine.currentRoom.enemies) {
            if (!e.alive) continue
            val ew = e.archetype.width
            val eh = e.archetype.height

            paint.color = if (e.hurtFlashTimer > 0f) Color.WHITE else when (e.archetype) {
                EnemyArchetype.ELF -> Color.rgb(65, 195, 115)
                EnemyArchetype.DWARF -> Color.rgb(175, 130, 75)
                EnemyArchetype.TROLL -> Color.rgb(115, 130, 115)
                EnemyArchetype.WARG -> Color.rgb(85, 65, 95)
            }
            canvas.drawRoundRect(e.x, e.y, e.x + ew, e.y + eh, 12f, 12f, paint)

            // Rasgos distintivos por arquetipo
            if (e.archetype == EnemyArchetype.DWARF) {
                paint.color = Color.rgb(210, 215, 225)
                val shieldX = if (e.facingRight) e.x + ew - 8f else e.x
                canvas.drawRect(shieldX, e.y + 10f, shieldX + 8f, e.y + eh - 6f, paint)
            }

            // Barra de vida sobre enemigo
            val hpRatio = (e.hp / e.archetype.maxHp).coerceIn(0f, 1f)
            paint.color = Color.DKGRAY
            canvas.drawRect(e.x, e.y - 10f, e.x + ew, e.y - 4f, paint)
            paint.color = Color.rgb(235, 70, 70)
            canvas.drawRect(e.x, e.y - 10f, e.x + ew * hpRatio, e.y - 4f, paint)
        }
    }

    private fun drawDragonBoss(canvas: Canvas) {
        val boss = engine.dragonBoss ?: return
        if (!boss.alive) return

        val isTelegraph = boss.phase == DragonAttackPhase.TELEGRAPH_BREATH || boss.phase == DragonAttackPhase.TELEGRAPH_SWOOP
        paint.color = when {
            boss.hurtFlashTimer > 0f -> Color.WHITE
            isTelegraph -> Color.rgb(255, 215, 65)
            boss.levelNumber == 1 -> Color.rgb(210, 48, 38)
            boss.levelNumber == 2 -> Color.rgb(125, 48, 195)
            else -> Color.rgb(175, 24, 68)
        }

        // Cuerpo y alas imponentes del dragón
        canvas.drawRoundRect(boss.x + 25f, boss.y + 25f, boss.x + boss.width, boss.y + boss.height, 26f, 26f, paint)
        val wing = Path().apply {
            moveTo(boss.x + 70f, boss.y + 35f)
            lineTo(boss.x + 135f, boss.y - 35f + sin(engine.worldTime * 8f) * 16f)
            lineTo(boss.x + 155f, boss.y + 45f)
            close()
        }
        canvas.drawPath(wing, paint)

        // Cabeza y fauces mirando al mago
        canvas.drawRoundRect(boss.x - 15f, boss.y + 32f, boss.x + 48f, boss.y + 82f, 14f, 14f, paint)
        paint.color = Color.YELLOW
        canvas.drawCircle(boss.x + 8f, boss.y + 48f, 6f, paint)
    }

    private fun drawProjectiles(canvas: Canvas) {
        for (p in engine.projectiles) {
            paint.color = if (p.fromPlayer) {
                when (p.spellType) {
                    SpellType.METEOR_LANCE -> Color.rgb(255, 130, 40)
                    SpellType.ARCANE_NOVA -> Color.rgb(210, 110, 255)
                    else -> Color.CYAN
                }
            } else {
                Color.rgb(255, 75, 45)
            }
            canvas.drawCircle(p.x, p.y, p.radius, paint)
        }
    }

    private fun drawParticles(canvas: Canvas) {
        for (pt in engine.particles) {
            paint.color = pt.color
            paint.alpha = pt.alpha
            canvas.drawCircle(pt.x, pt.y, pt.radius, paint)
        }
        paint.alpha = 255
    }

    private fun drawHudAndControls(canvas: Canvas, screenW: Float, screenH: Float) {
        val pad = screenW * 0.02f
        val barW = screenW * 0.22f
        val barH = screenH * 0.026f

        // Barras de HP, Maná y Fatiga
        drawStatusBar(canvas, pad, pad, barW, barH, engine.wizard.hp / engine.wizard.maxHp, Color.rgb(225, 55, 75), "VIDA")
        drawStatusBar(canvas, pad, pad + barH * 1.45f, barW, barH, engine.wizard.mana / engine.wizard.maxMana, Color.rgb(55, 185, 255), "MANÁ")
        drawStatusBar(canvas, pad, pad + barH * 2.9f, barW, barH, engine.wizard.fatigue / 100f, Color.rgb(245, 165, 45), "FATIGA")

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = screenH * 0.028f
        textPaint.color = Color.WHITE
        canvas.drawText(
            "Nv.${engine.currentLevelNumber} | Poder:${engine.wizard.arcanePower} | Pts:${engine.score} | Llaves:${engine.wizard.collectedKeys.size}",
            pad + barW + pad,
            pad + barH * 1.1f,
            textPaint
        )
        textPaint.color = Color.CYAN
        canvas.drawText(
            "${engine.currentRoom.name} [${engine.wizard.selectedSpecialSpell.displayName}]",
            pad + barW + pad,
            pad + barH * 2.6f,
            textPaint
        )

        // Barra de vida del Dragón si está presente
        engine.dragonBoss?.takeIf { it.alive }?.let { boss ->
            val dW = screenW * 0.44f
            val dX = (screenW - dW) / 2f
            val dY = screenH * 0.13f
            drawStatusBar(canvas, dX, dY, dW, barH * 1.2f, boss.hp / boss.maxHp, Color.rgb(255, 85, 35), boss.title)
        }

        // Banner informativo
        if (engine.bannerTimer > 0f && engine.bannerMessage.isNotEmpty()) {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = screenH * 0.032f
            textPaint.color = Color.rgb(255, 235, 130)
            canvas.drawText(engine.bannerMessage, screenW / 2f, screenH * 0.22f, textPaint)
        }

        // Controles táctiles translúcidos
        drawTouchButton(canvas, input.btnLeft, "◄", input.moveLeftPressed)
        drawTouchButton(canvas, input.btnRight, "►", input.moveRightPressed)
        drawTouchButton(canvas, input.btnJump, "SALTO", false)
        drawTouchButton(canvas, input.btnDash, "DASH", false)
        drawTouchButton(canvas, input.btnBasicAttack, "CHISPA", false)
        drawTouchButton(canvas, input.btnSpecialSpell, "HECHIZO", false)
        drawTouchButton(canvas, input.btnCycleSpell, "CAMBIAR", false)
        drawTouchButton(canvas, input.btnShield, "ESCUDO", input.shieldHeld)
        drawTouchButton(canvas, input.btnInteract, "USAR", false)
        drawTouchButton(canvas, input.btnPause, "II", false)
    }

    private fun drawStatusBar(canvas: Canvas, x: Float, y: Float, w: Float, h: Float, ratio: Float, color: Int, label: String) {
        paint.color = Color.argb(170, 15, 15, 28)
        canvas.drawRoundRect(x, y, x + w, y + h, 8f, 8f, paint)
        paint.color = color
        canvas.drawRoundRect(x, y, x + w * ratio.coerceIn(0f, 1f), y + h, 8f, 8f, paint)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = h * 0.78f
        textPaint.color = Color.WHITE
        canvas.drawText(label, x + 8f, y + h * 0.78f, textPaint)
    }

    private fun drawTouchButton(canvas: Canvas, rect: RectF, label: String, active: Boolean) {
        paint.color = if (active) Color.argb(150, 90, 210, 255) else Color.argb(85, 35, 40, 75)
        canvas.drawRoundRect(rect, 18f, 18f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = Color.argb(155, 160, 200, 255)
        canvas.drawRoundRect(rect, 18f, 18f, paint)
        paint.style = Paint.Style.FILL

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = rect.height() * 0.25f
        textPaint.color = Color.WHITE
        canvas.drawText(label, rect.centerX(), rect.centerY() + textPaint.textSize * 0.35f, textPaint)
    }

    private fun drawMainMenuOverlay(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(185, 8, 6, 18)
        canvas.drawRect(0f, 0f, w, h, paint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = h * 0.085f
        textPaint.color = Color.rgb(255, 215, 95)
        canvas.drawText("EL MAGO Y EL DRAGÓN", w / 2f, h * 0.24f, textPaint)

        textPaint.textSize = h * 0.032f
        textPaint.color = Color.rgb(175, 220, 255)
        canvas.drawText("Mago: ${engine.persistence.getWizardName()}  |  Récord: Nv.${engine.persistence.getBestLevel()} - ${engine.persistence.getBestScore()} pts", w / 2f, h * 0.33f, textPaint)

        val bw = w * 0.34f
        val bh = h * 0.11f
        val cx = (w - bw) / 2f

        btnMenuNew.set(cx, h * 0.42f, cx + bw, h * 0.42f + bh)
        btnMenuContinue.set(cx, h * 0.56f, cx + bw, h * 0.56f + bh)
        btnMenuLeaderboard.set(cx, h * 0.70f, cx + bw, h * 0.70f + bh)

        drawMenuButton(canvas, btnMenuNew, "NUEVA AVENTURA", Color.rgb(55, 125, 235))
        drawMenuButton(canvas, btnMenuContinue, if (engine.persistence.hasSavedGame()) "CONTINUAR PARTIDA" else "SIN PARTIDA GUARDADA", Color.rgb(55, 175, 125))
        drawMenuButton(canvas, btnMenuLeaderboard, "RANKING DE ARCHIMAGOS", Color.rgb(155, 85, 215))
    }

    private fun drawPauseOverlay(canvas: Canvas, w: Float, h: Float) {
        paint.color = Color.argb(195, 10, 8, 24)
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
        paint.color = Color.argb(205, 24, 6, 12)
        canvas.drawRect(0f, 0f, w, h, paint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = h * 0.075f
        textPaint.color = Color.rgb(255, 95, 95)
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
        paint.color = Color.argb(200, 14, 10, 32)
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
