package it.vfsfitvnm.innertube.requests

import io.ktor.client.request.get
import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.VisitorData

suspend fun Innertube.getSwJsData() = client.get("https://music.youtube.com/sw.js_data")

suspend fun Innertube.visitorData(): Result<String> = runCatching {
    VisitorData.get()
}
