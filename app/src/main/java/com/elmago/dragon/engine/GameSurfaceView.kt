package com.elmago.dragon.engine

import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.elmago.dragon.audio.HapticFeedbackManager
import com.elmago.dragon.audio.RetroAudioEngine
import com.elmago.dragon.data.GamePersistenceManager
import com.elmago.dragon.data.OnlineLeaderboardService
import com.elmago.dragon.render.WorldRenderer

class GameSurfaceView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    private var gameThread: GameLoopThread? = null
    private val inputController = InputController()
    private val audioEngine = RetroAudioEngine()
    private val hapticManager = HapticFeedbackManager(context)
    private val persistence = GamePersistenceManager(context)
    private val leaderboardService = OnlineLeaderboardService(context, persistence)
    private val worldEngine = WorldEngine(persistence, leaderboardService, audioEngine, hapticManager)
    private val worldRenderer = WorldRenderer(worldEngine, inputController)

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        inputController.updateLayout(width.toFloat(), height.toFloat())
        startLoop()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        inputController.updateLayout(width.toFloat(), height.toFloat())
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        stopLoop()
    }

    fun resumeGame() {
        if (holder.surface.isValid) {
            startLoop()
        }
    }

    fun pauseGame() {
        synchronized(holder) {
            if (worldEngine.state == GameState.PLAYING) {
                worldEngine.state = GameState.PAUSED
            }
        }
        stopLoop()
    }

    fun releaseResources() {
        stopLoop()
        audioEngine.release()
    }

    private fun startLoop() {
        if (gameThread?.running == true) return
        gameThread = GameLoopThread(holder, this).apply {
            running = true
            start()
        }
    }

    private fun stopLoop() {
        gameThread?.let { thread ->
            thread.running = false
            try {
                thread.join(500)
            } catch (_: InterruptedException) {
            }
        }
        gameThread = null
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        synchronized(holder) {
            val isPlaying = worldEngine.state == GameState.PLAYING
            inputController.onTouchEvent(event, isPlaying)
            if (!isPlaying && inputController.screenTapConsumed) {
                worldRenderer.handleOverlayTap(
                    inputController.lastTapX,
                    inputController.lastTapY,
                    width.toFloat(),
                    height.toFloat()
                )
                inputController.consumeSingleFrameTriggers()
            }
        }
        performClick()
        return true
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }

    fun updateGame(dt: Float) {
        worldEngine.update(dt, inputController)
        inputController.consumeSingleFrameTriggers()
    }

    fun renderGame(canvas: Canvas) {
        worldRenderer.render(canvas, width.toFloat(), height.toFloat())
    }
}
