package com.flowra.flowra.ui.webview

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.flowra.flowra.BuildConfig
import org.json.JSONObject
import java.io.ByteArrayInputStream

/**
 * Hardened offline WebView host serving React 19 assets via WebViewAssetLoader
 * and enforcing a strict origin-locked typed WebMessage bridge.
 */
object FlowraaWebViewSecurity {
    const val APP_HOST = "appassets.androidplatform.net"
    const val APP_ORIGIN = "https://$APP_HOST"
    const val ENTRY_URL = "$APP_ORIGIN/assets/web/index.html"
    const val BRIDGE_NAME = "FlowraaBridge"
    const val MAX_MESSAGE_BYTES = 128 * 1024

    val ALLOWED_ORIGINS: Set<String> = setOf(APP_ORIGIN)

    val ALLOWED_CLIENT_TYPES: Set<String> = setOf(
        "WEB_READY",
        "HAPTIC",
        "REFRESH_ALL",
        "INTRO_DONE",
        "SAVE_UI_STATE",
        "ONBOARDING_COMPLETE",
        "TASK_ACTION",
        "TASK_SAVE",
        "TIMETABLE_LOAD",
        "EXPENSE_SAVE",
        "EXPENSE_DELETE",
        "FOCUS_COMPLETE",
        "LOCK_SET_MASTER",
        "LOCK_START",
        "LOCK_END_EARLY",
        "LOCK_TOGGLE_APP",
        "LOCK_ADD_APP",
        "LOCK_REMOVE_APP",
        "LOCK_RESET_DEFAULTS",
        "LOCK_LOAD_INSTALLED_APPS",
        "LOCK_LOAD_ATTEMPTS",
        "SETTING_UPDATE",
        "EXPORT_CSV",
        "CLEAR_ALL_DATA",
        "UPDATE_CHECK",
        "UPDATE_DOWNLOAD",
        "UPDATE_INSTALL",
        "UPDATE_CANCEL",
        "UPDATE_OPEN_BROWSER",
        "UPDATE_DISMISS",
        "OPEN_SYSTEM_SETTINGS",
        "OPEN_URL",
        "COPY_TEXT",
        "DONATE_UPI",
        "EXIT_APP",
        "LOG_PERF",
    )

    val ALLOWED_TASK_ACTIONS: Set<String> = setOf("start", "complete", "delete")
    val ALLOWED_HAPTICS: Set<String> = setOf("light", "medium", "heavy", "confirm", "reject", "tick")
    val ALLOWED_SETTINGS_TARGETS: Set<String> = setOf(
        "notification",
        "exactAlarm",
        "usageAccess",
        "overlay",
        "batteryOptimization",
        "appInfo",
    )
    val ALLOWED_SETTING_KEYS: Set<String> = setOf(
        "userName",
        "userRole",
        "themeMode",
        "preset",
        "currency",
        "monthlyBudget",
        "preAlertEnabled",
        "preAlertMinutes",
    )

    fun isAllowedAppUri(uri: Uri?): Boolean {
        if (uri == null) return false
        return uri.scheme == "https" && uri.host == APP_HOST
    }

    fun isAllowedOrigin(origin: String?): Boolean =
        origin != null && origin in ALLOWED_ORIGINS

    fun isAllowedExternalUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        return uri.scheme == "https" && !uri.host.isNullOrBlank()
    }

    fun parseAndValidateClientMessage(raw: String?): Pair<String, JSONObject>? {
        if (raw.isNullOrBlank()) return null
        if (raw.toByteArray(Charsets.UTF_8).size > MAX_MESSAGE_BYTES) return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val type = json.optString("type", "").trim()
        if (type !in ALLOWED_CLIENT_TYPES) return null
        val payload = json.optJSONObject("payload") ?: JSONObject()

        return when (type) {
            "TASK_ACTION" -> {
                val action = payload.optString("action", "")
                val taskId = payload.optInt("taskId", -1)
                if (action !in ALLOWED_TASK_ACTIONS || taskId <= 0) null else type to payload
            }
            "EXPENSE_DELETE" -> {
                if (payload.optInt("expenseId", -1) <= 0) null else type to payload
            }
            "TASK_SAVE" -> {
                val title = payload.optString("title", "")
                val date = payload.optString("date", "")
                val startTime = payload.optString("startTime", "")
                val endTime = payload.optString("endTime", "")
                if (title.length > 200 || date.length > 16 || startTime.length > 8 || endTime.length > 8) {
                    null
                } else {
                    type to payload
                }
            }
            "EXPENSE_SAVE" -> {
                val amount = payload.optDouble("amount", Double.NaN)
                if (amount.isNaN() || amount <= 0.0 || amount > 1_000_000_000.0) null else type to payload
            }
            "HAPTIC" -> {
                val kind = payload.optString("kind", "light")
                if (kind !in ALLOWED_HAPTICS) null else type to payload
            }
            "OPEN_SYSTEM_SETTINGS" -> {
                val target = payload.optString("target", "")
                if (target !in ALLOWED_SETTINGS_TARGETS) null else type to payload
            }
            "SETTING_UPDATE" -> {
                val key = payload.optString("key", "")
                if (key !in ALLOWED_SETTING_KEYS) null else type to payload
            }
            "OPEN_URL" -> {
                if (!isAllowedExternalUrl(payload.optString("url", ""))) null else type to payload
            }
            "DONATE_UPI" -> {
                val amount = payload.optInt("amount", -1)
                if (amount <= 0 || amount > 500_000) null else type to payload
            }
            "COPY_TEXT" -> {
                val text = payload.optString("text", "")
                if (text.isEmpty() || text.length > 512) null else type to payload
            }
            "LOCK_START" -> {
                val duration = payload.optInt("durationMinutes", -1)
                if (duration !in 1..720) null else type to payload
            }
            "LOCK_ADD_APP" -> {
                val pkg = payload.optString("packageName", "")
                if (pkg.isBlank() || pkg.length > 200) null else type to payload
            }
            "LOCK_REMOVE_APP" -> {
                if (payload.optInt("id", -1) <= 0) null else type to payload
            }
            "LOCK_TOGGLE_APP" -> {
                if (payload.optInt("id", -1) <= 0) null else type to payload
            }
            "LOCK_LOAD_ATTEMPTS" -> {
                if (payload.optInt("sessionId", -1) <= 0) null else type to payload
            }
            "SAVE_UI_STATE" -> {
                val key = payload.optString("key", "")
                val value = payload.optString("json", "")
                if (key.isBlank() || key.length > 64 || value.length > 16_384) null else type to payload
            }
            else -> type to payload
        }
    }
}

data class DeviceCapabilities(
    val reduceMotion: Boolean,
    val batterySaver: Boolean,
    val lowEndTier: Boolean,
    val sdkInt: Int,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("reduceMotion", reduceMotion)
        .put("batterySaver", batterySaver)
        .put("lowEndTier", lowEndTier)
        .put("sdkInt", sdkInt)
        .put("versionName", BuildConfig.VERSION_NAME)
        .put("versionCode", BuildConfig.VERSION_CODE)

    companion object {
        fun detect(context: Context): DeviceCapabilities {
            val animatorScale = runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1.0f,
                )
            }.getOrDefault(1.0f)

            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val batterySaver = pm?.isPowerSaveMode == true

            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
            val cores = Runtime.getRuntime().availableProcessors()
            val lowEnd = (am?.isLowRamDevice == true) ||
                (totalRamGb in 0.1..3.8) ||
                (cores in 1..4)

            return DeviceCapabilities(
                reduceMotion = animatorScale == 0.0f,
                batterySaver = batterySaver,
                lowEndTier = lowEnd,
                sdkInt = Build.VERSION.SDK_INT,
            )
        }
    }
}

class FlowraaWebBridge(
    private val onMessage: (type: String, payload: JSONObject) -> Unit,
) {
    @Volatile
    private var replyProxy: JavaScriptReplyProxy? = null

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var latestSnapshot: JSONObject? = null

    @Volatile
    private var latestInsets: JSONObject? = null

    @Volatile
    private var latestLifecycle: String = "active"

    @Volatile
    private var pendingEvents: MutableList<Pair<String, JSONObject>> = mutableListOf()

    fun attach(webView: WebView): Boolean {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            Log.w(TAG, "WEB_MESSAGE_LISTENER unsupported on this WebView version")
            return false
        }
        WebViewCompat.addWebMessageListener(
            webView,
            FlowraaWebViewSecurity.BRIDGE_NAME,
            FlowraaWebViewSecurity.ALLOWED_ORIGINS,
        ) { _, message: WebMessageCompat, sourceOrigin: Uri, isMainFrame: Boolean, proxy: JavaScriptReplyProxy ->
            if (!isMainFrame || !FlowraaWebViewSecurity.isAllowedOrigin(sourceOrigin.toString())) {
                Log.w(TAG, "Blocked message from untrusted origin/frame: $sourceOrigin main=$isMainFrame")
                return@addWebMessageListener
            }
            val parsed = FlowraaWebViewSecurity.parseAndValidateClientMessage(message.data)
            if (parsed == null) {
                Log.w(TAG, "Dropped invalid bridge message")
                return@addWebMessageListener
            }
            replyProxy = proxy
            val (type, payload) = parsed
            if (type == "WEB_READY") {
                isReady = true
                flushQueued()
            }
            onMessage(type, payload)
        }
        return true
    }

    fun detach() {
        isReady = false
        replyProxy = null
    }

    fun postSnapshot(snapshot: JSONObject) {
        latestSnapshot = snapshot
        sendRaw("STATE_SNAPSHOT", snapshot)
    }

    fun postEvent(type: String, payload: JSONObject) {
        if (!isReady || replyProxy == null) {
            synchronized(pendingEvents) {
                if (pendingEvents.size < 20) pendingEvents.add(type to payload)
            }
            return
        }
        sendRaw(type, payload)
    }

    fun postInsets(topCssPx: Int, rightCssPx: Int, bottomCssPx: Int, leftCssPx: Int) {
        val obj = JSONObject()
            .put("top", topCssPx)
            .put("right", rightCssPx)
            .put("bottom", bottomCssPx)
            .put("left", leftCssPx)
        latestInsets = obj
        sendRaw("INSETS", obj)
    }

    fun postLifecycle(active: Boolean) {
        val state = if (active) "active" else "paused"
        latestLifecycle = state
        sendRaw("LIFECYCLE", JSONObject().put("state", state))
    }

    fun performHaptic(view: View, kind: String) {
        val constant = when (kind) {
            "heavy" -> HapticFeedbackConstants.LONG_PRESS
            "medium" -> HapticFeedbackConstants.VIRTUAL_KEY
            "confirm" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            "reject" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            "tick" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                HapticFeedbackConstants.TEXT_HANDLE_MOVE
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    private fun flushQueued() {
        latestSnapshot?.let { sendRaw("STATE_SNAPSHOT", it) }
        latestInsets?.let { sendRaw("INSETS", it) }
        sendRaw("LIFECYCLE", JSONObject().put("state", latestLifecycle))
        val copy = synchronized(pendingEvents) {
            val out = pendingEvents.toList()
            pendingEvents.clear()
            out
        }
        copy.forEach { (type, payload) -> sendRaw(type, payload) }
    }

    private fun sendRaw(type: String, payload: JSONObject) {
        val proxy = replyProxy ?: return
        if (!isReady) return
        val envelope = JSONObject()
            .put("type", type)
            .put("payload", payload)
            .toString()
        runCatching { proxy.postMessage(envelope) }
            .onFailure { Log.w(TAG, "postMessage failed for $type: ${it.message}") }
    }

    companion object {
        private const val TAG = "FlowraaWebBridge"
    }
}

@SuppressLint("SetJavaScriptEnabled")
fun createFlowraaWebView(
    context: Context,
    bridge: FlowraaWebBridge,
    initialMode: String = "dark",
    initialPreset: String = "indigo",
    onUnsupportedFallback: () -> Unit,
): WebView {
    val assetLoader = WebViewAssetLoader.Builder()
        .setDomain(FlowraaWebViewSecurity.APP_HOST)
        .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
        .addPathHandler("/res/", WebViewAssetLoader.ResourcesPathHandler(context))
        .build()

    WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)

    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        setBackgroundColor(Color.TRANSPARENT)
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            @Suppress("DEPRECATION")
            databaseEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_NO_CACHE
            textZoom = (context.resources.configuration.fontScale * 100f).toInt().coerceIn(85, 160)
        }

        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? {
                val uri = request.url
                if (!FlowraaWebViewSecurity.isAllowedAppUri(uri)) {
                    return WebResourceResponse(
                        "text/plain",
                        "UTF-8",
                        403,
                        "Forbidden",
                        mapOf("X-Content-Type-Options" to "nosniff"),
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }
                return assetLoader.shouldInterceptRequest(uri)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest,
            ): Boolean = !FlowraaWebViewSecurity.isAllowedAppUri(request.url)
        }

        webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                if (BuildConfig.DEBUG && consoleMessage != null) {
                    Log.d(
                        "FlowraaWebUI",
                        "[${consoleMessage.messageLevel()}] ${consoleMessage.message()} (${consoleMessage.lineNumber()})",
                    )
                }
                return true
            }
        }

        val attached = bridge.attach(this)
        if (!attached) {
            onUnsupportedFallback()
            return@apply
        }

        // WindowInsets (status bar, 3-button/gesture nav bar, cutouts, IME) are pushed
        // directly from Compose in FlowraaWebShell so WebView never zeroes them.
        loadUrl("${FlowraaWebViewSecurity.ENTRY_URL}?mode=$initialMode&preset=$initialPreset")
    }
}
