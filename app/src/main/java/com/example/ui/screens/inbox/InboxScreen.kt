package com.example.ui.screens.inbox

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.model.ChatThread
import com.example.model.InboxTab
import com.example.model.NotificationItem
import com.example.model.NotificationType
import com.example.ui.components.CreatorAvatarBadge
import com.example.ui.components.PrototypeNoticeBanner
import com.example.ui.components.TricolorAccentBar
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TricolorSaffron
import com.example.ui.theme.TricolorWhite

@Composable
fun InboxScreen(
    selectedTab: InboxTab,
    notificationFilter: String,
    notifications: List<NotificationItem>,
    chatThreads: List<ChatThread>,
    activeChatThreadId: String?,
    onSelectTab: (InboxTab) -> Unit,
    onSelectNotificationFilter: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenReel: (String) -> Unit,
    onOpenChatThread: (String?) -> Unit,
    onSendMessage: (String, String) -> Unit,
    onOpenFriends: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeThread = chatThreads.find { it.id == activeChatThreadId }
    if (activeThread != null) {
        BackHandler { onOpenChatThread(null) }
        ChatDetailView(
            thread = activeThread,
            onBack = { onOpenChatThread(null) },
            onSendMessage = { text -> onSendMessage(activeThread.id, text) },
            modifier = modifier
        )
        return
    }

    val filterOptions = remember { listOf("All", "Likes", "Comments", "Followers") }
    val filteredNotifications = remember(notifications, notificationFilter) {
        when (notificationFilter) {
            "Likes" -> notifications.filter { it.type == NotificationType.LIKE }
            "Comments" -> notifications.filter { it.type == NotificationType.COMMENT || it.type == NotificationType.MENTION }
            "Followers" -> notifications.filter { it.type == NotificationType.FOLLOW }
            else -> notifications
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = stringResource(R.string.inbox_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                TricolorAccentBar(modifier = Modifier.width(54.dp), height = 3.dp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onOpenFriends,
                    modifier = Modifier.testTag("inbox_friends_button")
                ) {
                    Text("Friends", color = NeonPink, fontWeight = FontWeight.Bold)
                }
                if (selectedTab == InboxTab.NOTIFICATIONS) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("inbox_mark_all_read")
                    ) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mark read", color = NeonCyan)
                    }
                }
            }
        }

        // Activity vs Messages Segmented Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianSurfaceVariant)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                .padding(4.dp)
        ) {
            val unreadNotifs = notifications.count { it.isUnread }
            val unreadChats = chatThreads.sumOf { it.unreadCount }

            InboxTabPill(
                label = if (unreadNotifs > 0) "${stringResource(R.string.inbox_tab_notifications)} ($unreadNotifs)"
                else stringResource(R.string.inbox_tab_notifications),
                selected = selectedTab == InboxTab.NOTIFICATIONS,
                onClick = { onSelectTab(InboxTab.NOTIFICATIONS) },
                modifier = Modifier.weight(1f).testTag("inbox_tab_notifications")
            )
            InboxTabPill(
                label = if (unreadChats > 0) "${stringResource(R.string.inbox_tab_messages)} ($unreadChats)"
                else stringResource(R.string.inbox_tab_messages),
                selected = selectedTab == InboxTab.MESSAGES,
                onClick = { onSelectTab(InboxTab.MESSAGES) },
                modifier = Modifier.weight(1f).testTag("inbox_tab_messages")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedTab == InboxTab.NOTIFICATIONS) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filterOptions) { option ->
                    val selected = option == notificationFilter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) NeonCyan else ObsidianSurfaceVariant)
                            .border(1.dp, if (selected) NeonCyan else ObsidianBorder, RoundedCornerShape(50))
                            .clickable { onSelectNotificationFilter(option) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("inbox_filter_$option")
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) ObsidianBlack else TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredNotifications.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No $notificationFilter notifications yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredNotifications, key = { it.id }) { item ->
                        NotificationCard(
                            item = item,
                            onClick = {
                                item.relatedReelId?.let { onOpenReel(it) }
                            }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    PrototypeNoticeBanner(
                        text = "Prototype Messaging: Conversations run in local state until Firestore messaging is connected."
                    )
                }
                items(chatThreads, key = { it.id }) { thread ->
                    ChatThreadCard(
                        thread = thread,
                        onClick = { onOpenChatThread(thread.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: NotificationItem,
    onClick: () -> Unit
) {
    val (typeIcon, typeColor) = when (item.type) {
        NotificationType.LIKE -> Icons.Filled.Favorite to NeonPink
        NotificationType.COMMENT -> Icons.Filled.ChatBubble to NeonCyan
        NotificationType.FOLLOW -> Icons.Filled.PersonAdd to TricolorSaffron
        NotificationType.MENTION -> Icons.Filled.AlternateEmail to SuccessGreen
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (item.isUnread) ObsidianSurfaceVariant else ObsidianSurface)
            .border(
                1.dp,
                if (item.isUnread) NeonCyan.copy(alpha = 0.35f) else ObsidianBorder,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            CreatorAvatarBadge(
                initials = item.actorInitials,
                accentColor = item.actorColor,
                size = 46.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(typeColor)
                    .border(1.5.dp, ObsidianBlack, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(typeIcon, contentDescription = null, tint = TricolorWhite, modifier = Modifier.size(11.dp))
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.actorHandle,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.message,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = item.timeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            if (item.isUnread) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NeonPink)
                )
            }
        }
    }
}

@Composable
private fun ChatThreadCard(
    thread: ChatThread,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurfaceVariant)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("chat_thread_${thread.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            CreatorAvatarBadge(
                initials = thread.creatorInitials,
                accentColor = thread.creatorColor,
                size = 50.dp
            )
            if (thread.isOnline) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(SuccessGreen)
                        .border(2.dp, ObsidianBlack, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = thread.creatorName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = thread.creatorHandle,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = thread.lastMessagePreview,
                style = MaterialTheme.typography.bodySmall,
                color = if (thread.unreadCount > 0) TextPrimary else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = thread.lastTimeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            if (thread.unreadCount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(NeonPink),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = thread.unreadCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TricolorWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatDetailView(
    thread: ChatThread,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var messageDraft by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Chat Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("chat_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to messages", tint = TextPrimary)
            }
            CreatorAvatarBadge(
                initials = thread.creatorInitials,
                accentColor = thread.creatorColor,
                size = 40.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(thread.creatorName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = if (thread.isOnline) "${thread.creatorHandle} • Online" else thread.creatorHandle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (thread.isOnline) SuccessGreen else TextMuted
                )
            }
        }

        HorizontalDivider(color = ObsidianBorder)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                PrototypeNoticeBanner(
                    text = "Local prototype chat with ${thread.creatorHandle}. Real-time delivery activates with Firestore."
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            items(thread.messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isFromCurrentUser) Arrangement.End else Arrangement.Start
                ) {
                    Column(
                        horizontalAlignment = if (msg.isFromCurrentUser) Alignment.End else Alignment.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (msg.isFromCurrentUser) 18.dp else 4.dp,
                                        bottomEnd = if (msg.isFromCurrentUser) 4.dp else 18.dp
                                    )
                                )
                                .background(
                                    if (msg.isFromCurrentUser) {
                                        Brush.horizontalGradient(listOf(NeonPink, NeonCyan.copy(alpha = 0.85f)))
                                    } else {
                                        Brush.horizontalGradient(listOf(ObsidianSurfaceVariant, ObsidianElevated))
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TricolorWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = msg.timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = ObsidianBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = messageDraft,
                onValueChange = { messageDraft = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input"),
                placeholder = { Text("Message ${thread.creatorName}...", color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedContainerColor = ObsidianSurfaceVariant,
                    unfocusedContainerColor = ObsidianSurfaceVariant,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (messageDraft.isNotBlank()) {
                        onSendMessage(messageDraft)
                        messageDraft = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (messageDraft.isNotBlank()) NeonCyan else ObsidianElevated)
                    .testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = if (messageDraft.isNotBlank()) ObsidianBlack else TextMuted
                )
            }
        }
    }
}

@Composable
private fun InboxTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ObsidianElevated else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                brush = if (selected) Brush.horizontalGradient(listOf(NeonCyan, NeonPink))
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) TextPrimary else TextMuted
        )
    }
}
