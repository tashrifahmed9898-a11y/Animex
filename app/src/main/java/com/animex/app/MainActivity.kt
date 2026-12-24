package com.animex.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Ink = Color(0xFF090B12)
private val Panel = Color(0xFF151A27)
private val Accent = Color(0xFF8B5CF6)
private data class Anime(val id: Int, val title: String, val genre: String, val rating: String, val year: String, val description: String, val episodes: Int, val status: String)
private val MorevnaTest = Anime(-3, "Morevna — Episode 3", "Open-source sci-fi anime", "—", "2018", "A futuristic anime based on a traditional Russian fairy tale. This is a free licensed playback test episode.", 1, "Complete")
private val AttackOnTitan = Anime(-4, "Attack on Titan", "Action · Drama · Fantasy", "9.1", "2013", "Humanity fights for survival behind enormous walls. AniList provides catalogue information; video playback requires an authorised streaming provider.", 25, "Complete")

private suspend fun fetchAnime(search: String): List<Anime> = withContext(Dispatchers.IO) {
    val safe = search.replace("\\", "\\\\").replace("\"", "\\\"")
    val query = """query { Page(page: 1, perPage: 30) { media(type: ANIME, search: ${if (safe.isBlank()) "null" else "\"$safe\""}, sort: POPULARITY_DESC) { id title { romaji english } genres averageScore seasonYear description episodes status } } }"""
    val conn = (URL("https://graphql.anilist.co").openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"; connectTimeout = 12000; readTimeout = 15000; doOutput = true
        setRequestProperty("Content-Type", "application/json")
    }
    try {
        conn.outputStream.use { it.write(JSONObject().put("query", query).toString().toByteArray()) }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val media = JSONObject(body).getJSONObject("data").getJSONObject("Page").getJSONArray("media")
        (0 until media.length()).map { i ->
            val o = media.getJSONObject(i); val t = o.getJSONObject("title")
            val title = t.optString("english").takeIf { it.isNotBlank() } ?: t.optString("romaji", "Untitled")
            val genres = o.optJSONArray("genres")
            val genre = if (genres == null) "Anime" else (0 until genres.length()).joinToString(" · ") { genres.optString(it) }
            Anime(o.optInt("id"), title, genre, if (o.isNull("averageScore")) "—" else String.format("%.1f", o.optDouble("averageScore") / 10.0), if (o.isNull("seasonYear")) "—" else o.optInt("seasonYear").toString(), o.optString("description").replace(Regex("<[^>]*>"), "").replace("&quot;", "\"").replace("&#039;", "'"), o.optInt("episodes"), o.optString("status"))
        }
    } finally { conn.disconnect() }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Ink, surface = Panel)) { AnimexApp() } }
    }
}

@Composable private fun AnimexApp() {
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Anime?>(null) }
    var saved by remember { mutableStateOf(setOf<Int>()) }
    var catalogue by remember { mutableStateOf(emptyList<Anime>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        loading = true; error = false
        try { catalogue = fetchAnime(query.trim()) } catch (_: Exception) { error = true }
        loading = false
    }
    val visible = if (tab == 2) catalogue.filter { it.id in saved } else catalogue
    Surface(Modifier.fillMaxSize(), color = Ink) {
        Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("ANIM", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("EX", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f)); Text("ANIME, YOUR WAY", color = Color.LightGray, fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).background(Panel, RoundedCornerShape(14.dp)).clickable { selected = MorevnaTest }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("FREE LICENSED ANIME TEST", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("Morevna — Episode 3", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Open-source anime · Play inside Animex", color = Color.LightGray, fontSize = 11.sp)
                }
                Text("PLAY  ›", color = Accent, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).background(Panel, RoundedCornerShape(14.dp)).clickable { selected = AttackOnTitan }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("FEATURED ANIME", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold); Text("Attack on Titan", color = Color.White, fontWeight = FontWeight.Bold); Text("Open title page · Official source status", color = Color.LightGray, fontSize = 11.sp) }; Text("VIEW  ›", color = Accent, fontWeight = FontWeight.Bold) }
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), placeholder = { Text("Search anime worldwide...") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(16.dp))
            Text(if (tab == 2) "Your watchlist" else if (query.isBlank()) "Discover anime" else "Search results", Modifier.padding(start = 18.dp, top = 18.dp, bottom = 8.dp), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            when {
                loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Accent); }
                error -> Column(Modifier.weight(1f).padding(22.dp), verticalArrangement = Arrangement.Center) { Text("Could not load anime right now.", color = Color.White); Text("Check your internet and try again.", color = Color.LightGray); Button(onClick = { query = query + " " }) { Text("Retry") } }
                visible.isEmpty() -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(if (tab == 2) "Your watchlist is empty." else "No anime found.", color = Color.LightGray) }
                else -> LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visible, key = { it.id }) { a ->
                        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).clickable { selected = a }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(62.dp, 78.dp).background(Color(0xFF27223B), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Text(a.title.take(1), color = Accent, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(a.title, color = Color.White, fontWeight = FontWeight.Bold); Text(a.genre, color = Color.LightGray, fontSize = 11.sp); Text("★ ${a.rating}  ·  ${a.year}", color = Accent, fontSize = 12.sp) }
                            IconButton(onClick = { saved = if (a.id in saved) saved - a.id else saved + a.id }) { Icon(Icons.Default.Bookmark, null, tint = if (a.id in saved) Accent else Color.Gray) }
                        }
                    }
                }
            }
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(tab == 0, { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Discover") })
                NavigationBarItem(tab == 1, { tab = 1 }, icon = { Icon(Icons.Default.Search, null) }, label = { Text("Search") })
                NavigationBarItem(tab == 2, { tab = 2 }, icon = { Icon(Icons.Default.Bookmark, null) }, label = { Text("Watchlist") })
            }
        }
        selected?.let { a -> AnimeDetails(a, a.id in saved, { saved = if (a.id in saved) saved - a.id else saved + a.id }, { selected = null }) }
    }
}

@Composable private fun AnimeDetails(a: Anime, isSaved: Boolean, toggle: () -> Unit, close: () -> Unit) {
    var selectedEpisode by remember(a.id) { mutableIntStateOf(1) }
    var streamUrl by remember(a.id) { mutableStateOf("") }
    var playingUrl by remember(a.id) { mutableStateOf("") }
    var urlError by remember(a.id) { mutableStateOf(false) }
    var embedUrl by remember(a.id) { mutableStateOf("") }
    var embeddedUrl by remember(a.id) { mutableStateOf("") }
    val episodeCount = a.episodes.coerceIn(1, 100)
    Column(Modifier.fillMaxSize().background(Ink).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(20.dp)) {
        Text("‹  BACK", Modifier.clickable { close() }, color = Accent, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Text(a.title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text("${a.genre}  ·  ${a.year}  ·  ★ ${a.rating}", color = Accent)
        Text("${if (a.episodes > 0) "${a.episodes} episodes" else "Episode count unknown"}  ·  ${a.status}", color = Color.LightGray, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(14.dp))
        Text("Synopsis", color = Color.White, fontWeight = FontWeight.Bold)
        Text(a.description.ifBlank { "Synopsis is not available." }, color = Color.LightGray, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(18.dp))
        Text("Episodes", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Choose an episode, then add a video URL from a source you are authorised to play.", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(5),
            modifier = Modifier.fillMaxWidth().height(((episodeCount.coerceAtMost(50) + 4) / 5 * 46).dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            userScrollEnabled = false
        ) {
            items(episodeCount.coerceAtMost(50)) { index ->
                val ep = index + 1
                Surface(
                    modifier = Modifier.fillMaxWidth().height(40.dp).clickable { selectedEpisode = ep; playingUrl = "" },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selectedEpisode == ep) Accent else Panel
                ) { Box(contentAlignment = Alignment.Center) { Text(ep.toString(), color = Color.White, fontWeight = FontWeight.Bold) } }
            }
        }
        Text("Episode $selectedEpisode", color = Accent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
        if (a.id == -4) {
            Text("OFFICIAL STREAMING STATUS", color = Accent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            Text("No authorised in-app episode embed for Bangladesh has been confirmed. The official provider page may show regional availability or require an account.", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
            Button(onClick = { embeddedUrl = "https://www.crunchyroll.com/series/GR751KNZY/attack-on-titan"; playingUrl = ""; urlError = false }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Open official Crunchyroll page") }
            Text("Animex will only play AOT episodes when a provider-authorised playable embed is available. Catalogue details are separate from video rights.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
        } else if (a.id == -3) {
            Button(onClick = {
                embeddedUrl = "https://invisiblenetwork.tv/embed/watch/archive/commons/72690617"
                playingUrl = ""
                urlError = false
            }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                Text("Play official licensed embed")
            }
            Text("Credit: Morevna Project — Episode 3. Official embed hosted by Invisible Network. Work license: Creative Commons Attribution-ShareAlike 4.0.", color = Color.LightGray, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
            Text("Project and license details: morevnaproject.org/anime/episode-3-new/", color = Accent, fontSize = 11.sp)
        } else {
            OutlinedTextField(streamUrl, { streamUrl = it; urlError = false }, Modifier.fillMaxWidth(), label = { Text("Authorised video URL") }, placeholder = { Text("https://… (.mp4 or .m3u8)") }, singleLine = true, isError = urlError)
            if (urlError) Text("Enter a valid HTTPS video URL.", color = Color(0xFFFF8A80), fontSize = 12.sp)
            Button(onClick = {
                val candidate = streamUrl.trim()
                if (candidate.startsWith("https://") && (candidate.endsWith(".mp4", true) || candidate.contains(".m3u8", true) || candidate.contains("token=") || candidate.contains("video"))) {
                    playingUrl = candidate
                    urlError = false
                } else {
                    urlError = true
                }
            }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Play Episode $selectedEpisode") }
            OutlinedButton(onClick = {
                streamUrl = "https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
                playingUrl = streamUrl
                urlError = false
            }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) { Text("Test player (sample video)") }
            Spacer(Modifier.height(18.dp))
            Text("EXTERNAL STREAMING SOURCE", color = Accent, fontWeight = FontWeight.Bold)
            Text("Paste an official embed/player URL from a provider that permits embedding.", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
            OutlinedTextField(embedUrl, { embedUrl = it }, Modifier.fillMaxWidth(), label = { Text("Official embed URL") }, placeholder = { Text("https://provider.example/embed/...") }, singleLine = true)
            Button(onClick = {
                val candidate = embedUrl.trim()
                if (candidate.startsWith("https://")) {
                    embeddedUrl = candidate
                    playingUrl = ""
                    urlError = false
                } else {
                    urlError = true
                }
            }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Open external player inside Animex") }
            if (urlError) Text("Use a valid HTTPS URL.", color = Color(0xFFFF8A80), fontSize = 12.sp)
        }
        if (embeddedUrl.isNotBlank()) {
            Text("External provider player · Episode $selectedEpisode", color = Accent, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
            OutlinedButton(onClick = { embeddedUrl = "" }, modifier = Modifier.fillMaxWidth()) { Text("Close external player") }
            EmbeddedSourcePlayer(embeddedUrl)
        }
        if (playingUrl.isNotBlank()) {
            Text(if (playingUrl.contains("BigBuckBunny")) "Player test sample — not an anime episode." else "Now playing · Episode $selectedEpisode", color = Accent, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
            LicensedPlayer(playingUrl)
        }
        OutlinedButton(onClick = toggle, modifier = Modifier.padding(top = 10.dp)) { Text(if (isSaved) "Remove from watchlist" else "Add to watchlist") }
        Text("Catalogue data: AniList. Episode video sources must be authorised; this app does not fetch or bypass unofficial streaming sites.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp, bottom = 20.dp))
    }
}

@Composable private fun LicensedPlayer(url: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember(url) { androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply { setMediaItem(androidx.media3.common.MediaItem.fromUri(url)); prepare(); playWhenReady = true } }
    DisposableEffect(player) { onDispose { player.release() } }
    androidx.compose.ui.viewinterop.AndroidView(factory = { c -> androidx.media3.ui.PlayerView(c).apply { this.player = player; useController = true } }, update = { it.player = player }, modifier = Modifier.fillMaxWidth().height(220.dp))
}


@Composable private fun EmbeddedSourcePlayer(url: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val webView = remember(url) {
        android.webkit.WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            webViewClient = android.webkit.WebViewClient()
            webChromeClient = android.webkit.WebChromeClient()
            loadUrl(url)
        }
    }
    DisposableEffect(webView) {
        onDispose { webView.stopLoading(); webView.destroy() }
    }
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { webView },
        modifier = Modifier.fillMaxWidth().height(260.dp)
    )
}
