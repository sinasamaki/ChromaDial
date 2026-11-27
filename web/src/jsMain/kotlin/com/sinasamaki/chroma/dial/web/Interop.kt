package com.sinasamaki.chroma.dial.web

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import org.w3c.dom.HTMLElement

private fun dispatchReady(name: String) {
    js("(function (n) { window.dispatchEvent(new CustomEvent('chromadial-ready', { detail: n })); })")(name)
}

private fun backgroundBehind(host: HTMLElement): String = js(
    "(function (host) { var n = host.parentElement; while (n) { var c = getComputedStyle(n).backgroundColor; if (c && c !== 'transparent' && !/rgba\\([^)]*,\\s*0\\)$/.test(c)) return c; n = n.parentElement; } return getComputedStyle(document.documentElement).backgroundColor; })"
)(host) as String

private fun parseCssColor(css: String): Color {
    val parts = css.substringAfter('(').substringBefore(')').split(',').map { it.trim().toFloatOrNull() ?: 0f }
    if (parts.size < 3) return Color.Transparent
    return Color(parts[0] / 255f, parts[1] / 255f, parts[2] / 255f, parts.getOrElse(3) { 1f })
}

@Composable
internal fun rememberBackgroundBehind(host: HTMLElement): Color {
    var color by remember(host) { mutableStateOf(parseCssColor(backgroundBehind(host))) }
    LaunchedEffect(host) {
        while (true) {
            delay(250)
            color = parseCssColor(backgroundBehind(host))
        }
    }
    return color
}

@Composable
internal fun rememberVisibleSize(host: HTMLElement): IntSize {
    val density = LocalDensity.current.density
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(host) {
        while (true) {
            withFrameNanos { }
            val clip = host.parentElement as? HTMLElement ?: host
            val next = IntSize((clip.clientWidth * density).toInt(), (clip.clientHeight * density).toInt())
            if (next != size) size = next
        }
    }
    return size
}

internal fun dropComposeWindowResizeListeners() { js(
    "(function () { if (!window.__chromadialAdd) { window.__chromadialAdd = window.addEventListener; window.addEventListener = function (t, f, o) { if (t === 'resize' && /chromadial-web/.test(new Error().stack || '')) return; return window.__chromadialAdd.call(this, t, f, o); }; } })"
)() }

internal fun restoreWindowListeners() {
    js("(function () { if (window.__chromadialAdd) { window.addEventListener = window.__chromadialAdd; window.__chromadialAdd = null; } })")()
}

@Composable
internal fun ReadySignal(name: String, onReady: () -> Unit) {
    LaunchedEffect(name) {
        repeat(2) { withFrameNanos { } }
        onReady()
        dispatchReady(name)
    }
}
