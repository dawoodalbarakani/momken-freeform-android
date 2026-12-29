package com.momken.freeform

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Index
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(
    tableName = "canvas_elements",
    indices = [Index(value = ["boardId", "position"], unique = true)]
)
data class CanvasElementEntity(
    @PrimaryKey val id: String,
    val boardId: String,
    val position: Int,
    val type: String,
    val x: Float,
    val y: Float,
    val text: String? = null,
    val argb: Long? = null,
    val width: Float? = null,
    val height: Float? = null,
    val rotationDegrees: Float? = null,
    val startTargetId: String? = null,
    val startAnchorX: Float? = null,
    val startAnchorY: Float? = null,
    val endTargetId: String? = null,
    val endAnchorX: Float? = null,
    val endAnchorY: Float? = null
)

@Dao
abstract class CanvasElementDao {
    @Query("SELECT * FROM canvas_elements WHERE boardId = :boardId ORDER BY position ASC")
    abstract suspend fun getElements(boardId: String): List<CanvasElementEntity>

    @Query("DELETE FROM canvas_elements WHERE boardId = :boardId")
    abstract suspend fun deleteBoard(boardId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertElements(elements: List<CanvasElementEntity>)

    @Transaction
    open suspend fun replaceBoard(boardId: String, elements: List<CanvasElementEntity>) {
        deleteBoard(boardId)
        if (elements.isNotEmpty()) insertElements(elements)
    }
}

@Database(entities = [CanvasElementEntity::class], version = 2, exportSchema = false)
abstract class BoardDatabase : RoomDatabase() {
    abstract fun canvasElementDao(): CanvasElementDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE canvas_elements ADD COLUMN startTargetId TEXT")
                database.execSQL("ALTER TABLE canvas_elements ADD COLUMN startAnchorX REAL")
                database.execSQL("ALTER TABLE canvas_elements ADD COLUMN startAnchorY REAL")
                database.execSQL("ALTER TABLE canvas_elements ADD COLUMN endTargetId TEXT")
                database.execSQL("ALTER TABLE canvas_elements ADD COLUMN endAnchorX REAL")
                database.execSQL("ALTER TABLE canvas_elements ADD COLUMN endAnchorY REAL")
            }
        }

        @Volatile private var instance: BoardDatabase? = null

        fun getInstance(context: Context): BoardDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BoardDatabase::class.java,
                    "momken-freeform.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}

class BoardRepository(private val dao: CanvasElementDao) {
    suspend fun load(boardId: String = DEFAULT_BOARD_ID): BoardSnapshot? {
        val rows = dao.getElements(boardId)
        if (rows.isEmpty()) return null
        return BoardSnapshot(rows.mapNotNull(CanvasElementEntity::toCanvasElement))
    }

    suspend fun save(snapshot: BoardSnapshot, boardId: String = DEFAULT_BOARD_ID) {
        dao.replaceBoard(boardId, snapshot.elements.mapIndexed { index, element ->
            element.toEntity(boardId, index)
        })
    }

    companion object {
        const val DEFAULT_BOARD_ID = "default"
    }
}

internal fun CanvasElement.toEntity(boardId: String, position: Int): CanvasElementEntity =
    when (this) {
        is StickyNoteElement -> CanvasElementEntity(
            id = id, boardId = boardId, position = position, type = "sticky",
            x = x, y = y, text = text, argb = argb, width = width, height = height
        )
        is TextBlockElement -> CanvasElementEntity(
            id = id, boardId = boardId, position = position, type = "text",
            x = x, y = y, text = text
        )
        is InkStrokeElement -> CanvasElementEntity(
            id = id, boardId = boardId, position = position, type = "ink", x = x, y = y,
            argb = argb, width = strokeWidth,
            text = points.joinToString(";") { it.x.toString() + "," + it.y.toString() }
        )
        is RectangleElement -> CanvasElementEntity(
            id = id, boardId = boardId, position = position, type = "rectangle",
            x = x, y = y, argb = argb, width = width, height = height,
            rotationDegrees = rotationDegrees
        )
        is ConnectorElement -> CanvasElementEntity(
            id = id, boardId = boardId, position = position,
            type = if (style == ConnectorStyle.ARROW) "connector_arrow" else "connector_line",
            x = start.x, y = start.y, argb = argb, width = strokeWidth,
            text = "${end.x},${end.y}",
            startTargetId = startAnchor?.targetId, startAnchorX = startAnchor?.u, startAnchorY = startAnchor?.v,
            endTargetId = endAnchor?.targetId, endAnchorX = endAnchor?.u, endAnchorY = endAnchor?.v
        )
    }

internal fun CanvasElementEntity.toCanvasElement(): CanvasElement? =
    when (type) {
        "sticky" -> StickyNoteElement(
            id, text.orEmpty(), x, y, argb ?: 0xFFFFE7A3,
            width = width ?: 190f, height = height ?: 164f
        )
        "text" -> TextBlockElement(id, text.orEmpty(), x, y)
        "ink" -> InkStrokeElement(
            id = id,
            points = text.orEmpty().split(";").mapNotNull { pair ->
                val coordinates = pair.split(",")
                if (coordinates.size != 2) null else {
                    val px = coordinates[0].toFloatOrNull()
                    val py = coordinates[1].toFloatOrNull()
                    if (px == null || py == null) null else InkPoint(px, py)
                }
            },
            argb = argb ?: 0xFF202124, strokeWidth = width ?: 5f, x = x, y = y
        ).takeIf { it.points.isNotEmpty() }
        "rectangle" -> RectangleElement(
            id = id, x = x, y = y, width = width ?: 180f, height = height ?: 110f,
            argb = argb ?: 0xFFBFD8FF, rotationDegrees = rotationDegrees ?: 0f
        )
        "connector_line", "connector_arrow" -> {
            val coordinates = text.orEmpty().split(",")
            val endX = coordinates.getOrNull(0)?.toFloatOrNull()
            val endY = coordinates.getOrNull(1)?.toFloatOrNull()
            if (endX == null || endY == null) null else ConnectorElement(
                id = id, start = InkPoint(x, y), end = InkPoint(endX, endY),
                style = if (type == "connector_arrow") ConnectorStyle.ARROW else ConnectorStyle.LINE,
                argb = argb ?: 0xFF3478F6, strokeWidth = width ?: 4f,
                startAnchor = if (startTargetId != null && startAnchorX != null && startAnchorY != null)
                    ElementAnchor(startTargetId, startAnchorX, startAnchorY) else null,
                endAnchor = if (endTargetId != null && endAnchorX != null && endAnchorY != null)
                    ElementAnchor(endTargetId, endAnchorX, endAnchorY) else null
            )
        }
        else -> null
    }
