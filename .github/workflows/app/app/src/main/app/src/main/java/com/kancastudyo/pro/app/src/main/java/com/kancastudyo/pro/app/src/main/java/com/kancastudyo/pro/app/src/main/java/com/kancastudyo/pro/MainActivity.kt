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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    var selectedCategory by remember { mutableStateOf(StudioCategory.HAVAS) }
    var config by remember { mutableStateOf(StudioStorage.loadConfig(ctx)) }
    var cards by remember { mutableStateOf(StudioStorage.loadCards(ctx)) }
    var prompterText by remember { mutableStateOf(cards.firstOrNull()?.script.orEmpty()) }

    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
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

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(containerColor = RailBg) {
                val tabs = listOf(
                    Triple(0, "Stüdyo", Icons.Rounded.Movie),
                    Triple(1, "Prompter", Icons.Rounded.Subtitles),
                    Triple(2, "Toplu Mesaj", Icons.Rounded.Campaign),
                    Triple(3, "Beyin", Icons.Rounded.Psychology)
                )
                tabs.forEach { (idx, label, icon) ->
                    NavigationBarItem(
                        selected = currentTab == idx,
                        onClick = { currentTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) },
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
                0 -> StudioWorkspaceScreen(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it; errorMessage = null },
                    cards = cards,
                    isGenerating = isGenerating,
                    errorMessage = errorMessage,
                    onGenerate = { extra ->
                        scope.launch {
                            isGenerating = true
                            errorMessage = null
                            val res = BrainEngine.generateScripts(config, selectedCategory, extra)
                            isGenerating = false
                            res.onSuccess { generated ->
                                updateCards(generated + cards)
                                Toast.makeText(ctx, "${generated.size} yeni kart hazır!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                errorMessage = err.message ?: "Üretim sırasında hata oluştu."
                            }
                        }
                    },
                    onSendToPrompter = { card ->
                        prompterText = card.script
                        currentTab = 1
                    },
                    onToggleFavorite = { id ->
                        updateCards(cards.map { if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it })
                    },
                    onDeleteCard = { id ->
                        updateCards(cards.filterNot { it.id == id })
                    }
                )

                1 -> PrompterScreen(
                    scriptText = prompterText,
                    onScriptChange = { prompterText = it }
                )

                2 -> BroadcastScreen(
                    config = config,
                    latestScript = prompterText,
                    isBusy = isBroadcastBusy,
                    onUpdateConfig = { updateCfg(it) },
                    onGenerateBroadcast = {
                        scope.launch {
                            isBroadcastBusy = true
                            val res = BrainEngine.generateBroadcast(config, prompterText)
                            isBroadcastBusy = false
                            res.onSuccess { text ->
                                updateCfg(config.copy(broadcastDraft = text))
                            }.onFailure { err ->
                                Toast.makeText(ctx, err.message ?: "Duyuru üretilemedi", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )

                3 -> BrainSettingsScreen(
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
                                onSuccess = { "Bağlantı Başarılı: $it" },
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
                        }
                        ok
                    }
                )
            }
        }
    }
}
