package ru.pavel.moyogorod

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PlantingsTab(
    data: OgorodData,
    onUpdate: (OgorodData) -> Unit,
    onVoiceInput: ((String) -> Unit) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddPlanting by remember { mutableStateOf(false) }
    var addEventForPlanting by remember { mutableStateOf<Planting?>(null) }
    var editQualityForPlanting by remember { mutableStateOf<Planting?>(null) }

    val yearPlantings = remember(data.plantings, data.selectedYear, searchQuery) {
        data.plantings.filter { p ->
            p.year == data.selectedYear && (
                searchQuery.isBlank() ||
                p.culture.contains(searchQuery, ignoreCase = true) ||
                p.variety.contains(searchQuery, ignoreCase = true) ||
                p.locationNote.contains(searchQuery, ignoreCase = true)
            )
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddPlanting = true }) {
                Icon(Icons.Default.Add, contentDescription = "Новая посадка")
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Поиск культуры или сорта") },
                    trailingIcon = {
                        IconButton(onClick = { onVoiceInput { searchQuery = it } }) {
                            Icon(Icons.Default.Mic, contentDescription = "Голос")
                        }
                    }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(yearPlantings, key = { it.id }) { p ->
                    val locName = data.locations.find { it.id == p.locationId }?.name
                    PlantingCard(
                        planting = p,
                        locationName = locName,
                        onAddEvent = { addEventForPlanting = p },
                        onEditQuality = { editQualityForPlanting = p },
                        onDelete = {
                            onUpdate(data.copy(plantings = data.plantings.filterNot { it.id == p.id }))
                        }
                    )
                }
            }
        }
    }
	if (showAddPlanting) {
        AddPlantingDialog(
            year = data.selectedYear,
            locations = data.locations,
            onDismiss = { showAddPlanting = false },
            onSave = { newP ->
                onUpdate(data.copy(plantings = listOf(newP) + data.plantings))
                showAddPlanting = false
            }
        )
    }

    addEventForPlanting?.let { target ->
        AddStageEventDialog(
            onDismiss = { addEventForPlanting = null },
            onVoiceInput = onVoiceInput,
            onSave = { ev ->
                val updated = data.plantings.map {
                    if (it.id == target.id) {
                        val newFinal = if (ev.type == StageType.TRANSPLANT && ev.count > 0) ev.count else it.finalCount
                        it.copy(events = it.events + ev, finalCount = newFinal)
                    } else it
                }
                onUpdate(data.copy(plantings = updated))
                addEventForPlanting = null
            }
        )
    }

    editQualityForPlanting?.let { target ->
        var text by remember { mutableStateOf(target.qualitySummary) }
        AlertDialog(
            onDismissRequest = { editQualityForPlanting = null },
            title = { Text("Итог / качество: ${target.culture}") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Заметка по урожаю и качеству") },
                    trailingIcon = {
                        IconButton(onClick = { onVoiceInput { text = if (text.isBlank()) it else "$text $it" } }) {
                            Icon(Icons.Default.Mic, contentDescription = "Голос")
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val updated = data.plantings.map {
                        if (it.id == target.id) it.copy(qualitySummary = text.trim()) else it
                    }
                    onUpdate(data.copy(plantings = updated))
                    editQualityForPlanting = null
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { editQualityForPlanting = null }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun PlantingCard(
    planting: Planting,
    locationName: String?,
    onAddEvent: () -> Unit,
    onEditQuality: () -> Unit,
    onDelete: () -> Unit
) {
    val sowDate = planting.events.firstOrNull { it.type == StageType.SOWING }?.date
    val sproutDate = planting.events.firstOrNull { it.type == StageType.SPROUT }?.date
    val sproutDays = if (sowDate != null && sproutDate != null) {
        DateHelper.daysBetween(sowDate, sproutDate, planting.year)
    } else null

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (planting.variety.isNotBlank()) "${planting.culture} — ${planting.variety}" else planting.culture,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!locationName.isNullOrBlank() || planting.locationNote.isNotBlank()) {
                        Text(
                            text = listOfNotNull(locationName, planting.locationNote.takeIf { it.isNotBlank() }).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить")
                }
            }

            if (planting.finalCount > 0 || sproutDays != null) {
                val badges = buildList {
                    if (planting.finalCount > 0) add("Кустов/шт: ${planting.finalCount}")
                    if (sproutDays != null) add("Всходы за $sproutDays дн.")
                }.joinToString("  |  ")
                Text(badges, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }

            planting.events.forEach { ev ->
                val cnt = if (ev.count > 0) " (${ev.count})" else ""
                val nt = if (ev.note.isNotBlank()) ": ${ev.note}" else ""
                Text(
                    text = "• ${ev.date} — ${ev.type.title}$cnt$nt",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (planting.qualitySummary.isNotBlank()) {
                Text(
                    text = "Итог: ${planting.qualitySummary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAddEvent) { Text("+ Этап") }
                OutlinedButton(onClick = onEditQuality) { Text("Качество / итог") }
            }
        }
    }
}
@Composable
private fun AddPlantingDialog(
    year: Int,
    locations: List<PlotLocation>,
    onDismiss: () -> Unit,
    onSave: (Planting) -> Unit
) {
    var culture by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("") }
    var countText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedLocId by remember { mutableStateOf<Long?>(locations.firstOrNull()?.id) }
    var sowDate by remember { mutableStateOf(DateHelper.today()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая посадка ($year)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = culture,
                    onValueChange = { culture = it },
                    label = { Text("Культура (Томаты, Перцы...)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = variety,
                    onValueChange = { variety = it },
                    label = { Text("Сорт или партия") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it },
                    label = { Text("Количество кустов / шт") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = sowDate,
                    onValueChange = { sowDate = it },
                    label = { Text("Дата посева / посадки") },
                    singleLine = true
                )
                if (locations.isNotEmpty()) {
                    Text("Место:", style = MaterialTheme.typography.labelMedium)
                    locations.forEach { loc ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedLocId == loc.id,
                                onClick = { selectedLocId = loc.id }
                            )
                            Text(loc.name, modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Заметка (грядка, подготовка)") }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (culture.isNotBlank()) {
                    val nowId = System.currentTimeMillis()
                    val cnt = countText.trim().toIntOrNull() ?: 0
                    val firstEv = StageEvent(nowId + 1, StageType.SOWING, sowDate.trim(), cnt, note.trim())
                    onSave(
                        Planting(
                            id = nowId,
                            year = year,
                            culture = culture.trim(),
                            variety = variety.trim(),
                            locationId = selectedLocId,
                            locationNote = note.trim(),
                            finalCount = cnt,
                            events = listOf(firstEv)
                        )
                    )
                }
            }) { Text("Создать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun AddStageEventDialog(
    onDismiss: () -> Unit,
    onVoiceInput: ((String) -> Unit) -> Unit,
    onSave: (StageEvent) -> Unit
) {
    var selectedType by remember { mutableStateOf(StageType.SPROUT) }
    var date by remember { mutableStateOf(DateHelper.today()) }
    var countText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый этап") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StageType.values().forEach { st ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedType == st,
                            onClick = { selectedType = st }
                        )
                        Text(st.title, modifier = Modifier.padding(start = 4.dp))
                    }
                }
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Дата (ДД.ММ.ГГГГ)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it },
                    label = { Text("Количество (стаканов / кустов)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Подробности (сорт, перекись...)") },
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
                onSave(
                    StageEvent(
                        id = System.currentTimeMillis(),
                        type = selectedType,
                        date = date.trim(),
                        count = countText.trim().toIntOrNull() ?: 0,
                        note = note.trim()
                    )
                )
            }) { Text("Добавить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
