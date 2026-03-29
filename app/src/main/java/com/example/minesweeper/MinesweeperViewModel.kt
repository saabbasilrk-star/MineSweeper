package com.example.minesweeper

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class GameStatus {
    PLAYING, WON, LOST
}

data class LevelConfig(
    val rows: Int,
    val cols: Int,
    val minesCount: Int
)

data class Cell(
    val row: Int,
    val col: Int,
    var isMine: Boolean = false,
    var isRevealed: Boolean = false,
    var isFlagged: Boolean = false,
    var adjacentMines: Int = 0
)

class MinesweeperViewModel : ViewModel() {
    private val levels = listOf(
        LevelConfig(8, 8, 10),    // Level 1
        LevelConfig(9, 9, 12),    // Level 2
        LevelConfig(10, 10, 15),  // Level 3
        LevelConfig(11, 11, 20),  // Level 4
        LevelConfig(12, 12, 25),  // Level 5
        LevelConfig(13, 13, 30),  // Level 6
        LevelConfig(14, 14, 40),  // Level 7
        LevelConfig(15, 15, 50),  // Level 8
        LevelConfig(16, 16, 60),  // Level 9
        LevelConfig(16, 20, 80),  // Level 10
        LevelConfig(16, 30, 99)   // Level 11 (Expert)
    )

    var currentLevelIndex by mutableIntStateOf(0)
    
    var rows by mutableStateOf(levels[0].rows)
    var cols by mutableStateOf(levels[0].cols)
    var minesCount by mutableStateOf(levels[0].minesCount)
    
    var grid by mutableStateOf(List(rows) { r -> List(cols) { c -> Cell(r, c) } })
    var status by mutableStateOf(GameStatus.PLAYING)
    var flagsUsed by mutableIntStateOf(0)
    var timeElapsed by mutableIntStateOf(0)
    
    private var timerJob: Job? = null

    init {
        startNewGame()
    }

    private fun updateLevelConfig() {
        val config = levels[currentLevelIndex]
        rows = config.rows
        cols = config.cols
        minesCount = config.minesCount
    }

    fun startNewGame() {
        stopTimer()
        updateLevelConfig()
        timeElapsed = 0
        status = GameStatus.PLAYING
        flagsUsed = 0
        val newGrid = List(rows) { r -> List(cols) { c -> Cell(r, c) } }
        
        // Place mines
        var placedMines = 0
        while (placedMines < minesCount) {
            val r = Random.nextInt(rows)
            val c = Random.nextInt(cols)
            if (!newGrid[r][c].isMine) {
                newGrid[r][c].isMine = true
                placedMines++
            }
        }

        // Calculate adjacent mines
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (!newGrid[r][c].isMine) {
                    newGrid[r][c].adjacentMines = countAdjacentMines(newGrid, r, c)
                }
            }
        }
        grid = newGrid
    }

    private fun countAdjacentMines(grid: List<List<Cell>>, r: Int, c: Int): Int {
        var count = 0
        for (dr in -1..1) {
            for (dc in -1..1) {
                val nr = r + dr
                val nc = c + dc
                if (nr in 0 until rows && nc in 0 until cols && grid[nr][nc].isMine) {
                    count++
                }
            }
        }
        return count
    }

    private fun startTimer() {
        if (timerJob != null) return
        timerJob = viewModelScope.launch {
            while (status == GameStatus.PLAYING) {
                delay(1000)
                if (timeElapsed < 999) {
                    timeElapsed++
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun onCellClick(row: Int, col: Int) {
        if (status != GameStatus.PLAYING || grid[row][col].isRevealed || grid[row][col].isFlagged) return

        if (timeElapsed == 0 && !isAnyRevealed()) {
            startTimer()
        }

        val newGrid = grid.map { it.map { cell -> cell.copy() } }
        revealCell(newGrid, row, col)
        
        if (newGrid[row][col].isMine) {
            status = GameStatus.LOST
            stopTimer()
            revealAllMines(newGrid)
        } else if (checkWin(newGrid)) {
            status = GameStatus.WON
            stopTimer()
            viewModelScope.launch {
                delay(1500) // Small delay to let user see the win
                if (currentLevelIndex < levels.size - 1) {
                    currentLevelIndex++
                    startNewGame()
                }
            }
        }
        
        grid = newGrid
    }

    private fun isAnyRevealed(): Boolean {
        return grid.any { row -> row.any { it.isRevealed } }
    }

    fun onCellLongClick(row: Int, col: Int) {
        if (status != GameStatus.PLAYING || grid[row][col].isRevealed) return

        val newGrid = grid.map { it.map { cell -> cell.copy() } }
        val cell = newGrid[row][col]
        cell.isFlagged = !cell.isFlagged
        flagsUsed += if (cell.isFlagged) 1 else -1
        grid = newGrid
    }

    private fun revealCell(grid: List<List<Cell>>, r: Int, c: Int) {
        val cell = grid[r][c]
        if (cell.isRevealed || cell.isFlagged) return
        
        cell.isRevealed = true
        
        if (cell.adjacentMines == 0 && !cell.isMine) {
            for (dr in -1..1) {
                for (dc in -1..1) {
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until rows && nc in 0 until cols) {
                        revealCell(grid, nr, nc)
                    }
                }
            }
        }
    }

    private fun revealAllMines(grid: List<List<Cell>>) {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (grid[r][c].isMine) {
                    grid[r][c].isRevealed = true
                }
            }
        }
    }

    private fun checkWin(grid: List<List<Cell>>): Boolean {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (!grid[r][c].isMine && !grid[r][c].isRevealed) {
                    return false
                }
            }
        }
        return true
    }
}
