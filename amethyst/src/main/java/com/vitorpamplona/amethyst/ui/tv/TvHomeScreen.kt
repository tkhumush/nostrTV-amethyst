/**
 * Copyright (c) 2025 Vitor Pamplona
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to use,
 * copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
 * Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
 * FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN
 * AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION
 * WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */
package com.vitorpamplona.amethyst.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vitorpamplona.amethyst.Amethyst
import com.vitorpamplona.amethyst.model.Account
import com.vitorpamplona.amethyst.ui.screen.AccountState
import com.vitorpamplona.amethyst.ui.screen.AccountStateViewModel
import com.vitorpamplona.amethyst.ui.screen.TV_GUEST_ACCOUNT_PUBKEY
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

/**
 * Main TV Home Screen - Netflix-style browse interface
 * Displays horizontal rows of live streams
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvHomeScreen(
    accountStateViewModel: AccountStateViewModel,
    modifier: Modifier = Modifier,
) {
    // Keep relay services active
    ManageRelayServices()
    ManageWebOkHttp()

    val accountState by accountStateViewModel.accountContent.collectAsState()

    when (val state = accountState) {
        is AccountState.LoggedIn -> {
            TvBrowseScreen(
                account = state.account,
                accountStateViewModel = accountStateViewModel,
                modifier = modifier,
            )
        }
        is AccountState.LoggedOff -> {
            TvLoginPrompt(
                accountStateViewModel = accountStateViewModel,
                modifier = modifier,
            )
        }
        is AccountState.Loading -> {
            TvLoadingScreen(modifier = modifier)
        }
    }
}

@Composable
fun ManageRelayServices() {
    val relayServices by Amethyst.instance.relayProxyClientConnector.relayServices
        .collectAsStateWithLifecycle()
}

@Composable
fun ManageWebOkHttp() {
    val torWebServices by Amethyst.instance.okHttpClients.defaultHttpClient
        .collectAsStateWithLifecycle()
    val openWebServices by Amethyst.instance.okHttpClients.defaultHttpClientWithoutProxy
        .collectAsStateWithLifecycle()
}

enum class TvTab {
    BROWSE,
    FOLLOWING,
}

@Composable
fun TvBrowseScreen(
    account: Account,
    accountStateViewModel: AccountStateViewModel,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(TvTab.BROWSE) }
    var showLoginDialog by remember { mutableStateOf(false) }

    // Safely check if this is the guest account
    val accountPubKey =
        try {
            account.signer.pubKey
        } catch (e: Exception) {
            println("TvBrowseScreen: Error getting pubkey: ${e.message}")
            ""
        }
    val isGuestAccount = accountPubKey == TV_GUEST_ACCOUNT_PUBKEY
    val browseFocusRequester = remember { FocusRequester() }

    // Create ViewModel for live streams
    val liveStreamsViewModel: TvLiveStreamsViewModel =
        remember(accountPubKey) {
            TvLiveStreamsViewModel(account)
        }
    val liveStreams by liveStreamsViewModel.liveStreams.collectAsState()
    val isLoading by liveStreamsViewModel.isLoading.collectAsState()

    // Request focus on Browse tab when screen loads
    LaunchedEffect(Unit) {
        browseFocusRequester.requestFocus()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(start = 48.dp, top = 48.dp, end = 48.dp, bottom = 24.dp),
        ) {
            // Header with App Title and Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // App Title
                Text(
                    text = "Nostr TV",
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = 48.sp,
                )

                // Navigation Tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    TabButton(
                        text = "Browse",
                        selected = selectedTab == TvTab.BROWSE,
                        onClick = { selectedTab = TvTab.BROWSE },
                        focusRequester = browseFocusRequester,
                    )
                    TabButton(
                        text = "Following",
                        selected = selectedTab == TvTab.FOLLOWING,
                        onClick = { selectedTab = TvTab.FOLLOWING },
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Content based on selected tab
            when (selectedTab) {
                TvTab.BROWSE -> {
                    BrowseContent(
                        liveStreams = liveStreams.toImmutableList(),
                        isLoading = isLoading,
                    )
                }
                TvTab.FOLLOWING -> {
                    if (isGuestAccount) {
                        FollowingLoginPrompt(
                            onLoginClick = {
                                showLoginDialog = true
                            },
                        )
                    } else {
                        FollowingContent(
                            liveStreams = liveStreams.toImmutableList(),
                            isLoading = isLoading,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TabButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val backgroundColor =
        if (selected) {
            MaterialTheme.colorScheme.primary
        } else if (isFocused) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        }

    val textColor =
        if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else if (isFocused) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    val borderColor =
        if (isFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        }

    Box(
        modifier =
            modifier
                .padding(horizontal = 8.dp)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ).background(backgroundColor, shape = MaterialTheme.shapes.medium)
                .border(4.dp, borderColor, shape = MaterialTheme.shapes.medium)
                .padding(horizontal = 32.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 24.sp,
            color = textColor,
        )
    }
}

@Composable
fun BrowseContent(
    liveStreams: ImmutableList<TvLiveStream>,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    // Stream Categories for curated content
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(40.dp),
    ) {
        if (isLoading && liveStreams.isEmpty()) {
            // Show loading state
            Text(
                text = "Loading streams...",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 28.sp,
            )
        } else if (liveStreams.isEmpty()) {
            // No streams available
            Text(
                text = "No live streams available",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 28.sp,
            )
        } else {
            // Live Now Row (only live streams)
            val liveNow = liveStreams.filter { it.isLive }
            if (liveNow.isNotEmpty()) {
                StreamRow(
                    title = "Live Now",
                    streams = liveNow.toImmutableList(),
                )
            }

            // All Streams Row
            StreamRow(
                title = "All Streams",
                streams = liveStreams,
            )
        }
    }
}

@Composable
fun FollowingContent(
    liveStreams: ImmutableList<TvLiveStream>,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    // Stream Categories for followed streamers
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(40.dp),
    ) {
        if (isLoading && liveStreams.isEmpty()) {
            Text(
                text = "Loading streams...",
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 28.sp,
            )
        } else {
            StreamRow(
                title = "Live Now - Following",
                streams = liveStreams.filter { it.isLive }.toImmutableList(),
            )
        }
    }
}

@Composable
fun FollowingLoginPrompt(
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val loginFocusRequester = remember { FocusRequester() }

    // Request focus on login button when shown
    LaunchedEffect(Unit) {
        loginFocusRequester.requestFocus()
    }

    val backgroundColor =
        if (isFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }

    val textColor =
        if (isFocused) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        }

    val borderColor =
        if (isFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Login to see your followed streamers",
            style = MaterialTheme.typography.headlineLarge,
            fontSize = 36.sp,
            modifier = Modifier.padding(bottom = 32.dp),
        )
        Box(
            modifier =
                Modifier
                    .focusRequester(loginFocusRequester)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onLoginClick,
                    ).background(backgroundColor, shape = MaterialTheme.shapes.medium)
                    .border(4.dp, borderColor, shape = MaterialTheme.shapes.medium)
                    .padding(horizontal = 48.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Login",
                fontSize = 28.sp,
                color = textColor,
            )
        }
    }
}

@Composable
fun StreamRow(
    title: String,
    streams: ImmutableList<TvLiveStream>,
    modifier: Modifier = Modifier,
) {
    if (streams.isEmpty()) return

    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontSize = 28.sp,
            modifier = Modifier.padding(bottom = 16.dp),
        )

        // Stream cards
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
        ) {
            items(streams.size) { index ->
                val stream = streams[index]
                StreamCard(
                    stream = stream,
                    onClick = {
                        // TODO: Navigate to stream player
                    },
                )
            }
        }
    }
}

@Composable
fun StreamCard(
    stream: TvLiveStream,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor =
        if (isFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        }

    val elevation =
        if (isFocused) {
            CardDefaults.cardElevation(defaultElevation = 8.dp)
        } else {
            CardDefaults.cardElevation(defaultElevation = 4.dp)
        }

    Card(
        modifier =
            modifier
                .width(320.dp)
                .height(180.dp)
                .border(4.dp, borderColor, shape = MaterialTheme.shapes.medium)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
        elevation = elevation,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // TODO: Add thumbnail image
            // For now show colored background
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (stream.isLive) {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 32.sp,
                    )
                }
            }

            // Stream info overlay at bottom
            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(
                            Color.Black.copy(alpha = 0.7f),
                        ).padding(12.dp),
            ) {
                Text(
                    text = stream.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 16.sp,
                    maxLines = 1,
                    color = Color.White,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stream.author,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    stream.viewerCount?.let {
                        Text(
                            text = "$it viewers",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TvLoginPrompt(
    accountStateViewModel: AccountStateViewModel,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val guestFocusRequester = remember { FocusRequester() }

    // Request focus on guest button when shown
    LaunchedEffect(Unit) {
        guestFocusRequester.requestFocus()
    }

    val backgroundColor =
        if (isFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }

    val textColor =
        if (isFocused) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        }

    val borderColor =
        if (isFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Welcome to Nostr TV",
                style = MaterialTheme.typography.displayLarge,
                fontSize = 48.sp,
                modifier = Modifier.padding(bottom = 24.dp),
            )
            Text(
                text = "Browse curated streams or login to see your follows",
                style = MaterialTheme.typography.titleLarge,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 32.dp),
            )
            Box(
                modifier =
                    Modifier
                        .focusRequester(guestFocusRequester)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                accountStateViewModel.loginWithGuestAccount()
                            },
                        ).background(backgroundColor, shape = MaterialTheme.shapes.medium)
                        .border(4.dp, borderColor, shape = MaterialTheme.shapes.medium)
                        .padding(horizontal = 48.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Continue as Guest",
                    fontSize = 28.sp,
                    color = textColor,
                )
            }
        }
    }
}

@Composable
fun TvLoadingScreen(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Loading...",
                style = MaterialTheme.typography.displayLarge,
                fontSize = 48.sp,
            )
        }
    }
}

/**
 * ViewModelFactory for TvLiveStreamsViewModel
 */
class TvLiveStreamsViewModelFactory(
    private val account: Account,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TvLiveStreamsViewModel::class.java)) {
            return TvLiveStreamsViewModel(account) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
