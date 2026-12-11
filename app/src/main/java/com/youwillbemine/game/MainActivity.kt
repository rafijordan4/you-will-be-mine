package com.youwillbemine.game

import android.app.Activity
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import java.io.File

class MainActivity : Activity() {
    private lateinit var gameView: GameMenuView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        gameView = GameMenuView()
        setContentView(gameView)
    }

    private inner class GameMenuView : View(this@MainActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val character: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.character)
        private val logo: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.game_logo)
        private val saveFile = File(filesDir, "savegame.json")

        private var page = Page.MENU
        private var pressed = -1
        private var pressScale = 1f
        private var transitionAlpha = 0f
        private var transitioning = false
        private var transitionTarget = Page.MENU
        private var transitionStart = 0L
        private val buttons = mutableListOf<RectF>()

        private enum class Page { MENU, SETTING, GAME }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            canvas.drawColor(Color.rgb(12, 12, 14))
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = Color.WHITE
            canvas.drawRoundRect(RectF(w*0.025f,h*0.045f,w*0.975f,h*0.955f),24f,24f,paint)
            paint.style = Paint.Style.FILL

            buttons.clear()
            when (page) {
                Page.MENU -> drawMenu(canvas,w,h)
                Page.SETTING -> drawPlaceholder(canvas,w,h,"SETTING")
                Page.GAME -> drawPlaceholder(canvas,w,h,"GAME")
            }

            if (transitioning) {
                val elapsed = System.currentTimeMillis() - transitionStart
                val half = 500L
                transitionAlpha = if (elapsed < half) elapsed / half.toFloat()
                    else (1f - (elapsed-half) / half.toFloat()).coerceIn(0f,1f)
                if (elapsed >= 1000L) {
                    transitioning = false
                    transitionAlpha = 0f
                } else {
                    paint.color = Color.BLACK
                    canvas.drawRect(0f,0f,w,h,paint)
                    paint.color = Color.BLACK
                    paint.alpha = (transitionAlpha*255).toInt()
                    canvas.drawRect(0f,0f,w,h,paint)
                    paint.alpha = 255
                    postInvalidateOnAnimation()
                }
            }
        }

        private fun drawMenu(c: Canvas,w: Float,h: Float) {
            // Logo at upper left/center
            val logoRect = fitRect(logo, w*0.04f, h*0.05f, w*0.55f, h*0.42f)
            paint.alpha = 255
            c.drawBitmap(logo,null,logoRect,paint)

            // Main character artwork on the right
            val charRect = fitRect(character, w*0.40f, h*0.03f, w*0.54f, h*0.94f)
            c.drawBitmap(character,null,charRect,paint)

            val labels = arrayOf(if (saveFile.exists()) "PLAY GAME" else "MULAI GAME", "SETTING", "QUIT GAME")
            val bx = w*0.08f
            val bw = w*0.42f
            val bh = h*0.14f
            val gap = h*0.045f
            val startY = h*0.47f
            for (i in labels.indices) {
                val r = RectF(bx,startY+i*(bh+gap),bx+bw,startY+i*(bh+gap)+bh)
                buttons.add(r)
                drawButton(c,r,labels[i],i==pressed)
            }
        }

        private fun drawPlaceholder(c: Canvas,w: Float,h: Float,title: String) {
            paint.color = Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create("sans-serif-black",Typeface.BOLD)
            paint.textSize = h*0.12f
            c.drawText(title,w/2f,h*0.35f,paint)
            val back = RectF(w*0.72f,h*0.78f,w*0.94f,h*0.91f)
            buttons.add(back)
            drawButton(c,back,"KEMBALI",pressed==0)
        }

        private fun drawButton(c: Canvas,r: RectF,label: String,isPressed: Boolean) {
            val scale = if (isPressed) 0.94f else 1f
            val cx=r.centerX(); val cy=r.centerY()
            val rr=RectF(cx-r.width()*scale/2f,cy-r.height()*scale/2f,
                cx+r.width()*scale/2f,cy+r.height()*scale/2f)
            paint.color = Color.WHITE
            paint.style = Paint.Style.FILL
            c.drawRoundRect(rr,18f,18f,paint)
            paint.color = Color.BLACK
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            c.drawRoundRect(rr,18f,18f,paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.BLACK
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create("sans-serif",Typeface.BOLD)
            paint.textSize = rr.height()*0.34f
            c.drawText(label,rr.centerX(),rr.centerY()- (paint.ascent()+paint.descent())/2f,paint)
        }

        private fun fitRect(bitmap: Bitmap,left: Float,top: Float,maxW: Float,maxH: Float): RectF {
            val scale=minOf(maxW/bitmap.width,maxH/bitmap.height)
            val bw=bitmap.width*scale; val bh=bitmap.height*scale
            return RectF(left+(maxW-bw)/2f,top+(maxH-bh)/2f,left+(maxW+bw)/2f,top+(maxH+bh)/2f)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val x=event.x; val y=event.y
            when(event.action) {
                MotionEvent.ACTION_DOWN -> {
                    pressed=buttons.indexOfFirst { it.contains(x,y) }
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    val hit=buttons.indexOfFirst { it.contains(x,y) }
                    val was=pressed
                    pressed=-1
                    invalidate()
                    if (hit>=0 && hit==was) handleButton(hit)
                    return true
                }
                MotionEvent.ACTION_CANCEL -> { pressed=-1; invalidate(); return true }
            }
            return true
        }

        private fun handleButton(index: Int) {
            when(page) {
                Page.MENU -> when(index) {
                    0 -> {
                        if (!saveFile.exists()) saveFile.writeText("{\"created\":true}")
                        transitionTo(Page.GAME)
                    }
                    1 -> transitionTo(Page.SETTING)
                    2 -> finish()
                }
                Page.SETTING, Page.GAME -> if (index==0) transitionTo(Page.MENU)
            }
        }

        private fun transitionTo(target: Page) {
            page=target
            transitioning=true
            transitionStart=System.currentTimeMillis()
            invalidate()
        }
    }
}
