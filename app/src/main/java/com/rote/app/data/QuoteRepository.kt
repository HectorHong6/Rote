package com.rote.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

@Serializable
data class Quote(
    val theme: String,
    val author: String = "",
    val source: String = "",
    val translator: String? = null,
    val text: String
)

@Serializable
private data class QuoteFile(
    val version: Int = 1,
    val quotes: List<Quote> = emptyList()
)

class QuoteRepository(context: Context) {

    private val quotes: List<Quote> = load(context.applicationContext)

    val size: Int get() = quotes.size

    /** Picks a random index, avoiding [exclude] so consecutive cold starts differ. */
    fun randomIndex(exclude: Int?): Int {
        if (quotes.size <= 1) return 0
        var index: Int
        do {
            index = Random.nextInt(quotes.size)
        } while (index == exclude)
        return index
    }

    fun quoteAt(index: Int): Quote = quotes.getOrElse(index) { FALLBACK }

    /** Attribution line shown under the quote, e.g. "——《论语·学而》". */
    fun sourceLine(quote: Quote): String = buildString {
        append("——")
        if (quote.theme == "poetry") {
            append(quote.author)
            append(quote.source)
            quote.translator?.takeIf { it.isNotBlank() }?.let { append("，").append(it).append("译") }
        } else {
            append(quote.source)
        }
    }

    companion object {
        private val FALLBACK = Quote(
            theme = "classics",
            author = "孔子",
            source = "《论语·述而》",
            translator = null,
            text = "三人行，必有我师焉。"
        )

        private fun load(context: Context): List<Quote> = try {
            val raw = context.assets.open("quotes.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val parsed = Json { ignoreUnknownKeys = true }
                .decodeFromString<QuoteFile>(raw)
                .quotes
                .filter { it.text.isNotBlank() }
            parsed.ifEmpty { listOf(FALLBACK) }
        } catch (_: Exception) {
            listOf(FALLBACK)
        }
    }
}
