package com.momken.freeform

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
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
    var history by remember { mutableStateOf(BoardHistory(starterBoard())) }
    var board by remember { mutableStateOf(history.current) }
    val context = LocalContext.current
    val repository = remember(context) {
        BoardRepository(BoardDatabase.getInstance(context.applicationContext).canvasElementDao())
    }
    var persistenceReady by remember { mutableStateOf(false) }

    LaunchedEffect(repository) {
        val saved = withContext(Dispatchers.IO) { repository.load() }
        if (saved != null) {
            history = BoardHistory(saved)
            board = saved
        }
        persistenceReady = true
    }
    LaunchedEffect(board, persistenceReady, repository) {
        if (persistenceReady) {
            delay(400)
            withContext(Dispatchers.IO) { repository.save(board) }
        }
    }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var selectionMode by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var draftText by remember { mutableStateOf("") }
    var scale by remember { mutableFloatStateOf(1f) }
    var canvasOffset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

    fun refresh() { board = history.current }
    fun addElement(element: CanvasElement) {
        history.perform { it.copy(elements = it.elements + element) }
        selectedIds = setOf(element.id)
        refresh()
    }
    fun startTextEditing(element: TextBlockElement) {
        if (editingId == element.id) return
        editingId = element.id
        selectedIds = setOf(element.id)
        draftText = element.text
        history.beginTransaction()
    }
    fun commitTextEditing() {
        val id = editingId ?: return
        history.update { it.updateText(id, draftText) }
        history.commitTransaction()
        editingId = null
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
            IconButton(onClick = { board = history.undo(); selectedIds = emptySet() }, enabled = history.canUndo) {
                Icon(Icons.Default.Undo, contentDescription = "Undo")
            }
            IconButton(onClick = { board = history.redo(); selectedIds = emptySet() }, enabled = history.canRedo) {
                Icon(Icons.Default.Redo, contentDescription = "Redo")
            }
            TextButton(onClick = {
                selectionMode = !selectionMode
                selectedIds = emptySet()
            }) { Text(if (selectionMode) "Done" else "Select") }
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
                        selected = element.id in selectedIds,
                        selectionMode = selectionMode,
                        editing = editingId == element.id,
                        draftText = draftText,
                        onDraftTextChange = { draftText = it },
                        onEditStart = { text -> startTextEditing(text) },
                        onEditCommit = { commitTextEditing() },
                        onToggleSelect = {
                            selectedIds = if (element.id in selectedIds) selectedIds - element.id
                            else selectedIds + element.id
                        },
                        onDragStart = {
                            if (element.id !in selectedIds) selectedIds = setOf(element.id)
                            history.beginTransaction()
                        },
                        onMove = { delta ->
                            history.update { it.moveElements(selectedIds, delta.x, delta.y) }
                            refresh()
                        },
                        onDragEnd = { history.commitTransaction(); refresh() },
                        onResize = { deltaWidth, deltaHeight ->
                            history.update { it.resizeRectangle(element.id, deltaWidth, deltaHeight) }
                            refresh()
                        },
                        onRotate = { deltaDegrees ->
                            history.update { it.rotateRectangle(element.id, deltaDegrees) }
                            refresh()
                        }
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
                    if (selectionMode && selectedIds.size > 1) {
                        TextButton(onClick = { history.perform { it.alignElements(selectedIds, ElementAlignment.LEFT) }; refresh() }) { Text("Left") }
                        TextButton(onClick = { history.perform { it.alignElements(selectedIds, ElementAlignment.CENTER_HORIZONTAL) }; refresh() }) { Text("Center") }
                        TextButton(onClick = { history.perform { it.alignElements(selectedIds, ElementAlignment.TOP) }; refresh() }) { Text("Top") }
                        TextButton(onClick = { history.perform { it.alignElements(selectedIds, ElementAlignment.CENTER_VERTICAL) }; refresh() }) { Text("Middle") }
                        TextButton(onClick = { history.perform { it.bringToFront(selectedIds) }; refresh() }) { Text("Front") }
                        TextButton(onClick = { history.perform { it.sendToBack(selectedIds) }; refresh() }) { Text("Back") }
                    } else {
                        ToolButton("Note", Icons.Default.NoteAdd) {
                            if (editingId != null) commitTextEditing()
                            addElement(StickyNoteElement("note-${UUID.randomUUID()}", "New idea", 160f, 220f, 0xFFFFE7A3))
                        }
                        ToolButton("Text", Icons.Default.TextFields) {
                            if (editingId != null) commitTextEditing()
                            addElement(TextBlockElement("text-${UUID.randomUUID()}", "Add your text", 240f, 260f))
                        }
                        ToolButton("Shape", Icons.Default.CropSquare) {
                            if (editingId != null) commitTextEditing()
                            addElement(RectangleElement("shape-${UUID.randomUUID()}", 320f, 360f))
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(if (selectionMode) "${selectedIds.size} selected" else "Board 1",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(if (selectionMode) "Tap items to add or remove" else "Tap text to edit · Drag to arrange · Pinch to zoom",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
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
    selectionMode: Boolean,
    editing: Boolean,
    draftText: String,
    onDraftTextChange: (String) -> Unit,
    onEditStart: (TextBlockElement) -> Unit,
    onEditCommit: () -> Unit,
    onToggleSelect: () -> Unit,
    onDragStart: () -> Unit,
    onMove: (androidx.compose.ui.geometry.Offset) -> Unit,
    onDragEnd: () -> Unit,
    onResize: (Float, Float) -> Unit,
    onRotate: (Float) -> Unit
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
    val density = LocalDensity.current.density
    val focusRequester = remember(element.id) { FocusRequester() }
    LaunchedEffect(editing) {
        if (editing) {
            yield()
            focusRequester.requestFocus()
        }
    }
    Box(
        Modifier.offset { IntOffset(element.x.roundToInt(), element.y.roundToInt()) }
            .size(width, height)
            .graphicsLayer { if (element is RectangleElement) rotationZ = element.rotationDegrees }
            .background(fill, RoundedCornerShape(8.dp))
            .border(if (selected) 2.dp else 1.dp,
                if (selected) Color(0xFF3478F6) else Color(0x18000000), RoundedCornerShape(8.dp))
            .then(if (selectionMode) Modifier.clickable { onToggleSelect() } else Modifier)
            .then(if (element is TextBlockElement && !editing && !selectionMode) {
                Modifier.clickable { onEditStart(element) }
            } else Modifier)
            .pointerInput(element.id, editing) {
                if (!editing) {
                    detectDragGestures(
                        onDragStart = { onDragStart() },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd
                    ) { change, dragAmount ->
                        change.consume()
                        onMove(dragAmount)
                    }
                }
            }
            .padding(if (element is RectangleElement) 0.dp else 16.dp)
    ) {
        when (element) {
            is StickyNoteElement -> Text(element.text, color = Color(0xFF24262B),
                fontSize = 17.sp, fontWeight = FontWeight.Medium)
            is TextBlockElement -> if (editing) {
                BasicTextField(
                    value = draftText,
                    onValueChange = onDraftTextChange,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    textStyle = TextStyle(color = Color(0xFF24262B), fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onEditCommit() }),
                    minLines = 2
                )
            } else {
                Text(element.text, color = Color(0xFF24262B), fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold)
            }
            is RectangleElement -> if (selected) {
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 10.dp)
                        .size(24.dp).background(Color(0xFF3478F6), CircleShape)
                        .pointerInput(element.id) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDragEnd = onDragEnd,
                                onDragCancel = onDragEnd
                            ) { change, amount ->
                                change.consume()
                                onResize(amount.x / density, amount.y / density)
                            }
                        }
                )
                Box(
                    Modifier.align(Alignment.TopCenter).offset(y = (-30).dp)
                        .size(22.dp).background(Color.White, CircleShape)
                        .border(2.dp, Color(0xFF3478F6), CircleShape)
                        .pointerInput(element.id) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDragEnd = onDragEnd,
                                onDragCancel = onDragEnd
                            ) { change, amount ->
                                change.consume()
                                onRotate(amount.x * 0.7f)
                            }
                        }
                )
            }
        }
    }
}
