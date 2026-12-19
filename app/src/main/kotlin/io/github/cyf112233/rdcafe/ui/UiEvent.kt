package io.github.cyf112233.rdcafe.ui

import android.content.Context
import androidx.annotation.StringRes

sealed interface UiEvent {
    data class Message(
        @StringRes val resId: Int,
        val args: List<String> = emptyList(),
    ) : UiEvent

    data class Error(
        @StringRes val prefixResId: Int? = null,
        val error: LoadError,
    ) : UiEvent
}

fun UiEvent.resolve(context: Context): String = when (this) {
    is UiEvent.Message -> if (args.isEmpty()) {
        context.getString(resId)
    } else {
        context.getString(resId, *args.toTypedArray())
    }

    is UiEvent.Error -> {
        val text = error.resolve(context)
        if (prefixResId != null) context.getString(prefixResId, text) else text
    }
}

