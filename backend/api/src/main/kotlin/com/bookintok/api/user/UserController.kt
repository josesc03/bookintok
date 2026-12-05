package com.bookintok.api.user

import com.bookintok.api.common.email
import com.bookintok.api.common.uid
import com.bookintok.api.common.BusinessRuleException
import jakarta.validation.Valid
import org.springframework.http.CacheControl
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.multipart.MultipartFile
import java.util.concurrent.TimeUnit
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/users")
class UserController(private val userService: UserService) {

    /** Creates the BookinTok profile for an account that already exists in Firebase. */
    @PostMapping("/me")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@AuthenticationPrincipal jwt: Jwt, @Valid @RequestBody request: RegisterUserRequest) =
        userService.register(jwt.uid, jwt.email, request)

    @GetMapping("/me")
    fun me(@AuthenticationPrincipal jwt: Jwt) = userService.myProfile(jwt.uid)

    @PatchMapping("/me")
    fun updateProfile(@AuthenticationPrincipal jwt: Jwt, @Valid @RequestBody request: UpdateProfileRequest) =
        userService.updateProfile(jwt.uid, request)

    @PutMapping("/me/location")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateLocation(@AuthenticationPrincipal jwt: Jwt, @Valid @RequestBody request: UpdateLocationRequest) =
        userService.updateLocation(jwt.uid, request)

    @GetMapping("/{uid}")
    fun publicProfile(@PathVariable uid: String) = userService.publicProfile(uid)

    /** Uploads or replaces the profile photo. Accepts JPEG or PNG up to 5 MB; it is cropped to a square. */
    @PutMapping("/me/image", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun uploadImage(@AuthenticationPrincipal jwt: Jwt, @RequestPart("file") file: MultipartFile): MyProfileResponse {
        if (file.isEmpty) throw BusinessRuleException("The file is empty")
        return userService.uploadImage(jwt.uid, file.bytes)
    }

    @DeleteMapping("/me/image")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteImage(@AuthenticationPrincipal jwt: Jwt) = userService.deleteImage(jwt.uid)

    /** Public and cacheable for long, like book photos: the URL changes with every upload. */
    @GetMapping("/{uid}/image", produces = [MediaType.IMAGE_JPEG_VALUE])
    fun image(@PathVariable uid: String): ResponseEntity<ByteArray> = ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
        .body(userService.loadImage(uid))
}
