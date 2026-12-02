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

/** Calls [onResize] with the element's client size now and whenever it changes. */
private fun observeSize(element: HTMLElement, onResize: (Int, Int) -> Unit): Unit = js(
    "(function (el, cb) { cb(el.clientWidth, el.clientHeight); new ResizeObserver(function () { cb(el.clientWidth, el.clientHeight); }).observe(el); })"
)(element, onResize)

/** Calls [onChange] whenever [element] comes within [margin] of the viewport or leaves it. */
private fun observeOnScreen(element: HTMLElement, margin: String, onChange: (Boolean) -> Unit): Unit = js(
    "(function (el, m, cb) { new IntersectionObserver(function (es) { cb(es[es.length - 1].isIntersecting); }, { rootMargin: m }).observe(el); })"
)(element, margin, onChange)

/** Runs [action] once, the first time [element] comes within 400px of the viewport. */
internal fun whenNearViewport(element: HTMLElement, action: () -> Unit) {
    var done = false
    observeOnScreen(element, "400px") { near -> if (near && !done) { done = true; action() } }
}

/**
 * The size of the host's parent (the clip that follows the page layout), in pixels. Read with a
 * ResizeObserver: it doesn't touch window resize events (see the WebKit note in CLAUDE.md) and,
 * unlike polling every frame, it leaves Compose idle when nothing moves.
 */
@Composable
internal fun rememberVisibleSize(host: HTMLElement): IntSize {
    val density = LocalDensity.current.density
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(host) {
        val clip = host.parentElement as? HTMLElement ?: host
        observeSize(clip) { w, h -> size = IntSize((w * density).toInt(), (h * density).toInt()) }
    }
    return size
}

/** Whether the host is on screen, so idle demo motion can stop while nobody can see it. */
@Composable
internal fun rememberOnScreen(host: HTMLElement): Boolean {
    var onScreen by remember { mutableStateOf(true) }
    LaunchedEffect(host) { observeOnScreen(host, "0px") { onScreen = it } }
    return onScreen
}

internal fun dropComposeWindowResizeListeners() { js(
    "(function () { if (!window.__chromadialAdd) { window.__chromadialAdd = window.addEventListener; window.addEventListener = function (t, f, o) { if (t === 'resize' && /chromadial-web/.test(new Error().stack || '')) return; return window.__chromadialAdd.call(this, t, f, o); }; } })"
)() }

@Composable
internal fun ReadySignal(name: String, onReady: () -> Unit) {
    LaunchedEffect(name) {
        repeat(2) { withFrameNanos { } }
        onReady()
        dispatchReady(name)
    }
}
