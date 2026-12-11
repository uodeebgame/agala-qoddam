package com.egyphs.agalaqoddam.engine

import java.util.ArrayDeque

object BfsSolver {

    private data class PackedMeta(
        val id: String,
        val kind: VehicleKind,
        val isHorizontal: Boolean,
        val length: Int,
        val fixedCoord: Int,
        val initialCoord: Int,
        val triggerRow: Int,
        val triggerCol: Int
    )

    private class CompactNode(
        val coords: IntArray,
        val movedMask: Int,
        val parentIndex: Int,
        val movedEntityIdx: Int,
        val targetCoord: Int
    )

    fun solve(
        initialEntities: List<VehicleEntity>,
        gridSize: Int = BoardEngine.DEFAULT_GRID_SIZE,
        maxStates: Int = 25_000
    ): List<OptimalMove>? {
        if (!BoardEngine.hasValidBoundsAndNoOverlap(initialEntities, gridSize)) return null
        if (BoardEngine.isSolved(initialEntities)) return emptyList()

        val n = initialEntities.size
        val ambIndex = initialEntities.indexOfFirst { it.kind == VehicleKind.EMERGENCY }
        if (ambIndex < 0) return null

        val metas = Array(n) { idx ->
            val e = initialEntities[idx]
            val isH = e.axis == VehicleAxis.HORIZONTAL
            PackedMeta(
                id = e.id,
                kind = e.kind,
                isHorizontal = isH,
                length = e.length,
                fixedCoord = if (isH) e.row else e.col,
                initialCoord = if (isH) e.initialCol else e.initialRow,
                triggerRow = e.unlockTriggerCell?.row ?: -1,
                triggerCol = e.unlockTriggerCell?.col ?: -1
            )
        }

        val initCoords = IntArray(n) { idx ->
            val e = initialEntities[idx]
            if (e.axis == VehicleAxis.HORIZONTAL) e.col else e.row
        }
        var initMovedMask = 0
        for (i in 0 until n) {
            if (metas[i].kind == VehicleKind.CONDITIONAL_BLOCKER && initialEntities[i].hasMoved) {
                initMovedMask = initMovedMask or (1 shl i)
            }
        }

        val canPackLong = n <= 16 && gridSize <= 8
        val visitedLong = if (canPackLong) HashSet<Long>(2048) else null
        val visitedStr = if (!canPackLong) HashSet<String>(2048) else null

        val nodes = ArrayList<CompactNode>(1024)
        val queue = ArrayDeque<Int>(1024)
        val occ = IntArray(gridSize * gridSize)

        nodes.add(CompactNode(initCoords, initMovedMask, -1, -1, -1))
        queue.add(0)
        if (visitedLong != null) {
            visitedLong.add(packKey(initCoords, initMovedMask))
        } else {
            visitedStr!!.add(stringKey(initCoords, initMovedMask))
        }

        while (queue.isNotEmpty() && nodes.size < maxStates) {
            val currentIdx = queue.poll() ?: break
            val current = nodes[currentIdx]
            val coords = current.coords
            val movedMask = current.movedMask

            // Fill reusable occupancy board
            occ.fill(-1)
            for (i in 0 until n) {
                val m = metas[i]
                val coord = coords[i]
                if (m.isHorizontal) {
                    val rowOff = m.fixedCoord * gridSize
                    for (k in 0 until m.length) {
                        occ[rowOff + coord + k] = i
                    }
                } else {
                    for (k in 0 until m.length) {
                        occ[(coord + k) * gridSize + m.fixedCoord] = i
                    }
                }
            }

            for (i in 0 until n) {
                val m = metas[i]
                when (m.kind) {
                    VehicleKind.STATIC_BLOCKER -> continue
                    VehicleKind.CONDITIONAL_BLOCKER -> {
                        val alreadyMoved = (movedMask and (1 shl i)) != 0
                        if (!alreadyMoved && m.triggerRow >= 0 && m.triggerCol >= 0) {
                            val occupant = occ[m.triggerRow * gridSize + m.triggerCol]
                            if (occupant != -1 && occupant != i) continue
                        }
                    }
                    VehicleKind.EMERGENCY, VehicleKind.MOVABLE_H, VehicleKind.MOVABLE_V -> Unit
                }

                val currentCoord = coords[i]
                var minCoord = currentCoord
                var maxCoord = currentCoord
                if (m.isHorizontal) {
                    val rowOff = m.fixedCoord * gridSize
                    while (minCoord > 0 && occ[rowOff + minCoord - 1] == -1) minCoord--
                    while (maxCoord + m.length < gridSize && occ[rowOff + maxCoord + m.length] == -1) maxCoord++
                } else {
                    while (minCoord > 0 && occ[(minCoord - 1) * gridSize + m.fixedCoord] == -1) minCoord--
                    while (maxCoord + m.length < gridSize && occ[(maxCoord + m.length) * gridSize + m.fixedCoord] == -1) maxCoord++
                }

                for (targetCoord in minCoord..maxCoord) {
                    if (targetCoord == currentCoord) continue

                    val nextCoords = coords.copyOf()
                    nextCoords[i] = targetCoord
                    val nextMovedMask = if (m.kind == VehicleKind.CONDITIONAL_BLOCKER && targetCoord != m.initialCoord) {
                        movedMask or (1 shl i)
                    } else {
                        movedMask
                    }

                    val isNew = if (visitedLong != null) {
                        visitedLong.add(packKey(nextCoords, nextMovedMask))
                    } else {
                        visitedStr!!.add(stringKey(nextCoords, nextMovedMask))
                    }
                    if (!isNew) continue

                    val nextIdx = nodes.size
                    nodes.add(CompactNode(nextCoords, nextMovedMask, currentIdx, i, targetCoord))

                    if (i == ambIndex && m.fixedCoord == BoardEngine.AMBULANCE_ROW && targetCoord >= BoardEngine.AMBULANCE_WIN_COL) {
                        return reconstructPath(nodes, metas, nextIdx)
                    }
                    queue.add(nextIdx)
                }
            }
        }
        return null
    }

    fun nextOptimalMove(
        entities: List<VehicleEntity>,
        gridSize: Int = BoardEngine.DEFAULT_GRID_SIZE
    ): OptimalMove? {
        return solve(entities, gridSize, maxStates = 18_000)?.firstOrNull()
    }

    private fun packKey(coords: IntArray, movedMask: Int): Long {
        var key = (movedMask.toLong() and 0xFFFFL) shl 48
        for (i in coords.indices) {
            key = key or ((coords[i].toLong() and 0x7L) shl (i * 3))
        }
        return key
    }

    private fun stringKey(coords: IntArray, movedMask: Int): String {
        val sb = StringBuilder(coords.size * 2 + 6)
        for (c in coords) sb.append(c).append(',')
        sb.append(movedMask)
        return sb.toString()
    }

    private fun reconstructPath(
        nodes: List<CompactNode>,
        metas: Array<PackedMeta>,
        endIdx: Int
    ): List<OptimalMove> {
        val path = ArrayList<OptimalMove>()
        var cursor = endIdx
        while (cursor > 0) {
            val node = nodes[cursor]
            val idx = node.movedEntityIdx
            if (idx in metas.indices) {
                val m = metas[idx]
                val targetRow = if (m.isHorizontal) m.fixedCoord else node.targetCoord
                val targetCol = if (m.isHorizontal) node.targetCoord else m.fixedCoord
                path.add(OptimalMove(m.id, targetRow, targetCol))
            }
            cursor = node.parentIndex
        }
        path.reverse()
        return path
    }
}
