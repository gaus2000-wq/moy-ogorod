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
package ru.pavel.moyogorod

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object OgorodStorage {
    private const val FILE_NAME = "moy_ogorod_db.json"

    fun load(context: Context): OgorodData {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) {
            val initial = createInitial2026Data()
            save(context, initial)
            return initial
        }
        return try {
            fromJson(file.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            createInitial2026Data()
        }
    }

    fun save(context: Context, data: OgorodData) {
        val file = File(context.filesDir, FILE_NAME)
        file.writeText(toJson(data), Charsets.UTF_8)
    }

    fun toJson(data: OgorodData): String {
        val root = JSONObject()
        root.put("selectedYear", data.selectedYear)
        root.put("darkTheme", data.darkTheme)

        val locArr = JSONArray()
        data.locations.forEach { loc ->
            val o = JSONObject()
            o.put("id", loc.id)
            o.put("name", loc.name)
            o.put("isGreenhouse", loc.isGreenhouse)
            o.put("cols", loc.cols)
            o.put("rows", loc.rows)
            o.put("hasCrossRow", loc.hasCrossRow)
            val cellsArr = JSONArray()
            loc.cells.forEach { c ->
                val co = JSONObject()
                co.put("row", c.row)
                co.put("col", c.col)
                if (c.plantingId != null) co.put("plantingId", c.plantingId)
                co.put("customLabel", c.customLabel)
                cellsArr.put(co)
            }
            o.put("cells", cellsArr)
            locArr.put(o)
        }
        root.put("locations", locArr)
		        val plantArr = JSONArray()
        data.plantings.forEach { p ->
            val o = JSONObject()
            o.put("id", p.id)
            o.put("year", p.year)
            o.put("culture", p.culture)
            o.put("variety", p.variety)
            if (p.locationId != null) o.put("locationId", p.locationId)
            o.put("locationNote", p.locationNote)
            o.put("finalCount", p.finalCount)
            o.put("qualitySummary", p.qualitySummary)
            val evArr = JSONArray()
            p.events.forEach { e ->
                val eo = JSONObject()
                eo.put("id", e.id)
                eo.put("type", e.type.name)
                eo.put("date", e.date)
                eo.put("count", e.count)
                eo.put("note", e.note)
                evArr.put(eo)
            }
            o.put("events", evArr)
            plantArr.put(o)
        }
        root.put("plantings", plantArr)

        val harvArr = JSONArray()
        data.harvests.forEach { h ->
            val o = JSONObject()
            o.put("id", h.id)
            o.put("year", h.year)
            o.put("plantingId", h.plantingId)
            o.put("date", h.date)
            o.put("amount", h.amount)
            o.put("unit", h.unit.name)
            o.put("cellKey", h.cellKey)
            o.put("note", h.note)
            harvArr.put(o)
        }
        root.put("harvests", harvArr)

        return root.toString(2)
    }
	    fun fromJson(raw: String): OgorodData {
        val root = JSONObject(raw)
        val selectedYear = root.optInt("selectedYear", 2026)
        val darkTheme = root.optBoolean("darkTheme", false)

        val locations = mutableListOf<PlotLocation>()
        val locArr = root.optJSONArray("locations") ?: JSONArray()
        for (i in 0 until locArr.length()) {
            val o = locArr.getJSONObject(i)
            val cells = mutableListOf<GreenhouseCell>()
            val cArr = o.optJSONArray("cells") ?: JSONArray()
            for (j in 0 until cArr.length()) {
                val co = cArr.getJSONObject(j)
                cells.add(
                    GreenhouseCell(
                        row = co.optInt("row", 0),
                        col = co.optInt("col", 0),
                        plantingId = if (co.has("plantingId")) co.getLong("plantingId") else null,
                        customLabel = co.optString("customLabel", "")
                    )
                )
            }
            locations.add(
                PlotLocation(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    isGreenhouse = o.optBoolean("isGreenhouse", false),
                    cols = o.optInt("cols", 4),
                    rows = o.optInt("rows", 10),
                    hasCrossRow = o.optBoolean("hasCrossRow", false),
                    cells = cells
                )
            )
        }

        val plantings = mutableListOf<Planting>()
        val plantArr = root.optJSONArray("plantings") ?: JSONArray()
        for (i in 0 until plantArr.length()) {
            val o = plantArr.getJSONObject(i)
            val events = mutableListOf<StageEvent>()
            val evArr = o.optJSONArray("events") ?: JSONArray()
            for (j in 0 until evArr.length()) {
                val eo = evArr.getJSONObject(j)
                val typeName = eo.optString("type", StageType.SOWING.name)
                val stageType = try {
                    StageType.valueOf(typeName)
                } catch (_: Exception) {
                    StageType.CARE
                }
                events.add(
                    StageEvent(
                        id = eo.getLong("id"),
                        type = stageType,
                        date = eo.optString("date", ""),
                        count = eo.optInt("count", 0),
                        note = eo.optString("note", "")
                    )
                )
            }
            plantings.add(
                Planting(
                    id = o.getLong("id"),
                    year = o.optInt("year", 2026),
                    culture = o.getString("culture"),
                    variety = o.optString("variety", ""),
                    locationId = if (o.has("locationId")) o.getLong("locationId") else null,
                    locationNote = o.optString("locationNote", ""),
                    finalCount = o.optInt("finalCount", 0),
                    qualitySummary = o.optString("qualitySummary", ""),
                    events = events
                )
            )
        }
		        val harvests = mutableListOf<HarvestRecord>()
        val harvArr = root.optJSONArray("harvests") ?: JSONArray()
        for (i in 0 until harvArr.length()) {
            val o = harvArr.getJSONObject(i)
            val unitName = o.optString("unit", HarvestUnit.KG.name)
            val unit = try { HarvestUnit.valueOf(unitName) } catch (_: Exception) { HarvestUnit.KG }
            harvests.add(
                HarvestRecord(
                    id = o.getLong("id"),
                    year = o.optInt("year", 2026),
                    plantingId = o.getLong("plantingId"),
                    date = o.optString("date", ""),
                    amount = o.optDouble("amount", 0.0),
                    unit = unit,
                    cellKey = o.optString("cellKey", ""),
                    note = o.optString("note", "")
                )
            )
        }
        return OgorodData(selectedYear, darkTheme, locations, plantings, harvests)
    }

    fun createInitial2026Data(): OgorodData {
        val locs = listOf(
            PlotLocation(1L, "Верхняя теплица", true, 4, 9, true, listOf(
                GreenhouseCell(0, 0, 104L, "Хвалынский (1-й плод 01.06)"),
                GreenhouseCell(-1, 0, 105L, "Сельдерей (поперечина)")
            )),
            PlotLocation(2L, "Вторая теплица", true, 4, 9, false),
            PlotLocation(3L, "Горка (грунт)", false),
            PlotLocation(4L, "Грядки 1–5 (картофель)", false),
            PlotLocation(5L, "Нижняя грядка (без картошки)", false),
            PlotLocation(6L, "Открытые грядки", false)
        )
        val plantings = listOf(
            Planting(101L, 2026, "Перец сладкий", "Партия 1", null, "Всего перцев (1+2) = 28 стаканчиков", 14, "", listOf(
                StageEvent(1001L, StageType.PREP, "16.02.2026", 0, "Подготовка семян"),
                StageEvent(1002L, StageType.SOWING, "24.02.2026", 0, "Посадили в грунт"),
                StageEvent(1003L, StageType.SPROUT, "05.03.2026", 0, "Первый всход"),
                StageEvent(1004L, StageType.PRICKING, "18.03.2026", 28, "Рассадили (всего 28 стаканчиков с партией 2)")
            )),
            Planting(102L, 2026, "Перец сладкий", "Партия 2", null, "", 14, "", listOf(
                StageEvent(1005L, StageType.PREP, "23.02.2026", 0, "Замочил 1 час в перекиси водорода"),
                StageEvent(1006L, StageType.SPROUT, "05.03.2026", 0, "Первый всход"),
                StageEvent(1007L, StageType.PRICKING, "18.03.2026", 28, "Рассадили в стаканчики")
            )),
            Planting(103L, 2026, "Перец острый", "Обычный (4 шт) и Огонёк", null, "", 0, "", listOf(
                StageEvent(1008L, StageType.PREP, "14.03.2026", 0, "12 ч в перекиси (4 обычных + Огонёк)"),
                StageEvent(1009L, StageType.SOWING, "14.03.2026", 0, "Посев в грунт"),
                StageEvent(1010L, StageType.PRICKING, "10.04.2026", 0, "Пересадил большой лоток")
            )),
            Planting(104L, 2026, "Томаты", "Сборная (в т.ч. Хвалынский)", 1L, "Верхняя теплица, 34 куста", 34, "", listOf(
                StageEvent(1011L, StageType.SOWING, "06.03.2026", 0, "Посев"),
                StageEvent(1012L, StageType.SPROUT, "11.03.2026", 0, "Взошли"),
                StageEvent(1013L, StageType.PRICKING, "18.03.2026", 36, "Рассадили: 36 стаканов (38 ростков)"),
                StageEvent(1014L, StageType.TRANSPLANT, "01.05.2026", 34, "Высадили в теплицу, всего 34 куста"),
                StageEvent(1015L, StageType.CARE, "01.06.2026", 1, "Первый плод на сорте «Хвалынский»")
            )),
            Planting(105L, 2026, "Сельдерей", "Основной", 1L, "Верхняя теплица, поперечина", 0, "", listOf(
                StageEvent(1016L, StageType.SOWING, "10.03.2026", 0, "1-й посев"),
                StageEvent(1017L, StageType.SOWING, "19.03.2026", 0, "2-й посев (на грунт)"),
                StageEvent(1018L, StageType.SPROUT, "28.03.2026", 0, "Взошёл"),
                StageEvent(1019L, StageType.TRANSPLANT, "01.05.2026", 0, "Высадили в верхнюю теплицу (поперечина)")
            )),
            Planting(106L, 2026, "Тимьян", "Из семян", 3L, "Горка (грунт)", 0, "", listOf(
                StageEvent(1020L, StageType.SOWING, "10.03.2026", 0, "Посев"),
                StageEvent(1021L, StageType.TRANSPLANT, "01.05.2026", 0, "Высадили в грунт (горка)")
            )),
            Planting(107L, 2026, "Картофель", "Грядки 1–5", 4L, "Взошло: 1—70, 2—80, 3—86, 4—42 (итого 278)", 278, "Не мелкая, но мало. Есть проволочник. 5,5 вёдер.", listOf(
                StageEvent(1022L, StageType.PREP, "06.04.2026", 0, "Занесли картошку на пророст"),
                StageEvent(1023L, StageType.SOWING, "02.05.2026", 0, "Посадили 2 и 3 грядку (сверху вниз)"),
                StageEvent(1024L, StageType.SOWING, "03.05.2026", 0, "Посадили грядки 4 и половину 5-й"),
                StageEvent(1025L, StageType.SPROUT, "14.05.2026", 278, "Первый всход; всего взошло 278 кустов"),
                StageEvent(1026L, StageType.CARE, "20.06.2026", 0, "Зацвела картошка"),
                StageEvent(1027L, StageType.CARE, "08.07.2026", 0, "8–10 июля пропололи картошку")
            )),
            Planting(108L, 2026, "Огурцы", "Партия 1 (в грунт)", 6L, "", 0, "", listOf(
                StageEvent(1028L, StageType.PREP, "28.04.2026", 0, "В воду с перекисью"),
                StageEvent(1029L, StageType.SOWING, "29.04.2026", 0, "Посадил в грунт"),
                StageEvent(1030L, StageType.SPROUT, "02.05.2026", 2, "Первые всходы 2 шт (остальные 04.05)")
            )),
            Planting(109L, 2026, "Огурцы", "Партия 2 (рассада)", 6L, "", 0, "", listOf(
                StageEvent(1031L, StageType.SOWING, "13.05.2026", 0, "Посадили на рассаду")
            )),
            Planting(110L, 2026, "Кукуруза", "Сладкая", 6L, "", 1, "", listOf(
                StageEvent(1032L, StageType.SOWING, "29.04.2026", 0, "Посадили на рассаду"),
                StageEvent(1033L, StageType.SPROUT, "04.05.2026", 1, "Первый всход — единственный"),
                StageEvent(1034L, StageType.TRANSPLANT, "14.05.2026", 1, "Высадили в грунт")
            )),
            Planting(111L, 2026, "Морковь", "На бумаге", 5L, "Нижняя грядка, где нет картошки", 0, "90% кривая, прямой единичные экземпляры.", listOf(
                StageEvent(1035L, StageType.SOWING, "03.05.2026", 0, "Посадили на бумаге в нижнюю грядку")
            ))
        )
        val harvests = listOf(
            HarvestRecord(2001L, 2026, 107L, "28.08.2026", 5.5, HarvestUnit.BUCKETS, "", "Не мелкая, но мало. Есть проволочник."),
            HarvestRecord(2002L, 2026, 109L, "15.07.2026", 10.0, HarvestUnit.PCS, "", "Первый урожай 10 шт"),
            HarvestRecord(2003L, 2026, 111L, "28.08.2026", 1.0, HarvestUnit.BUCKETS, "", "90% кривая, прямой единичные экземпляры")
        )
        return OgorodData(2026, false, locs, plantings, harvests)
    }
}
