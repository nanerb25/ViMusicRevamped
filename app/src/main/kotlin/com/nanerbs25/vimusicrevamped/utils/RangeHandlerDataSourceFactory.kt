package com.nanerbs25.vimusicrevamped.utils

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import java.io.EOFException
import java.io.IOException

/**
 * Retries a failed ranged request without the explicit Range header and with an
 * unknown requested length. Some YouTube CDN responses reject or truncate ranges.
 */
@OptIn(UnstableApi::class)
class RangeHandlerDataSourceFactory(
    private val parent: DataSource.Factory
) : DataSource.Factory {
    private class Source(
        private val parent: DataSource
    ) : DataSource by parent {
        override fun open(dataSpec: DataSpec): Long {
            try {
                return parent.open(dataSpec)
            } catch (error: IOException) {
                if (!error.isRangeFailure() || dataSpec.position != 0L) throw error

                runCatching { parent.close() }

                val fallbackSpec = dataSpec.buildUpon()
                    .setHttpRequestHeaders(
                        dataSpec.httpRequestHeaders.filterKeys { key ->
                            !key.equals("Range", ignoreCase = true)
                        }
                    )
                    .setLength(C.LENGTH_UNSET.toLong())
                    .build()

                return try {
                    parent.open(fallbackSpec)
                } catch (_: IOException) {
                    throw error
                }
            }
        }

        override fun getResponseHeaders(): Map<String, List<String>> = parent.responseHeaders
    }

    override fun createDataSource(): DataSource = Source(parent.createDataSource())
}

private fun Throwable.isRangeFailure(): Boolean {
    var current: Throwable? = this
    while (current != null) {
        if (current is EOFException) return true
        if (current is InvalidResponseCodeException && (current.responseCode == 416 || current.responseCode == 403)) return true
        current = current.cause
    }
    return false
}
