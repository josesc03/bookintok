package com.bookintok.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bookintok.app.core.auth.FirebaseNotConfiguredException
import com.bookintok.app.core.auth.NoGoogleAccountException
import com.bookintok.app.core.auth.NotSignedInException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.bookintok.app.core.network.ApiException
import com.bookintok.app.core.network.BookCondition
import com.bookintok.app.core.network.CoverType
import com.bookintok.app.core.network.ExchangeStatus
import java.io.IOException
import androidx.compose.ui.res.stringResource
import com.bookintok.app.R
import com.bookintok.app.core.catalog.BookCatalog
import androidx.compose.ui.platform.LocalConfiguration
import com.bookintok.app.core.network.ReportReason

/**
 * Turns an error into a short message for the user. The server and Firebase explain errors in
 * English for developers, so messages are chosen by error type rather than shown as is.
 */
fun Throwable.toUserMessage(): UiText = when (this) {
    is ApiException -> when (status) {
        400 -> uiText(R.string.error_bad_request, detail?.let { UiText.Plain(it) } ?: uiText(R.string.error_bad_request_fields))
        401 -> uiText(R.string.error_session_expired)
        403 -> uiText(R.string.error_forbidden)
        404 -> uiText(R.string.error_not_found)
        409 -> uiText(R.string.error_conflict)
        422 -> uiText(R.string.error_unprocessable)
        else -> uiText(R.string.error_server, status)
    }
    is NotSignedInException -> uiText(R.string.error_session_expired)
    is FirebaseNotConfiguredException -> uiText(R.string.error_firebase_not_configured)
    is NoGoogleAccountException -> uiText(R.string.error_no_google_account)
    is FirebaseAuthInvalidUserException, is FirebaseAuthInvalidCredentialsException -> uiText(R.string.error_wrong_credentials)
    is FirebaseAuthUserCollisionException -> uiText(R.string.error_email_in_use)
    is FirebaseAuthWeakPasswordException -> uiText(R.string.error_weak_password)
    is FirebaseNetworkException, is IOException -> uiText(R.string.error_offline)
    else -> uiText(R.string.error_generic)
}

val BookCondition.label: String
    @Composable get() = stringResource(
        when (this) {
            BookCondition.NEW -> R.string.condition_new
            BookCondition.LIKE_NEW -> R.string.condition_like_new
            BookCondition.USED -> R.string.condition_used
            BookCondition.WORN -> R.string.condition_worn
        },
    )

val CoverType.label: String
    @Composable get() = stringResource(
        when (this) {
            CoverType.HARDCOVER -> R.string.cover_hardcover
            CoverType.PAPERBACK -> R.string.cover_paperback
        },
    )

val ExchangeStatus.label: String
    @Composable get() = stringResource(
        when (this) {
            ExchangeStatus.PENDING -> R.string.exchange_status_pending
            ExchangeStatus.COMPLETED -> R.string.exchange_status_completed
            ExchangeStatus.CANCELLED -> R.string.exchange_status_cancelled
        },
    )

val ReportReason.label: String
    @Composable get() = stringResource(
        when (this) {
            ReportReason.SPAM -> R.string.report_reason_spam
            ReportReason.SCAM -> R.string.report_reason_scam
            ReportReason.HARASSMENT -> R.string.report_reason_harassment
            ReportReason.INAPPROPRIATE -> R.string.report_reason_inappropriate
            ReportReason.OTHER -> R.string.report_reason_other
        },
    )

/** The language the app is shown in right now, e.g. "es" or "en". */
@Composable
fun currentLanguage(): String = LocalConfiguration.current.locales[0].language

/**
 * Languages and categories are stored in Spanish (see [BookCatalog]), so that searches match
 * whatever language each user has. This shows them in the user's language; a category typed by
 * hand is shown as written.
 */
@Composable
fun catalogLabel(value: String): String = catalogLabels[value]?.let { stringResource(it) } ?: value

private val catalogLabels = mapOf(
    "Español" to R.string.language_spanish,
    "Inglés" to R.string.language_english,
    "Chino mandarín" to R.string.language_mandarin,
    "Hindi" to R.string.language_hindi,
    "Árabe" to R.string.language_arabic,
    "Francés" to R.string.language_french,
    "Bengalí" to R.string.language_bengali,
    "Portugués" to R.string.language_portuguese,
    "Ruso" to R.string.language_russian,
    "Urdu" to R.string.language_urdu,
    "Novela" to R.string.category_novel,
    "Ciencia ficción" to R.string.category_science_fiction,
    "Fantasía" to R.string.category_fantasy,
    "Misterio y thriller" to R.string.category_mystery,
    "Terror" to R.string.category_horror,
    "Romántica" to R.string.category_romance,
    "Novela histórica" to R.string.category_historical_novel,
    "Infantil" to R.string.category_children,
    "Juvenil" to R.string.category_young_adult,
    "Cómic y manga" to R.string.category_comics,
    "Poesía" to R.string.category_poetry,
    "Teatro" to R.string.category_drama,
    "Ensayo" to R.string.category_essay,
    "Biografía" to R.string.category_biography,
    "Autoayuda" to R.string.category_self_help,
    "Ciencia y divulgación" to R.string.category_science,
    "Historia" to R.string.category_history,
    "Arte y fotografía" to R.string.category_art,
    "Cocina" to R.string.category_cooking,
    "Viajes" to R.string.category_travel,
    "Libros de texto" to R.string.category_textbooks,
    BookCatalog.OTHER to R.string.category_other,
)

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun MessageBox(text: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (actionLabel != null) TextButton(onClick = onAction) { Text(actionLabel) }
    }
}

/** Thin banner shown on top of cached content, e.g. when the app is offline. */
@Composable
fun InfoBanner(text: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = modifier.fillMaxWidth()) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
