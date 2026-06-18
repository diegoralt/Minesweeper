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
import java.util.LinkedList
import kotlin.collections.minus
import kotlin.collections.plus

private const val NUM_OF_ROWS = 20
private const val NUM_OF_COLUMNS = 10
private const val NUM_OF_POTHOLES = 10
private const val FLAG = "F"
private const val NOT_FLAG = ""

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
        setUpBoxes()
        setUpGrid()
    }

    private fun setUpBoxes() {
        val list = LinkedList<Box>()
        for (i in 0 until NUM_OF_ROWS * NUM_OF_COLUMNS) {
            list.push(Box(i < NUM_OF_POTHOLES))
        }
        list.shuffle()

        rowsOfBoxes = arrayOf()
        for (row in 0 until NUM_OF_ROWS) {
            var colArray = arrayOf<Box>()
            for (col in 0 until NUM_OF_COLUMNS) {
                colArray += list.pop()
            }
            rowsOfBoxes += colArray
        }
    }

    @Composable
    private fun setUpGrid() {
        val clickedCells = remember { mutableStateOf(setOf<Pair<Int, Int>>()) }
        val longClickedCells = remember { mutableStateOf(setOf<Pair<Int, Int>>()) }
        val isGameOver = remember { mutableStateOf(false) }
        val isResetGame = remember { mutableStateOf(false) }

        if (isResetGame.value) {
            isResetGame.value = false
            clickedCells.value = setOf()
            longClickedCells.value = setOf()
            reset()
        } else {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                for (col in 0 until NUM_OF_COLUMNS) {
                    Column(
                        Modifier
                            .fillMaxHeight()
                            .weight(1f)
                    ) {
                        for (row in 0 until NUM_OF_ROWS) {
                            val box = rowsOfBoxes[row][col]
                            val itemKey = Pair(row, col)
                            val isClicked = itemKey in clickedCells.value
                            val isLongClicked = itemKey in longClickedCells.value

                            val onItemClick = {
                                if (!isLongClicked) {
                                    if (box.isPothole) {
                                        isGameOver.value = true
                                    } else {
                                        clickedCells.value += Pair(row, col)
                                        val adjacentPothole = searchAdjacentPothole(row, col)
                                        box.text = adjacentPothole.first.toString()

                                        if (adjacentPothole.first == 0) {
                                            clickedCells.value += adjacentPothole.second
                                            openAdjacentBox(adjacentPothole.second)
                                        }
                                    }
                                }
                            }

                            val onLongItemClick: () -> Unit = {
                                box.text = if (isLongClicked) NOT_FLAG else FLAG
                                if (isLongClicked) {
                                    longClickedCells.value -= Pair(row, col)
                                } else {
                                    longClickedCells.value += Pair(row, col)
                                }
                            }

                            boxItem(
                                box,
                                isClicked,
                                onItemClick,
                                onLongItemClick,
                                Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (isGameOver.value) {
                gameOver {
                    isGameOver.value = false
                    isResetGame.value = true
                }
            }
        }
    }

    @Composable
    private fun boxItem(
        box: Box,
        isClicked: Boolean,
        onItemClick: () -> Unit,
        onLongItemClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val bgColor = getBackgroundColor(isClicked, box.isPothole)

        Box(
            modifier
                .fillMaxSize()
                .border(BorderStroke(1.dp, Color.Black))
                .background(bgColor)
                .combinedClickable(onClick = onItemClick, onLongClick = onLongItemClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                box.text,
                textAlign = TextAlign.Center
            )
        }
    }

    private fun getBackgroundColor(isClicked: Boolean, isPothole: Boolean): Color {
        return when {
            isClicked -> Color.Gray
            isClicked && isPothole -> Color.Red
            else -> Color.White
        }
    }

    private fun searchAdjacentPothole(row: Int, col: Int): Pair<Int, Set<Pair<Int, Int>>> {
        val rowFirst = maxOf(0, row - 1)
        val rowLast = minOf(NUM_OF_ROWS, row + 2)
        val colFirst = maxOf(0, col - 1)
        val colLast = minOf(NUM_OF_COLUMNS, col + 2)
        val adjacentList = mutableSetOf<Pair<Int, Int>>()
        var adjacentPothole = 0

        for (rowIndex in rowFirst until rowLast) {
            for (colIndex in colFirst until colLast) {
                if (rowIndex == row && colIndex == col) continue
                if (rowsOfBoxes[rowIndex][colIndex].isPothole) adjacentPothole += 1
                adjacentList += Pair(rowIndex, colIndex)
            }
        }

        return Pair(adjacentPothole, adjacentList)
    }

    private fun openAdjacentBox(adjacentList: Set<Pair<Int, Int>>) {
        adjacentList.forEach { pair ->
            val box = rowsOfBoxes[pair.first][pair.second]
            box.text = searchAdjacentPothole(pair.first, pair.second).first.toString()
            rowsOfBoxes[pair.first][pair.second] = box
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun gameOver(updateGameOverState: () -> Unit) {
        BasicAlertDialog(
            onDismissRequest = updateGameOverState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(2.dp)
                    )
                    .padding(24.dp)
            ) {
                Text("Game Over", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text("You ran over a pothole!")
                Spacer(Modifier.height(24.dp))
                Button(
                    modifier = Modifier.align(Alignment.End),
                    onClick = updateGameOverState
                ) {
                    Text("Reset")
                }
            }
        }
    }
}

data class Box(
    val isPothole: Boolean,
    var text: String = ""
)
