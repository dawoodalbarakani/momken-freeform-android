package com.momken.freeform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardPersistenceMappingTest {
    @Test fun roundTripsEveryCanvasElementTypeAndPreservesOrder() {
        val original = BoardSnapshot(
            listOf(
                StickyNoteElement("n1", "Idea", 12f, 24f, 0xFF112233),
                TextBlockElement("t1", "Heading", 40f, 50f),
                RectangleElement("r1", 70f, 80f, 210f, 120f, 0xFFABCDEF, 37f),
                InkStrokeElement("ink-1", listOf(InkPoint(1f, 2f), InkPoint(3.5f, 4.5f)), 0xFF123456, 7f)
            )
        )

        val restored = original.elements.mapIndexed { index, element ->
            element.toEntity("board-a", index).toCanvasElement()
        }

        assertEquals(original.elements, restored)
    }

    @Test fun smartConnectorPersistsBothAnchors() {
        val connector = ConnectorElement(
            "c1", InkPoint(190f, 80f), InkPoint(400f, 80f),
            startAnchor = ElementAnchor("note", 1f, 0.5f),
            endAnchor = ElementAnchor("shape", 0f, 0.5f)
        )
        val restored = connector.toEntity("board-a", 1).toCanvasElement() as ConnectorElement
        assertEquals(connector.startAnchor, restored.startAnchor)
        assertEquals(connector.endAnchor, restored.endAnchor)
    }

    @Test fun entityStoresBoardIdentityAndPosition() {
        val row = StickyNoteElement("n1", "Note", 1f, 2f, 0xFF010203)
            .toEntity("board-b", 4)

        assertEquals("board-b", row.boardId)
        assertEquals(4, row.position)
        assertEquals("sticky", row.type)
    }

    @Test fun unknownElementTypesAreIgnoredWhenReadingOlderOrCorruptRows() {
        val row = CanvasElementEntity(
            id = "future", boardId = "default", position = 0,
            type = "future-kind", x = 0f, y = 0f
        )

        assertTrue(row.toCanvasElement() == null)
    }
}
