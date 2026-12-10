package com.bookintok.api.isbn

import com.bookintok.api.common.BusinessRuleException
import com.bookintok.api.common.NotFoundException
import com.bookintok.api.image.ImageProcessor
import org.springframework.http.CacheControl
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Service
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.util.concurrent.TimeUnit

/** What the app needs to prefill the book form. The user can still change every field. */
data class IsbnBookResponse(
    val isbn: String,
    val title: String,
    val author: String?,
    val description: String?,
    /** ISO 639-1 code, such as "es". */
    val languageCode: String?,
)

@Service
class IsbnLookupService(private val source: BookCatalogSource) {

    /** Remembers recent lookups, as the cover request repeats the lookup right after it. */
    private val cache = object : LinkedHashMap<String, CatalogBook>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CatalogBook>) = size > CACHE_SIZE
    }

    fun lookup(rawIsbn: String): IsbnBookResponse {
        val isbn = validIsbn(rawIsbn)
        val book = find(isbn)
        return IsbnBookResponse(
            isbn = isbn,
            title = cleanTitle(book.title).take(MAX_TITLE),
            author = book.authors.joinToString(", ").trim().take(MAX_TITLE).ifEmpty { null },
            description = book.description?.let(::plainText)?.let(::shorten)?.ifEmpty { null },
            languageCode = book.languageCode?.take(2)?.lowercase(),
        )
    }

    /** The first cover that is a real image, normalised like uploaded photos. */
    fun cover(rawIsbn: String): ByteArray {
        val isbn = validIsbn(rawIsbn)
        return find(isbn).coverUrls.asSequence()
            .mapNotNull(source::download)
            .firstOrNull(::isUsableCover)
            ?.let { ImageProcessor.normalize(it) }
            ?: throw NotFoundException("Cover of ISBN", isbn)
    }

    private fun validIsbn(raw: String) = Isbn.normalize(raw) ?: throw BusinessRuleException("Not a valid ISBN")

    private fun find(isbn: String): CatalogBook {
        synchronized(cache) { cache[isbn] }?.let { return it }
        val book = source.find(isbn) ?: throw NotFoundException("ISBN", isbn)
        synchronized(cache) { cache[isbn] = book }
        return book
    }

    /**
     * Catalogs answer a missing cover with a tiny placeholder: anything that small is not a cover.
     * Only the header is read, so an oversized image is rejected without decoding it.
     */
    private fun isUsableCover(bytes: ByteArray): Boolean {
        val (width, height) = ImageProcessor.dimensions(bytes) ?: return false
        return width >= MIN_COVER_SIDE && height >= MIN_COVER_SIDE && width.toLong() * height <= ImageProcessor.MAX_PIXELS
    }

    companion object {
        private const val CACHE_SIZE = 500
        private const val MAX_TITLE = 255
        private const val MAX_DESCRIPTION = 2000
        private const val MIN_COVER_SIDE = 60

        private val EDITION_SUFFIX = Regex("(?i)[\\s.,;:/-]+\\d+\\s*(ª|a|st|nd|rd|th)?\\.?\\s*(ed\\.?|edición|edicion|edition)\\.?$")

        /** Library records sometimes add the edition to the title, as in "Dune. - 4. ed.". */
        fun cleanTitle(title: String): String =
            title.trim().replace(EDITION_SUFFIX, "").trimEnd(' ', '.', ',', ';', ':', '/', '-')

        /** Catalog descriptions may contain HTML tags and entities. */
        fun plainText(html: String): String = html
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</p>"), "\n\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
            .lines().joinToString("\n") { it.trim() }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()

        fun shorten(text: String): String {
            if (text.length <= MAX_DESCRIPTION) return text
            val cut = text.take(MAX_DESCRIPTION - 3)
            return cut.substring(0, cut.lastIndexOf(' ').takeIf { it > 0 } ?: cut.length).trimEnd() + "..."
        }
    }
}

@RestController
class IsbnController(private val isbn: IsbnLookupService) {

    /** Book data for an ISBN-10 or ISBN-13, to prefill the form when publishing a book. */
    @GetMapping("/api/v1/isbn/{isbn}")
    fun lookup(@PathVariable isbn: String): IsbnBookResponse = this.isbn.lookup(isbn)

    /**
     * The cover of the edition as a JPEG. The app downloads it and, if the user keeps it,
     * uploads it as the book photo, so the phone never talks to third-party catalogs.
     */
    @GetMapping("/api/v1/isbn/{isbn}/cover", produces = [MediaType.IMAGE_JPEG_VALUE])
    fun cover(@PathVariable isbn: String): ResponseEntity<ByteArray> = ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
        .body(this.isbn.cover(isbn))
}
