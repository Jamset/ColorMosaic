package com.jamset.colormosaic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF253831)
private val Paper = Color(0xFFF5F3E9)
private val Tile = Color(0xFFE5EADC)
private val Accent = Color(0xFF315D4C)
private val pigments = listOf(
    Color(0xFFD96557), Color(0xFFEAB54B), Color(0xFF4B9C87), Color(0xFF5B79BA),
    Color(0xFF9A79B2), Color(0xFFB8577E), Color(0xFF867145), Color(0xFF3C485D),
)
private val colorNames = listOf("Mercan", "Bal", "Yeşil", "Mavi", "Leylak", "Pembe", "Toprak", "Lacivert")

class MainActivity : ComponentActivity() {
    private val model by lazy { GameProgress.get(application) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Accent, onSurface = Ink)) {
                Surface(color = Paper, modifier = Modifier.fillMaxSize()) {
                    val game = model.game
                    if (game == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        GameScreen(game, model.storageError, model::update)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameScreen(game: Mosaic, storageError: Boolean, update: (Mosaic) -> Unit) {
    var selectedColor by remember(game.level) { mutableIntStateOf(HOLE) }
    var fromBox by remember(game.level) { mutableStateOf(false) }
    var tool by remember(game.level) { mutableStateOf(Tool.NONE) }
    var tip by remember(game.level) { mutableStateOf("Bir taşa dokun. Aynı renkteki bitişik taşlar tepsiye gelir.") }
    var showBox by remember(game.level) { mutableStateOf(false) }
    var showRestart by remember { mutableStateOf(false) }
    val target = remember(game.level) { game.target }
    val total = target.count { it >= 0 }
    val locked = target.indices.count { target[it] >= 0 && game.board[it] == target[it] }

    fun tap(index: Int) {
        val color = game.board[index]
        val next = when {
            tool == Tool.MAGNET -> game.magnet(index)
            tool == Tool.HAMMER -> game.hammer(index)
            color == HOLE -> game.place(index, selectedColor, fromBox)
            else -> game.lift(index)
        }
        tip = when {
            tool == Tool.MAGNET && next != game -> "Doğru renk yerine oturdu."
            tool == Tool.HAMMER && next != game -> "Taşlar saklama kutusuna gitti."
            tool == Tool.MAGNET -> "Mıknatıs için yanlış renkli veya boş bir piksel seç."
            tool == Tool.HAMMER -> "Çekiç için yanlış renkli bir taş seç."
            color == HOLE && next == game -> "Tepsiden veya kutudan bu boşluğun rengini seç."
            color == HOLE -> "Doğru yere oturan taşlar kilitlendi."
            color == target[index] -> "Bu taş doğru yerinde ve kilitli."
            next == game -> "Tepsi dolu. Bir rengi yerine koy veya süpür."
            else -> "Taşları yerleştirmek için aynı renkteki boşluğa dokun."
        }
        if (next == game) return
        if (tool != Tool.NONE) {
            tool = Tool.NONE
        } else if (color >= 0) {
            selectedColor = color
            fromBox = false
        }
        val source = if (fromBox) next.box else next.tray
        if (selectedColor !in source) selectedColor = HOLE
        update(next)
    }

    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("ColorMosaic", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("Bölüm ${game.level}  ·  ${game.size} × ${game.size}", color = Accent)
                }
                OutlinedButton(onClick = { showBox = true }) { Text("Kutu ${game.box.size}") }
            }
            LinearProgressIndicator(progress = { locked.toFloat() / total }, modifier = Modifier.fillMaxWidth())
            Text("$locked / $total piksel yerinde", style = MaterialTheme.typography.labelLarge, color = Accent)
            MosaicBoard(game.board, target, game.size, ::tap)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Tepsi", fontWeight = FontWeight.Bold, color = Ink)
                Text("${game.tray.size} / ${game.capacity}", color = Accent)
            }
            Row(
                Modifier.fillMaxWidth().background(Tile, RoundedCornerShape(14.dp)).padding(7.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                repeat(game.capacity) { slot ->
                    val color = game.tray.getOrNull(slot)
                    val active = color != null && !fromBox && selectedColor == color
                    val shape = RoundedCornerShape(5.dp)
                    val slotModifier = Modifier.weight(1f).aspectRatio(1f)
                        .background(color?.let(pigments::get) ?: Color(0xFFC8D3C2), shape)
                        .border(if (active) 2.dp else 1.dp, if (active) Ink else Color(0xFFACBEAC), shape)
                        .semantics { contentDescription = color?.let(colorNames::get) ?: "Boş delik" }
                    Box(if (color == null) slotModifier else slotModifier.clickable {
                        tool = Tool.NONE
                        selectedColor = color
                        fromBox = false
                        tip = "${colorNames[color]} taşı seçildi. Aynı renkteki boşluğa dokun."
                    })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolButton("🔩", "Vida", if (game.extraSlots == 1) "+1 açık" else "${game.screws} hak", Modifier.weight(1f)) {
                    val next = game.addSlot()
                    tip = when {
                        next != game -> "Tepsiye bir delik eklendi."
                        game.extraSlots == 1 -> "Bu bölümün ek deliği zaten açık."
                        else -> "Her 2 bölüm kazanımında 1 vida kazanırsın."
                    }
                    update(next)
                }
                ToolButton("🧲", "Mıknatıs", "${game.magnets} hak", Modifier.weight(1f), tool == Tool.MAGNET) {
                    if (game.magnets > 0) tool = if (tool == Tool.MAGNET) Tool.NONE else Tool.MAGNET
                    tip = when {
                        tool == Tool.MAGNET -> "Düzeltmek istediğin piksele dokun."
                        game.magnets > 0 -> "Mıknatıs seçimi iptal edildi."
                        else -> "Her 3 bölüm kazanımında 1 mıknatıs kazanırsın."
                    }
                }
                ToolButton("🧹", "Süpür", if (game.sweeps == 0 && game.level < 5) "Bölüm 5" else "${game.sweeps} hak", Modifier.weight(1f)) {
                    val next = game.sweep()
                    tip = when {
                        next != game -> "Tepsideki taşlar kutuya taşındı."
                        game.sweeps == 0 && game.level < 5 -> "Yeni süpürme hakkı, 5. bölümden itibaren her galibiyette gelir."
                        game.sweeps == 0 -> "Bir sonraki galibiyette yeni süpürme hakkı gelir."
                        else -> "Süpürmek için tepsinin tamamen dolması gerekiyor."
                    }
                    if (next != game) {
                        tool = Tool.NONE
                        if (!fromBox) selectedColor = HOLE
                    }
                    update(next)
                }
                ToolButton("🔨", "Çekiç", if (game.level < 5) "Bölüm 5" else "${game.hammers} hak", Modifier.weight(1f), tool == Tool.HAMMER) {
                    if (game.hammers > 0) tool = if (tool == Tool.HAMMER) Tool.NONE else Tool.HAMMER
                    tip = when {
                        tool == Tool.HAMMER -> "Yanlış renkli bir taşa dokun. En çok ${game.hammerSize} taş kutuya gider."
                        game.level < 5 -> "Çekiç 5. bölümde açılır."
                        game.hammers == 0 -> "Bu bölümün çekiç hakkı kullanıldı."
                        else -> "Çekiç seçimi iptal edildi."
                    }
                }
            }
            if (storageError) Text("İlerleme cihazda kaydedilemedi.", color = MaterialTheme.colorScheme.error)
            if (game.complete) {
                Text("Mozaik tamamlandı!", fontWeight = FontWeight.Bold, color = Ink)
                Button(onClick = { update(game.next()) }, modifier = Modifier.fillMaxWidth()) { Text("Sonraki bölüm") }
            } else {
                Text(tip, color = Ink, modifier = Modifier.heightIn(min = 42.dp))
                TextButton(onClick = { showRestart = true }) { Text("Bölümü yeniden başlat") }
            }
        }
    }

    if (showBox) {
        AlertDialog(
            onDismissRequest = { showBox = false },
            title = { Text("Saklama kutusu") },
            text = {
                if (game.box.isEmpty()) Text("Süpürülen ve çekiçle çıkarılan taşlar burada birikir.")
                else Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                    game.box.groupingBy { it }.eachCount().forEach { (color, count) ->
                        TextButton(onClick = {
                            selectedColor = color
                            fromBox = true
                            tool = Tool.NONE
                            showBox = false
                            tip = "${colorNames[color]} taşı seçildi. Aynı renkteki boşluğa dokun."
                        }) {
                            Box(Modifier.size(16.dp).background(pigments[color], RoundedCornerShape(4.dp)))
                            Spacer(Modifier.width(8.dp))
                            Text("${colorNames[color]} × $count")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBox = false }) { Text("Kapat") } },
        )
    }
    if (showRestart) {
        AlertDialog(
            onDismissRequest = { showRestart = false },
            title = { Text("Bölüm yeniden başlasın mı?") },
            text = { Text("Bu bölümde yerleştirdiğin taşlar başlangıç düzenine döner. Harcanan haklar geri gelmez.") },
            dismissButton = { TextButton(onClick = { showRestart = false }) { Text("Vazgeç") } },
            confirmButton = {
                TextButton(onClick = {
                    showRestart = false
                    selectedColor = HOLE
                    fromBox = false
                    tool = Tool.NONE
                    tip = "Bir taşa dokun. Aynı renkteki bitişik taşlar tepsiye gelir."
                    update(game.restart())
                }) { Text("Yeniden başlat") }
            },
        )
    }
}

@Composable
private fun ToolButton(icon: String, label: String, detail: String, modifier: Modifier, selected: Boolean = false, action: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier.background(if (selected) Accent else Tile, shape).clickable(onClick = action)
            .padding(vertical = 9.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(icon, fontSize = 19.sp)
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (selected) Color.White else Ink)
        Text(detail, fontSize = 11.sp, color = if (selected) Color.White else Accent)
    }
}

@Composable
private fun MosaicBoard(board: List<Int>, target: List<Int>, width: Int, onTap: (Int) -> Unit) {
    val latestTap by rememberUpdatedState(onTap)
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(1f).background(Color(0xFFEDF0E3), RoundedCornerShape(22.dp))
            .padding(12.dp)
            .semantics { contentDescription = "Piksel mozaiği, $width satır ve sütun" }
            .pointerInput(width, target) {
                detectTapGestures { offset ->
                    val cell = size.width.toFloat() / width
                    val column = (offset.x / cell).toInt()
                    val row = (offset.y / cell).toInt()
                    if (offset.x >= 0 && offset.y >= 0 && column in 0 until width && row in 0 until width) {
                        val index = row * width + column
                        if (target[index] >= 0) latestTap(index)
                    }
                }
            },
    ) {
        val cell = size.width / width
        for (index in target.indices) {
            val expected = target[index]
            if (expected < 0) continue
            val actual = board[index]
            val x = (index % width) * cell
            val y = (index / width) * cell
            val edge = cell * 0.08f
            val side = cell - edge * 2
            val origin = Offset(x + edge, y + edge)
            val radius = CornerRadius(side * 0.23f)
            val color = pigments[if (actual == HOLE) expected else actual]
            val fill = if (actual == HOLE) lerp(color, Paper, 0.40f) else color
            drawRoundRect(lerp(fill, Ink, 0.27f), origin, Size(side, side), radius)
            drawRoundRect(fill, origin + Offset(edge / 2, if (actual == HOLE) edge else 0f),
                Size(side - edge, side - edge), radius)
            if (actual >= 0) {
                drawRoundRect(lerp(fill, Color.White, 0.28f), origin + Offset(side * 0.22f, side * 0.13f),
                    Size(side * 0.48f, side * 0.14f), CornerRadius(side * 0.08f))
                if (actual == expected) {
                    drawCircle(lerp(fill, Ink, 0.50f), side * 0.09f, origin + Offset(side * 0.5f, side * 0.63f))
                }
            }
        }
    }
}
