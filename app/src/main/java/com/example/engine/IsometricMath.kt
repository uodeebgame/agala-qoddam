package com.egyphs.agalaqoddam.engine

data class IsoConfig(
    val originX: Float,
    val originY: Float,
    val tileWidth: Float,
    val tileHeight: Float
)

data class ScreenPoint(val x: Float, val y: Float)

object IsometricMath {

    /**
     * Maps fractional grid coordinates (row, col) to screen coordinates.
     * (0, 0) is the top vertex of the 6x6 isometric diamond.
     * +col moves Bottom-Left (SW) toward the Hospital Exit Gate.
     * +row moves Bottom-Right (SE) along the cross-street.
     */
    fun gridToScreen(row: Float, col: Float, cfg: IsoConfig): ScreenPoint {
        val x = cfg.originX + (row - col) * (cfg.tileWidth / 2f)
        val y = cfg.originY + (row + col) * (cfg.tileHeight / 2f)
        return ScreenPoint(x, y)
    }

    /**
     * Center point of an entity footprint spanning [length] cells along its axis.
     */
    fun entityCenterToScreen(
        row: Float,
        col: Float,
        axis: VehicleAxis,
        length: Int,
        cfg: IsoConfig
    ): ScreenPoint {
        val centerRow = if (axis == VehicleAxis.VERTICAL) row + length / 2f else row + 0.5f
        val centerCol = if (axis == VehicleAxis.HORIZONTAL) col + length / 2f else col + 0.5f
        return gridToScreen(centerRow, centerCol, cfg)
    }

    /**
     * Projects a screen-space pointer drag delta (dx, dy) onto the vehicle's 1D isometric axis,
     * returning fractional grid cell offset along +col (HORIZONTAL) or +row (VERTICAL).
     */
    fun projectDragToAxis(
        dx: Float,
        dy: Float,
        axis: VehicleAxis,
        cfg: IsoConfig
    ): Float {
        val ux: Float
        val uy: Float
        if (axis == VehicleAxis.HORIZONTAL) {
            ux = -cfg.tileWidth / 2f
            uy = cfg.tileHeight / 2f
        } else {
            ux = cfg.tileWidth / 2f
            uy = cfg.tileHeight / 2f
        }
        val lenSq = ux * ux + uy * uy
        if (lenSq <= 0.0001f) return 0f
        return (dx * ux + dy * uy) / lenSq
    }
}
