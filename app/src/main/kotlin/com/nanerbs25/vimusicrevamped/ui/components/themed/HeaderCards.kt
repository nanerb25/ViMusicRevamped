package com.nanerbs25.vimusicrevamped.ui.components.themed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.models.Album
import com.nanerbs25.vimusicrevamped.models.Artist
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance
import com.nanerbs25.vimusicrevamped.utils.center
import com.nanerbs25.vimusicrevamped.utils.color
import com.nanerbs25.vimusicrevamped.utils.medium
import com.nanerbs25.vimusicrevamped.utils.semiBold

@Composable
fun AlbumHeaderCard(
    album: Album?,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (colorPalette, typography) = LocalAppearance.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 16.dp, start = 16.dp, end = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(130.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colorPalette.background1)
        ) {
            AsyncImage(
                model = album?.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        BasicText(
            text = album?.title ?: "Unknown Album",
            style = typography.m.semiBold.center.color(colorPalette.text),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        val subtitleText = listOfNotNull(
            album?.authorsText?.takeIf { it.isNotBlank() },
            album?.year?.let { "Album • $it" } ?: "Album"
        ).joinToString(" • ")

        BasicText(
            text = subtitleText,
            style = typography.s.medium.center.color(colorPalette.textSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrimaryButton(
                onClick = onPlayClick,
                iconId = R.drawable.play
            )
            SecondaryButton(
                onClick = onShuffleClick,
                iconId = R.drawable.shuffle
            )
            HeaderIconButton(
                onClick = onBookmarkClick,
                icon = if (album?.bookmarkedAt == null) R.drawable.bookmark_outline else R.drawable.bookmark,
                color = colorPalette.accent
            )
            HeaderIconButton(
                onClick = onShareClick,
                icon = R.drawable.share_social,
                color = colorPalette.text
            )
        }
    }
}

@Composable
fun ArtistHeaderCard(
    artist: Artist?,
    onRadioClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (colorPalette, typography) = LocalAppearance.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 16.dp, start = 16.dp, end = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(colorPalette.background1)
        ) {
            AsyncImage(
                model = artist?.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        BasicText(
            text = artist?.name ?: "Unknown Artist",
            style = typography.l.semiBold.center.color(colorPalette.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        BasicText(
            text = "Artist profile",
            style = typography.s.medium.center.color(colorPalette.textSecondary),
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrimaryButton(
                onClick = onRadioClick,
                iconId = R.drawable.radio
            )
            SecondaryButton(
                onClick = onShuffleClick,
                iconId = R.drawable.shuffle
            )
            HeaderIconButton(
                onClick = onBookmarkClick,
                icon = if (artist?.bookmarkedAt == null) R.drawable.bookmark_outline else R.drawable.bookmark,
                color = colorPalette.accent
            )
            HeaderIconButton(
                onClick = onShareClick,
                icon = R.drawable.share_social,
                color = colorPalette.text
            )
        }
    }
}

@Composable
fun PlaylistHeaderCard(
    title: String,
    subtitle: String?,
    thumbnailUrl: String?,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onSecondaryClick: (() -> Unit)? = null,
    secondaryIconId: Int? = null,
    onShareClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val (colorPalette, typography) = LocalAppearance.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 16.dp, start = 16.dp, end = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(130.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colorPalette.background1)
        ) {
            if (thumbnailUrl != null) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        BasicText(
            text = title,
            style = typography.m.semiBold.center.color(colorPalette.text),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        subtitle?.let {
            Spacer(modifier = Modifier.height(4.dp))
            BasicText(
                text = it,
                style = typography.s.medium.center.color(colorPalette.textSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrimaryButton(
                onClick = onPlayClick,
                iconId = R.drawable.play
            )
            SecondaryButton(
                onClick = onShuffleClick,
                iconId = R.drawable.shuffle
            )
            if (onSecondaryClick != null && secondaryIconId != null) {
                HeaderIconButton(
                    onClick = onSecondaryClick,
                    icon = secondaryIconId,
                    color = colorPalette.text
                )
            }
            if (onShareClick != null) {
                HeaderIconButton(
                    onClick = onShareClick,
                    icon = R.drawable.share_social,
                    color = colorPalette.text
                )
            }
        }
    }
}
