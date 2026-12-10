package com.bookintok.api.isbn

import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/** Replaces the real catalogs in tests: it knows one book, whose first cover URL is a placeholder. */
@Component
@Profile("test")
class FakeBookCatalogSource : BookCatalogSource {

    override fun find(isbn: String): CatalogBook? = if (isbn == DUNE_ISBN) {
        CatalogBook(
            title = "Dune",
            authors = listOf("Frank Herbert"),
            description = "<p>Spice &amp; sand.</p><p>A classic.</p>",
            languageCode = "en",
            coverUrls = listOf(PLACEHOLDER_URL, COVER_URL),
        )
    } else {
        null
    }

    override fun download(url: String): ByteArray? = when (url) {
        PLACEHOLDER_URL -> png(1, 1)
        COVER_URL -> png(300, 450)
        else -> null
    }

    private fun png(width: Int, height: Int): ByteArray = ByteArrayOutputStream().also {
        ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", it)
    }.toByteArray()

    companion object {
        const val DUNE_ISBN = "9780441172719"
        private const val PLACEHOLDER_URL = "test://placeholder.png"
        private const val COVER_URL = "test://cover.png"
    }
}
