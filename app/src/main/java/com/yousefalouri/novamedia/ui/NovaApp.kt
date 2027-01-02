package com.yousefalouri.novamedia.ui

import android.net.Uri
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.view.View
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val NovaPurple = Color(0xFF9B8CFF)
private val NovaBlue = Color(0xFF62D7E8)

private object PosterBitmapCache {
    private val cache = android.util.LruCache<String, Bitmap>(24)

    suspend fun load(url: String): Bitmap? = withContext(Dispatchers.IO) {
        cache.get(url)?.let { return@withContext it }
        val connection = java.net.URL(url).openConnection().apply {
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        try {
            val bitmap = connection.getInputStream().use { BitmapFactory.decodeStream(it) }
            if (bitmap != null) cache.put(url, bitmap)
            bitmap
        } finally {
            (connection as? java.net.HttpURLConnection)?.disconnect()
        }
    }
}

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
                if (route != "player") {
                    TopAppBar(
                        title = { BrandMark() },
                        actions = {
                            IconButton(onClick = { navController.navigate("search") }) {
                                Icon(Icons.Default.Search, contentDescription = tr("Search", "بحث"))
                            }
                            IconButton(onClick = { navController.navigate("sources") }) {
                                Text("＋", fontSize = 25.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    )
                }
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
                            viewModel.continuePlayback(
                                item = item,
                                fallbackToDetails = { navController.navigate("details/${item.id}") },
                                onResume = { uri, position ->
                                    viewModel.beginPlayback(item, uri, position)
                                    navController.navigate("player")
                                },
                            )
                        }, onRefresh = { viewModel.refreshCatalog() })
                }
                composable("discover") {
                    DiscoverScreen(
                        state = state,
                        onOpen = { navController.navigate("details/${it.id}") },
                        onRefresh = { viewModel.refreshCatalog(state.currentCatalogPage + 1) },
                    )
                }
                composable("library") {
                    LibraryScreen(state, viewModel) { navController.navigate("details/${it.id}") }
                }
                composable("search") {
                    SearchScreen(state, viewModel) { navController.navigate("details/${it.id}") }
                }
                composable("settings") {
                    SettingsScreen(state, viewModel, {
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
                            lists = state.customLists,
                            details = state.details?.takeIf { it.item.id == item.id },
                            episodes = state.episodes,
                            detailsLoading = state.detailsLoading,
                            episodesLoading = state.episodesLoading,
                            detailsMessage = state.detailsMessage,
                            onFavorite = { viewModel.toggleFavorite(item.id) },
                            onWatched = { viewModel.toggleWatched(item.id) },
                            onAddToList = { listId -> viewModel.addToList(listId, item) },
                            onLoadDetails = { viewModel.loadDetails(item) },
                            onLoadEpisodes = viewModel::loadEpisodes,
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
                        contentId = state.playbackItemId,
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
    onRefresh: () -> Unit,
) {
    val byId = state.catalog.associateBy { it.id }
    val ongoing = state.mediaStates.filter { it.positionMs > 0 && !it.watched }.mapNotNull { byId[it.contentId] }
    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 20.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 13.dp)) {
                Text(tr("A little more wonder.", "اكتشف عوالم جديدة."), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(tr("Your screen, your universe.", "شاشتك، وعالمك."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.catalogMessage?.let { message ->
                    Text(
                        message,
                        Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.catalogIsDemo) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.catalogLoading) {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else if (state.tokenConfigured) {
                    TextButton(onClick = onRefresh) { Text(tr("Refresh catalog", "تحديث الكتالوج")) }
                }
                Spacer(Modifier.height(18.dp))
                state.catalog.firstOrNull()?.let { HeroCard(it, onOpen) }
            }
        }
        if (ongoing.isNotEmpty()) item {
            MediaRow(tr("Continue watching", "تابع المشاهدة"), ongoing, state.mediaStates, onContinue)
        }
        item { MediaRow(tr("Trending now", "الرائج الآن"), state.trendingCatalog.ifEmpty { state.catalog }, state.mediaStates, onOpen) }
        if (state.topRatedCatalog.isNotEmpty()) {
            item { MediaRow(tr("Top rated movies", "أعلى الأفلام تقييماً"), state.topRatedCatalog, state.mediaStates, onOpen) }
        }
        item { MediaRow(tr("Popular movies", "أفلام شائعة"), state.popularMoviesCatalog.ifEmpty { state.catalog.filter { it.kind == MediaKind.MOVIE } }, state.mediaStates, onOpen) }
        item { MediaRow(tr("Popular series", "مسلسلات شائعة"), state.popularSeriesCatalog.ifEmpty { state.catalog.filter { it.kind == MediaKind.SERIES } }, state.mediaStates, onOpen) }
        if (state.catalog.size > 6) {
            item { MediaRow(tr("Recently released", "صدر حديثاً"), state.catalog.sortedByDescending { it.year }.take(10), state.mediaStates, onOpen) }
            item { MediaRow(tr("Recommended", "مقترح لك"), state.catalog.sortedByDescending { it.rating.toFloatOrNull() ?: 0f }.take(10), state.mediaStates, onOpen) }
        }
        item {
            Text(
                if (state.catalogIsDemo) tr("Sample catalog · add your TMDB access token in Settings for real metadata.",
                    "كتالوج تجريبي · أضف رمز TMDB من الإعدادات للحصول على بيانات حقيقية.")
                else tr("Metadata provided by TMDB. Playback sources are managed separately.",
                    "البيانات الوصفية من TMDB. تُدار مصادر التشغيل بشكل مستقل."),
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
            CatalogImage(
                item.backdropUrl,
                tr("Backdrop for ", "صورة خلفية ") + item.title,
                Modifier.fillMaxSize(),
            )
            Column {
                Text(
                    if (item.isDemo) tr("FEATURED · DEMO", "مختار · تجريبي") else tr("FEATURED · TMDB", "مختار · TMDB"),
                    color = NovaBlue,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.sp,
                )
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
            if (item.posterUrl != null) {
                CatalogImage(item.posterUrl, tr("Poster for ", "ملصق ") + item.title, Modifier.fillMaxSize())
            } else {
                Text(item.art, fontSize = 48.sp, color = NovaBlue.copy(alpha = .85f))
            }
            if (state?.favorite == true) {
                Icon(Icons.Default.Favorite, contentDescription = tr("Favorite", "مفضل"),
                    tint = NovaPurple, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(18.dp))
            }

            @Composable
            private fun CatalogImage(url: String?, description: String, modifier: Modifier = Modifier) {
                if (url == null) return
                val bitmap by produceState<Bitmap?>(initialValue = null, key1 = url) {
                    value = try {
                        PosterBitmapCache.load(url)
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    }
                }
                bitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = description,
                        modifier = modifier,
                        contentScale = ContentScale.Crop,
                    )
                }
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
        Text(
            listOfNotNull(item.year.takeIf { it > 0 }?.toString(), item.genre.takeIf(String::isNotBlank)).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DiscoverScreen(state: NovaUiState, onOpen: (MediaItem) -> Unit, onRefresh: () -> Unit) {
    var filter by remember { mutableStateOf("All") }
    var genreFilter by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("Popularity") }
    val filters = listOf("All", "Movies", "Series")
    Column(Modifier.fillMaxSize()) {
        Text(tr("Discover", "اكتشف"), Modifier.padding(start = 20.dp, top = 18.dp), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                if (state.catalogIsDemo) tr("Sample data", "بيانات تجريبية") else tr("TMDB metadata", "بيانات TMDB"),
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
            )
            if (state.tokenConfigured && state.hasMoreCatalog) {
                TextButton(onClick = onRefresh, enabled = !state.catalogLoading) {
                    Text(tr("Load page ${state.currentCatalogPage + 1}", "تحميل الصفحة ${state.currentCatalogPage + 1}"))
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEach { option ->
                FilterChip(selected = filter == option, onClick = { filter = option },
                    label = { Text(if (option == "All") tr("All", "الكل") else if (option == "Movies") tr("Movies", "أفلام") else tr("Series", "مسلسلات")) })
            }
        }
        val genres = state.catalog.map { it.genre }.filter(String::isNotBlank).distinct()
        if (genres.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = genreFilter.isBlank(), onClick = { genreFilter = "" }, label = { Text(tr("All genres", "كل الأنواع")) })
                genres.forEach { genre ->
                    FilterChip(selected = genreFilter == genre, onClick = { genreFilter = genre }, label = { Text(genre) })
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Popularity", "Rating", "Year").forEach { option ->
                FilterChip(
                    selected = sort == option,
                    onClick = { sort = option },
                    label = {
                        Text(when (option) {
                            "Rating" -> tr("Rating", "التقييم")
                            "Year" -> tr("Release year", "سنة الإصدار")
                            else -> tr("Popularity", "الشعبية")
                        })
                    },
                )
            }
        }
        val visible = state.catalog.filter {
            filter == "All" || (filter == "Movies" && it.kind == MediaKind.MOVIE) || (filter == "Series" && it.kind == MediaKind.SERIES)
        }.filter { genreFilter.isBlank() || it.genre == genreFilter }
            .let { filtered ->
                when (sort) {
                    "Rating" -> filtered.sortedByDescending { it.rating.toFloatOrNull() ?: 0f }
                    "Year" -> filtered.sortedByDescending { it.year }
                    else -> filtered
                }
            }
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(142.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { items(visible.size) { index -> PosterCard(visible[index], state.mediaStates.firstOrNull { saved -> saved.contentId == visible[index].id }, onOpen) } }
    }
}

@Composable
private fun SearchScreen(state: NovaUiState, viewModel: NovaViewModel, onOpen: (MediaItem) -> Unit) {
    var query by remember { mutableStateOf("") }
    LaunchedEffect(query) { viewModel.searchTitles(query) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text(tr("Search titles", "ابحث عن العناوين"), Modifier.padding(top = 20.dp, bottom = 12.dp), style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Movie or series", "فيلم أو مسلسل")) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
        )
        if (query.isBlank() && state.recentSearches.isNotEmpty()) {
            Text(tr("Recent searches", "عمليات البحث الأخيرة"), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
            state.recentSearches.forEach { recent ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { query = recent.query; viewModel.searchTitles(recent.query) }, modifier = Modifier.weight(1f)) {
                        Text(recent.query, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { viewModel.deleteRecentSearch(recent.query) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = tr("Delete search", "حذف البحث"))
                    }
                }
            }
        }
        if (query.isNotBlank()) {
            TextButton(onClick = { viewModel.rememberSearch(query) }) { Text(tr("Save search", "حفظ البحث")) }
            state.searchMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (state.searchBusy) CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp))
        }
        val results = state.searchResults
        if (query.isBlank() && state.recentSearches.isEmpty()) Text(
            if (state.tokenConfigured) tr("Search TMDB titles.", "ابحث في عناوين TMDB.")
            else tr("Search the clearly labeled sample catalog; configure TMDB for real results.", "ابحث في الكتالوج التجريبي؛ أضف TMDB للحصول على نتائج حقيقية."),
            Modifier.padding(top = 18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else if (query.isNotBlank() && !state.searchBusy && results.isEmpty()) Text(
            tr("No matching titles.", "لا توجد عناوين مطابقة."),
            Modifier.padding(top = 18.dp),
        )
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
    lists: List<com.yousefalouri.novamedia.data.CustomListEntity>,
    details: com.yousefalouri.novamedia.data.MediaDetails?,
    episodes: List<com.yousefalouri.novamedia.data.EpisodeInfo>,
    detailsLoading: Boolean,
    episodesLoading: Boolean,
    detailsMessage: String?,
    onFavorite: () -> Unit,
    onWatched: () -> Unit,
    onAddToList: (String) -> Unit,
    onLoadDetails: () -> Unit,
    onLoadEpisodes: (Int, Int) -> Unit,
    onPlayUrl: (String) -> Unit,
    onPickFile: () -> Unit,
) {
    var showPlayOptions by remember { mutableStateOf(false) }
    var showLists by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var selectedSeason by remember(item.id) { mutableStateOf<Int?>(null) }
    LaunchedEffect(item.id) { onLoadDetails() }
    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp)) {
        item {
            Box(
                Modifier.fillMaxWidth().height(230.dp).background(
                    Brush.linearGradient(listOf(Color(0xFF403663), Color(0xFF183D46), MaterialTheme.colorScheme.background)),
                ),
                contentAlignment = Alignment.Center,
            ) {
                CatalogImage(
                    url = details?.item?.backdropUrl ?: item.backdropUrl,
                    description = tr("Backdrop for ", "صورة خلفية ") + item.title,
                    modifier = Modifier.fillMaxSize(),
                )
                if (details?.item?.backdropUrl == null && item.backdropUrl == null) {
                    Text(item.art, fontSize = 74.sp, color = NovaBlue.copy(alpha = .85f))
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(item.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                val metadata = listOfNotNull(
                    item.year.takeIf { it > 0 }?.toString(),
                    item.genre.takeIf(String::isNotBlank),
                    item.rating.takeIf(String::isNotBlank)?.let { "★ $it" },
                    item.duration.takeIf(String::isNotBlank),
                ).joinToString("  ·  ")
                if (metadata.isNotBlank()) Text(metadata, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Text(details?.item?.summary?.takeIf(String::isNotBlank) ?: item.summary, style = MaterialTheme.typography.bodyLarge)
                if (detailsLoading) {
                    Spacer(Modifier.height(10.dp))
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }
                detailsMessage?.let { Text(it, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error) }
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
                    OutlinedButton(onClick = { showLists = true }, enabled = lists.isNotEmpty()) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text(tr("  Add to list", "  أضف إلى قائمة"))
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
                details?.seasons?.takeIf { it.isNotEmpty() }?.let { seasons ->
                    Spacer(Modifier.height(20.dp))
                    Text(tr("Seasons", "المواسم"), style = MaterialTheme.typography.titleLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        seasons.forEach { season ->
                            FilterChip(
                                selected = selectedSeason == season.number,
                                onClick = {
                                    selectedSeason = season.number
                                    item.providerId?.let { onLoadEpisodes(it, season.number) }
                                },
                                label = { Text("${season.name} · ${season.episodeCount}") },
                            )
                        }
                    }
                    if (episodesLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    episodes.forEach { episode ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                episode.stillUrl?.let { still ->
                                    CatalogImage(still, episode.name, Modifier.size(100.dp, 62.dp))
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column {
                                    Text("${episode.episodeNumber}. ${episode.name}", fontWeight = FontWeight.SemiBold)
                                    if (episode.overview.isNotBlank()) Text(episode.overview, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showLists) {
        AlertDialog(
            onDismissRequest = { showLists = false },
            title = { Text(tr("Add to a list", "أضف إلى قائمة")) },
            text = {
                Column {
                    lists.forEach { list ->
                        TextButton(onClick = {
                            onAddToList(list.listId)
                            showLists = false
                        }) { Text(list.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLists = false }) { Text(tr("Done", "تم")) } },
        )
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
private fun LibraryScreen(state: NovaUiState, viewModel: NovaViewModel, onOpen: (MediaItem) -> Unit) {
    val itemMap = state.catalog.associateBy { it.id }
    var selected by remember { mutableStateOf("Favorites") }
    var newListName by remember { mutableStateOf("") }
    var renameValue by remember(state.selectedListId) {
        mutableStateOf(state.customLists.firstOrNull { it.listId == state.selectedListId }?.name.orEmpty())
    }
    LaunchedEffect(state.selectedListId) {
        state.selectedListId?.let { selected = "custom:$it" }
    }
    Column(Modifier.fillMaxSize()) {
        Text(tr("Your library", "مكتبتك"), Modifier.padding(start = 20.dp, top = 18.dp), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        state.listMessage?.let {
            Text(it, Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.error)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Favorites", "History", "Watched").forEach { tab ->
                AssistChip(onClick = { selected = tab; viewModel.selectList(null) }, label = {
                    Text((if (selected == tab) "✓ " else "") + when (tab) {
                        "Favorites" -> tr("Favorites", "المفضلة")
                        "History" -> tr("Continue", "متابعة")
                        else -> tr("Watched", "تمت مشاهدته")
                    })
                })
            }
            state.customLists.forEach { list ->
                AssistChip(
                    onClick = {
                        selected = "custom:${list.listId}"
                        viewModel.selectList(list.listId)
                        renameValue = list.name
                    },
                    label = { Text((if (selected == "custom:${list.listId}") "✓ " else "") + list.name) },
                )
            }
        }
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newListName,
                onValueChange = { newListName = it },
                modifier = Modifier.weight(1f),
                label = { Text(tr("New list name", "اسم قائمة جديدة")) },
                singleLine = true,
            )
            IconButton(onClick = {
                if (newListName.isNotBlank()) {
                    viewModel.createList(newListName)
                    newListName = ""
                }
            }, enabled = newListName.isNotBlank()) {
                Icon(Icons.Default.Add, contentDescription = tr("Create list", "إنشاء قائمة"))
            }
        }
        if (selected.startsWith("custom:")) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    modifier = Modifier.weight(1f),
                    label = { Text(tr("Rename list", "تغيير اسم القائمة")) },
                    singleLine = true,
                )
                IconButton(onClick = {
                    state.selectedListId?.let { viewModel.renameList(it, renameValue) }
                }) { Icon(Icons.Default.Check, contentDescription = tr("Save list name", "حفظ اسم القائمة")) }
                IconButton(onClick = {
                    state.selectedListId?.let { viewModel.deleteList(it) }
                    selected = "Favorites"
                }) { Icon(Icons.Default.DeleteOutline, contentDescription = tr("Delete list", "حذف القائمة")) }
            }
        }
        val states = state.mediaStates.filter {
            when (selected) {
                "Favorites" -> it.favorite
                "History" -> it.positionMs > 0 && !it.watched
                "Watched" -> it.watched
                else -> false
            }
        }
        val visibleItems = if (selected.startsWith("custom:")) {
            state.selectedListItems.mapNotNull { saved ->
                itemMap[saved.contentId] ?: if (saved.title.isBlank()) null else MediaItem(
                    id = saved.contentId,
                    title = saved.title,
                    year = saved.year,
                    kind = saved.kindName.takeIf { it.isNotBlank() }
                        ?.let { runCatching { MediaKind.valueOf(it) }.getOrNull() }
                        ?: MediaKind.MOVIE,
                    genre = "",
                    summary = "",
                    rating = "",
                    duration = "",
                    art = "✦",
                    posterUrl = saved.posterUrl,
                    backdropUrl = saved.backdropUrl,
                    isDemo = false,
                )
            }.distinctBy { it.id }
        } else {
            states.mapNotNull { itemMap[it.contentId] }
        }
        if (visibleItems.isEmpty()) {
            Text(tr("Nothing here yet. Explore a title and add it to your library.", "لا يوجد محتوى بعد. استكشف عنواناً وأضفه إلى مكتبتك."),
                Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(142.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(visibleItems.size) { index ->
                    val media = visibleItems[index]
                    val saved = state.mediaStates.firstOrNull { it.contentId == media.id }
                    Column {
                        PosterCard(media, saved, onOpen)
                        if (selected.startsWith("custom:")) {
                            TextButton(onClick = {
                                state.selectedListId?.let { viewModel.removeFromList(it, media.id) }
                            }) { Text(tr("Remove", "إزالة")) }
                        } else if (selected == "History") {
                            TextButton(onClick = { viewModel.clearPlaybackHistory(media.id) }) {
                                Text(tr("Remove history", "إزالة من السجل"))
                            }
                        }
                    }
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
                                    if (source.description.isNotBlank()) {
                                        Text(source.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        tr("Host: ", "النطاق: ") + (android.net.Uri.parse(source.manifestUrl).host ?: tr("unknown", "غير معروف")),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = source.enabled, onCheckedChange = { viewModel.toggleSource(source) })
                                IconButton(onClick = { viewModel.removeSource(source) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = tr("Remove source", "حذف المصدر"))
                                }
                            }
                            TextButton(
                                onClick = { viewModel.refreshSource(source) },
                                enabled = !state.sourceBusy,
                            ) { Text(tr("Refresh source", "تحديث المصدر")) }
                            Text(
                                listOfNotNull(
                                    source.version.takeIf(String::isNotBlank)?.let { "v$it" },
                                    source.status,
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (source.status == "CONNECTED") NovaBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            source.lastError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(state: NovaUiState, viewModel: NovaViewModel, onSources: () -> Unit) {
    val configuration = LocalConfiguration.current
    val language = configuration.locales[0]?.language ?: "en"
    var showTokenDialog by remember { mutableStateOf(false) }
    var token by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text(tr("Settings", "الإعدادات"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Dark appearance", "المظهر الداكن"), fontWeight = FontWeight.Medium)
                Text(tr("Save your preferred look on this device.", "حفظ المظهر المفضل على هذا الجهاز."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = state.darkTheme, onCheckedChange = viewModel::setDarkTheme)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val next = if (language == "ar") "en" else "ar"
                viewModel.setAppLanguage(next)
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
        OutlinedButton(onClick = { showTokenDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Language, contentDescription = null)
            Text(if (state.tokenConfigured) tr("  Update TMDB token", "  تحديث رمز TMDB") else tr("  Configure TMDB metadata", "  إعداد بيانات TMDB"))
        }
        state.catalogMessage?.let {
            Text(it, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(24.dp))
        Text("Nova Media", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(tr("Version 0.2.2 · Open source", "الإصدار 0.2.2 · مفتوح المصدر"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(tr("Developed by Yousef Alouri", "تطوير يوسف العلوري"), Modifier.padding(top = 6.dp))
        Text(
            tr(
                "This product uses the TMDB API but is not endorsed or certified by TMDB.",
                "يستخدم هذا المنتج واجهة TMDB، لكنه غير معتمد أو مصادق عليه من TMDB.",
            ),
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(tr("Playback is limited to files and streams you are authorized to access.",
            "يقتصر التشغيل على الملفات ومصادر البث المصرح لك باستخدامها."),
            Modifier.padding(top = 20.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (showTokenDialog) {
        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            title = { Text(tr("TMDB metadata", "بيانات TMDB")) },
            text = {
                Column {
                    Text(
                        tr(
                            "Enter your TMDB API Read Access Token (v4). It is encrypted with Android Keystore and stored only on this device. Read TMDB's terms before use. Sample data remains available without a token.",
                            "أدخل رمز TMDB Read Access (v4). يُشفّر عبر Android Keystore ويُحفظ على هذا الجهاز فقط. راجع شروط TMDB قبل الاستخدام. تبقى البيانات التجريبية متاحة دون الرمز.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(tr("Access token", "رمز الوصول")) },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setTmdbToken(token)
                    token = ""
                    showTokenDialog = false
                }) { Text(tr("Save", "حفظ")) }
            },
            dismissButton = {
                Row {
                    if (state.tokenConfigured) TextButton(onClick = {
                        viewModel.setTmdbToken("")
                        token = ""
                        showTokenDialog = false
                    }) { Text(tr("Remove token", "حذف الرمز")) }
                    TextButton(onClick = { showTokenDialog = false }) { Text(tr("Cancel", "إلغاء")) }
                }
            },
        )
    }
}

@Composable
@OptIn(androidx.media3.common.util.UnstableApi::class)
private fun PlayerScreen(
    url: String?,
    contentId: String?,
    title: String,
    onProgress: (String, String, Long, Long) -> Unit,
    onBack: () -> Unit,
    initialPositionMs: Long,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var playerError by remember(contentId, url) { mutableStateOf<String?>(null) }
    var isBuffering by remember(contentId, url) { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }
    var positionMs by remember(contentId, url) { mutableLongStateOf(initialPositionMs) }
    var isDragging by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableFloatStateOf(initialPositionMs.toFloat()) }
    var captionSize by remember { mutableFloatStateOf(20f) }
    var playerView by remember(contentId, url) { mutableStateOf<PlayerView?>(null) }
    var subtitleMessage by remember(contentId, url) { mutableStateOf<String?>(null) }
    val originalOrientation = remember(activity) {
        activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    val player = remember(contentId, url) {
        ExoPlayer.Builder(context).build().apply {
            if (url != null) {
                setMediaItem(ExoMediaItem.fromUri(url))
                if (initialPositionMs > 0) seekTo(initialPositionMs)
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        playerError = error.localizedMessage ?: "Playback failed."
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        isBuffering = playbackState == Player.STATE_BUFFERING
                    }
                })
                prepare()
                playWhenReady = true
            }
        }
    }
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
                val current = player.currentMediaItem ?: error("No active media item.")
                val mime = when {
                    uri.lastPathSegment?.endsWith(".srt", ignoreCase = true) == true -> "application/x-subrip"
                    uri.lastPathSegment?.endsWith(".vtt", ignoreCase = true) == true -> "text/vtt"
                    context.contentResolver.getType(uri) == "application/x-subrip" -> "application/x-subrip"
                    context.contentResolver.getType(uri) == "text/vtt" -> "text/vtt"
                    else -> error("Choose an SRT or WebVTT subtitle file.")
                }
                val subtitle = ExoMediaItem.SubtitleConfiguration.Builder(uri)
                    .setMimeType(mime)
                    .setLanguage("und")
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
                val position = player.currentPosition
                val updated = current.buildUpon()
                    .setSubtitleConfigurations(current.localConfiguration?.subtitleConfigurations.orEmpty() + subtitle)
                    .build()
                player.setMediaItem(updated, position)
                player.prepare()
                player.playWhenReady = true
                subtitleMessage = tr("Subtitle track added.", "تمت إضافة مسار الترجمة.")
            }.onFailure { error ->
                subtitleMessage = error.message ?: tr("Could not load subtitle file.", "تعذر تحميل ملف الترجمة.")
            }
        }
    }
    var speed by remember { mutableFloatStateOf(1f) }
    BackHandler(enabled = fullscreen) {
        fullscreen = false
        activity?.requestedOrientation = originalOrientation
        activity?.window?.decorView?.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
    }
    DisposableEffect(activity) {
        onDispose {
            activity?.requestedOrientation = originalOrientation
            activity?.window?.decorView?.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        }
    }
    LaunchedEffect(fullscreen, activity) {
        if (fullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            activity?.window?.decorView?.systemUiVisibility =
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        } else {
            activity?.requestedOrientation = originalOrientation
            activity?.window?.decorView?.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        }
    }
    DisposableEffect(player, contentId, url) {
        onDispose {
            if (contentId != null && url != null) {
                onProgress(contentId, url, player.currentPosition, player.duration.takeIf { it > 0 } ?: 0L)
            }
            player.release()
        }
    }
    LaunchedEffect(player, contentId, url) {
        while (true) {
            delay(1_000)
            positionMs = player.currentPosition.coerceAtLeast(0)
            if (player.isPlaying && contentId != null && url != null && positionMs % 5_000 < 1_000) {
                onProgress(contentId, url, positionMs, player.duration.takeIf { it > 0 } ?: 0L)
            }
        }
    }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        if (!fullscreen) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = tr("Back", "رجوع"), tint = Color.White) }
                Text(title.ifBlank { tr("Nova Player", "مشغل نوفا") }, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = { fullscreen = true }) {
                    Text("⛶", color = Color.White, fontSize = 22.sp)
                }
            }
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
                        subtitleView?.setStyle(
                            androidx.media3.ui.CaptionStyleCompat(
                                android.graphics.Color.WHITE,
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT,
                                androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                                android.graphics.Color.BLACK,
                                Typeface.DEFAULT_BOLD,
                            ),
                        )
                        subtitleView?.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, captionSize)
                        playerView = this
                    }
                },
                update = {
                    it.player = player
                    playerView = it
                    it.subtitleView?.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, captionSize)
                },
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
        if (isBuffering) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator(Modifier.size(24.dp), color = NovaBlue, strokeWidth = 2.dp)
            }
        }
        playerError?.let {
            Text(tr("Playback error: ", "خطأ في التشغيل: ") + it, color = Color(0xFFFF8A80), modifier = Modifier.padding(14.dp))
        }
        if (url != null) {
            val duration = player.duration.takeIf { it > 0 } ?: 0L
            Slider(
                value = if (isDragging) dragPosition else positionMs.toFloat(),
                onValueChange = { dragPosition = it; isDragging = true },
                onValueChangeFinished = {
                    player.seekTo(dragPosition.toLong())
                    positionMs = dragPosition.toLong()
                    isDragging = false
                },
                valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                enabled = duration > 0,
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(positionMs), color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.weight(1f))
                Text(formatTime(duration), color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
            }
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
                TextButton(onClick = {
                    subtitlePicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/plain"))
                }) { Text(tr("Add file", "ملف ترجمة"), color = NovaBlue) }
                TextButton(onClick = {
                    captionSize = (captionSize - 2f).coerceAtLeast(12f)
                    playerView?.subtitleView?.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, captionSize)
                }) { Text("A−", color = Color.White) }
                TextButton(onClick = {
                    captionSize = (captionSize + 2f).coerceAtMost(34f)
                    playerView?.subtitleView?.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, captionSize)
                }) { Text("A+", color = Color.White) }
                TextButton(onClick = { fullscreen = !fullscreen }) {
                    Text(if (fullscreen) tr("Exit", "خروج") else tr("Fullscreen", "ملء الشاشة"), color = NovaBlue)
                }
            }
            subtitleMessage?.let { Text(it, color = NovaBlue, modifier = Modifier.padding(horizontal = 16.dp)) }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun tr(english: String, arabic: String): String =
    if ((LocalConfiguration.current.locales[0]?.language ?: "en") == "ar") arabic else english

private fun formatTime(milliseconds: Long): String {
    val total = milliseconds / 1_000
    return "%d:%02d".format(total / 60, total % 60)
}
