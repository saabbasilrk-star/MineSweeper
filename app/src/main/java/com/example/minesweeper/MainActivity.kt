package com.example.minesweeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.minesweeper.ui.theme.MineSweeperTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MineSweeperTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFC0C0C0)
                ) {
                    MinesweeperGame()
                }
            }
        }
    }
}

@Composable
fun MinesweeperGame(viewModel: MinesweeperViewModel = viewModel()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 48.dp, bottom = 16.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Outer beveled container for the whole game
        Box(
            modifier = Modifier
                .background(Color(0xFFC0C0C0))
                .drawInvertedBevel(4.dp)
                .padding(10.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Status Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawInvertedBevel(3.dp)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CounterDisplay(viewModel.minesCount - viewModel.flagsUsed)
                        
                        // Reset Button
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clickable { viewModel.startNewGame() }
                                .drawBevel(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (viewModel.status) {
                                    GameStatus.PLAYING -> "🙂"
                                    GameStatus.WON -> "😎"
                                    GameStatus.LOST -> "😵"
                                },
                                fontSize = 24.sp
                            )
                        }

                        CounterDisplay(viewModel.timeElapsed)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Game Grid Container
                Box(
                    modifier = Modifier
                        .drawInvertedBevel(3.dp)
                ) {
                    Column {
                        for (r in 0 until viewModel.rows) {
                            Row {
                                for (c in 0 until viewModel.cols) {
                                    MinesweeperCell(
                                        cell = viewModel.grid[r][c],
                                        onClick = { viewModel.onCellClick(r, c) },
                                        onLongClick = { viewModel.onCellLongClick(r, c) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CounterDisplay(count: Int) {
    Box(
        modifier = Modifier
            .background(Color.Black)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .border(1.dp, Color.Gray)
    ) {
        Text(
            text = String.format(Locale.US, "%03d", count.coerceIn(0, 999)),
            color = Color.Red,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}

@Composable
fun MinesweeperCell(cell: Cell, onClick: () -> Unit, onLongClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() }
                )
            }
            .background(Color(0xFFC0C0C0))
            .then(
                if (cell.isRevealed) {
                    if (cell.isMine) {
                         Modifier.background(if (cell.isFlagged) Color(0xFFC0C0C0) else Color.Red).border(0.5.dp, Color.Gray)
                    } else {
                        Modifier.border(0.5.dp, Color.Gray)
                    }
                } else {
                    Modifier.drawBevel(2.dp)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (cell.isRevealed) {
            if (cell.isMine) {
                Text("💣", fontSize = 16.sp)
            } else if (cell.adjacentMines > 0) {
                Text(
                    text = cell.adjacentMines.toString(),
                    color = getNumberColor(cell.adjacentMines),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        } else if (cell.isFlagged) {
            Text("🚩", fontSize = 16.sp, color = Color.Red)
        }
    }
}

fun Modifier.drawBevel(elevation: Dp = 3.dp) = this.drawBehind {
    val size = this.size
    val strokeWidth = elevation.toPx()
    
    // Top and Left white bevel
    val lightPath = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width - strokeWidth, strokeWidth)
        lineTo(strokeWidth, strokeWidth)
        lineTo(strokeWidth, size.height - strokeWidth)
        close()
    }
    drawPath(path = lightPath, color = Color.White)

    // Bottom and Right dark gray bevel
    val darkPath = Path().apply {
        moveTo(size.width, 0f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        lineTo(strokeWidth, size.height - strokeWidth)
        lineTo(size.width - strokeWidth, size.height - strokeWidth)
        lineTo(size.width - strokeWidth, strokeWidth)
        close()
    }
    drawPath(path = darkPath, color = Color.Gray)
}

fun Modifier.drawInvertedBevel(elevation: Dp = 3.dp) = this.drawBehind {
    val size = this.size
    val strokeWidth = elevation.toPx()
    
    // Top and Left dark bevel
    val darkPath = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width - strokeWidth, strokeWidth)
        lineTo(strokeWidth, strokeWidth)
        lineTo(strokeWidth, size.height - strokeWidth)
        close()
    }
    drawPath(path = darkPath, color = Color.Gray)

    // Bottom and Right light bevel
    val lightPath = Path().apply {
        moveTo(size.width, 0f)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        lineTo(strokeWidth, size.height - strokeWidth)
        lineTo(size.width - strokeWidth, size.height - strokeWidth)
        lineTo(size.width - strokeWidth, strokeWidth)
        close()
    }
    drawPath(path = lightPath, color = Color.White)
}

fun getNumberColor(number: Int): Color {
    return when (number) {
        1 -> Color(0xFF0000FF)
        2 -> Color(0xFF008000)
        3 -> Color(0xFFFF0000)
        4 -> Color(0xFF000080)
        5 -> Color(0xFF800000)
        6 -> Color(0xFF008080)
        7 -> Color(0xFF000000)
        8 -> Color(0xFF808080)
        else -> Color.Black
    }
}
