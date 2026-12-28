"""Stage real starter output and examples in an isolated Gradle project."""

import argparse
import shutil
import subprocess
import sys
from pathlib import Path

TESTS = Path(__file__).resolve().parent
SKILL = TESTS.parent / "skills/miuix"
SETTINGS = """\
pluginManagement { repositories { mavenCentral(); gradlePluginPortal(); google() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "miuix-starter-checks"
include(":os3", ":os4", ":android")
"""
PLUGINS = """\
plugins {
    kotlin("multiplatform") version "2.5.0" apply false
    kotlin("plugin.serialization") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("com.android.application") version "9.5.3" apply false
}
"""
DESKTOP = """\
plugins {
    kotlin("multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
}
kotlin {
    jvmToolchain(21)
    jvm("desktop")
    sourceSets.named("desktopTest") {
        dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.compose.ui:ui-test:1.13.0")
        }
    }
}
"""
ANDROID = """\
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    kotlin("plugin.serialization")
}
kotlin { jvmToolchain(21) }
android {
    namespace = "demo.settings"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig { minSdk = 24; targetSdk = 37 }
    buildFeatures { compose = true }
}
"""
ANDROID_EXTRAS = """\
dependencies {
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("top.yukonga.miuix.kmp:miuix-nav-android:$miuixVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.13.0")
}
"""
MANIFEST = """\
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
          xmlns:tools="http://schemas.android.com/tools">
    <uses-sdk tools:overrideLibrary="top.yukonga.miuix.kmp.blur" />
    <application android:theme="@android:style/Theme.Material.Light.NoActionBar">
        <activity android:name=".MainActivity" android:exported="true" android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
"""
ACTIVITY = """\
package demo.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var value by remember { mutableStateOf(Settings()) }
            SettingsApp(value, { value = it })
        }
    }
}
"""


def generate(module, platform, theme):
    cmd = [sys.executable, SKILL / "scripts/starter.py", "--platform", platform, "--theme", theme,
           "--layout", "adaptive", "--package", "demo.settings", "--out", module.name]
    return subprocess.check_output(cmd, cwd=module.parent, encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path, help="New directory outside the skill")
    root = parser.parse_args().directory.resolve()
    if root.exists() or root.is_relative_to(SKILL):
        parser.error("Choose a new directory outside the skill")
    root.mkdir(parents=True)
    (root / "gradle.properties").write_text("org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8\n", encoding="utf-8")
    (root / "settings.gradle.kts").write_text(SETTINGS, encoding="utf-8")
    (root / "build.gradle.kts").write_text(PLUGINS, encoding="utf-8")
    for theme in ("os3", "os4"):
        module = root / theme
        deps = generate(module, "kmp", theme)
        (module / "build.gradle.kts").write_text(DESKTOP + deps, encoding="utf-8")
        tests = module / "src/desktopTest/kotlin/demo/settings"
        tests.mkdir(parents=True)
        shutil.copy(TESTS / "SettingsTest.kt", tests)
        shutil.copy(SKILL / "assets/examples/GroupedSettings.kt", tests)
        if theme == "os4":
            shutil.copy(SKILL / "assets/examples/GlassNavigation.kt", tests)
            shutil.copy(TESTS / "GlassNavigationTest.kt", tests)
    app = root / "android"
    deps = generate(app, "android", "os4")
    (app / "build.gradle.kts").write_text(ANDROID + deps + ANDROID_EXTRAS, encoding="utf-8")
    main = app / "src/main"
    (main / "AndroidManifest.xml").write_text(MANIFEST, encoding="utf-8")
    package = main / "kotlin/demo/settings"
    (package / "MainActivity.kt").write_text(ACTIVITY, encoding="utf-8")
    for example in (SKILL / "assets/examples").glob("*.kt"):
        shutil.copy(example, package)


if __name__ == "__main__":
    main()
