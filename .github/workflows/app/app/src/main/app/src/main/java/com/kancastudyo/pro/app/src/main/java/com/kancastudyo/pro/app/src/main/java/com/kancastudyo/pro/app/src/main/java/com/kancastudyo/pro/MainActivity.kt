package com.kancastudyo.pro

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = AndroidColor.parseColor("#0B0C10")
        window.navigationBarColor = AndroidColor.parseColor("#10121A")
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AccentPink,
                    secondary = AccentCyan,
                    background = BgDark,
                    surface = SurfaceCard,
                    onPrimary = Color.White,
                    onSecondary = Color.Black,
                    onBackground = TextMain,
                    onSurface = TextMain
                )
            ) {
                KancaStudyoApp()
            }
        }
    }
}

@Composable
private fun KancaStudyoApp() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(0) }
    var selectedPlatform by remember { mutableStateOf("TikTok") }
    var selectedScope by remember { mutableStateOf(TwinScope.ALL) }
    var selectedCategory by remember { mutableStateOf(StudioCategory.HAVAS) }

    var config by remember { mutableStateOf(StudioStorage.loadConfig(ctx)) }
    var cards by remember { mutableStateOf(StudioStorage.loadCards(ctx)) }
    var tiktokXray by remember { mutableStateOf(StudioStorage.loadXray(ctx, "TikTok")) }
    var instagramXray by remember { mutableStateOf(StudioStorage.loadXray(ctx, "Instagram")) }
    var globalHits by remember { mutableStateOf(StudioStorage.loadGlobalHits(ctx)) }
    var chatMessages by remember { mutableStateOf(StudioStorage.loadChatHistory(ctx)) }
    var refBroadcastScript by remember { mutableStateOf(cards.firstOrNull()?.script.orEmpty()) }

    var isAnalyzing by remember { mutableStateOf(false) }
    var isHunting by remember { mutableStateOf(false) }
    var isCloning by remember { mutableStateOf(false) }
    var xrayError by remember { mutableStateOf<String?>(null) }

    var isGenerating by remember { mutableStateOf(false) }
    var studioError by remember { mutableStateOf<String?>(null) }

    var isChatBusy by remember { mutableStateOf(false) }
    var chatError by remember { mutableStateOf<String?>(null) }

    var isBroadcastBusy by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf("") }

    fun updateCfg(newCfg: BrainConfig) {
        config = newCfg
        StudioStorage.saveConfig(ctx, newCfg)
    }

    fun updateCards(newCards: List<ScriptCard>) {
        cards = newCards
        StudioStorage.saveCards(ctx, newCards)
    }

    fun updateChat(newMessages: List<ChatMessage>) {
        chatMessages = newMessages
        StudioStorage.saveChatHistory(ctx, newMessages)
    }

    val activeReport = if (selectedPlatform == "TikTok") tiktokXray else instagramXray

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(containerColor = RailBg) {
                val tabs = listOf(
                    Triple(0, "Röntgen", Icons.Rounded.BarChart),
                    Triple(1, "Stüdyo", Icons.Rounded.Movie),
                    Triple(2, "Yönetici", Icons.Rounded.Chat),
                    Triple(3, "Mesaj", Icons.Rounded.Campaign),
                    Triple(4, "Beyin", Icons.Rounded.Psychology)
                )
                tabs.forEach { (idx, label, icon) ->
                    NavigationBarItem(
                        selected = currentTab == idx,
                        onClick = { currentTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentCyan,
                            selectedTextColor = AccentCyan,
                            unselectedIconColor = TextSub,
                            unselectedTextColor = TextSub,
                            indicatorColor = AccentCyan.copy(alpha = 0.14f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentTab) {
                0 -> XrayRadarScreen(
                    config = config,
                    selectedPlatform = selectedPlatform,
                    onSelectPlatform = { selectedPlatform = it; xrayError = null },
                    selectedScope = selectedScope,
                    onSelectScope = { selectedScope = it },
                    currentReport = activeReport,
                    globalHits = globalHits,
                    isAnalyzing = isAnalyzing,
                    isHunting = isHunting,
                    isCloning = isCloning,
                    statusError = xrayError,
                    onUpdateConfig = { updateCfg(it) },
                    onRunXray = { uris, note ->
                        scope.launch {
                            isAnalyzing = true
                            xrayError = null
                            val handle = if (selectedPlatform == "TikTok") config.tiktokHandle else config.instagramHandle
                            val res = BrainEngine.analyzeProfileRealOrVisual(ctx, config, selectedPlatform, handle, uris, note)
                            isAnalyzing = false
                            res.onSuccess { rep ->
                                StudioStorage.saveXray(ctx, rep)
                                if (selectedPlatform == "TikTok") tiktokXray = rep else instagramXray = rep
                                if (rep.dnaPatch.isNotBlank()) {
                                    updateCfg(config.copy(viralDna = rep.dnaPatch))
                                }
                                Toast.makeText(ctx, "$selectedPlatform gerçek verileri hazır!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                xrayError = err.message ?: "Röntgen çıkarılamadı."
                            }
                        }
                    },
                    onSaveCalculatedReport = { rep ->
                        StudioStorage.saveXray(ctx, rep)
                        if (selectedPlatform == "TikTok") tiktokXray = rep else instagramXray = rep
                    },
                    onHuntGlobal = { q, scopeChoice, seedVid ->
                        scope.launch {
                            isHunting = true
                            xrayError = null
                            val res = BrainEngine.huntViralTwins(
                                config = config,
                                platform = selectedPlatform,
                                scope = scopeChoice,
                                customQuery = q,
                                myReport = activeReport,
                                seedVideo = seedVid
                            )
                            isHunting = false
                            res.onSuccess { hits ->
                                globalHits = hits
                                StudioStorage.saveGlobalHits(ctx, hits)
                                Toast.makeText(ctx, "${hits.size} benzer viral ikiz hazır!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                xrayError = err.message ?: "Viral ikiz taraması başarısız."
                            }
                        }
                    },
                    onSaveGlobalHitToStudio = { hit, chosenScript ->
                        updateCards(listOf(hit.toScriptCard(chosenScript)) + cards)
                        selectedCategory = StudioCategory.GLOBAL
                        Toast.makeText(ctx, "Seçili metin Stüdyo → Global bölümüne kaydedildi!", Toast.LENGTH_SHORT).show()
                    },
                    onCloneLink = { input ->
                        scope.launch {
                            isCloning = true
                            xrayError = null
                            val res = BrainEngine.cloneFromLink(config, input)
                            isCloning = false
                            res.onSuccess { card ->
                                updateCards(listOf(card) + cards)
                                selectedCategory = StudioCategory.GLOBAL
                                currentTab = 1
                                Toast.makeText(ctx, "Kanca söküldü ve Stüdyo'ya eklendi!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                xrayError = err.message ?: "Link klonlanamadı."
                            }
                        }
                    }
                )

                1 -> StudioWorkspaceScreen(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it; studioError = null },
                    cards = cards,
                    isGenerating = isGenerating,
                    errorMessage = studioError,
                    onGenerate = { extra ->
                        scope.launch {
                            isGenerating = true
                            studioError = null
                            val res = BrainEngine.generateScripts(config, selectedCategory, extra)
                            isGenerating = false
                            res.onSuccess { generated ->
                                updateCards(generated + cards)
                                Toast.makeText(ctx, "${generated.size} yeni kart hazır!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                studioError = err.message ?: "Üretim sırasında hata oluştu."
                            }
                        }
                    },
                    onSendToBroadcast = { card ->
                        refBroadcastScript = card.script
                        currentTab = 3
                        Toast.makeText(ctx, "Video metni duyuru masasına aktarıldı", Toast.LENGTH_SHORT).show()
                    },
                    onToggleFavorite = { id ->
                        updateCards(cards.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it })
                    },
                    onDeleteCard = { id ->
                        updateCards(cards.filterNot { it.id == id })
                    }
                )

                2 -> ManagerChatScreen(
                    messages = chatMessages,
                    isBusy = isChatBusy,
                    errorMessage = chatError,
                    onSend = { text, uri, label ->
                        val userMsg = ChatMessage(
                            id = "u_${System.currentTimeMillis()}",
                            isUser = true,
                            text = text.ifBlank { "Eklediğim medyayı incele, neresi eksik ve tutar mı?" },
                            attachmentLabel = label
                        )
                        val updatedHistory = chatMessages + userMsg
                        updateChat(updatedHistory)
                        scope.launch {
                            isChatBusy = true
                            chatError = null
                            val res = BrainEngine.chatWithManager(
                                ctx = ctx,
                                config = config,
                                tiktokReport = tiktokXray,
                                instaReport = instagramXray,
                                history = chatMessages,
                                userMessage = text,
                                mediaUri = uri
                            )
                            isChatBusy = false
                            res.onSuccess { reply ->
                                val aiMsg = ChatMessage(
                                    id = "a_${System.currentTimeMillis()}",
                                    isUser = false,
                                    text = reply
                                )
                                updateChat(chatMessages + aiMsg)
                            }.onFailure { err ->
                                chatError = err.message ?: "Yanıt alınamadı."
                            }
                        }
                    },
                    onClearChat = {
                        updateChat(emptyList())
                        chatError = null
                        Toast.makeText(ctx, "Sohbet temizlendi", Toast.LENGTH_SHORT).show()
                    }
                )

                3 -> BroadcastScreen(
                    config = config,
                    isBusy = isBroadcastBusy,
                    onUpdateConfig = { updateCfg(it) },
                    onGenerateBroadcast = {
                        scope.launch {
                            isBroadcastBusy = true
                            val res = BrainEngine.generateBroadcast(config, refBroadcastScript)
                            isBroadcastBusy = false
                            res.onSuccess { text ->
                                updateCfg(config.copy(broadcastDraft = text))
                            }.onFailure { err ->
                                Toast.makeText(ctx, err.message ?: "Duyuru üretilemedi", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )

                4 -> BrainSettingsScreen(
                    config = config,
                    testStatus = testStatus,
                    isTesting = isTesting,
                    onUpdateConfig = { updateCfg(it) },
                    onTestConnection = {
                        scope.launch {
                            isTesting = true
                            testStatus = ""
                            val res = BrainEngine.testConnection(config)
                            isTesting = false
                            testStatus = res.fold(
                                onSuccess = { it },
                                onFailure = { "Hata: ${it.message}" }
                            )
                        }
                    },
                    onExportJson = { StudioStorage.exportAllJson(ctx) },
                    onImportJson = { raw ->
                        val ok = StudioStorage.importAllJson(ctx, raw)
                        if (ok) {
                            config = StudioStorage.loadConfig(ctx)
                            cards = StudioStorage.loadCards(ctx)
                            globalHits = StudioStorage.loadGlobalHits(ctx)
                            chatMessages = StudioStorage.loadChatHistory(ctx)
                        }
                        ok
                    }
                )
            }
        }
    }
}
