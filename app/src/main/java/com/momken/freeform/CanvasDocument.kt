package com.momken.freeform

sealed interface CanvasElement {
    val id: String
    val x: Float
    val y: Float
}

data class StickyNoteElement(
    override val id: String,
    val text: String,
    override val x: Float,
    override val y: Float,
    val argb: Long
) : CanvasElement

data class BoardSnapshot(val elements: List<CanvasElement>)
