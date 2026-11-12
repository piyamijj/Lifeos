package com.lifeos.app.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.lifeos.app.R
import com.lifeos.app.core.navigation.Screen
import com.lifeos.app.core.theme.*
import com.lifeos.app.feature.news.NewsViewModel
import kotlinx.coroutines.delay

data class DashboardTile(
    val route: String,
    val titleRes: Int,
    val icon: ImageVector,
    val gradientStart: Color,
    val gradientEnd: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    navController: NavController,
    onLanguageToggle: () -> Unit,
    newsViewModel: NewsViewModel = hiltViewModel()
) {
    val newsState by newsViewModel.uiState.collectAsState()
    val locale = LocalAppLocale.current

    val tiles = listOf(
        DashboardTile(Screen.Calculator.route, R.string.tile_calculator, Icons.Default.Calculate, CyberBlue, CyberPurple),
        DashboardTile(Screen.Pedometer.route, R.string.tile_pedometer, Icons.Default.DirectionsWalk, CyberGreen, CyberBlue),
        DashboardTile(Screen.Location.route, R.string.tile_location, Icons.Default.LocationOn, CyberOrange, CyberBlue),
        DashboardTile(Screen.HeartRate.route, R.string.tile_heart_rate, Icons.Default.Favorite, Color(0xFFFF4C6E), CyberOrange),
        DashboardTile(Screen.News.route, R.string.tile_news, Icons.Default.Newspaper, CyberBlue, CyberGreen),
        DashboardTile(Screen.AiChat.route, R.string.tile_ai_chat, Icons.Default.SmartToy, CyberPurple, CyberBlue),
        DashboardTile(Screen.Vless.route, R.string.tile_vless, Icons.Default.VpnKey, CyberOrange, CyberPurple),
        DashboardTile(Screen.Browser.route, R.string.tile_browser, Icons.Default.Web, CyberGreen, CyberPurple),
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "LifeOS",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    // Single-tap language toggle
                    TextButton(onClick = onLanguageToggle) {
                        Text(
                            text = if (locale.language == "fa") "🇮🇷 FA → TR 🇹🇷" else "🇹🇷 TR → FA 🇮🇷",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.nav_settings))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── News Ticker Band ──────────────────────────────────────────────
            if (newsState.items.isNotEmpty()) {
                NewsTicker(
                    items = newsState.items.map { it.title },
                    onItemClick = { navController.navigate(Screen.News.route) }
                )
            }

            // ── Feature Tiles Grid ─────────────────────────────────────────
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tiles) { tile ->
                    DashboardTileCard(
                        tile = tile,
                        onClick = { navController.navigate(tile.route) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardTileCard(
    tile: DashboardTile,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(tile.gradientStart.copy(alpha = 0.8f), tile.gradientEnd.copy(alpha = 0.6f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(tile.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun NewsTicker(
    items: List<String>,
    onItemClick: () -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(items) {
        while (true) {
            delay(3500)
            if (items.isNotEmpty()) {
                currentIndex = (currentIndex + 1) % items.size
                listState.animateScrollToItem(currentIndex)
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Newspaper,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.width(8.dp))
            LazyRow(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onItemClick),
                userScrollEnabled = false
            ) {
                items(items) { headline ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(400))
                    ) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(end = 32.dp)
                        )
                    }
                }
            }
        }
    }
}
