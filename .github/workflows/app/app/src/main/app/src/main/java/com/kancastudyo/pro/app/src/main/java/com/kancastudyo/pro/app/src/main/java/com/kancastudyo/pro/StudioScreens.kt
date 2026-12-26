package com.kancastudyo.pro

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val BgDark = Color(0xFF0B0C10)
val SurfaceCard = Color(0xFF151720)
val RailBg = Color(0xFF10121A)
val BorderLine = Color(0xFF252838)
val AccentPink = Color(0xFFFF2E63)
val AccentCyan = Color(0xFF08D9D6)
val AccentGold = Color(0xFFFFC93C)
val AccentGreen = Color(0xFF22C55E)
val TextMain = Color(0xFFF4F5F8)
val TextSub = Color(0xFF98A0B8)

private fun categoryIcon(cat: StudioCategory): ImageVector = when (cat) {
    StudioCategory.HAVAS -> Icons.Rounded.AutoAwesome
    StudioCategory.RITUEL -> Icons.Rounded.WaterDrop
    StudioCategory.ESMA -> Icons.Rounded.MenuBook
    StudioCategory.ASK_BEREKET -> Icons.Rounded.Favorite
    StudioCategory.BURC -> Icons.Rounded.Star
    StudioCategory.GLOBAL -> Icons.Rounded.Public
}

@Composable
fun XrayRadarScreen(
    config: BrainConfig,
    selectedPlatform: String,
    onSelectPlatform: (String) -> Unit,
    currentReport: XrayReport?,
    globalHits: List<GlobalHit>,
    isAnalyzing: Boolean,
    isHunting: Boolean,
    isCloning: Boolean,
    statusError: String?,
    onUpdateConfig: (BrainConfig) -> Unit,
    onRunXray: (List<Uri>, String) -> Unit,
    onHuntGlobal: (String) -> Unit,
    onSaveGlobalHitToStudio: (GlobalHit) -> Unit,
    onCloneLink: (String) -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var xrayNote by remember { mutableStateOf("") }
    var globalQuery by remember { mutableStateOf("") }
    var cloneInput by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris.take(4)
            Toast.makeText(ctx, "${selectedUris.size} ekran görüntüsü seçildi", Toast.LENGTH_SHORT).show()
        }
    }

    val activeHandle = if (selectedPlatform == "TikTok") config.tiktokHandle else config.instagramHandle

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Profil Röntgeni & Global Avcı", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)

        // Platform Seçimi
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("TikTok" to AccentPink, "Instagram" to AccentCyan).forEach { (plat, col) ->
                val active = selectedPlatform == plat
                Button(
                    onClick = { onSelectPlatform(plat) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (active) col else SurfaceCard),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text(
                        plat,
                        color = if (active) (if (plat == "Instagram") Color.Black else Color.White) else TextSub,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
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

        // BÖLÜM 1: Profil & Video Röntgeni (Ekran Görüntüsü Okuyucu)
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, BorderLine, RoundedCornerShape(14.dp))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("1. $selectedPlatform Profil & İstatistik Röntgeni", color = AccentPink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "Profilinin, videolarının veya beğeni/izlenme istatistiklerinin 1–4 ekran görüntüsünü seç. Hesabını riske atmadan hepsini okuyup tutan formülü Viral DNA'na işler.",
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
                    label = { Text("$selectedPlatform @kullanıcıadın") },
                    singleLine = true,
                    colors = studioFieldColors(AccentPink),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (selectedUris.isEmpty()) "Ekran Görüntüsü Seç (1–4)" else "${selectedUris.size} Görsel Seçildi",
                            color = AccentCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (selectedUris.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { selectedUris = emptyList() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("Temizle", color = TextSub, fontSize = 11.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = xrayNote,
                    onValueChange = { xrayNote = it },
                    label = { Text("İsteğe bağlı soru (örn: son videolarım neden düştü?)") },
                    singleLine = true,
                    colors = studioFieldColors(AccentPink),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onRunXray(selectedUris, xrayNote) },
                    enabled = !isAnalyzing,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPink),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Profil & Videolar İnceleniyor...", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.BarChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Profili & Videoları Röntgenle", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (currentReport != null && currentReport.summary.isNotBlank()) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(BorderLine))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BgDark)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("$selectedPlatform Röntgen Raporu (DNA Güncellendi)", color = AccentCyan, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        Text(currentReport.summary, color = TextMain, fontSize = 12.sp, lineHeight = 18.sp)
                        if (currentReport.whatWorked.isNotBlank()) {
                            Text("Tutan Formül: ${currentReport.whatWorked}", color = AccentGreen, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                        if (currentReport.whatFailed.isNotBlank()) {
                            Text("Düşüş Sebebi: ${currentReport.whatFailed}", color = AccentPink, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                        if (currentReport.nextAction.isNotBlank()) {
                            Text("Hemen Bunu Çek: ${currentReport.nextAction}", color = AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp)
                        }
                    }
                }
            }
        }

        // BÖLÜM 2: Canlı Global Viral Avcısı ("Bunu Çek" Motoru)
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, BorderLine, RoundedCornerShape(14.dp))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("2. Dünyadan Benzer Viral Avcısı (${globalHits.size})", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "Senin profil röntgenine ve tarzına göre dünyada şu an milyonlarca izlenen benzer kurguları canlı web'den bulup 10–15 sn Türkçe karta çevirir.",
                    color = TextSub,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

                OutlinedTextField(
                    value = globalQuery,
                    onValueChange = { globalQuery = it },
                    label = { Text("Konu odağı (boşsa kendi profil tarzında arar)") },
                    singleLine = true,
                    colors = studioFieldColors(AccentCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onHuntGlobal(globalQuery) },
                    enabled = !isHunting,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    if (isHunting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                        Spacer(Modifier.width(8.dp))
                        Text("Dünyada Tutanlar Taranıyor...", color = Color.Black, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.TravelExplore, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dünyadan Benzer Viral Bul & Uyarla", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                globalHits.forEach { hit ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgDark)
                            .border(1.dp, BorderLine, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(hit.coverText, color = AccentGreen, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            Text("${hit.estimatedSeconds()} sn • ${hit.wordCount()} kel", color = AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("Global Konsept: ${hit.sourceConcept}", color = AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        if (hit.whyViral.isNotBlank()) {
                            Text(hit.whyViral, color = TextSub, fontSize = 11.sp, lineHeight = 16.sp)
                        }
                        Text(hit.script, color = TextMain, fontSize = 13.sp, lineHeight = 19.sp)
                        if (hit.pinnedComment.isNotBlank()) {
                            Text("Sabit Yorum: ${hit.pinnedComment}", color = AccentCyan, fontSize = 11.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSaveGlobalHitToStudio(hit) },
                                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(34.dp)
                            ) {
                                Text("Stüdyoya Kaydet", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(hit.script))
                                    Toast.makeText(ctx, "Çekim metni kopyalandı", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(34.dp)
                            ) {
                                Text("Metni Kopyala", color = TextMain, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // BÖLÜM 3: Tek Linkle Klonla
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
                    onClick = {
                        if (cloneInput.isNotBlank()) onCloneLink(cloneInput)
                    },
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
        // Sol Sabit Kenar Komuta Şeridi
        Column(
            modifier = Modifier
                .width(74.dp)
                .fillMaxHeight()
                .background(RailBg)
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "KANCA",
                color = AccentCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(BorderLine))

            StudioCategory.values().forEach { cat ->
                val active = !onlyFavorites && selectedCategory == cat
                val accent = Color(cat.accentHex)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) accent.copy(alpha = 0.18f) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (active) accent else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            onlyFavorites = false
                            onSelectCategory(cat)
                        }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = categoryIcon(cat),
                        contentDescription = cat.shortLabel,
                        tint = if (active) accent else TextSub,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = cat.shortLabel,
                        color = if (active) TextMain else TextSub,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (onlyFavorites) AccentGold.copy(alpha = 0.18f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (onlyFavorites) AccentGold else Color.Transparent,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onlyFavorites = !onlyFavorites }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.Bookmark,
                    contentDescription = "Favoriler",
                    tint = if (onlyFavorites) AccentGold else TextSub,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Arşiv",
                    color = if (onlyFavorites) AccentGold else TextSub,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(Modifier.fillMaxHeight().width(1.dp).background(BorderLine))

        // Sağ Ana Üretim Masası
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val accent = if (onlyFavorites) AccentGold else Color(selectedCategory.accentHex)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (onlyFavorites) "Favori Kanca Arşivi" else selectedCategory.fullTitle,
                        color = TextMain,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "10–15 sn • 25–42 kelime • Loop hazır",
                        color = TextSub,
                        fontSize = 11.sp
                    )
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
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
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.Black
                        )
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentPink.copy(alpha = 0.14f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (onlyFavorites) "Henüz favori kartın yok. Beğendiğin kartları yer imi ikonuna basarak buraya sabitle."
                                else "Bu kategoride kart yok. Yukarıdan hemen 5 yeni kart üret.",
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
                                Toast.makeText(ctx, "Kapak + metin + sabit yorum kopyalandı", Toast.LENGTH_SHORT).show()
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
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderLine, RoundedCornerShape(14.dp))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(card.coverText, color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(paceColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text("$sec sn • $words kel", color = paceColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onToggleFav, modifier = Modifier.size(28.dp)) {
                        Icon(
                            if (card.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Favori",
                            tint = if (card.isFavorite) AccentGold else TextSub,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (card.hook.isNotBlank()) {
                Text(
                    "0–2 sn Kanca: ${card.hook}",
                    color = AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = card.script,
                color = TextMain,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            if (card.loopNote.isNotBlank()) {
                Text("Döngü/Bitiş: ${card.loopNote}", color = TextSub, fontSize = 11.sp)
            }
            if (card.pinnedComment.isNotBlank()) {
                Text("Sabit Yorum: ${card.pinnedComment}", color = AccentCyan, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }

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
        Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Toplu Mesaj & Duyuru Masası", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(
            "Bot/ban riski olmadan takipçilerine yayın kanalı duyurusu ve kişiye özel tek tık kopyala-gönder DM kuyruğu.",
            color = TextSub,
            fontSize = 12.sp
        )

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
                    Text("Duyuruyu Kopyala (IG Kanal / Telegram / WP)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2. Takipçi DM Kuyruğu ({isim} ile Kişisel)", color = AccentGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = config.dmTemplate,
                    onValueChange = { onUpdateConfig(config.copy(dmTemplate = it)) },
                    label = { Text("Mesaj şablonu ({isim} otomatik değişir)") },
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
                    label = { Text("Takipçi isimleri (her satıra bir isim)") },
                    placeholder = { Text("Ayşe\nMehmet\nZeynep", color = TextSub) },
                    colors = studioFieldColors(AccentGold),
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgDark)
                        .border(1.dp, BorderLine, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (names.isEmpty()) "Örnek Önizleme" else "Sıradaki Kişi: ${safeIndex + 1} / ${names.size} ($currentName)",
                            color = AccentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(previewDm, color = TextMain, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(previewDm))
                            if (names.isNotEmpty()) {
                                queueIndex = if (safeIndex + 1 < names.size) safeIndex + 1 else 0
                            }
                            Toast.makeText(ctx, "$currentName için kopyalandı, sıradaki hazır!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.6f).height(46.dp)
                    ) {
                        Text("Kopyala & Sıradakine Geç", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(17.dp))
                    }
                    OutlinedButton(
                        onClick = { queueIndex = 0 },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.7f).height(46.dp)
                    ) {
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
        Modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Kişisel Yapay Zeka & Beyin Ayarları", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stüdyo Profili", color = AccentGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Kişisel Stüdyo", "Ticari / Müşteri Modu").forEach { mode ->
                        val active = config.brandMode == mode
                        Button(
                            onClick = { onUpdateConfig(config.copy(brandMode = mode)) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (active) AccentCyan else BgDark),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(mode, color = if (active) Color.Black else TextSub, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Viral DNA Hafızan (Röntgen Otomatik Günceller)", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                OutlinedTextField(
                    value = config.viralDna,
                    onValueChange = { onUpdateConfig(config.copy(viralDna = it)) },
                    label = { Text("En çok tutan videoların, tarzın ve kırmızı çizgilerin") },
                    colors = studioFieldColors(AccentCyan),
                    minLines = 4,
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
                    label = { Text("Gemini API Anahtarları (virgül veya alt satırla birden fazla)") },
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
                            Text(
                                m.removePrefix("gemini-"),
                                color = if (sel) AccentCyan else TextSub,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = config.groqKey,
                    onValueChange = { onUpdateConfig(config.copy(groqKey = it)) },
                    label = { Text("Groq Yedek API Anahtarı (opsiyonel)") },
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
                    Text(if (isTesting) "Bağlantı test ediliyor..." else "Bağlantıyı Test Et", color = Color.Black, fontWeight = FontWeight.Bold)
                }
                if (testStatus.isNotBlank()) {
                    Text(testStatus, color = if (testStatus.contains("HAZIR", true)) AccentCyan else AccentPink, fontSize = 12.sp)
                }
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
                            Toast.makeText(ctx, "Tüm beyin ve arşiv kopyalandı", Toast.LENGTH_SHORT).show()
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
                            Toast.makeText(ctx, if (ok) "Yedek geri yüklendi!" else "Geçersiz JSON yedeği", Toast.LENGTH_SHORT).show()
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
                    label = { Text("Yedek kodunu buraya yapıştırıp İçe Aktar'a bas") },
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
