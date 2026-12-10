package com.bookintok.api.isbn

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpStatusCode
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.client.RestClientResponseException
import java.time.Duration

/** A book as a public catalog describes it. */
data class CatalogBook(
    val title: String,
    val authors: List<String>,
    val description: String?,
    /** ISO 639-1 code, such as "es". */
    val languageCode: String?,
    /** Cover images to try, best first. */
    val coverUrls: List<String>,
)

/** Where book data comes from. Tests replace it so they never call the internet. */
interface BookCatalogSource {
    fun find(isbn: String): CatalogBook?

    fun download(url: String): ByteArray?
}

/**
 * Open Library is free and needs no key. Google Books knows more Spanish editions but no longer
 * serves anonymous requests, so it is asked first only when an API key is configured.
 * Covers come from Open Library (larger) or else Google's thumbnail.
 */
@Component
@Profile("!test")
class RemoteBookCatalogSource(
    @Value("\${bookintok.isbn.google-api-key:}") private val googleApiKey: String,
) : BookCatalogSource {

    private val log = LoggerFactory.getLogger(javaClass)

    private val http = RestClient.builder()
        .requestFactory(
            SimpleClientHttpRequestFactory().apply {
                setConnectTimeout(Duration.ofSeconds(4))
                setReadTimeout(Duration.ofSeconds(8))
            },
        )
        .defaultHeader("User-Agent", "BookinTok/1.0")
        .build()

    override fun find(isbn: String): CatalogBook? {
        val openLibraryCover = "https://covers.openlibrary.org/b/isbn/$isbn-L.jpg?default=false"
        val found = (if (googleApiKey.isNotBlank()) fromGoogle(isbn) else null) ?: fromOpenLibrary(isbn) ?: return null
        return found.copy(coverUrls = listOf(openLibraryCover) + found.coverUrls)
    }

    override fun download(url: String): ByteArray? = safely(url) {
        http.get().uri(url).retrieve()
            .onStatus(HttpStatusCode::isError) { _, _ -> }
            .toEntity(ByteArray::class.java)
            .takeIf { it.statusCode.is2xxSuccessful }?.body
    }

    private fun fromGoogle(isbn: String): CatalogBook? {
        val url = "https://www.googleapis.com/books/v1/volumes?q=isbn:$isbn&maxResults=1&key=$googleApiKey"
        val info = safely("Google Books") {
            http.get().uri(url).retrieve().body(GoogleVolumes::class.java)
        }?.items?.firstOrNull()?.volumeInfo ?: return null
        val title = info.title?.takeIf { it.isNotBlank() } ?: return null
        val thumbnail = (info.imageLinks?.get("thumbnail") ?: info.imageLinks?.get("smallThumbnail"))
            ?.replaceFirst("http://", "https://")
            ?.replace("&edge=curl", "")
        return CatalogBook(title, info.authors.orEmpty(), info.description, info.language, listOfNotNull(thumbnail))
    }

    private fun fromOpenLibrary(isbn: String): CatalogBook? {
        val url = "https://openlibrary.org/api/books?bibkeys=ISBN:$isbn&format=json&jscmd=data"
        val book = safely("Open Library") {
            http.get().uri(url).retrieve().body(object : ParameterizedTypeReference<Map<String, OpenLibraryBook>>() {})
        }?.values?.firstOrNull() ?: return null
        val title = book.title?.takeIf { it.isNotBlank() } ?: return null
        // The edition record has what the summary lacks: language and sometimes a description
        val edition = safely("Open Library edition") {
            http.get().uri("https://openlibrary.org/isbn/$isbn.json").retrieve().body(OpenLibraryEdition::class.java)
        }
        val language = edition?.languages?.firstOrNull()?.key?.substringAfterLast('/')?.let(OPEN_LIBRARY_LANGUAGES::get)
        val description = when (val value = edition?.description) {
            is String -> value
            is Map<*, *> -> value["value"] as? String
            else -> null
        }
        return CatalogBook(title, book.authors.orEmpty().mapNotNull { it.name }, description, language, emptyList())
    }

    /** A catalog being down or slow must not break the request: it just finds nothing. */
    private fun <T> safely(what: String, call: () -> T?): T? = try {
        call()
    } catch (e: RestClientResponseException) {
        if (e.statusCode.value() != 404) log.warn("Book catalog request failed ({}): HTTP {}", what, e.statusCode.value())
        null
    } catch (e: RestClientException) {
        log.warn("Book catalog request failed ({}): {}", what, e.message)
        null
    }

    companion object {
        /** Open Library uses ISO 639-2 codes; the app knows these languages by their ISO 639-1 code. */
        private val OPEN_LIBRARY_LANGUAGES = mapOf(
            "spa" to "es", "eng" to "en", "chi" to "zh", "zho" to "zh", "hin" to "hi", "ara" to "ar",
            "fre" to "fr", "fra" to "fr", "ben" to "bn", "por" to "pt", "rus" to "ru", "urd" to "ur",
            "cat" to "ca", "glg" to "gl", "baq" to "eu", "ger" to "de", "ita" to "it",
        )
    }
}

internal data class GoogleVolumes(val items: List<GoogleVolume>? = null)

internal data class GoogleVolume(val volumeInfo: GoogleVolumeInfo? = null)

internal data class GoogleVolumeInfo(
    val title: String? = null,
    val authors: List<String>? = null,
    val description: String? = null,
    val language: String? = null,
    val imageLinks: Map<String, String>? = null,
)

internal data class OpenLibraryBook(val title: String? = null, val authors: List<OpenLibraryAuthor>? = null)

internal data class OpenLibraryAuthor(val name: String? = null)

internal data class OpenLibraryEdition(val languages: List<OpenLibraryKey>? = null, val description: Any? = null)

internal data class OpenLibraryKey(val key: String? = null)
