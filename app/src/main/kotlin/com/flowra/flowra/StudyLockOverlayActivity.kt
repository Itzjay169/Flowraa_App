package com.flowra.flowra

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import java.util.Locale

/**
 * Full-screen Study Lock overlay shown when a blocked app is launched during
 * an active Study Lock session.
 * Displays the lock shield badge, task title, live remaining timer (HH:MM:SS or MM:SS),
 * blocked attempt counter, and a rotating motivational quote.
 */
class StudyLockOverlayActivity : ComponentActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var timerTextView: TextView
    private lateinit var attemptTextView: TextView
    private lateinit var taskNameView: TextView
    private lateinit var quoteTextView: TextView

    private val quotes = listOf(
        "\"Focus is a muscle. Every time you resist a distraction, you get stronger.\"",
        "\"Discipline is choosing between what you want now and what you want most.\"",
        "\"Your future is created by what you do today, not tomorrow.\"",
        "\"Small daily improvements over time lead to stunning results.\"",
        "\"Distractions are costly. Keep your eyes on the goal!\""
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

            taskNameView.text = StudyLockManager.currentTaskTitle
            timerTextView.text = formatDuration(remainingSeconds)
            attemptTextView.text = "Blocked distraction attempts: ${StudyLockManager.blockedAttemptsCount}"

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

        setContentView(createOverlayView())

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Redirect to launcher home instead of returning to the blocked app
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
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#131528"),
                    Color.parseColor("#0F1016"),
                    Color.parseColor("#0B0C11"),
                ),
            )
            setPadding(dp(24), dp(40), dp(24), dp(40))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT,
            )
        }

        // Top live status pill
        val statusBadge = TextView(this).apply {
            text = "STUDY LOCK ACTIVE"
            textSize = 11f
            setTextColor(Color.parseColor("#A5B4FC"))
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(7), dp(16), dp(7))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#24274A"))
                cornerRadius = dp(999).toFloat()
                setStroke(dp(1), Color.parseColor("#4F46E5"))
            }
        }
        root.addView(statusBadge)

        // Lock shield badge
        val shieldCircle = TextView(this).apply {
            text = "🔒"
            textSize = 36f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(84), dp(84)).apply {
                topMargin = dp(24)
                bottomMargin = dp(18)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1C1F38"))
                setStroke(dp(1), Color.parseColor("#434A7A"))
            }
        }
        root.addView(shieldCircle)

        // Title
        val headerTitle = TextView(this).apply {
            text = "Stay Focused"
            textSize = 28f
            setTextColor(Color.parseColor("#F3F4F8"))
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        root.addView(headerTitle)

        // Task name
        taskNameView = TextView(this).apply {
            text = StudyLockManager.currentTaskTitle
            textSize = 16.5f
            setTextColor(Color.parseColor("#A5B4FC"))
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(24))
        }
        root.addView(taskNameView)

        // Astryx bezel timer card
        val timerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(26))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#171923"))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.parseColor("#353958"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                setMargins(dp(4), 0, dp(4), dp(22))
            }
        }

        val timerLabel = TextView(this).apply {
            text = "TIME REMAINING"
            textSize = 11f
            setTextColor(Color.parseColor("#949AB0"))
            letterSpacing = 0.16f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        timerCard.addView(timerLabel)

        timerTextView = TextView(this).apply {
            text = formatDuration(StudyLockManager.getRemainingSeconds())
            textSize = 52f
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(16))
        }
        timerCard.addView(timerTextView)

        attemptTextView = TextView(this).apply {
            text = "Blocked distraction attempts: ${StudyLockManager.blockedAttemptsCount}"
            textSize = 12.5f
            setTextColor(Color.parseColor("#FCD34D"))
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(7), dp(14), dp(7))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2B2210"))
                cornerRadius = dp(999).toFloat()
                setStroke(dp(1), Color.parseColor("#6E5015"))
            }
        }
        timerCard.addView(attemptTextView)
        root.addView(timerCard)

        // Motivational quote container
        val quoteCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#14161F"))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.parseColor("#242838"))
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
            setTextColor(Color.parseColor("#AEB4C9"))
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            gravity = Gravity.CENTER
            setLineSpacing(dp(4).toFloat(), 1f)
        }
        quoteCard.addView(quoteTextView)
        root.addView(quoteCard)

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
}
