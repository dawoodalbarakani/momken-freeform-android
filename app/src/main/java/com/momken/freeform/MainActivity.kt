package com.momken.freeform

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FreeformApp() }
    }
}

private fun starterBoard() = BoardSnapshot(
    listOf(
        StickyNoteElement("note-1", "A space for every idea", 100f, 120f, 0xFFFFE7A3),
        StickyNoteElement("note-2", "Think freely.\nBuild together.", 390f, 310f, 0xFFD9E9FF),
        StickyNoteElement("note-3", "Make it possible", 700f, 150f, 0xFFDDF4DE)
    )
)

@Composable
private fun FreeformApp() {
    var dark by remember { mutableStateOf(false) }
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            BoardScreen(onToggleTheme = { dark = !dark })
        }
    }
}

@Composable
private fun BoardScreen(onToggleTheme: () -> Unit) {
    val history = remember { BoardHistory(starterBoard()) }
    var board by remember { mutableStateOf(history.current) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var canvasOffset by remember { mutableStateOf(Offset.Zero) }

    fun refresh() { board = history.current }
    fun addElement(element: CanvasElement) {
        history.perform { it.copy(elements = it.elements + element) }
        selectedId = element.id
        refresh()
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {}) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Column(Modifier.weight(1f)) {
                Text("Ideas that move", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text("Personal board", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            IconButton(onClick = { board = history.undo(); selectedId = null }, enabled = history.canUndo) {
                Icon(Icons.Default.Undo, contentDescription = "Undo")
            }
            IconButton(onClick = { board = history.redo(); selectedId = null }, enabled = history.canRedo) {
                Icon(Icons.Default.Redo, contentDescription = "Redo")
            }
            IconButton(onClick = onToggleTheme) {
                Icon(Icons.Default.MoreHoriz, contentDescription = "Toggle theme")
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFFF3F4F7))) {
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.35f, 2.8f)
                        canvasOffset += pan
                    }
                }.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = canvasOffset.x
                    translationY = canvasOffset.y
                    transformOrigin = TransformOrigin(0f, 0f)
                }
            ) {
                board.elements.forEach { element ->
                    CanvasElementView(
                        element = element,
                        selected = selectedId == element.id,
                        onSelect = { selectedId = element.id },
                        onDragStart = { selectedId = element.id; history.beginTransaction() },
                        onMove = { delta ->
                            history.update { it.moveElement(element.id, delta.x, delta.y) }
                            refresh()
                        },
                        onDragEnd = { history.commitTransaction(); refresh() }
                    )
                }
            }
            Surface(
                Modifier.align(Alignment.TopEnd).padding(14.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.94f),
                shadowElevation = 3.dp
            ) {
                Text("${(scale * 100).roundToInt()}%", Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    color = Color(0xFF252A34), fontSize = 12.sp)
            }
            Surface(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
                shape = RoundedCornerShape(28.dp), color = Color.White, shadowElevation = 8.dp
            ) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ToolButton("Note", Icons.Default.NoteAdd) {
                        addElement(StickyNoteElement("note-${UUID.randomUUID()}", "New idea", 160f, 220f, 0xFFFFE7A3))
                    }
                    ToolButton("Text", Icons.Default.TextFields) {
                        addElement(TextBlockElement("text-${UUID.randomUUID()}", "Add your text", 240f, 260f))
                    }
                    ToolButton("Shape", Icons.Default.CropSquare) {
                        addElement(RectangleElement("shape-${UUID.randomUUID()}", 320f, 360f))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Board 1", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("Drag to arrange · Pinch to zoom", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ToolButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
        FilledIconButton(onClick = onClick, modifier = Modifier.size(42.dp)) {
            Icon(icon, contentDescription = label)
        }
        Text(label, fontSize = 9.sp, color = Color(0xFF50545D))
    }
}

@Composable
private fun CanvasElementView(
    element: CanvasElement,
    selected: Boolean,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onMove: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val width = when (element) {
        is StickyNoteElement -> 190.dp
        is TextBlockElement -> 230.dp
        is RectangleElement -> element.width.dp
    }
    val height = when (element) {
        is StickyNoteElement -> 164.dp
        is TextBlockElement -> 76.dp
        is RectangleElement -> element.height.dp
    }
    val fill = when (element) {
        is StickyNoteElement -> Color(element.argb)
        is TextBlockElement -> Color.White
        is RectangleElement -> Color(element.argb)
    }
    Box(
        Modifier.offset { IntOffset(element.x.roundToInt(), element.y.roundToInt()) }
            .size(width, height)
            .background(fill, RoundedCornerShape(8.dp))
            .border(if (selected) 2.dp else 1.dp,
                if (selected) Color(0xFF3478F6) else Color(0x18000000), RoundedCornerShape(8.dp))
            .pointerInput(element.id) {
                detectDragGestures(
                    onDragStart = { onSelect(); onDragStart() },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd
                ) { change, dragAmount ->
                    change.consume()
                    onMove(dragAmount)
                }
            }
            .padding(if (element is RectangleElement) 0.dp else 16.dp)
    ) {
        when (element) {
            is StickyNoteElement -> Text(element.text, color = Color(0xFF24262B), fontSize = 17.sp, fontWeight = FontWeight.Medium)
            is TextBlockElement -> Text(element.text, color = Color(0xFF24262B), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            is RectangleElement -> Unit
        }
    }
}
