package com.kancastudyo.pro

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale

val BgDark = Color(0xFF0B0C10)
val SurfaceCard = Color(0xFF151720)
val RailBg = Color(0xFF10121A)
val BorderLine = Color(0xFF252838)
val AccentPink = Color(0xFFFF2E63)
val AccentCyan = Color(0xFF08D9D6)
val AccentGold = Color(0xFFFFC93C)
val AccentGreen = Color(0xFF22C55E)
val AccentPurple = Color(0xFF9D4EDD)
val TextMain = Color(0xFFF4F5F8)
val TextSub = Color(0xFF98A0B8)

private fun openUrlSafe(ctx: Context, url: String) {
    if (url.isBlank()) return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        ctx.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(ctx, "Link açılamadı", Toast.LENGTH_SHORT).show()
    }
}

private fun categoryIcon(cat: StudioCategory): ImageVector = when (cat) {
    StudioCategory.HAVAS -> Icons.Rounded.AutoAwesome
    StudioCategory.RITUEL -> Icons.Rounded.WaterDrop
    StudioCategory.ESMA -> Icons.Rounded.MenuBook
    StudioCategory.ASK_BEREKET -> Icons.Rounded.Favorite
    StudioCategory.BURC -> Icons.Rounded.Star
    StudioCategory.GLOBAL -> Icons.Rounded.Public
}

@Composable
fun ManagerChatScreen(
    messages: List<ChatMessage>,
    isBusy: Boolean,
    errorMessage: String?,
    onSend: (String, Uri?, String) -> Unit,
    onClearChat: () -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var pendingLabel by remember { mutableStateOf("") }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val mime = ctx.contentResolver.getType(uri).orEmpty().lowercase()
            pendingUri = uri
            pendingLabel = if (mime.startsWith("video/")) "Video eklendi" else "Görsel eklendi"
            Toast.makeText(ctx, "$pendingLabel, sorunu yazıp gönder", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(messages.size, isBusy) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(Modifier.fillMaxSize().background(BgDark)) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(RailBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Sosyal Medya Yöneticin", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("Gerçek verilerini bilen koçun • Yazış veya video at", color = AccentCyan, fontSize = 11.sp)
            }
            if (messages.isNotEmpty()) {
                IconButton(onClick = onClearChat) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Sohbeti Temizle", tint = TextSub)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BorderLine))

        if (!errorMessage.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AccentPink.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(errorMessage, color = AccentPink, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderLine, RoundedCornerShape(16.dp))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Hazırım, neyin üstüne gidelim?", color = AccentCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Çekilen gerçek videoların, büyüme stratejin veya galeriden ekleyeceğin bir videonun eksikleri hakkında sınırsız konuşabiliriz:",
                                color = TextSub,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                            val starters = listOf(
                                "Çekilen son videolarıma bakarak bu hafta hangi konuyu tekrar çekeyim?",
                                "TikTok ve Instagram etkileşimimi yükseltmek için ilk 2 saniyede neyi değiştireyim?",
                                "En düşük izlenen videolarımda ortak hata ne?"
                            )
                            starters.forEach { q ->
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BgDark)
                                        .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                                        .clickable { onSend(q, null, "") }
                                        .padding(10.dp)
                                ) {
                                    Text(q, color = TextMain, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        val bubbleShape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (msg.isUser) 16.dp else 4.dp,
                            bottomEnd = if (msg.isUser) 4.dp else 16.dp
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .clip(bubbleShape)
                                .background(if (msg.isUser) AccentPink.copy(alpha = 0.22f) else SurfaceCard)
                                .border(1.dp, if (msg.isUser) AccentPink.copy(alpha = 0.55f) else BorderLine, bubbleShape)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(
                                    if (msg.isUser) "Sen" else "Yönetici AI",
                                    color = if (msg.isUser) AccentPink else AccentCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (!msg.isUser) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Kopyala",
                                        tint = TextSub,
                                        modifier = Modifier.size(15.dp).clickable {
                                            clipboard.setText(AnnotatedString(msg.text))
                                            Toast.makeText(ctx, "Yanıt kopyalandı", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                            if (msg.attachmentLabel.isNotBlank()) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(AccentGold.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(msg.attachmentLabel, color = AccentGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(msg.text, color = TextMain, fontSize = 13.sp, lineHeight = 19.sp)
                        }
                    }
                }
            }

            if (isBusy) {
                item {
                    Row(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(SurfaceCard).padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AccentCyan)
                        Text("Yöneticin analiz ediyor...", color = AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().background(RailBg).border(1.dp, BorderLine).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (pendingUri != null) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(AccentGold.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pendingLabel, color = AccentGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Kaldır",
                        tint = AccentGold,
                        modifier = Modifier.size(16.dp).clickable {
                            pendingUri = null
                            pendingLabel = ""
                        }
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = { mediaPicker.launch(arrayOf("image/*", "video/*")) },
                    enabled = !isBusy,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceCard)
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = "Video veya Görsel Ekle", tint = AccentGold)
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Yöneticinle konuş...", fontSize = 13.sp, color = TextSub) },
                    colors = studioFieldColors(AccentCyan),
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )

                val canSend = !isBusy && (inputText.isNotBlank() || pendingUri != null)
                IconButton(
                    onClick = {
                        if (canSend) {
                            val textToSend = inputText.trim()
                            val uriToSend = pendingUri
                            val labelToSend = pendingLabel
                            inputText = ""
                            pendingUri = null
                            pendingLabel = ""
                            onSend(textToSend, uriToSend, labelToSend)
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (canSend) AccentCyan else SurfaceCard)
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = "Gönder", tint = if (canSend) Color.Black else TextSub)
                }
            }
        }
    }
}

@Composable
fun XrayRadarScreen(
    config: BrainConfig,
    selectedPlatform: String,
    onSelectPlatform: (String) -> Unit,
    selectedScope: TwinScope,
    onSelectScope: (TwinScope) -> Unit,
    currentReport: XrayReport?,
    globalHits: List<GlobalHit>,
    isAnalyzing: Boolean,
    isHunting: Boolean,
    isCloning: Boolean,
    statusError: String?,
    onUpdateConfig: (BrainConfig) -> Unit,
    onRunXray: (List<Uri>, String) -> Unit,
    onSaveCalculatedReport: (XrayReport) -> Unit,
    onHuntGlobal: (String, TwinScope, ScrapedVideo?) -> Unit,
    onSaveGlobalHitToStudio: (GlobalHit, String) -> Unit,
    onCloneLink: (String) -> Unit
) {
    val ctx = LocalContext.current

    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var xrayNote by remember { mutableStateOf("") }
    var globalQuery by remember { mutableStateOf("") }
    var cloneInput by remember { mutableStateOf("") }
    var showProModal by remember { mutableStateOf(false) }
    var modalStartTab by remember { mutableStateOf(0) }
    var lastOpenedTimestamp by remember { mutableStateOf(currentReport?.updatedAt ?: 0L) }

    LaunchedEffect(currentReport?.updatedAt) {
        val ts = currentReport?.updatedAt ?: 0L
        if (ts > 0L && ts != lastOpenedTimestamp) {
            lastOpenedTimestamp = ts
            modalStartTab = 0
            showProModal = true
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris.take(4)
            Toast.makeText(ctx, "${selectedUris.size} ekran görüntüsü seçildi", Toast.LENGTH_SHORT).show()
        }
    }

    val activeHandle = if (selectedPlatform == "TikTok") config.tiktokHandle else config.instagramHandle
    val platformAccent = if (selectedPlatform == "TikTok") AccentPink else AccentPurple
    val hasApify = config.apifyToken.trim().length > 10
    val hasTavily = config.tavilyKey.trim().length > 10

    if (showProModal) {
        XrayProModalDialog(
            platform = selectedPlatform,
            handle = activeHandle,
            report = currentReport,
            initialTab = modalStartTab,
            onDismiss = { showProModal = false },
            onSaveCalculated = { updated ->
                lastOpenedTimestamp = updated.updatedAt
                onSaveCalculatedReport(updated)
                Toast.makeText(ctx, "$selectedPlatform hesaplaması kaydedildi!", Toast.LENGTH_SHORT).show()
            },
            onFindTwinsForVideo = { vid ->
                showProModal = false
                Toast.makeText(ctx, "Seçilen videonun ${selectedScope.label} ikizleri aranıyor...", Toast.LENGTH_SHORT).show()
                onHuntGlobal("", selectedScope, vid)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Canlı Veri & Viral İkiz", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Button(
                onClick = {
                    modalStartTab = 2
                    showProModal = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Rounded.Calculate, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Hesaplayıcı", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(
                label = if (hasApify) "Apify Video Motoru: AKTİF" else "Apify: Beyin'den Ekle",
                active = hasApify,
                modifier = Modifier.weight(1f)
            )
            StatusPill(
                label = if (hasTavily) "Tavily Canlı Web: AKTİF" else "Tavily: Beyin'den Ekle",
                active = hasTavily,
                modifier = Modifier.weight(1f)
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("TikTok" to AccentPink, "Instagram" to AccentPurple).forEach { (plat, col) ->
                val active = selectedPlatform == plat
                Button(
                    onClick = { onSelectPlatform(plat) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (active) col else SurfaceCard),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text(plat, color = if (active) Color.White else TextSub, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        if (!statusError.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AccentPink.copy(alpha = 0.14f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(statusError, color = AccentPink, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }

        // 1. GERÇEK PROFİL & VİDEO ÇEKİCİ
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, BorderLine, RoundedCornerShape(14.dp))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("1. $selectedPlatform Gerçek Video & Hesap Röntgeni", color = platformAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    if (hasApify) "Kullanıcı adını tam yaz (örn: @aforizmam). Apify son videolarını canlı indirir, medyan tabanını, patlama çarpanını ve tutan süreyi hesaplar."
                    else "Gerçek videoları canlı çekmek için Beyin sekmesine ücretsiz Apify Token ekle (veya ekran görüntüsü seç).",
                    color = TextSub,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                OutlinedTextField(
                    value = activeHandle,
                    onValueChange = { v ->
                        if (selectedPlatform == "TikTok") onUpdateConfig(config.copy(tiktokHandle = v))
                        else onUpdateConfig(config.copy(instagramHandle = v))
                    },
                    label = { Text("$selectedPlatform @kullanıcıadın (örn: @aforizmam)") },
                    singleLine = true,
                    colors = studioFieldColors(platformAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(42.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (selectedUris.isEmpty()) "Opsiyonel Ekran Görüntüsü" else "${selectedUris.size} Görsel Seçildi",
                            color = AccentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (selectedUris.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { selectedUris = emptyList() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Text("Temizle", color = TextSub, fontSize = 11.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = xrayNote,
                    onValueChange = { xrayNote = it },
                    label = { Text("Özel soru (opsiyonel)") },
                    singleLine = true,
                    colors = studioFieldColors(platformAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onRunXray(selectedUris, xrayNote) },
                    enabled = !isAnalyzing,
                    colors = ButtonDefaults.buttonColors(containerColor = platformAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("$selectedPlatform Videoları Canlı Çekiliyor...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else {
                        Icon(Icons.Rounded.BarChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (hasApify) "Gerçek Videoları Çek & Hesapla" else "Röntgeni Başlat",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (currentReport != null && (currentReport.summary.isNotBlank() || currentReport.videos.isNotEmpty() || currentReport.viralScore > 0)) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(BorderLine))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgDark)
                            .border(1.dp, if (currentReport.isRealData) AccentGreen.copy(alpha = 0.55f) else AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable {
                                modalStartTab = 0
                                showProModal = true
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                (if (currentReport.isRealData) "GERÇEK VERİ • " else "") + "$selectedPlatform: ${currentReport.viralScore}/100 (${currentReport.videos.size} video)",
                                color = if (currentReport.isRealData) AccentGreen else AccentCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                            Text(
                                "Medyan: ${MetricsCalculator.formatCompact(currentReport.medianViews)} • Ort: ${MetricsCalculator.formatCompact(currentReport.avgViews)}",
                                color = TextSub,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(8.dp)).background(AccentCyan.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Detayı Aç", color = AccentCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. SEÇMELİ VİRAL İKİZ AVCISI (TÜMÜ / TÜRKİYE / GLOBAL)
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().border(1.5.dp, AccentCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("2. Viral İkiz Avcısı — Seninkine Benzeyenler (${globalHits.size})", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "En çok tutan videolarına bakıp seçtiğin bölgede patlamış gerçek benzer videoları bulur ve her biri için 3 farklı seviyede (Vurucu / Gizem / Kaydet) metin yazar.",
                    color = TextSub,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                val topSeedTitle = currentReport?.videos?.firstOrNull()?.title?.take(55).orEmpty()
                if (topSeedTitle.isNotBlank()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AccentGreen.copy(alpha = 0.12f))
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "Otomatik Referans: En çok tutan videoların (en üst: \"$topSeedTitle...\")",
                            color = AccentGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // BÖLGE SEÇİCİ: TÜMÜ / TÜRKİYE / GLOBAL
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TwinScope.values().forEach { sc ->
                        val active = selectedScope == sc
                        val col = when (sc) {
                            TwinScope.ALL -> AccentCyan
                            TwinScope.TURKEY -> AccentPink
                            TwinScope.GLOBAL -> AccentGreen
                        }
                        Button(
                            onClick = { onSelectScope(sc) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (active) col else BgDark),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Text(
                                sc.label,
                                color = if (active) (if (sc == TwinScope.TURKEY) Color.White else Color.Black) else TextSub,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = globalQuery,
                    onValueChange = { globalQuery = it },
                    label = { Text("İsteğe bağlı konu (boşsa tutan videolarından arar)") },
                    singleLine = true,
                    colors = studioFieldColors(AccentCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onHuntGlobal(globalQuery, selectedScope, null) },
                    enabled = !isHunting,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    if (isHunting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        Spacer(Modifier.width(8.dp))
                        Text("${selectedScope.label} Benzer Viraller Taranıyor...", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    } else {
                        Icon(Icons.Rounded.TravelExplore, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${selectedScope.label} • Benzer Viralleri Bul & Yaz", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                globalHits.forEach { hit ->
                    ViralTwinCard(
                        hit = hit,
                        onSaveToStudio = { chosenScript -> onSaveGlobalHitToStudio(hit, chosenScript) }
                    )
                }
            }
        }

        // 3. TEK LİNK KLONLAYICI
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, BorderLine, RoundedCornerShape(14.dp))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3. Tek Link / Video Klonlayıcı", color = AccentGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                OutlinedTextField(
                    value = cloneInput,
                    onValueChange = { cloneInput = it },
                    label = { Text("TikTok / Reels linki veya beğendiğin video özeti") },
                    colors = studioFieldColors(AccentGold),
                    minLines = 2,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { if (cloneInput.isNotBlank()) onCloneLink(cloneInput) },
                    enabled = !isCloning && cloneInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    if (isCloning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        Spacer(Modifier.width(8.dp))
                        Text("Kanca Sökülüyor...", color = Color.Black, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kancasını Sök & Stüdyoya Ekle", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ViralTwinCard(
    hit: GlobalHit,
    onSaveToStudio: (String) -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var variantIdx by remember(hit.id) { mutableStateOf(0) }

    val activeScript = when (variantIdx) {
        1 -> hit.scriptMystery.ifBlank { hit.script }
        2 -> hit.scriptSave.ifBlank { hit.script }
        else -> hit.script
    }
    val hasVariants = hit.scriptMystery.isNotBlank() || hit.scriptSave.isNotBlank()
    val regionColor = if (hit.regionTag.contains("TÜRK", ignoreCase = true)) AccentPink else AccentGreen

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BgDark)
            .border(1.dp, regionColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.clip(RoundedCornerShape(4.dp)).background(regionColor.copy(alpha = 0.20f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text(hit.regionTag.ifBlank { "GLOBAL" }, color = regionColor, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text(hit.coverText, color = AccentGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("${hit.estimatedSecondsFor(activeScript)} sn • ${hit.wordCountFor(activeScript)} kel", color = AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }

        if (hit.matchedMyVideo.isNotBlank()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(AccentPurple.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("Benzerlik: ${hit.matchedMyVideo}", color = TextMain, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }

        if (hit.realViews > 0 || hit.realLikes > 0) {
            Text(
                "Gerçek Video: ${MetricsCalculator.formatCompact(hit.realViews)} izlenme • ${MetricsCalculator.formatCompact(hit.realLikes)} beğeni",
                color = AccentGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text("Orijinal Konsept: ${hit.sourceConcept}", color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        if (hit.whyViral.isNotBlank()) {
            Text(hit.whyViral, color = TextSub, fontSize = 11.sp, lineHeight = 16.sp)
        }

        if (hasVariants) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "Vurucu", 1 to "Gizem", 2 to "Kaydet").forEach { (idx, label) ->
                    val sel = variantIdx == idx
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) AccentCyan else SurfaceCard)
                            .clickable { variantIdx = idx }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (sel) Color.Black else TextSub, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceCard)
                .padding(10.dp)
        ) {
            Text(activeScript, color = TextMain, fontSize = 13.sp, lineHeight = 19.sp)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (hit.sourceUrl.isNotBlank()) {
                OutlinedButton(
                    onClick = { openUrlSafe(ctx, hit.sourceUrl) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(34.dp)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Orijinali Aç", color = AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Button(
                onClick = { onSaveToStudio(activeScript) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).height(34.dp)
            ) {
                Text("Stüdyoya At", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(activeScript))
                    Toast.makeText(ctx, "Seçili metin kopyalandı", Toast.LENGTH_SHORT).show()
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(0.9f).height(34.dp)
            ) {
                Text("Kopyala", color = TextMain, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, active: Boolean, modifier: Modifier = Modifier) {
    val col = if (active) AccentGreen else AccentGold
    Row(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(col.copy(alpha = 0.12f))
            .border(1.dp, col.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(label, color = col, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun XrayProModalDialog(
    platform: String,
    handle: String,
    report: XrayReport?,
    initialTab: Int,
    onDismiss: () -> Unit,
    onSaveCalculated: (XrayReport) -> Unit,
    onFindTwinsForVideo: (ScrapedVideo) -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var activeTab by remember { mutableStateOf(initialTab.coerceIn(0, 2)) }

    var followersTxt by remember(report) { mutableStateOf(if ((report?.followers ?: 0L) > 0) report!!.followers.toString() else "") }
    var viewsTxt by remember(report) { mutableStateOf(if ((report?.avgViews ?: 0L) > 0) report!!.avgViews.toString() else "") }
    var likesTxt by remember(report) { mutableStateOf(if ((report?.avgLikes ?: 0L) > 0) report!!.avgLikes.toString() else "") }
    var commentsTxt by remember(report) { mutableStateOf(if ((report?.avgComments ?: 0L) > 0) report!!.avgComments.toString() else "") }
    var savesTxt by remember(report) { mutableStateOf(if ((report?.avgSaves ?: 0L) > 0) report!!.avgSaves.toString() else "") }

    val fVal = followersTxt.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val vVal = viewsTxt.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val lVal = likesTxt.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val cVal = commentsTxt.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val sVal = savesTxt.filter { it.isDigit() }.toLongOrNull() ?: 0L

    val liveCalc = remember(platform, fVal, vVal, lVal, cVal, sVal, report) {
        MetricsCalculator.compute(
            platform = platform,
            followers = fVal,
            avgViews = vVal,
            avgLikes = lVal,
            avgComments = cVal,
            avgSaves = sVal,
            aiHook = report?.hookScore ?: 0,
            aiRetention = report?.retentionScore ?: 0,
            aiGrowth = report?.growthScore ?: 0
        )
    }

    val accent = if (platform == "TikTok") AccentPink else AccentPurple
    val scrapedVideos = report?.videos.orEmpty()
    val medianBase = (report?.medianViews ?: 0L).let { if (it > 0) it else vVal }.coerceAtLeast(1L)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = BgDark),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .border(1.5.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().background(RailBg).padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("$platform PRO ANALİZ", color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                            if (report?.isRealData == true) {
                                Box(Modifier.clip(RoundedCornerShape(4.dp)).background(AccentGreen.copy(alpha = 0.2f)).padding(horizontal = 5.dp, vertical = 2.dp)) {
                                    Text("CANLI VERİ", color = AccentGreen, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                        Text(handle.ifBlank { "@hesap" }, color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = TextMain)
                    }
                }

                Row(
                    Modifier.fillMaxWidth().background(RailBg).padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabItems = listOf(
                        0 to "Rapor",
                        1 to "Videolar (${scrapedVideos.size})",
                        2 to "Hesaplayıcı"
                    )
                    tabItems.forEach { (idx, title) ->
                        val sel = activeTab == idx
                        Button(
                            onClick = { activeTab = idx },
                            colors = ButtonDefaults.buttonColors(containerColor = if (sel) accent else SurfaceCard),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(36.dp)
                        ) {
                            Text(title, color = if (sel) Color.White else TextSub, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Box(Modifier.fillMaxWidth().height(1.dp).background(BorderLine))

                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val scoreColor = when {
                        liveCalc.viralScore >= 75 -> AccentGreen
                        liveCalc.viralScore >= 50 -> AccentCyan
                        liveCalc.viralScore > 0 -> AccentGold
                        else -> AccentPink
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceCard)
                            .border(1.dp, scoreColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("GERÇEK VİRAL SKOR", color = TextSub, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(liveCalc.verdictLabel, color = scoreColor, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "Takipçi: ${MetricsCalculator.formatCompact(fVal)} • Taban(Medyan): ${MetricsCalculator.formatCompact(report?.medianViews ?: vVal)}",
                                color = TextSub,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            Modifier.size(62.dp).clip(RoundedCornerShape(16.dp)).background(scoreColor.copy(alpha = 0.16f)).border(1.5.dp, scoreColor, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${liveCalc.viralScore}", color = scoreColor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                                Text("/100", color = TextSub, fontSize = 9.sp)
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMiniBox("Ort. İzlenme", MetricsCalculator.formatCompact(vVal), AccentCyan, Modifier.weight(1f))
                        KpiMiniBox("Keşfet Çarpanı", "${String.format(Locale.US, "%.1f", liveCalc.viewToFollowerRatio)}x", AccentGold, Modifier.weight(1f))
                        KpiMiniBox("Etkileşim", "%${String.format(Locale.US, "%.1f", liveCalc.engagementRate)}", AccentGreen, Modifier.weight(1f))
                    }

                    when (activeTab) {
                        0 -> {
                            // 4 Ayrı Algoritma Sinyali
                            if (report != null && (report.likeRate > 0 || report.commentRate > 0 || report.saveRate > 0 || report.shareRate > 0)) {
                                Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("4 Ayrı Keşfet Sinyali", color = AccentGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            KpiMiniBox("Beğeni", "%${String.format(Locale.US, "%.1f", report.likeRate)}", AccentPink, Modifier.weight(1f))
                                            KpiMiniBox("Yorum", "%${String.format(Locale.US, "%.2f", report.commentRate)}", AccentCyan, Modifier.weight(1f))
                                            KpiMiniBox("Kaydetme", "%${String.format(Locale.US, "%.2f", report.saveRate)}", AccentGreen, Modifier.weight(1f))
                                            KpiMiniBox("Paylaşım", "%${String.format(Locale.US, "%.2f", report.shareRate)}", AccentGold, Modifier.weight(1f))
                                        }
                                        if (report.bestDurationNote.isNotBlank()) {
                                            Text(report.bestDurationNote, color = AccentCyan, fontSize = 11.sp, lineHeight = 16.sp)
                                        }
                                    }
                                }
                            }

                            Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Algoritma Kırılımı", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    ScoreBarRow("0–2 Sn Kanca Gücü", liveCalc.hookScore, AccentPink)
                                    ScoreBarRow("İzlenme & Loop Tutma", liveCalc.retentionScore, AccentCyan)
                                    ScoreBarRow("Büyüme & Keşfet İvmesi", liveCalc.growthScore, AccentGreen)
                                }
                            }

                            if (report != null && report.summary.isNotBlank()) {
                                Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Genel Teşhis", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(report.summary, color = TextMain, fontSize = 12.sp, lineHeight = 18.sp)
                                        if (report.whatWorked.isNotBlank()) {
                                            Text("Patlayan Formül:", color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(report.whatWorked, color = TextMain, fontSize = 12.sp, lineHeight = 17.sp)
                                        }
                                        if (report.whatFailed.isNotBlank()) {
                                            Text("Düşen Videoların Hatası:", color = AccentPink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(report.whatFailed, color = TextMain, fontSize = 12.sp, lineHeight = 17.sp)
                                        }
                                        if (report.nextAction.isNotBlank()) {
                                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AccentGold.copy(alpha = 0.14f)).padding(10.dp)) {
                                                Text("Hemen Bunu Çek: ${report.nextAction}", color = AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (scrapedVideos.isEmpty()) {
                                Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                                    Text(
                                        "Tek tek video verisi henüz çekilmemiş. Gerçek Videoları Çek & Hesapla butonuna bastığında videoların burada patlama çarpanıyla sıralanır.",
                                        color = TextSub,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            } else {
                                scrapedVideos.forEachIndexed { idx, vid ->
                                    val mult = if (vid.views > 0) vid.views.toDouble() / medianBase.toDouble() else 0.0
                                    val multStr = String.format(Locale.US, "%.1fx", mult)
                                    val statusText = when {
                                        vid.views == 0L -> "0 İZLENME"
                                        mult >= 1.6 -> "$multStr PATLADI"
                                        mult >= 0.8 -> "$multStr NORMAL"
                                        else -> "$multStr DÜŞÜK"
                                    }
                                    val statusColor = when {
                                        vid.views == 0L -> AccentPink
                                        mult >= 1.6 -> AccentGreen
                                        mult >= 0.8 -> AccentCyan
                                        else -> AccentPink
                                    }
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderLine, RoundedCornerShape(12.dp))
                                    ) {
                                        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                                Text("#${idx + 1} • ${vid.postedAt.ifBlank { platform }} • ${vid.durationSec}sn", color = TextSub, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(statusColor.copy(alpha = 0.18f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                                    Text(statusText, color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                            Text(vid.title, color = TextMain, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
                                            Text(
                                                "İzlenme: ${MetricsCalculator.formatCompact(vid.views)} • Beğeni: ${MetricsCalculator.formatCompact(vid.likes)} • Yorum: ${vid.comments} • Kayd: ${vid.saves}",
                                                color = AccentGold,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Button(
                                                    onClick = { onFindTwinsForVideo(vid) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.weight(1f).height(32.dp)
                                                ) {
                                                    Icon(Icons.Rounded.TravelExplore, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("İkizini Bul & Yaz", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                                if (vid.url.isNotBlank()) {
                                                    OutlinedButton(
                                                        onClick = { openUrlSafe(ctx, vid.url) },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.height(32.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(14.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Aç", color = AccentCyan, fontSize = 10.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Text("$platform Canlı Metrik Hesaplayıcı", color = AccentGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        NumField("Takipçi", followersTxt, { followersTxt = it }, accent, Modifier.weight(1f))
                                        NumField("Ort. İzlenme", viewsTxt, { viewsTxt = it }, accent, Modifier.weight(1f))
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        NumField("Ort. Beğeni", likesTxt, { likesTxt = it }, accent, Modifier.weight(1f))
                                        NumField("Ort. Yorum", commentsTxt, { commentsTxt = it }, accent, Modifier.weight(1f))
                                    }
                                    NumField("Ort. Kaydetme + Paylaşım", savesTxt, { savesTxt = it }, accent, Modifier.fillMaxWidth())

                                    Button(
                                        onClick = {
                                            val base = report ?: XrayReport(platform = platform, handle = handle)
                                            val updated = base.copy(
                                                platform = platform,
                                                handle = handle,
                                                followers = fVal,
                                                avgViews = vVal,
                                                medianViews = if (base.medianViews > 0) base.medianViews else vVal,
                                                avgLikes = lVal,
                                                avgComments = cVal,
                                                avgSaves = sVal,
                                                engagementRate = liveCalc.engagementRate,
                                                viewToFollowerRatio = liveCalc.viewToFollowerRatio,
                                                viralScore = liveCalc.viralScore,
                                                hookScore = liveCalc.hookScore,
                                                retentionScore = liveCalc.retentionScore,
                                                growthScore = liveCalc.growthScore,
                                                verdictLabel = liveCalc.verdictLabel,
                                                updatedAt = System.currentTimeMillis()
                                            )
                                            onSaveCalculated(updated)
                                            activeTab = 0
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().height(46.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Hesaplamayı Kaydet", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth().background(RailBg).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val txt = buildString {
                                append("$platform PRO RÖNTGEN ($handle)\n")
                                append("Viral Skor: ${liveCalc.viralScore}/100 (${liveCalc.verdictLabel})\n")
                                append("Etkileşim: %${String.format(Locale.US, "%.1f", liveCalc.engagementRate)} | Keşfet: ${String.format(Locale.US, "%.1f", liveCalc.viewToFollowerRatio)}x\n")
                                if (!report?.summary.isNullOrBlank()) append("\nÖzet: ${report?.summary}\n")
                                if (!report?.nextAction.isNullOrBlank()) append("Hemen Çek: ${report?.nextAction}")
                            }
                            clipboard.setText(AnnotatedString(txt))
                            Toast.makeText(ctx, "Rapor kopyalandı", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(42.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Raporu Kopyala", color = AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.7f).height(42.dp)
                    ) {
                        Text("Tamam", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMiniBox(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCard)
            .border(1.dp, BorderLine, RoundedCornerShape(12.dp))
            .padding(vertical = 9.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(value, color = color, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(title, color = TextSub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ScoreBarRow(label: String, score: Int, color: Color) {
    val safe = score.coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(label, color = TextSub, fontSize = 11.sp)
            Text("$safe / 100", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(BgDark)) {
            Box(Modifier.fillMaxWidth(safe / 100f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(color))
        }
    }
}

@Composable
private fun NumField(label: String, value: String, onChange: (String) -> Unit, accent: Color, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { s -> onChange(s.filter { it.isDigit() }) },
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = studioFieldColors(accent),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    )
}

@Composable
fun StudioWorkspaceScreen(
    selectedCategory: StudioCategory,
    onSelectCategory: (StudioCategory) -> Unit,
    cards: List<ScriptCard>,
    isGenerating: Boolean,
    errorMessage: String?,
    onGenerate: (String) -> Unit,
    onSendToBroadcast: (ScriptCard) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDeleteCard: (String) -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var topicInput by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }

    val visibleCards = remember(cards, selectedCategory, onlyFavorites) {
        if (onlyFavorites) cards.filter { it.isFavorite }
        else cards.filter { it.categoryId == selectedCategory.id }
    }

    Row(Modifier.fillMaxSize().background(BgDark)) {
        Column(
            modifier = Modifier.width(74.dp).fillMaxHeight().background(RailBg).padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("KANCA", color = AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            Box(Modifier.fillMaxWidth().height(1.dp).background(BorderLine))

            StudioCategory.values().forEach { cat ->
                val active = !onlyFavorites && selectedCategory == cat
                val accent = Color(cat.accentHex)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) accent.copy(alpha = 0.18f) else Color.Transparent)
                        .border(1.dp, if (active) accent else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable {
                            onlyFavorites = false
                            onSelectCategory(cat)
                        }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(categoryIcon(cat), contentDescription = cat.shortLabel, tint = if (active) accent else TextSub, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(cat.shortLabel, color = if (active) TextMain else TextSub, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (onlyFavorites) AccentGold.copy(alpha = 0.18f) else Color.Transparent)
                    .border(1.dp, if (onlyFavorites) AccentGold else Color.Transparent, RoundedCornerShape(12.dp))
                    .clickable { onlyFavorites = !onlyFavorites }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Bookmark, contentDescription = "Favoriler", tint = if (onlyFavorites) AccentGold else TextSub, modifier = Modifier.size(20.dp))
                Text("Arşiv", color = if (onlyFavorites) AccentGold else TextSub, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Box(Modifier.fillMaxHeight().width(1.dp).background(BorderLine))

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val accent = if (onlyFavorites) AccentGold else Color(selectedCategory.accentHex)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (onlyFavorites) "Favori Kanca Arşivi" else selectedCategory.fullTitle, color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("10–15 sn • 25–42 kelime • Loop hazır", color = TextSub, fontSize = 11.sp)
                }
                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("${visibleCards.size} Kart", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (!onlyFavorites) {
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    placeholder = { Text("İsteğe bağlı konu (boşsa en şaşırtıcıları seçer)", fontSize = 12.sp, color = TextSub) },
                    singleLine = true,
                    colors = studioFieldColors(accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onGenerate(topicInput) },
                    enabled = !isGenerating,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        Spacer(Modifier.width(8.dp))
                        Text("5 Yeni 12 Sn Kart Üretiliyor...", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("5 Hazır 10–15 Sn Video Üret", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = AccentPink.copy(alpha = 0.14f)), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMessage, color = AccentPink, fontSize = 11.sp, modifier = Modifier.padding(10.dp))
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                if (visibleCards.isEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (onlyFavorites) "Henüz favori kartın yok." else "Bu kategoride kart yok. Yukarıdan hemen 5 yeni kart üret.",
                                color = TextSub,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(visibleCards, key = { it.id }) { card ->
                        ScriptCardView(
                            card = card,
                            accent = Color(StudioCategory.byId(card.categoryId).accentHex),
                            onCopyScript = {
                                clipboard.setText(AnnotatedString(card.script))
                                Toast.makeText(ctx, "Okuma metni kopyalandı", Toast.LENGTH_SHORT).show()
                            },
                            onCopyFull = {
                                val full = "KAPAK: ${card.coverText}\n\nMETİN:\n${card.script}\n\nSABİT YORUM: ${card.pinnedComment}"
                                clipboard.setText(AnnotatedString(full))
                                Toast.makeText(ctx, "Tam paket kopyalandı", Toast.LENGTH_SHORT).show()
                            },
                            onBroadcast = { onSendToBroadcast(card) },
                            onToggleFav = { onToggleFavorite(card.id) },
                            onDelete = { onDeleteCard(card.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScriptCardView(
    card: ScriptCard,
    accent: Color,
    onCopyScript: () -> Unit,
    onCopyFull: () -> Unit,
    onBroadcast: () -> Unit,
    onToggleFav: () -> Unit,
    onDelete: () -> Unit
) {
    val sec = card.estimatedSeconds()
    val words = card.wordCount()
    val paceColor = if (sec in 9..16) AccentCyan else AccentGold

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, BorderLine, RoundedCornerShape(14.dp))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(6.dp)).background(accent.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text(card.coverText, color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.clip(RoundedCornerShape(6.dp)).background(paceColor.copy(alpha = 0.15f)).padding(horizontal = 6.dp, vertical = 3.dp)) {
                        Text("$sec sn • $words kel", color = paceColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onToggleFav, modifier = Modifier.size(28.dp)) {
                        Icon(if (card.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, contentDescription = "Favori", tint = if (card.isFavorite) AccentGold else TextSub, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (card.hook.isNotBlank()) Text("0–2 sn Kanca: ${card.hook}", color = AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(text = card.script, color = TextMain, fontSize = 14.sp, lineHeight = 20.sp)
            if (card.loopNote.isNotBlank()) Text("Döngü/Bitiş: ${card.loopNote}", color = TextSub, fontSize = 11.sp)
            if (card.pinnedComment.isNotBlank()) Text("Sabit Yorum: ${card.pinnedComment}", color = AccentCyan, fontSize = 11.sp, fontWeight = FontWeight.Medium)

            Box(Modifier.fillMaxWidth().height(1.dp).background(BorderLine))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onCopyScript,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPink),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.1f).height(36.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Metni Al", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onCopyFull,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Text("Tam Paket", color = TextMain, fontSize = 11.sp)
                }
                IconButton(onClick = onBroadcast, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Send, contentDescription = "Duyuruya Aktar", tint = AccentCyan, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = TextSub, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun BroadcastScreen(
    config: BrainConfig,
    isBusy: Boolean,
    onUpdateConfig: (BrainConfig) -> Unit,
    onGenerateBroadcast: () -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var queueIndex by remember { mutableStateOf(0) }

    val names = remember(config.dmNamesRaw) {
        config.dmNamesRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
    }
    val safeIndex = if (names.isEmpty()) 0 else queueIndex.coerceIn(0, names.lastIndex)
    val currentName = names.getOrNull(safeIndex) ?: "Dostum"
    val previewDm = config.dmTemplate.replace("{isim}", currentName, ignoreCase = true)

    Column(
        Modifier.fillMaxSize().background(BgDark).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Toplu Mesaj & Duyuru Masası", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("1. Yayın Kanalı / Grup Duyurusu", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Button(
                        onClick = onGenerateBroadcast,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(if (isBusy) "Yazıyor..." else "AI ile Üret", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedTextField(
                    value = config.broadcastDraft,
                    onValueChange = { onUpdateConfig(config.copy(broadcastDraft = it)) },
                    colors = studioFieldColors(AccentCyan),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(config.broadcastDraft))
                        Toast.makeText(ctx, "Duyuru metni kopyalandı", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPink),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Duyuruyu Kopyala", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2. Takipçi DM Kuyruğu ({isim})", color = AccentGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = config.dmTemplate,
                    onValueChange = { onUpdateConfig(config.copy(dmTemplate = it)) },
                    label = { Text("Mesaj şablonu") },
                    colors = studioFieldColors(AccentGold),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = config.dmNamesRaw,
                    onValueChange = {
                        queueIndex = 0
                        onUpdateConfig(config.copy(dmNamesRaw = it))
                    },
                    label = { Text("İsimler (her satıra bir isim)") },
                    colors = studioFieldColors(AccentGold),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(BgDark).border(1.dp, BorderLine, RoundedCornerShape(10.dp)).padding(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (names.isEmpty()) "Önizleme" else "Sıradaki: ${safeIndex + 1}/${names.size} ($currentName)", color = AccentCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(previewDm, color = TextMain, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(previewDm))
                            if (names.isNotEmpty()) queueIndex = if (safeIndex + 1 < names.size) safeIndex + 1 else 0
                            Toast.makeText(ctx, "$currentName için kopyalandı", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.6f).height(46.dp)
                    ) {
                        Text("Kopyala & Sıradakine Geç", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(17.dp))
                    }
                    OutlinedButton(onClick = { queueIndex = 0 }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(0.7f).height(46.dp)) {
                        Text("Sıfırla", color = TextMain, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun BrainSettingsScreen(
    config: BrainConfig,
    testStatus: String,
    isTesting: Boolean,
    onUpdateConfig: (BrainConfig) -> Unit,
    onTestConnection: () -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var backupBox by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().background(BgDark).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Gerçek Veri & Yapay Zeka Ayarları", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.Bold)

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().border(1.5.dp, AccentGreen.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gerçek Veri Motorları (Ücretsiz & Kartsız)", color = AccentGreen, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(
                    "TikTok/IG videolarını tek tek canlı çekmek için Apify (console.apify.com), dünyadan canlı trend aramak için Tavily (app.tavily.com) anahtarını yapıştır.",
                    color = TextSub,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                OutlinedTextField(
                    value = config.apifyToken,
                    onValueChange = { onUpdateConfig(config.copy(apifyToken = it)) },
                    label = { Text("Apify API Token (apify_api_...)") },
                    singleLine = true,
                    colors = studioFieldColors(AccentGreen),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = config.tavilyKey,
                    onValueChange = { onUpdateConfig(config.copy(tavilyKey = it)) },
                    label = { Text("Tavily Canlı Arama Anahtarı (tvly-...)") },
                    singleLine = true,
                    colors = studioFieldColors(AccentGreen),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Çoklu Yapay Zeka Kalkanı (Gemini + Groq)", color = AccentPink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = config.geminiKeys,
                    onValueChange = { onUpdateConfig(config.copy(geminiKeys = it)) },
                    label = { Text("Gemini API Anahtarları") },
                    colors = studioFieldColors(AccentPink),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("gemini-2.5-flash", "gemini-flash-latest", "gemini-flash-lite-latest").forEach { m ->
                        val sel = config.geminiModel == m
                        OutlinedButton(
                            onClick = { onUpdateConfig(config.copy(geminiModel = m)) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(m.removePrefix("gemini-"), color = if (sel) AccentCyan else TextSub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                OutlinedTextField(
                    value = config.groqKey,
                    onValueChange = { onUpdateConfig(config.copy(groqKey = it)) },
                    label = { Text("Groq Yedek API Anahtarı (gsk_...)") },
                    singleLine = true,
                    colors = studioFieldColors(AccentPink),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = onTestConnection,
                    enabled = !isTesting,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isTesting) "Tüm motorlar test ediliyor..." else "Tüm Bağlantıları Test Et", color = Color.Black, fontWeight = FontWeight.Bold)
                }
                if (testStatus.isNotBlank()) {
                    Text(testStatus, color = if (testStatus.contains("HAZIR", true)) AccentGreen else AccentPink, fontSize = 12.sp)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Viral DNA Hafızan", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = config.viralDna,
                    onValueChange = { onUpdateConfig(config.copy(viralDna = it)) },
                    label = { Text("Tarzın ve kırmızı çizgilerin") },
                    colors = studioFieldColors(AccentCyan),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Beyin & Arşiv Yedekleme (JSON)", color = AccentGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val json = onExportJson()
                            backupBox = json
                            clipboard.setText(AnnotatedString(json))
                            Toast.makeText(ctx, "Yedek kopyalandı", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = AccentGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Dışa Aktar", color = AccentGold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val ok = onImportJson(backupBox)
                            Toast.makeText(ctx, if (ok) "Yedek yüklendi!" else "Geçersiz JSON", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("İçe Aktar", color = AccentCyan, fontSize = 12.sp)
                    }
                }
                OutlinedTextField(
                    value = backupBox,
                    onValueChange = { backupBox = it },
                    label = { Text("Yedek JSON kodu") },
                    colors = studioFieldColors(AccentGold),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun studioFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = BorderLine,
    focusedTextColor = TextMain,
    unfocusedTextColor = TextMain,
    focusedLabelColor = accent,
    unfocusedLabelColor = TextSub,
    cursorColor = accent
)
