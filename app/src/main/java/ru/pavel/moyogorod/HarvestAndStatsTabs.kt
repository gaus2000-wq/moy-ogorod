package ru.pavel.moyogorod

import androidx.compose.foundation.clickable
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun HarvestTab(
    data: OgorodData,
    onUpdate: (OgorodData) -> Unit,
    onVoiceInput: ((String) -> Unit) -> Unit
) {
    var showAddHarvest by remember { mutableStateOf(false) }
    val yearHarvests = remember(data.harvests, data.selectedYear) {
        data.harvests.filter { it.year == data.selectedYear }
    }
    val yearPlantings = remember(data.plantings, data.selectedYear) {
        data.plantings.filter { it.year == data.selectedYear }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddHarvest = true }) {
                Icon(Icons.Default.Add, contentDescription = "Добавить сбор")
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp)
        ) {
            items(yearHarvests, key = { it.id }) { h ->
                val p = data.plantings.find { it.id == h.plantingId }
                val title = if (p != null) {
                    if (p.variety.isNotBlank()) "${p.culture} — ${p.variety}" else p.culture
                } else "Неизвестная посадка"

                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${h.date} • ${h.amount} ${h.unit.title}" + if (h.cellKey.isNotBlank()) " (${h.cellKey})" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (h.note.isNotBlank()) {
                                Text(h.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        IconButton(onClick = {
                            onUpdate(data.copy(harvests = data.harvests.filterNot { it.id == h.id }))
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить")
                        }
                    }
                }
            }
        }
    }

    if (showAddHarvest && yearPlantings.isNotEmpty()) {
        AddHarvestDialog(
            year = data.selectedYear,
            plantings = yearPlantings,
            onDismiss = { showAddHarvest = false },
            onVoiceInput = onVoiceInput,
            onSave = { rec ->
                onUpdate(data.copy(harvests = listOf(rec) + data.harvests))
                showAddHarvest = false
            }
        )
    }
}
@Composable
private fun AddHarvestDialog(
    year: Int,
    plantings: List<Planting>,
    onDismiss: () -> Unit,
    onVoiceInput: ((String) -> Unit) -> Unit,
    onSave: (HarvestRecord) -> Unit
) {
    var selectedPlantingId by remember { mutableStateOf(plantings.first().id) }
    var date by remember { mutableStateOf(DateHelper.today()) }
    var amountText by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(HarvestUnit.KG) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый сбор ($year)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Культура / сорт (${plantings.size}):", style = MaterialTheme.typography.labelMedium)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 210.dp)
                ) {
                    items(plantings, key = { it.id }) { p ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPlantingId = p.id }
                        ) {
                            RadioButton(
                                selected = selectedPlantingId == p.id,
                                onClick = { selectedPlantingId = p.id }
                            )
                            Text(if (p.variety.isNotBlank()) "${p.culture} — ${p.variety}" else p.culture)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Количество") },
                        singleLine = true
                    )
                    OutlinedButton(onClick = {
                        val nextIdx = (unit.ordinal + 1) % HarvestUnit.values().size
                        unit = HarvestUnit.values()[nextIdx]
                    }) { Text(unit.title) }
                }
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Дата сбора") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Заметка (качество, место)") },
                    trailingIcon = {
                        IconButton(onClick = { onVoiceInput { note = if (note.isBlank()) it else "$note $it" } }) {
                            Icon(Icons.Default.Mic, contentDescription = "Голос")
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amountText.replace(',', '.').toDoubleOrNull()
                if (amt != null && amt > 0.0) {
                    onSave(
                        HarvestRecord(
                            id = System.currentTimeMillis(),
                            year = year,
                            plantingId = selectedPlantingId,
                            date = date.trim(),
                            amount = amt,
                            unit = unit,
                            note = note.trim()
                        )
                    )
                }
            }) { Text("Записать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun StatsAndBackupTab(
    data: OgorodData,
    onUpdate: (OgorodData) -> Unit
) {
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }
    val yearPlantings = data.plantings.filter { it.year == data.selectedYear }
    val yearHarvests = data.harvests.filter { it.year == data.selectedYear }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Сводка сезона ${data.selectedYear}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Всего посадок/партий: ${yearPlantings.size}")
                    Text("Записей сбора урожая: ${yearHarvests.size}")

                    val totalsByUnit = yearHarvests.groupBy { it.unit }.mapValues { entry ->
                        entry.value.sumOf { it.amount }
                    }
                    if (totalsByUnit.isNotEmpty()) {
                        Text("Собрано всего:", fontWeight = FontWeight.SemiBold)
                        totalsByUnit.forEach { (u, sum) ->
                            Text("• $sum ${u.title}")
                        }
                    }
                }
            }
        }
		items(yearPlantings, key = { it.id }) { p ->
            val pHarvests = yearHarvests.filter { it.plantingId == p.id }
            val sowDate = p.events.firstOrNull { it.type == StageType.SOWING }?.date
            val sproutDate = p.events.firstOrNull { it.type == StageType.SPROUT }?.date
            val firstHarvestDate = pHarvests.minByOrNull { DateHelper.parseMillis(it.date, p.year) ?: Long.MAX_VALUE }?.date

            val daysToSprout = if (sowDate != null && sproutDate != null) DateHelper.daysBetween(sowDate, sproutDate, p.year) else null
            val daysToHarvest = if (sowDate != null && firstHarvestDate != null) DateHelper.daysBetween(sowDate, firstHarvestDate, p.year) else null

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (p.variety.isNotBlank()) "${p.culture} — ${p.variety}" else p.culture,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (daysToSprout != null) Text("• От посева до всходов: $daysToSprout дн.")
                    if (daysToHarvest != null) Text("• От посева до первого сбора: $daysToHarvest дн.")
                    if (p.finalCount > 0) Text("• Растений / кустов на месте: ${p.finalCount}")

                    val grouped = pHarvests.groupBy { it.unit }.mapValues { it.value.sumOf { r -> r.amount } }
                    if (grouped.isNotEmpty()) {
                        val sumStr = grouped.entries.joinToString(", ") { "${it.value} ${it.key.title}" }
                        Text("• Урожай: $sumStr", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    if (p.qualitySummary.isNotBlank()) {
                        Text("• Резюме: ${p.qualitySummary}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Резервная копия и перенос", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val json = OgorodStorage.toJson(data)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("MoyOgorod", json))
                            Toast.makeText(context, "База скопирована в буфер обмена", Toast.LENGTH_SHORT).show()
                        }) { Text("Экспорт в буфер") }

                        OutlinedButton(onClick = { showImportDialog = true }) { Text("Импорт из текста") }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        var rawText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Вставить резервную копию (JSON)") },
            text = {
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    label = { Text("Текст резервной копии") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        val parsed = OgorodStorage.fromJson(rawText)
                        onUpdate(parsed)
                        showImportDialog = false
                        Toast.makeText(context, "Данные восстановлены", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {
                        Toast.makeText(context, "Ошибка формата текста", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Загрузить") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Отмена") }
            }
        )
    }
}
