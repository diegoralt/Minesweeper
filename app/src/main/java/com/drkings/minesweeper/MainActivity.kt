package com.drkings.minesweeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.drkings.minesweeper.ui.theme.MinesweeperTheme

private const val NUM_OF_ROWS = 20
private const val NUM_OF_COLUMNS = 10
private const val NUM_OF_POTHOLES = 10
private const val FLAG = "F"

class MainActivity : ComponentActivity() {
    private var rowsOfBoxes = arrayOf<Array<Box>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MinesweeperTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(
                        Modifier
                            .padding(innerPadding)
                            .fillMaxSize()
                    ) {
                        reset()
                    }
                }
            }
        }
    }

    @Composable
    private fun reset() {
        setupBoxes()
        setupGrid()
    }

    private fun setupBoxes() {
        val boxes = (0 until NUM_OF_ROWS * NUM_OF_COLUMNS)
            .map { Box(isPothole = it < NUM_OF_POTHOLES) }
            .shuffled()

        rowsOfBoxes = arrayOf()
        boxes.chunked(NUM_OF_COLUMNS).forEach { row ->
            rowsOfBoxes += row.toTypedArray()
        }
    }

    @Composable
    private fun setupGrid() {
        val clickedCells = remember { mutableStateOf(setOf<CellCoordinate>()) }
        val flaggedCells = remember { mutableStateOf(setOf<CellCoordinate>()) }
        val isGameOver = remember { mutableStateOf(false) }
        val isWin = remember { mutableStateOf(false) }
        val shouldReset = remember { mutableStateOf(false) }

        if (shouldReset.value) {
            shouldReset.value = false
            clickedCells.value = setOf()
            flaggedCells.value = setOf()
            rowsOfBoxes = arrayOf()
            reset()
        } else {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                repeat(NUM_OF_COLUMNS) { col ->
                    Column(
                        Modifier
                            .fillMaxHeight()
                            .weight(1f)
                    ) {
                        repeat(NUM_OF_ROWS) { row ->
                            val coordinate = CellCoordinate(row, col)
                            val box = rowsOfBoxes[row][col]
                            val isClicked = coordinate in clickedCells.value
                            val isFlagged = coordinate in flaggedCells.value

                            val onCellClick = {
                                if (!isFlagged && !isClicked) {
                                    clickedCells.value += coordinate
                                    if (box.isPothole) {
                                        isGameOver.value = true
                                    } else {
                                        val (adjacentPotholeCount, adjacentCells) = countAdjacentPotholes(
                                            row,
                                            col
                                        )
                                        box.text = adjacentPotholeCount.toString()

                                        if (adjacentPotholeCount == 0) {
                                            val revealableCells =
                                                adjacentCells.filterNot { it in flaggedCells.value }
                                            clickedCells.value += revealableCells
                                            revealAdjacentCells(revealableCells.toSet())
                                        }
                                    }
                                    isWin.value = isAllCellsWithoutPotholes(clickedCells.value)
                                }
                            }

                            val onCellLongClick = {
                                box.text = if (isFlagged) "" else FLAG
                                flaggedCells.value = if (isFlagged) {
                                    flaggedCells.value - coordinate
                                } else {
                                    flaggedCells.value + coordinate
                                }
                            }

                            CellComponent(
                                box = box,
                                isClicked = isClicked,
                                onCellClick = onCellClick,
                                onCellLongClick = onCellLongClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            val (title, message) = when {
                isGameOver.value -> Pair("Game Over", "You ran over a pothole!")
                isWin.value -> Pair("You Win", "You reveal all the cells without potholes!")
                else -> Pair("", "")
            }

            if (title.isNotBlank()) {
                GameOverDialog(title, message) {
                    isGameOver.value = false
                    isWin.value = false
                    shouldReset.value = true
                }
            }
        }
    }

    @Composable
    private fun CellComponent(
        box: Box,
        isClicked: Boolean,
        onCellClick: () -> Unit,
        onCellLongClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val backgroundColor = when {
            isClicked && box.isPothole -> Color.Red
            isClicked -> Color.Gray
            else -> Color.White
        }

        Box(
            modifier
                .fillMaxSize()
                .border(BorderStroke(1.dp, Color.Black))
                .background(backgroundColor)
                .combinedClickable(onClick = onCellClick, onLongClick = onCellLongClick),
            contentAlignment = Alignment.Center
        ) {
            Text(box.text, textAlign = TextAlign.Center)
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun GameOverDialog(title: String, message: String, onReset: () -> Unit) {
        BasicAlertDialog(onDismissRequest = onReset) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(2.dp)
                    )
                    .padding(24.dp)
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(message)
                Spacer(Modifier.height(24.dp))
                Button(
                    modifier = Modifier.align(Alignment.End),
                    onClick = onReset
                ) {
                    Text("Reset")
                }
            }
        }
    }

    private fun countAdjacentPotholes(row: Int, col: Int): Pair<Int, Set<CellCoordinate>> {
        val adjacentCells = getAdjacentCells(row, col)
        val potholeCount = adjacentCells.count { (r, c) ->
            rowsOfBoxes[r][c].isPothole
        }
        return potholeCount to adjacentCells
    }

    private fun getAdjacentCells(row: Int, col: Int): Set<CellCoordinate> {
        val rowRange = (maxOf(0, row - 1)..minOf(NUM_OF_ROWS - 1, row + 1))
        val colRange = (maxOf(0, col - 1)..minOf(NUM_OF_COLUMNS - 1, col + 1))

        return buildSet {
            for (r in rowRange) {
                for (c in colRange) {
                    if (r != row || c != col) {
                        add(CellCoordinate(r, c))
                    }
                }
            }
        }
    }

    private fun revealAdjacentCells(adjacentCells: Set<CellCoordinate>) {
        adjacentCells.forEach { (row, col) ->
            val box = rowsOfBoxes[row][col]
            val (potholeCount, _) = countAdjacentPotholes(row, col)
            box.text = potholeCount.toString()
        }
    }

    private fun isAllCellsWithoutPotholes(coordinates: Set<CellCoordinate>): Boolean {
        val cellWithoutPothole = (NUM_OF_ROWS * NUM_OF_COLUMNS) - NUM_OF_POTHOLES
        return coordinates.size >= cellWithoutPothole
    }
}

data class Box(val isPothole: Boolean, var text: String = "")

data class CellCoordinate(val row: Int, val col: Int)
