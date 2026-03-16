package com.example.keyfinder

import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class KeyRecord(
    val index: Int,
    val action: String,
    val keyCode: Int,
    val keyName: String,
    val character: String,
    val scanCode: Int,
    val metaState: Int,
    val deviceName: String,
    val combo: String,       // e.g. "Ctrl+Shift+I" or just "ENTER"
    val tabChar: Boolean,    // true if unicode char == \t regardless of keycode
)

class MainActivity : ComponentActivity() {

    private val keyLog = mutableStateListOf<KeyRecord>()
    private val everPressed = mutableStateListOf<String>()  // unique key names
    private val everCombos = mutableStateListOf<String>()   // unique combos
    private val currentlyPressed = mutableStateOf<KeyRecord?>(null)
    private var eventCounter = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KeyFinderScreen(
                currentKey = currentlyPressed.value,
                log = keyLog,
                everPressed = everPressed,
                everCombos = everCombos,
            )
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
        if (event != null) {
            val action = when (event.action) {
                KeyEvent.ACTION_DOWN -> "DOWN"
                KeyEvent.ACTION_UP -> "UP"
                KeyEvent.ACTION_MULTIPLE -> "MULTI"
                else -> "?"
            }
            recordKey(action, event)
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun buildComboString(event: KeyEvent): String {
        val parts = mutableListOf<String>()
        val meta = event.metaState
        if (meta and KeyEvent.META_CTRL_ON != 0) parts.add("Ctrl")
        if (meta and KeyEvent.META_ALT_ON != 0) parts.add("Alt")
        if (meta and KeyEvent.META_SHIFT_ON != 0) parts.add("Shift")
        if (meta and KeyEvent.META_META_ON != 0) parts.add("Meta")
        if (meta and KeyEvent.META_CAPS_LOCK_ON != 0) parts.add("CapsLk")
        if (meta and KeyEvent.META_FUNCTION_ON != 0) parts.add("Fn")

        val keyName = KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
        // Don't repeat modifier name if the key IS the modifier
        val isModifierKey = event.keyCode in listOf(
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT,
            KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT,
            KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT,
            KeyEvent.KEYCODE_META_LEFT, KeyEvent.KEYCODE_META_RIGHT,
            KeyEvent.KEYCODE_CAPS_LOCK, KeyEvent.KEYCODE_FUNCTION,
        )
        if (!isModifierKey) {
            parts.add(keyName)
        } else if (parts.isEmpty()) {
            parts.add(keyName)
        }
        return parts.joinToString("+")
    }

    private fun recordKey(action: String, event: KeyEvent) {
        val keyName = KeyEvent.keyCodeToString(event.keyCode)
        val unicodeChar = event.unicodeChar
        val isTabChar = unicodeChar == '\t'.code

        val charRepr = if (unicodeChar > 0) {
            val ch = unicodeChar.toChar()
            when {
                ch == '\t' -> "\\t (TAB!)"
                ch == '\n' -> "\\n"
                ch == ' ' -> "SPACE"
                ch.isISOControl() -> "ctrl-${(ch.code + 64).toChar()}"
                else -> "'$ch'"
            }
        } else {
            "-"
        }

        val combo = buildComboString(event)

        val record = KeyRecord(
            index = eventCounter++,
            action = action,
            keyCode = event.keyCode,
            keyName = keyName,
            character = charRepr,
            scanCode = event.scanCode,
            metaState = event.metaState,
            deviceName = event.device?.name ?: "unknown",
            combo = combo,
            tabChar = isTabChar,
        )

        Log.d("KeyFinder", "$action $combo code=${event.keyCode} scan=${event.scanCode} char=$charRepr meta=0x${event.metaState.toString(16)}")

        if (action == "DOWN") {
            keyLog.add(0, record)
            while (keyLog.size > 200) keyLog.removeAt(keyLog.lastIndex)

            if (keyName !in everPressed) {
                everPressed.add(keyName)
            }
            if (combo !in everCombos) {
                everCombos.add(combo)
            }
        }

        currentlyPressed.value = if (action == "DOWN") record else null
    }
}

val Green = Color(0xFF00FF00)
val DimGreen = Color(0xFF00AA00)
val DarkGreen = Color(0xFF005500)
val BrightYellow = Color(0xFFFFFF00)
val BrightCyan = Color(0xFF00FFFF)
val Black = Color.Black
val Mono = FontFamily.Monospace

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyFinderScreen(
    currentKey: KeyRecord?,
    log: List<KeyRecord>,
    everPressed: List<String>,
    everCombos: List<String>,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .padding(12.dp),
    ) {
        // Title
        Text(
            text = "KEY FINDER",
            color = Green,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = Mono,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Current key display
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, if (currentKey != null) Green else DarkGreen)
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (currentKey != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Show combo prominently
                    Text(
                        text = currentKey.combo,
                        color = if (currentKey.tabChar) BrightYellow else Green,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = Mono,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row {
                        Label("code", "${currentKey.keyCode}")
                        Spacer(Modifier.width(8.dp))
                        Label("scan", "${currentKey.scanCode}")
                        Spacer(Modifier.width(8.dp))
                        Label("char", currentKey.character)
                    }
                    Row {
                        Label("meta", "0x${currentKey.metaState.toString(16)}")
                        Spacer(Modifier.width(8.dp))
                        Label("dev", currentKey.deviceName)
                    }
                }
            } else {
                Text(
                    text = "Press any key...",
                    color = DarkGreen,
                    fontSize = 18.sp,
                    fontFamily = Mono,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // TAB detection banner
        val tabKeyFound = everPressed.any { it == "KEYCODE_TAB" }
        val tabCharFound = log.any { it.tabChar }
        val found = tabKeyFound || tabCharFound
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (found) Color(0xFF003300) else Color.Transparent)
                .border(1.dp, if (found) Green else DarkGreen)
                .padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when {
                    tabKeyFound -> "TAB KEY FOUND!"
                    tabCharFound -> "TAB CHAR (\\t) detected via combo!"
                    else -> "TAB not yet detected"
                },
                color = if (found) BrightYellow else DarkGreen,
                fontSize = 14.sp,
                fontWeight = if (found) FontWeight.Bold else FontWeight.Normal,
                fontFamily = Mono,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Unique combos ever pressed
        Text(
            text = "Unique combos (${everCombos.size}):",
            color = BrightCyan,
            fontSize = 11.sp,
            fontFamily = Mono,
        )
        Spacer(modifier = Modifier.height(3.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            for (combo in everCombos) {
                val isTab = combo.contains("TAB", ignoreCase = true)
                val hasModifier = combo.contains("+")
                Text(
                    text = combo,
                    color = when {
                        isTab -> BrightYellow
                        hasModifier -> BrightCyan
                        else -> Green
                    },
                    fontSize = 9.sp,
                    fontFamily = Mono,
                    modifier = Modifier
                        .background(
                            when {
                                isTab -> Color(0xFF333300)
                                hasModifier -> Color(0xFF002233)
                                else -> Color(0xFF001A00)
                            }
                        )
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Event log
        Text(
            text = "Event log:",
            color = DimGreen,
            fontSize = 11.sp,
            fontFamily = Mono,
        )
        Spacer(modifier = Modifier.height(3.dp))

        val listState = rememberLazyListState()
        LaunchedEffect(log.size) {
            if (log.isNotEmpty()) listState.scrollToItem(0)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            items(log, key = { it.index }) { record ->
                val isTab = record.keyName == "KEYCODE_TAB" || record.tabChar
                Text(
                    text = "${record.index}: ${record.combo}  scan=${record.scanCode}  ${record.character}",
                    color = when {
                        isTab -> BrightYellow
                        record.combo.contains("+") -> BrightCyan
                        else -> Green
                    },
                    fontSize = 10.sp,
                    fontFamily = Mono,
                    modifier = Modifier.padding(vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
fun Label(label: String, value: String) {
    Row {
        Text(
            text = "$label:",
            color = DimGreen,
            fontSize = 11.sp,
            fontFamily = Mono,
        )
        Text(
            text = value,
            color = Green,
            fontSize = 11.sp,
            fontFamily = Mono,
            modifier = Modifier.padding(start = 3.dp),
        )
    }
}
