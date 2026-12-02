package com.elmago.dragon.engine

import android.graphics.RectF
import android.view.MotionEvent

class InputController {

    val btnLeft = RectF()
    val btnRight = RectF()
    val btnJump = RectF()
    val btnDash = RectF()
    val btnBasicAttack = RectF()
    val btnSpecialSpell = RectF()
    val btnCycleSpell = RectF()
    val btnShield = RectF()
    val btnInteract = RectF()
    val btnPause = RectF()

    var moveLeftPressed = false
    var moveRightPressed = false
    var shieldHeld = false

    var jumpJustPressed = false
    var dashJustPressed = false
    var basicAttackJustPressed = false
    var specialSpellJustPressed = false
    var cycleSpellJustPressed = false
    var interactJustPressed = false
    var pauseJustPressed = false

    var lastTapX = -1f
    var lastTapY = -1f
    var screenTapConsumed = false

    fun updateLayout(width: Float, height: Float) {
        val pad = width * 0.022f
        val dpadSize = height * 0.145f
        val bottomY = height - pad - dpadSize

        btnLeft.set(pad, bottomY, pad + dpadSize, bottomY + dpadSize)
        btnRight.set(pad * 2f + dpadSize, bottomY, pad * 2f + dpadSize * 2f, bottomY + dpadSize)

        val actSize = height * 0.135f
        val rightEdge = width - pad
        val row1Y = height - pad - actSize
        val row2Y = row1Y - pad * 0.8f - actSize

        btnJump.set(rightEdge - actSize, row1Y, rightEdge, row1Y + actSize)
        btnBasicAttack.set(rightEdge - actSize * 2f - pad * 0.8f, row1Y, rightEdge - actSize - pad * 0.8f, row1Y + actSize)
        btnShield.set(rightEdge - actSize * 3f - pad * 1.6f, row1Y, rightEdge - actSize * 2f - pad * 1.6f, row1Y + actSize)

        btnDash.set(rightEdge - actSize, row2Y, rightEdge, row2Y + actSize)
        btnSpecialSpell.set(rightEdge - actSize * 2f - pad * 0.8f, row2Y, rightEdge - actSize - pad * 0.8f, row2Y + actSize)
        btnInteract.set(rightEdge - actSize * 3f - pad * 1.6f, row2Y, rightEdge - actSize * 2f - pad * 1.6f, row2Y + actSize)

        btnCycleSpell.set(rightEdge - actSize * 2f - pad * 0.8f, row2Y - actSize * 0.72f - pad * 0.5f, rightEdge - actSize - pad * 0.8f, row2Y - pad * 0.5f)
        btnPause.set(width - pad - actSize * 0.85f, pad, width - pad, pad + actSize * 0.85f)
    }

    fun onTouchEvent(event: MotionEvent, isPlaying: Boolean) {
        val action = event.actionMasked
        if (!isPlaying) {
            if (action == MotionEvent.ACTION_DOWN) {
                lastTapX = event.x
                lastTapY = event.y
                screenTapConsumed = true
            }
            return
        }

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            val idx = event.actionIndex
            val tx = event.getX(idx)
            val ty = event.getY(idx)
            if (btnJump.contains(tx, ty)) jumpJustPressed = true
            if (btnDash.contains(tx, ty)) dashJustPressed = true
            if (btnBasicAttack.contains(tx, ty)) basicAttackJustPressed = true
            if (btnSpecialSpell.contains(tx, ty)) specialSpellJustPressed = true
            if (btnCycleSpell.contains(tx, ty)) cycleSpellJustPressed = true
            if (btnInteract.contains(tx, ty)) interactJustPressed = true
            if (btnPause.contains(tx, ty)) pauseJustPressed = true
        }

        var left = false
        var right = false
        var shield = false

        val count = event.pointerCount
        for (i in 0 until count) {
            if (action == MotionEvent.ACTION_UP || (action == MotionEvent.ACTION_POINTER_UP && i == event.actionIndex)) {
                continue
            }
            val px = event.getX(i)
            val py = event.getY(i)
            if (btnLeft.contains(px, py)) left = true
            if (btnRight.contains(px, py)) right = true
            if (btnShield.contains(px, py)) shield = true
        }

        moveLeftPressed = left
        moveRightPressed = right
        shieldHeld = shield
    }

    fun consumeSingleFrameTriggers() {
        jumpJustPressed = false
        dashJustPressed = false
        basicAttackJustPressed = false
        specialSpellJustPressed = false
        cycleSpellJustPressed = false
        interactJustPressed = false
        pauseJustPressed = false
        screenTapConsumed = false
    }
}
