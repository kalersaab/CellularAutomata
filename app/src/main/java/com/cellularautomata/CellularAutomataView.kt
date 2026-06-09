package com.cellularautomata

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max

/**
 * Custom View that renders a Conway's Game of Life grid.
 *
 * The simulation logic (next-generation computation and random fill) lives in
 * the native library for performance.  This view owns two byte arrays that
 * ping-pong each generation.
 */
class CellularAutomataView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // -----------------------------------------------------------------------
    // Configuration
    // -----------------------------------------------------------------------
    var cellSize: Int = 20
        set(value) {
            field = max(4, value)
            rebuildGrid()
            invalidate()
        }

    // Colours
    var aliveColor: Int = Color.parseColor("#00E5FF")   // cyan accent
    var deadColor:  Int = Color.parseColor("#0D0D0D")   // near-black
    var gridColor:  Int = Color.parseColor("#1A1A2E")   // subtle grid lines

    // -----------------------------------------------------------------------
    // State
    // -----------------------------------------------------------------------
    private var rows = 0
    private var cols = 0
    private var current: ByteArray = ByteArray(0)
    private var next:    ByteArray = ByteArray(0)

    var generation: Long = 0L
        private set

    // -----------------------------------------------------------------------
    // Paint objects
    // -----------------------------------------------------------------------
    private val alivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val deadPaint  = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val gridPaint  = Paint().apply {
        style     = Paint.Style.STROKE
        strokeWidth = 0.5f
    }

    // -----------------------------------------------------------------------
    // Layout
    // -----------------------------------------------------------------------
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildGrid()
    }

    private fun rebuildGrid() {
        if (width == 0 || height == 0) return
        val newCols = width  / cellSize
        val newRows = height / cellSize
        if (newRows == rows && newCols == cols) return

        rows = newRows
        cols = newCols
        val size = rows * cols
        current = ByteArray(size)
        next    = ByteArray(size)
        randomise(System.currentTimeMillis().toInt())
        generation = 0L
    }

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /** Advance one generation. */
    fun step() {
        if (rows == 0 || cols == 0) return
        nextGeneration(current, next, rows, cols)
        val tmp = current
        current = next
        next    = tmp
        generation++
        invalidate()
    }

    /** Fill the grid randomly. */
    fun randomise(seed: Int = System.currentTimeMillis().toInt()) {
        if (rows == 0 || cols == 0) return
        randomise(current, rows * cols, seed)
        generation = 0L
        invalidate()
    }

    /** Clear the grid (all cells dead). */
    fun clear() {
        current.fill(0)
        next.fill(0)
        generation = 0L
        invalidate()
    }

    // -----------------------------------------------------------------------
    // Touch: toggle individual cells
    // -----------------------------------------------------------------------
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN ||
            event.action == MotionEvent.ACTION_MOVE
        ) {
            val col = (event.x / cellSize).toInt()
            val row = (event.y / cellSize).toInt()
            if (row in 0 until rows && col in 0 until cols) {
                val i = row * cols + col
                current[i] = if (current[i] == 0.toByte()) 1 else 0
                invalidate()
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    // -----------------------------------------------------------------------
    // Drawing
    // -----------------------------------------------------------------------
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        alivePaint.color = aliveColor
        deadPaint.color  = deadColor
        gridPaint.color  = gridColor

        val cs = cellSize.toFloat()

        // Draw cells
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left   = (c * cs)
                val top    = (r * cs)
                val right  = left + cs
                val bottom = top  + cs
                val paint  = if (current[r * cols + c] != 0.toByte()) alivePaint else deadPaint
                canvas.drawRect(left, top, right, bottom, paint)
            }
        }

        // Draw grid lines (light overlay)
        for (c in 0..cols) {
            val x = c * cs
            canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint)
        }
        for (r in 0..rows) {
            val y = r * cs
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
        }
    }

    // -----------------------------------------------------------------------
    // JNI declarations
    // -----------------------------------------------------------------------
    private external fun nextGeneration(
        current: ByteArray,
        next: ByteArray,
        rows: Int,
        cols: Int
    )

    private external fun randomise(grid: ByteArray, size: Int, seed: Int)

    companion object {
        init {
            System.loadLibrary("cellularautomata")
        }
    }
}
