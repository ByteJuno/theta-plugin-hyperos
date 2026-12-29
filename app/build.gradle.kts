import groovy.json.JsonOutput

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

private val sharedGroups = listOf(
    "androidx.collection",
    "androidx.compose.animation",
    "androidx.compose.foundation",
    "androidx.compose.material",
    "androidx.compose.material3",
    "androidx.compose.runtime",
    "androidx.compose.ui",
    "androidx.lifecycle",
    "androidx.savedstate",
    "io.github.bytejuno.theta",
)

private val sharedModules = listOf(
    "org.jetbrains.kotlin" to "kotlin-stdlib",
    "org.jetbrains.kotlin" to "kotlin-stdlib-common",
    "org.jetbrains.kotlin" to "kotlin-stdlib-jdk7",
    "org.jetbrains.kotlin" to "kotlin-stdlib-jdk8",
    "org.jetbrains.kotlinx" to "kotlinx-coroutines-android",
    "org.jetbrains.kotlinx" to "kotlinx-coroutines-bom",
    "org.jetbrains.kotlinx" to "kotlinx-coroutines-core",
    "org.jetbrains.kotlinx" to "kotlinx-coroutines-core-jvm",
    "org.jetbrains.kotlinx" to "kotlinx-serialization-bom",
    "org.jetbrains.kotlinx" to "kotlinx-serialization-core",
    "org.jetbrains.kotlinx" to "kotlinx-serialization-core-jvm",
    "org.jetbrains.kotlinx" to "kotlinx-serialization-json",
    "org.jetbrains.kotlinx" to "kotlinx-serialization-json-jvm",
)

abstract class GenerateHyperOsManifests : DefaultTask() {
    @get:Input abstract val pluginId: Property<String>
    @get:Input abstract val pluginName: Property<String>
    @get:Input abstract val pluginSummary: Property<String>
    @get:Input abstract val pluginLocales: MapProperty<String, Map<String, String>>
    @get:Input abstract val pluginVersion: Property<String>
    @get:Input abstract val pluginVersionCode: Property<Int>
    @get:Input abstract val apiLevel: Property<Int>
    @get:Input abstract val entry: Property<String>
    @get:Input abstract val hookEntry: Property<String>
    @get:Input abstract val hookTargets: ListProperty<String>
    @get:Input abstract val provides: ListProperty<String>
    @get:Input abstract val declares: ListProperty<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val pluginManifest = linkedMapOf(
            "schema" to 1,
            "id" to pluginId.get(),
            "name" to pluginName.get(),
            "summary" to pluginSummary.get(),
            "locales" to pluginLocales.get(),
            "version" to pluginVersion.get(),
            "versionCode" to pluginVersionCode.get(),
            "type" to "dex",
            "apiLevel" to apiLevel.get(),
            "entry" to entry.get(),
            "provides" to provides.get(),
            "declares" to declares.get(),
            "requires" to linkedMapOf("root" to true, "lsposed" to true),
            "hooks" to emptyList<Any>(),
        )
        outputDir.file("theta-plugin.json").get().asFile.writeText(
            JsonOutput.prettyPrint(JsonOutput.toJson(pluginManifest)) + "\n",
            Charsets.UTF_8,
        )

        val targets = hookTargets.get()
        val hookManifest = linkedMapOf(
            "schema" to 1,
            "id" to pluginId.get(),
            "version" to pluginVersionCode.get(),
            "apiLevel" to apiLevel.get(),
            "target" to targets.first(),
            "targets" to targets,
            "entry" to hookEntry.get(),
        )
        outputDir.file("theta-hook.json").get().asFile.writeText(
            JsonOutput.prettyPrint(JsonOutput.toJson(hookManifest)) + "\n",
            Charsets.UTF_8,
        )
    }
}

val releaseStoreFile = providers.environmentVariable("HYPEROS_RELEASE_STORE_FILE").orNull
val releaseStorePassword = providers.environmentVariable("HYPEROS_RELEASE_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("HYPEROS_RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("HYPEROS_RELEASE_KEY_PASSWORD").orNull

android {
    namespace = "io.github.bytejuno.theta.plugin.hyperos"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.bytejuno.theta.plugin.hyperos"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        if (!releaseStoreFile.isNullOrBlank()) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

androidComponents {
    onVariants { variant ->
        sharedGroups.forEach { group ->
            variant.runtimeConfiguration.exclude(mapOf("group" to group))
        }
        sharedModules.forEach { (group, module) ->
            variant.runtimeConfiguration.exclude(mapOf("group" to group, "module" to module))
        }

        val output = variant.outputs.single()
        val taskName = "generate${variant.name.replaceFirstChar(Char::uppercase)}HyperOsManifests"
        val task = tasks.register<GenerateHyperOsManifests>(taskName) {
            pluginId.set("io.github.bytejuno.theta.plugin.hyperos")
            pluginName.set("HyperOS Deep Integration Suite")
            pluginSummary.set(
                "Unified HyperOS deep-hook plugin: long-press power button to wake Theta and long-press navigation bar for Google Circle to Search.",
            )
            pluginLocales.set(
                linkedMapOf(
                    "zh" to linkedMapOf(
                        "name" to "HyperOS 深度集成套件",
                        "summary" to "HyperOS 深度集成插件：支持长按电源键唤醒 Theta，以及长按导航条使用 Google 一圈即搜。",
                    ),
                    "en" to linkedMapOf(
                        "name" to "HyperOS Deep Integration Suite",
                        "summary" to "Unified HyperOS deep-hook plugin: long-press power button to wake Theta and long-press navigation bar for Google Circle to Search.",
                    ),
                ),
            )
            pluginVersion.set(output.versionName.map { requireNotNull(it) })
            pluginVersionCode.set(output.versionCode.map { requireNotNull(it) })
            apiLevel.set(2)
            entry.set("io.github.bytejuno.theta.plugin.hyperos.HyperOsSuitePlugin")
            hookEntry.set("io.github.bytejuno.theta.plugin.hyperos.HyperOsHook")
            hookTargets.set(listOf("system", "com.miui.voiceassist"))
            provides.set(listOf("settings"))
            declares.set(listOf("root"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, GenerateHyperOsManifests::outputDir)
    }
}

dependencies {
    compileOnly("io.github.bytejuno.theta:theta-sdk:0.1.0-SNAPSHOT")
    compileOnly(platform("androidx.compose:compose-bom:2026.09.00"))
    compileOnly("androidx.compose.material3:material3")
    compileOnly("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("io.github.bytejuno.theta:theta-sdk:0.1.0-SNAPSHOT")
}
