package com.momken.freeform

data class InkPoint(val x: Float, val y: Float)

enum class ConnectorStyle { LINE, ARROW }

data class ConnectorElement(
    override val id: String,
    val start: InkPoint,
    val end: InkPoint,
    val style: ConnectorStyle = ConnectorStyle.LINE,
    val argb: Long = 0xFF3478F6,
    val strokeWidth: Float = 4f
) : CanvasElement {
    override val x: Float get() = start.x
    override val y: Float get() = start.y
    override fun movedBy(dx: Float, dy: Float) = copy(
        start = InkPoint(start.x + dx, start.y + dy),
        end = InkPoint(end.x + dx, end.y + dy)
    )
}

sealed interface CanvasElement {
    val id: String
    val x: Float
    val y: Float
    fun movedBy(dx: Float, dy: Float): CanvasElement
}

data class InkStrokeElement(
    override val id: String,
    val points: List<InkPoint>,
    val argb: Long = 0xFF202124,
    val strokeWidth: Float = 5f,
    override val x: Float = points.firstOrNull()?.x ?: 0f,
    override val y: Float = points.firstOrNull()?.y ?: 0f
) : CanvasElement {
    override fun movedBy(dx: Float, dy: Float) = copy(points = points.map { InkPoint(it.x + dx, it.y + dy) }, x = x + dx, y = y + dy)
}

data class StickyNoteElement(
    override val id: String,
    val text: String,
    override val x: Float,
    override val y: Float,
    val argb: Long
) : CanvasElement {
    override fun movedBy(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
}

data class TextBlockElement(
    override val id: String,
    val text: String,
    override val x: Float,
    override val y: Float
) : CanvasElement {
    override fun movedBy(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
}

data class RectangleElement(
    override val id: String,
    override val x: Float,
    override val y: Float,
    val width: Float = 180f,
    val height: Float = 110f,
    val argb: Long = 0xFFBFD8FF,
    val rotationDegrees: Float = 0f
) : CanvasElement {
    override fun movedBy(dx: Float, dy: Float) = copy(x = x + dx, y = y + dy)
}

enum class ElementAlignment { LEFT, CENTER_HORIZONTAL, RIGHT, TOP, CENTER_VERTICAL, BOTTOM }

data class BoardSnapshot(val elements: List<CanvasElement>) {
    fun addConnector(connector: ConnectorElement) = copy(elements = elements + connector)

    fun eraseInkAt(point: InkPoint, radius: Float): BoardSnapshot {
        fun distanceToSegmentSquared(px: Float, py: Float, start: InkPoint, end: InkPoint): Float {
            val dx = end.x - start.x
            val dy = end.y - start.y
            val lengthSquared = dx * dx + dy * dy
            if (lengthSquared == 0f) {
                val ox = px - start.x
                val oy = py - start.y
                return ox * ox + oy * oy
            }
            val projection = (((px - start.x) * dx + (py - start.y) * dy) / lengthSquared)
                .coerceIn(0f, 1f)
            val closestX = start.x + projection * dx
            val closestY = start.y + projection * dy
            val ox = px - closestX
            val oy = py - closestY
            return ox * ox + oy * oy
        }
        val safeRadius = radius.coerceAtLeast(0f)
        val remaining = elements.filterNot { element ->
            if (element !is InkStrokeElement || element.points.isEmpty()) return@filterNot false
            val threshold = safeRadius + element.strokeWidth.coerceAtLeast(0f) / 2f
            val thresholdSquared = threshold * threshold
            if (element.points.size == 1) {
                val dx = point.x - element.points.first().x
                val dy = point.y - element.points.first().y
                dx * dx + dy * dy <= thresholdSquared
            } else {
                element.points.zipWithNext().any { (start, end) ->
                    distanceToSegmentSquared(point.x, point.y, start, end) <= thresholdSquared
                }
            }
        }
        return if (remaining.size == elements.size) this else copy(elements = remaining)
    }

    fun alignElements(ids: Set<String>, alignment: ElementAlignment): BoardSnapshot {
        val selected = elements.filter { it.id in ids }
        if (selected.size < 2) return this

        fun width(element: CanvasElement) = when (element) {
            is StickyNoteElement -> 190f
            is TextBlockElement -> 230f
            is RectangleElement -> element.width
            is ConnectorElement -> kotlin.math.abs(element.end.x - element.start.x)
            is InkStrokeElement -> 0f
        }
        fun height(element: CanvasElement) = when (element) {
            is StickyNoteElement -> 164f
            is TextBlockElement -> 76f
            is RectangleElement -> element.height
            is ConnectorElement -> kotlin.math.abs(element.end.y - element.start.y)
            is InkStrokeElement -> 0f
        }

        val left = selected.minOf { it.x }
        val top = selected.minOf { it.y }
        val right = selected.maxOf { it.x + width(it) }
        val bottom = selected.maxOf { it.y + height(it) }
        val centerX = (left + right) / 2f
        val centerY = (top + bottom) / 2f

        return copy(elements = elements.map { element ->
            if (element.id !in ids) element else when (alignment) {
                ElementAlignment.LEFT -> element.movedBy(left - element.x, 0f)
                ElementAlignment.CENTER_HORIZONTAL -> element.movedBy(centerX - (element.x + width(element) / 2f), 0f)
                ElementAlignment.RIGHT -> element.movedBy(right - (element.x + width(element)), 0f)
                ElementAlignment.TOP -> element.movedBy(0f, top - element.y)
                ElementAlignment.CENTER_VERTICAL -> element.movedBy(0f, centerY - (element.y + height(element) / 2f))
                ElementAlignment.BOTTOM -> element.movedBy(0f, bottom - (element.y + height(element)))
            }
        })
    }

    fun bringToFront(ids: Set<String>) = copy(
        elements = elements.filter { it.id !in ids } + elements.filter { it.id in ids }
    )

    fun sendToBack(ids: Set<String>) = copy(
        elements = elements.filter { it.id in ids } + elements.filter { it.id !in ids }
    )

    fun moveElement(id: String, dx: Float, dy: Float) = moveElements(setOf(id), dx, dy)

    fun moveElements(ids: Set<String>, dx: Float, dy: Float) = copy(
        elements = elements.map { element ->
            if (element.id in ids) element.movedBy(dx, dy) else element
        }
    )

    fun resizeRectangle(id: String, deltaWidth: Float, deltaHeight: Float) = copy(
        elements = elements.map { element ->
            if (element is RectangleElement && element.id == id) {
                element.copy(
                    width = (element.width + deltaWidth).coerceAtLeast(48f),
                    height = (element.height + deltaHeight).coerceAtLeast(48f)
                )
            } else element
        }
    )

    fun rotateRectangle(id: String, deltaDegrees: Float) = copy(
        elements = elements.map { element ->
            if (element is RectangleElement && element.id == id) {
                element.copy(rotationDegrees = (element.rotationDegrees + deltaDegrees) % 360f)
            } else element
        }
    )

    fun updateText(id: String, text: String) = copy(
        elements = elements.map { element ->
            if (element is TextBlockElement && element.id == id) element.copy(text = text) else element
        }
    )
}
