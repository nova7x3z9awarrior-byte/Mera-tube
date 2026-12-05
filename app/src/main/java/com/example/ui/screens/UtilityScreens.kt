package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.account.SessionState
import com.example.account.SignInFlowState
import com.example.cast.CastDeviceItem
import com.example.cast.CastUiState
import com.example.core.YoutubeThumbnail
import com.example.data.media.NoticeItem
import com.example.data.media.VideoCardItem
import com.example.ui.components.ChannelAvatarCircle
import com.example.ui.components.FlowVideoCard
import com.example.ui.state.SearchUiState
import com.example.ui.theme.FlowColors
import com.example.ui.theme.LocalAppPalette

@Composable
fun SearchScreen(
    state: SearchUiState,
    history: List<String>,
    savedIds: Set<String>,
    likedIds: Set<String>,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenVideo: (VideoCardItem, List<VideoCardItem>) -> Unit,
    onOpenChannel: (String) -> Unit,
    onToggleLike: (VideoCardItem) -> Unit,
    onOpenComments: (VideoCardItem) -> Unit,
    onToggleBookmark: (VideoCardItem) -> Unit,
    onOpenMenu: (VideoCardItem) -> Unit
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("search_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceElevated)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (state.query.isEmpty()) {
                        Text("Search YouTube & Shorts...", color = palette.textSecondary, fontSize = 14.5.sp)
                    }
                    BasicTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = palette.textPrimary, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(palette.accentBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(state.query) }),
                        modifier = Modifier.fillMaxWidth().testTag("search_screen_input")
                    )
                }
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
            IconButton(onClick = { onSubmitSearch(state.query) }, modifier = Modifier.testTag("search_screen_go")) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = palette.textPrimary)
            }
        }

        HorizontalDivider(color = palette.divider)

        when {
            state.isSearching -> {
                FeedLoadingPlaceholder("Searching \"${state.query}\"...")
            }
            state.suggestions.isNotEmpty() && (!state.hasSubmitted || state.results.isEmpty()) -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.suggestions) { sug ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSubmitSearch(sug) }
                                .padding(horizontal = 18.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(sug, color = palette.textPrimary, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            !state.hasSubmitted && state.results.isEmpty() -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (history.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Recent searches", color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                TextButton(onClick = onClearHistory) {
                                    Text("Clear all", color = palette.accentBlue, fontSize = 12.5.sp)
                                }
                            }
                        }
                        items(history, key = { it }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSubmitSearch(item) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(item, color = palette.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteHistory(item) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Delete search item", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    } else {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                Text("Search any video, creator, music, or Short on Suii Tube", color = palette.textSecondary, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
            state.error != null -> {
                FeedErrorState(state.error) { onSubmitSearch(state.query) }
            }
            state.results.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No results found for \"${state.query}\"", color = palette.textSecondary)
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.results, key = { "sr_${it.videoId}" }) { v ->
                        FlowVideoCard(
                            video = v,
                            isSaved = v.videoId in savedIds,
                            isLiked = v.videoId in likedIds,
                            onOpenVideo = { onOpenVideo(v, state.results) },
                            onOpenChannel = { v.channelId?.let(onOpenChannel) },
                            onToggleLike = { onToggleLike(v) },
                            onOpenComments = { onOpenComments(v) },
                            onToggleBookmark = { onToggleBookmark(v) },
                            onOpenMenu = { onOpenMenu(v) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(74.dp)) }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notices: List<NoticeItem>,
    isLoading: Boolean,
    isSignedIn: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenVideo: (VideoCardItem) -> Unit,
    onDismissNotice: (NoticeItem) -> Unit,
    onOpenSignIn: () -> Unit
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("notifications_screen")
    ) {
        SubPageTopBar(
            title = "Notifications",
            onBack = onBack,
            trailing = {
                TextButton(onClick = onRefresh) {
                    Text("Refresh", color = palette.accentBlue)
                }
            }
        )

        when {
            !isSignedIn -> {
                Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Notifications, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Sign in to see channel uploads & reply alerts", color = palette.textPrimary, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onOpenSignIn,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(999.dp)
                        ) { Text("Sign in", fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
            isLoading && notices.isEmpty() -> FeedLoadingPlaceholder("Loading notifications...")
            notices.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("All caught up — no notifications right now", color = palette.textSecondary)
                }
            }
            else -> {
                LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(notices) { n ->
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !n.videoId.isNullOrBlank()) {
                                    val vid = n.videoId ?: return@clickable
                                    onOpenVideo(
                                        VideoCardItem(
                                            videoId = vid,
                                            title = n.title.ifBlank { n.message },
                                            author = n.author,
                                            thumbnailUrl = n.thumbnailUrl ?: YoutubeThumbnail.hqDefault(vid)
                                        )
                                    )
                                }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = n.thumbnailUrl ?: n.videoId?.let { YoutubeThumbnail.hqDefault(it) },
                                    contentDescription = n.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 88.dp, height = 52.dp).clip(RoundedCornerShape(6.dp)).background(palette.surfaceElevated)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title.ifBlank { n.message }, color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("${n.author} • ${n.published ?: ""}", color = palette.textSecondary, fontSize = 12.sp)
                                }
                                if (!n.hideKey.isNullOrBlank()) {
                                    IconButton(onClick = { onDismissNotice(n) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss notification", tint = palette.textSecondary)
                                    }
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
fun AccountSignInScreen(
    session: SessionState,
    signInState: SignInFlowState,
    onBack: () -> Unit,
    onStartSignIn: () -> Unit,
    onCancelSignIn: () -> Unit,
    onSwitchAccount: (String?) -> Unit,
    onSignOutAccount: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.headerBackground)
            .statusBarsPadding()
            .testTag("accounts_signin_screen")
    ) {
        SubPageTopBar(title = "Accounts & Sign-In", onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Surface(color = palette.surface, shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Active Mode", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))
                        val guestSelected = session.activeAccount == null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSwitchAccount(null) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Guest (Local Profile)", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            if (guestSelected) Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = palette.accentBlue)
                        }
                    }
                }
            }

            if (session.accounts.isNotEmpty()) {
                item {
                    Text("Signed-in YouTube Accounts", color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                items(session.accounts, key = { it.id }) { acct ->
                    Surface(
                        color = palette.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onSwitchAccount(acct.id) }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ChannelAvatarCircle(avatarUrl = acct.photoUrl, name = acct.name, sizeDp = 44)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acct.name, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                acct.email?.let { Text(it, color = palette.textSecondary, fontSize = 12.sp) }
                            }
                            if (acct.isActive) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = palette.accentBlue)
                            }
                            IconButton(onClick = { onSignOutAccount(acct.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sign out account", tint = Color(0xFFFCA5A5))
                            }
                        }
                    }
                }
            }

            item {
                Surface(color = palette.surface, shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Add YouTube Account", color = palette.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Uses official Google TV device-code pairing stored encrypted inside Android Keystore.",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        when (signInState) {
                            SignInFlowState.Idle -> {
                                Button(
                                    onClick = onStartSignIn,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text("Generate Sign-In Code", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            SignInFlowState.RequestingCode -> {
                                CircularProgressIndicator(color = palette.accentBlue, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Requesting pairing code from Google...", color = palette.textSecondary, fontSize = 13.sp)
                            }
                            is SignInFlowState.WaitingForUser -> {
                                Text(
                                    text = signInState.userCode,
                                    color = FlowColors.BlueAccent,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 3.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(signInState.verificationUrl, color = palette.textPrimary, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            val url = signInState.verificationUrl.ifBlank { "https://www.google.com/device" }
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = FlowColors.BlueAccent, contentColor = Color.Black),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open Browser", fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(onClick = onCancelSignIn, shape = RoundedCornerShape(999.dp)) {
                                        Text("Cancel", color = palette.textPrimary)
                                    }
                                }
                            }
                            is SignInFlowState.SignedIn -> {
                                Text("Signed in as ${signInState.accountName}", color = FlowColors.BlueAccent, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(onClick = onStartSignIn, shape = RoundedCornerShape(999.dp)) { Text("Add another account") }
                            }
                            is SignInFlowState.Error -> {
                                Text(signInState.message, color = Color(0xFFFCA5A5), fontSize = 13.sp, textAlign = TextAlign.Center)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onStartSignIn,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                    shape = RoundedCornerShape(999.dp)
                                ) { Text("Try Again") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CastDevicesBottomSheet(
    castState: CastUiState,
    onDismiss: () -> Unit,
    onRescan: () -> Unit,
    onSelectDevice: (CastDeviceItem) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSetVolume: (Int) -> Unit,
    onDisconnect: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FlowColors.SheetBackground,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .testTag("cast_devices_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (castState.connectedDevice != null) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                        contentDescription = null,
                        tint = FlowColors.BlueAccent
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cast to Device", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onRescan) {
                    Text(if (castState.isScanning) "Scanning..." else "Scan", color = FlowColors.BlueAccent)
                }
            }

            if (castState.connectedDevice != null) {
                Surface(
                    color = FlowColors.SurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Connected to ${castState.connectedDevice.name}", color = FlowColors.BlueAccent, fontWeight = FontWeight.SemiBold)
                        if (castState.currentTitle.isNotBlank()) {
                            Text(castState.currentTitle, color = Color.White, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onTogglePlayPause) {
                                Icon(
                                    imageVector = if (castState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Remote play/pause",
                                    tint = Color.White
                                )
                            }
                            Slider(
                                value = castState.volume / 100f,
                                onValueChange = { onSetVolume((it * 100).toInt()) },
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            )
                            TextButton(onClick = onDisconnect) {
                                Text("Disconnect", color = Color(0xFFFCA5A5))
                            }
                        }
                    }
                }
            }

            if (!castState.statusMessage.isNullOrBlank()) {
                Text(castState.statusMessage, color = FlowColors.TextSecondary, fontSize = 12.5.sp, modifier = Modifier.padding(vertical = 6.dp))
            }

            if (castState.isScanning && castState.devices.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FlowColors.BlueAccent, modifier = Modifier.size(28.dp))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(castState.devices, key = { it.id }) { dev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectDevice(dev) }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Tv, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text("${dev.protocol.name} • ${dev.address}", color = FlowColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
