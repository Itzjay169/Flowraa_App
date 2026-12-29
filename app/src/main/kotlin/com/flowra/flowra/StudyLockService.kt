package com.flowra.flowra

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.util.Locale

/**
 * Foreground Service running during an active Study Lock session.
 * Monitors foreground applications via UsageStatsManager events + stats fallback,
 * blocks distracting apps immediately via both StudyLockOverlayActivity and a
 * BAL-proof WindowManager TYPE_APPLICATION_OVERLAY shield (when overlay permission
 * is granted), updates the persistent notification timer, and handles completion.
 */
class StudyLockService : Service() {

    companion object {
        private const val TAG = "StudyLockService"
        const val NOTIFICATION_ID = 8881
        const val COMPLETED_NOTIFICATION_ID = 8882
        const val CHANNEL_ID = "study_lock_active_v1"
        const val ACTION_START_LOCK = "com.flowra.flowra.START_LOCK"
        const val ACTION_STOP_LOCK = "com.flowra.flowra.STOP_LOCK"
        private const val POLL_INTERVAL_MS = 400L
        private const val BLOCK_COOLDOWN_MS = 1200L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var isLoopRunning = false
    private var usageStatsManager: UsageStatsManager? = null
    private var powerManager: PowerManager? = null
    private var windowManager: WindowManager? = null

    private var lastSeenEventTime = 0L
    private var lastSeenEventPackage: String? = null
    private var currentForegroundPackage: String? = null
    private var lastBlockedLaunchAt = 0L
    private var lastNotificationUpdateSeconds: Long = -1
    private var launcherPackages: Set<String> = emptySet()

    // Live WindowManager overlay shield (cannot be blocked by Android 14-16 / ColorOS BAL)
    private var overlayRoot: View? = null
    private var overlayTaskView: TextView? = null
    private var overlayTimerView: TextView? = null
    private var overlayAttemptsView: TextView? = null
    private var overlayProgressBar: ProgressBar? = null
    private var overlayAppView: TextView? = null

    private val monitoringRunnable = object : Runnable {
        override fun run() {
            if (!StudyLockManager.isLockActive) {
                hideOverlayShield()
                stopSelf()
                return
            }

            val remainingSeconds = StudyLockManager.getRemainingSeconds()
            if (remainingSeconds <= 0) {
                hideOverlayShield()
                onSessionTimerCompleted()
                return
            }

            // Update persistent notification every 15 seconds or at first tick
            if (lastNotificationUpdateSeconds - remainingSeconds >= 15 || lastNotificationUpdateSeconds < 0) {
                lastNotificationUpdateSeconds = remainingSeconds
                updateNotification(remainingSeconds)
            }

            updateOverlayShieldTimer(remainingSeconds)

            if (powerManager?.isInteractive != false) {
                checkForegroundApp()
            } else {
                hideOverlayShield()
            }

            handler.postDelayed(this, POLL_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        StudyLockManager.initialize(this)
        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        launcherPackages = loadLauncherPackages()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_LOCK) {
            hideOverlayShield()
            StudyLockManager.stopLock(this, endedEarly = true)
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_START_LOCK) {
            lastSeenEventTime = 0L
            lastSeenEventPackage = null
            currentForegroundPackage = null
            lastBlockedLaunchAt = 0L
            lastNotificationUpdateSeconds = -1L
            launcherPackages = loadLauncherPackages()
        }

        val remainingSeconds = StudyLockManager.getRemainingSeconds()
        val notification = buildNotification(remainingSeconds)
        runCatching {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        }.onFailure { err ->
            Log.e(TAG, "Unable to start foreground service: ${err.message}")
            runCatching { startForeground(NOTIFICATION_ID, notification) }
        }

        if (!isLoopRunning) {
            isLoopRunning = true
            handler.post(monitoringRunnable)
        }

        return START_STICKY
    }

    private fun checkForegroundApp() {
        val usm = usageStatsManager ?: return

        try {
            val now = System.currentTimeMillis()
            val isFirstPoll = lastSeenEventTime == 0L
            // First poll scans the last 10 minutes so an app already open is caught immediately.
            val from = if (isFirstPoll) now - 10 * 60 * 1000L else maxOf(now - 60_000L, lastSeenEventTime - 5)
            val usageEvents = usm.queryEvents(from, now)
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            var latestClass: String? = null
            var latestTime = lastSeenEventTime

            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                val isForeground = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                        @Suppress("DEPRECATION")
                        (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND))
                if (!isForeground) continue

                val pkg = event.packageName ?: continue
                if (event.timeStamp < lastSeenEventTime) continue
                if (event.timeStamp == lastSeenEventTime && pkg == lastSeenEventPackage) continue

                if (event.timeStamp >= latestTime) {
                    latestTime = event.timeStamp
                    latestPkg = pkg
                    latestClass = event.className
                }
            }

            // Fallback on first poll if queryEvents returned no foreground activity
            if (isFirstPoll && latestPkg == null) {
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 60_000L, now)
                val recent = stats?.filter { it.lastTimeUsed > now - 15_000L }
                    ?.maxByOrNull { it.lastTimeUsed }
                if (recent != null && !recent.packageName.isNullOrBlank()) {
                    latestPkg = recent.packageName
                    latestTime = recent.lastTimeUsed
                }
            }

            if (latestPkg != null) {
                lastSeenEventTime = latestTime
                lastSeenEventPackage = latestPkg

                // Ignore transient System UI shade/volume overlay so it doesn't dismiss the blocker
                if (latestPkg != "com.android.systemui") {
                    currentForegroundPackage = latestPkg
                }

                // If user returned to Home, Flowraa's MainActivity, or any safe/neverBlocked app, drop shield
                val isOwnOverlay = latestPkg == packageName &&
                    latestClass == StudyLockOverlayActivity::class.java.name
                val isOwnMain = latestPkg == packageName && !isOwnOverlay
                val isLauncher = latestPkg in launcherPackages
                val isSafeSystem = latestPkg != "com.android.systemui" &&
                    StudyLockManager.isNeverBlocked(latestPkg)

                if (isOwnMain || isLauncher || isSafeSystem) {
                    hideOverlayShield()
                    return
                }
            }

            val activePkg = currentForegroundPackage
            if (activePkg != null &&
                activePkg != packageName &&
                StudyLockManager.isPackageBlocked(activePkg)
            ) {
                enforceBlock(activePkg, now)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking foreground app: ${e.message}")
        }
    }

    private fun enforceBlock(blockedPkg: String, now: Long) {
        val label = runCatching {
            val info = packageManager.getApplicationInfo(blockedPkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(blockedPkg)

        // Show BAL-proof WindowManager shield immediately when Display Over Other Apps is granted
        if (Settings.canDrawOverlays(this)) {
            showOverlayShield(label)
        }

        if (now - lastBlockedLaunchAt >= BLOCK_COOLDOWN_MS) {
            lastBlockedLaunchAt = now
            Log.d(TAG, "Blocked app detected in foreground: $blockedPkg")
            StudyLockManager.recordBlockedAttempt(this, blockedPkg)
            launchOverlayActivity()
        }
    }

    private fun launchOverlayActivity() {
        runCatching {
            val overlayIntent = Intent(this, StudyLockOverlayActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            }
            startActivity(overlayIntent)
        }.onFailure { err ->
            Log.e(TAG, "Failed launching StudyLockOverlayActivity: ${err.message}")
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun showOverlayShield(blockedAppLabel: String) {
        val wm = windowManager ?: return
        if (!Settings.canDrawOverlays(this)) return

        if (overlayRoot != null) {
            overlayAppView?.text = "$blockedAppLabel is paused during Study Lock"
            overlayAttemptsView?.text = "Blocked attempts: ${StudyLockManager.blockedAttemptsCount}"
            return
        }

        runCatching {
            val root = object : FrameLayout(this) {
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                        goHomeFromOverlay()
                        return true
                    }
                    return super.dispatchKeyEvent(event)
                }
            }.apply {
                isFocusable = true
                isFocusableInTouchMode = true
                setBackgroundColor(Color.parseColor("#08090F"))
                background = object : android.graphics.drawable.Drawable() {
                    private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                    override fun draw(canvas: android.graphics.Canvas) {
                        val w = bounds.width().toFloat()
                        val h = bounds.height().toFloat()
                        p.shader = RadialGradient(
                            w * 0.25f,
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
                        canvas.drawRect(0f, 0f, w, h, p)
                    }

                    override fun setAlpha(alpha: Int) {}
                    override fun setColorFilter(cf: android.graphics.ColorFilter?) {}
                    @Deprecated("Deprecated in Java")
                    override fun getOpacity(): Int = PixelFormat.OPAQUE
                }
            }

            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(28), dp(48), dp(28), dp(48))
            }

            val badge = TextView(this).apply {
                text = "Study Lock active"
                textSize = 12.5f
                setTextColor(Color.parseColor("#C7CCFF"))
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(18), dp(8), dp(18), dp(8))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#242854"))
                    cornerRadius = dp(999).toFloat()
                    setStroke(dp(1), Color.parseColor("#5F67E8"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
            }
            col.addView(badge)

            val logoView = ImageView(this).apply {
                setImageResource(R.mipmap.ic_launcher)
                layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)).apply {
                    topMargin = dp(24)
                    bottomMargin = dp(16)
                }
            }
            col.addView(logoView)

            val titleView = TextView(this).apply {
                text = "Stay focused"
                textSize = 28f
                setTextColor(Color.parseColor("#F5F7FF"))
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                gravity = Gravity.CENTER
            }
            col.addView(titleView)

            val appView = TextView(this).apply {
                text = "$blockedAppLabel is paused during Study Lock"
                textSize = 14.5f
                setTextColor(Color.parseColor("#A5B4FC"))
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(6), dp(12), dp(4))
            }
            overlayAppView = appView
            col.addView(appView)

            val taskView = TextView(this).apply {
                text = StudyLockManager.currentTaskTitle
                textSize = 13.5f
                setTextColor(Color.parseColor("#9DA6C2"))
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(22))
            }
            overlayTaskView = taskView
            col.addView(taskView)

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(24), dp(24), dp(24), dp(24))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.parseColor("#20243B"), Color.parseColor("#141724")),
                ).apply {
                    cornerRadius = dp(24).toFloat()
                    setStroke(dp(1), Color.parseColor("#474D78"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
            }

            val timerLabel = TextView(this).apply {
                text = "Time remaining"
                textSize = 12.5f
                setTextColor(Color.parseColor("#9DA6C2"))
                gravity = Gravity.CENTER
            }
            card.addView(timerLabel)

            val timerView = TextView(this).apply {
                text = formatDuration(StudyLockManager.getRemainingSeconds())
                textSize = 50f
                setTextColor(Color.WHITE)
                typeface = Typeface.MONOSPACE
                fontFeatureSettings = "tnum"
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, dp(14))
            }
            overlayTimerView = timerView
            card.addView(timerView)

            val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 1000
                progress = 0
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(6),
                ).apply { bottomMargin = dp(16) }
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
            overlayProgressBar = bar
            card.addView(bar)

            val attemptsView = TextView(this).apply {
                text = "Blocked attempts: ${StudyLockManager.blockedAttemptsCount}"
                textSize = 13f
                setTextColor(Color.parseColor("#FCD34D"))
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(18), dp(7), dp(18), dp(7))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#2C220F"))
                    cornerRadius = dp(999).toFloat()
                    setStroke(dp(1), Color.parseColor("#6E5015"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
            }
            overlayAttemptsView = attemptsView
            card.addView(attemptsView)
            col.addView(card)

            val hint = TextView(this).apply {
                text = "Press Back or Home to return safely"
                textSize = 12f
                setTextColor(Color.parseColor("#737B99"))
                gravity = Gravity.CENTER
                setPadding(0, dp(18), 0, 0)
            }
            col.addView(hint)

            root.addView(
                col,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ),
            )

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                },
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT,
            )

            wm.addView(root, params)
            root.requestFocus()
            overlayRoot = root
            updateOverlayShieldTimer(StudyLockManager.getRemainingSeconds())
        }.onFailure { err ->
            Log.e(TAG, "Failed showing overlay shield: ${err.message}")
        }
    }

    private fun updateOverlayShieldTimer(remainingSeconds: Long) {
        if (overlayRoot == null) return
        val total = (StudyLockManager.durationMinutes * 60L).coerceAtLeast(1L)
        val pct = (((total - remainingSeconds).toDouble() / total.toDouble()) * 1000.0)
            .toInt()
            .coerceIn(0, 1000)
        overlayTaskView?.text = StudyLockManager.currentTaskTitle
        overlayTimerView?.text = formatDuration(remainingSeconds)
        overlayProgressBar?.progress = pct
        overlayAttemptsView?.text = "Blocked attempts: ${StudyLockManager.blockedAttemptsCount}"
    }

    private fun hideOverlayShield() {
        val view = overlayRoot ?: return
        overlayRoot = null
        overlayTaskView = null
        overlayTimerView = null
        overlayAttemptsView = null
        overlayProgressBar = null
        overlayAppView = null
        runCatching { windowManager?.removeView(view) }
    }

    private fun goHomeFromOverlay() {
        hideOverlayShield()
        runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(homeIntent)
        }
    }

    private fun loadLauncherPackages(): Set<String> = runCatching {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        packageManager.queryIntentActivities(homeIntent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()
    }.getOrDefault(emptySet())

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

    private fun onSessionTimerCompleted() {
        Log.d(TAG, "Study Lock session completed successfully!")
        StudyLockManager.stopLock(this, endedEarly = false, completed = true)
        showCompletionNotification()
        stopSelf()
    }

    private fun showCompletionNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val tapIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Study Lock Completed!")
            .setContentText("Great job! You stayed focused for ${StudyLockManager.durationMinutes} minutes.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        nm.notify(COMPLETED_NOTIFICATION_ID, notification)
    }

    private fun buildNotification(remainingSeconds: Long): Notification {
        val minutes = remainingSeconds / 60
        val seconds = remainingSeconds % 60
        val timeFormatted = String.format(Locale.US, "%02d:%02d", minutes, seconds)

        val openAppIntent = packageManager.getLaunchIntentForPackage(packageName)
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val endIntent = Intent(this, StudyLockActionReceiver::class.java).apply {
            action = StudyLockActionReceiver.ACTION_END_LOCK
        }
        val endPendingIntent = PendingIntent.getBroadcast(
            this,
            1,
            endIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Study Lock Active")
            .setContentText("${StudyLockManager.currentTaskTitle} • Remaining: $timeFormatted")
            .setSubText("Distraction Blocker")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "End Session", endPendingIntent)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification(remainingSeconds: Long) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(remainingSeconds))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Study Lock Active Session",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Persistent status and timer while Study Lock distraction blocker is active"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isLoopRunning = false
        handler.removeCallbacks(monitoringRunnable)
        hideOverlayShield()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
