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

object BrainEngine {

    suspend fun chatWithManager(
        ctx: Context,
        config: BrainConfig,
        tiktokReport: XrayReport?,
        instaReport: XrayReport?,
        history: List<ChatMessage>,
        userMessage: String,
        mediaUri: Uri?
    ): Result<String> = withContext(Dispatchers.IO) {
        val tiktokInfo = if (tiktokReport != null && (tiktokReport.summary.isNotBlank() || tiktokReport.viralScore > 0)) {
            "TikTok (${config.tiktokHandle.ifBlank { tiktokReport.handle }}): Skor ${tiktokReport.viralScore}/100, Etkileşim %${"%.1f".format(tiktokReport.engagementRate)}, Özet: ${tiktokReport.summary.take(220)}"
        } else {
            "TikTok (${config.tiktokHandle.ifBlank { "Belirtilmedi" }}): Henüz röntgen yok."
        }

        val instaInfo = if (instaReport != null && (instaReport.summary.isNotBlank() || instaReport.viralScore > 0)) {
            "Instagram (${config.instagramHandle.ifBlank { instaReport.handle }}): Skor ${instaReport.viralScore}/100, Etkileşim %${"%.1f".format(instaReport.engagementRate)}, Özet: ${instaReport.summary.take(220)}"
        } else {
            "Instagram (${config.instagramHandle.ifBlank { "Belirtilmedi" }}): Henüz röntgen yok."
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
                    mediaNote = "Kullanıcı bir VİDEO ekledi. Videonun ilk 2 saniyesini, ses tonunu, ışığını, kadrajını, temposunu ve bitişini inceleyip tutar mı/tutmaz mı, neresi eksik ve nasıl düzeltilir net söyle."
                } else {
                    val frames = extractVideoFramesBase64(ctx, mediaUri)
                    frames.forEach { mediaParts.add("image/jpeg" to it) }
                    mediaNote = "Kullanıcı büyük bir video ekledi, videonun kritik saniyelerinden ${frames.size} kare çıkarıldı. Görsel akış, kadraj, ışık ve kapak/yazı yerleşimi açısından eksikleri ve tutma potansiyelini net yorumla."
                }
            } else {
                encodeUriToBase64Jpeg(ctx, mediaUri)?.let {
                    mediaParts.add("image/jpeg" to it)
                    mediaNote = "Kullanıcı bir GÖRSEL / EKRAN GÖRÜNTÜSÜ ekledi. İçindeki sayıları, başlıkları ve detayları okuyup doğrudan aksiyona dönük yorum yap."
                }
            }
        }

        val prompt = """
Sen kullanıcının özel TikTok ve Instagram Sosyal Medya Yöneticisi, içerik stratejisti ve büyüme koçusun.
Kullanıcıyla birebir, samimi, net, lafı dolandırmayan, gerçekçi ve çözüm odaklı Türkçe konuş.

KULLANICI PROFİL BİLGİLERİ:
- Viral DNA: ${config.viralDna}
- $tiktokInfo
- $instaInfo

KURALLAR:
1. Boş motivasyon, uzun süslü girişler veya robotik kalıplar yazma; doğrudan işe yarayan strateji, kanca, kurgu veya büyüme önerisi ver.
2. Kullanıcı istemedikçe rastgele yorum paketi üretme.
3. Kesin gelecek kehaneti veya fal iddiası kullanma; kullanıcının doğal konuşma dili ve 10-15 sn (25-42 kelime) kısa video ritmine sadık kal.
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
            callAi(config, prompt, useGoogleSearch = false)
        }
    }

    suspend fun analyzeProfileScreenshots(
        ctx: Context,
        config: BrainConfig,
        platform: String,
        handle: String,
        uris: List<Uri>,
        extraNote: String
    ): Result<XrayReport> = withContext(Dispatchers.IO) {
        val base64List = uris.take(4).mapNotNull { encodeUriToBase64Jpeg(ctx, it) }
        if (base64List.isEmpty() && handle.isBlank() && extraNote.isBlank()) {
            return@withContext Result.failure(Exception("En az 1 profil/istatistik ekran görüntüsü seç veya bilgi yaz."))
        }

        val prompt = """
Sen profesyonel bir $platform büyüme analisti ve veri stratejistisin.
Sana verilen ekran görüntülerindeki (profil ızgarası, takipçi sayısı, video izlenmeleri, beğeniler, yorumlar, kaydetme/paylaşım sayıları, kapak başlıkları) TÜM sayısal verileri tek tek oku ve gerçek ortalama değerleri çıkar.

PLATFORM: $platform
HESAP: ${handle.ifBlank { "Belirtilmedi" }}
MEVCUT VİRAL DNA: ${config.viralDna}
EK NOT: ${extraNote.ifBlank { "Yok" }}

GÖREVİN:
1. Ekranda görünen takipçi sayısını ve son videoların ortalama izlenme, beğeni, yorum, kaydetme/paylaşım sayılarını tam sayı (integer) olarak çıkar (görünmeyenleri mantıklı 0 bırak).
2. Kanca gücünü (hookScore: 1-100), elde tutma/izlenme gücünü (retentionScore: 1-100) ve büyüme ivmesini (growthScore: 1-100) gerçekçi puanla.
3. Hangi videoların patladığını, hangilerinin neden düştüğünü, güncellenmiş Viral DNA'yı ve bugün ilk çekilecek videoyu yaz.

Yanıtını SADECE geçerli bir JSON objesi olarak ver (markdown bloğu veya ekstra metin yazma):
{
  "followers": 1200,
  "avgViews": 15400,
  "avgLikes": 820,
  "avgComments": 45,
  "avgSaves": 190,
  "hookScore": 84,
  "retentionScore": 78,
  "growthScore": 82,
  "summary": "Genel profil ve sayısal röntgen (3-4 net cümle)",
  "whatWorked": "Tutan videoların ortak formülü",
  "whatFailed": "Düşen videolardaki temel hata",
  "dnaPatch": "Güncel kısa Viral DNA formülü",
  "nextAction": "Bugün ilk çekilmesi gereken 10-15 sn video fikri"
}
        """.trimIndent()

        val rawRes = if (base64List.isNotEmpty()) {
            callGeminiMedia(config, prompt, base64List.map { "image/jpeg" to it })
        } else {
            callAi(config, prompt, useGoogleSearch = false)
        }

        if (rawRes.isFailure) {
            return@withContext Result.failure(rawRes.exceptionOrNull() ?: Exception("Röntgen çıkarılamadı."))
        }

        val text = rawRes.getOrNull().orEmpty()
        val report = parseXrayJson(text, platform, handle)
        Result.success(report)
    }

    suspend fun huntGlobalVirals(
        config: BrainConfig,
        platform: String,
        customQuery: String,
        xraySummary: String
    ): Result<List<GlobalHit>> = withContext(Dispatchers.IO) {
        val focus = if (customQuery.isBlank()) {
            "Kullanıcının Viral DNA'sı ve profil röntgeniyle birebir örtüşen, yurt dışında (ABD, Avrupa, Latin Amerika TikTok/Reels/Shorts) şu an milyonlarca izlenen 4 farklı kısa video konsepti bul."
        } else {
            "Şu konuya odaklanarak dünyada viral olmuş 4 kısa video konsepti bul: $customQuery"
        }

        val prompt = """
Sen global viral avcısı ve 10-15 saniyelik kısa video stratejistisin.
Güncel global TikTok, Instagram Reels ve YouTube Shorts trendlerinden yararlanarak kullanıcının tarzına tam uyan 4 adet "Bunu Hemen Çek" kartı çıkar.

HEDEF PLATFORM: $platform
KULLANICI VİRAL DNA'SI: ${config.viralDna}
PROFİL RÖNTGENİ ÖZETİ: ${xraySummary.ifBlank { "Henüz röntgen yok, Viral DNA'yı baz al." }}
ARAMA ODAĞI: $focus

ZORUNLU KURALLAR:
1. Her 'script' (Türkçe çekim metni) TAM 25 ile 42 kelime arasında olmalı (10-15 saniye).
2. Doğal, samimi, akıcı Türkçe yaz; gereksiz süslü edebiyat, fal/kehanet iddiası veya canlı yayın daveti koyma.
3. İlk cümle (hook) 0-2 saniyede izleyiciyi durdurmalı.
4. SADECE geçerli bir JSON dizisi (array) döndür. Açıklama veya markdown bloğu ekleme.

JSON ŞEMASI:
[
  {
    "sourceConcept": "Dünyada tutan orijinal konsept / trend başlığı",
    "whyViral": "Neden milyonlarca izlendi ve bu profilde neden tutar (1-2 kısa cümle)",
    "coverText": "EKRANA YAZILACAK 3-4 KELİME",
    "hook": "0-2 sn Türkçe kanca cümlesi",
    "script": "25-42 kelimelik doğal Türkçe çekim metni",
    "loopNote": "Başa saran loop veya ani bitiş notu",
    "pinnedComment": "Yorum patlatan kısa sabit yorum"
  }
]
        """.trimIndent()

        val rawRes = callAi(config, prompt, useGoogleSearch = false)
        if (rawRes.isFailure) {
            return@withContext Result.failure(rawRes.exceptionOrNull() ?: Exception("Global av başarısız."))
        }

        val hits = parseGlobalHitsJson(rawRes.getOrNull().orEmpty())
        if (hits.isEmpty()) {
            Result.failure(Exception("Global sonuçlar ayrıştırılamadı, tekrar dene."))
        } else {
            Result.success(hits)
        }
    }

    suspend fun cloneFromLink(
        config: BrainConfig,
        linkOrDesc: String
    ): Result<ScriptCard> = withContext(Dispatchers.IO) {
        val prompt = """
Aşağıdaki TikTok / Instagram Reels linkini veya video açıklamasını incele.
İçindeki kanca yapısını, merak boşluğunu ve izlenme psikolojisini çöz; kullanıcının kendi tarzına ve Viral DNA'sına uygun, yepyeni bir 10-15 saniyelik (25-42 kelime) Türkçe çekim kartına dönüştür.

GİRDİ (LİNK VEYA VİDEO ÖZETİ): $linkOrDesc
KULLANICI VİRAL DNA'SI: ${config.viralDna}

KURALLAR:
- 25-42 kelime arası doğal Türkçe konuşma dili.
- Gelecek kehaneti, fal iddiası veya canlı yayın bahsi yok.
- SADECE geçerli tek bir JSON objesi döndür:
{
  "hook": "0-2 sn kanca",
  "coverText": "EKRAN BAŞLIĞI 3-4 KELİME",
  "script": "25-42 kelimelik doğal Türkçe çekim metni",
  "loopNote": "Döngü / bitiş notu",
  "pinnedComment": "Sabit yorum önerisi"
}
        """.trimIndent()

        val rawRes = callAi(config, prompt, useGoogleSearch = false)
        if (rawRes.isFailure) {
            return@withContext Result.failure(rawRes.exceptionOrNull() ?: Exception("Link klonlanamadı."))
        }

        val text = rawRes.getOrNull().orEmpty()
        val card = parseSingleCardJson(text)
        Result.success(card)
    }

    suspend fun generateScripts(
        config: BrainConfig,
        category: StudioCategory,
        extraTopic: String
    ): Result<List<ScriptCard>> = withContext(Dispatchers.IO) {
        val topicLine = if (extraTopic.isBlank()) {
            "Kullanıcı özel konu girmedi; bu kategoride en şaşırtıcı, en yüksek kaydetme ve paylaşım getirecek 5 farklı fikir seç."
        } else {
            "Özel odak/istek: $extraTopic"
        }

        val prompt = """
Sen KancaStüdyo PRO'nun içindeki üst düzey kısa video stratejisti ve kişisel yapay zekasın.
Aşağıdaki kurallara SIKI SIKIYA uyarak 5 adet TikTok / Instagram Reels çekim kartı üret.

KATEGORİ: ${category.fullTitle}
KATEGORİ ODAĞI: ${category.promptHint}
KULLANICININ VİRAL DNA'SI: ${config.viralDna}
$topicLine

ZORUNLU KURALLAR:
1. Her 'script' (okunacak metin) TAM 25 ile 42 kelime arasında olmalı (10-15 saniye konuşma süresi). Asla uzatma.
2. Doğal, samimi, konuşma dilinde Türkçe yaz. Gereksiz noktalama ve süslü edebiyat kullanma.
3. İlk cümle (hook) 0-2 saniyede izleyiciyi ekranda kilitlemeli.
4. Kesin gelecek kehaneti, fal iddiası, canlı yayın/jeton daveti veya boş klişe YAZMA.
5. Global viral psikolojiyi (merak boşluğu, beklenmedik tespit, kaydedilebilir pratik bilgi, döngü bitiş) kullan.
6. Yanıtını SADECE geçerli bir JSON dizisi (array) olarak ver. Açıklama veya markdown bloğu ekleme.

JSON ŞEMASI:
[
  {
    "hook": "0-2 saniye ilk kanca cümlesi",
    "coverText": "EKRANA YAZILACAK 3-4 KELİME",
    "script": "25-42 kelimelik doğal okuma metni",
    "loopNote": "Döngü veya keskin bitiş notu (1 kısa cümle)",
    "pinnedComment": "Yorum tetikleyen kısa sabit yorum"
  }
]
        """.trimIndent()

        val rawRes = callAi(config, prompt, useGoogleSearch = false)
        if (rawRes.isFailure) return@withContext Result.failure(rawRes.exceptionOrNull() ?: Exception("Bilinmeyen hata"))

        val text = rawRes.getOrNull().orEmpty()
        val parsed = parseCardsFromJson(text, category.id)
        if (parsed.isNotEmpty()) {
            Result.success(parsed)
        } else {
            Result.success(
                listOf(
                    ScriptCard(
                        id = "ai_raw_${System.currentTimeMillis()}",
                        categoryId = category.id,
                        hook = "Üretilen Yeni Metin",
                        coverText = category.shortLabel.uppercase(),
                        script = text.take(360),
                        loopNote = "Keskin bitişle videoyu kapat.",
                        pinnedComment = "Düşünceni yoruma bırak"
                    )
                )
            )
        }
    }

    suspend fun generateBroadcast(config: BrainConfig, refScript: String): Result<String> = withContext(Dispatchers.IO) {
        val prompt = """
Sen bir sosyal medya içerik asistanısın. Aşağıdaki 10-15 saniyelik kısa videoyu paylaşan içerik üreticisi için takipçilerine göndereceği 3 kısa duyuru metni yaz:
1) Instagram Yayın Kanalı / Telegram tek satırlık duyuru
2) Hikaye (Story) merak uyandıran davet metni
3) Birebir takipçi mesajı ({isim} yer tutuculu, samimi, spam gibi durmayan)

Kurallar: Doğal Türkçe, kısa ve net, canlı yayın/jeton bahsi olmasın, emoji abartma.
Referans video metni: ${refScript.ifBlank { "Su enerjisi, nazar farkındalığı ve 12 saniyelik şaşırtıcı tespit videosu" }}
        """.trimIndent()
        callAi(config, prompt, useGoogleSearch = false)
    }

    suspend fun testConnection(config: BrainConfig): Result<String> =
        callAi(config, "Sadece şu iki kelimeyi yaz: STÜDYO HAZIR", useGoogleSearch = false)

    private suspend fun callGeminiMedia(
        config: BrainConfig,
        prompt: String,
        mediaParts: List<Pair<String, String>>
    ): Result<String> = withContext(Dispatchers.IO) {
        val keys = parseKeys(config.geminiKeys)
        if (keys.isEmpty()) {
            return@withContext Result.failure(Exception("Görsel/video analizi için Beyin sekmesine en az 1 Gemini API anahtarı girmelisin."))
        }
        val primary = config.geminiModel.trim().ifEmpty { "gemini-2.5-flash" }.removePrefix("models/")
        var lastErr = "Medya analizi başarısız."

        for (key in keys) {
            val models = listOf(primary, "gemini-flash-latest", "gemini-flash-lite-latest").distinct()
            for (m in models) {
                val (code, body) = postGemini(key, m, prompt, mediaParts, useGoogleSearch = false)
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

    private suspend fun callAi(
        config: BrainConfig,
        prompt: String,
        useGoogleSearch: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        val keys = parseKeys(config.geminiKeys)
        val primary = config.geminiModel.trim().ifEmpty { "gemini-2.5-flash" }.removePrefix("models/")
        var lastErr = "API anahtarı girilmemiş. Beyin sekmesinden Gemini veya Groq anahtarı ekle."

        for (key in keys) {
            val models = listOf(primary, "gemini-flash-latest", "gemini-flash-lite-latest").distinct()
            for (m in models) {
                val (code, body) = postGemini(key, m, prompt, emptyList(), useGoogleSearch = useGoogleSearch)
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
        mediaParts: List<Pair<String, String>>,
        useGoogleSearch: Boolean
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
                        JSONObject()
                            .put("mime_type", mime)
                            .put("data", b64)
                    )
                )
            }
            val payload = JSONObject().put(
                "contents",
                JSONArray().put(JSONObject().put("parts", parts))
            )
            if (useGoogleSearch) {
                payload.put(
                    "tools",
                    JSONArray().put(JSONObject().put("google_search", JSONObject()))
                )
            }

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
                .put("temperature", 0.75)
                .put(
                    "messages",
                    JSONArray().put(
                        JSONObject().put("role", "user").put("content", prompt)
                    )
                )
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
            } else {
                rawBitmap
            }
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
            val rawBitmap = ctx.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null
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
            val points = listOf(0.08, 0.32, 0.60, 0.88)
            for (p in points) {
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
            val parts = JSONObject(body)
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            buildString {
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        append(parts.optJSONObject(i)?.optString("text", "") ?: "")
                    }
                }
            }.trim()
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractGroqText(body: String): String {
        return try {
            JSONObject(body)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content", "")
                ?.trim() ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractError(body: String): String {
        return try {
            JSONObject(body).optJSONObject("error")?.optString("message")?.ifBlank { body } ?: body
        } catch (_: Exception) {
            body
        }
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
            val aiHook = o.optInt("hookScore", 0)
            val aiRet = o.optInt("retentionScore", 0)
            val aiGrowth = o.optInt("growthScore", 0)

            val calc = MetricsCalculator.compute(
                platform = platform,
                followers = followers,
                avgViews = avgViews,
                avgLikes = avgLikes,
                avgComments = avgComments,
                avgSaves = avgSaves,
                aiHook = aiHook,
                aiRetention = aiRet,
                aiGrowth = aiGrowth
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
                updatedAt = now
            )
        } catch (_: Exception) {
            XrayReport(platform = platform, handle = handle, summary = raw.take(600), updatedAt = now)
        }
    }

    private fun parseGlobalHitsJson(raw: String): List<GlobalHit> {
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
                out.add(
                    GlobalHit(
                        id = "gh_${now}_$i",
                        sourceConcept = o.optString("sourceConcept", "Global Viral Fikir").trim(),
                        whyViral = o.optString("whyViral", "").trim(),
                        coverText = o.optString("coverText", "12 SN GLOBAL").trim(),
                        hook = o.optString("hook", "").trim(),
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

    private fun parseSingleCardJson(raw: String): ScriptCard {
        val now = System.currentTimeMillis()
        return try {
            val start = raw.indexOf('{')
            val end = raw.lastIndexOf('}')
            if (start == -1 || end <= start) {
                return ScriptCard(
                    id = "clone_$now",
                    categoryId = StudioCategory.GLOBAL.id,
                    hook = "Klonlanan Kanca",
                    coverText = "KLON VİDEO",
                    script = raw.take(360),
                    loopNote = "Keskin bitiş yap.",
                    pinnedComment = "Düşünceni yoruma yaz"
                )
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
            ScriptCard(
                id = "clone_$now",
                categoryId = StudioCategory.GLOBAL.id,
                hook = "Klonlanan Kanca",
                coverText = "KLON VİDEO",
                script = raw.take(360),
                loopNote = "Keskin bitiş yap.",
                pinnedComment = "Düşünceni yoruma yaz"
            )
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
