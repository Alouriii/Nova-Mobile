package com.yousefalouri.novamedia.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yousefalouri.novamedia.data.MediaItem
import com.yousefalouri.novamedia.data.MediaKind
import com.yousefalouri.novamedia.data.MediaStateEntity
import com.yousefalouri.novamedia.data.demoCatalog
import kotlinx.coroutines.delay

private val NovaPurple = Color(0xFF9B8CFF)
private val NovaBlue = Color(0xFF62D7E8)

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
fun NovaApp(viewModel: NovaViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    var pendingItem by remember { mutableStateOf<MediaItem?>(null) }
    var pendingPosition by remember { mutableStateOf(0L) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val item = pendingItem
        if (uri != null && item != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            viewModel.beginPlayback(item, uri.toString(), pendingPosition)
            navController.navigate("player")
        }
    }

    MaterialTheme(colorScheme = if (state.darkTheme) darkColorScheme(
        primary = NovaPurple, secondary = NovaBlue, background = Color(0xFF0B0B12),
        surface = Color(0xFF151520), surfaceVariant = Color(0xFF242433),
    ) else lightColorScheme(primary = Color(0xFF5144A7), secondary = Color(0xFF007A89))) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { BrandMark() },
                    actions = {
                        IconButton(onClick = { navController.navigate("search") }) {
                            Icon(Icons.Default.Search, contentDescription = tr("Search", "بحث"))
                        }
                        IconButton(onClick = { navController.navigate("sources") }) {
                            Text("＋", fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    },
                )
            },
            bottomBar = {
                if (!route.startsWith("details") && route != "player" && route != "search" && route != "sources") {
                    NavigationBar {
                        val tabs = listOf(
                            Triple("home", tr("Home", "الرئيسية"), Icons.Default.Home),
                            Triple("discover", tr("Discover", "اكتشف"), Icons.Default.Explore),
                            Triple("library", tr("Library", "المكتبة"), Icons.Default.VideoLibrary),
                            Triple("settings", tr("Settings", "الإعدادات"), Icons.Default.Settings),
                        )
                        tabs.forEach { (target, label, icon) ->
                            NavigationBarItem(
                                selected = route == target,
                                onClick = { navController.navigate(target) { launchSingleTop = true } },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            },
        ) { inner ->
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.padding(inner),
            ) {
                composable("home") {
                    HomeScreen(state, onOpen = { navController.navigate("details/${it.id}") },
                        onContinue = { item ->
                            val saved = state.mediaStates.firstOrNull { it.contentId == item.id }
                            if (saved?.mediaUri != null) {
                                viewModel.beginPlayback(item, saved.mediaUri, saved.positionMs)
                                navController.navigate("player")
                            } else navController.navigate("details/${item.id}")
                        })
                }
                composable("discover") {
                    DiscoverScreen(state.catalog) { navController.navigate("details/${it.id}") }
                }
                composable("library") {
                    LibraryScreen(state) { navController.navigate("details/${it.id}") }
                }
                composable("search") {
                    SearchScreen(state.catalog) { navController.navigate("details/${it.id}") }
                }
                composable("settings") {
                    SettingsScreen(state.darkTheme, viewModel::setDarkTheme, {
                        navController.navigate("sources")
                    })
                }
                composable("sources") {
                    SourcesScreen(state, viewModel)
                }
                composable(
                    "details/{contentId}",
                    arguments = listOf(navArgument("contentId") { type = NavType.StringType }),
                ) { backStack ->
                    val item = state.catalog.firstOrNull { it.id == backStack.arguments?.getString("contentId") }
                    if (item != null) {
                        DetailsScreen(
                            item = item,
                            state = state.mediaStates.firstOrNull { it.contentId == item.id },
                            onFavorite = { viewModel.toggleFavorite(item.id) },
                            onWatched = { viewModel.toggleWatched(item.id) },
                            onPlayUrl = { url ->
                                val position = state.mediaStates.firstOrNull { it.contentId == item.id }?.positionMs ?: 0L
                                viewModel.beginPlayback(item, url, position)
                                navController.navigate("player")
                            },
                            onPickFile = {
                                pendingItem = item
                                pendingPosition = state.mediaStates.firstOrNull { it.contentId == item.id }?.positionMs ?: 0L
                                picker.launch(arrayOf("video/*"))
                            },
                        )
                    }
                }
                composable("player") {
                    PlayerScreen(
                        url = state.playbackUrl,
                        title = state.catalog.firstOrNull { it.id == state.playbackItemId }?.title.orEmpty(),
                        onProgress = viewModel::savePlayback,
                        onBack = { navController.popBackStack() },
                        initialPositionMs = state.playbackStartPositionMs,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandMark() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(30.dp).background(
                Brush.linearGradient(listOf(NovaPurple, NovaBlue)), RoundedCornerShape(9.dp),
            ),
            contentAlignment = Alignment.Center,
        ) { Text("N", color = Color(0xFF10101A), fontWeight = FontWeight.Black) }
        Spacer(Modifier.width(9.dp))
        Text("NOVA", fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text(" MEDIA", fontWeight = FontWeight.Light, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun HomeScreen(
    state: NovaUiState,
    onOpen: (MediaItem) -> Unit,
    onContinue: (MediaItem) -> Unit,
) {
    val byId = state.catalog.associateBy { it.id }
    val ongoing = state.mediaStates.filter { it.positionMs > 0 && !it.watched }.mapNotNull { byId[it.contentId] }
    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 13.dp)) {
                Text(tr("A little more wonder.", "اكتشف عوالم جديدة."), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(tr("Your screen, your universe.", "شاشتك، وعالمك."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                state.catalog.firstOrNull()?.let { HeroCard(it, onOpen) }
            }
        }
        if (ongoing.isNotEmpty()) item {
            MediaRow(tr("Continue watching", "تابع المشاهدة"), ongoing, state.mediaStates, onContinue)
        }
        item { MediaRow(tr("Trending now", "الرائج الآن"), state.catalog, state.mediaStates, onOpen) }
        item { MediaRow(tr("Popular movies", "أفلام شائعة"), state.catalog.filter { it.kind == MediaKind.MOVIE }, state.mediaStates, onOpen) }
        item { MediaRow(tr("Popular series", "مسلسلات شائعة"), state.catalog.filter { it.kind == MediaKind.SERIES }, state.mediaStates, onOpen) }
        item {
            Text(
                tr("Sample catalog · connect a documented provider to discover real titles.",
                    "كتالوج تجريبي · أضف مزوداً موثقاً لاكتشاف محتوى حقيقي."),
                Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeroCard(item: MediaItem, onOpen: (MediaItem) -> Unit) {
    Card(
        onClick = { onOpen(item) },
        modifier = Modifier.fillMaxWidth().height(220.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF24223A)),
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(Color(0xFF313052), Color(0xFF172E3A), Color(0xFF171722))),
            ).padding(22.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column {
                Text(tr("FEATURED · DEMO", "مختار · تجريبي"), color = NovaBlue, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp)
                Text(item.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${item.year}  ·  ${item.genre}  ·  ★ ${item.rating}", color = Color.White.copy(alpha = .8f))
                Spacer(Modifier.height(12.dp))
                Button(onClick = { onOpen(item) }) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Text(tr("  Explore title", "  استكشف العنوان"))
                }
            }
        }
    }
}

@Composable
private fun MediaRow(
    title: String,
    items: List<MediaItem>,
    states: List<MediaStateEntity>,
    onOpen: (MediaItem) -> Unit,
) {
    if (items.isEmpty()) return
    Column(Modifier.padding(top = 12.dp, bottom = 10.dp)) {
        Text(title, Modifier.padding(horizontal = 20.dp, vertical = 10.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items.forEach { item -> PosterCard(item, states.firstOrNull { it.contentId == item.id }, onOpen) }
        }
    }
}

@Composable
private fun PosterCard(item: MediaItem, state: MediaStateEntity?, onOpen: (MediaItem) -> Unit) {
    Column(Modifier.width(142.dp).clickable { onOpen(item) }) {
        Box(
            Modifier.fillMaxWidth().height(176.dp).background(
                Brush.linearGradient(
                    listOf(
                        when (item.id.hashCode() % 3) {
                            0 -> Color(0xFF343255)
                            1 -> Color(0xFF214451)
                            else -> Color(0xFF493348)
                        },
                        MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ),
                RoundedCornerShape(16.dp),
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(item.art, fontSize = 48.sp, color = NovaBlue.copy(alpha = .85f))
            if (state?.favorite == true) {
                Icon(Icons.Default.Favorite, contentDescription = tr("Favorite", "مفضل"),
                    tint = NovaPurple, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(18.dp))
            }
            state?.takeIf { it.positionMs > 0 }?.let { mediaState ->
                androidx.compose.material3.LinearProgressIndicator(
                    progress = {
                        if (mediaState.durationMs > 0) {
                            (mediaState.positionMs.toFloat() / mediaState.durationMs).coerceIn(0f, 1f)
                        } else 0f
                    },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                    color = NovaBlue,
                )
            }
        }
        Text(item.title, Modifier.padding(top = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
        Text("${item.year} · ${item.genre}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DiscoverScreen(items: List<MediaItem>, onOpen: (MediaItem) -> Unit) {
    var filter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Movies", "Series")
    Column(Modifier.fillMaxSize()) {
        Text(tr("Discover", "اكتشف"), Modifier.padding(start = 20.dp, top = 18.dp), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEach { option ->
                FilterChip(selected = filter == option, onClick = { filter = option },
                    label = { Text(if (option == "All") tr("All", "الكل") else if (option == "Movies") tr("Movies", "أفلام") else tr("Series", "مسلسلات")) })
            }
        }
        val visible = items.filter {
            filter == "All" || (filter == "Movies" && it.kind == MediaKind.MOVIE) || (filter == "Series" && it.kind == MediaKind.SERIES)
        }
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(142.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { items(visible.size) { index -> PosterCard(visible[index], null, onOpen) } }
    }
}

@Composable
private fun SearchScreen(items: List<MediaItem>, onOpen: (MediaItem) -> Unit) {
    var query by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text(tr("Search titles", "ابحث عن العناوين"), Modifier.padding(top = 20.dp, bottom = 12.dp), style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Movie or series", "فيلم أو مسلسل")) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
        )
        val results = if (query.isBlank()) emptyList() else items.filter { it.title.contains(query.trim(), true) }
        if (query.isBlank()) Text(tr("Search the sample catalog. Provider search is not connected yet.", "ابحث في الكتالوج التجريبي. لم يتم ربط بحث المزودين بعد."),
            Modifier.padding(top = 18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        else if (results.isEmpty()) Text(tr("No matching titles.", "لا توجد عناوين مطابقة."), Modifier.padding(top = 18.dp))
        else LazyColumn(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(results, key = { it.id }) { item ->
                Card(onClick = { onOpen(item) }, shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(54.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Text(item.art, fontSize = 24.sp, color = NovaBlue)
                        }
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold)
                            Text("${item.year} · ${item.genre} · ★ ${item.rating}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsScreen(
    item: MediaItem,
    state: MediaStateEntity?,
    onFavorite: () -> Unit,
    onWatched: () -> Unit,
    onPlayUrl: (String) -> Unit,
    onPickFile: () -> Unit,
) {
    var showPlayOptions by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp)) {
        item {
            Box(
                Modifier.fillMaxWidth().height(230.dp).background(
                    Brush.linearGradient(listOf(Color(0xFF403663), Color(0xFF183D46), MaterialTheme.colorScheme.background)),
                ),
                contentAlignment = Alignment.Center,
            ) { Text(item.art, fontSize = 74.sp, color = NovaBlue.copy(alpha = .85f)) }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(item.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text("${item.year}  ·  ${item.genre}  ·  ★ ${item.rating}  ·  ${item.duration}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Text(item.summary, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { showPlayOptions = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Text(tr("  Play your media", "  شغّل الوسائط"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = onFavorite) {
                        Icon(if (state?.favorite == true) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = null)
                        Text(if (state?.favorite == true) tr("  Saved", "  محفوظ") else tr("  Favorite", "  المفضلة"))
                    }
                    OutlinedButton(onClick = onWatched) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Text(if (state?.watched == true) tr("  Watched", "  تمت مشاهدته") else tr("  Mark watched", "  تمّت المشاهدة"))
                    }
                }
                state?.takeIf { it.positionMs > 0 }?.let { saved ->
                    Text(tr("Saved position: ", "موضع محفوظ: ") + formatTime(saved.positionMs), Modifier.padding(top = 12.dp), color = NovaBlue)
                }
                Spacer(Modifier.height(18.dp))
                Text(tr("Playback", "التشغيل"), style = MaterialTheme.typography.titleLarge)
                Text(tr("Choose a local video or enter an authorized HTTP(S) media URL. Demo titles do not include playable streams.",
                    "اختر فيديو محلياً أو أدخل رابط HTTP(S) مصرحاً به. العناوين التجريبية لا تحتوي على بث قابل للتشغيل."),
                    Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (showPlayOptions) {
        AlertDialog(
            onDismissRequest = { showPlayOptions = false },
            title = { Text(tr("Choose media", "اختر الوسائط")) },
            text = {
                Column {
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text(tr("HTTPS or HTTP URL", "رابط HTTPS أو HTTP")) }, singleLine = true)
                    Text(tr("Only use URLs you are authorized to access.", "استخدم الروابط التي تملك حق الوصول إليها فقط."),
                        Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPlayOptions = false
                    onPlayUrl(url.trim())
                }, enabled = url.startsWith("https://", true) || url.startsWith("http://", true)) {
                    Text(tr("Play URL", "تشغيل الرابط"))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showPlayOptions = false; onPickFile() }) { Text(tr("Choose file", "اختر ملفاً")) }
                    TextButton(onClick = { showPlayOptions = false }) { Text(tr("Cancel", "إلغاء")) }
                }
            },
        )
    }
}

@Composable
private fun LibraryScreen(state: NovaUiState, onOpen: (MediaItem) -> Unit) {
    val itemMap = state.catalog.associateBy { it.id }
    var selected by remember { mutableStateOf("Favorites") }
    Column(Modifier.fillMaxSize()) {
        Text(tr("Your library", "مكتبتك"), Modifier.padding(start = 20.dp, top = 18.dp), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Favorites", "History", "Watched").forEach { tab ->
                AssistChip(onClick = { selected = tab }, label = {
                    Text((if (selected == tab) "✓ " else "") + when (tab) {
                        "Favorites" -> tr("Favorites", "المفضلة")
                        "History" -> tr("Continue", "متابعة")
                        else -> tr("Watched", "تمت مشاهدته")
                    })
                })
            }
        }
        val states = state.mediaStates.filter {
            when (selected) {
                "Favorites" -> it.favorite
                "History" -> it.positionMs > 0 && !it.watched
                else -> it.watched
            }
        }
        if (states.isEmpty()) {
            Text(tr("Nothing here yet. Explore a title and add it to your library.", "لا يوجد محتوى بعد. استكشف عنواناً وأضفه إلى مكتبتك."),
                Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(142.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(states.size) { index ->
                    val media = itemMap[states[index].contentId]
                    if (media != null) PosterCard(media, states[index], onOpen)
                }
            }
        }
    }
}

@Composable
private fun SourcesScreen(state: NovaUiState, viewModel: NovaViewModel) {
    var url by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text(tr("Sources & add-ons", "المصادر والإضافات"), Modifier.padding(top = 18.dp), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(tr("Documented HTTPS JSON manifests only. Providers are data, never executable code.",
            "تُقبل ملفات JSON موثقة عبر HTTPS فقط. المصادر بيانات وليست شيفرات قابلة للتنفيذ."),
            Modifier.padding(top = 6.dp, bottom = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text(tr("Manifest URL", "رابط Manifest")) },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(
            onClick = { viewModel.addSource(url); url = "" },
            enabled = !state.sourceBusy && url.startsWith("https://", true),
            modifier = Modifier.padding(top = 10.dp),
        ) {
            if (state.sourceBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Icon(Icons.Default.Add, contentDescription = null)
            Text(tr("  Add source", "  إضافة مصدر"))
        }
        state.sourceMessage?.let { message ->
            Text(message, Modifier.padding(top = 8.dp), color = if (message.startsWith("Added")) NovaBlue else MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(16.dp))
        if (state.sources.isEmpty()) {
            Text(tr("No sources added.", "لم تتم إضافة مصادر."), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.sources, key = { it.id }) { source ->
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(source.name, fontWeight = FontWeight.SemiBold)
                                    Text(source.manifestUrl, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = source.enabled, onCheckedChange = { viewModel.toggleSource(source) })
                                IconButton(onClick = { viewModel.removeSource(source) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = tr("Remove source", "حذف المصدر"))
                                }
                            }
                            TextButton(
                                onClick = { viewModel.refreshSource(source) },
                                enabled = !state.sourceBusy,
                            ) { Text(tr("Refresh manifest", "تحديث Manifest")) }
                            Text(tr("Manifest verified · metadata only", "تم التحقق من Manifest · بيانات وصفية فقط"),
                                style = MaterialTheme.typography.labelSmall, color = NovaBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(dark: Boolean, onTheme: (Boolean) -> Unit, onSources: () -> Unit) {
    val configuration = LocalConfiguration.current
    val language = configuration.locales[0]?.language ?: "en"
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text(tr("Settings", "الإعدادات"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Dark appearance", "المظهر الداكن"), fontWeight = FontWeight.Medium)
                Text(tr("Save your preferred look on this device.", "حفظ المظهر المفضل على هذا الجهاز."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = dark, onCheckedChange = onTheme)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val next = if (language == "ar") "en" else "ar"
                AppCompatDelegate.setApplicationLocales(androidx.core.os.LocaleListCompat.forLanguageTags(next))
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.Language, contentDescription = null)
            Text(if (language == "ar") "  English" else "  العربية")
        }
        OutlinedButton(onClick = onSources, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text(tr("  Manage sources", "  إدارة المصادر"))
        }
        Spacer(Modifier.height(24.dp))
        Text("Nova Media", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(tr("Version 0.1.0 · Open source", "الإصدار 0.1.0 · مفتوح المصدر"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(tr("Developed by Yousef Alouri", "تطوير يوسف العلوري"), Modifier.padding(top = 6.dp))
        Text(tr("Playback is limited to files and streams you are authorized to access.",
            "يقتصر التشغيل على الملفات ومصادر البث المصرح لك باستخدامها."),
            Modifier.padding(top = 20.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
@OptIn(androidx.media3.common.util.UnstableApi::class)
private fun PlayerScreen(
    url: String?,
    title: String,
    onProgress: (Long, Long) -> Unit,
    onBack: () -> Unit,
    initialPositionMs: Long,
) {
    val context = LocalContext.current
    var playerError by remember { mutableStateOf<String?>(null) }
    val player = remember(url, initialPositionMs) {
        ExoPlayer.Builder(context).build().apply {
            if (url != null) {
                setMediaItem(ExoMediaItem.fromUri(url))
                if (initialPositionMs > 0) seekTo(initialPositionMs)
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        playerError = error.localizedMessage ?: "Playback failed."
                    }
                })
                prepare()
                playWhenReady = true
            }
        }
    }
    var speed by remember { mutableFloatStateOf(1f) }
    DisposableEffect(player) {
        onDispose {
            onProgress(player.currentPosition, player.duration.takeIf { it > 0 } ?: 0L)
            player.release()
        }
    }
    LaunchedEffect(player) {
        while (true) {
            delay(5_000)
            if (player.isPlaying) onProgress(player.currentPosition, player.duration.takeIf { it > 0 } ?: 0L)
        }
    }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = tr("Back", "رجوع"), tint = Color.White) }
            Text(title.ifBlank { tr("Nova Player", "مشغل نوفا") }, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (url == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(tr("Choose a local file or authorized stream from a title page.", "اختر ملفاً محلياً أو بثاً مصرحاً به من صفحة العنوان."),
                    color = Color.White, modifier = Modifier.padding(24.dp))
            }
        } else {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        controllerShowTimeoutMs = 3_000
                        useController = true
                    }
                },
                update = { it.player = player },
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
        playerError?.let {
            Text(tr("Playback error: ", "خطأ في التشغيل: ") + it, color = Color(0xFFFF8A80), modifier = Modifier.padding(14.dp))
        }
        if (url != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Speed", "السرعة"), color = Color.White)
                Spacer(Modifier.width(12.dp))
                listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { rate ->
                    TextButton(onClick = { speed = rate; player.setPlaybackSpeed(rate) }) {
                        Text("${rate}x", color = if (rate == speed) NovaBlue else Color.LightGray)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = {
                    TrackSelectionDialogBuilder(context, tr("Video quality", "جودة الفيديو"), player, C.TRACK_TYPE_VIDEO).build().show()
                }) { Text(tr("Quality", "الجودة"), color = NovaBlue) }
                TextButton(onClick = {
                    TrackSelectionDialogBuilder(context, tr("Audio track", "المسار الصوتي"), player, C.TRACK_TYPE_AUDIO).build().show()
                }) { Text(tr("Audio", "الصوت"), color = NovaBlue) }
                TextButton(onClick = {
                    TrackSelectionDialogBuilder(context, tr("Subtitles", "الترجمة"), player, C.TRACK_TYPE_TEXT).build().show()
                }) { Text(tr("Subtitles", "الترجمة"), color = NovaBlue) }
            }
        }
    }
}

@Composable
private fun tr(english: String, arabic: String): String =
    if ((LocalConfiguration.current.locales[0]?.language ?: "en") == "ar") arabic else english

private fun formatTime(milliseconds: Long): String {
    val total = milliseconds / 1_000
    return "%d:%02d".format(total / 60, total % 60)
}
