package ru.pavel.moyogorod

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun PlotTab(
    data: OgorodData,
    onUpdate: (OgorodData) -> Unit
) {
    var showAddLoc by remember { mutableStateOf(false) }
    var editingCell by remember { mutableStateOf<Pair<PlotLocation, GreenhouseCell>?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddLoc = true }) {
                Icon(Icons.Default.Add, contentDescription = "Добавить теплицу или грядку")
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp)
        ) {
            items(data.locations, key = { it.id }) { loc ->
                LocationCard(
                    location = loc,
                    data = data,
                    onCellClick = { cell -> editingCell = loc to cell },
                    onDelete = {
                        onUpdate(data.copy(locations = data.locations.filterNot { it.id == loc.id }))
                    }
                )
            }
        }
    }

    if (showAddLoc) {
        AddLocationDialog(
            onDismiss = { showAddLoc = false },
            onSave = { newLoc ->
                onUpdate(data.copy(locations = data.locations + newLoc))
                showAddLoc = false
            }
        )
    }

    editingCell?.let { (loc, cell) ->
        EditCellDialog(
            location = loc,
            cell = cell,
            plantings = data.plantings.filter { it.year == data.selectedYear },
            onDismiss = { editingCell = null },
            onSaveCell = { updatedCell ->
                val newCells = loc.cells.filterNot { it.row == cell.row && it.col == cell.col } + updatedCell
                val newLocs = data.locations.map { if (it.id == loc.id) it.copy(cells = newCells) else it }
                onUpdate(data.copy(locations = newLocs))
                editingCell = null
            },
            onQuickHarvest = { plantingId, amount, unit, cellKey, note ->
                val rec = HarvestRecord(
                    id = System.currentTimeMillis(),
                    year = data.selectedYear,
                    plantingId = plantingId,
                    date = DateHelper.today(),
                    amount = amount,
                    unit = unit,
                    cellKey = cellKey,
                    note = note
                )
                onUpdate(data.copy(harvests = listOf(rec) + data.harvests))
                editingCell = null
            }
        )
    }
}
@Composable
private fun LocationCard(
    location: PlotLocation,
    data: OgorodData,
    onCellClick: (GreenhouseCell) -> Unit,
    onDelete: () -> Unit
) {
    val yearPlantings = data.plantings.filter { it.year == data.selectedYear && it.locationId == location.id }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(location.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val sub = if (location.isGreenhouse) {
                        "Теплица: ${location.cols} ст. × ${location.rows} мест" + if (location.hasCrossRow) " + поперечина" else ""
                    } else "Открытый грунт / грядки"
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить место")
                }
            }

            if (yearPlantings.isNotEmpty()) {
                yearPlantings.forEach { p ->
                    val cnt = if (p.finalCount > 0) " (${p.finalCount} шт)" else ""
                    Text("• ${p.culture} ${p.variety}$cnt", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (location.isGreenhouse) {
                Text("Схема посадки (тап по месту — сорт или сбор):", style = MaterialTheme.typography.labelSmall)
                for (r in 0 until location.rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (c in 0 until location.cols) {
                            if (location.cols == 4 && c == 2) {
                                Spacer(modifier = Modifier.width(10.dp)) // Центральный проход
                            }
                            val cell = location.cells.find { it.row == r && it.col == c } ?: GreenhouseCell(r, c)
                            val pName = data.plantings.find { it.id == cell.plantingId }?.culture
                            val label = cell.customLabel.ifBlank { pName ?: "${c + 1}-${r + 1}" }
                            val isFilled = cell.plantingId != null || cell.customLabel.isNotBlank()

                            Surface(
                                modifier = Modifier.weight(1f).height(42.dp).clickable { onCellClick(cell) },
                                shape = MaterialTheme.shapes.small,
                                color = if (isFilled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(2.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (location.hasCrossRow) {
                    Text("Торцевая поперечина:", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until location.cols) {
                            val cell = location.cells.find { it.row == -1 && it.col == c } ?: GreenhouseCell(-1, c)
                            val pName = data.plantings.find { it.id == cell.plantingId }?.culture
                            val label = cell.customLabel.ifBlank { pName ?: "Поп-${c + 1}" }
                            val isFilled = cell.plantingId != null || cell.customLabel.isNotBlank()

                            Surface(
                                modifier = Modifier.weight(1f).height(40.dp).clickable { onCellClick(cell) },
                                shape = MaterialTheme.shapes.small,
                                color = if (isFilled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(2.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun AddLocationDialog(
    onDismiss: () -> Unit,
    onSave: (PlotLocation) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var isGh by remember { mutableStateOf(true) }
    var colsText by remember { mutableStateOf("4") }
    var rowsText by remember { mutableStateOf("9") }
    var hasCross by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новое место на участке") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название (Теплица 3, Грядка 6...)") },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isGh, onCheckedChange = { isGh = it })
                    Text("Это теплица (со схемой посадки)")
                }
                if (isGh) {
                    OutlinedTextField(
                        value = colsText,
                        onValueChange = { colsText = it },
                        label = { Text("Столбцов (максимум 4)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = rowsText,
                        onValueChange = { rowsText = it },
                        label = { Text("Мест в длину (кустов в ряду)") },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = hasCross, onCheckedChange = { hasCross = it })
                        Text("Есть торцевая поперечина")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    val cols = (colsText.trim().toIntOrNull() ?: 4).coerceIn(1, 4)
                    val rows = (rowsText.trim().toIntOrNull() ?: 9).coerceIn(1, 30)
                    onSave(
                        PlotLocation(
                            id = System.currentTimeMillis(),
                            name = name.trim(),
                            isGreenhouse = isGh,
                            cols = cols,
                            rows = rows,
                            hasCrossRow = isGh && hasCross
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
private fun EditCellDialog(
    location: PlotLocation,
    cell: GreenhouseCell,
    plantings: List<Planting>,
    onDismiss: () -> Unit,
    onSaveCell: (GreenhouseCell) -> Unit,
    onQuickHarvest: (Long, Double, HarvestUnit, String, String) -> Unit
) {
    val cellTitle = if (cell.row == -1) "Поперечина, место ${cell.col + 1}" else "Ряд ${cell.col + 1}, место ${cell.row + 1}"
    var selectedPlantingId by remember { mutableStateOf(cell.plantingId) }
    var customLabel by remember { mutableStateOf(cell.customLabel) }
    var harvestAmount by remember { mutableStateOf("") }
    var harvestUnit by remember { mutableStateOf(HarvestUnit.KG) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${location.name}: $cellTitle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text("Подпись сорта (Хвалынский...)") },
                    singleLine = true
                )
                Text("Привязать к посадке:", style = MaterialTheme.typography.labelMedium)
                plantings.take(6).forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedPlantingId == p.id,
                            onClick = { selectedPlantingId = p.id }
                        )
                        Text("${p.culture} ${p.variety}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                HorizontalDivider()
                Text("Быстрый сбор с этого места:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = harvestAmount,
                        onValueChange = { harvestAmount = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Кол-во") },
                        singleLine = true
                    )
                    TextButton(onClick = {
                        val nextIdx = (harvestUnit.ordinal + 1) % HarvestUnit.values().size
                        harvestUnit = HarvestUnit.values()[nextIdx]
                    }) { Text(harvestUnit.title) }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val amt = harvestAmount.replace(',', '.').toDoubleOrNull()
                if (amt != null && amt > 0.0 && selectedPlantingId != null) {
                    TextButton(onClick = {
                        onQuickHarvest(selectedPlantingId!!, amt, harvestUnit, cellTitle, customLabel)
                    }) { Text("+ Сбор") }
                }
                TextButton(onClick = {
                    onSaveCell(cell.copy(plantingId = selectedPlantingId, customLabel = customLabel.trim()))
                }) { Text("Сохранить место") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
