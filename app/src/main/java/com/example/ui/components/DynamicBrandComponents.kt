package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R

@Composable
fun BrandLogoImage(
    logoUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val cleanUrl = logoUrl.trim()
    if (cleanUrl.startsWith("https://")) {
        AsyncImage(
            model = cleanUrl,
            contentDescription = contentDescription,
            placeholder = painterResource(id = R.drawable.alamin_logo),
            error = painterResource(id = R.drawable.alamin_logo),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.alamin_logo),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

private fun drawableForKey(iconKey: String): Int? = when (iconKey.trim().lowercase()) {
    "prayer_time" -> R.drawable.ic_panel_prayer_time
    "qibla" -> R.drawable.ic_panel_qibla
    "tasbih" -> R.drawable.ic_panel_tasbih
    "progress" -> R.drawable.ic_panel_progress
    "tafsir" -> R.drawable.ic_panel_tafsir
    "sura" -> R.drawable.ic_panel_sura
    "para" -> R.drawable.ic_panel_para
    "hifz" -> R.drawable.ic_panel_hifz
    "reminder" -> R.drawable.ic_panel_reminder
    "bookmark" -> R.drawable.ic_panel_bookmark
    "audio" -> R.drawable.ic_panel_audio
    "search" -> R.drawable.ic_panel_search
    "settings" -> R.drawable.ic_panel_settings
    "last_read" -> R.drawable.ic_panel_last_read
    "admin" -> R.drawable.ic_panel_admin
    else -> null
}

@Composable
fun HomeCardIcon(
    iconKey: String,
    iconUrl: String,
    contentDescription: String,
    size: Dp = 44.dp
) {
    val cleanUrl = iconUrl.trim()
    val corner = RoundedCornerShape(12.dp)

    if (cleanUrl.startsWith("https://")) {
        AsyncImage(
            model = cleanUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.ic_panel_sura),
            error = painterResource(id = R.drawable.ic_panel_sura),
            modifier = Modifier
                .size(size)
                .clip(corner)
        )
        return
    }

    val drawableRes = drawableForKey(iconKey)
    if (drawableRes != null) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .clip(corner)
        )
        return
    }

    val vector = when (iconKey.trim().lowercase()) {
        "hijri" -> Icons.Rounded.CalendarMonth
        "ramadan" -> Icons.Rounded.NightsStay
        "dua" -> Icons.Rounded.VolunteerActivism
        "quiz" -> Icons.Rounded.Quiz
        "names" -> Icons.Rounded.AutoAwesome
        "wbw" -> Icons.Rounded.Translate
        "tajweed" -> Icons.Rounded.Palette
        "link" -> Icons.Rounded.Link
        else -> Icons.AutoMirrored.Rounded.Article
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(corner)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = vector,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.fillMaxSize(0.58f)
        )
    }
}
