package com.sinasamaki.chroma.dial.web

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import org.w3c.dom.HTMLElement

private val visuals: Map<String, @Composable (HTMLElement) -> Unit> = mapOf(
    "hero" to { host -> HeroVisual(host) },
    "banner" to { host -> BannerVisual(host) },
    "preset-material" to { host -> PresetMaterialVisual(host) },
    "preset-progress-gauge" to { host -> PresetProgressGaugeVisual(host) },
    "preset-temperature" to { host -> PresetTemperatureVisual(host) },
    "intro-arc-config" to { host -> IntroArcConfigDemo(host) },
    "intro-multi-ring" to { host -> IntroMultiRingDemo(host) },
    "basics-arc-shape" to { host -> BasicArcShapeDemo(host) },
    "basics-snapping" to { host -> BasicSnappingDemo(host) },
    "basics-mapped-value" to { host -> BasicMappedValueDemo(host) },
    "basics-counterclockwise" to { host -> BasicCounterclockwiseDemo(host) },
    "dial-colors" to { host -> DialColorsDemo(host) },
    "custom-invisible-thumb" to { host -> CustomInvisibleThumbDemo(host) },
    "custom-overshoot" to { host -> CustomOvershootDemo(host) },
    "custom-tick-marks" to { host -> CustomTickMarksDemo(host) },
    "custom-gradient" to { host -> CustomGradientDemo(host) },
    "basics-programmatic" to { host -> BasicProgrammaticDemo(host) },
    "basics-full-circle" to { host -> BasicFullCircleDemo(host) },
    "basics-semi-circle" to { host -> BasicSemiCircleDemo(host) },
    "basics-stepped" to { host -> BasicSteppedDemo(host) },
    "basics-multi-rotation" to { host -> BasicMultiRotationDemo(host) },
    "state-overshoot" to { host -> StateOvershootDemo(host) },
    "fling" to { host -> FlingDemo(host) },
    "basics-loop" to { host -> LoopDemo(host) },
    "input-interaction" to { host -> InputInteractionDemo(host) },
    "layout-gauge" to { host -> LayoutGaugeDemo(host) },
)

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    loadMonoFont()
    val nodes = document.querySelectorAll("[data-chromadial]")
    val hosts = (0 until nodes.length).mapNotNull { nodes.item(it) as? HTMLElement }
    // Visuals mount lazily, so one can start long after the others: keep Compose off window
    // resize events for the whole page, not just until the first ones are ready.
    if (hosts.any { it.hasAttribute("data-fixed-size") }) dropComposeWindowResizeListeners()
    for (element in hosts) {
        val name = element.getAttribute("data-chromadial") ?: continue
        val visual = visuals[name] ?: continue
        // Each visual is its own canvas, so only start one once it's about to be seen.
        whenNearViewport(element) {
            ComposeViewport(element) {
                visual(element)
                ReadySignal(name) {}
            }
        }
    }
}
