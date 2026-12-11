package com.youwillbemine.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.animation.ValueAnimator
import android.view.animation.DecelerateInterpolator
import java.io.File

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        setContentView(GameMenuView(this) { finishAffinity() })
    }
}

private class GameMenuView(
    context: android.content.Context,
    private val quitApp: () -> Unit
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val buttons = mutableListOf<Pair<RectF, String>>()
    private var page = "menu"
    private var transition = false
    private var transitionAlpha = 0f
    private var pressedButton = -1
    private var pressScale = 1f
    private var pageAfterTransition = ""
    private val saveFile = File(context.filesDir, "savegame.json")

    private fun hasSave() = saveFile.exists()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        if (page == "menu") drawMenu(canvas, w, h)
        else drawPlaceholderPage(canvas, w, h)

        if (transition) {
            paint.color = Color.argb((transitionAlpha * 255).toInt(), 0, 0, 0)
            canvas.drawRect(0f, 0f, w, h, paint)
        }
    }

    private fun drawMenu(canvas: Canvas, w: Float, h: Float) {
        // Temporary monochrome background. Replace with the generated school artwork later.
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, w, h,
            intArrayOf(Color.rgb(248, 248, 246), Color.rgb(220, 220, 218)),
            null, android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Simple manga-style frame lines.
        paint.color = Color.BLACK
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawRect(12f, 12f, w - 12f, h - 12f, paint)
        paint.style = Paint.Style.FILL

        // Title area.
        paint.color = Color.BLACK
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
        paint.textSize = h * 0.105f
        canvas.drawText("YOU WILL BE MINE", w * 0.075f, h * 0.23f, paint)

        paint.textSize = h * 0.027f
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        canvas.drawText("AN ORIGINAL STORY", w * 0.08f, h * 0.285f, paint)

        // Character placeholder on the right, intentionally temporary.
        val cx = w * 0.76f
        val cy = h * 0.57f
        paint.color = Color.rgb(238, 238, 236)
        canvas.drawOval(cx - w * 0.13f, cy - h * 0.31f, cx + w * 0.13f, cy + h * 0.31f, paint)
        paint.color = Color.BLACK
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawOval(cx - w * 0.13f, cy - h * 0.31f, cx + w * 0.13f, cy + h * 0.31f, paint)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = h * 0.035f
        canvas.drawText("CHARACTER ART", cx, h * 0.94f, paint)

        buttons.clear()
        val left = w * 0.08f
        val bw = w * 0.34f
        val bh = h * 0.105f
        val gap = h * 0.035f
        val firstY = h * 0.39f
        val labels = listOf(if (hasSave()) "PLAY GAME" else "MULAI GAME", "SETTING", "QUIT GAME")
        labels.forEachIndexed { index, label ->
            val top = firstY + index * (bh + gap)
            val rect = RectF(left, top, left + bw, top + bh)
            buttons.add(rect to label)
            val scale = if (pressedButton == index) pressScale else 1f
            val save = canvas.save()
            canvas.scale(scale, scale, rect.centerX(), rect.centerY())
            paint.color = if (pressedButton == index) Color.BLACK else Color.WHITE
            canvas.drawRoundRect(rect, 12f, 12f, paint)
            paint.color = Color.BLACK
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            canvas.drawRoundRect(rect, 12f, 12f, paint)
            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            paint.textSize = h * 0.038f
            paint.color = if (pressedButton == index) Color.WHITE else Color.BLACK
            canvas.drawText(label, rect.centerX(), rect.centerY() + h * 0.013f, paint)
            canvas.restoreToCount(save)
        }
    }

    private fun drawPlaceholderPage(canvas: Canvas, w: Float, h: Float) {
        canvas.drawColor(Color.BLACK)
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        paint.textSize = h * 0.065f
        val heading = when (page) {
            "game" -> "GAME SCREEN - COMING SOON"
            "settings" -> "SETTINGS - COMING SOON"
            else -> ""
        }
        canvas.drawText(heading, w / 2f, h / 2f, paint)

        val back = RectF(w - w * 0.19f, h - h * 0.16f, w - w * 0.045f, h - h * 0.055f)
        paint.color = Color.WHITE
        canvas.drawRoundRect(back, 10f, 10f, paint)
        paint.color = Color.BLACK
        paint.textSize = h * 0.035f
        canvas.drawText("KEMBALI", back.centerX(), back.centerY() + h * 0.012f, paint)
        buttons.clear()
        buttons.add(back to "BACK")
    }

    private fun startTransition(destination: String) {
        if (transition) return
        transition = true
        pageAfterTransition = destination
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1000L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                transitionAlpha = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        postDelayed({
            when (pageAfterTransition) {
                "quit" -> quitApp()
                "game" -> {
                    if (!hasSave()) {
                        saveFile.writeText("""{"started":true,"version":1}""")
                    }
                    page = "game"
                }
                "settings" -> page = "settings"
                "menu" -> page = "menu"
            }
            transitionAlpha = 1f
            invalidate()
            ValueAnimator.ofFloat(1f, 0f).apply {
                duration = 180L
                addUpdateListener {
                    transitionAlpha = it.animatedValue as Float
                    invalidate()
                    if (it.animatedFraction >= 1f) transition = false
                }
                start()
            }
        }, 1000L)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                pressedButton = buttons.indexOfFirst { it.first.contains(event.x, event.y) }
                if (pressedButton >= 0) {
                    ValueAnimator.ofFloat(1f, 0.95f).apply {
                        duration = 90L
                        addUpdateListener { pressScale = it.animatedValue as Float; invalidate() }
                        start()
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val index = pressedButton
                val hit = index >= 0 && buttons.getOrNull(index)?.first?.contains(event.x, event.y) == true
                pressedButton = -1
                ValueAnimator.ofFloat(0.95f, 1f).apply {
                    duration = 120L
                    addUpdateListener { pressScale = it.animatedValue as Float; invalidate() }
                    start()
                }
                if (hit && !transition) {
                    if (page == "menu") {
                        when (index) {
                            0 -> startTransition("game")
                            1 -> startTransition("settings")
                            2 -> startTransition("quit")
                        }
                    } else if (index == 0) {
                        startTransition("menu")
                    }
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                pressedButton = -1
                pressScale = 1f
                invalidate()
                return true
            }
        }
        return true
    }
}
