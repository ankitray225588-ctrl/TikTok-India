package com.example.ui.screens.explore

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Creator
import com.example.model.VideoReel
import com.example.ui.components.CreatorAvatarBadge
import com.example.ui.components.TricolorAccentBar
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TricolorSaffron
import com.example.ui.theme.TricolorWhite

@Composable
fun ExploreScreen(
    reels: List<VideoReel>,
    creators: List<Creator>,
    categories: List<String>,
    selectedCategory: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleFollowCreator: (String) -> Unit,
    onOpenReel: (String) -> Unit,
    onOpenFriends: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredReels = remember(reels, selectedCategory, searchQuery) {
        reels.filter { reel ->
            val matchesCategory = selectedCategory == "All" ||
                selectedCategory == "Trending" ||
                reel.category.equals(selectedCategory, ignoreCase = true) ||
                reel.hashtags.any { it.contains(selectedCategory.replace(" ", ""), ignoreCase = true) }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                reel.caption.contains(q, ignoreCase = true) ||
                reel.creatorHandle.contains(q, ignoreCase = true) ||
                reel.creatorName.contains(q, ignoreCase = true) ||
                reel.locationTag.contains(q, ignoreCase = true) ||
                reel.hashtags.any { it.contains(q, ignoreCase = true) }
            matchesCategory && matchesQuery
        }
    }

    val filteredCreators = remember(creators, selectedCategory, searchQuery) {
        creators.filter { creator ->
            val matchesCategory = selectedCategory == "All" || selectedCategory == "Trending" ||
                creator.category.equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                creator.displayName.contains(q, ignoreCase = true) ||
                creator.handle.contains(q, ignoreCase = true) ||
                creator.city.contains(q, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header + Search Bar
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Explore Bharat",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        TricolorAccentBar(modifier = Modifier.width(64.dp), height = 3.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ObsidianElevated)
                                .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .clickable(onClick = onOpenFriends)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("explore_friends_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Friends",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = NeonCyan
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ObsidianElevated)
                                .border(1.dp, NeonPink.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Whatshot,
                                contentDescription = null,
                                tint = NeonPink,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Trending",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input"),
                    placeholder = {
                        Text(stringResource(R.string.explore_search_hint), color = TextMuted)
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = "Search", tint = NeonCyan)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurfaceVariant,
                        unfocusedContainerColor = ObsidianSurfaceVariant,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        }

        // Category Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    val selected = category == selectedCategory
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(NeonCyan, NeonPink))
                                else Brush.horizontalGradient(listOf(ObsidianSurfaceVariant, ObsidianSurfaceVariant))
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.Transparent else ObsidianBorder,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { onSelectCategory(category) }
                            .padding(horizontal = 16.dp)
                            .testTag("explore_category_$category"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ObsidianBlack else TextPrimary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Featured Spotlight Banner
        if (searchQuery.isBlank() && reels.isNotEmpty()) {
            item {
                val spotlight = reels.first()
                TrendingSpotlightBanner(
                    reel = spotlight,
                    onClick = { onOpenReel(spotlight.id) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Popular Creators Carousel
        if (filteredCreators.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.explore_popular_creators),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredCreators, key = { it.id }) { creator ->
                            PopularCreatorCard(
                                creator = creator,
                                onFollowToggle = { onToggleFollowCreator(creator.id) }
                            )
                        }
                    }
                }
            }
        }

        // Trending Reels Grid Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.explore_trending_videos),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "${filteredReels.size} reels",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan
                )
            }
        }

        // Responsive 2 or 3 column Grid of Trending Reels
        item {
            if (filteredReels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching reels for \"$searchQuery\". Try another tag or category.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    val columns = if (maxWidth >= 600.dp) 3 else 2
                    val rows = filteredReels.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { reel ->
                                    ExploreReelGridCard(
                                        reel = reel,
                                        onClick = { onOpenReel(reel.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendingSpotlightBanner(
    reel: VideoReel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianSurface)
            .border(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(listOf(TricolorSaffron, NeonCyan, NeonPink)),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .testTag("explore_spotlight_card")
    ) {
        if (reel.coverDrawableRes != null) {
            Image(
                painter = painterResource(id = reel.coverDrawableRes),
                contentDescription = reel.caption,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(ObsidianBlack.copy(alpha = 0.92f), ObsidianBlack.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.72f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "#BharatCreators Spotlight",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = TricolorSaffron
            )
            Text(
                text = reel.caption,
                style = MaterialTheme.typography.titleMedium,
                color = TricolorWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${reel.viewsLabel} views • ${reel.creatorHandle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }
        }
    }
}

@Composable
private fun PopularCreatorCard(
    creator: Creator,
    onFollowToggle: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(146.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurfaceVariant)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CreatorAvatarBadge(
            initials = creator.initials,
            accentColor = creator.avatarColor,
            size = 54.dp,
            showTricolorRing = creator.isVerified,
            isVerified = creator.isVerified,
            avatarDrawableRes = creator.avatarDrawableRes
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = creator.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = creator.handle,
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${formatCompactCount(creator.followersCount)} • ${creator.city}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onFollowToggle,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .testTag("creator_follow_${creator.id}"),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (creator.isFollowing) ObsidianElevated else NeonPink,
                contentColor = if (creator.isFollowing) TextPrimary else TricolorWhite
            )
        ) {
            Text(
                text = if (creator.isFollowing) "Following" else "Follow",
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun ExploreReelGridCard(
    reel: VideoReel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(0.66f)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceVariant)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("explore_reel_${reel.id}")
    ) {
        when {
            reel.localMediaUri != null -> {
                AsyncImage(
                    model = reel.localMediaUri,
                    contentDescription = reel.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            reel.coverDrawableRes != null -> {
                Image(
                    painter = painterResource(id = reel.coverDrawableRes),
                    contentDescription = reel.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.88f))
                    )
                )
        )

        // Category pill top-left
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(50))
                .background(ObsidianBlack.copy(alpha = 0.65f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = reel.category,
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = reel.caption,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = TricolorWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reel.creatorHandle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = NeonPink,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = reel.viewsLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TricolorWhite
                    )
                }
            }
        }
    }
}
