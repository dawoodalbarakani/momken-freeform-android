package com.momken.freeform

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FreeformApp() }
    }
}

private data class StickyNote(val id: Int, val text: String, val color: Color, val position: Offset)

@Composable
private fun FreeformApp() {
    var dark by remember { mutableStateOf(false) }
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize()) { BoardScreen(onToggleTheme = { dark = !dark }) }
    }
}

@Composable
private fun BoardScreen(onToggleTheme: () -> Unit) {
    val notes = remember {
        mutableStateListOf(
            StickyNote(1, "A space for every idea", Color(0xFFFFE7A3), Offset(100f, 120f)),
            StickyNote(2, "Think freely.\nBuild together.", Color(0xFFD9E9FF), Offset(390f, 310f)),
            StickyNote(3, "Make it possible", Color(0xFFDDF4DE), Offset(700f, 150f))
        )
    }
    var nextId by remember { mutableIntStateOf(4) }
    var scale by remember { mutableFloatStateOf(1f) }
    var canvasOffset by remember { mutableStateOf(Offset.Zero) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {}) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Column(Modifier.weight(1f)) {
                Text("Ideas that move", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text("Personal board · Saved locally", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            IconButton(onClick = {}) { Icon(Icons.Default.Undo, contentDescription = "Undo") }
            IconButton(onClick = {}) { Icon(Icons.Default.Redo, contentDescription = "Redo") }
            IconButton(onClick = onToggleTheme) { Icon(Icons.Default.MoreHoriz, contentDescription = "Toggle theme") }
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFFF3F4F7))) {
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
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
            }) {
                notes.forEach { note ->
                    StickyNoteCard(note = note, onMove = { delta ->
                        val index = notes.indexOfFirst { it.id == note.id }
                        if (index >= 0) notes[index] = note.copy(position = note.position + delta)
                    })
                }
            }
            Surface(Modifier.align(Alignment.TopEnd).padding(14.dp), shape = RoundedCornerShape(24.dp), color = Color.White.copy(alpha = 0.94f), shadowElevation = 3.dp) {
                Text("${(scale * 100).roundToInt()}%", Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = Color(0xFF252A34), fontSize = 12.sp)
            }
            Surface(Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp), shape = RoundedCornerShape(28.dp), color = Color.White, shadowElevation = 8.dp) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ToolButton(Icons.Default.NoteAdd, "Note") { notes.add(StickyNote(nextId++, "New idea", Color(0xFFFFE7A3), Offset(160f, 220f))) }
                    ToolButton(Icons.Default.TextFields, "Text") { }
                    ToolButton(Icons.Default.Brush, "Draw") { }
                    ToolButton(Icons.Default.Shapes, "Shapes") { }
                    ToolButton(Icons.Default.TableChart, "Table") { }
                    ToolButton(Icons.Default.Image, "Media") { }
                    ToolButton(Icons.Default.Category, "Objects") { }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Board 1", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("Drag to arrange · Pinch to zoom", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}

@Composable
private fun StickyNoteCard(note: StickyNote, onMove: (Offset) -> Unit) {
    Box(Modifier.offset { IntOffset(note.position.x.roundToInt(), note.position.y.roundToInt()) }
        .size(width = 190.dp, height = 164.dp)
        .background(note.color, RoundedCornerShape(8.dp))
        .border(1.dp, Color(0x18000000), RoundedCornerShape(8.dp))
        .pointerInput(note.id) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                onMove(dragAmount)
            }
        }.padding(16.dp)) {
        Text(note.text, color = Color(0xFF24262B), fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Box(Modifier.align(Alignment.BottomEnd).size(7.dp).background(Color(0x55333333), CircleShape))
    }
}

@Composable
private fun ToolButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(48.dp)) {
        FilledIconButton(onClick = onClick, modifier = Modifier.size(42.dp)) { Icon(icon, contentDescription = label) }
        Text(label, fontSize = 9.sp, color = Color(0xFF50545D))
    }
}
