package com.stoop.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stoop.app.domain.Listing
import com.stoop.app.ui.theme.Card
import com.stoop.app.ui.theme.Clay
import com.stoop.app.ui.theme.Ink
import com.stoop.app.ui.theme.Muted
import com.stoop.app.ui.theme.Paper
import com.stoop.app.ui.theme.Stone
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val zone = ZoneId.of("Pacific/Auckland")
private val dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("en-NZ"))

fun Instant.postedLabel(now: Instant = Instant.now()): String {
    val hours = Duration.between(this, now).toHours()
    return when {
        hours < 1 -> "just now"
        hours < 24 -> "${hours}h ago"
        hours < 48 -> "yesterday"
        else -> "${hours / 24}d ago"
    }
}

fun Instant.expiresLabel(): String = "ends ${atZone(zone).format(dayFmt)}"

@Composable
fun InitialsAvatar(initials: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Clay),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = Paper,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun ListingPhoto(listing: Listing, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(listing.photoColor), Color(listing.photoAccent)),
                ),
            ),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text(
            text = listing.photoMark,
            color = Paper.copy(alpha = 0.88f),
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.4).sp,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
fun ListingTile(listing: Listing, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        ListingPhoto(
            listing = listing,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            listing.priceLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            listing.title,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "${listing.neighborhood.label} · ${listing.createdAt.postedLabel()}",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChipRow(
    items: List<T>,
    selected: (T) -> Boolean,
    label: (T) -> String,
    onToggle: (T) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { item ->
            val on = selected(item)
            FilterChip(
                selected = on,
                onClick = { onToggle(item) },
                label = { Text(label(item)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Clay,
                    selectedLabelColor = Paper,
                    containerColor = Stone.copy(alpha = 0.45f),
                    labelColor = Ink,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = on,
                    borderColor = Stone,
                    selectedBorderColor = Clay,
                ),
            )
        }
    }
}

@Composable
fun EmptyState(title: String, body: String) {
    Column(Modifier.padding(vertical = 32.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ScreenFill(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Paper),
    ) { content() }
}
