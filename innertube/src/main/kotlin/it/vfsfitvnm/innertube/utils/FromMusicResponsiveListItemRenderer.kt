package it.vfsfitvnm.innertube.utils

import it.vfsfitvnm.innertube.Innertube
import it.vfsfitvnm.innertube.models.MusicResponsiveListItemRenderer
import it.vfsfitvnm.innertube.models.NavigationEndpoint
import it.vfsfitvnm.innertube.models.Runs
import it.vfsfitvnm.innertube.models.highestQuality
import it.vfsfitvnm.innertube.models.isExplicit

private val durationRegex = Regex("""^\d{1,2}:\d{2}(:\d{2})?$""")
private val viewsRegex = Regex("""\d+([.,]\d+)?\s*[KkMmBb]?\s*(views|view|plays|play|listeners|streams|subscribers)""", RegexOption.IGNORE_CASE)

private fun String?.extractDuration(): String? =
    this?.replace('\u00A0', ' ')
        ?.trim()
        ?.takeIf { it.matches(durationRegex) }

fun Innertube.SongItem.Companion.from(renderer: MusicResponsiveListItemRenderer): Innertube.SongItem? {
    val fixedDuration = renderer.fixedColumns
        ?.firstNotNullOfOrNull { column ->
            column.musicResponsiveListItemFlexColumnRenderer
                ?.text
                ?.runs
                ?.firstNotNullOfOrNull { it.text.extractDuration() }
        }

    val flexDuration = renderer.flexColumns
        .asReversed()
        .firstNotNullOfOrNull { column ->
            column.musicResponsiveListItemFlexColumnRenderer
                ?.text
                ?.runs
                ?.asReversed()
                ?.firstNotNullOfOrNull { it.text.extractDuration() }
        }

    val durationText = fixedDuration ?: flexDuration

    return Innertube.SongItem(
        info = renderer
            .flexColumns
            .getOrNull(0)
            ?.musicResponsiveListItemFlexColumnRenderer
            ?.text
            ?.runs
            ?.getOrNull(0)
            ?.let(Innertube::Info),
        authors = renderer
            .flexColumns
            .getOrNull(1)
            ?.musicResponsiveListItemFlexColumnRenderer
            ?.text
            ?.runs
            ?.filter { run ->
                val t = run.text?.replace('\u00A0', ' ')?.trim()
                !t.isNullOrEmpty() &&
                        t != "•" &&
                        t != "·" &&
                        t != "&" &&
                        t != "," &&
                        !t.matches(durationRegex) &&
                        !t.matches(viewsRegex)
            }
            ?.map<Runs.Run, Innertube.Info<NavigationEndpoint.Endpoint.Browse>>(Innertube::Info)
            ?.takeIf(List<Any>::isNotEmpty),
        durationText = durationText,
        album = renderer
            .flexColumns
            .getOrNull(2)
            ?.musicResponsiveListItemFlexColumnRenderer
            ?.text
            ?.runs
            ?.firstOrNull()
            ?.let(Innertube::Info),
        explicit = renderer.badges.isExplicit,
        thumbnail = renderer
            .thumbnail
            ?.musicThumbnailRenderer
            ?.thumbnail
            ?.thumbnails
            ?.highestQuality()
    ).takeIf { it.info?.endpoint?.videoId != null }
}
