package app.betar.comm.ui.screens.feed

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.betar.comm.messaging.CommunityNote
import app.betar.comm.messaging.ContentOrigin
import app.betar.comm.messaging.FeedMessenger
import app.betar.comm.messaging.FeedPost
import app.betar.comm.messaging.NOTE_CONFIRMED_THRESHOLD
import app.betar.comm.messaging.NotesMessenger
import app.betar.comm.messaging.Rating
import app.betar.comm.messaging.RatingsMessenger
import app.betar.comm.messaging.RoomPrecision
import app.betar.comm.messaging.communityScore
import app.betar.comm.nostr.RelayBridge
import app.betar.comm.ui.components.BetarButton
import app.betar.comm.ui.components.BetarButtonStyle
import app.betar.comm.ui.components.BetarSheet
import app.betar.comm.ui.components.BetarTopBar
import app.betar.comm.ui.components.CircleIconButton
import app.betar.comm.ui.components.EmptyState
import app.betar.comm.ui.components.Identicon
import app.betar.comm.ui.components.LargeTitleHeader
import app.betar.comm.ui.components.ListRow
import app.betar.comm.ui.components.MonoId
import app.betar.comm.ui.components.SectionHeader
import app.betar.comm.ui.components.SheetGroup
import app.betar.comm.ui.components.relativeTime
import app.betar.comm.ui.screens.onboarding.IdentityStore
import app.betar.comm.ui.theme.BetarColors
import app.betar.comm.ui.theme.PillShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

private const val POST_MAX_LENGTH = 280
private const val EXPLANATION_MAX_LENGTH = 150
private const val POLL_INTERVAL_MS = 1000L
// Budget, not a hard cap: the loop below stops at the first JPEG quality step at or under this,
// or gives up at MIN_QUALITY and ships whatever that produced. Small enough that a thumbnail
// doesn't dominate an envelope's cost on a slow BLE link, generous enough to still look like a
// real photo.
private const val THUMBNAIL_TARGET_BYTES = 20_000
private const val THUMBNAIL_MAX_DIMENSION = 320
private const val JPEG_MIN_QUALITY = 30

/** Decodes [uri] downsampled (never loads the full-resolution bitmap into memory), then
 *  re-encodes as JPEG, stepping quality down until the result fits [THUMBNAIL_TARGET_BYTES] or
 *  hits [JPEG_MIN_QUALITY]. Re-encoding through [Bitmap] does not carry EXIF through:
 *  `BitmapFactory` decodes pixel data only, and `Bitmap.compress` writes a fresh JPEG with no
 *  metadata segment. Returns null if the image can't be decoded. */
private fun decodeAndCompressThumbnail(context: android.content.Context, uri: Uri): ByteArray? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
    // `||`, not `&&`: THUMBNAIL_MAX_DIMENSION bounds the LARGER side, so downsampling continues
    // until BOTH sides are under it (a 4000x200 panorama would otherwise stay undersampled).
    var sampleSize = 1
    while (bounds.outWidth / (sampleSize * 2) >= THUMBNAIL_MAX_DIMENSION || bounds.outHeight / (sampleSize * 2) >= THUMBNAIL_MAX_DIMENSION) {
        sampleSize *= 2
    }
    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOptions) } ?: return null

    var quality = 85
    var bytes: ByteArray
    do {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        bytes = out.toByteArray()
        quality -= 15
    } while (bytes.size > THUMBNAIL_TARGET_BYTES && quality >= JPEG_MIN_QUALITY)
    bitmap.recycle()
    return bytes
}

private sealed class FeedRoute {
    object List : FeedRoute()
    object NewPost : FeedRoute()
    data class Detail(val postId: String) : FeedRoute()
    data class AddNote(val postId: String) : FeedRoute()
}

/** rememberSaveable can only put Bundle-compatible values into saved state. A plain sealed
 *  class isn't one, and the first composition of the Feed tab crashed with
 *  IllegalArgumentException on every launch after onboarding (found on-device 2026-11-29).
 *  This stores the route as a String instead. */
private val FeedRouteSaver = Saver<MutableState<FeedRoute>, String>(
    save = { state ->
        when (val r = state.value) {
            FeedRoute.List -> "list"
            FeedRoute.NewPost -> "new"
            is FeedRoute.Detail -> "detail:${r.postId}"
            is FeedRoute.AddNote -> "note:${r.postId}"
        }
    },
    restore = { s ->
        mutableStateOf(
            when {
                s == "new" -> FeedRoute.NewPost
                s.startsWith("detail:") -> FeedRoute.Detail(s.removePrefix("detail:"))
                s.startsWith("note:") -> FeedRoute.AddNote(s.removePrefix("note:"))
                else -> FeedRoute.List
            },
        )
    },
)

private val Rooms = listOf(RoomPrecision.BLOCK, RoomPrecision.CITY, RoomPrecision.REGION, RoomPrecision.COUNTRY)

private fun roomName(precision: Int): String = when (precision) {
    RoomPrecision.BLOCK -> "Your block"
    RoomPrecision.CITY -> "Your city"
    RoomPrecision.REGION -> "Your region"
    else -> "Your country"
}

private fun roomReach(precision: Int): String = when (precision) {
    RoomPrecision.BLOCK -> "A few streets around you"
    RoomPrecision.CITY -> "Your town or city"
    RoomPrecision.REGION -> "Your state or province"
    else -> "Your whole country"
}

/** The author line shows the signer's short ID, or the post's own ID for an unsigned post. */
private fun authorSeed(post: FeedPost): String = post.signerKeyHex ?: post.idHex

/**
 * Feed tab: geohash-scoped rooms, newest first, no ranking (redesign 2026-12-04, preview draft 3).
 * Header: room name as a picker + signal pill + New post. Posts are rows with hairlines, never
 * cards. Each post's ⋯ menu leads with Add a note (Community Notes).
 */
@Composable
fun FeedTab(feedMessenger: FeedMessenger, notesMessenger: NotesMessenger, relayBridge: RelayBridge, ratingsMessenger: RatingsMessenger) {
    var route by rememberSaveable(saver = FeedRouteSaver) { mutableStateOf<FeedRoute>(FeedRoute.List) }
    var activeRoom by rememberSaveable { mutableStateOf(RoomPrecision.BLOCK) }

    LaunchedEffect(Unit) {
        while (true) {
            feedMessenger.pollForNewPosts()
            notesMessenger.pollForNewNotes()
            relayBridge.tick()
            ratingsMessenger.pollForNewRatings()
            delay(POLL_INTERVAL_MS)
        }
    }

    /** True if any note on [postId] has reached [NOTE_CONFIRMED_THRESHOLD] net helpful votes.
     *  No server or relay can delete anything, but a confirmed note makes each person's own
     *  client warn on the post, tap-to-reveal rather than hidden outright. */
    fun isFlagged(postId: String): Boolean =
        notesMessenger.notesFor(postId).any { communityScore(it.idHex, ratingsMessenger.ratings) >= NOTE_CONFIRMED_THRESHOLD }

    fun confirmedNote(postId: String): CommunityNote? =
        notesMessenger.notesFor(postId).firstOrNull { communityScore(it.idHex, ratingsMessenger.ratings) >= NOTE_CONFIRMED_THRESHOLD }

    BackHandler(enabled = route != FeedRoute.List) {
        route = when (val r = route) {
            is FeedRoute.AddNote -> FeedRoute.Detail(r.postId)
            else -> FeedRoute.List
        }
    }

    when (val current = route) {
        is FeedRoute.List -> FeedListScreen(
            posts = feedMessenger.posts,
            activeRoom = activeRoom,
            onRoomSelected = { activeRoom = it },
            onOpenPost = { post -> route = FeedRoute.Detail(post.idHex) },
            onAddNote = { post -> route = FeedRoute.AddNote(post.idHex) },
            onNewPost = { route = FeedRoute.NewPost },
            isFlagged = ::isFlagged,
            confirmedNote = ::confirmedNote,
        )
        is FeedRoute.NewPost -> NewPostScreen(
            defaultRoom = activeRoom,
            onPost = { text, room, thumbnail ->
                if (feedMessenger.post(text, room, thumbnail)) route = FeedRoute.List
            },
            onCancel = { route = FeedRoute.List },
        )
        is FeedRoute.Detail -> {
            val post = feedMessenger.posts.find { it.idHex == current.postId }
            if (post == null) {
                route = FeedRoute.List
            } else {
                PostDetailScreen(
                    post = post,
                    notes = notesMessenger.notesFor(post.idHex),
                    ratings = ratingsMessenger.ratings,
                    isFlagged = isFlagged(post.idHex),
                    onRate = { noteId, helpful -> ratingsMessenger.rate(noteId, helpful) },
                    onAddNote = { route = FeedRoute.AddNote(post.idHex) },
                    onBack = { route = FeedRoute.List },
                )
            }
        }
        is FeedRoute.AddNote -> {
            val post = feedMessenger.posts.find { it.idHex == current.postId }
            if (post == null) {
                route = FeedRoute.List
            } else {
                AddNoteScreen(
                    post = post,
                    onSubmit = { link1, link2, explanation ->
                        val ok = notesMessenger.addNote(post.idHex, link1, link2, explanation)
                        if (ok) route = FeedRoute.Detail(post.idHex)
                        ok
                    },
                    onCancel = { route = FeedRoute.Detail(post.idHex) },
                )
            }
        }
    }
}

// =====================================================================================  list

@Composable
private fun FeedListScreen(
    posts: List<FeedPost>,
    activeRoom: Int,
    onRoomSelected: (Int) -> Unit,
    onOpenPost: (FeedPost) -> Unit,
    onAddNote: (FeedPost) -> Unit,
    onNewPost: () -> Unit,
    isFlagged: (String) -> Boolean,
    confirmedNote: (String) -> CommunityNote?,
) {
    var revealed by rememberSaveable { mutableStateOf(setOf<String>()) }
    // Hiding is local only: nothing is deleted anywhere, this device just stops showing it.
    var hidden by rememberSaveable { mutableStateOf(setOf<String>()) }
    var roomSheet by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<FeedPost?>(null) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val roomPosts = posts.filter { it.roomPrecision == activeRoom && it.idHex !in hidden }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            LargeTitleHeader(
                title = roomName(activeRoom),
                onTitleClick = { roomSheet = true },
                subtitle = "${roomReach(activeRoom)} · newest first, no ranking",
            ) {
                CircleIconButton(Icons.Rounded.EditNote, "New post", onNewPost, tint = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator)
        }
        if (roomPosts.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.CellTower,
                    title = "Nothing here yet",
                    body = "Posts from people in ${roomName(activeRoom).lowercase()} show up here, newest first. They arrive over nearby phones, or through a relay when one is on.",
                ) { BetarButton("Write the first post", onNewPost, style = BetarButtonStyle.Tonal) }
            }
        } else {
            items(roomPosts, key = { it.idHex }) { post ->
                val flagged = isFlagged(post.idHex) && post.idHex !in revealed
                PostRow(
                    post = post,
                    flagged = flagged,
                    note = if (flagged) null else confirmedNote(post.idHex),
                    onClick = { if (flagged) revealed = revealed + post.idHex else onOpenPost(post) },
                    onReply = { onOpenPost(post) },
                    onShare = { sharePost(context, post) },
                    onMore = { menuFor = post },
                )
            }
        }
    }

    if (roomSheet) {
        BetarSheet(onDismiss = { roomSheet = false }) {
            Text("Choose a room", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 4.dp))
            Text(
                "Rooms are areas on a map grid. A bigger room reaches more people and says less about where you are.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
            )
            SheetGroup {
                Rooms.forEachIndexed { i, p ->
                    ListRow(
                        title = roomName(p),
                        subtitle = roomReach(p),
                        trailing = if (p == activeRoom) {
                            { Icon(Icons.Rounded.Check, "Selected", tint = MaterialTheme.colorScheme.primary) }
                        } else null,
                        divider = i < Rooms.lastIndex,
                        onClick = { onRoomSelected(p); roomSheet = false },
                    )
                }
            }
        }
    }

    menuFor?.let { post ->
        BetarSheet(onDismiss = { menuFor = null }) {
            SheetGroup {
                ListRow(
                    title = "Add a note",
                    subtitle = "Add context readers can rate. It shows once people who usually disagree rate it helpful.",
                    icon = Icons.Rounded.AddComment,
                    iconColor = MaterialTheme.colorScheme.primary,
                    chevron = true,
                    onClick = { menuFor = null; onAddNote(post) },
                )
            }
            SheetGroup {
                ListRow(
                    title = "Copy text",
                    icon = Icons.Rounded.ContentCopy,
                    divider = true,
                    onClick = { clipboard.setText(AnnotatedString(post.text)); menuFor = null },
                )
                ListRow(
                    title = "Hide this post",
                    subtitle = "Only on this phone. Nothing is deleted.",
                    icon = Icons.Outlined.VisibilityOff,
                    onClick = { hidden = hidden + post.idHex; menuFor = null },
                )
            }
        }
    }
}

private fun sharePost(context: android.content.Context, post: FeedPost) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, post.text)
    }
    context.startActivity(Intent.createChooser(send, null))
}

@Composable
private fun OriginMark(origin: ContentOrigin) {
    val mesh = origin == ContentOrigin.Mesh
    Icon(
        if (mesh) Icons.Rounded.CellTower else Icons.Rounded.Public,
        contentDescription = if (mesh) "Arrived over nearby phones" else "Arrived through a relay",
        tint = if (mesh) MaterialTheme.colorScheme.primary else BetarColors.extended.relay,
        modifier = Modifier.size(16.dp),
    )
}

@Composable
private fun PostRow(
    post: FeedPost,
    flagged: Boolean,
    note: CommunityNote?,
    onClick: () -> Unit,
    onReply: () -> Unit,
    onShare: () -> Unit,
    onMore: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val seed = authorSeed(post)
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Identicon(seed, 44.dp)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    MonoId(IdentityStore.shortIdFrom(seed), color = colors.onSurface)
                    Text("· ${relativeTime(post.postedAtSeconds)}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    Spacer(Modifier.weight(1f))
                    OriginMark(post.origin)
                    CircleIconButton(Icons.Rounded.MoreHoriz, "More", onMore, tint = colors.onSurfaceVariant, filled = false, modifier = Modifier.size(36.dp))
                }
                if (flagged) {
                    Row(
                        Modifier
                            .padding(top = 4.dp, end = 8.dp)
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(BetarColors.extended.warningContainer)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.GppMaybe, null, tint = BetarColors.extended.warning, modifier = Modifier.size(20.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Readers flagged this post", style = MaterialTheme.typography.titleSmall)
                            Text("A Community Note says it's misleading. Tap to show it.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                } else {
                    Text(post.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 8.dp))
                    post.thumbnailBytes?.let { bytes ->
                        val bmp = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.padding(top = 8.dp, end = 8.dp).fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.medium),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    if (note != null) NoteBox(note, Modifier.padding(top = 8.dp, end = 8.dp))
                }
                Row(Modifier.padding(top = 2.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    CircleIconButton(Icons.Outlined.ChatBubbleOutline, "Open post and notes", onReply, tint = colors.onSurfaceVariant, filled = false)
                    CircleIconButton(Icons.Outlined.IosShare, "Share", onShare, tint = colors.onSurfaceVariant, filled = false)
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator, modifier = Modifier.padding(start = 72.dp))
    }
}

/** "Readers added context" box under a post that has a confirmed note. */
@Composable
private fun NoteBox(note: CommunityNote, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Readers added context", style = MaterialTheme.typography.titleSmall)
        Text(note.explanation, style = MaterialTheme.typography.bodyMedium)
        Text(note.link1, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(note.link2, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// =====================================================================================  compose

@Composable
private fun NewPostScreen(defaultRoom: Int, onPost: (String, Int, ByteArray?) -> Unit, onCancel: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var room by rememberSaveable { mutableStateOf(defaultRoom) }
    var geohash by rememberSaveable { mutableStateOf<String?>(null) }
    var locating by remember { mutableStateOf(false) }
    var thumbnailBytes by remember { mutableStateOf<ByteArray?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val imagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                thumbnailBytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    decodeAndCompressThumbnail(context, uri)
                }
            }
        }
    }

    fun locate() {
        locating = true
        scope.launch {
            val location = app.betar.comm.location.LocationHelper.getOneShotLocation(context)
            if (location != null) {
                // Geohash length matches the room tier the user picked, never more precise: a
                // fixed precision=7 request used to override a CITY/REGION/COUNTRY choice with
                // the most location-revealing tier.
                val geohashPrecisionForRoom = when (room) {
                    RoomPrecision.BLOCK -> 7
                    RoomPrecision.CITY -> 5
                    RoomPrecision.REGION -> 3
                    else -> 1
                }
                geohash = app.betar.comm.location.encodeGeohash(location.latitude, location.longitude, precision = geohashPrecisionForRoom)
            }
            locating = false
        }
    }

    // Android 12+ ignores a request for ACCESS_FINE_LOCATION on its own: FINE and COARSE are
    // asked for together, and either one is enough for a room geohash.
    val locationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
    ) { result -> if (result.values.any { it }) locate() }

    val canPost = text.isNotBlank() && text.length <= POST_MAX_LENGTH

    Column(Modifier.fillMaxSize().imePadding()) {
        BetarTopBar(
            title = "New post",
            leading = { BetarButton("Cancel", onCancel, style = BetarButtonStyle.Text) },
        ) {
            BetarButton("Post", { onPost(text, room, thumbnailBytes) }, enabled = canPost, small = true, modifier = Modifier.padding(end = 8.dp))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Rooms) { p ->
                    RoomChip(roomName(p), selected = p == room) { room = p; geohash = null }
                }
            }
            Box {
                if (text.isEmpty()) {
                    Text("What's happening nearby?", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal), color = MaterialTheme.colorScheme.outline)
                }
                BasicTextField(
                    value = text,
                    onValueChange = { if (it.length <= POST_MAX_LENGTH) text = it },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                )
            }
            thumbnailBytes?.let { bytes ->
                val bmp = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                if (bmp != null) {
                    Box {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Attached image",
                            modifier = Modifier.fillMaxWidth().height(200.dp).clip(MaterialTheme.shapes.medium),
                            contentScale = ContentScale.Crop,
                        )
                        CircleIconButton(Icons.Rounded.Close, "Remove image", { thumbnailBytes = null }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
                    }
                    Text(
                        "Nearby phones get a small preview. The full image travels once a relay is reached.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (geohash != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text("Tagged to ${roomName(room).lowercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MonoId(geohash!!)
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(
                Icons.Outlined.Image,
                "Add image",
                { imagePickerLauncher.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                tint = MaterialTheme.colorScheme.primary,
                filled = false,
            )
            CircleIconButton(
                Icons.Outlined.LocationOn,
                if (locating) "Finding your location" else "Tag my location",
                {
                    if (locating) return@CircleIconButton
                    if (app.betar.comm.hasAnyLocationPermission(context)) locate()
                    else locationPermissionLauncher.launch(app.betar.comm.locationPermissions)
                },
                tint = MaterialTheme.colorScheme.primary,
                filled = false,
            )
            if (locating) Text("Locating…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            val left = POST_MAX_LENGTH - text.length
            Text(
                "$left",
                style = MaterialTheme.typography.labelSmall,
                color = if (left <= 20) BetarColors.extended.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
    }
}

@Composable
private fun RoomChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Text(
        label,
        modifier = Modifier
            .clip(PillShape)
            .background(if (selected) colors.primaryContainer else colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        color = if (selected) colors.primary else colors.onSurface,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
    )
}

// =====================================================================================  detail

@Composable
private fun PostDetailScreen(
    post: FeedPost,
    notes: List<CommunityNote>,
    ratings: List<Rating>,
    isFlagged: Boolean,
    onRate: (String, Boolean) -> Unit,
    onAddNote: () -> Unit,
    onBack: () -> Unit,
) {
    var revealedHere by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val seed = authorSeed(post)

    Column(Modifier.fillMaxSize()) {
        BetarTopBar(title = "Post", onBack = onBack, backLabel = "Feed")
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Identicon(seed, 48.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MonoId(IdentityStore.shortIdFrom(seed), color = colors.onSurface)
                        Text(
                            "${relativeTime(post.postedAtSeconds)} ago · ${roomName(post.roomPrecision).lowercase()}" +
                                if (post.signatureValid) " · signed" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    OriginMark(post.origin)
                }
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isFlagged && !revealedHere) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(BetarColors.extended.warningContainer)
                                .clickable { revealedHere = true }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.GppMaybe, null, tint = BetarColors.extended.warning)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Readers flagged this post", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "No server or relay can remove it. This phone is only hiding it. Tap to show it anyway.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        Text(post.text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize, lineHeight = MaterialTheme.typography.headlineSmall.lineHeight))
                        post.thumbnailBytes?.let { bytes ->
                            val bmp = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxWidth().height(240.dp).clip(MaterialTheme.shapes.medium),
                                    contentScale = ContentScale.Crop,
                                )
                                Text("Preview from nearby phones. The full image arrives once a relay is reached.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item {
                SectionHeader("Community notes") {
                    BetarButton("Add a note", onAddNote, style = BetarButtonStyle.Text, small = true)
                }
                if (notes.isEmpty()) {
                    Text(
                        "No notes yet. If this post is missing context, add a note with two sources.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            items(notes, key = { it.idHex }) { note ->
                val score = communityScore(note.idHex, ratings)
                val confirmed = score >= NOTE_CONFIRMED_THRESHOLD
                Column(
                    Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(colors.surfaceContainer)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(note.explanation, style = MaterialTheme.typography.bodyMedium)
                    Text(note.link1, style = MaterialTheme.typography.bodySmall, color = colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(note.link2, style = MaterialTheme.typography.bodySmall, color = colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    HorizontalDivider(thickness = 0.5.dp, color = BetarColors.extended.separator, modifier = Modifier.padding(vertical = 4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(7.dp).clip(PillShape).background(if (confirmed) colors.primary else colors.outline))
                        Text(
                            if (confirmed) "Shown to everyone · $score helpful" else "Needs ratings · $score helpful",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        BetarButton("Helpful", { onRate(note.idHex, true) }, style = BetarButtonStyle.Tonal, small = true, icon = Icons.Rounded.ThumbUp)
                        CircleIconButton(Icons.Rounded.ThumbDown, "Not helpful", { onRate(note.idHex, false) }, tint = colors.onSurfaceVariant, modifier = Modifier.size(34.dp))
                    }
                }
            }
        }
    }
}

// =====================================================================================  add note

@Composable
private fun AddNoteScreen(post: FeedPost, onSubmit: (String, String, String) -> Boolean, onCancel: () -> Unit) {
    var link1 by rememberSaveable { mutableStateOf("") }
    var link2 by rememberSaveable { mutableStateOf("") }
    var explanation by rememberSaveable { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    val ready = link1.isNotBlank() && link2.isNotBlank() && explanation.isNotBlank() && explanation.length <= EXPLANATION_MAX_LENGTH

    Column(Modifier.fillMaxSize().imePadding()) {
        BetarTopBar(
            title = "Add a note",
            leading = { BetarButton("Cancel", onCancel, style = BetarButtonStyle.Text) },
        ) {
            BetarButton(
                "Submit",
                { failed = !onSubmit(link1.trim(), link2.trim(), explanation.trim()) },
                enabled = ready,
                small = true,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // The post being noted, quoted small so the writer stays on topic.
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Identicon(authorSeed(post), 28.dp)
                Text(post.text, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Text(
                "A note needs two sources and a short explanation. It shows on the post once people who usually disagree rate it helpful. No moderator decides.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NoteField("Source 1", link1, "https://…") { link1 = it }
            NoteField("Source 2", link2, "https://…") { link2 = it }
            NoteField("Explanation", explanation, "What's missing or wrong, in your own words", minHeight = 96) {
                if (it.length <= EXPLANATION_MAX_LENGTH) explanation = it
            }
            Text(
                "${EXPLANATION_MAX_LENGTH - explanation.length} characters left",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
            if (failed) {
                Text("Couldn't send the note. Check both links start with https:// and try again.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun NoteField(label: String, value: String, placeholder: String, minHeight: Int = 52, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 16.dp, vertical = 15.dp),
        ) {
            if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.outline)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
