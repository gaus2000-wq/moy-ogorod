package ru.pavel.moyogorod

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class StageType(val title: String) {
    PREP("Подготовка / пророст"),
    SOWING("Посев"),
    SPROUT("Всходы"),
    PRICKING("Рассадка / стаканы"),
    TRANSPLANT("Высадка на место"),
    CARE("Уход / цветение / 1-й плод")
}

enum class HarvestUnit(val title: String) {
    KG("кг"),
    G("г"),
    PCS("шт"),
    BUCKETS("вёдра"),
    TRAYS("лотки")
}

data class StageEvent(
    val id: Long,
    val type: StageType,
    val date: String,
    val count: Int = 0,
    val note: String = ""
)

data class Planting(
    val id: Long,
    val year: Int,
    val culture: String,
    val variety: String = "",
    val locationId: Long? = null,
    val locationNote: String = "",
    val finalCount: Int = 0,
    val qualitySummary: String = "",
    val events: List<StageEvent> = emptyList()
)

data class GreenhouseCell(
    val row: Int, // 0..rows-1, или -1 для поперечины
    val col: Int, // 0..cols-1 (до 4 столбцов)
    val plantingId: Long? = null,
    val customLabel: String = ""
)

data class PlotLocation(
    val id: Long,
    val name: String,
    val isGreenhouse: Boolean,
    val cols: Int = 4,          // Максимум 4 столбца (по 2 ряда с каждой стороны)
    val rows: Int = 10,         // Длина теплицы в посадочных местах
    val hasCrossRow: Boolean = false, // Торцевая поперечина
    val cells: List<GreenhouseCell> = emptyList()
)

data class HarvestRecord(
    val id: Long,
    val year: Int,
    val plantingId: Long,
    val date: String,
    val amount: Double,
    val unit: HarvestUnit,
    val cellKey: String = "", // Например "Ряд 1, Место 3" или "Поперечина 2"
    val note: String = ""
)

data class OgorodData(
    val selectedYear: Int = 2026,
    val darkTheme: Boolean = false,
    val locations: List<PlotLocation> = emptyList(),
    val plantings: List<Planting> = emptyList(),
    val harvests: List<HarvestRecord> = emptyList()
)

object DateHelper {
    private val fmt = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    private val shortFmt = SimpleDateFormat("dd.MM", Locale.getDefault())

    fun today(): String = fmt.format(Date())

    fun parseMillis(dateStr: String, defaultYear: Int = 2026): Long? {
        val clean = dateStr.trim()
        return try {
            if (clean.count { it == '.' } == 2) {
                fmt.parse(clean)?.time
            } else if (clean.count { it == '.' } == 1) {
                fmt.parse("$clean.$defaultYear")?.time
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun daysBetween(startStr: String, endStr: String, year: Int = 2026): Long? {
        val t1 = parseMillis(startStr, year) ?: return null
        val t2 = parseMillis(endStr, year) ?: return null
        val diff = TimeUnit.MILLISECONDS.toDays(t2 - t1)
        return if (diff >= 0) diff else null
    }
}
        )
        return OgorodData(2026, false, locs, plantings, harvests)
    }
}
