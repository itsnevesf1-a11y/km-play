package pt.kmplay.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import pt.kmplay.app.core.data.KmRepository
import pt.kmplay.app.core.model.LiveChannel
import pt.kmplay.app.core.model.MediaDetail
import pt.kmplay.app.core.model.MediaItem
import pt.kmplay.app.core.model.MusicTrack
import pt.kmplay.app.core.model.LyricsLine
import pt.kmplay.app.core.model.MediaStream
import pt.kmplay.app.core.model.AddonConfig
import pt.kmplay.app.core.model.SubtitleTrack
import pt.kmplay.app.core.network.KmApiFactory
import pt.kmplay.app.core.settings.KmServerSettings

private enum class KmSection(val title: String) {
    HOME("Início"), MOVIES("Filmes"), SERIES("Séries"), LIVE("TV & Rádio"),
    MUSIC("Música"), SETTINGS("Definições")
}

@Composable
fun KmPlayApp() {
    val context = LocalContext.current
    val settings = remember(context) { KmServerSettings(context) }
    val serverUrl by settings.serverBaseUrl.collectAsState(initial = "")
    val customAddons by settings.customAddons.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(KmSection.HOME) }
    var liveTab by remember { mutableStateOf("Televisão") }
    var serverDraft by remember(serverUrl) { mutableStateOf(serverUrl.removeSuffix("/")) }
    var addonDraft by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Configura o servidor para carregar conteúdos reais.") }
    var busy by remember { mutableStateOf(false) }
    var movies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var series by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var channels by remember { mutableStateOf<List<LiveChannel>>(emptyList()) }
    var radios by remember { mutableStateOf<List<LiveChannel>>(emptyList()) }
    var tracks by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var detail by remember { mutableStateOf<MediaDetail?>(null) }
    var search by remember { mutableStateOf("") }
    var playbackUrl by remember { mutableStateOf<String?>(null) }
    var playbackTitle by remember { mutableStateOf("") }
    var playbackAudioOnly by remember { mutableStateOf(false) }
    var playbackSubtitleUrl by remember { mutableStateOf<String?>(null) }
    var syncedLyrics by remember { mutableStateOf<List<LyricsLine>>(emptyList()) }
    var plainLyrics by remember { mutableStateOf("") }
    var playbackPositionMs by remember { mutableStateOf(0L) }
    var streamChoices by remember { mutableStateOf<List<MediaStream>>(emptyList()) }
    var subtitleChoices by remember { mutableStateOf<List<SubtitleTrack>>(emptyList()) }
    var sourceTitle by remember { mutableStateOf("") }

    val repository = remember(serverUrl) {
        serverUrl.takeIf { it.isNotBlank() }?.let {
            runCatching { KmRepository(KmApiFactory.create(it)) }.getOrNull()
        }
    }

    LaunchedEffect(repository, selected) {
        if (repository == null || selected == KmSection.SETTINGS) return@LaunchedEffect
        busy = true
        status = "A carregar conteúdos…"
        try {
            when (selected) {
                KmSection.MOVIES -> {
                    movies = repository.movies().metas
                    status = "${movies.size} filmes carregados"
                }
                KmSection.SERIES -> {
                    series = repository.series().metas
                    status = "${series.size} séries carregadas"
                }
                KmSection.LIVE -> {
                    val live = repository.tvRadio()
                    channels = live.tv
                    radios = live.radio
                    status = "${channels.size} canais · ${radios.size} rádios"
                }
                KmSection.MUSIC -> {
                    val discovery = repository.music()
                    tracks = discovery.topTracks
                    status = "${tracks.size} músicas disponíveis"
                }
                else -> Unit
            }
        } catch (error: Exception) {
            status = "Não foi possível carregar: ${error.message ?: "erro de ligação"}"
        } finally {
            busy = false
        }
    }

    BackHandler(enabled = playbackUrl != null || streamChoices.isNotEmpty() || detail != null || selected != KmSection.HOME || liveTab != "Televisão") {
        when {
            playbackUrl != null -> { playbackUrl = null; playbackSubtitleUrl = null }
            streamChoices.isNotEmpty() -> streamChoices = emptyList()
            detail != null -> detail = null
            selected == KmSection.LIVE && liveTab == "Rádio" -> liveTab = "Televisão"
            else -> selected = KmSection.HOME
        }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF080910)) {
        Column(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF151629), Color(0xFF080910)))
            ).padding(horizontal = 34.dp, vertical = 20.dp)
        ) {
            TopNavigation(selected) { selected = it; detail = null }
            Spacer(Modifier.height(20.dp))
            if (playbackUrl != null && selected == KmSection.LIVE) {
                LivePlaybackScreen(
                    title = playbackTitle,
                    streamUrl = playbackUrl!!,
                    audioOnly = playbackAudioOnly,
                    channels = if (liveTab == "Televisão") channels else radios,
                    onBack = { playbackUrl = null; playbackSubtitleUrl = null },
                    onPlay = { channel ->
                        val raw = channel.playbackUrl.ifBlank { channel.streamUrl }
                        val nextUrl = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "${serverUrl.trimEnd('/')}/${raw.trimStart('/')}"
                        if (nextUrl.startsWith("https://")) {
                            playbackTitle = channel.name
                            playbackAudioOnly = channel.mode.equals("radio", true)
                            playbackUrl = nextUrl
                        }
                    }
                )
            } else if (playbackUrl != null) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("‹  Voltar", color = Color.White, modifier = Modifier.clickable { playbackUrl = null }.padding(8.dp))
                        Text(playbackTitle, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    KmMediaPlayer(
                        streamUrl = playbackUrl!!, subtitleUrl = playbackSubtitleUrl,
                        isAudioOnly = playbackAudioOnly,
                        modifier = Modifier.fillMaxWidth().then(if (playbackAudioOnly) Modifier.height(210.dp) else Modifier.weight(1f)),
                        onPositionChanged = { playbackPositionMs = it }
                    )
                    if (playbackAudioOnly && (syncedLyrics.isNotEmpty() || plainLyrics.isNotBlank())) {
                        LyricsPanel(syncedLyrics, plainLyrics, playbackPositionMs)
                    }
                }
            } else if (streamChoices.isNotEmpty()) {
                SourcePickerScreen(sourceTitle, streamChoices, subtitleChoices, onBack = { streamChoices = emptyList() }) { stream, subtitle ->
                    val base = serverUrl.trimEnd('/')
                    val raw = stream.playbackUrl ?: stream.torrentStreamUrl ?: stream.url.orEmpty()
                    val url = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "$base/$raw".replace("$base//", "$base/")
                    val subRaw = subtitle?.vttUrl.orEmpty()
                    val subUrl = if (subRaw.isBlank()) null else if (subRaw.startsWith("http")) subRaw else "$base/${subRaw.trimStart('/')}"
                    if (url.startsWith("https://")) {
                        playbackTitle = stream.title
                        playbackSubtitleUrl = subUrl
                        playbackAudioOnly = false
                        playbackUrl = url
                        streamChoices = emptyList()
                    } else status = "A fonte não tem um endereço HTTPS válido."
                }
            } else if (detail != null) {
                MediaDetailScreen(detail!!, onBack = { detail = null }, onPlay = { media ->
                    scope.launch {
                        try {
                            val groups = repository?.streams(media, customAddons)?.groups.orEmpty()
                            streamChoices = groups.flatMap { it.streams }
                            subtitleChoices = repository?.subtitles(media)?.subtitles.orEmpty()
                            sourceTitle = media.name
                            if (streamChoices.isEmpty()) status = "Não foram encontradas fontes para este conteúdo."
                        } catch (e: Exception) { status = "Erro ao procurar fontes: " + (e.message ?: "erro") }
                    }
                }, onEpisodePlay = { episode ->
                    scope.launch {
                        try {
                            val groups = repository?.streams(episode, customAddons)?.groups.orEmpty()
                            streamChoices = groups.flatMap { it.streams }
                            subtitleChoices = repository?.subtitles(episode)?.subtitles.orEmpty()
                            sourceTitle = episode.name
                            if (streamChoices.isEmpty()) status = "Não foram encontradas fontes para este episódio."
                        } catch (e: Exception) { status = "Erro ao procurar fontes: " + (e.message ?: "erro") }
                    }
                })
            } else when (selected) {
                KmSection.HOME -> HomeScreen(status, serverUrl.isNotBlank()) { selected = KmSection.MOVIES }
                KmSection.MOVIES -> CatalogScreen("Filmes", movies, busy, status) { item ->
                    scope.launch {
                        try { detail = repository?.details(item)?.meta }
                        catch (e: Exception) { status = "Erro nos detalhes: ${e.message}" }
                    }
                }
                KmSection.SERIES -> CatalogScreen("Séries", series, busy, status) { item ->
                    scope.launch {
                        try { detail = repository?.details(item)?.meta }
                        catch (e: Exception) { status = "Erro nos detalhes: ${e.message}" }
                    }
                }
                KmSection.LIVE -> LiveScreen(liveTab, { liveTab = it }, if (liveTab == "Televisão") channels else radios, busy, status) { channel ->
                    val raw = channel.playbackUrl.ifBlank { channel.streamUrl }
                    val url = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "${serverUrl.trimEnd('/')}/${raw.trimStart('/')}"
                    if (url.startsWith("https://")) {
                        playbackTitle = channel.name
                        playbackAudioOnly = channel.mode.equals("radio", true)
                        playbackUrl = url
                    } else status = "Este canal não disponibilizou um endereço de reprodução válido."
                }
                KmSection.MUSIC -> MusicScreen(
                    tracks, busy, status, search, { search = it },
                    onSearch = {
                        scope.launch {
                            try { tracks = repository?.searchMusic(search)?.tracks.orEmpty(); status = "${tracks.size} resultados" }
                            catch (e: Exception) { status = "Pesquisa falhou: ${e.message}" }
                        }
                    },
                    onPlay = { track ->
                        scope.launch {
                            try {
                                val resolved = repository?.musicStream(track)
                                val raw = resolved?.streamUrl.orEmpty()
                                val url = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "${serverUrl.trimEnd('/')}/${raw.trimStart('/')}"
                                if (raw.isNotBlank() && url.startsWith("https://")) {
                                    playbackTitle = "${track.title} · ${track.artist}"
                                    playbackAudioOnly = true
                                    playbackSubtitleUrl = null
                                    playbackPositionMs = 0L
                                    playbackUrl = url
                                    val lyricResult = runCatching { repository?.lyrics(track) }.getOrNull()
                                    syncedLyrics = lyricResult?.synced.orEmpty()
                                    plainLyrics = lyricResult?.plain.orEmpty()
                                } else status = "O servidor não forneceu fluxo de áudio direto; falta integrar o fallback YouTube Music."
                            } catch (e: Exception) { status = "Falha ao iniciar música: ${e.message}" }
                        }
                    }
                )
                KmSection.SETTINGS -> SettingsScreen(
                    serverDraft, { serverDraft = it }, status,
                    save = {
                        scope.launch {
                            try {
                                settings.saveServerBaseUrl(serverDraft)
                                status = "Endereço guardado."
                                selected = KmSection.HOME
                            } catch (e: Exception) { status = e.message ?: "Endereço inválido" }
                        }
                    },
                    addons = customAddons,
                    addonUrl = addonDraft,
                    onAddonUrl = { addonDraft = it },
                    onAddAddon = {
                        scope.launch {
                            try {
                                val addon = repository?.validateAddon(addonDraft)
                                    ?: throw IllegalStateException("Configura primeiro o servidor HTTPS.")
                                settings.saveCustomAddons(customAddons + addon)
                                addonDraft = ""
                                status = "Addon ${addon.name} validado e guardado."
                            } catch (e: Exception) { status = "Não foi possível adicionar o addon: " + (e.message ?: "erro") }
                        }
                    },
                    onRemoveAddon = { addon ->
                        scope.launch { settings.saveCustomAddons(customAddons.filterNot { it.id == addon.id }) }
                    }
                )
            }
        }
    }
}

@Composable
private fun TopNavigation(selected: KmSection, onSelect: (KmSection) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(Color.Black).border(1.dp, Color.White.copy(alpha = .35f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
            Text("KM", color = Color.White, fontWeight = FontWeight.Black)
        }
        KmSection.entries.forEach { section ->
            FocusNavItem(section.title, selected == section, { onSelect(section) })
        }
    }
}

@Composable
private fun FocusNavItem(title: String, selected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val bg by animateColorAsState(if (focused) Color(0xFF9B243B) else if (selected) Color(0xFF38202A) else Color.Transparent, label = "nav")
    Box(
        Modifier.clip(RoundedCornerShape(24.dp)).background(bg)
            .border(if (focused) 2.dp else 1.dp, if (focused) Color.White else Color.Transparent, RoundedCornerShape(24.dp))
            .onFocusChanged { focused = it.isFocused }.focusable().clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 10.dp)
    ) { Text(title, color = Color.White, fontSize = 14.sp, fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium) }
}

@Composable
private fun HomeScreen(status: String, configured: Boolean, explore: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("KM PLAY", color = Color(0xFFE35A70), fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        Text("O entretenimento\nà tua maneira.", color = Color.White, fontSize = 38.sp, lineHeight = 43.sp, fontWeight = FontWeight.ExtraBold)
        Text(if (configured) status else "Primeiro, abre Definições e indica o endereço do servidor KM Play.", color = Color(0xFFB8B8C8), fontSize = 16.sp)
        FocusAction("Explorar filmes") { explore() }
        Text("Filmes · Séries · Televisão · Rádio · Música", color = Color(0xFF8F90A4))
    }
}

@Composable
private fun SettingsScreen(
    url: String, onUrl: (String) -> Unit, status: String, save: () -> Unit,
    addons: List<AddonConfig>, addonUrl: String, onAddonUrl: (String) -> Unit,
    onAddAddon: () -> Unit, onRemoveAddon: (AddonConfig) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Ligação ao KM Play", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("Introduz o endereço HTTPS público do servidor. Não uses localhost num dispositivo Android.", color = Color(0xFFB8B8C8))
        OutlinedTextField(value = url, onValueChange = onUrl, modifier = Modifier.fillMaxWidth(), label = { Text("https://teu-servidor") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
        Button(onClick = save) { Text("Guardar endereço") }
        Divider(color = Color(0xFF343548))
        Text("Addons Stremio", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("Adiciona um addon através do endereço do seu manifest.json. As fontes integradas KM Play continuam ativas.", color = Color(0xFFB8B8C8), fontSize = 13.sp)
        OutlinedTextField(value = addonUrl, onValueChange = onAddonUrl, modifier = Modifier.fillMaxWidth(), label = { Text("https://addon/manifest.json") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
        Button(onClick = onAddAddon, enabled = addonUrl.isNotBlank() && url.isNotBlank()) { Text("Validar e adicionar addon") }
        addons.forEach { addon ->
            Row(Modifier.fillMaxWidth().background(Color(0xFF191B2A), RoundedCornerShape(10.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(addon.name, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(addon.endpoint, color = Color(0xFF9B9BAD), fontSize = 11.sp)
                }
                Text("Remover", color = Color(0xFFE17A8B), modifier = Modifier.clickable { onRemoveAddon(addon) }.focusable().padding(8.dp))
            }
        }
        Text(status, color = Color(0xFFB8B8C8))
    }
}

@Composable
private fun CatalogScreen(title: String, entries: List<MediaItem>, busy: Boolean, status: String, onOpen: (MediaItem) -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(title, color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (busy) "A carregar…" else status, color = Color(0xFF9B9BAD), fontSize = 13.sp)
            }
            Text("Explorar  ›", color = Color(0xFFE17A8B), fontWeight = FontWeight.SemiBold)
        }
        if (entries.isEmpty() && !busy) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Sem conteúdos. Confirma o servidor e tenta novamente.", color = Color.White.copy(alpha = .75f))
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)
            ) {
                items(entries, key = { it.id }) { item ->
                    var focused by remember { mutableStateOf(false) }
                    Column(
                        Modifier.width(166.dp)
                            .onFocusChanged { focused = it.isFocused }
                            .border(
                                if (focused) 3.dp else 1.dp,
                                if (focused) Color(0xFFE35A70) else Color(0xFF303244),
                                RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF191B2A))
                            .clickable { onOpen(item) }
                            .focusable()
                            .padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AsyncImage(
                            model = item.poster,
                            contentDescription = item.name,
                            modifier = Modifier.fillMaxWidth().height(226.dp).clip(RoundedCornerShape(9.dp))
                        )
                        Text(item.name, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 2, minLines = 2, fontSize = 14.sp)
                        Text(
                            listOfNotNull(item.releaseInfo, item.imdbRating?.let { "IMDb $it" }).joinToString(" · "),
                            color = Color(0xFFB6B6C5), fontSize = 11.sp, maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaDetailScreen(
    item: MediaDetail, onBack: () -> Unit, onPlay: (MediaItem) -> Unit, onEpisodePlay: (MediaItem) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("‹  Voltar", color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
        AsyncImage(model = item.background.ifBlank { item.poster }, contentDescription = item.name, modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(18.dp)))
        Text(item.name, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Text(listOfNotNull(item.releaseInfo, item.runtime, item.imdbRating?.let { "IMDb $it" }).joinToString(" · "), color = Color(0xFFB8B8C8))
        Text(item.description, color = Color.White.copy(alpha = .86f))
        if (item.genres.isNotEmpty()) Text(item.genres.joinToString("  •  "), color = Color(0xFFE17A8B))
        FocusAction("Ver fontes disponíveis") {
            onPlay(MediaItem(id = item.id, imdbId = item.imdbId, type = item.type, name = item.name, poster = item.poster))
        }
        if (item.videos.isNotEmpty()) {
            Text("Episódios", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            item.videos.sortedWith(compareBy({ it.season }, { it.episode })).forEach { episode ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF191B2A))
                        .clickable {
                            onEpisodePlay(MediaItem(
                                id = item.id, imdbId = episode.id, type = "series",
                                name = "${item.name} · S${episode.season} E${episode.episode} · ${episode.title}",
                                poster = episode.thumbnail.ifBlank { item.poster }
                            ))
                        }.focusable().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(model = episode.thumbnail.ifBlank { item.poster }, contentDescription = episode.title, modifier = Modifier.size(100.dp, 58.dp).clip(RoundedCornerShape(8.dp)))
                    Column(Modifier.weight(1f)) {
                        Text("Temporada ${episode.season} · Episódio ${episode.episode}", color = Color(0xFFE17A8B), fontSize = 12.sp)
                        Text(episode.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(episode.overview, color = Color(0xFFB8B8C8), maxLines = 2, fontSize = 12.sp)
                    }
                    Text("▶", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SourcePickerScreen(
    title: String,
    streams: List<MediaStream>,
    subtitles: List<SubtitleTrack>,
    onBack: () -> Unit,
    onSelect: (MediaStream, SubtitleTrack?) -> Unit
) {
    var selectedSubtitle by remember { mutableStateOf<SubtitleTrack?>(subtitles.firstOrNull { it.lang == "por" } ?: subtitles.firstOrNull { it.lang == "pob" }) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("‹  Voltar", color = Color.White, modifier = Modifier.clickable { onBack() }.padding(8.dp))
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Text("Legendas", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FocusNavItem("Sem legendas", selectedSubtitle == null) { selectedSubtitle = null }
            subtitles.take(5).forEach { sub ->
                FocusNavItem(sub.langLabel, selectedSubtitle?.id == sub.id) { selectedSubtitle = sub }
            }
        }
        Text("Fontes disponíveis · preferência 1080p / 720p", color = Color(0xFFB8B8C8), modifier = Modifier.padding(vertical = 12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(streams.sortedWith(compareBy<MediaStream>({ if (it.kind == "direct") 0 else 1 }, { when (it.quality.uppercase()) { "1080P" -> 0; "720P" -> 1; else -> 2 } }, { -it.seeders }))) { stream ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF191B2A))
                        .clickable { onSelect(stream, selectedSubtitle) }.focusable().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stream.title.ifBlank { stream.name }, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${stream.addonName} · ${stream.quality} · ${stream.kind}", color = Color(0xFFB8B8C8), fontSize = 12.sp)
                        if (stream.seeders > 0) Text("${stream.seeders} seeders", color = Color(0xFF8F90A4), fontSize = 11.sp)
                    }
                    Text("▶", color = Color(0xFFE35A70), fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun LivePlaybackScreen(
    title: String,
    streamUrl: String,
    audioOnly: Boolean,
    channels: List<LiveChannel>,
    onBack: () -> Unit,
    onPlay: (LiveChannel) -> Unit
) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(Modifier.weight(0.68f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("‹  Voltar", color = Color.White, modifier = Modifier.clickable { onBack() }.focusable().padding(8.dp))
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp)
            }
            KmMediaPlayer(
                streamUrl = streamUrl,
                isAudioOnly = audioOnly,
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        }
        Column(Modifier.weight(0.32f).fillMaxHeight()) {
            Text(if (audioOnly) "Rádios" else "Canais", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("A mudar de canal mantém o leitor nesta página.", color = Color(0xFF9B9BAD), fontSize = 11.sp, modifier = Modifier.padding(vertical = 8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(channels, key = { it.id.ifBlank { it.name } }) { channel ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (channel.name == title) Color(0xFF492331) else Color(0xFF191B2A))
                            .clickable { onPlay(channel) }.focusable().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        AsyncImage(model = channel.logoUrl, contentDescription = channel.name, modifier = Modifier.size(38.dp))
                        Text(channel.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveScreen(tab: String, onTab: (String) -> Unit, items: List<LiveChannel>, busy: Boolean, status: String, onPlay: (LiveChannel) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("TV & Rádio", color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp)) {
            listOf("Televisão", "Rádio").forEach { FocusNavItem(it, tab == it) { onTab(it) } }
        }
        Text(if (busy) "A carregar…" else status, color = Color(0xFF9B9BAD), fontSize = 13.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.id.ifBlank { it.name } }) { channel ->
                Row(Modifier.fillMaxWidth().background(Color(0xFF191B2A), RoundedCornerShape(12.dp)).clickable { onPlay(channel) }.focusable().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AsyncImage(model = channel.logoUrl, contentDescription = channel.name, modifier = Modifier.size(48.dp))
                    Text(channel.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MusicScreen(
    tracks: List<MusicTrack>, busy: Boolean, status: String, query: String,
    onQuery: (String) -> Unit, onSearch: () -> Unit, onPlay: (MusicTrack) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Text("Música", color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp)) {
            OutlinedTextField(value = query, onValueChange = onQuery, modifier = Modifier.weight(1f), label = { Text("Pesquisar músicas") }, singleLine = true)
            Button(onClick = onSearch) { Text("Pesquisar") }
        }
        Text(if (busy) "A carregar…" else status, color = Color(0xFF9B9BAD), fontSize = 13.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(tracks, key = { it.videoId }) { track ->
                Row(Modifier.fillMaxWidth().background(Color(0xFF191B2A), RoundedCornerShape(12.dp)).clickable { onPlay(track) }.focusable().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AsyncImage(model = track.artworkUrl, contentDescription = track.title, modifier = Modifier.size(58.dp).clip(RoundedCornerShape(8.dp)))
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(track.artist, color = Color(0xFFB8B8C8), fontSize = 13.sp)
                    }
                    Text(track.durationSec?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0') }" }.orEmpty(), color = Color(0xFFB8B8C8))
                }
            }
        }
    }
}

@Composable
private fun LyricsPanel(lines: List<LyricsLine>, plain: String, positionMs: Long) {
    val activeIndex = lines.indexOfLast { it.time * 1000.0 <= positionMs }
    if (lines.isNotEmpty()) {
        LazyColumn(Modifier.fillMaxWidth().height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lines.size) { index ->
                Text(
                    lines[index].text,
                    color = if (index == activeIndex) Color.White else Color(0xFF77798D),
                    fontSize = if (index == activeIndex) 20.sp else 15.sp,
                    fontWeight = if (index == activeIndex) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    } else {
        Text(plain, color = Color(0xFFB8B8C8), modifier = Modifier.fillMaxWidth().height(220.dp))
    }
}

@Composable
private fun FocusAction(title: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(Modifier.onFocusChanged { focused = it.isFocused }.focusable().clip(RoundedCornerShape(24.dp))
        .background(if (focused) Color.White else Color(0xFFB52C46)).clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 13.dp)) {
        Text(title, color = if (focused) Color.Black else Color.White, fontWeight = FontWeight.Bold)
    }
}
