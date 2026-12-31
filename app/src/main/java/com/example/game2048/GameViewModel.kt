package com.example.game2048

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

data class Tile(
    val id: Int,
    val value: Int,
    val row: Int,
    val col: Int,
    val isNew: Boolean = false
)

data class GameState(
    val tiles: List<Tile> = emptyList(),
    val score: Int = 0,
    val best: Int = 0,
    val gameOver: Boolean = false,
    val won: Boolean = false,
    val keepPlaying: Boolean = false,
    val canUndo: Boolean = false
)

enum class Direction { LEFT, RIGHT, UP, DOWN }

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("game2048", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(GameState(best = prefs.getInt("best", 0)))
    val state: StateFlow<GameState> = _state.asStateFlow()

    private var nextId = 1
    private val history = ArrayDeque<GameState>()

    init {
        newGame()
    }

    fun newGame() {
        history.clear()
        val grid = Array(4) { arrayOfNulls<Tile>(4) }
        val tiles = ArrayList<Tile>()
        repeat(2) { spawnTile(grid, tiles) }
        _state.value = GameState(tiles = tiles, score = 0, best = _state.value.best)
    }

    fun keepPlaying() {
        _state.value = _state.value.copy(keepPlaying = true)
    }

    fun undo() {
        val prev = history.removeLastOrNull() ?: return
        _state.value = prev.copy(canUndo = history.isNotEmpty())
    }

    fun move(dir: Direction) {
        val cur = _state.value
        if (cur.gameOver) return

        val grid = Array(4) { arrayOfNulls<Tile>(4) }
        cur.tiles.forEach { grid[it.row][it.col] = it }

        val result = Array(4) { arrayOfNulls<Tile>(4) }
        var moved = false
        var gained = 0

        for (i in 0 until 4) {
            // خانه‌های یک خط به ترتیب جهت حرکت
            val positions = ArrayList<Pair<Int, Int>>(4)
            for (j in 0 until 4) {
                positions.add(
                    when (dir) {
                        Direction.LEFT  -> i to j
                        Direction.RIGHT -> i to (3 - j)
                        Direction.UP    -> j to i
                        Direction.DOWN  -> (3 - j) to i
                    }
                )
            }

            val line = positions.mapNotNull { (r, c) -> grid[r][c] }

            val out = ArrayList<Tile>(4)
            var k = 0
            while (k < line.size) {
                if (k + 1 < line.size && line[k].value == line[k + 1].value) {
                    val v = line[k].value * 2
                    // مین تایل، شناسهٔ تایل اول را نگه می‌دارد تا انیمیشن ادغام نرم باشد
                    out.add(Tile(line[k].id, v, 0, 0))
                    gained += v
                    moved = true
                    k += 2
                } else {
                    out.add(Tile(line[k].id, line[k].value, line[k].row, line[k].col))
                    k += 1
                }
            }

            out.forEachIndexed { idx, t ->
                val (r, c) = positions[idx]
                if (t.row != r || t.col != c) moved = true
                result[r][c] = t.copy(row = r, col = c)
            }
        }

        if (!moved) return

        history.addLast(cur)
        if (history.size > 20) history.removeFirst()

        // افزودن تایل تصادفی جدید
        val empty = ArrayList<Pair<Int, Int>>()
        for (r in 0 until 4) for (c in 0 until 4) if (result[r][c] == null) empty.add(r to c)
        if (empty.isNotEmpty()) {
            val (r, c) = empty[Random.nextInt(empty.size)]
            result[r][c] = Tile(nextId++, if (Random.nextInt(10) == 0) 4 else 2, r, c, isNew = true)
        }

        val newTiles = ArrayList<Tile>()
        for (r in 0 until 4) for (c in 0 until 4) result[r][c]?.let { newTiles.add(it) }

        val score = cur.score + gained
        val best = maxOf(cur.best, score)
        if (best > cur.best) prefs.edit().putInt("best", best).apply()

        _state.value = cur.copy(
            tiles = newTiles,
            score = score,
            best = best,
            won = cur.won || newTiles.any { it.value >= 2048 },
            gameOver = !hasMoves(result),
            canUndo = history.isNotEmpty()
        )
    }

    private fun spawnTile(grid: Array<Array<Tile?>>, out: MutableList<Tile>) {
        val empty = ArrayList<Pair<Int, Int>>()
        for (r in 0 until 4) for (c in 0 until 4) if (grid[r][c] == null) empty.add(r to c)
        if (empty.isEmpty()) return
        val (r, c) = empty[Random.nextInt(empty.size)]
        val t = Tile(nextId++, if (Random.nextInt(10) == 0) 4 else 2, r, c, isNew = true)
        grid[r][c] = t
        out.add(t)
    }

    private fun hasMoves(grid: Array<Array<Tile?>>): Boolean {
        for (r in 0 until 4) for (c in 0 until 4) if (grid[r][c] == null) return true
        for (r in 0 until 4) for (c in 0 until 4) {
            val v = grid[r][c]?.value ?: continue
            if (c + 1 < 4 && grid[r][c + 1]?.value == v) return true
            if (r + 1 < 4 && grid[r + 1][c]?.value == v) return true
        }
        return false
    }
}
