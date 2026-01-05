# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# Nostr TV - AndroidTV Live Streaming Client

## Project Overview

AndroidTV application for watching Nostr live streams. Forked from [Amethyst](https://github.com/vitorpamplona/amethyst) with focus on live streaming, chat, and zaps for TV viewing experience.

**Core Purpose**: Watch live streams on AndroidTV, view live chat/zaps, and interact with streamers.

## Architecture

```
nostrTV-amethyst/
├── quartz/         # Nostr protocol library (keep - needed for events)
│   └── src/
│       ├── commonMain/    # Nostr protocol, live stream events, zaps
│       └── androidMain/   # Android crypto, storage
├── ammolite/       # Android support utilities (evaluate what's needed)
├── amethyst/       # Android app - WILL BE GUTTED and rebuilt for TV
│   └── src/main/  # Most mobile UI will be removed, replaced with TV UI
├── commons/        # Shared components (evaluate - may not need KMP)
├── desktopApp/     # DELETE - not needed for TV-only app
└── benchmark/      # Evaluate if needed
```

## Target Platform

**AndroidTV ONLY** - Not mobile, not desktop, not multiplatform.

## Tech Stack

| Layer | Technology |
|-------|------------|
| **Platform** | AndroidTV (API 21+) |
| **Core Protocol** | Quartz (Nostr library) |
| **UI** | Jetpack Compose for TV / Leanback |
| **Async** | kotlinx.coroutines + Flow |
| **Network** | OkHttp |
| **Serialization** | Jackson |
| **Build** | Gradle 8.x, Kotlin 2.1.0, Java 21 |

## Core Features (Keep)

### Live Streaming
- NIP-53: Live Activities (live streams)
- Stream discovery and playback
- Stream metadata display

### Chat & Interaction
- View live chat messages during streams
- Send chat messages to streamers
- View zaps to streamers in real-time
- Send zaps to streamers

### Essential NIPs
- NIP-01: Events & relay subscriptions
- NIP-04/17: Private messages (if needed for chat)
- NIP-25: Reactions
- NIP-53: Live Activities
- NIP-57: Zaps

## Reduction Approach

This project takes a **reduction-first approach** - removing unnecessary features from the Amethyst codebase that don't serve AndroidTV live streaming.

### CRITICAL RULE: Always Ask Before Removing

**You MUST follow this workflow when removing features:**

1. **Identify** the feature/code you want to remove
2. **Explain** what the feature does in **simple, non-technical terms**
3. **Ask user** if it's safe to remove
4. **Wait for confirmation** before proceeding
5. **Consider ripple effects** - what depends on this feature?

### Example Removal Flow

```markdown
**Feature to Remove**: Note Feeds (Home timeline)

**What it does**: Shows a scrolling feed of text posts from people you follow,
like Twitter/X. Users can read posts, reply, like, and repost.

**Why remove**: We're only showing live streams, not text posts.

**Potential dependencies**:
- Uses relay subscriptions (we need this for streams)
- Uses event parsing (we need this)
- Uses follow lists (might need for streamer discovery?)

**Question**: Can I remove the note feed UI and related screens?
```

Wait for user response before proceeding.

### Known Future Removals

- **Outbox Model**: Currently kept, plan to remove later (user will decide when)
- **Desktop/KMP support**: Will be removed (desktopApp/, commons/ KMP aspects)
- **Mobile UI patterns**: Bottom navigation, mobile gestures, etc.

## AndroidTV Development

### TV UI Patterns

**10-Foot Interface**: Design for viewing from ~10 feet away
- Large text (minimum 16sp, prefer 18-24sp)
- High contrast colors
- Focus-driven navigation (D-pad/remote)
- Landscape orientation only

**Leanback Library** (if used):
```kotlin
// TV-optimized browse fragment
class StreamBrowseFragment : BrowseSupportFragment()

// TV card presenters
class StreamCardPresenter : Presenter()
```

**Compose for TV**:
```kotlin
// Focus management
@Composable
fun StreamCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.focusable()
    ) {
        // Content
    }
}

// D-pad navigation
LaunchedEffect(Unit) {
    // Handle D-pad center press
}
```

### Navigation Patterns

TV apps use **focused navigation**:
- D-pad Up/Down/Left/Right moves focus
- D-pad Center/Enter = select
- Back button = go back
- No touch gestures

**Typical TV structure**:
```
Home/Browse Screen
├── Live Now (horizontal row)
├── Popular Streams (horizontal row)
└── Following (horizontal row)
    └── Select stream → Stream Player Screen
        ├── Video player (fullscreen)
        ├── Chat overlay (side or bottom)
        └── Zap overlay
```

## Build Commands

### Build & Run
```bash
# Build debug APK
./gradlew :amethyst:assembleDebug

# Install on TV device/emulator
./gradlew :amethyst:installDebug

# Build and install
./gradlew :amethyst:installDebug

# Run tests
./gradlew :amethyst:test
./gradlew :amethyst:connectedAndroidTest
```

### Testing on AndroidTV

**Emulator**:
- Android Studio → AVD Manager → TV tab → Create TV device
- Resolution: 1920x1080 (1080p) or 3840x2160 (4K)

**Physical Device**:
- Enable Developer Options on TV
- Enable ADB debugging
- Connect via `adb connect <TV_IP>:5555`

**Testing Focus Navigation**:
- Use emulator D-pad controls
- Test with physical remote if available
- Ensure all UI elements are reachable via D-pad

## Quartz Library Structure

The Quartz library handles Nostr protocol. For TV streaming, we primarily need:

```kotlin
// Live stream events (NIP-53)
LiveActivitiesEvent

// Zap events (NIP-57)
LnZapEvent, LnZapRequestEvent

// Chat messages (text notes in stream context)
TextNoteEvent

// Relay management
NostrClient, RelayPool
```

**Source structure** (simplified for Android-only):
```
quartz/src/
├── commonMain/    # Core Nostr protocol (keep)
└── androidMain/   # Android-specific (keep)
```

We may simplify this to Android-only later (remove KMP structure).

## Key Nostr Concepts

### Live Streams (NIP-53)
- Streamers create "Live Activity" events (kind 30311)
- Events contain stream metadata: title, description, streaming URL
- Chat happens via regular notes tagged with the stream event

### Zaps (NIP-57)
- Lightning payments to content creators
- Visible as events in the stream
- Display in real-time during streams

### Relay Management
- Connect to Nostr relays (WebSocket servers)
- Subscribe to live stream events
- Send chat messages and zaps

### Outbox Model
**Current Status**: Implemented in codebase, KEEPING FOR NOW

**What it is**: Automatically routes events to the right relays based on user preferences.

**Future**: Will be removed when user decides - for TV, we can use simpler relay logic.

## Code Organization

### What to Keep
- `quartz/` - Core Nostr protocol
- Live streaming event handling
- Zap/chat implementation
- Relay connection management
- Crypto/signing functions

### What to Remove (with user approval)
- Note feeds, timelines
- Image/video uploading
- Profile editing (beyond basic)
- DM threads (unless needed for chat)
- Most NIPs unrelated to streaming
- Desktop app entirely
- Mobile-specific UI patterns

### What to Build
- TV-optimized stream browser
- TV-optimized video player with chat overlay
- D-pad focused navigation
- TV-friendly zap interface
- Large, readable text and UI elements

## Development Workflow

### Before Removing Code

1. **Read the code** to understand what it does
2. **Explain in simple terms** what feature it provides
3. **Identify dependencies** - what else uses this?
4. **Ask user for confirmation** with clear explanation
5. **Proceed only after approval**

### Before Adding Features

1. **Check if Amethyst already has it** - might just need TV UI
2. **Prefer using existing backend** - don't reinvent protocol handling
3. **Focus on TV UX** - all new code should be TV-optimized

## Important Notes

- **Java Version**: Requires Java 21+
- **Build Flavors**: Currently has `fdroid` and `play` variants (may simplify to one)
- **Memory**: Kotlin daemon configured with 12GB max
- **Testing**: Always test on TV emulator or device, not phone
- **Focus Navigation**: Every UI element must be reachable via D-pad

## Resources

- [Nostr NIPs](https://github.com/nostr-protocol/nips)
- [NIP-53: Live Activities](https://github.com/nostr-protocol/nips/blob/master/53.md)
- [NIP-57: Zaps](https://github.com/nostr-protocol/nips/blob/master/57.md)
- [Android TV Development](https://developer.android.com/training/tv)
- [Compose for TV](https://developer.android.com/jetpack/androidx/releases/tv)
- [TV Design Guidelines](https://developer.android.com/design/ui/tv)

## Git Workflow

- Branch: `feat/tv-<feature>` or `fix/tv-<issue>`
- Commits: Conventional commits (`feat:`, `fix:`, `refactor:`, etc.)
- Never use `--no-verify`
