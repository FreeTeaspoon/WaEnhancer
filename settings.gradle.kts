pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri(file("ui-packages/maven")) }
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

rootProject.name = "WaEnhancer"
include(":app")

check(file("third_party/miuix/miuix-nav/src/commonMain/kotlin/top/yukonga/miuix/kmp/nav/gesture/NavSwipeDismiss.kt")
    .readText().contains("forceCancel = forceCancel || change.isConsumed")) {
    "Apply the pinned Miuix gesture fix with ./scripts/apply-miuix-patches.sh"
}

check(file("third_party/miuix/miuix-nav/src/commonMain/kotlin/top/yukonga/miuix/kmp/nav/core/NavDisplay.kt")
    .readText().let { it.contains("entry === scrimOwner") && it.contains("enablePredictiveBack: Boolean") } &&
    file("third_party/miuix/miuix-glass/src/commonMain/kotlin/top/yukonga/miuix/kmp/glass/GlassIconDropdownMenu.kt")
        .readText().contains("onDismissFinished: (() -> Unit)? = null") &&
    file("third_party/miuix/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/basic/PullToRefresh.kt")
        .readText().contains("showSuccessOnCompletion: Boolean = true") &&
    file("third_party/miuix/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/layout/DialogContentLayout.kt")
        .readText().contains("currentOnDismissRequest != null &&") &&
    file("third_party/miuix/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/overlay/OverlayDialog.kt")
        .readText().contains("semantics { dialog() }")) {
    "Apply the pinned Miuix dialog/navigation/OS4 fixes with ./scripts/apply-miuix-patches.sh"
}

includeBuild("third_party/miuix") {
    dependencySubstitution {
        listOf("core", "ui", "preference", "icons-symbol", "material", "blur", "glass", "squircle", "nav").forEach { name ->
            substitute(module("top.yukonga.miuix.kmp:miuix-$name")).using(project(":miuix-$name"))
            substitute(module("top.yukonga.miuix.kmp:miuix-$name-android")).using(project(":miuix-$name"))
        }
    }
}
