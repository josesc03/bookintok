package com.bookintok.api.isbn

import com.bookintok.api.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import javax.imageio.ImageIO
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IsbnApiTest : IntegrationTest() {

    @Test
    fun `finds a book by its ISBN-10 and answers with the ISBN-13 and plain text`() {
        register("ana")
        getAs("ana", "/api/v1/isbn/0-441-17271-7").andExpect {
            status { isOk() }
            jsonPath("$.isbn") { value("9780441172719") }
            jsonPath("$.title") { value("Dune") }
            jsonPath("$.author") { value("Frank Herbert") }
            jsonPath("$.description") { value("Spice & sand.\n\nA classic.") }
            jsonPath("$.languageCode") { value("en") }
        }
    }

    @Test
    fun `an unknown ISBN is not found and an invalid one is rejected`() {
        register("ana")
        getAs("ana", "/api/v1/isbn/9788408172178").andExpect { status { isNotFound() } }
        getAs("ana", "/api/v1/isbn/9780441172718").andExpect { status { isUnprocessableContent() } }
        getAs("ana", "/api/v1/isbn/hello").andExpect { status { isUnprocessableContent() } }
    }

    @Test
    fun `the cover skips placeholder images and comes back as a JPEG`() {
        register("ana")
        val bytes = getAs("ana", "/api/v1/isbn/9780441172719/cover").andExpect {
            status { isOk() }
            content { contentType(MediaType.IMAGE_JPEG) }
        }.andReturn().response.contentAsByteArray
        val image = ImageIO.read(bytes.inputStream())
        assertEquals(300 to 450, image.width to image.height)
    }

    @Test
    fun `needs a signed-in user`() {
        getAs(null, "/api/v1/isbn/9780441172719").andExpect { status { isUnauthorized() } }
    }
}

class IsbnTest {

    @Test
    fun `accepts ISBN-13 and ISBN-10 with hyphens, including an X check digit`() {
        assertEquals("9780441172719", Isbn.normalize("978-0-441-17271-9"))
        assertEquals("9780441172719", Isbn.normalize("0441172717"))
        assertEquals("9780306406157", Isbn.normalize("0-306-40615-2"))
        assertEquals("9780804429573", Isbn.normalize("080442957x"))
    }

    @Test
    fun `rejects wrong check digits and barcodes that are not books`() {
        assertNull(Isbn.normalize("9780441172710"))
        assertNull(Isbn.normalize("0441172718"))
        assertNull(Isbn.normalize("4006381333931")) // a product EAN-13, not a book
        assertNull(Isbn.normalize(""))
    }

    @Test
    fun `removes edition notes and stray punctuation from titles`() {
        assertEquals("Cien años de soledad", IsbnLookupService.cleanTitle("Cien años de soledad. - 4. edición"))
        assertEquals("Dune", IsbnLookupService.cleanTitle("Dune /"))
        assertEquals("Dune", IsbnLookupService.cleanTitle("Dune, 2nd edition"))
        assertEquals("1984", IsbnLookupService.cleanTitle("1984"))
    }

    @Test
    fun `shortens long descriptions at a word`() {
        val text = "word ".repeat(600).trim()
        val short = IsbnLookupService.shorten(text)
        assert(short.length <= 2000 && short.endsWith("word..."))
    }
}
