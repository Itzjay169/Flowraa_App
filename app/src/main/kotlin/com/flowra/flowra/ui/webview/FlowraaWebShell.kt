package com.flowra.flowra.ui.webview

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.flowra.flowra.BuildConfig
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import org.json.JSONObject

private const val WEB_UI_PREFS = "flowra_webview_ui_state"
private const val KEY_LOGO_INTRO_SEEN = "logo_intro_v103_seen"

/**
 * Unified offline WebView shell hosting the complete React 19 + Astryx + GSAP + Three.js UI.
 * Invokes [onUnsupportedFallback] only if the device WebView lacks WebMessageListener support.
 */
@Composable
fun FlowraaWebShell(
    pendingDeepLinkRoute: String?,
    onDeepLinkConsumed: () -> Unit,
    onUnsupportedFallback: () -> Unit,
    viewModel: FlowraaShellViewModel = hiltViewModel(),
) {
    val ax = LocalAstryxTheme.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snapshot by viewModel.snapshotJson.collectAsState()
    val csvRequest by viewModel.csvRequest.collectAsState()
    val toastEvent by viewModel.toastEvent.collectAsState()
    val bridgeEvent by viewModel.bridgeEvent.collectAsState()

    val prefs = remember(context) {
        context.getSharedPreferences(WEB_UI_PREFS, Context.MODE_PRIVATE)
    }
    var showLogoIntro by remember {
        mutableStateOf(!prefs.getBoolean(KEY_LOGO_INTRO_SEEN, false))
    }

    val capabilities = remember(context) { DeviceCapabilities.detect(context) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.onPermissionsChangedReschedule()
        } else {
            viewModel.openSystemSettings("notification")
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        viewModel.onCsvUriSelected(context, uri)
    }

    val onboardingNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        viewModel.onPermissionsChangedReschedule()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
            if (am != null && !am.canScheduleExactAlarms()) {
                viewModel.openSystemSettings("exactAlarm")
            }
        }
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val bridgeHolder = remember { arrayOfNulls<FlowraaWebBridge>(1) }

    val bridge = remember(context) {
        FlowraaWebBridge { type, payload ->
            val wv = webViewRef
            when (type) {
                "REFRESH_ALL" -> viewModel.refreshAll(initial = false)
                "INTRO_DONE" -> {
                    prefs.edit().putBoolean(KEY_LOGO_INTRO_SEEN, true).apply()
                    showLogoIntro = false
                }
                "SAVE_UI_STATE" -> {
                    val key = payload.optString("key")
                    val json = payload.optString("json")
                    prefs.edit().putString("state_$key", json).apply()
                }
                "HAPTIC" -> {
                    val kind = payload.optString("kind", "light")
                    wv?.post { bridgeHolder[0]?.performHaptic(wv, kind) }
                }
                "ONBOARDING_COMPLETE" -> wv?.post {
                    viewModel.completeOnboarding(payload)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        onboardingNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val am = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
                        if (am != null && !am.canScheduleExactAlarms()) {
                            viewModel.openSystemSettings("exactAlarm")
                        }
                    }
                }
                "TASK_ACTION" -> viewModel.handleTaskAction(
                    payload.optString("action"),
                    payload.optInt("taskId"),
                )
                "TASK_SAVE" -> viewModel.saveTask(payload)
                "TIMETABLE_LOAD" -> viewModel.loadTimetableDate(payload.optString("date"))
                "EXPENSE_SAVE" -> viewModel.saveExpense(payload)
                "EXPENSE_DELETE" -> viewModel.deleteExpense(payload.optInt("expenseId"))
                "FOCUS_COMPLETE" -> viewModel.completeFocusSession(
                    taskId = if (payload.has("taskId") && !payload.isNull("taskId")) payload.optInt("taskId") else null,
                    durationMinutes = payload.optInt("durationMinutes", 25),
                )
                "LOCK_SET_MASTER" -> viewModel.setStudyLockMasterEnabled(payload.optBoolean("enabled", true))
                "LOCK_START" -> viewModel.startStudyLock(
                    payload.optString("title", "Study Session"),
                    payload.optInt("durationMinutes", 25),
                )
                "LOCK_END_EARLY" -> viewModel.endStudyLockEarly()
                "LOCK_TOGGLE_APP" -> viewModel.toggleBlockedApp(
                    payload.optInt("id"),
                    payload.optBoolean("isBlocked", true),
                )
                "LOCK_ADD_APP" -> viewModel.addBlockedApp(
                    payload.optString("packageName"),
                    payload.optString("appName", payload.optString("packageName")),
                )
                "LOCK_REMOVE_APP" -> viewModel.removeBlockedApp(payload.optInt("id"))
                "LOCK_RESET_DEFAULTS" -> viewModel.resetDefaultBlockedApps()
                "LOCK_LOAD_INSTALLED_APPS" -> viewModel.loadInstalledApps()
                "LOCK_LOAD_ATTEMPTS" -> viewModel.loadSessionAttempts(payload.optInt("sessionId"))
                "SETTING_UPDATE" -> viewModel.updateSetting(payload)
                "EXPORT_CSV" -> viewModel.prepareCsvExport()
                "CLEAR_ALL_DATA" -> viewModel.clearAllData()
                "UPDATE_CHECK" -> viewModel.checkForUpdates()
                "UPDATE_DOWNLOAD" -> viewModel.downloadUpdate()
                "UPDATE_INSTALL" -> viewModel.installUpdate()
                "UPDATE_CANCEL" -> viewModel.cancelUpdateDownload()
                "UPDATE_DISMISS" -> viewModel.dismissUpdateDialog()
                "UPDATE_OPEN_BROWSER" -> viewModel.openUpdateBrowser(
                    payload.optString("url", "").ifBlank { null },
                )
                "OPEN_SYSTEM_SETTINGS" -> {
                    val target = payload.optString("target")
                    wv?.post {
                        if (target == "notification" &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.openSystemSettings(target)
                        }
                    }
                }
                "OPEN_URL" -> {
                    val url = payload.optString("url")
                    wv?.post {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                },
                            )
                        }.onFailure {
                            bridgeHolder[0]?.postEvent(
                                "TOAST",
                                JSONObject().put("message", "Could not open link"),
                            )
                        }
                    }
                }
                "COPY_TEXT" -> {
                    val label = payload.optString("label", "Text")
                    val text = payload.optString("text", "")
                    wv?.post {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                        bridgeHolder[0]?.postEvent(
                            "TOAST",
                            JSONObject().put("message", "Copied $label"),
                        )
                    }
                }
                "DONATE_UPI" -> {
                    val amount = payload.optInt("amount", 0)
                    wv?.post {
                        launchUpi(context, amount, bridgeHolder[0])
                    }
                }
                "EXIT_APP" -> {
                    wv?.post { (context as? Activity)?.finish() }
                }
                "LOG_PERF" -> {
                    if (BuildConfig.DEBUG) Log.d("FlowraaPerf", payload.toString())
                }
            }
        }.also { bridgeHolder[0] = it }
    }

    LaunchedEffect(ax.isDark, showLogoIntro) {
        val stateMap = prefs.all
            .filterKeys { it.startsWith("state_") }
            .mapKeys { it.key.removePrefix("state_") }
            .mapValues { it.value?.toString() ?: "" }
        viewModel.configureShellMeta(ax.isDark, showLogoIntro, stateMap)
    }

    LaunchedEffect(snapshot, ax.isDark, showLogoIntro) {
        val snap = snapshot ?: return@LaunchedEffect
        val out = JSONObject(snap.toString())
            .put("isDark", ax.isDark)
            .put("showLogoIntro", showLogoIntro)
            .put("device", capabilities.toJson())
        bridge.postSnapshot(out)
    }

    // Push reliable Compose WindowInsets into WebView CSS vars (covers 3-button nav, cutouts, and IME)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val navInsets = WindowInsets.navigationBars
    val statusInsets = WindowInsets.statusBars
    val cutoutInsets = WindowInsets.displayCutout
    val imeInsets = WindowInsets.ime
    val topPx = maxOf(statusInsets.getTop(density), cutoutInsets.getTop(density))
    val bottomPx = maxOf(navInsets.getBottom(density), imeInsets.getBottom(density))
    val leftPx = maxOf(
        navInsets.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr),
        cutoutInsets.getLeft(density, androidx.compose.ui.unit.LayoutDirection.Ltr),
    )
    val rightPx = maxOf(
        navInsets.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr),
        cutoutInsets.getRight(density, androidx.compose.ui.unit.LayoutDirection.Ltr),
    )
    val topDp = (topPx / density.density).toInt()
    val bottomDp = (bottomPx / density.density).toInt()
    val leftDp = (leftPx / density.density).toInt()
    val rightDp = (rightPx / density.density).toInt()

    LaunchedEffect(topDp, rightDp, bottomDp, leftDp) {
        bridge.postInsets(topDp, rightDp, bottomDp, leftDp)
    }

    LaunchedEffect(csvRequest) {
        val req = csvRequest ?: return@LaunchedEffect
        csvLauncher.launch(req.first)
        viewModel.consumeCsvRequest()
    }

    LaunchedEffect(toastEvent) {
        val ev = toastEvent ?: return@LaunchedEffect
        bridge.postEvent("TOAST", JSONObject().put("message", ev.second))
        viewModel.consumeToast()
    }

    LaunchedEffect(bridgeEvent) {
        val ev = bridgeEvent ?: return@LaunchedEffect
        bridge.postEvent(ev.second, ev.third)
        viewModel.consumeBridgeEvent()
    }

    LaunchedEffect(pendingDeepLinkRoute) {
        val route = pendingDeepLinkRoute ?: return@LaunchedEffect
        bridge.postEvent("DEEP_LINK", JSONObject().put("route", route))
        onDeepLinkConsumed()
    }

    BackHandler(enabled = true) {
        val wv = webViewRef
        if (wv != null) {
            wv.evaluateJavascript("window.__flowraaHandleBack ? window.__flowraaHandleBack() : false") { result ->
                if (result != "true") {
                    (context as? Activity)?.finish()
                }
            }
        } else {
            (context as? Activity)?.finish()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshSilent()
                    bridge.postLifecycle(true)
                    webViewRef?.onResume()
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    bridge.postLifecycle(false)
                    webViewRef?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
        onDispose {
            bridge.detach()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ax.bgBody),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                createFlowraaWebView(
                    context = ctx,
                    bridge = bridge,
                    initialMode = if (ax.isDark) "dark" else "light",
                    initialPreset = ax.preset.key,
                    onUnsupportedFallback = onUnsupportedFallback,
                ).also { webViewRef = it }
            },
            update = { wv ->
                wv.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            },
        )
    }
}

private fun launchUpi(context: Context, amount: Int, bridge: FlowraaWebBridge?) {
    if (!AppConstants.IS_DONATION_ENABLED) {
        bridge?.postEvent("TOAST", JSONObject().put("message", "Donation is currently unavailable"))
        return
    }
    val upiUri = Uri.parse(
        "upi://pay?pa=${Uri.encode(AppConstants.DONATION_UPI_ID)}" +
            "&pn=${Uri.encode(AppConstants.DONATION_UPI_NAME)}" +
            "&am=$amount" +
            "&cu=INR" +
            "&tn=${Uri.encode("Flowraa Donation")}",
    )
    val intent = Intent(Intent.ACTION_VIEW, upiUri)
    val launched = runCatching {
        context.startActivity(
            Intent.createChooser(intent, "Donate via UPI").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        true
    }.getOrElse {
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }
    if (launched) {
        bridge?.postEvent("DONATION_OPENED", JSONObject())
    } else {
        bridge?.postEvent(
            "TOAST",
            JSONObject().put("message", "No UPI app found. Copy UPI ID instead."),
        )
    }
}
