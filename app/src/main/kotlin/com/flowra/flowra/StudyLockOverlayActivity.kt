package com.flowra.flowra

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

/**
 * Full-screen Study Lock overlay shown when a blocked app is launched during
 * an active Study Lock session. Buttonless by design: pressing Back redirects
 * to the launcher home screen. Styled with layered obsidian glass, single
 * top-left light direction, vector shield emblem, and live circular timer ring.
 */
class StudyLockOverlayActivity : ComponentActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var timerTextView: TextView
    private lateinit var attemptTextView: TextView
    private lateinit var taskNameView: TextView
    private lateinit var quoteTextView: TextView
    private lateinit var ringBar: ProgressBar

    private val quotes = listOf(
        "\"Focus is a muscle. Every distraction resisted makes it stronger.\"",
        "\"Discipline is choosing what you want most over what you want now.\"",
        "\"Your future is built by what you protect today.\"",
        "\"Small protected blocks compound into big results.\"",
        "\"Close the noise. Finish the session you promised yourself.\"",
    )

    private val timerRunnable = object : Runnable {
        override fun run() {
            if (!StudyLockManager.isLockActive) {
                finish()
                return
            }

            val remainingSeconds = StudyLockManager.getRemainingSeconds()
            if (remainingSeconds <= 0) {
                finish()
                return
            }

            val total = (StudyLockManager.durationMinutes * 60L).coerceAtLeast(1L)
            val pct = (((total - remainingSeconds).toDouble() / total.toDouble()) * 1000.0)
                .toInt()
                .coerceIn(0, 1000)

            taskNameView.text = StudyLockManager.currentTaskTitle
            timerTextView.text = formatDuration(remainingSeconds)
            ringBar.progress = pct
            attemptTextView.text = "Blocked attempts: ${StudyLockManager.blockedAttemptsCount}"

            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = createOverlayView()
        setContentView(root)

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            v.setPadding(
                dp(24) + bars.left,
                dp(36) + bars.top,
                dp(24) + bars.right,
                dp(36) + bars.bottom,
            )
            insets
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    startActivity(homeIntent)
                    finish()
                }
            },
        )
    }

    override fun onResume() {
        super.onResume()
        if (!StudyLockManager.isLockActive) {
            finish()
            return
        }
        handler.post(timerRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(timerRunnable)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun createOverlayView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = object : Drawable() {
                private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                override fun draw(canvas: Canvas) {
                    val w = bounds.width().toFloat()
                    val h = bounds.height().toFloat()
                    bgPaint.shader = RadialGradient(
                        w * 0.28f,
                        h * 0.14f,
                        maxOf(w, h) * 0.9f,
                        intArrayOf(
                            Color.parseColor("#24204D"),
                            Color.parseColor("#111322"),
                            Color.parseColor("#08090F"),
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                    canvas.drawRect(0f, 0f, w, h, bgPaint)
                }

                override fun setAlpha(alpha: Int) {}
                override fun setColorFilter(colorFilter: ColorFilter?) {}
                @Deprecated("Deprecated in Java")
                override fun getOpacity(): Int = PixelFormat.OPAQUE
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT,
            )
        }

        // Top pill badge
        val statusBadge = TextView(this).apply {
            text = "Study Lock active"
            textSize = 12.5f
            setTextColor(Color.parseColor("#C7CCFF"))
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#242854"))
                cornerRadius = dp(999).toFloat()
                setStroke(dp(1), Color.parseColor("#5F67E8"))
            }
        }
        root.addView(statusBadge)

        // Sculpted vector shield emblem (no emoji)
        val shieldView = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(96), dp(96)).apply {
                topMargin = dp(24)
                bottomMargin = dp(18)
            }
            background = ShieldEmblemDrawable(resources.displayMetrics.density)
        }
        root.addView(shieldView)

        val headerTitle = TextView(this).apply {
            text = "Stay focused"
            textSize = 29f
            setTextColor(Color.parseColor("#F5F7FF"))
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        root.addView(headerTitle)

        taskNameView = TextView(this).apply {
            text = StudyLockManager.currentTaskTitle
            textSize = 16.5f
            setTextColor(Color.parseColor("#A5B4FC"))
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(24))
        }
        root.addView(taskNameView)

        // Glass bezel timer panel
        val timerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(26), dp(24), dp(26))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#20243B"),
                    Color.parseColor("#141724"),
                ),
            ).apply {
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), Color.parseColor("#474D78"))
            }
            elevation = dp(12).toFloat()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                setMargins(dp(4), 0, dp(4), dp(20))
            }
        }

        val timerLabel = TextView(this).apply {
            text = "Time remaining"
            textSize = 12.5f
            setTextColor(Color.parseColor("#9DA6C2"))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        timerCard.addView(timerLabel)

        timerTextView = TextView(this).apply {
            text = formatDuration(StudyLockManager.getRemainingSeconds())
            textSize = 54f
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(12))
        }
        timerCard.addView(timerTextView)

        ringBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            progress = 0
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(6),
            ).apply {
                bottomMargin = dp(16)
            }
            progressDrawable = android.graphics.drawable.LayerDrawable(
                arrayOf(
                    GradientDrawable().apply {
                        setColor(Color.parseColor("#2B3048"))
                        cornerRadius = dp(999).toFloat()
                    },
                    android.graphics.drawable.ClipDrawable(
                        GradientDrawable(
                            GradientDrawable.Orientation.LEFT_RIGHT,
                            intArrayOf(
                                Color.parseColor("#6D74FF"),
                                Color.parseColor("#B79EFF"),
                            ),
                        ).apply {
                            cornerRadius = dp(999).toFloat()
                        },
                        Gravity.START,
                        android.graphics.drawable.ClipDrawable.HORIZONTAL,
                    ),
                ),
            ).apply {
                setId(0, android.R.id.background)
                setId(1, android.R.id.progress)
            }
        }
        timerCard.addView(ringBar)

        attemptTextView = TextView(this).apply {
            text = "Blocked attempts: ${StudyLockManager.blockedAttemptsCount}"
            textSize = 13f
            setTextColor(Color.parseColor("#FCD34D"))
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(7), dp(16), dp(7))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2C220F"))
                cornerRadius = dp(999).toFloat()
                setStroke(dp(1), Color.parseColor("#6E5015"))
            }
        }
        timerCard.addView(attemptTextView)
        root.addView(timerCard)

        // Quote glass panel
        val quoteCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#131622"))
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.parseColor("#282D42"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                setMargins(dp(4), 0, dp(4), 0)
            }
        }

        quoteTextView = TextView(this).apply {
            text = quotes[(System.currentTimeMillis() % quotes.size).toInt()]
            textSize = 13.5f
            setTextColor(Color.parseColor("#B2B9D1"))
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            gravity = Gravity.CENTER
            setLineSpacing(dp(4).toFloat(), 1f)
        }
        quoteCard.addView(quoteTextView)
        root.addView(quoteCard)

        val hintText = TextView(this).apply {
            text = "Press Back to return to your home screen"
            textSize = 12f
            setTextColor(Color.parseColor("#737B99"))
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, 0)
        }
        root.addView(hintText)

        return root
    }

    private fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    private class ShieldEmblemDrawable(private val density: Float) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        override fun draw(canvas: Canvas) {
            val w = bounds.width().toFloat()
            val h = bounds.height().toFloat()
            val cx = w / 2f
            val cy = h / 2f

            // Glowing circular well
            paint.shader = RadialGradient(
                w * 0.35f,
                h * 0.25f,
                w * 0.65f,
                intArrayOf(Color.parseColor("#3B3F7D"), Color.parseColor("#181B30")),
                null,
                Shader.TileMode.CLAMP,
            )
            val rect = RectF(2f * density, 2f * density, w - 2f * density, h - 2f * density)
            canvas.drawRoundRect(rect, 28f * density, 28f * density, paint)
            paint.shader = null

            stroke.strokeWidth = 1.4f * density
            stroke.color = Color.parseColor("#7B82FF")
            canvas.drawRoundRect(rect, 28f * density, 28f * density, stroke)

            // Crisp vector shield path
            val path = Path().apply {
                moveTo(cx, cy - 22f * density)
                lineTo(cx + 18f * density, cy - 14f * density)
                lineTo(cx + 18f * density, cy + 2f * density)
                cubicTo(
                    cx + 18f * density,
                    cy + 14f * density,
                    cx + 9f * density,
                    cy + 20f * density,
                    cx,
                    cy + 24f * density,
                )
                cubicTo(
                    cx - 9f * density,
                    cy + 20f * density,
                    cx - 18f * density,
                    cy + 14f * density,
                    cx - 18f * density,
                    cy + 2f * density,
                )
                lineTo(cx - 18f * density, cy - 14f * density)
                close()
            }
            paint.color = Color.parseColor("#7B82FF")
            paint.alpha = 65
            canvas.drawPath(path, paint)
            paint.alpha = 255

            stroke.strokeWidth = 2.6f * density
            stroke.color = Color.parseColor("#C7CCFF")
            canvas.drawPath(path, stroke)

            // Lock keyhole
            paint.color = Color.WHITE
            canvas.drawCircle(cx, cy - 1f * density, 3.6f * density, paint)
            paint.strokeWidth = 2.6f * density
            canvas.drawLine(cx, cy + 1f * density, cx, cy + 8f * density, paint)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
