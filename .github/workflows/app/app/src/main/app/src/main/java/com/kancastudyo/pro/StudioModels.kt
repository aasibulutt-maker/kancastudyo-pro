package com.kancastudyo.pro

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class TwinScope(val id: String, val label: String) {
    ALL("all", "Tümü"),
    TURKEY("tr", "Türkiye"),
    GLOBAL("global", "Global")
}

enum class StudioCategory(
    val id: String,
    val shortLabel: String,
    val fullTitle: String,
    val accentHex: Long,
    val promptHint: String
) {
    HAVAS(
        id = "havas",
        shortLabel = "Havas",
        fullTitle = "Havas & Gizli Şifreler",
        accentHex = 0xFF9D4EDD,
        promptHint = "İsim harfleri, sayı titreşimleri, 3-6-9, 1-4-7, 2-5-8 gibi gizli kalıplar ve şaşırtıcı farkındalık şifreleri."
    ),
    RITUEL(
        id = "rituel",
        shortLabel = "Ritüel",
        fullTitle = "Ritüeller & Su Enerjisi",
        accentHex = 0xFF08D9D6,
        promptHint = "Su aynası, pencere kenarında tuzlu su, yastık altı kağıt, üç kibrit nazar testi gibi özgün ve şaşırtıcı enerji çalışmaları."
    ),
    ESMA(
        id = "esma",
        shortLabel = "Esma",
        fullTitle = "Esmalar & Dualar",
        accentHex = 0xFFFFC93C,
        promptHint = "Rızık, ferahlık, sabır ve ağırlık/nazar çözme odaklı kısa esma ve dua pratikleri (Ya Fettah, Ya Latif, Ya Rezzak gibi)."
    ),
    ASK_BEREKET(
        id = "ask_bereket",
        shortLabel = "Aşk",
        fullTitle = "Zenginlik & Aşk Kalıpları",
        accentHex = 0xFFFF2E63,
        promptHint = "Soğuklukta geri çekilme, üç gün sessizlik, değerini koruma, tek taraflı emeği durdurma ve bereket kilidini açan net tespitler."
    ),
    BURC(
        id = "burc",
        shortLabel = "Burç",
        fullTitle = "Burçlar & Elementler",
        accentHex = 0xFF38BDF8,
        promptHint = "Ateş-Hava ve Su-Toprak gruplarına göre keskin, doğrudan içine dokunan karakter ve dönem tespitleri."
    ),
    GLOBAL(
        id = "global",
        shortLabel = "Global",
        fullTitle = "Viral İkiz & Global",
        accentHex = 0xFF22C55E,
        promptHint = "Türkiye ve dünyada milyonlarca izlenen benzer konseptleri kullanıcının viral DNA'sına birebir uyarla."
    );

    companion object {
        fun byId(id: String): StudioCategory = values().firstOrNull { it.id == id } ?: HAVAS
    }
}

data class ScriptCard(
    val id: String,
    val categoryId: String,
    val hook: String,
    val coverText: String,
    val script: String,
    val loopNote: String,
    val pinnedComment: String,
    val isFavorite: Boolean = false
) {
    fun wordCount(): Int = script.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    fun estimatedSeconds(): Int = ((wordCount() / 2.65) + 0.5).toInt().coerceIn(5, 30)
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val attachmentLabel: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class ScrapedVideo(
    val title: String,
    val url: String,
    val views: Long,
    val likes: Long,
    val comments: Long,
    val shares: Long,
    val saves: Long,
    val durationSec: Int,
    val engagementRate: Double,
    val postedAt: String = "",
    val author: String = "",
    val region: String = ""
)

data class XrayReport(
    val platform: String = "TikTok",
    val handle: String = "",
    val summary: String = "",
    val whatWorked: String = "",
    val whatFailed: String = "",
    val dnaPatch: String = "",
    val nextAction: String = "",
    val followers: Long = 0L,
    val avgViews: Long = 0L,
    val medianViews: Long = 0L,
    val avgLikes: Long = 0L,
    val avgComments: Long = 0L,
    val avgSaves: Long = 0L,
    val likeRate: Double = 0.0,
    val commentRate: Double = 0.0,
    val saveRate: Double = 0.0,
    val shareRate: Double = 0.0,
    val bestDurationNote: String = "",
    val engagementRate: Double = 0.0,
    val viewToFollowerRatio: Double = 0.0,
    val viralScore: Int = 0,
    val hookScore: Int = 0,
    val retentionScore: Int = 0,
    val growthScore: Int = 0,
    val verdictLabel: String = "HAZIR",
    val isRealData: Boolean = false,
    val videos: List<ScrapedVideo> = emptyList(),
    val updatedAt: Long = 0L
)

data class CalculatedMetrics(
    val engagementRate: Double,
    val viewToFollowerRatio: Double,
    val viralScore: Int,
    val hookScore: Int,
    val retentionScore: Int,
    val growthScore: Int,
    val verdictLabel: String
)

object MetricsCalculator {
    fun median(values: List<Long>): Long {
        if (values.isEmpty()) return 0L
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2L
    }

    fun bestDurationAnalysis(videos: List<ScrapedVideo>): String {
        val valid = videos.filter { it.durationSec > 0 && it.views > 0 }
        if (valid.size < 2) return ""
        val buckets = linkedMapOf(
            "0–10 sn" to valid.filter { it.durationSec <= 10 },
            "11–15 sn" to valid.filter { it.durationSec in 11..15 },
            "16–25 sn" to valid.filter { it.durationSec in 16..25 },
            "25+ sn" to valid.filter { it.durationSec > 25 }
        ).filterValues { it.isNotEmpty() }
        if (buckets.isEmpty()) return ""
        val ranked = buckets.entries
            .map { (label, list) -> Triple(label, list.sumOf { it.views } / list.size, list.size) }
            .sortedByDescending { it.second }
        val top = ranked.first()
        val detail = ranked.joinToString(" | ") { "${it.first}: ${formatCompact(it.second)} (${it.third} vid)" }
        return "Kazanan süre: ${top.first} (ort. ${formatCompact(top.second)}) • $detail"
    }

    fun videoEngagement(
        platform: String,
        followers: Long,
        views: Long,
        likes: Long,
        comments: Long,
        shares: Long,
        saves: Long
    ): Double {
        val isInsta = platform.equals("Instagram", ignoreCase = true)
        val weighted = if (isInsta) {
            likes + (comments * 2.5) + ((shares + saves) * 3.5)
        } else {
            likes + (comments * 2.0) + ((shares + saves) * 3.0)
        }
        return when {
            views > 0 -> ((weighted / views.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            followers > 0 -> ((weighted / followers.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            else -> 0.0
        }
    }

    fun compute(
        platform: String,
        followers: Long,
        avgViews: Long,
        avgLikes: Long,
        avgComments: Long,
        avgSaves: Long,
        aiHook: Int = 0,
        aiRetention: Int = 0,
        aiGrowth: Int = 0
    ): CalculatedMetrics {
        if (avgViews <= 0L && avgLikes <= 0L && aiHook <= 0 && aiRetention <= 0 && aiGrowth <= 0) {
            return CalculatedMetrics(
                engagementRate = 0.0,
                viewToFollowerRatio = 0.0,
                viralScore = 0,
                hookScore = 0,
                retentionScore = 0,
                growthScore = 0,
                verdictLabel = "VERİ YOK / 0 İZLENME"
            )
        }

        val safeViews = avgViews.coerceAtLeast(1L).toDouble()
        val safeFollowers = followers.coerceAtLeast(1L).toDouble()
        val isInsta = platform.equals("Instagram", ignoreCase = true)

        val weightedActions = if (isInsta) {
            avgLikes + (avgComments * 2.5) + (avgSaves * 3.5)
        } else {
            avgLikes + (avgComments * 2.0) + (avgSaves * 3.0)
        }

        val er = if (avgViews > 0) {
            ((weightedActions / safeViews) * 100.0).coerceIn(0.0, 100.0)
        } else if (followers > 0 && avgLikes > 0) {
            ((weightedActions / safeFollowers) * 100.0).coerceIn(0.0, 100.0)
        } else 0.0

        val vfr = if (followers > 0 && avgViews > 0) (avgViews.toDouble() / safeFollowers) else 0.0

        val erPoints = if (isInsta) (er / 10.0 * 40.0).coerceIn(0.0, 40.0) else (er / 12.0 * 40.0).coerceIn(0.0, 40.0)
        val vfrPoints = if (isInsta) (vfr / 2.5 * 35.0).coerceIn(0.0, 35.0) else (vfr / 4.0 * 35.0).coerceIn(0.0, 35.0)
        val saveRate = if (avgViews > 0) (avgSaves.toDouble() / safeViews * 100.0) else 0.0
        val savePoints = (saveRate / 3.0 * 25.0).coerceIn(0.0, 25.0)

        val rawViral = (erPoints + vfrPoints + savePoints).toInt().coerceIn(0, 100)
        val hook = if (aiHook in 1..100) aiHook else (vfrPoints / 35.0 * 100.0).toInt().coerceIn(0, 100)
        val retention = if (aiRetention in 1..100) aiRetention else ((erPoints + savePoints) / 65.0 * 100.0).toInt().coerceIn(0, 100)
        val growth = if (aiGrowth in 1..100) aiGrowth else rawViral.coerceIn(0, 100)
        val finalViral = if (avgViews == 0L && avgLikes == 0L && (aiHook > 0 || aiRetention > 0)) {
            ((hook + retention + growth) / 3).coerceIn(0, 100)
        } else {
            rawViral
        }

        val verdict = when {
            finalViral >= 80 -> "KEŞFET PATLAMASI"
            finalViral >= 60 -> "GÜÇLÜ AKIŞ"
            finalViral >= 40 -> "GELİŞİM ALANI"
            finalViral > 0 -> "KANCA REVİZYONU ŞART"
            else -> "VERİ YOK / 0 İZLENME"
        }

        return CalculatedMetrics(
            engagementRate = er,
            viewToFollowerRatio = vfr,
            viralScore = finalViral,
            hookScore = hook,
            retentionScore = retention,
            growthScore = growth,
            verdictLabel = verdict
        )
    }

    fun formatCompact(n: Long): String = when {
        n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
        n >= 1_000 -> String.format(Locale.US, "%.1fK", n / 1_000.0)
        else -> n.toString()
    }
}

data class GlobalHit(
    val id: String,
    val matchedMyVideo: String = "",
    val regionTag: String = "GLOBAL",
    val sourceConcept: String,
    val whyViral: String,
    val coverText: String,
    val hook: String,
    val script: String,
    val scriptMystery: String = "",
    val scriptSave: String = "",
    val loopNote: String,
    val pinnedComment: String,
    val sourceUrl: String = "",
    val realViews: Long = 0L,
    val realLikes: Long = 0L,
    val isRealData: Boolean = false
) {
    fun wordCountFor(txt: String = script): Int = txt.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    fun estimatedSecondsFor(txt: String = script): Int = ((wordCountFor(txt) / 2.65) + 0.5).toInt().coerceIn(5, 30)

    fun toScriptCard(chosenScript: String = script): ScriptCard = ScriptCard(
        id = "gl_${System.currentTimeMillis()}_${id.takeLast(4)}",
        categoryId = StudioCategory.GLOBAL.id,
        hook = hook,
        coverText = coverText,
        script = chosenScript.ifBlank { script },
        loopNote = loopNote,
        pinnedComment = pinnedComment
    )
}

data class BrainConfig(
    val geminiKeys: String = "",
    val geminiModel: String = "gemini-flash-lite-latest",
    val groqKey: String = "",
    val apifyToken: String = "",
    val tavilyKey: String = "",
    val tiktokHandle: String = "",
    val instagramHandle: String = "",
    val viralDna: String = "En çok tutan çizgim: 10-15 saniye, ilk 2 saniyede merak uyandıran net giriş, su/tuz/kibrit ritüelleri, 3 gün sessizlik, Ateş-Hava ve Su-Toprak tespitleri, doğal konuşma dili.",
    val brandMode: String = "Kişisel Stüdyo",
    val dmTemplate: String = "Selam {isim} yeni 12 saniyelik videoyu bıraktım özellikle son cümleye dikkat et mutlaka bak",
    val dmNamesRaw: String = "",
    val broadcastDraft: String = "Yeni 12 saniyelik video yayında bugün özellikle su enerjisi ve nazar detayı çok şaşırtıcı kaçırmayın"
)

object StudioStorage {
    private const val PREFS = "kancastudyo_pro_prefs"
    private const val KEY_CONFIG = "brain_config"
    private const val KEY_CARDS = "saved_cards"
    private const val KEY_XRAY_PREFIX = "xray_report_"
    private const val KEY_GLOBAL_HITS = "global_hits"
    private const val KEY_CHAT = "manager_chat_history"

    fun loadConfig(ctx: Context): BrainConfig {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CONFIG, null)
            ?: return BrainConfig()
        return try {
            val o = JSONObject(raw)
            BrainConfig(
                geminiKeys = o.optString("geminiKeys", ""),
                geminiModel = o.optString("geminiModel", "gemini-flash-lite-latest"),
                groqKey = o.optString("groqKey", ""),
                apifyToken = o.optString("apifyToken", ""),
                tavilyKey = o.optString("tavilyKey", ""),
                tiktokHandle = o.optString("tiktokHandle", ""),
                instagramHandle = o.optString("instagramHandle", ""),
                viralDna = o.optString("viralDna", BrainConfig().viralDna),
                brandMode = o.optString("brandMode", "Kişisel Stüdyo"),
                dmTemplate = o.optString("dmTemplate", BrainConfig().dmTemplate),
                dmNamesRaw = o.optString("dmNamesRaw", ""),
                broadcastDraft = o.optString("broadcastDraft", BrainConfig().broadcastDraft)
            )
        } catch (_: Exception) {
            BrainConfig()
        }
    }

    fun saveConfig(ctx: Context, cfg: BrainConfig) {
        val o = JSONObject().apply {
            put("geminiKeys", cfg.geminiKeys)
            put("geminiModel", cfg.geminiModel)
            put("groqKey", cfg.groqKey)
            put("apifyToken", cfg.apifyToken)
            put("tavilyKey", cfg.tavilyKey)
            put("tiktokHandle", cfg.tiktokHandle)
            put("instagramHandle", cfg.instagramHandle)
            put("viralDna", cfg.viralDna)
            put("brandMode", cfg.brandMode)
            put("dmTemplate", cfg.dmTemplate)
            put("dmNamesRaw", cfg.dmNamesRaw)
            put("broadcastDraft", cfg.broadcastDraft)
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CONFIG, o.toString()).apply()
    }

    fun loadChatHistory(ctx: Context): List<ChatMessage> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CHAT, null)
            ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ChatMessage>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ChatMessage(
                        id = o.optString("id", "m_$i"),
                        isUser = o.optBoolean("isUser", true),
                        text = o.optString("text", ""),
                        attachmentLabel = o.optString("attachmentLabel", ""),
                        timestamp = o.optLong("timestamp", 0L)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveChatHistory(ctx: Context, messages: List<ChatMessage>) {
        val arr = JSONArray()
        messages.takeLast(60).forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("isUser", m.isUser)
                    put("text", m.text)
                    put("attachmentLabel", m.attachmentLabel)
                    put("timestamp", m.timestamp)
                }
            )
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CHAT, arr.toString()).apply()
    }

    fun loadXray(ctx: Context, platform: String): XrayReport? {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_XRAY_PREFIX + platform.lowercase(), null) ?: return null
        return try {
            val o = JSONObject(raw)
            val vArr = o.optJSONArray("videos")
            val vList = mutableListOf<ScrapedVideo>()
            if (vArr != null) {
                for (i in 0 until vArr.length()) {
                    val v = vArr.optJSONObject(i) ?: continue
                    vList.add(
                        ScrapedVideo(
                            title = v.optString("title", ""),
                            url = v.optString("url", ""),
                            views = v.optLong("views", 0L),
                            likes = v.optLong("likes", 0L),
                            comments = v.optLong("comments", 0L),
                            shares = v.optLong("shares", 0L),
                            saves = v.optLong("saves", 0L),
                            durationSec = v.optInt("durationSec", 0),
                            engagementRate = v.optDouble("engagementRate", 0.0),
                            postedAt = v.optString("postedAt", ""),
                            author = v.optString("author", ""),
                            region = v.optString("region", "")
                        )
                    )
                }
            }
            XrayReport(
                platform = o.optString("platform", platform),
                handle = o.optString("handle", ""),
                summary = o.optString("summary", ""),
                whatWorked = o.optString("whatWorked", ""),
                whatFailed = o.optString("whatFailed", ""),
                dnaPatch = o.optString("dnaPatch", ""),
                nextAction = o.optString("nextAction", ""),
                followers = o.optLong("followers", 0L),
                avgViews = o.optLong("avgViews", 0L),
                medianViews = o.optLong("medianViews", 0L),
                avgLikes = o.optLong("avgLikes", 0L),
                avgComments = o.optLong("avgComments", 0L),
                avgSaves = o.optLong("avgSaves", 0L),
                likeRate = o.optDouble("likeRate", 0.0),
                commentRate = o.optDouble("commentRate", 0.0),
                saveRate = o.optDouble("saveRate", 0.0),
                shareRate = o.optDouble("shareRate", 0.0),
                bestDurationNote = o.optString("bestDurationNote", ""),
                engagementRate = o.optDouble("engagementRate", 0.0),
                viewToFollowerRatio = o.optDouble("viewToFollowerRatio", 0.0),
                viralScore = o.optInt("viralScore", 0),
                hookScore = o.optInt("hookScore", 0),
                retentionScore = o.optInt("retentionScore", 0),
                growthScore = o.optInt("growthScore", 0),
                verdictLabel = o.optString("verdictLabel", "HAZIR"),
                isRealData = o.optBoolean("isRealData", false),
                videos = vList,
                updatedAt = o.optLong("updatedAt", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveXray(ctx: Context, report: XrayReport) {
        val vArr = JSONArray()
        report.videos.take(25).forEach { v ->
            vArr.put(
                JSONObject().apply {
                    put("title", v.title)
                    put("url", v.url)
                    put("views", v.views)
                    put("likes", v.likes)
                    put("comments", v.comments)
                    put("shares", v.shares)
                    put("saves", v.saves)
                    put("durationSec", v.durationSec)
                    put("engagementRate", v.engagementRate)
                    put("postedAt", v.postedAt)
                    put("author", v.author)
                    put("region", v.region)
                }
            )
        }
        val o = JSONObject().apply {
            put("platform", report.platform)
            put("handle", report.handle)
            put("summary", report.summary)
            put("whatWorked", report.whatWorked)
            put("whatFailed", report.whatFailed)
            put("dnaPatch", report.dnaPatch)
            put("nextAction", report.nextAction)
            put("followers", report.followers)
            put("avgViews", report.avgViews)
            put("medianViews", report.medianViews)
            put("avgLikes", report.avgLikes)
            put("avgComments", report.avgComments)
            put("avgSaves", report.avgSaves)
            put("likeRate", report.likeRate)
            put("commentRate", report.commentRate)
            put("saveRate", report.saveRate)
            put("shareRate", report.shareRate)
            put("bestDurationNote", report.bestDurationNote)
            put("engagementRate", report.engagementRate)
            put("viewToFollowerRatio", report.viewToFollowerRatio)
            put("viralScore", report.viralScore)
            put("hookScore", report.hookScore)
            put("retentionScore", report.retentionScore)
            put("growthScore", report.growthScore)
            put("verdictLabel", report.verdictLabel)
            put("isRealData", report.isRealData)
            put("videos", vArr)
            put("updatedAt", report.updatedAt)
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_XRAY_PREFIX + report.platform.lowercase(), o.toString())
            .apply()
    }

    fun loadGlobalHits(ctx: Context): List<GlobalHit> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_GLOBAL_HITS, null)
            ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<GlobalHit>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    GlobalHit(
                        id = o.optString("id", "gh_$i"),
                        matchedMyVideo = o.optString("matchedMyVideo", ""),
                        regionTag = o.optString("regionTag", "GLOBAL"),
                        sourceConcept = o.optString("sourceConcept", ""),
                        whyViral = o.optString("whyViral", ""),
                        coverText = o.optString("coverText", ""),
                        hook = o.optString("hook", ""),
                        script = o.optString("script", ""),
                        scriptMystery = o.optString("scriptMystery", ""),
                        scriptSave = o.optString("scriptSave", ""),
                        loopNote = o.optString("loopNote", ""),
                        pinnedComment = o.optString("pinnedComment", ""),
                        sourceUrl = o.optString("sourceUrl", ""),
                        realViews = o.optLong("realViews", 0L),
                        realLikes = o.optLong("realLikes", 0L),
                        isRealData = o.optBoolean("isRealData", false)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveGlobalHits(ctx: Context, hits: List<GlobalHit>) {
        val arr = JSONArray()
        hits.take(30).forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("matchedMyVideo", h.matchedMyVideo)
                    put("regionTag", h.regionTag)
                    put("sourceConcept", h.sourceConcept)
                    put("whyViral", h.whyViral)
                    put("coverText", h.coverText)
                    put("hook", h.hook)
                    put("script", h.script)
                    put("scriptMystery", h.scriptMystery)
                    put("scriptSave", h.scriptSave)
                    put("loopNote", h.loopNote)
                    put("pinnedComment", h.pinnedComment)
                    put("sourceUrl", h.sourceUrl)
                    put("realViews", h.realViews)
                    put("realLikes", h.realLikes)
                    put("isRealData", h.isRealData)
                }
            )
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_GLOBAL_HITS, arr.toString()).apply()
    }

    fun loadCards(ctx: Context): List<ScriptCard> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CARDS, null)
        if (raw.isNullOrBlank()) return starterPack()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ScriptCard>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ScriptCard(
                        id = o.optString("id", "c_$i"),
                        categoryId = o.optString("categoryId", "havas"),
                        hook = o.optString("hook", ""),
                        coverText = o.optString("coverText", ""),
                        script = o.optString("script", ""),
                        loopNote = o.optString("loopNote", ""),
                        pinnedComment = o.optString("pinnedComment", ""),
                        isFavorite = o.optBoolean("isFavorite", false)
                    )
                )
            }
            if (list.isEmpty()) starterPack() else list
        } catch (_: Exception) {
            starterPack()
        }
    }

    fun saveCards(ctx: Context, cards: List<ScriptCard>) {
        val arr = JSONArray()
        cards.take(120).forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("categoryId", c.categoryId)
                    put("hook", c.hook)
                    put("coverText", c.coverText)
                    put("script", c.script)
                    put("loopNote", c.loopNote)
                    put("pinnedComment", c.pinnedComment)
                    put("isFavorite", c.isFavorite)
                }
            )
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CARDS, arr.toString()).apply()
    }

    fun exportAllJson(ctx: Context): String {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val root = JSONObject()
        root.put("config", JSONObject(sp.getString(KEY_CONFIG, "{}") ?: "{}"))
        root.put("cards", JSONArray(sp.getString(KEY_CARDS, "[]") ?: "[]"))
        root.put("globalHits", JSONArray(sp.getString(KEY_GLOBAL_HITS, "[]") ?: "[]"))
        root.put("chat", JSONArray(sp.getString(KEY_CHAT, "[]") ?: "[]"))
        return root.toString(2)
    }

    fun importAllJson(ctx: Context, jsonStr: String): Boolean {
        return try {
            val root = JSONObject(jsonStr.trim())
            val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            if (root.has("config")) sp.putString(KEY_CONFIG, root.getJSONObject("config").toString())
            if (root.has("cards")) sp.putString(KEY_CARDS, root.getJSONArray("cards").toString())
            if (root.has("globalHits")) sp.putString(KEY_GLOBAL_HITS, root.getJSONArray("globalHits").toString())
            if (root.has("chat")) sp.putString(KEY_CHAT, root.getJSONArray("chat").toString())
            sp.apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun starterPack(): List<ScriptCard> = listOf(
        ScriptCard(
            id = "st_havas_1",
            categoryId = StudioCategory.HAVAS.id,
            hook = "Adında bu iki harf yan yanaysa enerjin hemen dağılır",
            coverText = "ADINDAKİ GİZLİ ŞİFRE",
            script = "Adında sesli harfler art arda geliyorsa ya da ismin 1 4 7 titreşimine düşüyorsa dışarıdaki insanların enerjisini sünger gibi çekersin akşam eve geldiğinde sebepsiz yorgunluk hissetmenin asıl sebebi budur",
            loopNote = "Son kelimeyi keskin bitir, izleyici tekrar başa dönsün.",
            pinnedComment = "İsminin ilk harfini yaz enerjisini hemen bakalım"
        ),
        ScriptCard(
            id = "st_rituel_1",
            categoryId = StudioCategory.RITUEL.id,
            hook = "Üç sönmüş kibriti suya attığında ne olduğunu gördün mü",
            coverText = "SUDAKİ NAZAR TESTİ",
            script = "Bir bardak temiz suyun içine üç tane sönmüş kibrit bırak eğer kibritler birbirine çarpıp ortada toplanıyorsa üzerinde ciddi bir göz ağırlığı vardır suyu döküp yüzünü soğuk suyla yıka anında hafiflersin",
            loopNote = "Ani bitiş yap, videoyu kaydedip denemek isteyecekler.",
            pinnedComment = "Deneyenler kibritlerin nasıl durduğunu yoruma yazsın"
        ),
        ScriptCard(
            id = "st_esma_1",
            categoryId = StudioCategory.ESMA.id,
            hook = "Kapıların tıkandığını hissettiğin sabah bunu sakın atlama",
            coverText = "SABAH KİLİT AÇAN ESMA",
            script = "İşlerin tam olacakken son anda bozuluyorsa sabah evden çıkmadan önce avucunu açıp 21 kez Ya Fettah de derin bir nefes al zihnindeki tıkanıklık çözüldüğünde günün akışı gözle görülür şekilde değişir",
            loopNote = "Nefes alırken kes, sakin ama net tonda bitir.",
            pinnedComment = "Niyetini yoruma Ya Fettah yazarak mühürle"
        ),
        ScriptCard(
            id = "st_ask_1",
            categoryId = StudioCategory.ASK_BEREKET.id,
            hook = "Sana soğuk davranan birine sakın uzun mesaj yazma",
            coverText = "3 GÜN SESSİZLİK KURALI",
            script = "Biri senden uzaklaşmaya başladıysa üzerine gittikçe daha çok kaçar tam üç gün boyunca hiçbir şey yazma hikaye gönderme enerjini tamamen kendine çek sessizliğin yarattığı boşluk onu mutlaka düşündürür",
            loopNote = "Son kelimeyi fısıltıya yakın net bir tonla kes.",
            pinnedComment = "3 gün dayanabilenler yoruma ben hazırım yazsın"
        ),
        ScriptCard(
            id = "st_burc_1",
            categoryId = StudioCategory.BURC.id,
            hook = "Su ve toprak grupları bu hafta aynı hatayı tekrarlıyor",
            coverText = "SU VE TOPRAK UYARISI",
            script = "Yengeç Akrep Balık ve Boğa Başak Oğlaklar bu günlerde hak etmeyen birine ikinci şansı vermeye çok meyilli içinizdeki o garip huzursuzluk tesadüf değil kendi sınırını koruyan taraf bu hafta kazançlı çıkar",
            loopNote = "Cümle biter bitmez başa saracak tempo kullan.",
            pinnedComment = "Burcunu ve elementini yoruma bırak"
        ),
        ScriptCard(
            id = "st_global_1",
            categoryId = StudioCategory.GLOBAL.id,
            hook = "Pencere kenarına bir gece bırakılan tuzlu su neden bu kadar konuşuluyor",
            coverText = "GECE TUZLU SU SIRRI",
            script = "Yurt dışında milyonlarca kişinin denediği o yöntem çok basit gece uyumadan önce bir bardak suya bir tutam kaya tuzu ve bozuk para koyup pencere kenarına bırak sabah parayı cüzdanına al zihinsel bereket algın tamamen değişiyor",
            loopNote = "Başa saran loop ile videoyu aniden kes.",
            pinnedComment = "Bu gece deneyecek olanlar kaydedip yoruma +1 bıraksın"
        )
    )
}
