package com.bookintok.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.bookintok.app.MainDispatcherRule
import com.bookintok.app.R
import com.bookintok.app.core.catalog.BookCatalog
import com.bookintok.app.core.catalog.Isbn
import com.bookintok.app.core.image.ImageCompressor
import com.bookintok.app.core.network.BookDto
import com.bookintok.app.core.network.BookRequest
import com.bookintok.app.core.network.BookSearch
import com.bookintok.app.core.network.IsbnBookDto
import com.bookintok.app.core.network.PageDto
import com.bookintok.app.data.BookRepository
import com.bookintok.app.ui.books.BookEditorViewModel
import com.bookintok.app.ui.books.PhotoState
import com.bookintok.app.ui.common.uiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BookEditorIsbnTest {
    @get:Rule
    val main = MainDispatcherRule()

    private class FakeCatalog(private val cover: ByteArray? = byteArrayOf(1, 2, 3)) : BookRepository {
        val lookups = mutableListOf<String>()

        override suspend fun lookupIsbn(isbn: String): IsbnBookDto? {
            lookups += isbn
            return if (isbn == "9780441172719") IsbnBookDto(isbn, "Dune", "Frank Herbert", "Spice.", "en") else null
        }

        override suspend fun isbnCover(isbn: String) = cover

        override suspend fun search(search: BookSearch, page: Int): PageDto<BookDto> = error("unused")
        override suspend fun book(id: Long): BookDto = error("unused")
        override suspend fun booksOf(uid: String): List<BookDto> = error("unused")
        override suspend fun save(id: Long?, request: BookRequest): BookDto = error("unused")
        override suspend fun delete(id: Long) = error("unused")
        override suspend fun uploadImage(id: Long, jpeg: ByteArray): BookDto = error("unused")
        override suspend fun deleteImage(id: Long) = error("unused")
    }

    private fun editor(books: BookRepository) =
        BookEditorViewModel(SavedStateHandle(), books, ImageCompressor(ApplicationProvider.getApplicationContext()))

    @Test
    fun `a found ISBN fills the form and uses the cover as the photo`() {
        val viewModel = editor(FakeCatalog())
        viewModel.update { it.copy(description = "My own words") }

        viewModel.lookupIsbn("0-441-17271-7")

        val state = viewModel.state.value
        assertEquals("Dune", state.form.title)
        assertEquals("Frank Herbert", state.form.author)
        assertEquals("My own words", state.form.description)
        assertEquals("Inglés", state.form.language)
        assertTrue(state.photo is PhotoState.Cover)
        assertEquals(uiText(R.string.editor_isbn_found_cover), state.isbnNotice)
    }

    @Test
    fun `without a cover the form is still filled in`() {
        val viewModel = editor(FakeCatalog(cover = null))
        viewModel.lookupIsbn("9780441172719")

        val state = viewModel.state.value
        assertEquals("Spice.", state.form.description)
        assertEquals(PhotoState.None, state.photo)
        assertEquals(uiText(R.string.editor_isbn_found), state.isbnNotice)
    }

    @Test
    fun `an invalid ISBN is caught before asking the server, and an unknown one leaves the form alone`() {
        val books = FakeCatalog()
        val viewModel = editor(books)

        viewModel.lookupIsbn("9780441172710")
        assertEquals(uiText(R.string.editor_isbn_invalid), viewModel.state.value.isbnNotice)
        assertTrue(books.lookups.isEmpty())

        viewModel.lookupIsbn("978-84-08-17217-8")
        assertEquals(uiText(R.string.editor_isbn_not_found), viewModel.state.value.isbnNotice)
        assertEquals("", viewModel.state.value.form.title)
    }

    @Test
    fun `ISBN rules and language codes`() {
        assertEquals("9780804429573", Isbn.normalize("080442957X"))
        assertNull(Isbn.normalize("4006381333931"))
        assertEquals("Español", BookCatalog.languageFor("es"))
        assertEquals("Chino mandarín", BookCatalog.languageFor("zh-CN"))
        assertNull(BookCatalog.languageFor("de"))
    }
}
