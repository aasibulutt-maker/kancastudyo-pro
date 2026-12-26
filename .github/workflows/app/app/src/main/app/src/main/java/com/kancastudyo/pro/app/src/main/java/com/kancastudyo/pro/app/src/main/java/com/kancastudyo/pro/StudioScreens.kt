package com.kancastudyo.pro

import android.widget.Toast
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val BgDark = Color(0xFF0B0C10)
val SurfaceCard = Color(0xFF151720)
val RailBg = Color(0xFF10121A)
val BorderLine = Color(0xFF252838)
val AccentPink = Color(0xFFFF2E63)
val AccentCyan = Color(0xFF08D9D6)
val AccentGold = Color(0xFFFFC93C)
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
fun StudioWorkspaceScreen(
    selectedCategory: StudioCategory,
    onSelectCategory: (StudioCategory) -> Unit,
    cards: List<ScriptCard>,
    isGenerating: Boolean,
    errorMessage: String?,
    onGenerate: (String) -> Unit,
    onSendToPrompter: (ScriptCard) -> Unit,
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
                            onPrompter = { onSendToPrompter(card) },
                            onCopy = {
                                val full = "KAPAK: ${card.coverText}\n\nMETİN:\n${card.script}\n\nSABİT YORUM: ${card.pinnedComment}"
                                clipboard.setText(AnnotatedString(full))
                                Toast.makeText(ctx, "Metin ve sabit yorum kopyalandı", Toast.LENGTH_SHORT).show()
                            },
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
    onPrompter: () -> Unit,
    onCopy: () -> Unit,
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

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onPrompter,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPink),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Prompter", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(36.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TextMain, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Kopyala", color = TextMain, fontSize = 12.sp)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = TextSub, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun PrompterScreen(
    scriptText: String,
    onScriptChange: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    var isPlaying by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf(2.4f) }
    var fontSizeSp by remember { mutableStateOf(28f) }
    var mirrored by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying, speed) {
        while (isPlaying) {
            val next = scrollState.value + speed.toInt().coerceAtLeast(1)
            if (next >= scrollState.maxValue && scrollState.maxValue > 0) {
                isPlaying = false
            } else {
                scrollState.scrollTo(next)
            }
            delay(35)
        }
    }

    Column(Modifier.fillMaxSize().background(Color.Black).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Stüdyo Teleprompter", color = AccentCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { mirrored = !mirrored },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Rounded.Flip, contentDescription = null, tint = if (mirrored) AccentGold else TextMain, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ayna", color = if (mirrored) AccentGold else TextMain, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { editMode = !editMode; isPlaying = false },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(if (editMode) "Okuma" else "Düzenle", color = AccentCyan, fontSize = 11.sp)
                }
            }
        }

        if (editMode) {
            OutlinedTextField(
                value = scriptText,
                onValueChange = onScriptChange,
                label = { Text("Okunacak metni düzenle") },
                colors = studioFieldColors(AccentCyan),
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        } else {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF07080C))
                    .border(1.dp, BorderLine, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .graphicsLayer { scaleX = if (mirrored) -1f else 1f }
                ) {
                    Spacer(Modifier.height(40.dp))
                    Text(
                        text = scriptText.ifBlank { "Stüdyo sekmesinden herhangi bir kartta 'Prompter' butonuna bas veya sağ üstten metin ekle." },
                        color = Color.White,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.42f).sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(220.dp))
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Hız", color = TextSub, fontSize = 12.sp, modifier = Modifier.width(44.dp))
                    Slider(value = speed, onValueChange = { speed = it }, valueRange = 1f..8f, modifier = Modifier.weight(1f))
                    Text("${speed.toInt()}x", color = AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Punto", color = TextSub, fontSize = 12.sp, modifier = Modifier.width(44.dp))
                    Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 18f..46f, modifier = Modifier.weight(1f))
                    Text("${fontSizeSp.toInt()}", color = AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { isPlaying = !isPlaying },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isPlaying) AccentGold else AccentPink),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.4f).height(44.dp)
                    ) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = if (isPlaying) Color.Black else Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPlaying) "Duraklat" else "Başlat", color = if (isPlaying) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { isPlaying = false; /* reset via key scroll */ },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        val scope = rememberCoroutineScope()
                        Row(
                            Modifier.clickable {
                                isPlaying = false
                                scope.launch { scrollState.scrollTo(0) }
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TextMain, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Başa Sar", color = TextMain, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BroadcastScreen(
    config: BrainConfig,
    latestScript: String,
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

        // Bölüm 1: Yayın Kanalı & Hikaye Duyurusu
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

        // Bölüm 2: Kişiselleştirilmiş DM Kuyruğu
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

        // Mod Seçimi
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

        // Viral DNA Hafızası
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceCard), shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Viral DNA Hafızan (Yapay Zeka Bunu Baz Alır)", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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

        // API Motorları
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

        // Yedekleme & Geri Yükleme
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
