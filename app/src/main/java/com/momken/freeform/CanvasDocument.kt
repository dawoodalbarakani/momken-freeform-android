package com.momken.freeform

sealed interface CanvasElement {
    val id: String
    val x: Float
    val y: Float
    fun movedBy(dx: Float, dy: Float): CanvasElement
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

data class BoardSnapshot(val elements: List<CanvasElement>) {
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
