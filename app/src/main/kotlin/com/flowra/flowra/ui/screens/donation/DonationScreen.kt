package com.flowra.flowra.ui.screens.donation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flowra.flowra.R
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.version.AppVersionInfo
import com.flowra.flowra.ui.components.AstryxBadge
import com.flowra.flowra.ui.components.AstryxBanner
import com.flowra.flowra.ui.components.AstryxButton
import com.flowra.flowra.ui.components.AstryxButtonSize
import com.flowra.flowra.ui.components.AstryxButtonVariant
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.AstryxCardVariant
import com.flowra.flowra.ui.components.AstryxDivider
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxMotion
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import kotlinx.coroutines.launch

@Composable
fun DonationRoute(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showThankYou by remember { mutableStateOf(false) }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun launchExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure { err ->
            showMessage("Could not open link: ${err.message}")
        }
    }

    fun copyUpiId() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", AppConstants.DONATION_UPI_ID))
        showMessage("UPI ID copied to clipboard: ${AppConstants.DONATION_UPI_ID}")
    }

    fun launchUpiDonation(amount: Int) {
        if (amount <= 0) {
            showMessage("Please select or enter an amount")
            return
        }
        if (!AppConstants.IS_DONATION_ENABLED) {
            showMessage("Donation is currently not available.")
            return
        }
        val upiUri = Uri.parse(
            "upi://pay?pa=${Uri.encode(AppConstants.DONATION_UPI_ID)}" +
                "&pn=${Uri.encode(AppConstants.DONATION_UPI_NAME)}" +
                "&am=$amount" +
                "&cu=INR" +
                "&tn=${Uri.encode("Flowraa Donation")}",
        )
        val upiIntent = Intent(Intent.ACTION_VIEW, upiUri)
        val launched = runCatching {
            val chooser = Intent.createChooser(upiIntent, "Donate via UPI").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(upiIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }

        if (launched) {
            showThankYou = true
            return
        }

        if (AppConstants.DONATION_PAYMENT_LINK.isNotEmpty()) {
            launchExternalUrl(AppConstants.DONATION_PAYMENT_LINK)
            showThankYou = true
            return
        }

        showMessage("No UPI app found. You can copy the UPI ID below to pay directly.")
    }

    DonationScreen(
        versionLabel = "Version ${AppVersionInfo.versionName}",
        showThankYou = showThankYou,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onOpenGitHub = { launchExternalUrl(AppConstants.GITHUB_PROFILE_URL) },
        onOpenInstagram = { launchExternalUrl(AppConstants.INSTAGRAM_URL) },
        onCopyUpiId = ::copyUpiId,
        onDonate = ::launchUpiDonation,
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun DonationScreen(
    versionLabel: String = "Version ${AppVersionInfo.versionName}",
    showThankYou: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenInstagram: () -> Unit,
    onCopyUpiId: () -> Unit,
    onDonate: (Int) -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val pinkTone = ax.tone(AstryxTone.PINK)
    var selectedAmount by remember { mutableStateOf<Int?>(null) }
    var customInput by remember { mutableStateOf("") }

    val amount = selectedAmount ?: customInput.trim().toIntOrNull() ?: 0

    Scaffold(
        containerColor = ax.bgBody,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "About the Developer",
                        fontWeight = FontWeight.Bold,
                        color = ax.textPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = ax.iconPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ax.bgBody,
                    titleContentColor = ax.textPrimary,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .testTag("donation_scroll")
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ── 1. Developer & Company Intro Block ───────────────────────
            AstryxCard(
                elevation = AstryxElevation.MED,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(ax.bgSurface)
                            .border(1.5.dp, ax.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.vexora_logo),
                            contentDescription = "Vexora Technology Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp)),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = AppConstants.DEVELOPER_NAME,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ax.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Lead Developer • Vexora Technology\nMade by Vexora Technology to help students",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ax.accent,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AstryxButton(
                            label = "GitHub",
                            icon = Icons.Rounded.Code,
                            variant = AstryxButtonVariant.SECONDARY,
                            size = AstryxButtonSize.MD,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenGitHub,
                        )
                        AstryxButton(
                            label = "Instagram",
                            icon = Icons.Rounded.CameraAlt,
                            variant = AstryxButtonVariant.SECONDARY,
                            size = AstryxButtonSize.MD,
                            customColor = Color(0xFFE1306C),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenInstagram,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // ── 2. Support Section ───────────────────────────────────────
            AstryxCard(
                elevation = AstryxElevation.LOW,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(pinkTone.muted, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = pinkTone.solid,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Support Flowraa",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ax.textPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Flowraa is free and 100% offline. If it helps you manage your time or money, consider supporting its development with an optional donation.",
                        fontSize = 14.sp,
                        color = ax.textSecondary,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    // Preset amounts
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppConstants.donationPresets.forEach { preset ->
                            val isSelected = selectedAmount == preset
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) ax.accent else ax.bgMuted,
                                animationSpec = tween(durationMillis = AstryxMotion.FAST_MS),
                                label = "donationPresetBg",
                            )
                            Box(
                                modifier = Modifier
                                    .width(74.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(AstryxRadius.element))
                                    .background(bgColor, RoundedCornerShape(AstryxRadius.element))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) ax.accent else ax.border,
                                        shape = RoundedCornerShape(AstryxRadius.element),
                                    )
                                    .clickable {
                                        selectedAmount = if (isSelected) null else preset
                                        customInput = ""
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "₹$preset",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) ax.onAccent else ax.textPrimary,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Custom amount
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { raw ->
                            customInput = raw.filter { it.isDigit() }
                            selectedAmount = null
                        },
                        singleLine = true,
                        placeholder = { Text("Custom amount") },
                        prefix = { Text("₹ ") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Edit, contentDescription = null)
                        },
                        textStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(AstryxRadius.element),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Donate button supporting tap + long-press to copy UPI ID
                    val donateEnabled = amount > 0
                    val btnShape = RoundedCornerShape(AstryxRadius.element)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(btnShape)
                            .combinedClickable(
                                role = Role.Button,
                                onClick = { if (donateEnabled) onDonate(amount) },
                                onLongClick = onCopyUpiId,
                            ),
                        shape = btnShape,
                        color = if (donateEnabled) pinkTone.solid else pinkTone.solid.copy(alpha = 0.5f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = if (donateEnabled) 1f else 0.7f),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (donateEnabled) "Donate ₹$amount" else "Select an Amount",
                                color = Color.White.copy(alpha = if (donateEnabled) 1f else 0.7f),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Copy UPI ID button
                    AstryxButton(
                        label = "Copy UPI ID: ${AppConstants.DONATION_UPI_ID}",
                        icon = Icons.Rounded.ContentCopy,
                        variant = AstryxButtonVariant.SECONDARY,
                        fillMaxWidth = true,
                        onClick = onCopyUpiId,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "You will complete the payment in your UPI/payment app. Flowraa does not store card or bank details.",
                        fontSize = 12.sp,
                        color = ax.textSecondary,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (showThankYou) {
                Spacer(modifier = Modifier.height(18.dp))
                AstryxBanner(
                    tone = AstryxTone.SUCCESS,
                    icon = Icons.Rounded.CheckCircle,
                    title = "Thank you for your support! 🙏",
                    description = "Your donation helps keep Flowraa free and ad-free.",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // ── 3. About Vexora Technology Showcase Card ─────────────────
            AstryxCard(
                variant = AstryxCardVariant.TINTED,
                tone = AstryxTone.ACCENT,
                elevation = AstryxElevation.LOW,
                contentPadding = PaddingValues(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(AstryxRadius.element))
                                .background(ax.accentMuted),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.vexora_logo),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "About Vexora Technology",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ax.textPrimary,
                            )
                            Text(
                                text = AppConstants.COMPANY_TAGLINE,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ax.textSecondary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = AppConstants.COMPANY_ABOUT,
                        fontSize = 13.sp,
                        color = ax.textPrimary,
                        lineHeight = 19.5.sp,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        AstryxBadge(
                            label = "Vexora Technology — ${AppConstants.COMPANY_TAGLINE}",
                            tone = AstryxTone.ACCENT,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── 4. Footer ────────────────────────────────────────────────
            AstryxDivider()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Flowraa • $versionLabel",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ax.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = AppConstants.COPYRIGHT_CLAIM,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ax.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Made with ❤️ in India",
                fontSize = 12.sp,
                color = ax.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "If Flowraa helps you, consider supporting its development by some donation",
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                color = ax.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
