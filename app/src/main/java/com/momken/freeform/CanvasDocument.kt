package com.momken.freeform

data class InkPoint(val x: Float, val y: Float)

enum class ConnectorStyle { LINE, ARROW }

data class ElementAnchor(val targetId: String, val u: Float, val v: Float)

data class ConnectorElement(
    override val id: String,
    val start: InkPoint,
    val end: InkPoint,
    val style: ConnectorStyle = ConnectorStyle.LINE,
    val argb: Long = 0xFF3478F6,
    val strokeWidth: Float = 4f,
    val startAnchor: ElementAnchor? = null,
    val endAnchor: ElementAnchor? = null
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
    val argb: Long,
    val width: Float = 190f,
    val height: Float = 164f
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

data class CanvasSelectionRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun intersects(other: CanvasSelectionRect): Boolean =
        left <= other.right && right >= other.left && top <= other.bottom && bottom >= other.top

    companion object {
        fun fromPoints(first: InkPoint, second: InkPoint) = CanvasSelectionRect(
            minOf(first.x, second.x), minOf(first.y, second.y),
            maxOf(first.x, second.x), maxOf(first.y, second.y)
        )
    }
}


data class BoardSnapshot(val elements: List<CanvasElement>) {
    fun addConnector(connector: ConnectorElement) = copy(elements = elements + connector)

    fun attachConnectorToNearbyElements(connectorId: String, snapDistance: Float = 28f): BoardSnapshot {
        val connector = elements.filterIsInstance<ConnectorElement>().firstOrNull { it.id == connectorId } ?: return this
        fun bounds(element: CanvasElement): FloatArray? = when (element) {
            is StickyNoteElement -> floatArrayOf(element.x, element.y, element.width, element.height)
            is TextBlockElement -> floatArrayOf(element.x, element.y, 230f, 76f)
            is RectangleElement -> floatArrayOf(element.x, element.y, element.width, element.height)
            else -> null
        }
        fun anchor(point: InkPoint): ElementAnchor? {
            val nearest = elements.asSequence().filter { it.id != connectorId }.mapNotNull { target ->
                val rect = bounds(target) ?: return@mapNotNull null
                val left = rect[0]; val top = rect[1]
                val right = left + rect[2]; val bottom = top + rect[3]
                val px = point.x.coerceIn(left, right)
                val py = point.y.coerceIn(top, bottom)
                val distances = listOf(
                    kotlin.math.abs(point.y - top) to InkPoint(px, top),
                    kotlin.math.abs(point.x - right) to InkPoint(right, py),
                    kotlin.math.abs(point.y - bottom) to InkPoint(px, bottom),
                    kotlin.math.abs(point.x - left) to InkPoint(left, py)
                )
                val (distance, snapped) = distances.minBy { it.first }
                val u = ((snapped.x - left) / rect[2].coerceAtLeast(1f)).coerceIn(0f, 1f)
                val v = ((snapped.y - top) / rect[3].coerceAtLeast(1f)).coerceIn(0f, 1f)
                Triple(distance, ElementAnchor(target.id, u, v), snapped)
            }.minByOrNull { it.first } ?: return null
            return nearest.second.takeIf { nearest.first <= snapDistance }
        }
        val updated = connector.copy(
            startAnchor = anchor(connector.start),
            endAnchor = anchor(connector.end)
        )
        return copy(elements = elements.map { if (it.id == connectorId) updated else it })
            .repositionAnchoredConnectors()
    }

    fun connectorAt(point: InkPoint, tolerance: Float): ConnectorElement? {
        fun distanceSquaredToSegment(start: InkPoint, end: InkPoint): Float {
            val dx = end.x - start.x
            val dy = end.y - start.y
            val lengthSquared = dx * dx + dy * dy
            val projection = if (lengthSquared == 0f) 0f else
                (((point.x - start.x) * dx + (point.y - start.y) * dy) / lengthSquared).coerceIn(0f, 1f)
            val x = start.x + projection * dx
            val y = start.y + projection * dy
            val ox = point.x - x
            val oy = point.y - y
            return ox * ox + oy * oy
        }
        val limit = tolerance.coerceAtLeast(0f).let { it * it }
        return elements.filterIsInstance<ConnectorElement>().lastOrNull {
            distanceSquaredToSegment(it.start, it.end) <= limit
        }
    }

    fun moveConnectorEndpoint(connectorId: String, start: Boolean, point: InkPoint): BoardSnapshot =
        copy(elements = elements.map { element ->
            if (element is ConnectorElement && element.id == connectorId) {
                if (start) element.copy(start = point, startAnchor = null)
                else element.copy(end = point, endAnchor = null)
            } else element
        })

    private fun repositionAnchoredConnectors(): BoardSnapshot {
        fun point(anchor: ElementAnchor?): InkPoint? {
            anchor ?: return null
            val target = elements.firstOrNull { it.id == anchor.targetId } ?: return null
            val (width, height) = when (target) {
                is StickyNoteElement -> target.width to target.height
                is TextBlockElement -> 230f to 76f
                is RectangleElement -> target.width to target.height
                else -> return null
            }
            return InkPoint(target.x + width * anchor.u, target.y + height * anchor.v)
        }
        return copy(elements = elements.map { element ->
            if (element !is ConnectorElement) element else element.copy(
                start = point(element.startAnchor) ?: element.start,
                end = point(element.endAnchor) ?: element.end
            )
        })
    }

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
            is StickyNoteElement -> element.width
            is TextBlockElement -> 230f
            is RectangleElement -> element.width
            is ConnectorElement -> kotlin.math.abs(element.end.x - element.start.x)
            is InkStrokeElement -> 0f
        }
        fun height(element: CanvasElement) = when (element) {
            is StickyNoteElement -> element.height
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

    fun elementsIntersecting(selection: CanvasSelectionRect): List<CanvasElement> {
        fun bounds(element: CanvasElement): CanvasSelectionRect? = when (element) {
            is StickyNoteElement -> CanvasSelectionRect(element.x, element.y, element.x + element.width, element.y + element.height)
            is TextBlockElement -> CanvasSelectionRect(element.x, element.y, element.x + 230f, element.y + 76f)
            is RectangleElement -> CanvasSelectionRect(element.x, element.y, element.x + element.width, element.y + element.height)
            is ConnectorElement -> CanvasSelectionRect(
                minOf(element.start.x, element.end.x), minOf(element.start.y, element.end.y),
                maxOf(element.start.x, element.end.x), maxOf(element.start.y, element.end.y)
            )
            is InkStrokeElement -> element.points.takeIf { it.isNotEmpty() }?.let { points ->
                CanvasSelectionRect(
                    points.minOf { it.x }, points.minOf { it.y },
                    points.maxOf { it.x }, points.maxOf { it.y }
                )
            }
        }
        return elements.filter { bounds(it)?.intersects(selection) == true }
    }

    fun duplicateElements(ids: Set<String>, newIdFor: (String) -> String, offset: Float = 24f): BoardSnapshot {
        val selected = elements.filter { it.id in ids }
        if (selected.isEmpty()) return this
        val duplicatedIds = selected.associate { it.id to newIdFor(it.id) }
        val duplicates = selected.map { element ->
            val moved = element.movedBy(offset, offset)
            when (moved) {
                is StickyNoteElement -> moved.copy(id = duplicatedIds.getValue(element.id))
                is TextBlockElement -> moved.copy(id = duplicatedIds.getValue(element.id))
                is RectangleElement -> moved.copy(id = duplicatedIds.getValue(element.id))
                is InkStrokeElement -> moved.copy(id = duplicatedIds.getValue(element.id))
                is ConnectorElement -> moved.copy(
                    id = duplicatedIds.getValue(element.id),
                    startAnchor = moved.startAnchor?.let { anchor ->
                        anchor.copy(targetId = duplicatedIds[anchor.targetId] ?: anchor.targetId)
                    },
                    endAnchor = moved.endAnchor?.let { anchor ->
                        anchor.copy(targetId = duplicatedIds[anchor.targetId] ?: anchor.targetId)
                    }
                )
            }
        }
        return copy(elements = elements + duplicates).repositionAnchoredConnectors()
    }

    fun pasteElements(copiedElements: List<CanvasElement>, newIdFor: (String) -> String, offset: Float = 24f): BoardSnapshot {
        if (copiedElements.isEmpty()) return this
        val copiedIds = copiedElements.map { it.id }.toSet()
        val copies = BoardSnapshot(copiedElements)
            .duplicateElements(copiedIds, newIdFor, offset)
            .elements.drop(copiedElements.size)
        return copy(elements = elements + copies).repositionAnchoredConnectors()
    }

    fun removeElements(ids: Set<String>): BoardSnapshot =
        if (ids.isEmpty()) this else copy(elements = elements.filterNot { it.id in ids })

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
    ).repositionAnchoredConnectors()

    fun resizeElement(id: String, deltaWidth: Float, deltaHeight: Float) = copy(
        elements = elements.map { element ->
            when {
                element is StickyNoteElement && element.id == id -> element.copy(
                    width = (element.width + deltaWidth).coerceAtLeast(96f),
                    height = (element.height + deltaHeight).coerceAtLeast(80f)
                )
                element is RectangleElement && element.id == id -> element.copy(
                    width = (element.width + deltaWidth).coerceAtLeast(48f),
                    height = (element.height + deltaHeight).coerceAtLeast(48f)
                )
                else -> element
            }
        }
    ).repositionAnchoredConnectors()

    fun resizeElementFromCorner(
        id: String,
        deltaWidth: Float,
        deltaHeight: Float,
        fromLeft: Boolean,
        fromTop: Boolean
    ) = copy(
        elements = elements.map { element ->
            when (element) {
                is StickyNoteElement -> if (element.id == id) {
                    val nextWidth = (element.width + deltaWidth).coerceAtLeast(96f)
                    val nextHeight = (element.height + deltaHeight).coerceAtLeast(80f)
                    element.copy(
                        x = element.x + if (fromLeft) element.width - nextWidth else 0f,
                        y = element.y + if (fromTop) element.height - nextHeight else 0f,
                        width = nextWidth,
                        height = nextHeight
                    )
                } else element
                is RectangleElement -> if (element.id == id) {
                    val nextWidth = (element.width + deltaWidth).coerceAtLeast(48f)
                    val nextHeight = (element.height + deltaHeight).coerceAtLeast(48f)
                    element.copy(
                        x = element.x + if (fromLeft) element.width - nextWidth else 0f,
                        y = element.y + if (fromTop) element.height - nextHeight else 0f,
                        width = nextWidth,
                        height = nextHeight
                    )
                } else element
                else -> element
            }
        }
    ).repositionAnchoredConnectors()

    fun resizeRectangle(id: String, deltaWidth: Float, deltaHeight: Float) =
        resizeElement(id, deltaWidth, deltaHeight)

    fun rotateRectangle(id: String, deltaDegrees: Float) = copy(
        elements = elements.map { element ->
            if (element is RectangleElement && element.id == id) {
                element.copy(rotationDegrees = (element.rotationDegrees + deltaDegrees) % 360f)
            } else element
        }
    )

    fun updateText(id: String, text: String) = copy(
        elements = elements.map { element ->
            when {
                element is TextBlockElement && element.id == id -> element.copy(text = text)
                element is StickyNoteElement && element.id == id -> element.copy(text = text)
                else -> element
            }
        }
    )
}
