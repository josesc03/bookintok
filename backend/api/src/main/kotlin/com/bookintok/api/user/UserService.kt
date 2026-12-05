package com.bookintok.api.user

import com.bookintok.api.common.BusinessRuleException
import com.bookintok.api.common.ConflictException
import com.bookintok.api.common.GeoPoint
import com.bookintok.api.common.NotFoundException
import com.bookintok.api.image.ImageProcessor
import com.bookintok.api.image.ImageStorage
import com.bookintok.api.rating.RatingRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.util.UUID

/** Profile photos are small: they are only shown in circles. */
private const val AVATAR_SIDE = 512

@Service
@Transactional(readOnly = true)
class UserService(
    private val users: UserRepository,
    private val ratings: RatingRepository,
    private val images: ImageStorage,
    private val clock: Clock,
) {
    private fun User.profile() = toMyProfile(ratings.summaryFor(uid), Instant.now(clock))

    fun getUser(uid: String): User = users.findByIdOrNull(uid) ?: throw NotFoundException("User", uid)

    @Transactional
    fun register(uid: String, email: String?, request: RegisterUserRequest): MyProfileResponse {
        if (email.isNullOrBlank()) {
            throw BusinessRuleException("The Firebase account has no email address")
        }
        if (users.existsById(uid)) throw ConflictException("User is already registered")
        if (users.existsByNicknameIgnoreCase(request.nickname)) {
            throw ConflictException("Nickname '${request.nickname}' is already taken")
        }
        if (users.existsByEmailIgnoreCase(email)) throw ConflictException("Email is already registered")

        val user = users.save(
            User(
                uid = uid,
                nickname = request.nickname,
                email = email,
                displayName = request.displayName,
                createdAt = Instant.now(clock),
            ),
        )
        return user.profile()
    }

    fun myProfile(uid: String): MyProfileResponse = getUser(uid).profile()

    fun publicProfile(uid: String): PublicProfileResponse =
        getUser(uid).toPublicProfile(ratings.summaryFor(uid))

    /**
     * The display name can change at any time. The nickname identifies the user to others, so it
     * can only change once every [NICKNAME_COOLDOWN]; changing only its case counts too.
     */
    @Transactional
    fun updateProfile(uid: String, request: UpdateProfileRequest): MyProfileResponse {
        val user = getUser(uid)
        val now = Instant.now(clock)
        request.nickname?.takeIf { it != user.nickname }?.let { nickname ->
            user.nicknameChangeAvailableAt(now)?.let {
                throw BusinessRuleException("The nickname can only be changed once a week (next change: $it)")
            }
            if (!nickname.equals(user.nickname, ignoreCase = true) && users.existsByNicknameIgnoreCase(nickname)) {
                throw ConflictException("Nickname '$nickname' is already taken")
            }
            user.nickname = nickname
            user.nicknameChangedAt = now
        }
        request.displayName?.let { user.displayName = it.trim().ifEmpty { null } }
        return user.profile()
    }

    /** Uploads or replaces the profile photo: a square JPEG without metadata. */
    @Transactional
    fun uploadImage(uid: String, bytes: ByteArray): MyProfileResponse {
        val user = getUser(uid)
        val key = UUID.randomUUID().toString()
        images.save(key, ImageProcessor.normalize(bytes, maxSide = AVATAR_SIDE, square = true))
        val previous = user.imageKey
        user.imageKey = key
        previous?.let(images::delete)
        return user.profile()
    }

    @Transactional
    fun deleteImage(uid: String) {
        val user = getUser(uid)
        user.imageKey?.let(images::delete)
        user.imageKey = null
    }

    fun loadImage(uid: String): ByteArray {
        val key = getUser(uid).imageKey ?: throw NotFoundException("Photo of user", uid)
        return images.load(key) ?: throw NotFoundException("Photo of user", uid)
    }

    @Transactional
    fun updateLocation(uid: String, request: UpdateLocationRequest) {
        getUser(uid).moveTo(GeoPoint(request.latitude, request.longitude), request.label)
    }
}
