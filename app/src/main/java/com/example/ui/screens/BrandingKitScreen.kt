package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ReleaseManifestInfo
import com.example.ui.VersionBumpType
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald900
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrandingKitScreen(
    releaseManifest: ReleaseManifestInfo,
    onBack: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onBumpVersion: (VersionBumpType, String) -> Unit
) {
    BackHandler { onBack() }

    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var copiedFeedback by remember { mutableStateOf<String?>(null) }

    val tabs = listOf("Brand & Icon", "Screenshots", "Stores", "Release")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Branding & Release Kit", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("branding_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tab bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedTab = idx },
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                copiedFeedback?.let { note ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }

                when (selectedTab) {
                    0 -> BrandAndIconSection(
                        onCopySvg = { label, svg ->
                            clipboard.setText(AnnotatedString(svg))
                            copiedFeedback = "Copied $label SVG markup to clipboard!"
                        }
                    )
                    1 -> StoreScreenshotsSection()
                    2 -> StoreReadinessSection(
                        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                        onCopyPolicy = {
                            clipboard.setText(AnnotatedString(PrivacyPolicyContent.asPlainText()))
                            copiedFeedback = "Copied Privacy Policy to clipboard!"
                        }
                    )
                    3 -> ReleaseAndGradleSection(
                        manifest = releaseManifest,
                        onBumpVersion = { type, log ->
                            onBumpVersion(type, log)
                            copiedFeedback = "Bumped version (${type.name}) & saved build manifest!"
                        },
                        onCopy = { label, text ->
                            clipboard.setText(AnnotatedString(text))
                            copiedFeedback = "Copied $label to clipboard!"
                        }
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BrandAndIconSection(onCopySvg: (String, String) -> Unit) {
    var showSafeZone by remember { mutableStateOf(true) }

    val emblemSvg = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108">
  <rect width="108" height="108" rx="22" fill="#066A48"/>
  <rect x="33" y="33" width="42" height="42" rx="10" fill="#FFFFFF"/>
  <circle cx="44" cy="44" r="4" fill="#E11D48"/>
  <circle cx="64" cy="44" r="4" fill="#16A34A"/>
  <circle cx="44" cy="64" r="4" fill="#EAB308"/>
  <circle cx="64" cy="64" r="4" fill="#2563EB"/>
  <circle cx="54" cy="54" r="4" fill="#059669"/>
</svg>
    """.trimIndent()

    // Wordmark on dark emerald
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF064E3B)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "PRIMARY WORDMARK & EMBLEM",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF6EE7B7),
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF10B981))
                        .border(2.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(LudoRed))
                            Box(Modifier.size(12.dp).clip(CircleShape).background(LudoYellow))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(LudoGreen))
                            Box(Modifier.size(12.dp).clip(CircleShape).background(LudoBlue))
                        }
                    }
                }
                Column {
                    Text(
                        "SmartAI Ludo",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Play Smarter • Roll Together • Zero Login",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1FAE5)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaletteDot("#059669", Emerald600)
                PaletteDot("#E11D48", LudoRed)
                PaletteDot("#16A34A", LudoGreen)
                PaletteDot("#EAB308", LudoYellow)
                PaletteDot("#2563EB", LudoBlue)
            }
        }
    }

    // Adaptive Icon Layers preview
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Adaptive Icon Concept (108dp)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Safe Zone", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = showSafeZone, onCheckedChange = { showSafeZone = it })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Full composite icon
                IconPreviewTile(label = "Composite", showSafeZone = showSafeZone) {
                    AsyncImage(
                        model = R.drawable.ic_ludo_launcher_fg_1798454444696,
                        contentDescription = "Launcher icon composite",
                        placeholder = if (LocalInspectionMode.current) painterResource(R.drawable.ic_ludo_launcher_fg_1798454444696) else null,
                        error = if (LocalInspectionMode.current) painterResource(R.drawable.ic_ludo_launcher_fg_1798454444696) else null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Background layer (#066A48)
                IconPreviewTile(label = "Background", showSafeZone = false) {
                    Box(Modifier.fillMaxSize().background(Color(0xFF066A48)), contentAlignment = Alignment.Center) {
                        Text("#066A48", color = Color.White, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    }
                }
                // Round launcher mask preview
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    ) {
                        AsyncImage(
                            model = R.drawable.ic_ludo_launcher_fg_1798454444696,
                            contentDescription = "Round icon preview",
                            placeholder = if (LocalInspectionMode.current) painterResource(R.drawable.ic_ludo_launcher_fg_1798454444696) else null,
                            error = if (LocalInspectionMode.current) painterResource(R.drawable.ic_ludo_launcher_fg_1798454444696) else null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Round Mask", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Button(
                onClick = { onCopySvg("Adaptive Emblem", emblemSvg) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy Vector Emblem SVG", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun IconPreviewTile(
    label: String,
    showSafeZone: Boolean,
    content: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            content()
            if (showSafeZone) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PaletteDot(hex: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(color)
                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
        )
        Text(hex, fontSize = 9.sp, color = Color(0xFFD1FAE5), fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun StoreScreenshotsSection() {
    // 1024x500 Feature Graphic Promo Banner
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text("Featured Graphic / Promo Banner (1024×500)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_feature_banner_1798532386292),
                    contentDescription = "Feature graphic banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(
                            listOf(Color(0xD9032B1E), Color.Transparent)
                        )
                    )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp)
                        .widthIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(shape = CircleShape, color = Color(0xFF10B981)) {
                        Text(
                            "NO LOGIN REQUIRED",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        "SmartAI\nLudo",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 26.sp
                    )
                    Text(
                        "1–4P • Smart Bots • 360° Rotate • Oversized Tokens",
                        color = Color(0xFFD1FAE5),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }

    // Phone Screenshot Templates Carousel
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(6.dp))
        Text("Phone Store Screenshot Templates (9:16)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenshotFrame("1–4 Players\n+ SmartAI Fill", "Play solo or pass & play seamlessly", Emerald900, R.drawable.img_lobby_hero_1798454444776)
        ScreenshotFrame("Easy / Med /\nHard AI Bots", "Tactical evaluator with custom speeds", Color(0xFF1E3A8A), R.drawable.img_feature_banner_1798532386292)
        ScreenshotFrame("360° Rotation\n& Big Tokens", "Stacked fanning & clear tap targets", Color(0xFF7F1D1D), R.drawable.ic_ludo_launcher_fg_1798454444696)
        ScreenshotFrame("Confetti &\nUrdu/EN Win", "Celebrations, rankings & rematch", Color(0xFF713F12), R.drawable.img_trophy_banner_1798454459687)
    }

    // Tablet template card
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Tablet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(6.dp))
        Text("Tablet Canonical Layout Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0F172A),
        border = BorderStroke(2.dp, Color(0xFF334155))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.img_lobby_hero_1798454444776),
                contentDescription = "Tablet board preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1.2f).aspectRatio(4f / 3f).clip(RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Adaptive Side-by-Side", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Automatic two-pane layout on foldables & tablets keeps the oversized rotatable board centered beside player scorecards.",
                    color = Color(0xFF94A3B8),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ScreenshotFrame(
    headline: String,
    sub: String,
    tint: Color,
    imageRes: Int
) {
    Column(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(tint)
            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(headline, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        Image(
            painter = painterResource(imageRes),
            contentDescription = headline,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp))
        )
        Text(sub, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun StoreReadinessSection(
    onOpenPrivacyPolicy: () -> Unit,
    onCopyPolicy: () -> Unit
) {
    val stores = listOf(
        Triple("Google Play Store", "READY • AAB / SDK 37", listOf(
            "No gambling, real-money, or crypto claims (strictly casual board game)",
            "Zero dangerous permissions — uses Android Photo Picker & normal VIBRATE only",
            "App title <= 30 chars, clean branding, adaptive icon + round raster PNGs",
            "Data safety: local-only Room/DataStore storage; optional guest room disclosure",
            "Signed release build required before Play Console upload"
        )),
        Triple("Amazon Appstore", "READY • Fire / Android", listOf(
            "No Google Play Services hard dependency required for gameplay",
            "Landscape & portrait adaptive layouts verified for Fire tablets",
            "Synthesized offline audio works without external codec links"
        )),
        Triple("APKPure", "READY • Verified APK", listOf(
            "Clean package name target: com.smartai.ludo",
            "No dynamic code loading (.dex/.jar/.so) or hidden trackers",
            "Version bump manifest ensures accurate APK update checks"
        )),
        Triple("Uptodown", "READY • Safe Distribution", listOf(
            "Release-signed APK recommended to pass Play Protect & integrity checks",
            "Clear changelog and semantic versioning included in Build Manifest",
            "Privacy-friendly zero-login onboarding"
        ))
    )

    stores.forEach { (storeName, status, items) ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(storeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            status,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                items.forEach { line ->
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                        )
                        Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    "Privacy Policy (Effective ${PrivacyPolicyContent.EFFECTIVE_DATE}): Local-only profile, avatar, settings & snapshot storage. Contact: ${PrivacyPolicyContent.CONTACT_EMAIL}.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenPrivacyPolicy,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("View Policy", color = Color.White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onCopyPolicy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Policy")
                }
            }
        }
    }
}

@Composable
private fun ReleaseAndGradleSection(
    manifest: ReleaseManifestInfo,
    onBumpVersion: (VersionBumpType, String) -> Unit,
    onCopy: (String, String) -> Unit
) {
    var changelogDraft by remember(manifest.changelog) { mutableStateOf(manifest.changelog) }

    val manifestJson = """
{
  "packageId": "${manifest.packageId}",
  "versionName": "${manifest.versionName}",
  "versionCode": ${manifest.versionCode},
  "builtAt": "${manifest.builtAtIso.ifBlank { "pending-release-build" }}",
  "changelog": "${changelogDraft.replace("\"", "'")}",
  "verificationReminder": "Regenerate & clean-verify source files before packaging signed release APK/AAB."
}
    """.trimIndent()

    val debugKeytool = "keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android"
    val releaseKeytool = "keytool -list -v -keystore my-release-key.jks -alias smartai_ludo"
    val buildSpecSnippet = """
// Suggested Release Gradle Alignment (com.smartai.ludo)
android {
  compileSdk = 37
  defaultConfig {
    applicationId = "com.smartai.ludo"
    minSdk = 24
    targetSdk = 37
    versionCode = ${manifest.versionCode}
    versionName = "${manifest.versionName}"
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
}
    """.trimIndent()

    // Version Bump Generator
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Auto Version Bump & Build Manifest", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                "Active: v${manifest.versionName} (versionCode ${manifest.versionCode})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
            )
            OutlinedTextField(
                value = changelogDraft,
                onValueChange = { changelogDraft = it },
                label = { Text("Release Changelog Entry") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onBumpVersion(VersionBumpType.PATCH, changelogDraft) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("+Patch", color = Color.White, fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { onBumpVersion(VersionBumpType.MINOR, changelogDraft) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("+Minor", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { onBumpVersion(VersionBumpType.MAJOR, changelogDraft) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("+Major", fontWeight = FontWeight.Bold) }
            }
            CopyCodeBlock("build-manifest.json", manifestJson, onCopy)
        }
    }

    // Gradle & JDK alignment
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Android / Gradle & Signing Hygiene", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                "AGP 9.1.1 • Kotlin 2.4.21 • Compose BOM 2026.06.01 • JDK 11+ bytecode • Zero deprecated flags • Remember to regenerate & verify all source files on every release build so stale APK/AAB artifacts are never reused.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CopyCodeBlock("Release Gradle Block", buildSpecSnippet, onCopy)
            CopyCodeBlock("Debug SHA-1 & SHA-256", debugKeytool, onCopy)
            CopyCodeBlock("Release SHA-1 & SHA-256", releaseKeytool, onCopy)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                "Play Protect & Sideload Hygiene: Always distribute signed release builds matching the exact applicationId (com.smartai.ludo), keep AndroidManifest minimal, and verify SHA-256 fingerprints before publishing to Amazon, APKPure, or Uptodown.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CopyCodeBlock(
    label: String,
    code: String,
    onCopy: (String, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            IconButton(onClick = { onCopy(label, code) }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", modifier = Modifier.size(18.dp))
            }
        }
        Text(
            code,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
        )
    }
}
