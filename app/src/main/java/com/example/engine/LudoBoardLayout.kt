package com.example.engine

import com.example.model.PlayerColor

/**
 * Canonical 15x15 International Ludo board coordinates.
 * Every square is addressed in (col, row) where col, row in 0..14.
 */
data class GridCoord(val col: Int, val row: Int) {
    val centerX: Float get() = col + 0.5f
    val centerY: Float get() = row + 0.5f
}

object LudoBoardLayout {
    const val GRID_SIZE = 15
    const val TRACK_LENGTH = 52
    const val MAX_STEPS = 56 // -1 yard, 0 start, 1..50 main track, 51..55 home lane, 56 home

    // 52 outer track squares in clockwise travel order starting at Red's start tile (1, 6).
    val MAIN_TRACK: List<GridCoord> = listOf(
        // Red arm top (0..4)
        GridCoord(1, 6), GridCoord(2, 6), GridCoord(3, 6), GridCoord(4, 6), GridCoord(5, 6),
        // Green arm left going up (5..10)
        GridCoord(6, 5), GridCoord(6, 4), GridCoord(6, 3), GridCoord(6, 2), GridCoord(6, 1), GridCoord(6, 0),
        // Top bridge (11..12)
        GridCoord(7, 0), GridCoord(8, 0),
        // Green arm right going down (13..17) — index 13 is Green start
        GridCoord(8, 1), GridCoord(8, 2), GridCoord(8, 3), GridCoord(8, 4), GridCoord(8, 5),
        // Yellow arm top going right (18..23)
        GridCoord(9, 6), GridCoord(10, 6), GridCoord(11, 6), GridCoord(12, 6), GridCoord(13, 6), GridCoord(14, 6),
        // Right bridge (24..25)
        GridCoord(14, 7), GridCoord(14, 8),
        // Yellow arm bottom going left (26..30) — index 26 is Yellow start
        GridCoord(13, 8), GridCoord(12, 8), GridCoord(11, 8), GridCoord(10, 8), GridCoord(9, 8),
        // Blue arm right going down (31..36)
        GridCoord(8, 9), GridCoord(8, 10), GridCoord(8, 11), GridCoord(8, 12), GridCoord(8, 13), GridCoord(8, 14),
        // Bottom bridge (37..38)
        GridCoord(7, 14), GridCoord(6, 14),
        // Blue arm left going up (39..43) — index 39 is Blue start
        GridCoord(6, 13), GridCoord(6, 12), GridCoord(6, 11), GridCoord(6, 10), GridCoord(6, 9),
        // Red arm bottom going left (44..49)
        GridCoord(5, 8), GridCoord(4, 8), GridCoord(3, 8), GridCoord(2, 8), GridCoord(1, 8), GridCoord(0, 8),
        // Left bridge (50..51)
        GridCoord(0, 7), GridCoord(0, 6)
    )

    // 5-cell colored home lanes for steps 51..55.
    val HOME_LANES: Map<PlayerColor, List<GridCoord>> = mapOf(
        PlayerColor.RED to listOf(
            GridCoord(1, 7), GridCoord(2, 7), GridCoord(3, 7), GridCoord(4, 7), GridCoord(5, 7)
        ),
        PlayerColor.GREEN to listOf(
            GridCoord(7, 1), GridCoord(7, 2), GridCoord(7, 3), GridCoord(7, 4), GridCoord(7, 5)
        ),
        PlayerColor.YELLOW to listOf(
            GridCoord(13, 7), GridCoord(12, 7), GridCoord(11, 7), GridCoord(10, 7), GridCoord(9, 7)
        ),
        PlayerColor.BLUE to listOf(
            GridCoord(7, 13), GridCoord(7, 12), GridCoord(7, 11), GridCoord(7, 10), GridCoord(7, 9)
        )
    )

    // 4 yard spots expressed in fractional grid coordinates centered inside each 6x6 corner yard.
    val YARD_SLOTS: Map<PlayerColor, List<Pair<Float, Float>>> = mapOf(
        PlayerColor.RED to listOf(
            Pair(2.0f, 2.0f), Pair(4.0f, 2.0f), Pair(2.0f, 4.0f), Pair(4.0f, 4.0f)
        ),
        PlayerColor.GREEN to listOf(
            Pair(11.0f, 2.0f), Pair(13.0f, 2.0f), Pair(11.0f, 4.0f), Pair(13.0f, 4.0f)
        ),
        PlayerColor.YELLOW to listOf(
            Pair(11.0f, 11.0f), Pair(13.0f, 11.0f), Pair(11.0f, 13.0f), Pair(13.0f, 13.0f)
        ),
        PlayerColor.BLUE to listOf(
            Pair(2.0f, 11.0f), Pair(4.0f, 11.0f), Pair(2.0f, 13.0f), Pair(4.0f, 13.0f)
        )
    )

    // Home triangle resting offsets inside the 3x3 center (6..8, 6..8).
    val HOME_SLOTS: Map<PlayerColor, List<Pair<Float, Float>>> = mapOf(
        PlayerColor.RED to listOf(
            Pair(6.55f, 7.15f), Pair(6.55f, 7.85f), Pair(6.95f, 7.50f), Pair(6.32f, 7.50f)
        ),
        PlayerColor.GREEN to listOf(
            Pair(7.15f, 6.55f), Pair(7.85f, 6.55f), Pair(7.50f, 6.95f), Pair(7.50f, 6.32f)
        ),
        PlayerColor.YELLOW to listOf(
            Pair(8.45f, 7.15f), Pair(8.45f, 7.85f), Pair(8.05f, 7.50f), Pair(8.68f, 7.50f)
        ),
        PlayerColor.BLUE to listOf(
            Pair(7.15f, 8.45f), Pair(7.85f, 8.45f), Pair(7.50f, 8.05f), Pair(7.50f, 8.68f)
        )
    )

    val START_INDICES: Set<Int> = setOf(0, 13, 26, 39)
    val STAR_INDICES: Set<Int> = setOf(8, 21, 34, 47)
    val SAFE_INDICES: Set<Int> = START_INDICES + STAR_INDICES

    fun toGlobalTrackIndex(color: PlayerColor, steps: Int): Int? {
        if (steps !in 0..50) return null
        return (color.startIndex + steps) % TRACK_LENGTH
    }

    fun isSafeGlobalIndex(globalIndex: Int): Boolean = globalIndex in SAFE_INDICES

    fun isStarGlobalIndex(globalIndex: Int): Boolean = globalIndex in STAR_INDICES

    fun isStartGlobalIndex(globalIndex: Int): Boolean = globalIndex in START_INDICES

    /**
     * Returns board coordinate in normalized grid units (0f..15f).
     */
    fun tokenGridPosition(color: PlayerColor, tokenId: Int, steps: Int): Pair<Float, Float> {
        return when {
            steps < 0 -> YARD_SLOTS[color]!![tokenId.coerceIn(0, 3)]
            steps in 0..50 -> {
                val coord = MAIN_TRACK[toGlobalTrackIndex(color, steps)!!]
                Pair(coord.centerX, coord.centerY)
            }
            steps in 51..55 -> {
                val coord = HOME_LANES[color]!![steps - 51]
                Pair(coord.centerX, coord.centerY)
            }
            else -> HOME_SLOTS[color]!![tokenId.coerceIn(0, 3)]
        }
    }

    /**
     * Returns a stack grouping key so tokens on the exact same square fan out cleanly.
     */
    fun stackKey(color: PlayerColor, steps: Int): String? {
        return when {
            steps in 0..50 -> "T_${toGlobalTrackIndex(color, steps)}"
            steps in 51..55 -> "H_${color.name}_$steps"
            else -> null
        }
    }
}
