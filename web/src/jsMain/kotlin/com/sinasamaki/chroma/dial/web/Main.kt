package com.sinasamaki.chroma.dial.web

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import org.w3c.dom.HTMLElement

private val visuals: Map<String, @Composable (HTMLElement) -> Unit> = mapOf(
    "hero" to { host -> HeroVisual(host) },
    "preset-material" to { host -> PresetMaterialVisual(host) },
    "preset-progress-gauge" to { host -> PresetProgressGaugeVisual(host) },
    "preset-temperature" to { host -> PresetTemperatureVisual(host) },
)

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val nodes = document.querySelectorAll("[data-chromadial]")
    val hosts = (0 until nodes.length).mapNotNull { nodes.item(it) as? HTMLElement }
    var pendingFixed = hosts.count { it.hasAttribute("data-fixed-size") }
    if (pendingFixed > 0) dropComposeWindowResizeListeners()
    for (element in hosts) {
        val name = element.getAttribute("data-chromadial") ?: continue
        val visual = visuals[name] ?: continue
        val fixed = element.hasAttribute("data-fixed-size")
        ComposeViewport(element) {
            visual(element)
            ReadySignal(name) {
                if (fixed && --pendingFixed == 0) restoreWindowListeners()
            }
        }
    }
}
