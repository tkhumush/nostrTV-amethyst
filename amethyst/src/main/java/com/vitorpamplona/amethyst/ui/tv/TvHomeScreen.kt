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
import com.vitorpamplona.amethyst.model.Account
import com.vitorpamplona.amethyst.ui.screen.AccountState
import com.vitorpamplona.amethyst.ui.screen.AccountStateViewModel
import com.vitorpamplona.amethyst.ui.screen.TV_GUEST_ACCOUNT_PUBKEY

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
    val isGuestAccount = account.signer.pubKey == TV_GUEST_ACCOUNT_PUBKEY
    val browseFocusRequester = remember { FocusRequester() }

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
                    BrowseContent(account)
                }
                TvTab.FOLLOWING -> {
                    if (isGuestAccount) {
                        FollowingLoginPrompt(
                            onLoginClick = {
                                showLoginDialog = true
                            },
                        )
                    } else {
                        FollowingContent(account)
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
    account: Account,
    modifier: Modifier = Modifier,
) {
    // Stream Categories for curated content
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(40.dp),
    ) {
        // Live Now Row
        StreamRow(
            title = "Live Now",
            account = account,
        )

        // Popular Row
        StreamRow(
            title = "Popular",
            account = account,
        )

        // Recent Row
        StreamRow(
            title = "Recent",
            account = account,
        )
    }
}

@Composable
fun FollowingContent(
    account: Account,
    modifier: Modifier = Modifier,
) {
    // Stream Categories for followed streamers
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(40.dp),
    ) {
        StreamRow(
            title = "Live Now - Following",
            account = account,
        )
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
    account: Account,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontSize = 28.sp,
            modifier = Modifier.padding(bottom = 16.dp),
        )

        // Placeholder for stream cards
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
        ) {
            items(5) { index ->
                StreamCard(
                    streamTitle = "Stream $index",
                    streamAuthor = "Streamer $index",
                )
            }
        }
    }
}

@Composable
fun StreamCard(
    streamTitle: String,
    streamAuthor: String,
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
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Placeholder for stream thumbnail
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "LIVE",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 32.sp,
                )
            }

            // Stream info
            Column {
                Text(
                    text = streamTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 18.sp,
                    maxLines = 1,
                )
                Text(
                    text = streamAuthor,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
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
