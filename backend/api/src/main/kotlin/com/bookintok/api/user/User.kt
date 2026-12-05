package com.bookintok.api.user

import com.bookintok.api.common.GeoDistance
import com.bookintok.api.common.GeoPoint
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Duration
import java.time.Instant

/** How often a user can change their nickname. */
val NICKNAME_COOLDOWN: Duration = Duration.ofDays(7)

@Entity
@Table(name = "users")
class User(
    /** Firebase uid: the identity comes from Firebase Authentication. */
    @Id
    val uid: String,

    @Column(nullable = false, unique = true)
    var nickname: String,

    @Column(nullable = false, unique = true)
    var email: String,

    var displayName: String? = null,

    /** Key of the profile photo in [com.bookintok.api.image.ImageStorage]; it changes on every upload. */
    var imageKey: String? = null,

    /** When the nickname was last changed, to allow one change per [NICKNAME_COOLDOWN]. */
    var nicknameChangedAt: Instant? = null,

    var latitude: Double? = null,

    var longitude: Double? = null,

    /** Municipality shown to other users next to the user's books, for example "Paterna". */
    var locationLabel: String? = null,

    @Column(nullable = false, updatable = false)
    val createdAt: Instant,
) {
    val location: GeoPoint?
        get() {
            val lat = latitude ?: return null
            val lon = longitude ?: return null
            return GeoPoint(lat, lon)
        }

    fun imageUrl(): String? = imageKey?.let { "/api/v1/users/$uid/image?v=$it" }

    /** When the nickname can be changed again, or null if it can be changed now. */
    fun nicknameChangeAvailableAt(now: Instant): Instant? =
        nicknameChangedAt?.plus(NICKNAME_COOLDOWN)?.takeIf { it.isAfter(now) }

    /** Stores only the approximate position (see [GeoDistance.approximate]), never the exact point. */
    fun moveTo(point: GeoPoint, label: String?) {
        val approximate = GeoDistance.approximate(point)
        latitude = approximate.latitude
        longitude = approximate.longitude
        locationLabel = label?.trim()?.ifEmpty { null }
    }
}
