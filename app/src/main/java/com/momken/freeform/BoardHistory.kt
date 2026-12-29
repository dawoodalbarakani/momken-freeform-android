package com.momken.freeform

class BoardHistory(initial: BoardSnapshot) {
    var current: BoardSnapshot = initial
        private set

    private val undoStack = ArrayDeque<BoardSnapshot>()
    private val redoStack = ArrayDeque<BoardSnapshot>()
    private var transactionStart: BoardSnapshot? = null

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun perform(change: (BoardSnapshot) -> BoardSnapshot) {
        undoStack.addLast(current)
        current = change(current)
        redoStack.clear()
    }

    fun beginTransaction() {
        if (transactionStart == null) transactionStart = current
    }

    fun update(change: (BoardSnapshot) -> BoardSnapshot) {
        current = change(current)
    }

    fun commitTransaction() {
        val start = transactionStart ?: return
        transactionStart = null
        if (start != current) {
            undoStack.addLast(start)
            redoStack.clear()
        }
    }

    fun undo(): BoardSnapshot {
        if (undoStack.isNotEmpty()) {
            redoStack.addLast(current)
            current = undoStack.removeLast()
        }
        return current
    }

    fun redo(): BoardSnapshot {
        if (redoStack.isNotEmpty()) {
            undoStack.addLast(current)
            current = redoStack.removeLast()
        }
        return current
    }
}
