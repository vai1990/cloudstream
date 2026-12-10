package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.MediaItem
import com.example.ui.StreamVaultUiState
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.MediaArtwork
import com.example.ui.components.PosterCard
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ProfileAccentColors
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: StreamVaultUiState,
    onOpenMediaDetail: (MediaItem) -> Unit,
    onQuickPlay: (MediaItem) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onResumeHistory: (WatchHistoryEntity) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onSelectProviderFilter: (String?) -> Unit,
    onOpenDirectStream: () -> Unit,
    onSwitchProfile: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val featuredList = uiState.catalog.featuredItems
    var featuredIndex by remember(featuredList.size) { mutableIntStateOf(0) }
    val heroItem = featuredList.getOrNull(featuredIndex % featuredList.size.coerceAtLeast(1))

    val filteredSections = remember(uiState.catalog.sections, uiState.selectedProviderFilter) {
        val filter = uiState.selectedProviderFilter
        if (filter == null) uiState.catalog.sections
        else uiState.catalog.sections.filter { it.providerId == filter }
    }

    val activeProfile = uiState.activeProfile
    val profileAccent = ProfileAccentColors[(activeProfile?.accentIndex ?: 0) % ProfileAccentColors.size]
    val profileIcon = ProfileAvatarIcons[(activeProfile?.avatarIndex ?: 0) % ProfileAvatarIcons.size]

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp)
    ) {
        // Full-bleed Hero Banner + Floating Top Chrome
        item(key = "hero_showcase") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp)
            ) {
                MediaArtwork(
                    resId = heroItem?.backdropRes ?: R.drawable.img_hero_cosmos_1796874126950,
                    imageUrl = heroItem?.backdropUrl ?: heroItem?.posterUrl,
                    contentDescription = heroItem?.title,
                    modifier = Modifier.fillMaxSize()
                )

                // Top & bottom atmospheric scrims
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to ObsidianVoid.copy(alpha = 0.78f),
                                    0.28f to Color.Transparent,
                                    0.62f to ObsidianVoid.copy(alpha = 0.68f),
                                    1.0f to ObsidianVoid
                                )
                            )
                        )
                )

                // Floating Top Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "STREAM",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan
                        )
                        Text(
                            text = "VAULT",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ObsidianVoid.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenDirectStream)
                                .testTag("home_direct_stream_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = stringResource(R.string.cd_direct_stream),
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Direct URL",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = profileAccent.copy(alpha = 0.22f),
                            border = BorderStroke(1.5.dp, profileAccent),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onSwitchProfile)
                                .testTag("home_switch_profile_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = profileIcon,
                                    contentDescription = stringResource(R.string.cd_profile_switch),
                                    tint = profileAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Hero Metadata & Actions
                if (heroItem != null) {
                    val isHeroBookmarked = heroItem.id in uiState.bookmarkedIds
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ElectricCyan.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = heroItem.primaryFormatBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", heroItem.rating),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "• ${heroItem.year} • ${heroItem.durationLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.76f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = heroItem.title,
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = heroItem.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onQuickPlay(heroItem) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("hero_watch_now_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.watch_now),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = { onOpenMediaDetail(heroItem) },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("hero_details_button")
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Details", color = Color.White)
                            }

                            IconButton(
                                onClick = { onToggleBookmark(heroItem.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.1f))
                                    .testTag("hero_bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isHeroBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Toggle bookmark",
                                    tint = if (isHeroBookmarked) AmberGold else Color.White
                                )
                            }
                        }

                        if (featuredList.size > 1) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                featuredList.forEachIndexed { idx, item ->
                                    val selected = idx == (featuredIndex % featuredList.size)
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(if (selected) 24.dp else 8.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) ElectricCyan else Color.White.copy(alpha = 0.35f))
                                            .clickable { featuredIndex = idx }
                                            .testTag("hero_dot_${item.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Provider Filter Chips
        item(key = "provider_filters") {
            val enabledProviders = uiState.catalog.providers.filter { it.isEnabled }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "provider_all") {
                    FilterChip(
                        selected = uiState.selectedProviderFilter == null,
                        onClick = { onSelectProviderFilter(null) },
                        label = { Text("All Sources") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                            selectedLabelColor = ElectricCyan
                        )
                    )
                }
                items(enabledProviders, key = { it.id }) { provider ->
                    FilterChip(
                        selected = uiState.selectedProviderFilter == provider.id,
                        onClick = { onSelectProviderFilter(provider.id) },
                        label = { Text(provider.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                            selectedLabelColor = ElectricCyan
                        )
                    )
                }
            }
        }

        // Continue Watching Shelf
        if (uiState.watchHistory.isNotEmpty()) {
            item(key = "continue_watching_section") {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.continue_watching),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "${uiState.watchHistory.size} saved",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.watchHistory.take(8), key = { "${it.profileId}_${it.mediaId}" }) { entry ->
                            ContinueWatchingCard(
                                entry = entry,
                                onResume = { onResumeHistory(entry) },
                                onRemove = { onRemoveHistory(entry.mediaId) }
                            )
                        }
                    }
                }
            }
        }

        // Catalog Provider Sections
        items(filteredSections, key = { it.id }) { section ->
            Column(modifier = Modifier.padding(top = 22.dp)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = section.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(section.items, key = { it.id }) { media ->
                        PosterCard(
                            item = media,
                            isBookmarked = media.id in uiState.bookmarkedIds,
                            onClick = { onOpenMediaDetail(media) }
                        )
                    }
                }
            }
        }
    }
}
