package com.kancastudyo.pro

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object BrainEngine {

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
KULLANICININ VİRAL DNA'SI: ${config.viralDna}$topicLine

ZORUNLU KURALLAR:
1. Her 'script' (okunacak metin) TAM 25 ile 42 kelime arasında olmalı (10-15 saniye konuşma süresi). Asla uzatma.
2. Doğal, samimi, konuşma dilinde Türkçe yaz. Teleprompterda rahat okunması için gereksiz noktalama ve süslü edebiyat kullanma.
3. İlk cümle (hook) 0-2 saniyede izleyiciyi ekranda kilitlemeli.
4. Kesin gelecek kehaneti, fal iddiası, canlı yayın/jeton daveti veya boş klişe YAZMA.
5. Global viral psikolojiyi (merak boşluğu, beklenmedik tespit, kaydedilebilir pratik bilgi, döngü bitiş) kullan.
6. Yanıtını SADECE geçerli bir JSON dizisi (array) olarak ver. Açıklama veya markdown bloğu ekleme.

JSON ŞEMASI:
[
  {
    "hook": "0-2 saniye ilk kanca cümlesi",
    "coverText": "EKRANA YAZILACAK 3-4 KELİME",
    "script": "25-42 kelimelik doğal teleprompter okuma metni",
    "loopNote": "Döngü veya keskin bitiş notu (1 kısa cümle)",
    "pinnedComment": "Yorum tetikleyen kısa sabit yorum"
  }
]
        """.trimIndent()

        val rawRes = callAi(config, prompt)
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
        callAi(config, prompt)
    }

    suspend fun testConnection(config: BrainConfig): Result<String> =
        callAi(config, "Sadece şu iki kelimeyi yaz: STÜDYO HAZIR")

    private suspend fun callAi(config: BrainConfig, prompt: String): Result<String> = withContext(Dispatchers.IO) {
        val keys = config.geminiKeys
            .split(Regex("[,;\\s\\n]+"))
            .map { it.trim() }
            .filter { it.length > 10 }
            .distinct()

        val primary = config.geminiModel.trim().ifEmpty { "gemini-2.5-flash" }.removePrefix("models/")
        var lastErr = "API anahtarı girilmemiş. Beyin & Ayarlar sekmesinden Gemini veya Groq anahtarı ekle."

        for (key in keys) {
            val models = listOf(primary, "gemini-flash-latest", "gemini-flash-lite-latest").distinct()
            for (m in models) {
                val (code, body) = postGemini(key, m, prompt)
                if (code in 200..299) {
                    val out = extractGeminiText(body)
                    if (out.isNotEmpty()) return@withContext Result.success(out)
                }
                lastErr = "Gemini ($code):${extractError(body)}"
                if (code == 401 || code == 403) break
                delay(300)
            }
        }

        val cleanGroq = config.groqKey.trim()
        if (cleanGroq.length > 10) {
            for (gm in listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant")) {
                val (code, body) = postGroq(cleanGroq, gm, prompt)
                if (code in 200..299) {
                    val out = extractGroqText(body)
                    if (out.isNotEmpty()) return@withContext Result.success(out)
                }
                lastErr = "Groq ($code):${extractError(body)}"
                delay(250)
            }
        }

        Result.failure(Exception(lastErr.take(200)))
    }

    private fun postGemini(apiKey: String, model: String, prompt: String): Pair<Int, String> {
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val payload = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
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
