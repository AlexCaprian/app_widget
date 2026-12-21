package com.alex.widgets.gospel

import android.text.Html
import android.util.Log
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet6Address
import java.util.concurrent.TimeUnit
import java.time.LocalDate

/** O Evangelho do dia, como aparece na Liturgia Diária da Canção Nova. */
data class Gospel(
    /** Dia a que se refere (yyyy-MM-dd), para saber quando buscar de novo. */
    val date: String,
    /** Ex.: "3ª Semana do Advento | Sábado". */
    val dayTitle: String,
    /** Ex.: "Roxo". */
    val liturgicalColor: String,
    /** Ex.: "Lc 1,5-25". */
    val reference: String,
    /** Primeiro versículo, para a prévia. */
    val firstVerse: String,
    /** Link da liturgia do dia, aberto ao tocar no widget. */
    val url: String,
) {
    /** "Lc 1,5-25" vira "Lucas 1,5-25". */
    val referenceFull: String
        get() {
            val abbr = reference.substringBefore(' ')
            val book = BOOKS[abbr] ?: return reference
            return book + reference.removePrefix(abbr)
        }

    companion object {
        private val BOOKS = mapOf("Mt" to "Mateus", "Mc" to "Marcos", "Lc" to "Lucas", "Jo" to "João")
    }
}

/**
 * Lê a página da Liturgia Diária (HTML) e tira só o Evangelho.
 * Sem biblioteca extra: expressões regulares sobre o HTML, para o app continuar leve.
 * Se o site mudar o layout, a busca falha e o widget mostra o último Evangelho salvo.
 */
object GospelApi {
    const val HOME_URL = "https://liturgia.cancaonova.com/pb/"

    fun fetch(): Gospel? = try {
        val html = download(HOME_URL)
        if (html == null) null else parse(html).also {
            if (it == null) Log.w(TAG, "Página baixada (${html.length} chars), mas o Evangelho não foi achado")
            else Log.i(TAG, "Evangelho de ${it.date}: ${it.reference}")
        }
    } catch (e: Throwable) {
        Log.w(TAG, "Falha ao buscar o Evangelho", e)
        null
    }

    private const val TAG = "Evangelho"

    /**
     * Cliente HTTP com IPv4 primeiro: em redes onde o IPv6 não funciona, o site (que tem vários
     * endereços IPv6) fazia a conexão esperar minutos antes de tentar o IPv4.
     */
    private val client by lazy {
        OkHttpClient.Builder()
            .dns(object : Dns {
                override fun lookup(hostname: String) = Dns.SYSTEM.lookup(hostname).sortedBy { it is Inet6Address }
            })
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private fun download(address: String): String? {
        val request = Request.Builder().url(address).header("User-Agent", "Mozilla/5.0 (Linux; Android) MeusWidgets").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "HTTP ${response.code}")
                return null
            }
            return response.body?.string()
        }
    }

    /**
     * Acha os pedaços com indexOf (busca linear), não com regex: o regex do Android pode travar
     * ou estourar a pilha num HTML grande como este.
     */
    fun parse(html: String): Gospel? {
        val li = html.indexOf("""<li id="evangelho">""")
        if (li < 0) return null
        val tab = between(html, "href=\"#", "\"", li) ?: return null // ex.: liturgia-4
        val reference = between(html, """<div class="referencia">""", "</div>", li)?.let(::clean) ?: return null

        // Texto do Evangelho: a aba dele vai até a próxima aba (ou até o fim).
        val start = html.indexOf("""<div id="$tab" class="tab-pane""")
        val block = if (start < 0) "" else {
            val next = html.indexOf("""<div id="liturgia-""", start + 10)
            html.substring(start, if (next > 0) next else html.length)
        }

        return Gospel(
            date = LocalDate.now().toString(),
            dayTitle = between(html, """<h1 class="entry-title">""", "</h1>")?.let(::clean).orEmpty(),
            liturgicalColor = between(html, "Cor Lit", "<")?.substringAfter(":")?.let(::clean).orEmpty(),
            reference = reference,
            firstVerse = firstVerse(block),
            url = between(html, """<meta property="og:url" content="""", "\"") ?: HOME_URL,
        )
    }

    /** O primeiro parágrafo que começa com o número do versículo em negrito: <p ...><strong>5</strong> texto</p>. */
    private fun firstVerse(block: String): String {
        var from = 0
        while (true) {
            val strong = block.indexOf("<strong>", from)
            if (strong < 0) return ""
            val close = block.indexOf("</strong>", strong)
            if (close < 0) return ""
            val inside = block.substring(strong + 8, close).trim()
            if (inside.isNotEmpty() && inside.all { it.isDigit() }) {
                // Termina no fim do parágrafo ou no número do próximo versículo, o que vier antes.
                val endP = block.indexOf("</p>", close).let { if (it < 0) block.length else it }
                val nextVerse = block.indexOf("<strong>", close).let { if (it < 0) block.length else it }
                val end = minOf(endP, nextVerse)
                return clean(block.substring(close + 9, end))
            }
            from = close
        }
    }

    /** O texto entre [start] e [end], procurando a partir de [from]. */
    private fun between(text: String, start: String, end: String, from: Int = 0): String? {
        val a = text.indexOf(start, from)
        if (a < 0) return null
        val b = text.indexOf(end, a + start.length)
        if (b < 0) return null
        return text.substring(a + start.length, b)
    }

    /** Tira as tags e converte &ccedil; e afins em letras. */
    private fun clean(fragment: String): String =
        Html.fromHtml(fragment, Html.FROM_HTML_MODE_LEGACY).toString()
            .split(' ', '\n', '\t', '\u00A0').filter { it.isNotEmpty() }.joinToString(" ")

    /** Cor para a faixa lateral, a partir do nome da cor litúrgica. */
    fun colorOf(name: String): Int = when {
        name.contains("roxo", true) -> 0xFF7B1FA2.toInt()
        name.contains("verde", true) -> 0xFF2E7D32.toInt()
        name.contains("vermelh", true) -> 0xFFC62828.toInt()
        name.contains("rosa", true) || name.contains("róseo", true) -> 0xFFEC407A.toInt()
        name.contains("branc", true) -> 0xFFF5F5F5.toInt()
        name.contains("preto", true) -> 0xFF212121.toInt()
        else -> 0xFF9E9E9E.toInt()
    }
}
