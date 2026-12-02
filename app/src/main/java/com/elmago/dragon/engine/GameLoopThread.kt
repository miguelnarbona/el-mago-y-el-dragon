package com.elmago.dragon.engine

import android.graphics.Canvas
import android.view.SurfaceHolder

class GameLoopThread(
    private val surfaceHolder: SurfaceHolder,
    private val gameView: GameSurfaceView
) : Thread("MagoDragonGameLoop") {

    @Volatile
    var running: Boolean = false

    private val targetFps = 60
    private val targetFrameTimeNanos = 1_000_000_000L / targetFps

    override fun run() {
        var lastTimeNanos = System.nanoTime()

        while (running) {
            val frameStart = System.nanoTime()
            val rawDt = (frameStart - lastTimeNanos) / 1_000_000_000f
            lastTimeNanos = frameStart
            val dt = rawDt.coerceIn(0.001f, 0.05f)

            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockHardwareCanvas()
                if (canvas != null) {
                    synchronized(surfaceHolder) {
                        gameView.updateGame(dt)
                        gameView.renderGame(canvas)
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {
                    }
                }
            }

            val elapsed = System.nanoTime() - frameStart
            val sleepNanos = targetFrameTimeNanos - elapsed
            if (sleepNanos > 0L) {
                try {
                    sleep(sleepNanos / 1_000_000L, (sleepNanos % 1_000_000L).toInt())
                } catch (_: InterruptedException) {
                }
            }
        }
    }
}
