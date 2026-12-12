package pt.kmplay.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class KmSection(val title: String) {
    HOME("Destaques"),
    MOVIES("Filmes"),
    SERIES("Séries"),
    LIVE("TV & Rádio"),
    MUSIC("Música")
}

private data class Shelf(val title: String, val items: List<String>)

@Composable
fun KmPlayApp() {
    var selected by remember { mutableStateOf(KmSection.HOME) }
    var liveTab by remember { mutableStateOf("Televisão") }

    BackHandler(enabled = selected != KmSection.HOME || liveTab != "Televisão") {
        if (selected == KmSection.LIVE && liveTab == "Rádio") {
            liveTab = "Televisão"
        } else {
            selected = KmSection.HOME
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B1022), Color(0xFF070812), Color(0xFF070812))
                    )
                )
                .padding(horizontal = 38.dp, vertical = 22.dp)
        ) {
            TopNavigation(selected = selected, onSelect = { selected = it })
            Spacer(Modifier.height(22.dp))

            when (selected) {
                KmSection.HOME -> HomeScreen()
                KmSection.MOVIES -> CatalogScreen("Filmes", listOf(
                    Shelf("Em destaque", listOf("Estreias", "Mais vistos", "Ação", "Drama", "Comédia", "Suspense")),
                    Shelf("Explorar por género", listOf("Ação", "Aventura", "Animação", "Documentário", "Ficção científica"))
                ))
                KmSection.SERIES -> CatalogScreen("Séries", listOf(
                    Shelf("Em destaque", listOf("Novidades", "Mais populares", "Drama", "Crime", "Comédia")),
                    Shelf("Explorar por género", listOf("Drama", "Crime", "Mistério", "Fantasia", "Documentário"))
                ))
                KmSection.LIVE -> LiveScreen(liveTab = liveTab, onTabChange = { liveTab = it })
                KmSection.MUSIC -> CatalogScreen("Música", listOf(
                    Shelf("As tuas playlists", listOf("Favoritas", "Descobrir", "Pop", "Rock", "Dance")),
                    Shelf("Álbuns", listOf("Lançamentos", "Mais ouvidos", "Essenciais")),
                    Shelf("Artistas", listOf("Em destaque", "Descobrir artistas"))
                ))
            }
        }
    }
}

@Composable
private fun TopNavigation(selected: KmSection, onSelect: (KmSection) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black)
                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center
        ) {
            Text("KM", fontWeight = FontWeight.Black, fontSize = 17.sp, color = Color.White)
        }
        Spacer(Modifier.width(10.dp))
        KmSection.entries.forEach { section ->
            FocusNavItem(
                title = section.title,
                selected = section == selected,
                onClick = { onSelect(section) },
                requestInitialFocus = section == KmSection.HOME
            )
        }
        Spacer(Modifier.weight(1f))
        Text("⌕", color = Color.White.copy(alpha = 0.8f), fontSize = 30.sp)
    }
}

@Composable
private fun FocusNavItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    requestInitialFocus: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(requestInitialFocus) {
        if (requestInitialFocus) focusRequester.requestFocus()
    }
    val background by animateColorAsState(
        when {
            focused -> Color(0xFF8A7BFF)
            selected -> Color(0xFF282345)
            else -> Color.Transparent
        },
        label = "navigation-focus"
    )
    Box(
        modifier = Modifier
            .then(if (requestInitialFocus) Modifier.focusRequester(focusRequester) else Modifier)
            .clip(RoundedCornerShape(30.dp))
            .background(background)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(30.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp)
    ) {
        Text(
            title,
            color = if (focused || selected) Color.White else Color(0xFFB8B8C9),
            fontSize = 15.sp,
            fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun HomeScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF25284B), Color(0xFF19152E), Color(0xFF101321))
                        )
                    )
                    .padding(32.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("KM PLAY ORIGINAL", color = Color(0xFFB7AEFF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("O teu próximo mundo\ncomeça aqui.", color = Color.White, fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Filmes  •  Séries  •  Televisão  •  Música", color = Color(0xFFD4D2E5), fontSize = 15.sp)
                    FocusAction("Explorar agora") { }
                }
            }
        }
        item { ShelfRow("Filmes em destaque", listOf("Estreias", "Mais populares", "Ação", "Drama", "Comédia", "Suspense")) }
        item { ShelfRow("Séries para descobrir", listOf("Novidades", "Mais vistas", "Crime", "Mistério", "Fantasia")) }
        item { ShelfRow("Televisão e rádio", listOf("Canais em direto", "Mega Hits", "Rádios portuguesas")) }
        item { ShelfRow("Música", listOf("Playlists", "Álbuns", "Artistas", "Mais ouvidos")) }
    }
}

@Composable
private fun CatalogScreen(title: String, shelves: List<Shelf>) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(title, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(18.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(24.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            items(shelves) { shelf -> ShelfRow(shelf.title, shelf.items) }
        }
    }
}

@Composable
private fun LiveScreen(liveTab: String, onTabChange: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text("TV & Rádio", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Televisão", "Rádio").forEach { label ->
                FocusNavItem(label, liveTab == label) { onTabChange(label) }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (liveTab == "Televisão") {
            ShelfRow("Canais de televisão", listOf("CNN Portugal", "RTP 1", "SIC", "TVI", "CNN International"))
        } else {
            ShelfRow("Rádios portuguesas", listOf("Mega Hits", "Comercial", "M80", "Antena 1", "Smooth FM", "Observador"))
        }
    }
}

@Composable
private fun ShelfRow(title: String, entries: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(entries) { entry -> MediaTile(entry) }
        }
    }
}

@Composable
private fun MediaTile(title: String) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        if (focused) Color(0xFFB9AEFF) else Color.White.copy(alpha = 0.08f),
        label = "tile-focus"
    )
    Column(
        modifier = Modifier
            .width(190.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { }
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF282B48), Color(0xFF171A2C)))
            )
            .border(if (focused) 3.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF3B3D60)),
            contentAlignment = Alignment.Center
        ) {
            Text("▶", color = Color.White, fontSize = 27.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FocusAction(title: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clip(RoundedCornerShape(30.dp))
            .background(if (focused) Color.White else Color(0xFF8A7BFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text(title, color = if (focused) Color(0xFF16132A) else Color.White, fontWeight = FontWeight.Bold)
    }
}
