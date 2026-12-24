package com.animex.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF090B12)
private val Panel = Color(0xFF151A27)
private val Accent = Color(0xFF8B5CF6)
private data class Anime(val title: String, val genre: String, val rating: String, val year: String)
private val catalog = listOf(
    Anime("Skybound Chronicles", "Adventure · Fantasy", "9.2", "2026"),
    Anime("Neon Ronin", "Action · Sci-Fi", "8.9", "2025"),
    Anime("Whispering Sakura", "Drama · Romance", "8.7", "2025"),
    Anime("The Last Celestial", "Fantasy · Mystery", "9.0", "2026"),
    Anime("Midnight Academy", "Supernatural · School", "8.5", "2024")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Ink, surface = Panel)) { AnimexApp() } }
    }
}

@Composable
private fun AnimexApp() {
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Anime?>(null) }
    var saved by remember { mutableStateOf(setOf<String>()) }
    val filtered = catalog.filter { it.title.contains(query.trim(), true) || it.genre.contains(query.trim(), true) }

    Surface(Modifier.fillMaxSize(), color = Ink) {
        Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("ANIM", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("EX", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text("ANIME, YOUR WAY", color = Color.LightGray, fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                placeholder = { Text("Search anime or genre...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Text("✕", color = Color.LightGray)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            when (tab) {
                1 -> {
                    SectionTitle(if (query.isBlank()) "Explore anime" else "Search results")
                    AnimeList(filtered, saved, { selected = it }, { title -> saved = if (title in saved) saved - title else saved + title })
                    if (filtered.isEmpty()) Text("No anime found. Try another title or genre.", Modifier.padding(20.dp), color = Color.LightGray)
                }
                2 -> {
                    SectionTitle("Your watchlist")
                    AnimeList(catalog.filter { it.title in saved }, saved, { selected = it }, { title -> saved = if (title in saved) saved - title else saved + title })
                    if (saved.isEmpty()) Text("Your watchlist is empty. Bookmark an anime to save it here.", Modifier.padding(20.dp), color = Color.LightGray)
                }
                else -> {
                    if (query.isNotBlank()) {
                        SectionTitle("Search results")
                        AnimeList(filtered, saved, { selected = it }, { title -> saved = if (title in saved) saved - title else saved + title })
                        if (filtered.isEmpty()) Text("No anime found. Try another title or genre.", Modifier.padding(20.dp), color = Color.LightGray)
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 18.dp)) {
                            item {
                                Column(Modifier.padding(horizontal = 18.dp).fillMaxWidth().background(Panel, RoundedCornerShape(24.dp)).padding(22.dp)) {
                                    Text("YOUR NEXT\\nANIME OBSESSION", color = Color.White, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
                                    Spacer(Modifier.height(10.dp))
                                    Text("Discover worlds beyond imagination.", color = Color.LightGray, fontSize = 13.sp)
                                    Spacer(Modifier.height(18.dp))
                                    Button(onClick = { selected = catalog.first() }, colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Explore featured") }
                                }
                                SectionTitle("Trending now")
                            }
                            item { AnimeRow(catalog.take(3), saved, { selected = it }, { title -> saved = if (title in saved) saved - title else saved + title }) }
                            item { SectionTitle("Popular picks") }
                            items(catalog.drop(2)) { anime -> AnimeCard(anime, anime.title in saved, { selected = anime }, { saved = if (anime.title in saved) saved - anime.title else saved + anime.title }) }
                        }
                    }
                }
            }
            NavigationBar(containerColor = Panel) {
                NavigationBarItem(tab == 0, { tab = 0; query = "" }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home") })
                NavigationBarItem(tab == 1, { tab = 1 }, icon = { Icon(Icons.Default.Search, null) }, label = { Text("Search") })
                NavigationBarItem(tab == 2, { tab = 2 }, icon = { Icon(Icons.Default.Bookmark, null) }, label = { Text("Watchlist") })
            }
        }
        selected?.let { anime -> AnimeDetails(anime, anime.title in saved, { saved = if (anime.title in saved) saved - anime.title else saved + anime.title }, { selected = null }) }
    }
}
@Composable private fun SectionTitle(title: String) { Text(title, Modifier.padding(start = 18.dp, top = 22.dp, bottom = 12.dp), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold) }
@Composable private fun AnimeRow(list: List<Anime>, saved: Set<String>, open: (Anime) -> Unit, toggle: (String) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(list) { a -> AnimeTile(a, a.title in saved, { open(a) }, { toggle(a.title) }) } }
}
@Composable private fun AnimeList(list: List<Anime>, saved: Set<String>, open: (Anime) -> Unit, toggle: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { items(list) { a -> AnimeCard(a, a.title in saved, { open(a) }, { toggle(a.title) }) } }
}
@Composable private fun AnimeTile(a: Anime, isSaved: Boolean, open: () -> Unit, toggle: () -> Unit) {
    Column(Modifier.width(150.dp).clickable { open() }) {
        Box(Modifier.fillMaxWidth().height(180.dp).background(Color(0xFF27223B), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
            Text(a.title.take(1), color = Accent, fontSize = 58.sp, fontWeight = FontWeight.Black)
            Text("★ ${a.rating}", Modifier.align(Alignment.BottomStart).padding(10.dp), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Text(a.title, Modifier.padding(top = 8.dp), color = Color.White, fontWeight = FontWeight.SemiBold)
        Text(a.genre, color = Color.Gray, fontSize = 11.sp)
    }
}
@Composable private fun AnimeCard(a: Anime, isSaved: Boolean, open: () -> Unit, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).clickable { open() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp, 78.dp).background(Color(0xFF27223B), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Text(a.title.take(1), color = Accent, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Text(a.title, color = Color.White, fontWeight = FontWeight.Bold); Text(a.genre, color = Color.LightGray, fontSize = 12.sp); Text("★ ${a.rating}  ·  ${a.year}", color = Accent, fontSize = 12.sp) }
        IconButton(onClick = toggle) { Icon(Icons.Default.Bookmark, null, tint = if (isSaved) Accent else Color.Gray) }
    }
}
@Composable private fun AnimeDetails(a: Anime, isSaved: Boolean, toggle: () -> Unit, close: () -> Unit) {
    var streamUrl by remember(a.title) { mutableStateOf("") }
    var playingUrl by remember(a.title) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(Ink).padding(22.dp)) {
        Text("‹  BACK", Modifier.clickable { close() }, color = Accent, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(26.dp))
        Box(Modifier.fillMaxWidth().height(190.dp).background(Panel, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
            Text(a.title.take(1), color = Accent, fontSize = 76.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(18.dp))
        Text(a.title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text("${a.genre}  ·  ${a.year}  ·  ★ ${a.rating}", color = Accent)
        Spacer(Modifier.height(12.dp))
        Text("Paste a direct video URL that you own or are authorised to stream.", color = Color.LightGray, fontSize = 13.sp)
        OutlinedTextField(
            value = streamUrl,
            onValueChange = { streamUrl = it },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            label = { Text("Licensed video URL") },
            placeholder = { Text("https://…") },
            singleLine = true
        )
        Button(
            onClick = { if (streamUrl.trim().startsWith("https://")) playingUrl = streamUrl.trim() },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Accent)
        ) { Text("Play stream") }
        playingUrl?.let { url ->
            Spacer(Modifier.height(14.dp))
            LicensedPlayer(url)
        }
        OutlinedButton(onClick = toggle, modifier = Modifier.padding(top = 12.dp)) {
            Text(if (isSaved) "Remove from watchlist" else "Add to watchlist")
        }
        Text("Only stream videos you have permission to use. Animex does not provide anime licences or video links.", Modifier.padding(top = 12.dp), color = Color.Gray, fontSize = 11.sp)
    }
}

@Composable
private fun LicensedPlayer(url: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember(url) {
        androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
            setMediaItem(androidx.media3.common.MediaItem.fromUri(url))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { viewContext ->
            androidx.media3.ui.PlayerView(viewContext).apply {
                this.player = player
                useController = true
            }
        },
        update = { it.player = player },
        modifier = Modifier.fillMaxWidth().height(220.dp)
    )
}
