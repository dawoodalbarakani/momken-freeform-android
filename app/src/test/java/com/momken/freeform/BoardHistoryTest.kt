package com.momken.freeform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardHistoryTest {
    private fun board(x: Float = 0f) =
        BoardSnapshot(listOf(StickyNoteElement("n1", "Note", x, 0f, 0xFFFFE7A3)))

    @Test fun connectorMovesBothEndpointsAndKeepsItsStyle() {
        val connector = ConnectorElement("c1", InkPoint(10f, 20f), InkPoint(90f, 80f), ConnectorStyle.ARROW)
        val moved = connector.movedBy(5f, -3f) as ConnectorElement
        assertEquals(InkPoint(15f, 17f), moved.start)
        assertEquals(InkPoint(95f, 77f), moved.end)
        assertEquals(ConnectorStyle.ARROW, moved.style)
    }

    @Test fun connectorBoundsAreUsedWhenAligningMixedElements() {
        val connector = ConnectorElement("c1", InkPoint(10f, 20f), InkPoint(110f, 70f))
        val note = StickyNoteElement("n2", "Note", 180f, 100f, 0xFFFFE7A3)
        val aligned = BoardSnapshot(listOf(connector, note)).alignElements(
            setOf("c1", "n2"), ElementAlignment.LEFT
        )
        assertEquals(10f, aligned.elements[1].x)
    }

    @Test fun connectorCanBeAddedAndUndoneAsOneBoardEdit() {
        val initial = board()
        val history = BoardHistory(initial)
        val connector = ConnectorElement("c1", InkPoint(0f, 0f), InkPoint(100f, 50f), ConnectorStyle.ARROW)
        history.perform { it.addConnector(connector) }
        assertEquals(connector, history.current.elements.last())
        assertEquals(initial, history.undo())
        assertEquals(connector, history.redo().elements.last())
    }

    @Test fun connectorSnapsToNearestNoteEdgeAndFollowsItsMovement() {
        val note = StickyNoteElement("note", "Idea", 100f, 100f, 0xFFFFE7A3)
        val connector = ConnectorElement("c1", InkPoint(294f, 180f), InkPoint(450f, 180f))
        val attached = BoardSnapshot(listOf(note, connector)).attachConnectorToNearbyElements("c1")
        val linked = attached.elements.last() as ConnectorElement
        assertEquals(ElementAnchor("note", 1f, 80f / 164f), linked.startAnchor)
        val moved = attached.moveElement("note", 30f, 20f).elements.last() as ConnectorElement
        assertEquals(InkPoint(320f, 200f), moved.start)
        assertEquals(linked.end, moved.end)
    }

    @Test fun connectorHitTestingUsesDistanceToTheSegment() {
        val connector = ConnectorElement("c1", InkPoint(10f, 20f), InkPoint(110f, 20f))
        val board = BoardSnapshot(listOf(connector))
        assertEquals(connector, board.connectorAt(InkPoint(60f, 24f), 5f))
        assertEquals(null, board.connectorAt(InkPoint(60f, 30f), 5f))
        assertEquals(connector, board.connectorAt(InkPoint(10f, 20f), 0f))
    }

    @Test fun connectorEndpointDetachesWhenManuallyMoved() {
        val linked = ConnectorElement(
            "c1", InkPoint(290f, 180f), InkPoint(450f, 180f),
            startAnchor = ElementAnchor("note", 1f, 0.5f)
        )
        val moved = BoardSnapshot(listOf(linked)).moveConnectorEndpoint("c1", true, InkPoint(20f, 30f))
            .elements.single() as ConnectorElement
        assertEquals(InkPoint(20f, 30f), moved.start)
        assertEquals(null, moved.startAnchor)
    }

    @Test fun removingSelectedElementsKeepsUnselectedElementsAndIsUndoable() {
        val initial = BoardSnapshot(listOf(
            StickyNoteElement("keep", "Keep", 0f, 0f, 0xFFFFE7A3),
            ConnectorElement("remove", InkPoint(0f, 0f), InkPoint(40f, 40f)),
            RectangleElement("also-remove", 50f, 50f)
        ))
        val history = BoardHistory(initial)

        history.perform { it.removeElements(setOf("remove", "also-remove")) }

        assertEquals(listOf("keep"), history.current.elements.map { it.id })
        assertEquals(initial, history.undo())
        assertEquals(listOf("keep"), history.redo().elements.map { it.id })
    }

    @Test fun duplicatingSelectedElementsOffsetsCopiesAndRewiresInternalAnchors() {
        val initial = BoardSnapshot(listOf(
            StickyNoteElement("note", "Idea", 100f, 100f, 0xFFFFE7A3),
            ConnectorElement(
                "connector", InkPoint(290f, 182f), InkPoint(500f, 538f),
                startAnchor = ElementAnchor("note", 1f, 0.5f),
                endAnchor = ElementAnchor("external", 0f, 0.5f)
            ),
            TextBlockElement("external", "External", 500f, 500f)
        ))

        val duplicated = initial.duplicateElements(setOf("note", "connector"), { "copy-$it" })

        assertEquals(listOf("note", "connector", "external", "copy-note", "copy-connector"),
            duplicated.elements.map { it.id })
        assertEquals(100f, duplicated.elements[0].x, 0f)
        assertEquals(124f, duplicated.elements[3].x, 0f)
        val copiedConnector = duplicated.elements[4] as ConnectorElement
        assertEquals("copy-note", copiedConnector.startAnchor?.targetId)
        assertEquals("external", copiedConnector.endAnchor?.targetId)
        assertEquals(InkPoint(314f, 206f), copiedConnector.start)
        assertEquals(InkPoint(500f, 538f), copiedConnector.end)
    }

    @Test fun duplicatingNoSelectedElementsIsANoOp() {
        val initial = board()
        assertEquals(initial, initial.duplicateElements(emptySet(), { "copy-$it" }))
    }

    @Test fun duplicatingElementsIsUndoableAsOneBoardEdit() {
        val initial = board()
        val history = BoardHistory(initial)
        history.perform { it.duplicateElements(setOf("n1"), { "copy-$it" }) }

        assertEquals(listOf("n1", "copy-n1"), history.current.elements.map { it.id })
        assertEquals(initial, history.undo())
        assertEquals(listOf("n1", "copy-n1"), history.redo().elements.map { it.id })
    }

    @Test fun marqueeSelectionFindsIntersectingElementsAndIgnoresDistantOnes() {
        val board = BoardSnapshot(listOf(
            StickyNoteElement("note", "Idea", 10f, 10f, 0xFFFFE7A3),
            TextBlockElement("text", "Plan", 220f, 20f),
            RectangleElement("shape", 400f, 40f, 80f, 60f),
            ConnectorElement("connector", InkPoint(20f, 240f), InkPoint(100f, 280f)),
            InkStrokeElement("ink", listOf(InkPoint(140f, 240f), InkPoint(180f, 270f))),
            StickyNoteElement("outside", "Elsewhere", 700f, 700f, 0xFFFFE7A3)
        ))

        val selected = board.elementsIntersecting(CanvasSelectionRect.fromPoints(
            InkPoint(0f, 0f), InkPoint(250f, 300f)
        ))

        assertEquals(listOf("note", "text", "connector", "ink"), selected.map { it.id })
    }

    @Test fun marqueeSelectionIncludesElementsTouchingItsBoundary() {
        val board = BoardSnapshot(listOf(
            RectangleElement("touching", 100f, 100f, 40f, 40f),
            RectangleElement("outside", 101f, 101f, 40f, 40f)
        ))

        assertEquals(listOf("touching"), board.elementsIntersecting(
            CanvasSelectionRect(0f, 0f, 100f, 100f)
        ).map { it.id })
    }

    @Test fun connectorFollowsRectangleResize() {
        val board = BoardSnapshot(listOf(
            RectangleElement("r", 0f, 0f, 100f, 80f),
            ConnectorElement("c", InkPoint(100f, 40f), InkPoint(180f, 40f),
                startAnchor = ElementAnchor("r", 1f, 0.5f))
        ))
        val resized = board.resizeRectangle("r", 50f, 20f)
        assertEquals(InkPoint(150f, 50f), (resized.elements[1] as ConnectorElement).start)
    }

    @Test fun inkStrokePreservesOrderedPointsAndMovesAsOneElement() {
        val stroke = InkStrokeElement("ink-1", listOf(InkPoint(1f, 2f), InkPoint(5f, 8f)))
        val moved = stroke.movedBy(10f, -3f) as InkStrokeElement
        assertEquals(listOf(InkPoint(11f, -1f), InkPoint(15f, 5f)), moved.points)
    }

    @Test fun addingInkStrokeIsOneUndoableEdit() {
        val history = BoardHistory(board())
        val stroke = InkStrokeElement("ink-1", listOf(InkPoint(1f, 2f), InkPoint(3f, 4f)))
        history.perform { it.copy(elements = it.elements + stroke) }
        assertEquals(stroke, history.current.elements.last())
        assertEquals(1, history.undo().elements.size)
        assertEquals(2, history.redo().elements.size)
    }

    @Test fun eraserRemovesOnlyInkWithinRadiusAndKeepsOtherElements() {
        val nearby = InkStrokeElement("near", listOf(InkPoint(0f, 0f), InkPoint(20f, 0f)), strokeWidth = 4f)
        val distant = InkStrokeElement("far", listOf(InkPoint(100f, 100f), InkPoint(120f, 100f)))
        val note = StickyNoteElement("note", "Keep me", 0f, 0f, 0xFFFFE7A3)
        val board = BoardSnapshot(listOf(nearby, distant, note))
        val erased = board.eraseInkAt(InkPoint(10f, 3f), radius = 2f)
        assertEquals(listOf("far", "note"), erased.elements.map { it.id })
    }

    @Test fun eraserGestureIsOneUndoableTransaction() {
        val initial = BoardSnapshot(listOf(InkStrokeElement("ink", listOf(InkPoint(0f, 0f), InkPoint(20f, 0f)))))
        val history = BoardHistory(initial)
        history.beginTransaction()
        history.update { it.eraseInkAt(InkPoint(10f, 0f), radius = 8f) }
        history.commitTransaction()
        assertTrue(history.current.elements.isEmpty())
        assertEquals(initial, history.undo())
        assertTrue(history.redo().elements.isEmpty())
    }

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

    @Test fun movingTextBlockPreservesItsContent() {
        val text = TextBlockElement("t1", "Planning", 10f, 20f)
        val moved = text.movedBy(5f, -2f) as TextBlockElement
        assertEquals("Planning", moved.text)
        assertEquals(15f, moved.x, 0f)
        assertEquals(18f, moved.y, 0f)
    }

    @Test fun movingRectanglePreservesItsSizeAndColor() {
        val shape = RectangleElement("s1", 10f, 20f, 200f, 90f, 0xFF00FF00)
        val moved = shape.movedBy(3f, 4f) as RectangleElement
        assertEquals(200f, moved.width, 0f)
        assertEquals(90f, moved.height, 0f)
        assertEquals(0xFF00FF00, moved.argb)
        assertEquals(13f, moved.x, 0f)
        assertEquals(24f, moved.y, 0f)
    }

    @Test fun stickyNoteTextCanBeUpdatedAndUndone() {
        val initial = BoardSnapshot(listOf(StickyNoteElement("note", "Draft", 0f, 0f, 0xFFFFE7A3)))
        val history = BoardHistory(initial)
        history.beginTransaction()
        history.update { it.updateText("note", "A finished idea") }
        history.commitTransaction()

        assertEquals("A finished idea", (history.current.elements.single() as StickyNoteElement).text)
        assertEquals("Draft", (history.undo().elements.single() as StickyNoteElement).text)
        assertEquals("A finished idea", (history.redo().elements.single() as StickyNoteElement).text)
    }

    @Test fun resizingStickyNoteChangesItsBoundsAndKeepsMinimumSize() {
        val initial = BoardSnapshot(listOf(StickyNoteElement("note", "Idea", 10f, 20f, 0xFFFFE7A3)))
        val resized = initial.resizeElement("note", 60f, 40f)
        val note = resized.elements.single() as StickyNoteElement
        assertEquals(250f, note.width, 0f)
        assertEquals(204f, note.height, 0f)
        val minimum = resized.resizeElement("note", -500f, -500f).elements.single() as StickyNoteElement
        assertEquals(96f, minimum.width, 0f)
        assertEquals(80f, minimum.height, 0f)
    }

    @Test fun resizingStickyNoteFromTopLeftKeepsOppositeCornerFixed() {
        val initial = BoardSnapshot(listOf(StickyNoteElement("note", "Idea", 10f, 20f, 0xFFFFE7A3)))
        val resized = initial.resizeElementFromCorner(
            id = "note", deltaWidth = 30f, deltaHeight = 25f, fromLeft = true, fromTop = true
        )
        val note = resized.elements.single() as StickyNoteElement
        assertEquals(200f, note.width, 0f)
        assertEquals(189f, note.height, 0f)
        assertEquals(-20f, note.x, 0f)
        assertEquals(-5f, note.y, 0f)
        assertEquals(180f, note.x + note.width, 0f)
        assertEquals(184f, note.y + note.height, 0f)
    }

    @Test fun resizingStickyNoteFromLeftHonorsMinimumAndKeepsRightEdgeFixed() {
        val initial = BoardSnapshot(listOf(StickyNoteElement("note", "Idea", 10f, 20f, 0xFFFFE7A3)))
        val resized = initial.resizeElementFromCorner(
            id = "note", deltaWidth = -500f, deltaHeight = 0f, fromLeft = true, fromTop = false
        )
        val note = resized.elements.single() as StickyNoteElement
        assertEquals(96f, note.width, 0f)
        assertEquals(104f, note.x + note.width, 0f)
    }

    @Test fun resizingRectangleKeepsMinimumDimensionsAndOtherElements() {
        val board = BoardSnapshot(listOf(
            RectangleElement("shape", 0f, 0f, 100f, 80f),
            StickyNoteElement("note", "Untouched", 4f, 5f, 0xFFFFE7A3)
        ))
        val resized = board.resizeRectangle("shape", -200f, 20f)
        val shape = resized.elements[0] as RectangleElement
        assertEquals(48f, shape.width, 0f)
        assertEquals(100f, shape.height, 0f)
        assertEquals(4f, resized.elements[1].x, 0f)
    }

    @Test fun rotatingRectanglePreservesPositionAndSize() {
        val shape = RectangleElement("shape", 12f, 18f, 140f, 90f)
        val rotated = BoardSnapshot(listOf(shape)).rotateRectangle("shape", 45f)
            .elements.single() as RectangleElement
        assertEquals(45f, rotated.rotationDegrees, 0f)
        assertEquals(12f, rotated.x, 0f)
        assertEquals(18f, rotated.y, 0f)
        assertEquals(140f, rotated.width, 0f)
        assertEquals(90f, rotated.height, 0f)
    }

    @Test fun movingBoardElementLeavesOtherElementsUnchanged() {
        val board = BoardSnapshot(listOf(
            StickyNoteElement("n1", "Keep", 1f, 2f, 0xFFFFE7A3),
            TextBlockElement("t1", "Move", 3f, 4f)
        ))
        val moved = board.moveElement("t1", 10f, 5f)
        assertEquals(1f, moved.elements[0].x, 0f)
        assertEquals(13f, moved.elements[1].x, 0f)
        assertEquals(9f, moved.elements[1].y, 0f)
    }

    @Test fun movingMultipleElementsPreservesTheirRelativePositionsAndOtherElements() {
        val board = BoardSnapshot(listOf(
            StickyNoteElement("n1", "First", 10f, 20f, 0xFFFFE7A3),
            TextBlockElement("t1", "Second", 50f, 70f),
            RectangleElement("r1", 100f, 120f)
        ))

        val moved = board.moveElements(setOf("n1", "t1"), 15f, -5f)

        assertEquals(25f, moved.elements[0].x, 0f)
        assertEquals(15f, moved.elements[0].y, 0f)
        assertEquals(65f, moved.elements[1].x, 0f)
        assertEquals(65f, moved.elements[1].y, 0f)
        assertEquals(100f, moved.elements[2].x, 0f)
        assertEquals(120f, moved.elements[2].y, 0f)
    }

    @Test fun movingUnknownSelectionDoesNotChangeBoard() {
        val initial = board()
        assertEquals(initial, initial.moveElements(setOf("missing"), 10f, 10f))
    }

    @Test fun aligningLeftUsesLeftmostSelectedEdgeAndLeavesOthersUntouched() {
        val board = BoardSnapshot(listOf(
            StickyNoteElement("n1", "A", 20f, 10f, 0xFFFFE7A3),
            TextBlockElement("t1", "B", 250f, 80f),
            RectangleElement("r1", 500f, 500f)
        ))
        val aligned = board.alignElements(setOf("n1", "t1"), ElementAlignment.LEFT)
        assertEquals(20f, aligned.elements[0].x, 0f)
        assertEquals(20f, aligned.elements[1].x, 0f)
        assertEquals(500f, aligned.elements[2].x, 0f)
    }

    @Test fun aligningCenterVerticallyUsesCombinedSelectionBounds() {
        val board = BoardSnapshot(listOf(
            StickyNoteElement("n1", "A", 0f, 10f, 0xFFFFE7A3),
            TextBlockElement("t1", "B", 300f, 200f)
        ))
        val aligned = board.alignElements(setOf("n1", "t1"), ElementAlignment.CENTER_VERTICAL)
        val note = aligned.elements[0]
        val text = aligned.elements[1]
        assertEquals(61f, note.y, 0f)
        assertEquals(105f, text.y, 0f)
    }

    @Test fun zOrderMovesSelectedElementsTogetherAndPreservesRelativeOrder() {
        val board = BoardSnapshot(listOf(
            StickyNoteElement("a", "A", 0f, 0f, 0xFFFFE7A3),
            StickyNoteElement("b", "B", 0f, 0f, 0xFFFFE7A3),
            StickyNoteElement("c", "C", 0f, 0f, 0xFFFFE7A3),
            StickyNoteElement("d", "D", 0f, 0f, 0xFFFFE7A3)
        ))
        assertEquals(listOf("b", "d", "a", "c"),
            board.bringToFront(setOf("a", "c")).elements.map { it.id })
        assertEquals(listOf("a", "c", "b", "d"),
            board.sendToBack(setOf("a", "c")).elements.map { it.id })
    }

    @Test fun alignmentWithOneSelectedElementIsNoOp() {
        val initial = board()
        assertEquals(initial, initial.alignElements(setOf("n1"), ElementAlignment.LEFT))
    }

    @Test fun editingTextIsOneUndoableTransaction() {
        val initial = BoardSnapshot(listOf(TextBlockElement("t1", "Draft", 0f, 0f)))
        val history = BoardHistory(initial)
        history.beginTransaction()
        history.update { it.updateText("t1", "A") }
        history.update { it.updateText("t1", "A finished thought") }
        history.commitTransaction()

        assertEquals("A finished thought", (history.current.elements.single() as TextBlockElement).text)
        assertEquals("Draft", (history.undo().elements.single() as TextBlockElement).text)
        assertFalse(history.canUndo)
        assertEquals("A finished thought", (history.redo().elements.single() as TextBlockElement).text)
    }
    @Test fun pastingCopiedElementsCreatesNewIdsAndPreservesExternalAnchors() {
        val external = StickyNoteElement("outside", "Outside", 20f, 20f, 0xFFFFE7A3)
        val copiedNote = StickyNoteElement("inside", "Copied", 200f, 200f, 0xFFD9E9FF)
        val copiedConnector = ConnectorElement(
            "link", InkPoint(20f, 20f), InkPoint(200f, 200f),
            startAnchor = ElementAnchor("outside", 0.5f, 0.5f),
            endAnchor = ElementAnchor("inside", 0.5f, 0.5f)
        )
        val initial = BoardSnapshot(listOf(external))
        val pasted = initial.pasteElements(listOf(copiedNote, copiedConnector), { "copy-$it" })

        assertEquals(listOf("outside", "copy-inside", "copy-link"), pasted.elements.map { it.id })
        val connector = pasted.elements.last() as ConnectorElement
        assertEquals(ElementAnchor("outside", 0.5f, 0.5f), connector.startAnchor)
        assertEquals(ElementAnchor("copy-inside", 0.5f, 0.5f), connector.endAnchor)
        assertEquals(InkPoint(319f, 306f), connector.end)
    }

    @Test fun pastingAnEmptyClipboardIsANoOp() {
        val initial = board()
        assertEquals(initial, initial.pasteElements(emptyList(), { "copy-$it" }))
    }

}
