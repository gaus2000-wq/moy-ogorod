package ru.pavel.moyogorod

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MoyOgorodApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoyOgorodApp() {
    val context = LocalContext.current
    var data by remember { mutableStateOf(OgorodStorage.load(context)) }
    var currentTab by remember { mutableIntStateOf(0) }
    var pendingVoiceCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = matches?.firstOrNull().orEmpty()
            if (text.isNotBlank()) {
                pendingVoiceCallback?.invoke(text)
            }
        }
        pendingVoiceCallback = null
    }

    val startVoice: ((String) -> Unit) -> Unit = { callback ->
        pendingVoiceCallback = callback
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Говорите...")
            }
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Голосовой ввод недоступен", Toast.LENGTH_SHORT).show()
        }
    }

    val updateData: (OgorodData) -> Unit = { newData ->
        data = newData
        OgorodStorage.save(context, newData)
    }

    val colorScheme = if (data.darkTheme) darkColorScheme() else lightColorScheme()
	MaterialTheme(colorScheme = colorScheme) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Мой огород", fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { updateData(data.copy(selectedYear = data.selectedYear - 1)) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) { Text("◀") }
                            Text("${data.selectedYear}", fontWeight = FontWeight.SemiBold)
                            OutlinedButton(
                                onClick = { updateData(data.copy(selectedYear = data.selectedYear + 1)) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) { Text("▶") }
                        }
                    },
                    actions = {
                        IconButton(onClick = { updateData(data.copy(darkTheme = !data.darkTheme)) }) {
                            Icon(
                                imageVector = if (data.darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Тема День/Ночь"
                            )
                        }
                    }
                )
            },
bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentTab == 0,
                            onClick = { currentTab = 0 },
                            icon = { Icon(Icons.Default.Eco, contentDescription = "Посадки") },
                            label = { Text("Посадки") }
                        )
                        NavigationBarItem(
                            selected = currentTab == 1,
                            onClick = { currentTab = 1 },
                            icon = { Icon(Icons.Default.GridView, contentDescription = "Участок") },
                            label = { Text("Участок") }
                        )
                        NavigationBarItem(
                            selected = currentTab == 2,
                            onClick = { currentTab = 2 },
                            icon = { Icon(Icons.Default.ShoppingBasket, contentDescription = "Сборы") },
                            label = { Text("Сборы") }
                        )
                        NavigationBarItem(
                            selected = currentTab == 3,
                            onClick = { currentTab = 3 },
                            icon = { Icon(Icons.Default.BarChart, contentDescription = "Итоги") },
                            label = { Text("Итоги") }
                        )
                    }
                    Text(
                        text = "Разработчик: просто Паша",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                when (currentTab) {
                    0 -> PlantingsTab(data = data, onUpdate = updateData, onVoiceInput = startVoice)
                    1 -> PlotTab(data = data, onUpdate = updateData)
                    2 -> HarvestTab(data = data, onUpdate = updateData, onVoiceInput = startVoice)
                    3 -> StatsAndBackupTab(data = data, onUpdate = updateData)
                }
            }
        }
    }
}
