package com.bookintok.api.user

import com.bookintok.api.rating.RatingSummary
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant

const val NICKNAME_PATTERN = "^[a-zA-Z0-9_.]{3,30}$"
const val NICKNAME_MESSAGE = "must be 3-30 characters: letters, digits, '_' or '.'"

data class RegisterUserRequest(
    @field:Pattern(regexp = NICKNAME_PATTERN, message = NICKNAME_MESSAGE)
    val nickname: String,

    @field:Size(max = 100)
    val displayName: String? = null,
)

/** Fields left out stay as they are; an empty display name removes it. */
data class UpdateProfileRequest(
    @field:Pattern(regexp = NICKNAME_PATTERN, message = NICKNAME_MESSAGE)
    val nickname: String? = null,

    @field:Size(max = 100)
    val displayName: String? = null,
)

data class UpdateLocationRequest(
    @field:DecimalMin("-90.0") @field:DecimalMax("90.0")
    val latitude: Double,

    @field:DecimalMin("-180.0") @field:DecimalMax("180.0")
    val longitude: Double,

    /** Municipality to show to other users; the app picks the nearest one to the chosen point. */
    @field:Size(max = 100)
    val label: String? = null,
)

/** The authenticated user's own profile, including private fields. */
data class MyProfileResponse(
    val uid: String,
    val nickname: String,
    val email: String,
    val displayName: String?,
    val imageUrl: String?,
    val latitude: Double?,
    val longitude: Double?,
    val locationLabel: String?,
    val rating: RatingSummary,
    /** When the nickname can be changed again; null if it can be changed now. */
    val nicknameChangeAvailableAt: Instant?,
    val createdAt: Instant,
)

/** What other users can see: no email and no exact location. */
data class PublicProfileResponse(
    val uid: String,
    val nickname: String,
    val displayName: String?,
    val imageUrl: String?,
    val locationLabel: String?,
    val rating: RatingSummary,
    val createdAt: Instant,
)

fun User.toMyProfile(rating: RatingSummary, now: Instant) = MyProfileResponse(
    uid = uid,
    nickname = nickname,
    email = email,
    displayName = displayName,
    imageUrl = imageUrl(),
    latitude = latitude,
    longitude = longitude,
    locationLabel = locationLabel,
    rating = rating,
    nicknameChangeAvailableAt = nicknameChangeAvailableAt(now),
    createdAt = createdAt,
)

fun User.toPublicProfile(rating: RatingSummary) = PublicProfileResponse(
    uid = uid,
    nickname = nickname,
    displayName = displayName,
    imageUrl = imageUrl(),
    locationLabel = locationLabel,
    rating = rating,
    createdAt = createdAt,
)
