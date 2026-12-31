package com.example.game2048.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game2048.Direction
import com.example.game2048.GameState
import com.example.game2048.GameViewModel
import com.example.game2048.Tile
import kotlin.math.abs
import kotlin.math.max

@Composable
fun GameScreen(vm: GameViewModel = viewModel()) {
    val state by vm.state.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgBottom))),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TopBar(state)

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = vm::newGame,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)
                ) {
                    Text("بازی جدید", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = vm::undo,
                    enabled = state.canUndo,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("بازگشت ↺", fontSize = 14.sp)
                }
            }

            Spacer(Modifier.height(14.dp))

            Board(state = state, onMove = vm::move)

            Spacer(Modifier.height(14.dp))

            Text(
                text = "با کشیدن انگشت روی صفحه جابه‌جا کن",
                color = Muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }

        if (state.won && !state.keepPlaying && !state.gameOver) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = Surface,
                title = { Text("بردی! 🎉", fontWeight = FontWeight.Bold, color = TextColor) },
                text = { Text("به ۲۰۴۸ رسیدی", color = TextColor) },
                confirmButton = {
                    TextButton(onClick = vm::keepPlaying) {
                        Text("ادامه بده", color = AccentLight, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }

        if (state.gameOver) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = Surface,
                title = { Text("پایان بازی", fontWeight = FontWeight.Bold, color = TextColor) },
                text = { Text("امتیازت: ${state.score}", color = TextColor) },
                confirmButton = {
                    TextButton(onClick = vm::newGame) {
                        Text("دوباره", color = AccentLight, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    }
}

@Composable
private fun TopBar(state: GameState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "۲۰۴۸",
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                color = AccentLight
            )
            Text(
                text = "هم‌ارزش‌ها را ترکیب کن",
                color = Muted,
                fontSize = 12.sp
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScoreBox("امتیاز", state.score)
            ScoreBox("رکورد", state.best)
        }
    }
}

@Composable
private fun ScoreBox(label: String, value: Int) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Muted, fontSize = 10.sp)
        Text(value.toString(), color = TextColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Board(state: GameState, onMove: (Direction) -> Unit) {
    // تخته همیشه چپ‌به‌راست باشد تا مختصات کاشی‌ها جابه‌جا نشود
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(BoardBg)
                .pointerInput(onMove) {
                    var total = Offset.Zero
                    detectDragGestures(
                        onDragStart = { total = Offset.Zero },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            total += dragAmount
                        },
                        onDragEnd = {
                            val dx = total.x
                            val dy = total.y
                            if (max(abs(dx), abs(dy)) > 48f) {
                                if (abs(dx) > abs(dy)) {
                                    onMove(if (dx > 0) Direction.RIGHT else Direction.LEFT)
                                } else {
                                    onMove(if (dy > 0) Direction.DOWN else Direction.UP)
                                }
                            }
                        }
                    )
                }
                .padding(8.dp)
        ) {
            val gap = 8.dp
            val cell = (maxWidth - gap * 3) / 4

            // خانه‌های خالی زمینه
            for (r in 0 until 4) for (c in 0 until 4) {
                Box(
                    modifier = Modifier
                        .offset(x = (cell + gap) * c, y = (cell + gap) * r)
                        .size(cell)
                        .background(EmptyCell, RoundedCornerShape(12.dp))
                )
            }

            // کاشی‌ها
            for (tile in state.tiles) {
                key(tile.id) {
                    val x by animateDpAsState(
                        targetValue = (cell + gap) * tile.col,
                        animationSpec = tween(120),
                        label = "tile-x"
                    )
                    val y by animateDpAsState(
                        targetValue = (cell + gap) * tile.row,
                        animationSpec = tween(120),
                        label = "tile-y"
                    )
                    TileView(
                        tile = tile,
                        cell = cell,
                        modifier = Modifier
                            .offset(x = x, y = y)
                            .size(cell)
                    )
                }
            }
        }
    }
}

@Composable
private fun TileView(tile: Tile, cell: Dp, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(1f) }

    // هر بار که مقدار کاشی عوض شود (تایل جدید یا ادغام) انیمیشن جهش اجرا می‌شود
    LaunchedEffect(tile.value) {
        scale.snapTo(0.72f)
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val len = tile.value.toString().length
    val fontSize = when {
        len <= 2 -> cell.value * 0.42f
        len == 3 -> cell.value * 0.34f
        len == 4 -> cell.value * 0.27f
        else     -> cell.value * 0.22f
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .background(tileColor(tile.value), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tile.value.toString(),
            color = tileTextColor(tile.value),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun tileColor(value: Int): Color = when {
    value <= 2   -> Color(0xFF3A3352)
    value == 4   -> Color(0xFF4B4169)
    value == 8   -> Color(0xFF5B4A9E)
    value == 16  -> Color(0xFF6D4AFF)
    value == 32  -> Color(0xFF8A5CFF)
    value == 64  -> Color(0xFFA96BFF)
    value == 128 -> Color(0xFFC77BFF)
    value == 256 -> Color(0xFFE07BD4)
    value == 512 -> Color(0xFFFF7FA8)
    value == 1024 -> Color(0xFFFFB066)
    value == 2048 -> Color(0xFFFFD85C)
    else          -> Color(0xFFFFF2B0)
}

private fun tileTextColor(value: Int): Color = when {
    value <= 4  -> Color(0xFFC9C1E6)
    value <= 32 -> Color.White
    else        -> Color(0xFF20173A)
}
