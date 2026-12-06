package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MainNavDestination
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TricolorWhite

@Composable
fun TikTokIndiaBottomBar(
    currentDestination: MainNavDestination,
    unreadInboxCount: Int,
    onSelect: (MainNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBlack.copy(alpha = 0.94f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.65f), thickness = 0.8.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            MainNavDestination.entries.forEach { destination ->
                if (destination == MainNavDestination.CREATE) {
                    CreateNavPillButton(
                        selected = currentDestination == MainNavDestination.CREATE,
                        onClick = { onSelect(MainNavDestination.CREATE) }
                    )
                } else {
                    val isSelected = currentDestination == destination
                    val icon = when (destination) {
                        MainNavDestination.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
                        MainNavDestination.EXPLORE -> if (isSelected) Icons.Filled.Explore else Icons.Outlined.Explore
                        MainNavDestination.INBOX -> if (isSelected) Icons.Filled.Inbox else Icons.Outlined.Inbox
                        MainNavDestination.PROFILE -> if (isSelected) Icons.Filled.Person else Icons.Outlined.Person
                        MainNavDestination.CREATE -> Icons.Filled.Add
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(destination) }
                            .testTag("nav_${destination.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = destination.label,
                                    tint = if (isSelected) TextPrimary else TextMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                                if (destination == MainNavDestination.INBOX && unreadInboxCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 6.dp, y = (-3).dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(NeonPink),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (unreadInboxCount > 9) "9+" else unreadInboxCount.toString(),
                                            color = TricolorWhite,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = destination.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) TextPrimary else TextMuted
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(NeonCyan)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateNavPillButton(
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(62.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("nav_create"),
        contentAlignment = Alignment.Center
    ) {
        // Layered Neon Cyan & Neon Pink offset wings
        Box(
            modifier = Modifier
                .offset(x = (-4).dp)
                .width(42.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(NeonCyan)
        )
        Box(
            modifier = Modifier
                .offset(x = 4.dp)
                .width(42.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(NeonPink)
        )
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) ObsidianSurface else TricolorWhite)
                .border(
                    width = if (selected) 1.5.dp else 0.dp,
                    brush = Brush.horizontalGradient(listOf(NeonCyan, NeonPink)),
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Create Reel",
                tint = if (selected) NeonCyan else ObsidianBlack,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun TikTokIndiaNavRail(
    currentDestination: MainNavDestination,
    unreadInboxCount: Int,
    onSelect: (MainNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        TikTokIndiaBrandMark(size = 44.dp, animateGlow = false)
        Spacer(modifier = Modifier.height(16.dp))
        MainNavDestination.entries.forEach { destination ->
            val selected = currentDestination == destination
            val icon = when (destination) {
                MainNavDestination.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                MainNavDestination.EXPLORE -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
                MainNavDestination.CREATE -> Icons.Filled.Add
                MainNavDestination.INBOX -> if (selected) Icons.Filled.Inbox else Icons.Outlined.Inbox
                MainNavDestination.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(destination) },
                modifier = Modifier.testTag("rail_${destination.route}"),
                icon = {
                    Box {
                        Icon(imageVector = icon, contentDescription = destination.label)
                        if (destination == MainNavDestination.INBOX && unreadInboxCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-4).dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(NeonPink)
                            )
                        }
                    }
                },
                label = { Text(destination.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = NeonCyan,
                    selectedTextColor = TextPrimary,
                    indicatorColor = Color.Transparent,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
            )
        }
    }
}
