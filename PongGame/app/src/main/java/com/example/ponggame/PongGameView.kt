package com.example.ponggame

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.random.Random

class PongGameView(context: Context) : View(context) {

    // Game state
    enum class GameState { WAITING, PLAYING, PAUSED, GAME_OVER }
    private var gameState = GameState.WAITING

    // Dimensions
    private var screenW = 0f
    private var screenH = 0f

    // Paddle dimensions
    private val paddleWidth = 200f
    private val paddleHeight = 30f
    private val paddleMargin = 80f

    // Ball
    private var ballX = 0f
    private var ballY = 0f
    private var ballRadius = 22f
    private var ballVX = 0f
    private var ballVY = 0f
    private val baseBallSpeed = 18f
    private val maxBallSpeed = 40f
    private val speedIncrement = 0.5f

    // Paddles (player = bottom, CPU = top)
    private var playerPaddleX = 0f
    private var cpuPaddleX = 0f

    // Scores
    private var playerScore = 0
    private var cpuScore = 0
    private val winScore = 7

    // CPU difficulty
    private val cpuSpeed = 10f
    private val cpuReactionDelay = 3  // frames of lag

    // Touch tracking
    private var touchX = -1f

    // Paint objects
    private val ballPaint = Paint().apply {
        color = Color.WHITE
        isAntiAlias = true
    }
    private val paddlePaint = Paint().apply {
        color = Color.WHITE
        isAntiAlias = true
    }
    private val playerPaddlePaint = Paint().apply {
        color = Color.CYAN
        isAntiAlias = true
    }
    private val cpuPaddlePaint = Paint().apply {
        color = Color.RED
        isAntiAlias = true
    }
    private val textPaint = Paint().apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }
    private val dividerPaint = Paint().apply {
        color = Color.argb(80, 255, 255, 255)
        strokeWidth = 4f
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(20f, 20f), 0f)
    }
    private val scorePaint = Paint().apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    // Game loop
    private val handler = Handler(Looper.getMainLooper())
    private val frameMs = 16L  // ~60fps
    private val gameLoop = object : Runnable {
        override fun run() {
            if (gameState == GameState.PLAYING) {
                update()
                invalidate()
                handler.postDelayed(this, frameMs)
            }
        }
    }

    // CPU smoothing
    private var cpuTargetX = 0f
    private var frameCount = 0

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        screenW = w.toFloat()
        screenH = h.toFloat()
        resetPositions()
    }

    private fun resetPositions() {
        playerPaddleX = screenW / 2f
        cpuPaddleX = screenW / 2f
        cpuTargetX = screenW / 2f
        ballX = screenW / 2f
        ballY = screenH / 2f
        launchBall()
    }

    private fun launchBall() {
        val angle = (30 + Random.nextInt(31)) * Math.PI / 180.0
        val dirX = if (Random.nextBoolean()) 1f else -1f
        val dirY = if (Random.nextBoolean()) 1f else -1f
        ballVX = (baseBallSpeed * Math.cos(angle) * dirX).toFloat()
        ballVY = (baseBallSpeed * Math.sin(angle) * dirY).toFloat()
    }

    private fun update() {
        frameCount++

        // Move ball
        ballX += ballVX
        ballY += ballVY

        // Wall bounces (left/right)
        if (ballX - ballRadius <= 0f) {
            ballX = ballRadius
            ballVX = abs(ballVX)
        } else if (ballX + ballRadius >= screenW) {
            ballX = screenW - ballRadius
            ballVX = -abs(ballVX)
        }

        val playerPaddleY = screenH - paddleMargin - paddleHeight
        val cpuPaddleY = paddleMargin

        // Player paddle collision (ball going down)
        if (ballVY > 0) {
            val ballBottom = ballY + ballRadius
            if (ballBottom >= playerPaddleY &&
                ballBottom <= playerPaddleY + paddleHeight + abs(ballVY) &&
                ballX >= playerPaddleX - paddleWidth / 2f &&
                ballX <= playerPaddleX + paddleWidth / 2f
            ) {
                ballY = playerPaddleY - ballRadius
                val hitOffset = (ballX - playerPaddleX) / (paddleWidth / 2f)
                ballVX = hitOffset * baseBallSpeed * 1.2f
                ballVY = -abs(ballVY) * 1.05f
                clampBallSpeed()
            }
        }

        // CPU paddle collision (ball going up)
        if (ballVY < 0) {
            val ballTop = ballY - ballRadius
            val cpuBottom = cpuPaddleY + paddleHeight
            if (ballTop <= cpuBottom &&
                ballTop >= cpuPaddleY - abs(ballVY) &&
                ballX >= cpuPaddleX - paddleWidth / 2f &&
                ballX <= cpuPaddleX + paddleWidth / 2f
            ) {
                ballY = cpuBottom + ballRadius
                val hitOffset = (ballX - cpuPaddleX) / (paddleWidth / 2f)
                ballVX = hitOffset * baseBallSpeed * 1.2f
                ballVY = abs(ballVY) * 1.05f
                clampBallSpeed()
            }
        }

        // CPU AI: update target every few frames for reaction delay
        if (frameCount % cpuReactionDelay == 0) {
            cpuTargetX = ballX
        }
        val cpuDiff = cpuTargetX - cpuPaddleX
        if (abs(cpuDiff) > cpuSpeed) {
            cpuPaddleX += if (cpuDiff > 0) cpuSpeed else -cpuSpeed
        } else {
            cpuPaddleX = cpuTargetX
        }
        cpuPaddleX = cpuPaddleX.coerceIn(paddleWidth / 2f, screenW - paddleWidth / 2f)

        // Player paddle follows touch
        if (touchX >= 0f) {
            playerPaddleX = touchX.coerceIn(paddleWidth / 2f, screenW - paddleWidth / 2f)
        }

        // Scoring
        if (ballY - ballRadius > screenH) {
            cpuScore++
            checkWin() || resetBall(toPlayer = false)
        } else if (ballY + ballRadius < 0f) {
            playerScore++
            checkWin() || resetBall(toPlayer = true)
        }
    }

    private fun clampBallSpeed() {
        val speed = Math.sqrt((ballVX * ballVX + ballVY * ballVY).toDouble()).toFloat()
        if (speed > maxBallSpeed) {
            val scale = maxBallSpeed / speed
            ballVX *= scale
            ballVY *= scale
        }
    }

    private fun checkWin(): Boolean {
        if (playerScore >= winScore || cpuScore >= winScore) {
            gameState = GameState.GAME_OVER
            handler.removeCallbacks(gameLoop)
            invalidate()
            return true
        }
        return false
    }

    private fun resetBall(toPlayer: Boolean): Boolean {
        ballX = screenW / 2f
        ballY = screenH / 2f
        val angle = (30 + Random.nextInt(31)) * Math.PI / 180.0
        val dirX = if (Random.nextBoolean()) 1f else -1f
        ballVY = (baseBallSpeed * Math.sin(angle) * if (toPlayer) 1 else -1).toFloat()
        ballVX = (baseBallSpeed * Math.cos(angle) * dirX).toFloat()
        return false
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)

        if (screenW == 0f) return

        val playerPaddleY = screenH - paddleMargin - paddleHeight
        val cpuPaddleY = paddleMargin

        // Draw center divider
        canvas.drawLine(0f, screenH / 2f, screenW, screenH / 2f, dividerPaint)

        // Draw scores
        scorePaint.textSize = screenW * 0.12f
        canvas.drawText(playerScore.toString(), screenW * 0.75f, screenH / 2f - 20f, scorePaint)
        canvas.drawText(cpuScore.toString(), screenW * 0.25f, screenH / 2f + scorePaint.textSize, scorePaint)

        // Draw labels
        textPaint.textSize = screenW * 0.04f
        textPaint.color = Color.argb(150, 0, 255, 255)
        canvas.drawText("YOU", screenW * 0.75f, screenH / 2f + scorePaint.textSize + textPaint.textSize + 10f, textPaint)
        textPaint.color = Color.argb(150, 255, 80, 80)
        canvas.drawText("CPU", screenW * 0.25f, screenH / 2f - 30f, textPaint)

        // Draw paddles
        val playerRect = RectF(
            playerPaddleX - paddleWidth / 2f, playerPaddleY,
            playerPaddleX + paddleWidth / 2f, playerPaddleY + paddleHeight
        )
        val cpuRect = RectF(
            cpuPaddleX - paddleWidth / 2f, cpuPaddleY,
            cpuPaddleX + paddleWidth / 2f, cpuPaddleY + paddleHeight
        )
        canvas.drawRoundRect(playerRect, 15f, 15f, playerPaddlePaint)
        canvas.drawRoundRect(cpuRect, 15f, 15f, cpuPaddlePaint)

        // Draw ball
        canvas.drawCircle(ballX, ballY, ballRadius, ballPaint)

        // Overlay messages
        when (gameState) {
            GameState.WAITING -> drawCenteredMessage(canvas, "PONG", "Tap to Start")
            GameState.PAUSED -> drawCenteredMessage(canvas, "PAUSED", "Tap to Resume")
            GameState.GAME_OVER -> {
                val winner = if (playerScore >= winScore) "YOU WIN!" else "CPU WINS!"
                drawCenteredMessage(canvas, winner, "Tap to Play Again")
            }
            GameState.PLAYING -> {}
        }
    }

    private fun drawCenteredMessage(canvas: Canvas, title: String, subtitle: String) {
        // Semi-transparent overlay
        val overlayPaint = Paint().apply {
            color = Color.argb(160, 0, 0, 0)
        }
        canvas.drawRect(0f, 0f, screenW, screenH, overlayPaint)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textSize = screenW * 0.18f
        }
        val subtitlePaint = Paint().apply {
            color = Color.argb(200, 200, 200, 200)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            textSize = screenW * 0.055f
        }

        canvas.drawText(title, screenW / 2f, screenH / 2f - 30f, titlePaint)
        canvas.drawText(subtitle, screenW / 2f, screenH / 2f + subtitlePaint.textSize + 20f, subtitlePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchX = event.x
                when (gameState) {
                    GameState.WAITING -> startGame()
                    GameState.PAUSED -> resumeGame()
                    GameState.GAME_OVER -> restartGame()
                    GameState.PLAYING -> {}
                }
            }
            MotionEvent.ACTION_MOVE -> touchX = event.x
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> touchX = -1f
        }
        return true
    }

    private fun startGame() {
        gameState = GameState.PLAYING
        resetPositions()
        handler.post(gameLoop)
    }

    private fun resumeGame() {
        gameState = GameState.PLAYING
        handler.post(gameLoop)
    }

    private fun restartGame() {
        playerScore = 0
        cpuScore = 0
        gameState = GameState.PLAYING
        resetPositions()
        handler.post(gameLoop)
    }

    fun pauseGame() {
        if (gameState == GameState.PLAYING) {
            gameState = GameState.PAUSED
            handler.removeCallbacks(gameLoop)
            invalidate()
        }
    }

    fun resumeFromActivity() {
        if (gameState == GameState.PAUSED) {
            resumeGame()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(gameLoop)
    }
}
