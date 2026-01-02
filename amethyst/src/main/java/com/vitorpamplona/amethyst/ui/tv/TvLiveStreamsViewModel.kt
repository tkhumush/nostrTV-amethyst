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

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vitorpamplona.amethyst.Amethyst
import com.vitorpamplona.amethyst.model.Account
import com.vitorpamplona.amethyst.model.Constants
import com.vitorpamplona.amethyst.model.LocalCache
import com.vitorpamplona.amethyst.model.Note
import com.vitorpamplona.quartz.nip01Core.relay.filters.Filter
import com.vitorpamplona.quartz.nip53LiveActivities.streaming.LiveActivitiesEvent
import com.vitorpamplona.quartz.nip53LiveActivities.streaming.tags.StatusTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Simple data class for displaying live streams on TV
 */
@Immutable
data class TvLiveStream(
    val noteId: String,
    val title: String,
    val author: String,
    val authorPubkey: String,
    val thumbnail: String?,
    val streamUrl: String?,
    val viewerCount: Int?,
    val status: StatusTag.STATUS?,
    val isLive: Boolean,
)

/**
 * ViewModel for managing live stream events on TV
 * Simplified version focused on displaying live streams from followed accounts
 */
class TvLiveStreamsViewModel(
    private val account: Account,
) : ViewModel() {
    private val _liveStreams = MutableStateFlow<List<TvLiveStream>>(emptyList())
    val liveStreams: StateFlow<List<TvLiveStream>> = _liveStreams.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val tvSubscriptionId = "tv-live-streams-${System.currentTimeMillis()}"

    init {
        // Subscribe to relay events for live streams
        subscribeToLiveStreams()

        loadLiveStreams()
        // Refresh every 30 seconds
        viewModelScope.launch(Dispatchers.IO) {
            try {
                while (true) {
                    delay(30000)
                    loadLiveStreams()
                }
            } catch (e: Exception) {
                // Handle cancellation gracefully
                println("TvLiveStreamsViewModel refresh loop cancelled: ${e.message}")
            }
        }
    }

    private fun subscribeToLiveStreams() {
        try {
            println("TvLiveStreamsViewModel: Setting up relay subscription...")

            // Ensure client is connected to relays
            if (!Amethyst.instance.client.isActive()) {
                println("TvLiveStreamsViewModel: Client not active, connecting...")
                Amethyst.instance.client.connect()
            } else {
                println("TvLiveStreamsViewModel: Client already active")
            }

            // Create filter for live stream events
            // Kind 0: Profile metadata (to show streamer names)
            // Kind 30311: Live Activities (the streams themselves)
            // Kind 1311: Live chat messages
            // Kind 9735: Zaps
            val filter =
                Filter(
                    kinds =
                        listOf(
                            0, // Profile metadata
                            30311, // Live Activities
                            1311, // Live chat messages
                            9735, // Zaps
                        ),
                    limit = 100,
                )

            // Default relays for TV
            val tvRelays =
                setOf(
                    Constants.nos,
                    Constants.mom,
                    Constants.bitcoiner,
                    Constants.damus,
                    Constants.primal,
                )

            // Create relay-to-filter map
            val filters = tvRelays.associateWith { listOf(filter) }

            println("TvLiveStreamsViewModel: Subscribing to ${tvRelays.size} relays with filter for kinds: 0, 30311, 1311, 9735")

            // Subscribe to the relays
            Amethyst.instance.client.openReqSubscription(
                subId = tvSubscriptionId,
                filters = filters,
            )

            println("TvLiveStreamsViewModel: Subscription created successfully with ID: $tvSubscriptionId")
        } catch (e: Exception) {
            println("TvLiveStreamsViewModel: Error subscribing to relays: ${e.message}")
            e.printStackTrace()
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            // Close the subscription when ViewModel is cleared
            Amethyst.instance.client.close(tvSubscriptionId)
            println("TvLiveStreamsViewModel: Closed subscription $tvSubscriptionId")
        } catch (e: Exception) {
            println("TvLiveStreamsViewModel: Error closing subscription: ${e.message}")
        }
    }

    private fun loadLiveStreams() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                println("TvLiveStreamsViewModel: Loading live streams...")

                // Get all live activity notes from LocalCache
                val allChannelNotes =
                    try {
                        LocalCache.liveChatChannels.mapNotNull { _, channel ->
                            LocalCache.getAddressableNoteIfExists(channel.address)
                        }
                    } catch (e: Exception) {
                        println("TvLiveStreamsViewModel: Error accessing LocalCache: ${e.message}")
                        emptyList()
                    }

                println("TvLiveStreamsViewModel: Found ${allChannelNotes.size} channel notes")

                // Filter and map to TvLiveStream
                val streams =
                    allChannelNotes
                        .mapNotNull { note ->
                            try {
                                mapNoteToTvLiveStream(note)
                            } catch (e: Exception) {
                                println("TvLiveStreamsViewModel: Error mapping note: ${e.message}")
                                null
                            }
                        }.sortedByDescending { it.isLive } // Live streams first

                println("TvLiveStreamsViewModel: Mapped ${streams.size} streams")

                _liveStreams.value = streams
                _isLoading.value = false
            } catch (e: Exception) {
                println("TvLiveStreamsViewModel: Error in loadLiveStreams: ${e.message}")
                e.printStackTrace()
                _isLoading.value = false
            }
        }
    }

    private fun mapNoteToTvLiveStream(note: Note): TvLiveStream? {
        val event = note.event as? LiveActivitiesEvent ?: return null

        // Get author name
        val author = note.author
        val authorName = author?.toBestDisplayName() ?: "Unknown"

        return TvLiveStream(
            noteId = note.idHex,
            title = event.title() ?: "Untitled Stream",
            author = authorName,
            authorPubkey = event.pubKey,
            thumbnail = event.image()?.ifBlank { null },
            streamUrl = event.streaming(),
            viewerCount = event.currentParticipants(),
            status = event.status(),
            isLive = event.isLive(),
        )
    }

    fun refresh() {
        loadLiveStreams()
    }
}
