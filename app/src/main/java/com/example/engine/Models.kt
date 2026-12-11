package com.egyphs.agalaqoddam.engine

data class GridCell(val row: Int, val col: Int)

enum class VehicleAxis {
    HORIZONTAL, // SW <-> NE lane (col changes, row fixed)
    VERTICAL    // NW <-> SE cross-street (row changes, col fixed)
}

enum class VehicleKind {
    EMERGENCY,
    MOVABLE_H,
    MOVABLE_V,
    STATIC_BLOCKER,
    CONDITIONAL_BLOCKER
}

data class VehicleEntity(
    val id: String,
    val kind: VehicleKind,
    val axis: VehicleAxis,
    val length: Int,
    val row: Int,
    val col: Int,
    val initialRow: Int = row,
    val initialCol: Int = col,
    val unlockTriggerCell: GridCell? = null,
    val hasMoved: Boolean = false,
    val spriteKey: String
)

data class BoardSnapshot(
    val positions: Map<String, GridCell>,
    val conditionalMovedIds: Set<String>,
    val moveCount: Int
)

data class OptimalMove(
    val entityId: String,
    val targetRow: Int,
    val targetCol: Int
)

data class DistrictInfo(
    val index: Int,
    val id: String,
    val nameAr: String,
    val subtitleAr: String,
    val bgKey: String,
    val accentHex: Long,
    val landmarkAr: String = ""
)

data class LaneLevel(
    val levelNumber: Int,
    val districtIndex: Int,
    val titleAr: String,
    val gridSize: Int = 6,
    val exitGate: GridCell = GridCell(2, 5),
    val entities: List<VehicleEntity>,
    val parMoves: Int,
    val solutionMoves: List<OptimalMove>,
    val winJokeAr: String,
    val isTutorialSlide: Boolean = false,
    val isTutorialConditional: Boolean = false
)
