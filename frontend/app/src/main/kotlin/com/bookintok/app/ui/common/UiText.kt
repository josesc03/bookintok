package com.bookintok.app.ui.common

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/**
 * Text for the user that a ViewModel can hold without a Context: a string resource with its
 * arguments, resolved in the UI in the current language. [Plain] is for text that is not ours
 * to translate, such as what the server answered.
 */
sealed interface UiText {
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText

    data class Plural(@PluralsRes val id: Int, val count: Int, val args: List<Any> = emptyList()) : UiText

    data class Plain(val value: String) : UiText

    fun asString(context: Context): String {
        val resources = context.resources
        return when (this) {
            is Res -> resources.getString(id, *args.resolve(context))
            is Plural -> resources.getQuantityString(id, count, *args.resolve(context))
            is Plain -> value
        }
    }
}

fun uiText(@StringRes id: Int, vararg args: Any): UiText = UiText.Res(id, args.toList())

/** Arguments can be UiText too, e.g. "Check the data: <reason>". */
private fun List<Any>.resolve(context: Context): Array<Any> =
    map { if (it is UiText) it.asString(context) else it }.toTypedArray()

@Composable
fun UiText.asString(): String {
    // Reading the configuration makes the text update when the language changes
    LocalConfiguration.current
    return asString(LocalContext.current)
}
