package com.momken.freeform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardHistoryTest {
    private fun board(x: Float = 0f) =
        BoardSnapshot(listOf(StickyNoteElement("n1", "Note", x, 0f, 0xFFFFE7A3)))

    @Test fun performCanBeUndoneAndRedone() {
        val history = BoardHistory(board())
        history.perform { board(20f) }
        assertEquals(20f, (history.current.elements.single() as StickyNoteElement).x)
        assertEquals(0f, (history.undo().elements.single() as StickyNoteElement).x)
        assertEquals(20f, (history.redo().elements.single() as StickyNoteElement).x)
    }

    @Test fun dragTransactionCreatesOneUndoStep() {
        val history = BoardHistory(board())
        history.beginTransaction()
        history.update { board(5f) }
        history.update { board(10f) }
        history.update { board(15f) }
        history.commitTransaction()
        assertTrue(history.canUndo)
        assertEquals(0f, (history.undo().elements.single() as StickyNoteElement).x)
        assertFalse(history.canUndo)
    }

    @Test fun newEditClearsRedoHistory() {
        val history = BoardHistory(board())
        history.perform { board(10f) }
        history.undo()
        history.perform { board(30f) }
        assertFalse(history.canRedo)
    }
}
