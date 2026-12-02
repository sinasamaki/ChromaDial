plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    js(IR) {
        outputModuleName.set("chromadial-web")
        browser {
            commonWebpackConfig {
                outputFileName = "chromadial-web.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        jsMain.dependencies {
            implementation(project(":library"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
        }
    }
}

val docsWebDir = rootProject.layout.projectDirectory.dir("docs/public/web")

val syncDocs by tasks.registering(Sync::class) {
    group = "docs"
    description = "Builds the Compose for Web visuals and copies them into docs/public/web."
    from(tasks.named("jsBrowserDistribution"))
    // The webpack bundle loads the hashed skiko wasm; the loose skiko files are unused copies.
    exclude("index.html", "styles.css", "*.map", "skiko.mjs", "skikod8.mjs", "skiko.wasm", "js-reexport-symbols.mjs")
    into(docsWebDir)
}
