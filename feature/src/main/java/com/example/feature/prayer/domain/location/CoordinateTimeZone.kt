package com.example.feature.prayer.domain.location

import java.time.ZoneId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal object CoordinateTimeZone {
    private const val COLUMNS = 48
    private const val ROWS = 24
    private const val CELL_BYTES = 2
    private const val ROOT_END = COLUMNS * ROWS * CELL_BYTES
    private const val LEAF_LIMIT = 3136

    private val data by lazy {
        runCatching {
            val source = checkNotNull(javaClass.getResourceAsStream("/ihsan/timezone_grid.json"))
            val json = Json.parseToJsonElement(source.bufferedReader().use { it.readText() }).jsonObject
            Grid(json.getValue("grid").jsonPrimitive.content,
                json.getValue("zones").jsonArray.map { it.jsonPrimitive.content })
        }.getOrNull()
    }

    fun resolve(latitude: Double, longitude: Double): ZoneId? {
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
        if (latitude == 90.0) return ZoneId.of("Etc/GMT")
        return data?.lookup(latitude, longitude)?.let { id -> runCatching { ZoneId.of(id) }.getOrNull() }
    }

    // The compact tz-lookup grid starts with a 48 x 24 index. Internal nodes
    // subdivide a cell into four quadrants. Tail values index the zone table.
    private class Grid(private val cells: String, private val zones: List<String>) {
        private val firstLeaf = LEAF_LIMIT - zones.size

        fun lookup(latitude: Double, longitude: Double): String? {
            var x = COLUMNS * (180 + longitude) / 360.00000000000006
            var y = ROWS * (90 - latitude) / 180.00000000000003
            var column = x.toInt()
            var row = y.toInt()
            var offset = CELL_BYTES * (row * COLUMNS + column)
            var node = -1
            while (offset >= 0 && offset < cells.lastIndex) {
                val value = 56 * (cells[offset].code - 35) + (cells[offset + 1].code - 35)
                if (value >= firstLeaf) return zones.getOrNull(value - firstLeaf)
                node += value + 1
                x = 2 * (x - column)
                y = 2 * (y - row)
                column = x.toInt()
                row = y.toInt()
                offset = ROOT_END + CELL_BYTES * (4 * node + 2 * row + column)
            }
            return null
        }
    }
}
