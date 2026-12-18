package com.ysr.autotv

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.ysr.autotv.model.DefaultChannels
import com.ysr.autotv.model.Kanal
import com.ysr.autotv.update.UpdateInfo
import com.ysr.autotv.update.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MainAppScreen()
            }
        }
    }
}

enum class ActiveScreen { DASHBOARD, LIVE_TV, YOUTUBE, SETTINGS }

@Composable
fun MainAppScreen() {
    var currentScreen by remember { mutableStateOf(ActiveScreen.DASHBOARD) }
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("ysr_auto_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var favorites by remember {
        mutableStateOf(sharedPrefs.getStringSet("fav_ids", emptySet()) ?: emptySet())
    }

    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        availableUpdate = UpdateManager.checkForUpdate(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0C1B))
    ) {
        when (currentScreen) {
            ActiveScreen.DASHBOARD -> DashboardScreen(
                onNavigate = { currentScreen = it }
            )
            ActiveScreen.LIVE_TV -> LiveTvScreen(
                favorites = favorites,
                onToggleFavorite = { id ->
                    val newFavs = if (favorites.contains(id)) favorites - id else favorites + id
                    favorites = newFavs
                    sharedPrefs.edit().putStringSet("fav_ids", newFavs).apply()
                },
                onBack = { currentScreen = ActiveScreen.DASHBOARD }
            )
            ActiveScreen.YOUTUBE -> YouTubeScreen(
                onBack = { currentScreen = ActiveScreen.DASHBOARD }
            )
            ActiveScreen.SETTINGS -> SettingsScreen(
                onBack = { currentScreen = ActiveScreen.DASHBOARD },
                onUpdateFound = { availableUpdate = it }
            )
        }
    }

    availableUpdate?.let { info ->
        AlertDialog(
            onDismissRequest = { if (!isDownloading) availableUpdate = null },
            containerColor = Color(0xFF241D35),
            title = { Text("Yeni Guncelleme: v${info.versionName}", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(info.releaseNotes, color = Color.LightGray, fontSize = 14.sp)
                    if (isDownloading) {
                        LinearProgressIndicator(
                            progress = { downloadProgress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Indiriliyor: %$downloadProgress", color = Color(0xFF00E5FF), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDownloading,
                    onClick = {
                        isDownloading = true
                        scope.launch {
                            val ok = UpdateManager.downloadAndInstallApk(context, info.apkUrl) { percent ->
                                downloadProgress = percent
                            }
                            isDownloading = false
                            if (ok) availableUpdate = null
                        }
                    }
                ) {
                    Text("Indir ve Kur")
                }
            },
            dismissButton = {
                if (!isDownloading) {
                    TextButton(onClick = { availableUpdate = null }) {
                        Text("Sonra", color = Color.LightGray)
                    }
                }
            }
        )
    }
}

@Composable
fun DashboardScreen(onNavigate: (ActiveScreen) -> Unit) {
    var timeString by remember { mutableStateOf("") }
    var dateString by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            val cal = Calendar.getInstance()
            timeString = SimpleDateFormat("HH:mm", Locale.getDefault()).format(cal.time)
            dateString = SimpleDateFormat("dd MMMM, EEEE", Locale("tr", "TR")).format(cal.time)
            delay(1000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2C1B4D), Color(0xFF140D26), Color(0xFF0B0614))
                )
            )
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize().padding(bottom = 76.dp)) {
            Box(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x22FFFFFF))
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "YSR AUTO TV",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DashboardQuickButton(Icons.Default.Cast, "Yansit", Color(0xFF007ACC)) {}
                        DashboardQuickButton(Icons.Default.Mic, "Sesli", Color(0xFF2E7D32)) {}
                        DashboardQuickButton(Icons.Default.Settings, "Ayarlar", Color(0xFF555555)) {
                            onNavigate(ActiveScreen.SETTINGS)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF241D35)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(timeString, color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        Text(dateString, color = Color.LightGray, fontSize = 14.sp)
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF241D35)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(0.8f).fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Turkiye", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Arac Modu", color = Color.Gray, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(34.dp))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.9f)
                .height(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1B142C))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockItem(Icons.Default.Tv, "Canli TV", Color(0xFFE91E63)) { onNavigate(ActiveScreen.LIVE_TV) }
            DockItem(Icons.Default.Movie, "Film", Color(0xFF9C27B0)) {}
            DockItem(Icons.Default.PlayArrow, "YouTube", Color(0xFFD32F2F)) { onNavigate(ActiveScreen.YOUTUBE) }
            DockItem(Icons.Default.Radio, "Radyo", Color(0xFFFF9800)) {}
            DockItem(Icons.Default.Language, "Tarayici", Color(0xFF00BCD4)) {}
            DockItem(Icons.Default.Settings, "Ayarlar", Color(0xFF607D8B)) { onNavigate(ActiveScreen.SETTINGS) }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun LiveTvScreen(
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("ysr_auto_prefs", Context.MODE_PRIVATE) }
    val m3uUrl = remember {
        sharedPrefs.getString("custom_m3u", "")?.takeIf { it.isNotBlank() }
            ?: "https://iptv-org.github.io/iptv/countries/tr.m3u"
    }

    var channelList by remember { mutableStateOf(DefaultChannels.list) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tum kanallar") }
    var showCategoryDialog by remember { mutableStateOf(false) }

    val categories = remember(channelList, favorites) {
        val base = mutableListOf("Tum kanallar", "★ Favoriler")
        val fromChannels = channelList.map { it.group }.distinct().filter { it.isNotEmpty() }
        base.addAll(fromChannels)
        base
    }

    val filteredList = remember(channelList, searchQuery, selectedCategory, favorites) {
        channelList.filter { channel ->
            val matchesSearch = channel.name.contains(searchQuery, ignoreCase = true)
            val matchesCategory = when (selectedCategory) {
                "Tum kanallar" -> true
                "★ Favoriler" -> favorites.contains(channel.id)
                else -> channel.group == selectedCategory
            }
            matchesSearch && matchesCategory
        }
    }

    var currentChannelIndex by remember { mutableIntStateOf(0) }
    val currentChannel = filteredList.getOrNull(currentChannelIndex)

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    LaunchedEffect(currentChannel) {
        currentChannel?.let {
            exoPlayer.setMediaItem(MediaItem.fromUri(it.url))
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(m3uUrl) {
        coroutineScope.launch {
            val fetched = fetchM3uChannels(m3uUrl)
            if (fetched.isNotEmpty()) {
                channelList = fetched
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF130D26))
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight()
                .padding(end = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Kanal ara", color = Color.Gray, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF241D35),
                        unfocusedContainerColor = Color(0xFF1F182E),
                        focusedBorderColor = Color(0xFF8E24AA),
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = { showCategoryDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C1B4D)),
                modifier = Modifier.fillMaxWidth().height(38.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Grup: $selectedCategory", color = Color.White, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(filteredList) { index, channel ->
                    val isSelected = index == currentChannelIndex
                    val isFav = favorites.contains(channel.id)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color(0xFF4A148C) else Color(0xFF1B142C))
                            .clickable { currentChannelIndex = index }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${index + 1}",
                                color = if (isSelected) Color.White else Color.Gray,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(32.dp)
                            )
                            Text(
                                text = channel.name,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(channel.id) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = if (isFav) Color(0xFFFFD54F) else Color.Gray
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ControlButton("◀ CH-", Modifier.weight(1f)) {
                    if (currentChannelIndex > 0) currentChannelIndex--
                }
                ControlButton("CH+ ▶", Modifier.weight(1f)) {
                    if (currentChannelIndex < filteredList.size - 1) currentChannelIndex++
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(0.62f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            currentChannel?.let {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(0.7f), Color.Transparent)))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(it.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("YSR AUTO TV", color = Color.White.copy(0.8f), fontSize = 14.sp)
                }
            }
        }
    }

    if (showCategoryDialog) {
        Dialog(onDismissRequest = { showCategoryDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF241D35)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(0.85f).height(320.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Kategoriler", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(categories) { _, cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedCategory == cat) Color(0xFF4A148C) else Color(0xFF1B142C))
                                    .clickable {
                                        selectedCategory = cat
                                        currentChannelIndex = 0
                                        showCategoryDialog = false
                                    }
                                    .padding(12.dp)
                            ) {
                                Text(cat, color = Color.White, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeScreen(onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient = WebViewClient()
                    webChromeClient = WebChromeClient()
                    loadUrl("https://m.youtube.com")
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(12.dp)
                .size(40.dp)
                .background(Color.Black.copy(0.6f), RoundedCornerShape(20.dp))
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
        }
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onUpdateFound: (UpdateInfo) -> Unit
) {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("ysr_auto_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var customM3uUrl by remember { mutableStateOf(sharedPrefs.getString("custom_m3u", "") ?: "") }
    var githubUser by remember { mutableStateOf(sharedPrefs.getString("github_username", UpdateManager.GITHUB_USERNAME) ?: UpdateManager.GITHUB_USERNAME) }
    var statusMsg by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
            }
            Text("Ayarlar (v${BuildConfig.VERSION_NAME})", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        OutlinedTextField(
            value = customM3uUrl,
            onValueChange = { customM3uUrl = it; statusMsg = "" },
            label = { Text("Ozel IPTV / M3U Linki (Bos birakilirsa varsayilan TR listesi)", color = Color.LightGray) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF8E24AA)
            )
        )

        OutlinedTextField(
            value = githubUser,
            onValueChange = { githubUser = it; statusMsg = "" },
            label = { Text("GitHub Kullanici Adi (Depo: Ysr-apk-Guncelleme)", color = Color.LightGray) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF00E5FF)
            )
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    sharedPrefs.edit()
                        .putString("custom_m3u", customM3uUrl.trim())
                        .putString("github_username", githubUser.trim())
                        .apply()
                    statusMsg = "Ayarlar kaydedildi!"
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6200EE))
            ) {
                Text("Kaydet")
            }

            Button(
                onClick = {
                    sharedPrefs.edit().putString("github_username", githubUser.trim()).apply()
                    statusMsg = "Guncelleme kontrol ediliyor..."
                    scope.launch {
                        val update = UpdateManager.checkForUpdate(context)
                        if (update != null) {
                            onUpdateFound(update)
                            statusMsg = "Yeni surum bulundu: v${update.versionName}"
                        } else {
                            statusMsg = "Uygulama guncel (v${BuildConfig.VERSION_NAME})."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
            ) {
                Text("Guncelleme Kontrol Et")
            }
        }

        if (statusMsg.isNotBlank()) {
            Text(statusMsg, color = Color(0xFF4ADE80), fontSize = 13.sp)
        }
    }
}

@Composable
fun DashboardQuickButton(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, color = Color.LightGray, fontSize = 11.sp)
    }
}

@Composable
fun DockItem(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

@Composable
fun ControlButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF211738)),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = modifier.height(38.dp)
    ) {
        Text(text, color = Color.White, fontSize = 12.sp)
    }
}

suspend fun fetchM3uChannels(urlStr: String): List<Kanal> = withContext(Dispatchers.IO) {
    val list = mutableListOf<Kanal>()
    try {
        val client = OkHttpClient()
        val request = Request.Builder().url(urlStr).build()
        val response = client.newCall(request).execute()
        val body = response.body?.string() ?: return@withContext emptyList<Kanal>()

        var currentGroup = "Ulusal"
        var currentName = ""
        var currentId = 1

        body.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("#EXTINF:")) {
                val groupMatch = "group-title=\"([^\"]+)\"".toRegex().find(trimmed)
                currentGroup = groupMatch?.groupValues?.get(1) ?: "Ulusal"
                val nameParts = trimmed.split(",")
                currentName = nameParts.lastOrNull()?.trim() ?: "Bilinmeyen Kanal"
            } else if (trimmed.startsWith("http")) {
                list.add(
                    Kanal(
                        id = currentId.toString(),
                        name = currentName,
                        url = trimmed,
                        group = currentGroup
                    )
                )
                currentId++
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    list
}
