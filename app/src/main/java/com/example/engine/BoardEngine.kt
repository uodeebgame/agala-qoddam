package com.egyphs.agalaqoddam.engine

object BoardEngine {
    const val DEFAULT_GRID_SIZE = 6
    const val AMBULANCE_ROW = 2
    const val AMBULANCE_WIN_COL = 4

    fun occupiedCells(
        entity: VehicleEntity,
        row: Int = entity.row,
        col: Int = entity.col
    ): List<GridCell> {
        val len = entity.length.coerceAtLeast(1)
        val cells = ArrayList<GridCell>(len)
        for (i in 0 until len) {
            if (entity.axis == VehicleAxis.HORIZONTAL) {
                cells.add(GridCell(row, col + i))
            } else {
                cells.add(GridCell(row + i, col))
            }
        }
        return cells
    }

    fun isTriggerCellEmpty(entity: VehicleEntity, entities: List<VehicleEntity>): Boolean {
        val trigger = entity.unlockTriggerCell ?: return true
        for (other in entities) {
            if (other.id == entity.id) continue
            val len = other.length.coerceAtLeast(1)
            for (i in 0 until len) {
                val r = if (other.axis == VehicleAxis.VERTICAL) other.row + i else other.row
                val c = if (other.axis == VehicleAxis.HORIZONTAL) other.col + i else other.col
                if (r == trigger.row && c == trigger.col) return false
            }
        }
        return true
    }

    /**
     * Dynamic & deterministic conditional-blocker unlock rule:
     * - STATIC_BLOCKER is permanently immovable.
     * - CONDITIONAL_BLOCKER is unlocked if it has already moved from its initial anchor
     *   in the current attempt OR its unlockTriggerCell is currently empty. If the trigger cell
     *   is re-occupied before the conditional blocker moves (including via Undo), it dynamically re-locks.
     */
    fun isUnlocked(entity: VehicleEntity, entities: List<VehicleEntity>): Boolean {
        return when (entity.kind) {
            VehicleKind.STATIC_BLOCKER -> false
            VehicleKind.CONDITIONAL_BLOCKER -> entity.hasMoved || isTriggerCellEmpty(entity, entities)
            VehicleKind.EMERGENCY, VehicleKind.MOVABLE_H, VehicleKind.MOVABLE_V -> true
        }
    }

    fun buildOccupancyGrid(
        entities: List<VehicleEntity>,
        ignoreEntityId: String? = null,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): Array<BooleanArray> {
        val safeSize = gridSize.coerceAtLeast(1)
        val grid = Array(safeSize) { BooleanArray(safeSize) }
        for (e in entities) {
            if (e.id == ignoreEntityId) continue
            val len = e.length.coerceAtLeast(1)
            for (i in 0 until len) {
                val r = if (e.axis == VehicleAxis.VERTICAL) e.row + i else e.row
                val c = if (e.axis == VehicleAxis.HORIZONTAL) e.col + i else e.col
                if (r in 0 until safeSize && c in 0 until safeSize) {
                    grid[r][c] = true
                }
            }
        }
        return grid
    }

    fun hasValidBoundsAndNoOverlap(
        entities: List<VehicleEntity>,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): Boolean {
        if (gridSize <= 0 || entities.isEmpty()) return false
        var hasAmbulance = false
        val grid = Array(gridSize) { BooleanArray(gridSize) }
        for (e in entities) {
            if (e.length !in 1..gridSize) return false
            if (e.kind == VehicleKind.EMERGENCY) hasAmbulance = true
            for (cell in occupiedCells(e)) {
                if (cell.row !in 0 until gridSize || cell.col !in 0 until gridSize) return false
                if (grid[cell.row][cell.col]) return false
                grid[cell.row][cell.col] = true
            }
            val trig = e.unlockTriggerCell
            if (trig != null && (trig.row !in 0 until gridSize || trig.col !in 0 until gridSize)) {
                return false
            }
        }
        return hasAmbulance
    }

    fun legalRange(
        entityId: String,
        entities: List<VehicleEntity>,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): IntRange {
        if (gridSize <= 0) return 0..0
        val target = entities.firstOrNull { it.id == entityId } ?: return 0..0
        val len = target.length.coerceIn(1, gridSize)
        val currentCoord = (if (target.axis == VehicleAxis.HORIZONTAL) target.col else target.row)
            .coerceIn(0, (gridSize - len).coerceAtLeast(0))
        if (!isUnlocked(target, entities)) return currentCoord..currentCoord

        val fixedRow = target.row.coerceIn(0, gridSize - 1)
        val fixedCol = target.col.coerceIn(0, gridSize - 1)
        val grid = buildOccupancyGrid(entities, ignoreEntityId = entityId, gridSize = gridSize)
        var minCoord = currentCoord
        var maxCoord = currentCoord

        if (target.axis == VehicleAxis.HORIZONTAL) {
            while (minCoord > 0 && !grid[fixedRow][minCoord - 1]) {
                minCoord--
            }
            while (maxCoord + len < gridSize && !grid[fixedRow][maxCoord + len]) {
                maxCoord++
            }
        } else {
            while (minCoord > 0 && !grid[minCoord - 1][fixedCol]) {
                minCoord--
            }
            while (maxCoord + len < gridSize && !grid[maxCoord + len][fixedCol]) {
                maxCoord++
            }
        }
        return minCoord..maxCoord
    }

    /**
     * Returns the blocking entity immediately adjacent to [entityId] at [coord] in [directionSign] (-1 or +1),
     * or null if blocked only by the road curb / out-of-bounds edge.
     */
    fun adjacentBlockerAt(
        entityId: String,
        coord: Int,
        directionSign: Int,
        entities: List<VehicleEntity>,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): VehicleEntity? {
        if (directionSign == 0 || gridSize <= 0) return null
        val target = entities.firstOrNull { it.id == entityId } ?: return null
        val checkRow: Int
        val checkCol: Int
        if (target.axis == VehicleAxis.HORIZONTAL) {
            checkRow = target.row
            checkCol = if (directionSign > 0) coord + target.length else coord - 1
        } else {
            checkRow = if (directionSign > 0) coord + target.length else coord - 1
            checkCol = target.col
        }
        if (checkRow !in 0 until gridSize || checkCol !in 0 until gridSize) return null
        return entities.firstOrNull { other ->
            if (other.id == entityId) return@firstOrNull false
            val len = other.length.coerceAtLeast(1)
            for (i in 0 until len) {
                val r = if (other.axis == VehicleAxis.VERTICAL) other.row + i else other.row
                val c = if (other.axis == VehicleAxis.HORIZONTAL) other.col + i else other.col
                if (r == checkRow && c == checkCol) return@firstOrNull true
            }
            false
        }
    }

    fun applyMove(
        entities: List<VehicleEntity>,
        entityId: String,
        targetCoord: Int,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): Pair<List<VehicleEntity>, Boolean> {
        if (entities.none { it.id == entityId } || gridSize <= 0) return entities to false
        val range = legalRange(entityId, entities, gridSize)
        val clamped = targetCoord.coerceIn(range.first, range.last)
        var moved = false
        val updated = entities.map { entity ->
            if (entity.id != entityId) {
                entity
            } else {
                val newRow = if (entity.axis == VehicleAxis.VERTICAL) clamped else entity.row
                val newCol = if (entity.axis == VehicleAxis.HORIZONTAL) clamped else entity.col
                moved = newRow != entity.row || newCol != entity.col
                val movedFlag = if (entity.kind == VehicleKind.CONDITIONAL_BLOCKER) {
                    entity.hasMoved || (newRow != entity.initialRow || newCol != entity.initialCol)
                } else {
                    entity.hasMoved
                }
                entity.copy(row = newRow, col = newCol, hasMoved = movedFlag)
            }
        }
        return updated to moved
    }

    fun collisionBoundaryCell(
        entityId: String,
        coord: Int,
        directionSign: Int,
        entities: List<VehicleEntity>,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): GridCell? {
        if (directionSign == 0 || gridSize <= 0) return null
        val target = entities.firstOrNull { it.id == entityId } ?: return null
        val checkRow: Int
        val checkCol: Int
        if (target.axis == VehicleAxis.HORIZONTAL) {
            checkRow = target.row
            checkCol = if (directionSign > 0) coord + target.length else coord - 1
        } else {
            checkRow = if (directionSign > 0) coord + target.length else coord - 1
            checkCol = target.col
        }
        if (checkRow !in 0 until gridSize || checkCol !in 0 until gridSize) return null
        return GridCell(checkRow, checkCol)
    }

    fun isAmbulancePathClear(
        entities: List<VehicleEntity>,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): Boolean {
        if (gridSize <= 0) return false
        val ambulance = entities.firstOrNull { it.kind == VehicleKind.EMERGENCY } ?: return false
        val grid = buildOccupancyGrid(entities, ignoreEntityId = ambulance.id, gridSize = gridSize)
        val startCol = (ambulance.col + ambulance.length).coerceAtLeast(0)
        for (c in startCol until gridSize) {
            if (grid[ambulance.row][c]) return false
        }
        return true
    }

    fun isSolved(entities: List<VehicleEntity>): Boolean {
        val ambulance = entities.firstOrNull { it.kind == VehicleKind.EMERGENCY } ?: return false
        return ambulance.row == AMBULANCE_ROW && ambulance.col >= AMBULANCE_WIN_COL
    }

    fun hasAnyLegalMove(
        entities: List<VehicleEntity>,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): Boolean {
        if (gridSize <= 0) return false
        for (entity in entities) {
            if (!isUnlocked(entity, entities)) continue
            val current = if (entity.axis == VehicleAxis.HORIZONTAL) entity.col else entity.row
            val range = legalRange(entity.id, entities, gridSize)
            if (range.first < current || range.last > current) return true
        }
        return false
    }

    fun snapshotOf(entities: List<VehicleEntity>, moveCount: Int): BoardSnapshot {
        val pos = entities.associate { it.id to GridCell(it.row, it.col) }
        val movedConditionals = entities
            .filter { it.kind == VehicleKind.CONDITIONAL_BLOCKER && it.hasMoved }
            .map { it.id }
            .toSet()
        return BoardSnapshot(pos, movedConditionals, moveCount)
    }

    fun restoreSnapshot(
        entities: List<VehicleEntity>,
        snapshot: BoardSnapshot,
        gridSize: Int = DEFAULT_GRID_SIZE
    ): List<VehicleEntity> {
        return entities.map { e ->
            val cell = snapshot.positions[e.id] ?: GridCell(e.row, e.col)
            val len = e.length.coerceIn(1, gridSize.coerceAtLeast(1))
            val maxRow = if (e.axis == VehicleAxis.VERTICAL) (gridSize - len).coerceAtLeast(0) else (gridSize - 1).coerceAtLeast(0)
            val maxCol = if (e.axis == VehicleAxis.HORIZONTAL) (gridSize - len).coerceAtLeast(0) else (gridSize - 1).coerceAtLeast(0)
            val safeRow = cell.row.coerceIn(0, maxRow)
            val safeCol = cell.col.coerceIn(0, maxCol)
            val restoredHasMoved = if (e.kind == VehicleKind.CONDITIONAL_BLOCKER) {
                e.id in snapshot.conditionalMovedIds &&
                    (safeRow != e.initialRow || safeCol != e.initialCol)
            } else {
                e.hasMoved
            }
            e.copy(row = safeRow, col = safeCol, hasMoved = restoredHasMoved)
        }
    }

    fun boardHash(entities: List<VehicleEntity>): String {
        return entities.joinToString("|") { e ->
            val flag = if (e.kind == VehicleKind.CONDITIONAL_BLOCKER && e.hasMoved) "1" else "0"
            "${e.id}:${e.row},${e.col},$flag"
        }
    }
}
