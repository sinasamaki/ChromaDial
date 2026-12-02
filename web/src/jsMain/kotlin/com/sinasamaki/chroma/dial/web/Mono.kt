package com.sinasamaki.chroma.dial.web

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.browser.window
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.await
import kotlinx.coroutines.launch
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array

// JetBrains Mono for the code and log cards, subset to ASCII and a few symbols (about 25KB gzipped
// per weight, see resources/fonts). Until it arrives, the cards use the default monospace.

private val monoFamily = mutableStateOf<FontFamily>(FontFamily.Monospace)

/** The monospace family for code and logs: JetBrains Mono once it's loaded. */
internal val Mono: FontFamily get() = monoFamily.value

/** Fetches the font once for every visual on the page. Called from main(). */
internal fun loadMonoFont() {
    MainScope().launch {
        try {
            suspend fun bytes(name: String): ByteArray {
                val buffer: ArrayBuffer = window.fetch("/web/fonts/$name").await().arrayBuffer().await()
                return Int8Array(buffer).unsafeCast<ByteArray>()
            }
            monoFamily.value = FontFamily(
                Font("JetBrainsMono-Regular", bytes("JetBrainsMono-Regular.ttf"), FontWeight.Normal),
                Font("JetBrainsMono-Bold", bytes("JetBrainsMono-Bold.ttf"), FontWeight.Bold),
            )
        } catch (e: Throwable) {
            // Keep the default monospace.
        }
    }
}

// ─── Code ────────────────────────────────────────────────────────────────────

private val Keyword = Color(0xFFC792EA)
private val Call = Color(0xFF82AAFF)
private val Number = Color(0xFFF78C6C)
private val Str = Color(0xFFC3E88D)
private val Comment = Color(0xFF6B7280)
private val Plain = Color(0xFFD4D4D8)

private val keywords = setOf("val", "var", "fun", "true", "false", "null", "import", "suspend", "return")

/** Kotlin-ish highlighting, close to the docs' code blocks: enough for a few short lines. */
internal fun highlight(code: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < code.length) {
        val c = code[i]
        when {
            code.startsWith("//", i) -> {
                withStyle(SpanStyle(color = Comment)) { append(code.substring(i)) }
                i = code.length
            }
            c == '"' -> {
                val end = code.indexOf('"', i + 1).let { if (it < 0) code.length - 1 else it }
                withStyle(SpanStyle(color = Str)) { append(code.substring(i, end + 1)) }
                i = end + 1
            }
            c.isDigit() || (c == '-' && i + 1 < code.length && code[i + 1].isDigit() && (i == 0 || !code[i - 1].isLetterOrDigit())) -> {
                var j = i + 1
                while (j < code.length && (code[j].isLetterOrDigit() || code[j] == '.')) j++
                withStyle(SpanStyle(color = Number)) { append(code.substring(i, j)) }
                i = j
            }
            c.isLetter() || c == '_' -> {
                var j = i + 1
                while (j < code.length && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                val word = code.substring(i, j)
                val color = when {
                    word in keywords -> Keyword
                    j < code.length && code[j] == '(' -> Call
                    word.first().isUpperCase() -> Call
                    else -> Plain
                }
                withStyle(SpanStyle(color = color)) { append(word) }
                i = j
            }
            else -> {
                withStyle(SpanStyle(color = Plain)) { append(c) }
                i++
            }
        }
    }
}

/** Lines of code with live values: recomposes as whatever [lines] reads changes. */
@Composable
internal fun CodeCard(modifier: Modifier, lines: List<String>, fontSize: Int = 15) {
    Column(
        modifier
            .border(1.dp, Zinc800, RoundedCornerShape(14.dp))
            .background(Color(0xFF141414), RoundedCornerShape(14.dp))
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        for (line in lines) {
            BasicText(
                text = highlight(line),
                style = TextStyle(fontFamily = Mono, fontSize = fontSize.sp, lineHeight = (fontSize + 8).sp),
                // Code never wraps: a long line runs to the card's edge and is cut there.
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

// ─── Logs ────────────────────────────────────────────────────────────────────

/** A rolling event log. Newest line at the bottom. */
internal class EventLog(private val keep: Int = 30) {
    val lines = mutableStateListOf<String>()
    fun add(line: String) {
        if (lines.lastOrNull() == line) return
        lines.add(line)
        while (lines.size > keep) lines.removeAt(0)
    }
}

/** The last few events, the newest brightest. */
@Composable
internal fun LogCard(modifier: Modifier, log: EventLog, visible: Int = 9, title: String = "log") {
    Column(
        modifier
            .border(1.dp, Zinc800, RoundedCornerShape(14.dp))
            .background(Color(0xFF141414), RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        BasicText(title, style = TextStyle(color = Zinc500, fontFamily = Mono, fontSize = 11.sp))
        val shown = log.lines.takeLast(visible)
        for (k in 0 until visible - shown.size) BasicText(" ", style = TextStyle(fontFamily = Mono, fontSize = 14.sp, lineHeight = 22.sp))
        shown.forEachIndexed { index, line ->
            val age = shown.size - 1 - index
            val alpha = (1f - age * 0.11f).coerceAtLeast(0.25f)
            BasicText(
                text = "› $line",
                style = TextStyle(
                    color = (if (age == 0) Lime300 else Zinc300).copy(alpha = alpha),
                    fontFamily = Mono,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                ),
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}
