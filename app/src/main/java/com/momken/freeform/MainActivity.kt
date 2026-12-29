package com.momken.freeform

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AlignHorizontalLeft
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.VerticalAlignCenter
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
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
    val lightColors = lightColorScheme(
        primary = Color(0xFF087BFF), onPrimary = Color.White,
        primaryContainer = Color(0xFFDCEBFF), onPrimaryContainer = Color(0xFF082C55),
        secondary = Color(0xFF5B6472), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE8EDF4), onSecondaryContainer = Color(0xFF202A38),
        tertiary = Color(0xFF268B72), onTertiary = Color.White,
        background = Color(0xFFF5F6F8), onBackground = Color(0xFF1C1D20),
        surface = Color(0xFFFCFCFD), onSurface = Color(0xFF1C1D20),
        surfaceVariant = Color(0xFFE9EDF2), onSurfaceVariant = Color(0xFF626B78),
        surfaceContainerLow = Color(0xFFF1F3F6), surfaceContainer = Color(0xFFEAEDF2),
        outline = Color(0xFF929BA8), outlineVariant = Color(0xFFDCE1E8)
    )
    val darkColors = darkColorScheme(
        primary = Color(0xFF79B5FF), onPrimary = Color(0xFF002F61),
        primaryContainer = Color(0xFF164A7E), onPrimaryContainer = Color(0xFFD6E8FF),
        secondary = Color(0xFFB9C4D3), onSecondary = Color(0xFF26313F),
        secondaryContainer = Color(0xFF354252), onSecondaryContainer = Color(0xFFDCE5F1),
        tertiary = Color(0xFF76D5B9), onTertiary = Color(0xFF00382B),
        background = Color(0xFF101216), onBackground = Color(0xFFE6E9EF),
        surface = Color(0xFF191C22), onSurface = Color(0xFFE6E9EF),
        surfaceVariant = Color(0xFF2B3039), onSurfaceVariant = Color(0xFFB8C0CC),
        surfaceContainerLow = Color(0xFF20242B), surfaceContainer = Color(0xFF272C34),
        outline = Color(0xFF7D8795), outlineVariant = Color(0xFF3A424D)
    )
    val appShapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(30.dp)
    )
    MaterialTheme(
        colorScheme = if (dark) darkColors else lightColors,
        typography = Typography(
            headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
            titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
            bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
            bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
            labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp)
        ),
        shapes = appShapes
    ) {
        Surface(Modifier.fillMaxSize()) {
            BoardScreen(dark = dark, onToggleTheme = { dark = !dark })
        }
    }
}

@Composable
private fun BoardScreen(dark: Boolean, onToggleTheme: () -> Unit) {
    var history by remember { mutableStateOf(BoardHistory(starterBoard())) }
    var board by remember { mutableStateOf(history.current) }
    val context = LocalContext.current
    val repository = remember(context) {
        BoardRepository(BoardDatabase.getInstance(context.applicationContext).canvasElementDao())
    }
    var persistenceReady by remember { mutableStateOf(false) }
    var saveState by remember { mutableStateOf("Loading board…") }

    LaunchedEffect(repository) {
        val saved = withContext(Dispatchers.IO) { repository.load() }
        if (saved != null) {
            history = BoardHistory(saved)
            board = saved
        }
        persistenceReady = true
        saveState = "Saved"
    }
    LaunchedEffect(board, persistenceReady, repository) {
        if (persistenceReady) {
            saveState = "Saving…"
            delay(400)
            withContext(Dispatchers.IO) { repository.save(board) }
            saveState = "Saved"
        }
    }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var clipboardElements by remember { mutableStateOf<List<CanvasElement>>(emptyList()) }
    var marqueeSelection by remember { mutableStateOf<Pair<InkPoint, InkPoint>?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var drawingMode by remember { mutableStateOf(false) }
    var connectorMode by remember { mutableStateOf(false) }
    var activeConnector by remember { mutableStateOf<Pair<InkPoint, InkPoint>?>(null) }
    var connectorStyle by remember { mutableStateOf(ConnectorStyle.ARROW) }
    var activeStroke by remember { mutableStateOf<List<InkPoint>>(emptyList()) }
    var eraseMode by remember { mutableStateOf(false) }
    var inkColor by remember { mutableLongStateOf(0xFF202124) }
    var inkWidth by remember { mutableFloatStateOf(5f) }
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
    fun startTextEditing(element: CanvasElement) {
        val text = when (element) {
            is StickyNoteElement -> element.text
            is TextBlockElement -> element.text
            else -> return
        }
        if (editingId == element.id) return
        editingId = element.id
        selectedIds = setOf(element.id)
        draftText = text
        history.beginTransaction()
    }
    fun commitTextEditing() {
        val id = editingId ?: return
        history.update { it.updateText(id, draftText) }
        history.commitTransaction()
        editingId = null
        refresh()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val windowLayout = windowLayoutSize(maxWidth)
        val responsiveMaxWidth = maxWidth
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Row(
                Modifier.fillMaxWidth().height(72.dp).padding(horizontal = if (windowLayout == WindowLayoutSize.EXPANDED) 24.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CropSquare, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_tagline), fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(Modifier.size(6.dp), shape = CircleShape,
                            color = if (saveState == "Saved") Color(0xFF31A56A) else MaterialTheme.colorScheme.tertiary) {}
                        Spacer(Modifier.width(6.dp))
                        Text(when (saveState) { "Saved" -> stringResource(R.string.saved); "Saving…" -> stringResource(R.string.saving); else -> stringResource(R.string.loading) }, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp)
                    }
                }
                IconButton(onClick = { board = history.undo(); selectedIds = emptySet() },
                    enabled = history.canUndo, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Undo, contentDescription = stringResource(R.string.undo),
                        tint = if (history.canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline)
                }
                IconButton(onClick = { board = history.redo(); selectedIds = emptySet() },
                    enabled = history.canRedo, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Redo, contentDescription = stringResource(R.string.redo),
                        tint = if (history.canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline)
                }
                IconButton(onClick = onToggleTheme, modifier = Modifier.size(48.dp)) {
                    Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = stringResource(R.string.toggle_theme))
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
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
                val gridDotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.075f)
                val marqueeColor = MaterialTheme.colorScheme.primary
                Canvas(
                    Modifier.fillMaxSize()
                        .pointerInput(selectionMode, scale, board) {
                            if (selectionMode) detectTapGestures { position ->
                                val hit = board.connectorAt(InkPoint(position.x, position.y), 18f / scale)
                                if (hit != null) selectedIds = setOf(hit.id)
                            }
                        }
                        .pointerInput(selectionMode, board) {
                            if (selectionMode) detectDragGestures(
                                onDragStart = { position ->
                                    val point = InkPoint(position.x, position.y)
                                    marqueeSelection = point to point
                                },
                                onDragEnd = {
                                    marqueeSelection?.let { (start, end) ->
                                        selectedIds = board.elementsIntersecting(
                                            CanvasSelectionRect.fromPoints(start, end)
                                        ).map { it.id }.toSet()
                                    }
                                    marqueeSelection = null
                                },
                                onDragCancel = { marqueeSelection = null }
                            ) { change, _ ->
                                change.consume()
                                val start = marqueeSelection?.first ?: InkPoint(change.position.x, change.position.y)
                                marqueeSelection = start to InkPoint(change.position.x, change.position.y)
                            }
                        }
                ) {
                    val gridStep = 32.dp.toPx()
                    val dotColor = gridDotColor
                    var gridY = 0f
                    while (gridY < size.height) {
                        var gridX = 0f
                        while (gridX < size.width) {
                            drawCircle(dotColor, radius = 1.15.dp.toPx(), center = androidx.compose.ui.geometry.Offset(gridX, gridY))
                            gridX += gridStep
                        }
                        gridY += gridStep
                    }
                    fun drawConnector(connector: ConnectorElement) {
                        val start = androidx.compose.ui.geometry.Offset(connector.start.x, connector.start.y)
                        val end = androidx.compose.ui.geometry.Offset(connector.end.x, connector.end.y)
                        val color = Color(connector.argb)
                        drawLine(color, start, end, connector.strokeWidth, cap = StrokeCap.Round)
                        if (connector.style == ConnectorStyle.ARROW) {
                            val angle = kotlin.math.atan2(end.y - start.y, end.x - start.x)
                            val headLength = (connector.strokeWidth * 4f).coerceAtLeast(14f)
                            val spread = 0.55f
                            val left = androidx.compose.ui.geometry.Offset(
                                end.x - headLength * kotlin.math.cos(angle - spread),
                                end.y - headLength * kotlin.math.sin(angle - spread)
                            )
                            val right = androidx.compose.ui.geometry.Offset(
                                end.x - headLength * kotlin.math.cos(angle + spread),
                                end.y - headLength * kotlin.math.sin(angle + spread)
                            )
                            drawLine(color, end, left, connector.strokeWidth, cap = StrokeCap.Round)
                            drawLine(color, end, right, connector.strokeWidth, cap = StrokeCap.Round)
                        }
                    }
                    board.elements.filterIsInstance<ConnectorElement>().forEach(::drawConnector)
                    activeConnector?.let { (start, end) ->
                        drawConnector(ConnectorElement("preview-connector", start, end, connectorStyle))
                    }
                    val strokes = board.elements.filterIsInstance<InkStrokeElement>() +
                        listOfNotNull(activeStroke.takeIf { drawingMode && it.isNotEmpty() }?.let {
                            InkStrokeElement("preview", it, inkColor, inkWidth)
                        })
                    strokes.forEach { stroke ->
                        val path = Path().apply {
                            moveTo(stroke.points.first().x, stroke.points.first().y)
                            stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        if (stroke.points.size == 1) {
                            drawCircle(Color(stroke.argb), stroke.strokeWidth / 2f,
                                androidx.compose.ui.geometry.Offset(stroke.points.first().x, stroke.points.first().y))
                        } else {
                            drawPath(path, Color(stroke.argb),
                                style = Stroke(stroke.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    marqueeSelection?.let { (start, end) ->
                        val rect = CanvasSelectionRect.fromPoints(start, end)
                        val topLeft = androidx.compose.ui.geometry.Offset(rect.left, rect.top)
                        val rectSize = androidx.compose.ui.geometry.Size(
                            rect.right - rect.left, rect.bottom - rect.top
                        )
                        drawRect(
                            color = marqueeColor.copy(alpha = 0.12f),
                            topLeft = topLeft,
                            size = rectSize
                        )
                        drawRect(
                            color = marqueeColor,
                            topLeft = topLeft,
                            size = rectSize,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
                board.elements.filterNot { it is InkStrokeElement }.forEach { element ->
                    CanvasElementView(
                        element = element,
                        selected = element.id in selectedIds,
                        selectionMode = selectionMode,
                        editing = editingId == element.id,
                        draftText = draftText,
                        onDraftTextChange = { draftText = it },
                        onEditStart = { text -> startTextEditing(text) },
                        onEditCommit = { commitTextEditing() },
                        onSelect = { selectedIds = setOf(element.id) },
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
                        onResize = { deltaWidth, deltaHeight, fromLeft, fromTop ->
                            history.update {
                                it.resizeElementFromCorner(element.id, deltaWidth, deltaHeight, fromLeft, fromTop)
                            }
                            refresh()
                        },
                        onRotate = { deltaDegrees ->
                            history.update { it.rotateRectangle(element.id, deltaDegrees) }
                            refresh()
                        }
                    )
                }
                if (selectionMode) {
                    board.elements.filterIsInstance<ConnectorElement>()
                        .filter { it.id in selectedIds }
                        .forEach { connector ->
                            listOf(true, false).forEach { isStart ->
                                val endpoint = if (isStart) connector.start else connector.end
                                val handleDescription = stringResource(
                                    if (isStart) R.string.connector_start_handle else R.string.connector_end_handle
                                )
                                Box(
                                    Modifier.offset {
                                        IntOffset(
                                            (endpoint.x - 24.dp.toPx()).roundToInt(),
                                            (endpoint.y - 24.dp.toPx()).roundToInt()
                                        )
                                    }
                                        .size(48.dp)
                                        .semantics { contentDescription = handleDescription }
                                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                        .pointerInput(connector.id, isStart) {
                                            detectDragGestures(
                                                onDragStart = { history.beginTransaction() },
                                                onDragEnd = {
                                                    history.update { it.attachConnectorToNearbyElements(connector.id) }
                                                    history.commitTransaction()
                                                    refresh()
                                                },
                                                onDragCancel = {
                                                    history.update { it.attachConnectorToNearbyElements(connector.id) }
                                                    history.commitTransaction()
                                                    refresh()
                                                }
                                            ) { change, amount ->
                                                change.consume()
                                                history.update {
                                                    val current = it.elements.filterIsInstance<ConnectorElement>()
                                                        .firstOrNull { item -> item.id == connector.id }
                                                    val point = if (isStart) current?.start else current?.end
                                                    if (point == null) it else it.moveConnectorEndpoint(
                                                        connector.id, isStart,
                                                        InkPoint(point.x + amount.x, point.y + amount.y)
                                                    )
                                                }
                                                refresh()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(Modifier.size(12.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                                }
                            }
                        }
                }
            }
            if (connectorMode) {
                Box(Modifier.fillMaxSize().pointerInput(connectorMode, scale, canvasOffset, connectorStyle) {
                    fun boardPoint(position: androidx.compose.ui.geometry.Offset) = InkPoint(
                        (position.x - canvasOffset.x) / scale,
                        (position.y - canvasOffset.y) / scale
                    )
                    detectDragGestures(
                        onDragStart = { position ->
                            val point = boardPoint(position)
                            activeConnector = point to point
                        },
                        onDragEnd = {
                            val draft = activeConnector
                            if (draft != null && kotlin.math.hypot(
                                    (draft.second.x - draft.first.x).toDouble(),
                                    (draft.second.y - draft.first.y).toDouble()
                                ) >= 8.0
                            ) {
                                val connectorId = "connector-${UUID.randomUUID()}"
                                history.perform {
                                    it.addConnector(ConnectorElement(
                                        connectorId, draft.first, draft.second, connectorStyle
                                    )).attachConnectorToNearbyElements(connectorId)
                                }
                                refresh()
                            }
                            activeConnector = null
                        },
                        onDragCancel = { activeConnector = null }
                    ) { change, _ ->
                        change.consume()
                        val start = activeConnector?.first ?: boardPoint(change.position)
                        activeConnector = start to boardPoint(change.position)
                    }
                })
            }
            if (drawingMode) {
                Box(Modifier.fillMaxSize().pointerInput(drawingMode, eraseMode, scale, canvasOffset, inkColor, inkWidth) {
                    fun boardPoint(position: androidx.compose.ui.geometry.Offset) = InkPoint(
                        (position.x - canvasOffset.x) / scale,
                        (position.y - canvasOffset.y) / scale
                    )
                    fun eraseAt(position: androidx.compose.ui.geometry.Offset) {
                        history.update { it.eraseInkAt(boardPoint(position), 18f / scale) }
                        refresh()
                    }
                    detectDragGestures(
                        onDragStart = { position ->
                            if (eraseMode) {
                                history.beginTransaction()
                                eraseAt(position)
                            } else activeStroke = listOf(boardPoint(position))
                        },
                        onDragEnd = {
                            if (eraseMode) {
                                history.commitTransaction()
                                refresh()
                            } else if (activeStroke.isNotEmpty()) {
                                history.perform { it.copy(elements = it.elements + InkStrokeElement(
                                    "ink-" + UUID.randomUUID().toString(), activeStroke, inkColor, inkWidth
                                )) }
                                refresh()
                            }
                            activeStroke = emptyList()
                        },
                        onDragCancel = {
                            if (eraseMode) history.commitTransaction()
                            activeStroke = emptyList()
                        }
                    ) { change, _ ->
                        change.consume()
                        if (eraseMode) eraseAt(change.position)
                        else activeStroke = activeStroke + boardPoint(change.position)
                    }
                })
            }
            Surface(
                Modifier.align(Alignment.TopEnd).padding(14.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 2.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(stringResource(R.string.zoom_percentage, (scale * 100).roundToInt()), Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp,
                    fontWeight = FontWeight.Medium)
            }
            Surface(
                Modifier.align(if (windowLayout == WindowLayoutSize.EXPANDED) Alignment.BottomEnd else Alignment.BottomCenter)
                    .padding(horizontal = if (windowLayout == WindowLayoutSize.EXPANDED) 24.dp else 16.dp, vertical = 18.dp)
                    .widthIn(max = if (windowLayout == WindowLayoutSize.EXPANDED) 560.dp else responsiveMaxWidth)
                    .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 8.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectionMode && selectedIds.isNotEmpty()) {
                        ToolButton(stringResource(R.string.copy_selected), Icons.Default.ContentCopy) {
                            clipboardElements = board.elements.filter { it.id in selectedIds }
                        }
                        if (clipboardElements.isNotEmpty()) {
                            ToolButton(stringResource(R.string.paste), Icons.Default.ContentPaste) {
                                val pastedIds = clipboardElements.associate { it.id to "element-${UUID.randomUUID()}" }
                                val newIds = pastedIds.values.toSet()
                                history.perform { it.pasteElements(clipboardElements, pastedIds::getValue) }
                                selectedIds = newIds
                                refresh()
                            }
                        }
                        ToolButton(stringResource(R.string.duplicate_selected), Icons.Default.ContentCopy) {
                            val duplicatedIds = selectedIds.associateWith { "element-${UUID.randomUUID()}" }
                            history.perform { it.duplicateElements(selectedIds, duplicatedIds::getValue) }
                            selectedIds = duplicatedIds.values.toSet()
                            refresh()
                        }
                        ToolButton(stringResource(R.string.delete_selected), Icons.Default.Delete) {
                            history.perform { it.removeElements(selectedIds) }
                            selectedIds = emptySet()
                            refresh()
                        }
                    }
                    if (selectionMode && selectedIds.size > 1) {
                        ToolButton(stringResource(R.string.align_left), Icons.Default.AlignHorizontalLeft) { history.perform { it.alignElements(selectedIds, ElementAlignment.LEFT) }; refresh() }
                        ToolButton(stringResource(R.string.center), Icons.Default.AlignHorizontalCenter) { history.perform { it.alignElements(selectedIds, ElementAlignment.CENTER_HORIZONTAL) }; refresh() }
                        ToolButton(stringResource(R.string.align_top), Icons.Default.VerticalAlignTop) { history.perform { it.alignElements(selectedIds, ElementAlignment.TOP) }; refresh() }
                        ToolButton(stringResource(R.string.middle), Icons.Default.VerticalAlignCenter) { history.perform { it.alignElements(selectedIds, ElementAlignment.CENTER_VERTICAL) }; refresh() }
                        ToolButton(stringResource(R.string.bring_front), Icons.Default.Layers) { history.perform { it.bringToFront(selectedIds) }; refresh() }
                        ToolButton(stringResource(R.string.send_back), Icons.Default.LayersClear) { history.perform { it.sendToBack(selectedIds) }; refresh() }
                    } else {
                        ToolButton(if (connectorMode) stringResource(R.string.done) else stringResource(R.string.connector),
                            Icons.Default.CallMade) {
                            connectorMode = !connectorMode
                            drawingMode = false
                            selectionMode = false
                            selectedIds = emptySet()
                            activeConnector = null
                        }
                        AnimatedVisibility(
                            visible = connectorMode,
                            enter = fadeIn() + slideInVertically { it / 3 },
                            exit = fadeOut() + slideOutVertically { it / 3 }
                        ) {
                            ToolButton(if (connectorStyle == ConnectorStyle.ARROW) stringResource(R.string.arrow) else stringResource(R.string.line),
                                Icons.Default.CallMade) {
                                connectorStyle = if (connectorStyle == ConnectorStyle.ARROW) ConnectorStyle.LINE else ConnectorStyle.ARROW
                            }
                        }
                        ToolButton(if (drawingMode) stringResource(R.string.done) else stringResource(R.string.draw),
                            Icons.Default.Brush) {
                            drawingMode = !drawingMode
                            connectorMode = false
                            selectionMode = false
                            selectedIds = emptySet()
                            activeStroke = emptyList()
                            eraseMode = false
                        }
                        AnimatedVisibility(
                            visible = drawingMode,
                            enter = fadeIn() + slideInVertically { it / 3 },
                            exit = fadeOut() + slideOutVertically { it / 3 }
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                InkColorOption(0xFF202124, inkColor == 0xFF202124, stringResource(R.string.ink_color_black)) { inkColor = 0xFF202124 }
                                InkColorOption(0xFF3478F6, inkColor == 0xFF3478F6, stringResource(R.string.ink_color_blue)) { inkColor = 0xFF3478F6 }
                                InkColorOption(0xFFE5484D, inkColor == 0xFFE5484D, stringResource(R.string.ink_color_red)) { inkColor = 0xFFE5484D }
                                InkColorOption(0xFF2E9D62, inkColor == 0xFF2E9D62, stringResource(R.string.ink_color_green)) { inkColor = 0xFF2E9D62 }
                                InkWidthOption(3f, inkWidth == 3f, stringResource(R.string.ink_width_small)) { inkWidth = 3f }
                                InkWidthOption(5f, inkWidth == 5f, stringResource(R.string.ink_width_medium)) { inkWidth = 5f }
                                InkWidthOption(9f, inkWidth == 9f, stringResource(R.string.ink_width_large)) { inkWidth = 9f }
                                ToolButton(stringResource(R.string.eraser), Icons.Default.Delete) { eraseMode = !eraseMode }
                            }
                        }
                        ToolButton(stringResource(R.string.note), Icons.Default.NoteAdd) {
                            if (editingId != null) commitTextEditing()
                            addElement(StickyNoteElement("note-${UUID.randomUUID()}", context.getString(R.string.new_idea), 160f, 220f, 0xFFFFE7A3))
                        }
                        ToolButton(stringResource(R.string.text), Icons.Default.TextFields) {
                            if (editingId != null) commitTextEditing()
                            addElement(TextBlockElement("text-${UUID.randomUUID()}", context.getString(R.string.add_text_placeholder), 240f, 260f))
                        }
                        ToolButton(stringResource(R.string.shape), Icons.Default.CropSquare) {
                            if (editingId != null) commitTextEditing()
                            addElement(RectangleElement("shape-${UUID.randomUUID()}", 320f, 360f))
                        }
                        ToolButton(if (selectionMode) stringResource(R.string.done) else stringResource(R.string.select),
                            if (selectionMode) Icons.Default.CheckCircle else Icons.Default.SelectAll) {
                            selectionMode = !selectionMode
                            selectedIds = emptySet()
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(if (selectionMode) stringResource(R.string.selected_count, selectedIds.size) else stringResource(R.string.board_default),
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text(if (selectionMode) stringResource(R.string.tap_to_select) else stringResource(R.string.canvas_gestures),
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
    }
}

@Composable
private fun ToolButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(58.dp).semantics(mergeDescendants = true) { contentDescription = label }
    ) {
        FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp))
        }
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun InkColorOption(argb: Long, selected: Boolean, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).semantics(mergeDescendants = true) { contentDescription = label }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(25.dp).background(Color(argb), CircleShape)
                .border(if (selected) 3.dp else 1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    CircleShape)
        )
    }
}

@Composable
private fun InkWidthOption(width: Float, selected: Boolean, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).semantics(mergeDescendants = true) { contentDescription = label }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(30.dp).background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                CircleShape
            ),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size((width + 3f).dp).background(MaterialTheme.colorScheme.onSurface, CircleShape))
        }
    }
}

@Composable
private fun BoxScope.ResizeHandle(
    alignment: Alignment,
    offsetX: Dp,
    offsetY: Dp,
    fromLeft: Boolean,
    fromTop: Boolean,
    elementId: String,
    label: String,
    increaseLabel: String,
    decreaseLabel: String,
    density: Float,
    onDragStart: () -> Unit,
    onResize: (Float, Float, Boolean, Boolean) -> Unit,
    onDragEnd: () -> Unit
) {
    Box(
        Modifier.align(alignment).offset(x = offsetX, y = offsetY)
            .size(48.dp)
            .semantics {
                contentDescription = label
                customActions = listOf(
                    CustomAccessibilityAction(increaseLabel) {
                        onDragStart(); onResize(12f, 12f, fromLeft, fromTop); onDragEnd(); true
                    },
                    CustomAccessibilityAction(decreaseLabel) {
                        onDragStart(); onResize(-12f, -12f, fromLeft, fromTop); onDragEnd(); true
                    }
                )
            }
            .pointerInput(elementId, fromLeft, fromTop) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd
                ) { change, amount ->
                    change.consume()
                    onResize(amount.x / density, amount.y / density, fromLeft, fromTop)
                }
            }
    ) {
        Box(
            Modifier.align(Alignment.Center).size(18.dp)
                .background(Color(0xFF3478F6), CircleShape)
        )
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
    onEditStart: (CanvasElement) -> Unit,
    onEditCommit: () -> Unit,
    onSelect: () -> Unit,
    onToggleSelect: () -> Unit,
    onDragStart: () -> Unit,
    onMove: (androidx.compose.ui.geometry.Offset) -> Unit,
    onDragEnd: () -> Unit,
    onResize: (Float, Float, Boolean, Boolean) -> Unit,
    onRotate: (Float) -> Unit
) {
    val width = when (element) {
        is StickyNoteElement -> element.width.dp
        is TextBlockElement -> 230.dp
        is RectangleElement -> element.width.dp
        is ConnectorElement -> 1.dp
        is InkStrokeElement -> 1.dp
    }
    val height = when (element) {
        is StickyNoteElement -> element.height.dp
        is TextBlockElement -> 76.dp
        is RectangleElement -> element.height.dp
        is ConnectorElement -> 1.dp
        is InkStrokeElement -> 1.dp
    }
    val fill = when (element) {
        is StickyNoteElement -> Color(element.argb)
        is TextBlockElement -> Color.White
        is RectangleElement -> Color(element.argb)
        is ConnectorElement -> Color.Transparent
        is InkStrokeElement -> Color.Transparent
    }
    val density = LocalDensity.current.density
    val resizeLabel = stringResource(R.string.resize_rectangle)
    val resizeNoteLabel = stringResource(R.string.resize_note)
    val increaseSizeLabel = stringResource(R.string.increase_rectangle_size)
    val decreaseSizeLabel = stringResource(R.string.decrease_rectangle_size)
    val rotateLabel = stringResource(R.string.rotate_rectangle)
    val rotateClockwiseLabel = stringResource(R.string.rotate_clockwise)
    val rotateCounterClockwiseLabel = stringResource(R.string.rotate_counter_clockwise)
    val focusRequester = remember(element.id) { FocusRequester() }
    LaunchedEffect(editing) {
        if (editing) {
            yield()
            focusRequester.requestFocus()
        }
    }
    val selectionColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "selection-border"
    )
    val cardElevation by animateDpAsState(
        targetValue = if (selected) 7.dp else 1.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "element-elevation"
    )
    val animatedOffset by animateIntOffsetAsState(
        targetValue = IntOffset(element.x.roundToInt(), element.y.roundToInt()),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
        label = "element-position"
    )
    Box(
        Modifier.offset { animatedOffset }
            .size(width, height)
            .graphicsLayer { if (element is RectangleElement) rotationZ = element.rotationDegrees }
            .background(fill, RoundedCornerShape(14.dp))
            .then(if (selected) Modifier else Modifier)
            .border(if (selected) 2.dp else 1.dp,
                if (selected) selectionColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                RoundedCornerShape(14.dp))
            .graphicsLayer { shadowElevation = cardElevation.toPx(); shape = RoundedCornerShape(14.dp); clip = false }
            .pointerInput(element.id, editing, selectionMode) {
                if (!editing) detectTapGestures(
                    onTap = { if (selectionMode) onToggleSelect() else onSelect() },
                    onDoubleTap = {
                        if (!selectionMode && (element is StickyNoteElement || element is TextBlockElement)) {
                            onEditStart(element)
                        }
                    }
                )
            }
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
            is StickyNoteElement -> if (editing) {
                BasicTextField(
                    value = draftText,
                    onValueChange = onDraftTextChange,
                    modifier = Modifier.fillMaxSize().focusRequester(focusRequester),
                    textStyle = TextStyle(color = Color(0xFF292B31), fontSize = 17.sp,
                        fontWeight = FontWeight.Medium, lineHeight = 23.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onEditCommit() })
                )
            } else {
                Text(element.text, color = Color(0xFF292B31), fontSize = 17.sp,
                    fontWeight = FontWeight.Medium, lineHeight = 23.sp)
            }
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
            is InkStrokeElement, is ConnectorElement -> Unit
            is RectangleElement, is StickyNoteElement -> if (selected) {
                val handleLabel = if (element is StickyNoteElement) resizeNoteLabel else resizeLabel
                ResizeHandle(Alignment.TopStart, (-10).dp, (-10).dp, true, true, element.id,
                    handleLabel, increaseSizeLabel, decreaseSizeLabel, density, onDragStart, onResize, onDragEnd)
                ResizeHandle(Alignment.TopEnd, 10.dp, (-10).dp, false, true, element.id,
                    handleLabel, increaseSizeLabel, decreaseSizeLabel, density, onDragStart, onResize, onDragEnd)
                ResizeHandle(Alignment.BottomStart, (-10).dp, 10.dp, true, false, element.id,
                    handleLabel, increaseSizeLabel, decreaseSizeLabel, density, onDragStart, onResize, onDragEnd)
                ResizeHandle(Alignment.BottomEnd, 10.dp, 10.dp, false, false, element.id,
                    handleLabel, increaseSizeLabel, decreaseSizeLabel, density, onDragStart, onResize, onDragEnd)
                Box(
                    Modifier.align(Alignment.TopCenter).offset(y = (-30).dp)
                        .size(48.dp).semantics {
                            contentDescription = rotateLabel
                            customActions = listOf(
                                CustomAccessibilityAction(rotateClockwiseLabel) { onDragStart(); onRotate(15f); onDragEnd(); true },
                                CustomAccessibilityAction(rotateCounterClockwiseLabel) { onDragStart(); onRotate(-15f); onDragEnd(); true }
                            )
                        }.pointerInput(element.id) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDragEnd = onDragEnd,
                                onDragCancel = onDragEnd
                            ) { change, amount ->
                                change.consume()
                                onRotate(amount.x * 0.7f)
                            }
                        }
                ) {
                    Box(
                        Modifier.align(Alignment.Center).size(18.dp)
                            .background(Color.White, CircleShape)
                            .border(2.dp, Color(0xFF3478F6), CircleShape)
                    )
                }
            }
            }
        }
    }
