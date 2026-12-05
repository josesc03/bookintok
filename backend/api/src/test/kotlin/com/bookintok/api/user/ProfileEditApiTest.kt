package com.bookintok.api.user

import com.bookintok.api.IntegrationTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.mock.web.MockMultipartFile
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.multipart
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.assertEquals

class ProfileEditApiTest : IntegrationTest() {

    @BeforeEach
    fun setUp() {
        register("alice")
        register("bob")
    }

    @Test
    fun `changes the display name at any time and removes it when empty`() {
        patchAs("alice", "/api/v1/users/me", """{"displayName": "Alice Reads"}""")
            .andExpect { status { isOk() }; jsonPath("$.displayName") { value("Alice Reads") } }
        patchAs("alice", "/api/v1/users/me", """{"displayName": "Alice"}""")
            .andExpect { status { isOk() }; jsonPath("$.displayName") { value("Alice") } }
        patchAs("alice", "/api/v1/users/me", """{"displayName": "  "}""")
            .andExpect { status { isOk() }; jsonPath("$.displayName") { doesNotExist() } }
    }

    @Test
    fun `the nickname can change once a week`() {
        getAs("alice", "/api/v1/users/me").andExpect { jsonPath("$.nicknameChangeAvailableAt") { doesNotExist() } }

        patchAs("alice", "/api/v1/users/me", """{"nickname": "alice_books"}""")
            .andExpect {
                status { isOk() }
                jsonPath("$.nickname") { value("alice_books") }
                jsonPath("$.nicknameChangeAvailableAt") { exists() }
            }
        getAs("bob", "/api/v1/users/alice").andExpect { jsonPath("$.nickname") { value("alice_books") } }

        // Too soon, even for a change of case only
        patchAs("alice", "/api/v1/users/me", """{"nickname": "Alice_Books"}""").andExpect { status { isUnprocessableContent() } }
        // Sending the same nickname is not a change, so other fields can still be saved
        patchAs("alice", "/api/v1/users/me", """{"nickname": "alice_books", "displayName": "Alice"}""")
            .andExpect { status { isOk() } }

        jdbc.update("UPDATE users SET nickname_changed_at = now() - interval '8 days' WHERE uid = 'alice'")
        patchAs("alice", "/api/v1/users/me", """{"nickname": "alice"}""").andExpect { status { isOk() } }
    }

    @Test
    fun `a nickname taken by someone else or invalid is rejected`() {
        patchAs("alice", "/api/v1/users/me", """{"nickname": "BOB"}""").andExpect { status { isConflict() } }
        patchAs("alice", "/api/v1/users/me", """{"nickname": "a!"}""")
            .andExpect { status { isBadRequest() }; jsonPath("$.errors.nickname") { exists() } }
        // Neither counts as a change
        patchAs("alice", "/api/v1/users/me", """{"nickname": "alice2"}""").andExpect { status { isOk() } }
    }

    @Test
    fun `uploads a square profile photo that others can see and replaces or removes it`() {
        val first = upload("alice", png(900, 600)).andExpect { status { isOk() } }.andReturn().response.contentAsString
        val url = imageUrlOf(first)

        val photo = ImageIO.read(ByteArrayInputStream(getAs(null, url).andExpect { status { isOk() } }.andReturn().response.contentAsByteArray))
        assertEquals(photo.width, photo.height)
        getAs("bob", "/api/v1/users/alice").andExpect { jsonPath("$.imageUrl") { value(url) } }

        val second = upload("alice", png(200, 200)).andReturn().response.contentAsString
        val newUrl = imageUrlOf(second)
        assert(newUrl != url) { "the URL changes so caches load the new photo" }

        deleteAs("alice", "/api/v1/users/me/image").andExpect { status { isNoContent() } }
        getAs("alice", "/api/v1/users/me").andExpect { jsonPath("$.imageUrl") { doesNotExist() } }
        getAs(null, "/api/v1/users/alice/image").andExpect { status { isNotFound() } }
    }

    @Test
    fun `rejects files that are not images`() {
        upload("alice", "not an image".toByteArray()).andExpect { status { isUnprocessableContent() } }
    }

    private fun upload(uid: String, bytes: ByteArray): ResultActionsDsl =
        mockMvc.multipart(HttpMethod.PUT, "/api/v1/users/me/image") {
            file(MockMultipartFile("file", "photo.png", "image/png", bytes))
            with(jwt().jwt { it.subject(uid) })
        }

    private fun imageUrlOf(json: String) = Regex(""""imageUrl"\s*:\s*"([^"]+)"""").find(json)!!.groupValues[1]

    private fun png(width: Int, height: Int): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        return ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
    }
}
