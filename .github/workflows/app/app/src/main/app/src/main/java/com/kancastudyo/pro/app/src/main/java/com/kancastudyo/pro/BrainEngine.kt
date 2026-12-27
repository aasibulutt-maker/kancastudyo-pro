package com.kancastudyo.pro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

object BrainEngine {

    private data class ProfileScrapeBundle(
        val followers: Long,
        val videos: List<ScrapedVideo>
    )

    private data class TavilySnippet(
        val title: String,
        val url: String,
        val content: String
    )

    // =========================================================================
    // 1. GERÇEK PROFİL & VİDEO RÖNTGENİ (APIFY CANLI VERİ + EKRAN GÖRÜNTÜSÜ YEDEĞİ)
    // =========================================================================
    suspend fun analyzeProfileRealOrVisual(
        ctx: Context,
        config: BrainConfig,
        platform: String,
        handle: String,
        uris: List<Uri>,
        extraNote: String
    ): Result<XrayReport> = withContext(Dispatchers.IO) {
        val cleanUser = normalizeHandle(handle)
        val apifyToken = config.apifyToken.trim()

        // A) APIFY TOKEN VARSA -> GERÇEK VİDEOLARI CANLI ÇEK VE GERÇEK MATEMATİKLE HESAPLA
        if (apifyToken.length > 10 && cleanUser.isNotBlank()) {
            val scrapeRes = if (platform.equals("TikTok", ignoreCase = true)) {
                scrapeTikTokProfileApify(apifyToken, cleanUser)
            } else {
                scrapeInstagramProfileApify(apifyToken, cleanUser)
            }

            if (scrapeRes.isSuccess) {
                val bundle = scrapeRes.getOrThrow()
                if (bundle.videos.isNotEmpty()) {
                    return@withContext buildRealXrayReport(config, platform, "@$cleanUser", bundle, extraNote)
                }
            } else if (uris.isEmpty()) {
                return@withContext Result.failure(
                    scrapeRes.exceptionOrNull() ?: Exception("Apify profil verisi çekemedi.")
                )
            }
        }

        // B) APIFY YOKSA VE EKRAN GÖRÜNTÜSÜ SEÇİLDİYSE -> GÖRSEL RÖNTGEN
        val base64List = uris.take(4).mapNotNull { encodeUriToBase64Jpeg(ctx, it) }
        if (base64List.isNotEmpty()) {
            val prompt = """
Sen profesyonel bir $platform büyüme analisti ve veri stratejistisin.
Verilen ekran görüntülerindeki takipçi, ortalama izlenme, beğeni, yorum ve kaydetme/paylaşım sayılarını oku.
PLATFORM: $platform | HESAP: ${handle.ifBlank { "Belirtilmedi" }} | EK NOT: ${extraNote.ifBlank { "Yok" }}
SADECE geçerli bir JSON objesi döndür:
{
  "followers": 1200,
  "avgViews": 15400,
  "avgLikes": 820,
  "avgComments": 45,
  "avgSaves": 190,
  "hookScore": 84,
  "retentionScore": 78,
  "growthScore": 82,
  "summary": "Genel profil röntgeni (3 net cümle)",
  "whatWorked": "Tutan videoların ortak formülü",
  "whatFailed": "Düşen videolardaki temel hata",
  "dnaPatch": "Güncel kısa Viral DNA formülü",
  "nextAction": "Bugün ilk çekilmesi gereken 10-15 sn video fikri"
}
            """.trimIndent()
            val rawRes = callGeminiMedia(config, prompt, base64List.map { "image/jpeg" to it })
            if (rawRes.isFailure) {
                return@withContext Result.failure(rawRes.exceptionOrNull() ?: Exception("Görsel röntgen başarısız."))
            }
            return@withContext Result.success(parseXrayJson(rawRes.getOrNull().orEmpty(), platform, handle))
        }

        Result.failure(
            Exception("Gerçek videoları tek tek çekip hesaplamak için Beyin sekmesine ücretsiz Apify Token ekle (veya 1–4 ekran görüntüsü seç).")
        )
    }

    private suspend fun buildRealXrayReport(
        config: BrainConfig,
        platform: String,
        displayHandle: String,
        bundle: ProfileScrapeBundle,
        extraNote: String
    ): Result<XrayReport> {
        val sortedByViews = bundle.videos.sortedByDescending { if (it.views > 0) it.views else it.likes }
        val videosWithViews = bundle.videos.filter { it.views > 0 }
        val avgViews = if (videosWithViews.isNotEmpty()) {
            videosWithViews.sumOf { it.views } / videosWithViews.size
        } else 0L
        val avgLikes = bundle.videos.sumOf { it.likes } / bundle.videos.size
        val avgComments = bundle.videos.sumOf { it.comments } / bundle.videos.size
        val avgSaves = bundle.videos.sumOf { it.saves + it.shares } / bundle.videos.size

        val calc = MetricsCalculator.compute(
            platform = platform,
            followers = bundle.followers,
            avgViews = avgViews,
            avgLikes = avgLikes,
            avgComments = avgComments,
            avgSaves = avgSaves
        )

        val videoTableText = sortedByViews.take(12).mapIndexed { idx, v ->
            val cleanTitle = v.title.replace("\n", " ").take(95).ifBlank { "(Başlıksız video)" }
            "${idx + 1}. [${v.views} izlenme | ${v.likes} beğeni | ${v.comments} yorum | ${v.saves + v.shares} kayd/payl | ${v.durationSec}sn | ER %${String.format(Locale.US, "%.1f", v.engagementRate)}] $cleanTitle"
        }.joinToString("\n")

        val prompt = """
Sen gerçek verilerle çalışan bir $platform büyüme stratejistisin.
Aşağıda $displayHandle hesabından CANLI ÇEKİLMİŞ GERÇEK son ${bundle.videos.size} video istatistiği var. Tahmin yapma, SADECE bu gerçek rakamlara dayanarak analiz et.

GERÇEK ÖZET:
- Takipçi: ${bundle.followers}
- Ort. İzlenme: $avgViews | Ort. Beğeni: $avgLikes | Ort. Yorum: $avgComments | Ort. Kayd/Paylaşım: $avgSaves
- Hesaplanan Etkileşim Oranı: %${String.format(Locale.US, "%.1f", calc.engagementRate)} | Keşfet Çarpanı: ${String.format(Locale.US, "%.2f", calc.viewToFollowerRatio)}x | Viral Skor: ${calc.viralScore}/100
- Kullanıcı Ek Sorusu: ${extraNote.ifBlank { "Yok" }}

CANLI ÇEKİLEN VİDEOLAR (EN YÜKSEKTEN EN DÜŞÜĞE):
$videoTableText

SADECE geçerli bir JSON objesi döndür (markdown bloğu veya ekstra metin yazma):
{
  "summary": "Gerçek rakamlarla 3-4 net cümlelik profil teşhisi (en çok izlenen ve en düşük kalan videoya somut atıf yap)",
  "whatWorked": "En çok izlenen gerçek videoların ortak konusu, süresi ve kanca formülü",
  "whatFailed": "En az izlenen gerçek videoların neden takıldığı",
  "dnaPatch": "Bu gerçek verilere göre güncellenmiş 1-2 cümlelik Viral DNA formülü",
  "nextAction": "Bu hafta en yüksek izlenme getirecek 10-15 sn somut video konusu"
}
        """.trimIndent()

        val aiRes = callAi(config, prompt)
        var summary = "${bundle.videos.size} gerçek $platform videosu canlı çekilip hesaplandı. Ortalama izlenme ${MetricsCalculator.formatCompact(avgViews)}, etkileşim %${String.format(Locale.US, "%.1f", calc.engagementRate)}."
        var whatWorked = sortedByViews.firstOrNull()?.let { "En yüksek video (${MetricsCalculator.formatCompact(it.views)} izlenme): ${it.title.take(100)}" } ?: ""
        var whatFailed = sortedByViews.lastOrNull()?.let { "En düşük video (${MetricsCalculator.formatCompact(it.views)} izlenme): ${it.title.take(100)}" } ?: ""
        var dnaPatch = ""
        var nextAction = ""

        if (aiRes.isSuccess) {
            val raw = aiRes.getOrNull().orEmpty()
            val s = raw.indexOf('{')
            val e = raw.lastIndexOf('}')
            if (s != -1 && e > s) {
                try {
                    val o = JSONObject(raw.substring(s, e + 1))
                    summary = o.optString("summary", summary).ifBlank { summary }
                    whatWorked = o.optString("whatWorked", whatWorked).ifBlank { whatWorked }
                    whatFailed = o.optString("whatFailed", whatFailed).ifBlank { whatFailed }
                    dnaPatch = o.optString("dnaPatch", "").trim()
                    nextAction = o.optString("nextAction", "").trim()
                } catch (_: Exception) {
                }
            }
        }

        val report = XrayReport(
            platform = platform,
            handle = displayHandle,
            summary = summary,
            whatWorked = whatWorked,
            whatFailed = whatFailed,
            dnaPatch = dnaPatch,
            nextAction = nextAction,
            followers = bundle.followers,
            avgViews = avgViews,
            avgLikes = avgLikes,
            avgComments = avgComments,
            avgSaves = avgSaves,
            engagementRate = calc.engagementRate,
            viewToFollowerRatio = calc.viewToFollowerRatio,
            viralScore = calc.viralScore,
            hookScore = calc.hookScore,
            retentionScore = calc.retentionScore,
            growthScore = calc.growthScore,
            verdictLabel = calc.verdictLabel,
            isRealData = true,
            videos = sortedByViews,
            updatedAt = System.currentTimeMillis()
        )
        return Result.success(report)
    }

    // =========================================================================
    // 2. GERÇEK GLOBAL VİRAL AVCISI (APIFY CANLI VİDEO + TAVILY CANLI WEB)
    // =========================================================================
    suspend fun huntGlobalVirals(
        config: BrainConfig,
        platform: String,
        customQuery: String,
        xraySummary: String
    ): Result<List<GlobalHit>> = withContext(Dispatchers.IO) {
        val apifyToken = config.apifyToken.trim()
        val tavilyKey = config.tavilyKey.trim()

        if (apifyToken.length <= 10 && tavilyKey.length <= 10) {
            return@withContext Result.failure(
                Exception("Gerçek global viral taraması için Beyin sekmesine ücretsiz Apify Token veya Tavily Anahtarı eklemelisin.")
            )
        }

        val scrapedVirals = mutableListOf<ScrapedVideo>()
        var apifyErr = ""
        if (apifyToken.length > 10) {
            val res = if (platform.equals("TikTok", ignoreCase = true)) {
                scrapeGlobalTikTokApify(apifyToken, customQuery)
            } else {
                scrapeGlobalInstagramApify(apifyToken, customQuery)
            }
            res.onSuccess { list -> scrapedVirals.addAll(list) }
                .onFailure { err -> apifyErr = err.message ?: "" }
        }

        val webTrends = mutableListOf<TavilySnippet>()
        var tavilyErr = ""
        if (tavilyKey.length > 10) {
            val q = if (customQuery.isBlank()) {
                "viral $platform short videos manifestation numerology energy ritual astrology trends"
            } else {
                "viral $platform trend $customQuery"
            }
            searchTavily(tavilyKey, q)
                .onSuccess { webTrends.addAll(it) }
                .onFailure { err -> tavilyErr = err.message ?: "" }
        }

        if (scrapedVirals.isEmpty() && webTrends.isEmpty()) {
            val detail = listOf(apifyErr, tavilyErr).filter { it.isNotBlank() }.joinToString(" | ")
            return@withContext Result.failure(
                Exception("Canlı global veri çekilemedi. ${detail.ifBlank { "Anahtarlarını kontrol edip tekrar dene." }}")
            )
        }

        val topVirals = scrapedVirals
            .sortedByDescending { if (it.views > 0) it.views else it.likes * 10 }
            .take(8)

        val viralDataBlock = if (topVirals.isNotEmpty()) {
            topVirals.mapIndexed { idx, v ->
                "VİDEO #${idx + 1} | İzlenme: ${v.views} | Beğeni: ${v.likes} | Yorum: ${v.comments} | Süre: ${v.durationSec}sn | Link: ${v.url} | Açıklama: ${v.title.replace("\n", " ").take(140)}"
            }.joinToString("\n")
        } else {
            "(Apify video sonucu yok)"
        }

        val webDataBlock = if (webTrends.isNotEmpty()) {
            webTrends.take(6).mapIndexed { idx, t ->
                "WEB #${idx + 1} | Başlık: ${t.title} | Link: ${t.url} | Özet: ${t.content.replace("\n", " ").take(180)}"
            }.joinToString("\n")
        } else {
            "(Tavily web sonucu yok)"
        }

        val prompt = """
Sen global viral analiz uzmanı ve 10-15 saniyelik kısa video metin yazarısın.
Aşağıda şu an internetten ve $platform üzerinden CANLI ÇEKİLMİŞ GERÇEK global viral videolar ve güncel web trendleri var.

GÖREVİN:
Bu GERÇEK kaynaklardan en yüksek potansiyelli 4 tanesini seç, gerçek linkini ve izlenme/beğeni rakamlarını AYNEN koru ve kullanıcının tarzına uygun 10-15 saniyelik Türkçe çekim kartına çevir.

KULLANICI VİRAL DNA'SI: ${config.viralDna}
PROFİL RÖNTGENİ ÖZETİ: ${xraySummary.ifBlank { "Viral DNA'yı baz al." }}
KULLANICI ODAĞI: ${customQuery.ifBlank { "Genel global viral tarama" }}

CANLI ÇEKİLEN GERÇEK VİDEOLAR:
$viralDataBlock

CANLI ÇEKİLEN GLOBAL WEB TRENDLERİ:
$webDataBlock

ZORUNLU KURALLAR:
1. Asla uydurma link veya uydurma izlenme yazma; 'sourceUrl', 'realViews' ve 'realLikes' alanlarını yukarıdaki gerçek kaynaktan birebir al.
2. Her 'script' (Türkçe çekim metni) TAM 25 ile 42 kelime arasında olmalı (10-15 saniye).
3. Doğal, samimi Türkçe konuşma dili yaz; fal/kehanet iddiası veya canlı yayın daveti koyma.
4. SADECE geçerli bir JSON dizisi (array) döndür:
[
  {
    "sourceConcept": "Orijinal gerçek videonun/trendin net özeti",
    "whyViral": "Gerçek rakamlarla neden patladı ve bu hesapta nasıl tutar",
    "sourceUrl": "Yukarıdaki gerçek URL",
    "realViews": 1250000,
    "realLikes": 85000,
    "coverText": "EKRAN BAŞLIĞI 3-4 KELİME",
    "hook": "0-2 sn Türkçe kanca",
    "script": "25-42 kelimelik doğal Türkçe çekim metni",
    "loopNote": "Başa saran loop veya ani bitiş notu",
    "pinnedComment": "Yorum tetikleyen kısa sabit yorum"
  }
]
        """.trimIndent()

        val aiRes = callAi(config, prompt)
        if (aiRes.isFailure) {
            // Yapay zeka kotası dolsa bile çekilen GERÇEK videoları kullanıcıya göster!
            val fallbackHits = topVirals.take(4).mapIndexed { idx, v ->
                GlobalHit(
                    id = "gh_real_${System.currentTimeMillis()}_$idx",
                    sourceConcept = v.title.take(110).ifBlank { "Global $platform Viral Videosu" },
                    whyViral = "Canlı çekildi (${MetricsCalculator.formatCompact(v.views)} izlenme, ${MetricsCalculator.formatCompact(v.likes)} beğeni). AI metin üreticisi şu an meşgul, orijinal videoyu açıp inceleyebilirsin.",
                    coverText = "GERÇEK GLOBAL VİRAL",
                    hook = v.title.take(70),
                    script = v.title.take(260).ifBlank { "Orijinal videoyu incelemek için aşağıdaki butona dokun." },
                    loopNote = "Orijinal videonun ilk 2 saniyesini referans al.",
                    pinnedComment = "",
                    sourceUrl = v.url,
                    realViews = v.views,
                    realLikes = v.likes,
                    isRealData = true
                )
            }
            if (fallbackHits.isNotEmpty()) return@withContext Result.success(fallbackHits)
            return@withContext Result.failure(aiRes.exceptionOrNull() ?: Exception("Global uyarlama başarısız."))
        }

        val hits = parseGlobalHitsJson(aiRes.getOrNull().orEmpty(), topVirals, webTrends)
        if (hits.isEmpty()) {
            Result.failure(Exception("Global sonuçlar ayrıştırılamadı, tekrar dene."))
        } else {
            Result.success(hits)
        }
    }

    // =========================================================================
    // 3. YÖNETİCİ SOHBETİ (GERÇEK VİDEO VERİLERİ + MEDYA ANALİZİ)
    // =========================================================================
    suspend fun chatWithManager(
        ctx: Context,
        config: BrainConfig,
        tiktokReport: XrayReport?,
        instaReport: XrayReport?,
        history: List<ChatMessage>,
        userMessage: String,
        mediaUri: Uri?
    ): Result<String> = withContext(Dispatchers.IO) {
        fun reportContext(label: String, rep: XrayReport?, handle: String): String {
            if (rep == null || (rep.summary.isBlank() && rep.videos.isEmpty())) {
                return "$label (${handle.ifBlank { "Belirtilmedi" }}): Henüz canlı veri çekilmedi."
            }
            val top = rep.videos.firstOrNull()
            val low = rep.videos.lastOrNull()
            val realTag = if (rep.isRealData) "GERÇEK APIFY VERİSİ" else "EKRAN GÖRÜNTÜSÜ/MANUEL"
            val vidDetail = if (top != null && low != null) {
                " | En yüksek video: ${top.views} izlenme ('${top.title.take(55)}') | En düşük: ${low.views} izlenme ('${low.title.take(55)}')"
            } else ""
            return "$label ($realTag, ${handle.ifBlank { rep.handle }}): Takipçi ${rep.followers}, Ort. İzlenme ${rep.avgViews}, Skor ${rep.viralScore}/100, ER %${String.format(Locale.US, "%.1f", rep.engagementRate)}$vidDetail"
        }

        val historyBlock = history.takeLast(12).joinToString("\n") { m ->
            val role = if (m.isUser) "KULLANICI" else "YÖNETİCİ"
            val att = if (m.attachmentLabel.isNotBlank()) " [${m.attachmentLabel}]" else ""
            "$role$att: ${m.text}"
        }

        val mediaParts = mutableListOf<Pair<String, String>>()
        var mediaNote = ""
        if (mediaUri != null) {
            val mime = ctx.contentResolver.getType(mediaUri).orEmpty().lowercase()
            if (mime.startsWith("video/")) {
                val smallVideo = encodeVideoIfSmall(ctx, mediaUri)
                if (smallVideo != null) {
                    mediaParts.add("video/mp4" to smallVideo)
                    mediaNote = "Kullanıcı bir VİDEO ekledi. İlk 2 saniyeyi, ses tonunu, ışığı, kadrajı, tempoyu ve bitişi inceleyip tutar mı/tutmaz mı ve neresi eksik net söyle."
                } else {
                    val frames = extractVideoFramesBase64(ctx, mediaUri)
                    frames.forEach { mediaParts.add("image/jpeg" to it) }
                    mediaNote = "Kullanıcı büyük bir video ekledi, kritik saniyelerden ${frames.size} kare çıkarıldı. Kadraj, ışık, kapak ve görsel akış eksiklerini net yorumla."
                }
            } else {
                encodeUriToBase64Jpeg(ctx, mediaUri)?.let {
                    mediaParts.add("image/jpeg" to it)
                    mediaNote = "Kullanıcı bir GÖRSEL / EKRAN GÖRÜNTÜSÜ ekledi. İçindeki sayıları ve detayları okuyup doğrudan aksiyona dönük yorum yap."
                }
            }
        }

        val prompt = """
Sen kullanıcının özel TikTok ve Instagram Sosyal Medya Yöneticisi ve büyüme koçusun.
Samimi, net, lafı dolandırmayan, gerçekçi ve çözüm odaklı Türkçe konuş.

KULLANICI VERİLERİ:
- Viral DNA: ${config.viralDna}
- ${reportContext("TikTok", tiktokReport, config.tiktokHandle)}
- ${reportContext("Instagram", instaReport, config.instagramHandle)}

KURALLAR:
1. Boş motivasyon ve süslü girişler yazma; doğrudan gerçek rakamlara ve aksiyona odaklan.
2. Kullanıcı istemedikçe rastgele yorum paketi üretme.
3. Kesin gelecek kehaneti veya fal iddiası kullanma; 10-15 sn (25-42 kelime) kısa video ritmine sadık kal.
${if (mediaNote.isNotBlank()) "4. $mediaNote" else ""}

SON SOHBET GEÇMİŞİ:
${historyBlock.ifBlank { "(İlk mesaj)" }}

KULLANICININ YENİ MESAJI:
${userMessage.ifBlank { "Eklediğim medyayı inceleyip eksiklerini ve tutma potansiyelini yorumla." }}

YÖNETİCİ YANITI:
        """.trimIndent()

        if (mediaParts.isNotEmpty()) {
            callGeminiMedia(config, prompt, mediaParts)
        } else {
            callAi(config, prompt)
        }
    }

    // =========================================================================
    // 4. DİĞER STÜDYO & KLON & DUYURU İŞLEMLERİ
    // =========================================================================
    suspend fun cloneFromLink(config: BrainConfig, linkOrDesc: String): Result<ScriptCard> = withContext(Dispatchers.IO) {
        val prompt = """
Aşağıdaki TikTok / Instagram Reels linkini veya video açıklamasını incele.
Kanca yapısını ve izlenme psikolojisini çözüp kullanıcının Viral DNA'sına uygun 10-15 saniyelik (25-42 kelime) Türkçe çekim kartına dönüştür.
GİRDİ: $linkOrDesc
VİRAL DNA: ${config.viralDna}
SADECE tek bir JSON objesi döndür:
{
  "hook": "0-2 sn kanca",
  "coverText": "EKRAN BAŞLIĞI 3-4 KELİME",
  "script": "25-42 kelimelik doğal Türkçe çekim metni",
  "loopNote": "Döngü / bitiş notu",
  "pinnedComment": "Sabit yorum önerisi"
}
        """.trimIndent()
        val rawRes = callAi(config, prompt)
        if (rawRes.isFailure) return@withContext Result.failure(rawRes.exceptionOrNull() ?: Exception("Link klonlanamadı."))
        Result.success(parseSingleCardJson(rawRes.getOrNull().orEmpty()))
    }

    suspend fun generateScripts(
        config: BrainConfig,
        category: StudioCategory,
        extraTopic: String
    ): Result<List<ScriptCard>> = withContext(Dispatchers.IO) {
        val topicLine = if (extraTopic.isBlank()) {
            "Bu kategoride en yüksek kaydetme ve paylaşım getirecek 5 farklı fikir seç."
        } else {
            "Özel odak/istek: $extraTopic"
        }

        val prompt = """
Sen KancaStüdyo PRO'nun kısa video stratejistisin. 5 adet TikTok / Reels çekim kartı üret.
KATEGORİ: ${category.fullTitle} (${category.promptHint})
VİRAL DNA: ${config.viralDna}
$topicLine

KURALLAR:
1. Her 'script' TAM 25-42 kelime arası (10-15 sn) doğal konuşma Türkçesi olmalı.
2. İlk cümle 0-2 saniyede izleyiciyi durdurmalı.
3. Kesin gelecek kehaneti, fal iddiası veya canlı yayın daveti YAZMA.
4. SADECE geçerli bir JSON dizisi (array) döndür:
[
  {
    "hook": "0-2 sn kanca",
    "coverText": "EKRANA YAZILACAK 3-4 KELİME",
    "script": "25-42 kelimelik doğal okuma metni",
    "loopNote": "Döngü/bitiş notu",
    "pinnedComment": "Kısa sabit yorum"
  }
]
        """.trimIndent()

        val rawRes = callAi(config, prompt)
        if (rawRes.isFailure) return@withContext Result.failure(rawRes.exceptionOrNull() ?: Exception("Bilinmeyen hata"))
        val text = rawRes.getOrNull().orEmpty()
        val parsed = parseCardsFromJson(text, category.id)
        if (parsed.isNotEmpty()) Result.success(parsed) else Result.success(
            listOf(
                ScriptCard(
                    id = "ai_raw_${System.currentTimeMillis()}",
                    categoryId = category.id,
                    hook = "Üretilen Yeni Metin",
                    coverText = category.shortLabel.uppercase(),
                    script = text.take(360),
                    loopNote = "Keskin bitiş yap.",
                    pinnedComment = "Düşünceni yoruma bırak"
                )
            )
        )
    }

    suspend fun generateBroadcast(config: BrainConfig, refScript: String): Result<String> = withContext(Dispatchers.IO) {
        val prompt = """
Aşağıdaki 10-15 saniyelik kısa videoyu paylaşan içerik üreticisi için 3 kısa duyuru metni yaz:
1) Instagram Yayın Kanalı / Telegram tek satırlık duyuru
2) Hikaye (Story) merak uyandıran davet metni
3) Birebir takipçi mesajı ({isim} yer tutuculu, samimi)
Kurallar: Doğal Türkçe, kısa ve net, canlı yayın/jeton bahsi olmasın.
Referans video: ${refScript.ifBlank { "12 saniyelik şaşırtıcı tespit videosu" }}
        """.trimIndent()
        callAi(config, prompt)
    }

    suspend fun testConnection(config: BrainConfig): Result<String> = withContext(Dispatchers.IO) {
        val aiRes = callAi(config, "Sadece şu iki kelimeyi yaz: STÜDYO HAZIR")
        val statusParts = mutableListOf<String>()
        if (aiRes.isSuccess) statusParts.add("AI: HAZIR") else statusParts.add("AI HATA: ${aiRes.exceptionOrNull()?.message?.take(60)}")

        val apifyToken = config.apifyToken.trim()
        if (apifyToken.length > 10) {
            val (code, _) = getSimple("https://api.apify.com/v2/users/me?token=${URLEncoder.encode(apifyToken, "UTF-8")}")
            statusParts.add(if (code in 200..299) "Apify: AKTİF" else "Apify HATA ($code)")
        } else {
            statusParts.add("Apify: GİRİLMEDİ")
        }

        val tavilyKey = config.tavilyKey.trim()
        if (tavilyKey.length > 10) {
            val tRes = searchTavily(tavilyKey, "tiktok viral trend")
            statusParts.add(if (tRes.isSuccess) "Tavily: AKTİF" else "Tavily HATA")
        } else {
            statusParts.add("Tavily: GİRİLMEDİ")
        }

        val summary = statusParts.joinToString(" • ")
        if (aiRes.isSuccess) Result.success(summary) else Result.failure(Exception(summary))
    }

    // =========================================================================
    // APIFY & TAVILY GERÇEK VERİ ÇEKİCİLERİ
    // =========================================================================
    private fun normalizeHandle(raw: String): String {
        var s = raw.trim()
        if (s.contains("tiktok.com/")) {
            s = s.substringAfter("tiktok.com/").substringBefore("?").substringBefore("/")
        } else if (s.contains("instagram.com/")) {
            s = s.substringAfter("instagram.com/").substringBefore("?").substringBefore("/")
        }
        return s.removePrefix("@").trim().replace(" ", "")
    }

    private fun scrapeTikTokProfileApify(token: String, username: String): Result<ProfileScrapeBundle> {
        val payload = JSONObject()
            .put("profiles", JSONArray().put(username))
            .put("resultsPerPage", 12)
            .put("shouldDownloadVideos", false)
            .put("shouldDownloadCovers", false)

        val actors = listOf("clockworks~tiktok-scraper", "clockworks~free-tiktok-scraper")
        var lastErr = "TikTok verisi alınamadı."

        for (actor in actors) {
            val (code, body) = postApifySync(token, actor, payload)
            if (code in 200..299 && body.trim().startsWith("[")) {
                val arr = JSONArray(body)
                if (arr.length() == 0) {
                    lastErr = "@$username için TikTok'ta herkese açık video bulunamadı."
                    continue
                }
                var followers = 0L
                val list = mutableListOf<ScrapedVideo>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val authorMeta = o.optJSONObject("authorMeta")
                    val fans = authorMeta?.optLong("fans", 0L) ?: 0L
                    if (fans > followers) followers = fans

                    val views = o.optLong("playCount", 0L).coerceAtLeast(0L)
                    val likes = o.optLong("diggCount", 0L).coerceAtLeast(0L)
                    val comments = o.optLong("commentCount", 0L).coerceAtLeast(0L)
                    val shares = o.optLong("shareCount", 0L).coerceAtLeast(0L)
                    val saves = o.optLong("collectCount", 0L).coerceAtLeast(0L)
                    val duration = o.optJSONObject("videoMeta")?.optInt("duration", 0) ?: 0
                    val url = o.optString("webVideoUrl", "").ifBlank { "https://www.tiktok.com/@$username" }
                    val text = o.optString("text", "").trim()
                    val date = o.optString("createTimeISO", "").take(10)
                    val author = authorMeta?.optString("name", username) ?: username

                    list.add(
                        ScrapedVideo(
                            title = text.ifBlank { "TikTok Video #${i + 1}" },
                            url = url,
                            views = views,
                            likes = likes,
                            comments = comments,
                            shares = shares,
                            saves = saves,
                            durationSec = duration,
                            engagementRate = MetricsCalculator.videoEngagement("TikTok", followers, views, likes, comments, shares, saves),
                            postedAt = date,
                            author = author
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    val fixedList = list.map { v ->
                        v.copy(engagementRate = MetricsCalculator.videoEngagement("TikTok", followers, v.views, v.likes, v.comments, v.shares, v.saves))
                    }
                    return Result.success(ProfileScrapeBundle(followers, fixedList))
                }
            } else {
                lastErr = "Apify TikTok ($code): ${extractError(body).take(140)}"
                if (code == 401 || code == 403) break
            }
        }
        return Result.failure(Exception(lastErr))
    }

    private fun scrapeInstagramProfileApify(token: String, username: String): Result<ProfileScrapeBundle> {
        val profilePayload = JSONObject()
            .put("usernames", JSONArray().put(username))

        val (code, body) = postApifySync(token, "apify~instagram-profile-scraper", profilePayload)
        if (code in 200..299 && body.trim().startsWith("[")) {
            val arr = JSONArray(body)
            if (arr.length() > 0) {
                val prof = arr.optJSONObject(0)
                if (prof != null) {
                    val followers = prof.optLong("followersCount", 0L).coerceAtLeast(0L)
                    val posts = prof.optJSONArray("latestPosts")
                    val list = mutableListOf<ScrapedVideo>()
                    if (posts != null) {
                        for (i in 0 until posts.length()) {
                            val p = posts.optJSONObject(i) ?: continue
                            val views = maxOf(p.optLong("videoPlayCount", 0L), p.optLong("videoViewCount", 0L)).coerceAtLeast(0L)
                            val likes = p.optLong("likesCount", 0L).coerceAtLeast(0L)
                            val comments = p.optLong("commentsCount", 0L).coerceAtLeast(0L)
                            val duration = p.optDouble("videoDuration", 0.0).toInt().coerceAtLeast(0)
                            val url = p.optString("url", "").ifBlank { "https://www.instagram.com/$username/" }
                            val caption = p.optString("caption", "").trim()
                            val date = p.optString("timestamp", "").take(10)

                            list.add(
                                ScrapedVideo(
                                    title = caption.ifBlank { "Instagram Gönderi #${i + 1}" },
                                    url = url,
                                    views = views,
                                    likes = likes,
                                    comments = comments,
                                    shares = 0L,
                                    saves = 0L,
                                    durationSec = duration,
                                    engagementRate = MetricsCalculator.videoEngagement("Instagram", followers, views, likes, comments, 0L, 0L),
                                    postedAt = date,
                                    author = username
                                )
                            )
                        }
                    }
                    if (list.isNotEmpty()) {
                        return Result.success(ProfileScrapeBundle(followers, list))
                    }
                }
            }
        }

        // Yedek aktör: apify~instagram-scraper
        val postsPayload = JSONObject()
            .put("directUrls", JSONArray().put("https://www.instagram.com/$username/"))
            .put("resultsType", "posts")
            .put("resultsLimit", 12)
        val (code2, body2) = postApifySync(token, "apify~instagram-scraper", postsPayload)
        if (code2 in 200..299 && body2.trim().startsWith("[")) {
            val arr = JSONArray(body2)
            val list = mutableListOf<ScrapedVideo>()
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                val views = maxOf(p.optLong("videoPlayCount", 0L), p.optLong("videoViewCount", 0L)).coerceAtLeast(0L)
                val likes = p.optLong("likesCount", 0L).coerceAtLeast(0L)
                val comments = p.optLong("commentsCount", 0L).coerceAtLeast(0L)
                val duration = p.optDouble("videoDuration", 0.0).toInt().coerceAtLeast(0)
                val url = p.optString("url", "").ifBlank { "https://www.instagram.com/$username/" }
                val caption = p.optString("caption", "").trim()
                val date = p.optString("timestamp", "").take(10)
                list.add(
                    ScrapedVideo(
                        title = caption.ifBlank { "Instagram Reels #${i + 1}" },
                        url = url,
                        views = views,
                        likes = likes,
                        comments = comments,
                        shares = 0L,
                        saves = 0L,
                        durationSec = duration,
                        engagementRate = MetricsCalculator.videoEngagement("Instagram", 0L, views, likes, comments, 0L, 0L),
                        postedAt = date,
                        author = username
                    )
                )
            }
            if (list.isNotEmpty()) return Result.success(ProfileScrapeBundle(0L, list))
        }

        return Result.failure(Exception("Apify Instagram ($code/$code2): @$username herkese açık gönderileri çekilemedi."))
    }

    private fun scrapeGlobalTikTokApify(token: String, customQuery: String): Result<List<ScrapedVideo>> {
        val payload = JSONObject()
            .put("resultsPerPage", 12)
            .put("shouldDownloadVideos", false)
            .put("shouldDownloadCovers", false)

        if (customQuery.isBlank()) {
            payload.put(
                "hashtags",
                JSONArray()
                    .put("manifestation")
                    .put("numerology")
                    .put("spirituality")
            )
        } else {
            val tags = toHashtags(customQuery)
            if (tags.isNotEmpty()) {
                val arr = JSONArray()
                tags.take(2).forEach { arr.put(it) }
                payload.put("hashtags", arr)
            }
            payload.put("searchQueries", JSONArray().put(customQuery.trim()))
        }

        val (code, body) = postApifySync(token, "clockworks~tiktok-scraper", payload)
        if (code in 200..299 && body.trim().startsWith("[")) {
            val arr = JSONArray(body)
            val list = mutableListOf<ScrapedVideo>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val views = o.optLong("playCount", 0L).coerceAtLeast(0L)
                val likes = o.optLong("diggCount", 0L).coerceAtLeast(0L)
                val comments = o.optLong("commentCount", 0L).coerceAtLeast(0L)
                val shares = o.optLong("shareCount", 0L).coerceAtLeast(0L)
                val saves = o.optLong("collectCount", 0L).coerceAtLeast(0L)
                val duration = o.optJSONObject("videoMeta")?.optInt("duration", 0) ?: 0
                val url = o.optString("webVideoUrl", "")
                val text = o.optString("text", "").trim()
                val author = o.optJSONObject("authorMeta")?.optString("name", "") ?: ""
                if (url.isBlank() && text.isBlank()) continue
                list.add(
                    ScrapedVideo(
                        title = text.ifBlank { "Global TikTok Viral" },
                        url = url,
                        views = views,
                        likes = likes,
                        comments = comments,
                        shares = shares,
                        saves = saves,
                        durationSec = duration,
                        engagementRate = MetricsCalculator.videoEngagement("TikTok", 0L, views, likes, comments, shares, saves),
                        postedAt = o.optString("createTimeISO", "").take(10),
                        author = author
                    )
                )
            }
            return Result.success(list)
        }
        return Result.failure(Exception("Apify Global TikTok ($code): ${extractError(body).take(120)}"))
    }

    private fun scrapeGlobalInstagramApify(token: String, customQuery: String): Result<List<ScrapedVideo>> {
        val tags = if (customQuery.isBlank()) listOf("manifestation", "spirituality") else toHashtags(customQuery).ifEmpty { listOf("manifestation") }
        val payload = JSONObject()
            .put("hashtags", JSONArray().apply { tags.take(2).forEach { put(it) } })
            .put("resultsLimit", 12)

        val (code, body) = postApifySync(token, "apify~instagram-hashtag-scraper", payload)
        if (code in 200..299 && body.trim().startsWith("[")) {
            val arr = JSONArray(body)
            val list = mutableListOf<ScrapedVideo>()
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                val views = maxOf(p.optLong("videoPlayCount", 0L), p.optLong("videoViewCount", 0L)).coerceAtLeast(0L)
                val likes = p.optLong("likesCount", 0L).coerceAtLeast(0L)
                val comments = p.optLong("commentsCount", 0L).coerceAtLeast(0L)
                val url = p.optString("url", "")
                val caption = p.optString("caption", "").trim()
                if (url.isBlank() && caption.isBlank()) continue
                list.add(
                    ScrapedVideo(
                        title = caption.ifBlank { "Global Instagram Viral" },
                        url = url,
                        views = views,
                        likes = likes,
                        comments = comments,
                        shares = 0L,
                        saves = 0L,
                        durationSec = p.optDouble("videoDuration", 0.0).toInt().coerceAtLeast(0),
                        engagementRate = MetricsCalculator.videoEngagement("Instagram", 0L, views, likes, comments, 0L, 0L),
                        postedAt = p.optString("timestamp", "").take(10),
                        author = p.optString("ownerUsername", "")
                    )
                )
            }
            return Result.success(list)
        }
        return Result.failure(Exception("Apify Global IG ($code): ${extractError(body).take(120)}"))
    }

    private fun searchTavily(apiKey: String, query: String): Result<List<TavilySnippet>> {
        return try {
            val url = URL("https://api.tavily.com/search")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 35000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val payload = JSONObject()
                .put("api_key", apiKey)
                .put("query", query)
                .put("search_depth", "basic")
                .put("max_results", 6)
                .put("days", 7)
                .put("include_answer", false)

            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            conn.disconnect()

            if (code in 200..299) {
                val results = JSONObject(body).optJSONArray("results")
                val list = mutableListOf<TavilySnippet>()
                if (results != null) {
                    for (i in 0 until results.length()) {
                        val r = results.optJSONObject(i) ?: continue
                        list.add(
                            TavilySnippet(
                                title = r.optString("title", "").trim(),
                                url = r.optString("url", "").trim(),
                                content = r.optString("content", "").trim()
                            )
                        )
                    }
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Tavily ($code): ${extractError(body).take(120)}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Tavily bağlantı hatası: ${e.message}"))
        }
    }

    private fun postApifySync(token: String, actorId: String, payload: JSONObject): Pair<Int, String> {
        return try {
            val encodedToken = URLEncoder.encode(token, "UTF-8")
            val url = URL("https://api.apify.com/v2/acts/$actorId/run-sync-get-dataset-items?token=$encodedToken&timeout=95")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 25000
                readTimeout = 115000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            conn.disconnect()
            code to body
        } catch (e: Exception) {
            0 to (e.message ?: "Apify bağlantı hatası")
        }
    }

    private fun getSimple(urlStr: String): Pair<Int, String> {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            conn.disconnect()
            code to body
        } catch (e: Exception) {
            0 to (e.message ?: "Bağlantı hatası")
        }
    }

    private fun toHashtags(raw: String): List<String> {
        val cleaned = raw.lowercase(Locale.ROOT)
            .replace("ç", "c").replace("ğ", "g").replace("ı", "i")
            .replace("ö", "o").replace("ş", "s").replace("ü", "u")
        return cleaned.split(Regex("[^a-z0-9]+"))
            .map { it.trim() }
            .filter { it.length >= 3 }
            .distinct()
    }

    // =========================================================================
    // GEMINI & GROQ MOTORLARI
    // =========================================================================
    private suspend fun callGeminiMedia(
        config: BrainConfig,
        prompt: String,
        mediaParts: List<Pair<String, String>>
    ): Result<String> = withContext(Dispatchers.IO) {
        val keys = parseKeys(config.geminiKeys)
        if (keys.isEmpty()) {
            return@withContext Result.failure(Exception("Görsel/video analizi için Beyin sekmesine en az 1 Gemini API anahtarı girmelisin."))
        }
        val primary = config.geminiModel.trim().ifEmpty { "gemini-flash-lite-latest" }.removePrefix("models/")
        var lastErr = "Medya analizi başarısız."

        for (key in keys) {
            val models = listOf(primary, "gemini-flash-latest", "gemini-2.5-flash").distinct()
            for (m in models) {
                val (code, body) = postGemini(key, m, prompt, mediaParts)
                if (code in 200..299) {
                    val out = extractGeminiText(body)
                    if (out.isNotEmpty()) return@withContext Result.success(out)
                }
                lastErr = "Gemini Medya ($code): ${extractError(body)}"
                if (code == 401 || code == 403) break
                delay(300)
            }
        }
        Result.failure(Exception(lastErr.take(220)))
    }

    private suspend fun callAi(config: BrainConfig, prompt: String): Result<String> = withContext(Dispatchers.IO) {
        val keys = parseKeys(config.geminiKeys)
        val primary = config.geminiModel.trim().ifEmpty { "gemini-flash-lite-latest" }.removePrefix("models/")
        var lastErr = "API anahtarı girilmemiş. Beyin sekmesinden Gemini veya Groq anahtarı ekle."

        for (key in keys) {
            val models = listOf(primary, "gemini-flash-latest", "gemini-2.5-flash").distinct()
            for (m in models) {
                val (code, body) = postGemini(key, m, prompt, emptyList())
                if (code in 200..299) {
                    val out = extractGeminiText(body)
                    if (out.isNotEmpty()) return@withContext Result.success(out)
                }
                lastErr = "Gemini ($code): ${extractError(body)}"
                if (code == 401 || code == 403) break
                delay(280)
            }
        }

        val cleanGroq = config.groqKey.trim()
        if (cleanGroq.length > 10) {
            for (gm in listOf("llama-3.3-70b-versatile", "qwen/qwen3-32b")) {
                val (code, body) = postGroq(cleanGroq, gm, prompt)
                if (code in 200..299) {
                    val out = extractGroqText(body)
                    if (out.isNotEmpty()) return@withContext Result.success(out)
                }
                lastErr = "Groq ($code): ${extractError(body)}"
                delay(250)
            }
        }

        Result.failure(Exception(lastErr.take(220)))
    }

    private fun parseKeys(raw: String): List<String> = raw
        .split(Regex("[,;\\s\\n]+"))
        .map { it.trim() }
        .filter { it.length > 10 }
        .distinct()

    private fun postGemini(
        apiKey: String,
        model: String,
        prompt: String,
        mediaParts: List<Pair<String, String>>
    ): Pair<Int, String> {
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 25000
                readTimeout = 90000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val parts = JSONArray()
            parts.put(JSONObject().put("text", prompt))
            mediaParts.forEach { (mime, b64) ->
                parts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject().put("mime_type", mime).put("data", b64)
                    )
                )
            }
            val payload = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            conn.disconnect()
            code to body
        } catch (e: Exception) {
            0 to (e.message ?: "Bağlantı hatası")
        }
    }

    private fun postGroq(apiKey: String, model: String, prompt: String): Pair<Int, String> {
        return try {
            val url = URL("https://api.groq.com/openai/v1/chat/completions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            val payload = JSONObject()
                .put("model", model)
                .put("temperature", 0.72)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            conn.disconnect()
            code to body
        } catch (e: Exception) {
            0 to (e.message ?: "Bağlantı hatası")
        }
    }

    private fun compressBitmapToBase64(rawBitmap: Bitmap): String? {
        return try {
            val maxSide = 1080
            val w = rawBitmap.width
            val h = rawBitmap.height
            val target = if (w > maxSide || h > maxSide) {
                val ratio = minOf(maxSide.toFloat() / w, maxSide.toFloat() / h)
                Bitmap.createScaledBitmap(rawBitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
            } else rawBitmap
            val baos = ByteArrayOutputStream()
            target.compress(Bitmap.CompressFormat.JPEG, 76, baos)
            if (target !== rawBitmap) target.recycle()
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeUriToBase64Jpeg(ctx: Context, uri: Uri): String? {
        return try {
            val rawBitmap = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
            val b64 = compressBitmapToBase64(rawBitmap)
            rawBitmap.recycle()
            b64
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeVideoIfSmall(ctx: Context, uri: Uri, maxBytes: Int = 9 * 1024 * 1024): String? {
        return try {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                val baos = ByteArrayOutputStream()
                val buf = ByteArray(16384)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return null
                    baos.write(buf, 0, read)
                }
                Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractVideoFramesBase64(ctx: Context, uri: Uri): List<String> {
        val frames = mutableListOf<String>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(ctx, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 10000L
            for (p in listOf(0.08, 0.32, 0.60, 0.88)) {
                val timeUs = (durationMs * p * 1000.0).toLong().coerceAtLeast(0L)
                val bmp = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (bmp != null) {
                    compressBitmapToBase64(bmp)?.let { frames.add(it) }
                    bmp.recycle()
                }
            }
        } catch (_: Exception) {
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
        return frames
    }

    private fun extractGeminiText(body: String): String {
        return try {
            val parts = JSONObject(body).optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            buildString {
                if (parts != null) {
                    for (i in 0 until parts.length()) append(parts.optJSONObject(i)?.optString("text", "") ?: "")
                }
            }.trim()
        } catch (_: Exception) { "" }
    }

    private fun extractGroqText(body: String): String {
        return try {
            JSONObject(body).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content", "")?.trim() ?: ""
        } catch (_: Exception) { "" }
    }

    private fun extractError(body: String): String {
        return try {
            val o = JSONObject(body)
            o.optJSONObject("error")?.optString("message")?.ifBlank { body }
                ?: o.optString("detail").ifBlank { body }
        } catch (_: Exception) { body }
    }

    private fun parseXrayJson(raw: String, platform: String, handle: String): XrayReport {
        val now = System.currentTimeMillis()
        return try {
            val start = raw.indexOf('{')
            val end = raw.lastIndexOf('}')
            if (start == -1 || end <= start) {
                return XrayReport(platform = platform, handle = handle, summary = raw.take(600), updatedAt = now)
            }
            val o = JSONObject(raw.substring(start, end + 1))
            val followers = o.optLong("followers", 0L).coerceAtLeast(0L)
            val avgViews = o.optLong("avgViews", 0L).coerceAtLeast(0L)
            val avgLikes = o.optLong("avgLikes", 0L).coerceAtLeast(0L)
            val avgComments = o.optLong("avgComments", 0L).coerceAtLeast(0L)
            val avgSaves = o.optLong("avgSaves", 0L).coerceAtLeast(0L)
            val calc = MetricsCalculator.compute(
                platform = platform,
                followers = followers,
                avgViews = avgViews,
                avgLikes = avgLikes,
                avgComments = avgComments,
                avgSaves = avgSaves,
                aiHook = o.optInt("hookScore", 0),
                aiRetention = o.optInt("retentionScore", 0),
                aiGrowth = o.optInt("growthScore", 0)
            )
            XrayReport(
                platform = platform,
                handle = handle,
                summary = o.optString("summary", "").trim(),
                whatWorked = o.optString("whatWorked", "").trim(),
                whatFailed = o.optString("whatFailed", "").trim(),
                dnaPatch = o.optString("dnaPatch", "").trim(),
                nextAction = o.optString("nextAction", "").trim(),
                followers = followers,
                avgViews = avgViews,
                avgLikes = avgLikes,
                avgComments = avgComments,
                avgSaves = avgSaves,
                engagementRate = calc.engagementRate,
                viewToFollowerRatio = calc.viewToFollowerRatio,
                viralScore = calc.viralScore,
                hookScore = calc.hookScore,
                retentionScore = calc.retentionScore,
                growthScore = calc.growthScore,
                verdictLabel = calc.verdictLabel,
                isRealData = false,
                updatedAt = now
            )
        } catch (_: Exception) {
            XrayReport(platform = platform, handle = handle, summary = raw.take(600), updatedAt = now)
        }
    }

    private fun parseGlobalHitsJson(
        raw: String,
        scrapedVirals: List<ScrapedVideo>,
        webTrends: List<TavilySnippet>
    ): List<GlobalHit> {
        return try {
            val start = raw.indexOf('[')
            val end = raw.lastIndexOf(']')
            if (start == -1 || end <= start) return emptyList()
            val arr = JSONArray(raw.substring(start, end + 1))
            val now = System.currentTimeMillis()
            val out = mutableListOf<GlobalHit>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val script = o.optString("script", "").trim()
                if (script.isBlank()) continue
                val fallbackVideo = scrapedVirals.getOrNull(i)
                val fallbackWeb = webTrends.getOrNull(i)
                val url = o.optString("sourceUrl", "").trim()
                    .ifBlank { fallbackVideo?.url ?: fallbackWeb?.url ?: "" }
                val views = o.optLong("realViews", 0L).let { if (it > 0) it else (fallbackVideo?.views ?: 0L) }
                val likes = o.optLong("realLikes", 0L).let { if (it > 0) it else (fallbackVideo?.likes ?: 0L) }
                out.add(
                    GlobalHit(
                        id = "gh_${now}_$i",
                        sourceConcept = o.optString("sourceConcept", "Global Viral Fikir").trim(),
                        whyViral = o.optString("whyViral", "").trim(),
                        coverText = o.optString("coverText", "12 SN GLOBAL").trim(),
                        hook = o.optString("hook", "").trim(),
                        script = script,
                        loopNote = o.optString("loopNote", "").trim(),
                        pinnedComment = o.optString("pinnedComment", "").trim(),
                        sourceUrl = url,
                        realViews = views,
                        realLikes = likes,
                        isRealData = true
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseSingleCardJson(raw: String): ScriptCard {
        val now = System.currentTimeMillis()
        return try {
            val start = raw.indexOf('{')
            val end = raw.lastIndexOf('}')
            if (start == -1 || end <= start) {
                return ScriptCard("clone_$now", StudioCategory.GLOBAL.id, "Klonlanan Kanca", "KLON VİDEO", raw.take(360), "Keskin bitiş yap.", "Düşünceni yoruma yaz")
            }
            val o = JSONObject(raw.substring(start, end + 1))
            ScriptCard(
                id = "clone_$now",
                categoryId = StudioCategory.GLOBAL.id,
                hook = o.optString("hook", "").trim(),
                coverText = o.optString("coverText", "KLON KANCA").trim(),
                script = o.optString("script", raw.take(320)).trim(),
                loopNote = o.optString("loopNote", "").trim(),
                pinnedComment = o.optString("pinnedComment", "").trim()
            )
        } catch (_: Exception) {
            ScriptCard("clone_$now", StudioCategory.GLOBAL.id, "Klonlanan Kanca", "KLON VİDEO", raw.take(360), "Keskin bitiş yap.", "Düşünceni yoruma yaz")
        }
    }

    private fun parseCardsFromJson(raw: String, categoryId: String): List<ScriptCard> {
        return try {
            val start = raw.indexOf('[')
            val end = raw.lastIndexOf(']')
            if (start == -1 || end <= start) return emptyList()
            val arr = JSONArray(raw.substring(start, end + 1))
            val now = System.currentTimeMillis()
            val out = mutableListOf<ScriptCard>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val script = o.optString("script", "").trim()
                if (script.isBlank()) continue
                out.add(
                    ScriptCard(
                        id = "ai_${now}_$i",
                        categoryId = categoryId,
                        hook = o.optString("hook", "").trim(),
                        coverText = o.optString("coverText", "").trim().ifBlank { "12 SN KANCA" },
                        script = script,
                        loopNote = o.optString("loopNote", "").trim(),
                        pinnedComment = o.optString("pinnedComment", "").trim()
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }
}
