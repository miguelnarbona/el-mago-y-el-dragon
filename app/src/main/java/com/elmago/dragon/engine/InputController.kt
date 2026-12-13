package com.elmago.dragon.engine

import android.graphics.RectF
import android.view.MotionEvent
import kotlin.math.hypot

class InputController {

    // Virtual Analog Joystick (Left thumb zone)
    val joystickZone = RectF()
    var joystickBaseX = 0f
    var joystickBaseY = 0f
    var joystickKnobX = 0f
    var joystickKnobY = 0f
    var joystickRadius = 72f
    var joystickPointerId = -1
    var joystickNormX = 0f
    var joystickNormY = 0f

    // Legacy bounds kept for compatibility
    val btnLeft = RectF()
    val btnRight = RectF()

    // Ergonomic Arc Action Buttons (Right thumb zone)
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

    // Continuous visual press states for modern tactile feedback
    var jumpHeld = false
    var dashHeld = false
    var basicAttackHeld = false
    var specialSpellHeld = false
    var cycleSpellHeld = false
    var interactHeld = false
    var pauseHeld = false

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

    private var swipeJumpTriggered = false

    fun updateLayout(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val margin = width * 0.026f

        // Left 42% of screen acts as responsive virtual joystick area
        joystickZone.set(0f, height * 0.25f, width * 0.42f, height)
        joystickRadius = (height * 0.115f).coerceIn(58f, 115f)
        joystickBaseX = margin + joystickRadius * 1.25f
        joystickBaseY = height - margin - joystickRadius * 1.15f
        if (joystickPointerId == -1) {
            joystickKnobX = joystickBaseX
            joystickKnobY = joystickBaseY
        }

        // Legacy fallback hitboxes mapped around joystick
        btnLeft.set(joystickBaseX - joystickRadius * 1.3f, joystickBaseY - joystickRadius * 0.8f, joystickBaseX - 6f, joystickBaseY + joystickRadius * 0.8f)
        btnRight.set(joystickBaseX + 6f, joystickBaseY - joystickRadius * 0.8f, joystickBaseX + joystickRadius * 1.3f, joystickBaseY + joystickRadius * 0.8f)

        // Ergonomic thumb-arc layout on bottom-right
        val primaryR = height * 0.088f   // Jump & Basic Attack (largest, easiest to reach)
        val secondaryR = height * 0.068f // Special, Shield, Dash, Interact
        val smallR = height * 0.052f     // Cycle Spell & Pause

        val anchorX = width - margin - primaryR
        val anchorY = height - margin - primaryR

        // Primary bottom-right: JUMP (outer) & SPARK/ATTACK (inner)
        setCircleBounds(btnJump, anchorX, anchorY, primaryR)
        setCircleBounds(btnBasicAttack, anchorX - primaryR * 2.15f, anchorY + primaryR * 0.08f, primaryR * 0.94f)

        // Inner arc: SHIELD & SPECIAL SPELL
        setCircleBounds(btnShield, anchorX - primaryR * 3.85f, anchorY - primaryR * 0.35f, secondaryR)
        setCircleBounds(btnSpecialSpell, anchorX - primaryR * 2.35f, anchorY - primaryR * 1.85f, secondaryR * 1.05f)

        // Upper arc: DASH & INTERACT
        setCircleBounds(btnDash, anchorX - primaryR * 0.25f, anchorY - primaryR * 2.15f, secondaryR)
        setCircleBounds(btnInteract, anchorX - primaryR * 3.75f, anchorY - primaryR * 2.05f, secondaryR * 0.92f)

        // Spell switcher pill above Special Spell
        setCircleBounds(btnCycleSpell, anchorX - primaryR * 1.35f, anchorY - primaryR * 3.25f, smallR)

        // Top-right clean pause button
        setCircleBounds(btnPause, width - margin - smallR, margin + smallR, smallR)
    }

    private fun setCircleBounds(rect: RectF, cx: Float, cy: Float, radius: Float) {
        rect.set(cx - radius, cy - radius, cx + radius, cy + radius)
    }

    private fun isInsideCircle(rect: RectF, x: Float, y: Float, padFactor: Float = 1.12f): Boolean {
        val r = (rect.width() * 0.5f) * padFactor
        return hypot(x - rect.centerX(), y - rect.centerY()) <= r
    }

    fun onTouchEvent(event: MotionEvent, isPlaying: Boolean) {
        val action = event.actionMasked
        if (!isPlaying) {
            joystickPointerId = -1
            joystickNormX = 0f
            joystickNormY = 0f
            moveLeftPressed = false
            moveRightPressed = false
            shieldHeld = false
            if (action == MotionEvent.ACTION_DOWN) {
                lastTapX = event.x
                lastTapY = event.y
                screenTapConsumed = true
            }
            return
        }

        val actionIdx = event.actionIndex
        val pointerId = event.getPointerId(actionIdx)

        // Handle Joystick pointer acquisition
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            val tx = event.getX(actionIdx)
            val ty = event.getY(actionIdx)

            if (joystickPointerId == -1 && joystickZone.contains(tx, ty)) {
                joystickPointerId = pointerId
                // Dynamic floating anchor within comfortable bottom-left bounds
                joystickBaseX = tx.coerceIn(joystickRadius * 1.15f, joystickZone.right - joystickRadius * 1.15f)
                joystickBaseY = ty.coerceIn(joystickZone.top + joystickRadius * 1.15f, joystickZone.bottom - joystickRadius * 1.05f)
                joystickKnobX = joystickBaseX
                joystickKnobY = joystickBaseY
                joystickNormX = 0f
                joystickNormY = 0f
                swipeJumpTriggered = false
            } else {
                if (isInsideCircle(btnJump, tx, ty)) jumpJustPressed = true
                if (isInsideCircle(btnDash, tx, ty)) dashJustPressed = true
                if (isInsideCircle(btnBasicAttack, tx, ty)) basicAttackJustPressed = true
                if (isInsideCircle(btnSpecialSpell, tx, ty)) specialSpellJustPressed = true
                if (isInsideCircle(btnCycleSpell, tx, ty)) cycleSpellJustPressed = true
                if (isInsideCircle(btnInteract, tx, ty)) interactJustPressed = true
                if (isInsideCircle(btnPause, tx, ty)) pauseJustPressed = true
            }
        }

        // Release joystick if its finger lifted
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL ||
            (action == MotionEvent.ACTION_POINTER_UP && pointerId == joystickPointerId)
        ) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL || pointerId == joystickPointerId) {
                joystickPointerId = -1
                joystickNormX = 0f
                joystickNormY = 0f
                swipeJumpTriggered = false
            }
        }

        // Evaluate all active pointers for continuous movement and button hold states
        var left = false
        var right = false
        var shield = false
        var jumpH = false
        var dashH = false
        var atkH = false
        var specH = false
        var cycH = false
        var intH = false
        var pauseH = false

        val count = event.pointerCount
        for (i in 0 until count) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL ||
                (action == MotionEvent.ACTION_POINTER_UP && i == actionIdx)
            ) {
                continue
            }

            val pid = event.getPointerId(i)
            val px = event.getX(i)
            val py = event.getY(i)

            if (pid == joystickPointerId) {
                val dx = px - joystickBaseX
                val dy = py - joystickBaseY
                val dist = hypot(dx, dy)
                val clampedDist = dist.coerceAtMost(joystickRadius)
                if (dist > 0.001f) {
                    val scale = clampedDist / dist
                    joystickKnobX = joystickBaseX + dx * scale
                    joystickKnobY = joystickBaseY + dy * scale
                    joystickNormX = (dx * scale) / joystickRadius
                    joystickNormY = (dy * scale) / joystickRadius
                } else {
                    joystickKnobX = joystickBaseX
                    joystickKnobY = joystickBaseY
                    joystickNormX = 0f
                    joystickNormY = 0f
                }

                val deadzone = 0.22f
                if (joystickNormX < -deadzone) left = true
                if (joystickNormX > deadzone) right = true

                // Upward flick on virtual stick triggers jump smoothly
                if (joystickNormY < -0.68f && !swipeJumpTriggered) {
                    jumpJustPressed = true
                    swipeJumpTriggered = true
                } else if (joystickNormY > -0.35f) {
                    swipeJumpTriggered = false
                }
            } else {
                if (isInsideCircle(btnShield, px, py)) {
                    shield = true
                }
                if (isInsideCircle(btnJump, px, py)) jumpH = true
                if (isInsideCircle(btnDash, px, py)) dashH = true
                if (isInsideCircle(btnBasicAttack, px, py)) atkH = true
                if (isInsideCircle(btnSpecialSpell, px, py)) specH = true
                if (isInsideCircle(btnCycleSpell, px, py)) cycH = true
                if (isInsideCircle(btnInteract, px, py)) intH = true
                if (isInsideCircle(btnPause, px, py)) pauseH = true
            }
        }

        if (joystickPointerId == -1) {
            joystickKnobX += (joystickBaseX - joystickKnobX) * 0.45f
            joystickKnobY += (joystickBaseY - joystickKnobY) * 0.45f
        }

        moveLeftPressed = left
        moveRightPressed = right
        shieldHeld = shield
        jumpHeld = jumpH
        dashHeld = dashH
        basicAttackHeld = atkH
        specialSpellHeld = specH
        cycleSpellHeld = cycH
        interactHeld = intH
        pauseHeld = pauseH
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
