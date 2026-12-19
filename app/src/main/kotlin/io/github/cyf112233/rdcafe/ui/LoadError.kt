package io.github.cyf112233.rdcafe.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import cafe.rdcafe.core.api.RhythmCafeException
import io.github.cyf112233.rdcafe.R

sealed interface LoadError {
    data object Network : LoadError
    data object Maintenance : LoadError
    data object NotFound : LoadError
    data object Forbidden : LoadError
    data class Http(val status: Int) : LoadError
    data class Other(val message: String) : LoadError
}

fun Throwable.toLoadError(): LoadError = when (this) {
    is RhythmCafeException.Network -> LoadError.Network
    is RhythmCafeException.Maintenance -> LoadError.Maintenance
    is RhythmCafeException.NotFound -> LoadError.NotFound
    is RhythmCafeException.Forbidden -> LoadError.Forbidden
    is RhythmCafeException.Http -> LoadError.Http(status)
    else -> LoadError.Other(message.orEmpty())
}

fun LoadError.resolve(context: Context): String = when (this) {
    LoadError.Network -> context.getString(R.string.error_network)
    LoadError.Maintenance -> context.getString(R.string.error_maintenance)
    LoadError.NotFound -> context.getString(R.string.error_not_found)
    LoadError.Forbidden -> context.getString(R.string.error_forbidden)
    is LoadError.Http -> context.getString(R.string.error_http, status)
    is LoadError.Other -> message.ifBlank { context.getString(R.string.error_unknown) }
}

@Composable
fun LoadError.asString(): String = when (this) {
    LoadError.Network -> stringResource(R.string.error_network)
    LoadError.Maintenance -> stringResource(R.string.error_maintenance)
    LoadError.NotFound -> stringResource(R.string.error_not_found)
    LoadError.Forbidden -> stringResource(R.string.error_forbidden)
    is LoadError.Http -> stringResource(R.string.error_http, status)
    is LoadError.Other -> message.ifBlank { stringResource(R.string.error_unknown) }
}
