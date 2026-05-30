package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.HomeScreen
import com.example.ui.PreviewScreen
import com.example.ui.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.WallpaperViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: WallpaperViewModel = viewModel()) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var isPreviewActive by remember { mutableStateOf(false) }
    var showTroubleshootDialog by remember { mutableStateOf(false) }

    val videoPath by viewModel.videoPath.collectAsState()
    val muteAudio by viewModel.muteAudio.collectAsState()
    val pauseOnTouch by viewModel.pauseOnTouch.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()

    val thumbnailFile = remember(videoPath) {
        viewModel.getThumbnailFile()
    }

    if (showTroubleshootDialog) {
        TroubleshootingDialog(
            onDismiss = { showTroubleshootDialog = false }
        )
    }

    if (isPreviewActive && !videoPath.isNullOrEmpty()) {
        PreviewScreen(
            videoPath = videoPath!!,
            onBack = { isPreviewActive = false }
        )
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text("VideoWall", style = MaterialTheme.typography.titleLarge) },
                    actions = {
                        IconButton(
                            onClick = { showTroubleshootDialog = true },
                            modifier = Modifier.testTag("button_help_info")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Device Help & Troubleshooting Guide",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    modifier = Modifier.testTag("bottom_nav_bar")
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Home") },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Home tab key link"
                            )
                        },
                        modifier = Modifier.testTag("nav_item_home")
                    )

                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Settings") },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings tab key link"
                            )
                        },
                        modifier = Modifier.testTag("nav_item_settings")
                    )
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (selectedTab == 0) {
                    HomeScreen(
                        videoPath = videoPath,
                        thumbnailFile = thumbnailFile,
                        onVideoSelected = { uri ->
                            viewModel.handleVideoSelected(uri) { success, error ->
                                if (success) {
                                    Toast.makeText(context, "Video imported successfully!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, error ?: "Failed to read video format.", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        onApplyWallpaper = {
                            viewModel.openWallpaperChooser { launched ->
                                if (!launched) {
                                    showTroubleshootDialog = true
                                }
                            }
                        },
                        onPreviewWallpaper = {
                            isPreviewActive = true
                        }
                    )
                } else {
                    SettingsScreen(
                        muteAudio = muteAudio,
                        onMuteAudioChanged = { viewModel.setMuteAudio(it) },
                        pauseOnTouch = pauseOnTouch,
                        onPauseOnTouchChanged = { viewModel.setPauseOnTouch(it) },
                        playbackSpeed = playbackSpeed,
                        onPlaybackSpeedChanged = { viewModel.setPlaybackSpeed(it) }
                    )
                }
            }
        }
    }
}

@Composable
fun TroubleshootingDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Help dialog icon",
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Device Support & Help")
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Some Android phones (e.g. Realme UI, OPPO ColorOS, Android Go editions) lock down or hide the live wallpaper selector from system settings to save memory.",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                
                Text(
                    text = "Standard Solution (Works on All Devices):",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Text(
                    text = "1. Tap \"Download Wallpapers App\" below to download Google's official wallpaper app.\n" +
                           "2. Launch that app -> Scroll to \"Live Wallpapers\".\n" +
                           "3. Pick \"VideoWall\" and apply/set it!",
                    style = MaterialTheme.typography.bodySmall
                )
                
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                
                Text(
                    text = "Manual Alternative:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                
                Text(
                    text = "Long-press your home screen -> Wallpapers -> Live Wallpapers -> Choose \"VideoWall\".",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    try {
                        val playStoreIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.apps.wallpaper")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(playStoreIntent)
                    } catch (e: Exception) {
                        try {
                            val playStoreWebIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.wallpaper")).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(playStoreWebIntent)
                        } catch (ex: Exception) {
                            Toast.makeText(context, "Could not open browser. Please search for Google Wallpapers on the Play Store.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            ) {
                Text("Get Google App")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
