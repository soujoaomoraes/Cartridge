import buildlogic.calculateSha256

plugins {
    id("com.android.application")
    id("kotlin-android")
    id("kotlin-kapt")
    id("androidx.navigation.safeargs.kotlin")
    id("kotlinx-serialization")
    id("androidx.baselineprofile")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    // Cartridge (spec 0011, passo 10): núcleos do LemuroidCores dentro do APK no sabor bundle.
    val bundledCoreDirs =
        rootDir.resolve("lemuroid-cores").listFiles { f -> f.name.startsWith("lemuroid_core_") }.orEmpty()
            .sorted().map { it.resolve("src/main/jniLibs") }.filter { it.isDirectory }
    if (gradle.startParameter.taskNames.any { it.contains("Bundle") }) {
        check(bundledCoreDirs.isNotEmpty()) {
            "Sem núcleos em lemuroid-cores/: rode git submodule update --init (o APK sairia sem núcleos)."
        }
    }
    sourceSets.maybeCreate("bundle").jniLibs.srcDirs(bundledCoreDirs)
    sourceSets.maybeCreate("freeDynamic").assets.srcDir(layout.buildDirectory.dir("generated/core-hashes").get().asFile)
    defaultConfig {
        // Cartridge: numeração própria (docs/arquitetura/release.md). Os núcleos do Lemuroid seguem
        // CORES_VERSION em CoreUpdaterImpl, que não depende desta versão.
        versionCode = 7
        versionName = "1.2.1"
        applicationId = "com.soujoaomoraes.cartridge"
    }
    flavorDimensions += listOf("opensource", "cores")

    if (usePlayDynamicFeatures()) {
        println("Building Google Play version. Bundling dynamic features.")
        dynamicFeatures.addAll(
            setOf(
                ":lemuroid_core_desmume",
                ":lemuroid_core_dosbox_pure",
                ":lemuroid_core_fbneo",
                ":lemuroid_core_fceumm",
                ":lemuroid_core_gambatte",
                ":lemuroid_core_genesis_plus_gx",
                ":lemuroid_core_handy",
                ":lemuroid_core_mame2003_plus",
                ":lemuroid_core_mednafen_ngp",
                ":lemuroid_core_mednafen_pce_fast",
                ":lemuroid_core_mednafen_wswan",
                ":lemuroid_core_melonds",
                ":lemuroid_core_mgba",
                ":lemuroid_core_mupen64plus_next_gles3",
                ":lemuroid_core_armsx2",
                ":lemuroid_core_pcsx_rearmed",
                ":lemuroid_core_ppsspp",
                ":lemuroid_core_prosystem",
                ":lemuroid_core_snes9x",
                ":lemuroid_core_stella",
                ":lemuroid_core_azahar",
                ":lemuroid_core_citra",
                ":lemuroid_core_dolphin",
            ),
        )
    }

    // Since some dependencies are closed source we make a completely free as in free speech variant.

    productFlavors {

        create("free") {
            dimension = "opensource"
        }

        create("play") {
            dimension = "opensource"
        }

        // Include cores in the final apk
        create("bundle") {
            dimension = "cores"
            // Cartridge (spec 0011, passo 10): a Release leva os núcleos no APK. Arquiteturas por
            // -PcartridgeAbis (a Release usa só arm64-v8a; o padrão inclui x86_64 para o emulador).
            ndk {
                abiFilters +=
                    providers.gradleProperty("cartridgeAbis").getOrElse("arm64-v8a,x86_64").split(",").map { it.trim() }
            }
        }

        // Download cores on demand (from GooglePlay or GitHub)
        create("dynamic") {
            dimension = "cores"
        }
    }

    packagingOptions {
        jniLibs {
            // Stripping created some issues with some libretro cores such as ppsspp
            keepDebugSymbols += setOf("*/*/*_libretro_android.so")
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf("META-INF/DEPENDENCIES", "META-INF/library_release.kotlin_module")
        }
    }

    signingConfigs {
        maybeCreate("debug").apply {
            storeFile = file("$rootDir/debug.keystore")
        }

        maybeCreate("release").apply {
            // Cartridge: chave própria; a senha vem do segredo do GitHub, nunca do git.
            val password = providers.environmentVariable("CARTRIDGE_KEYSTORE_PASSWORD").orNull
            storeFile = file("$rootDir/release.jks")
            keyAlias = "cartridge"
            storePassword = password
            keyPassword = password
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            signingConfig = signingConfigs["release"]
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            resValue("string", "lemuroid_name", "Cartridge")
        }
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-DEBUG"
            resValue("string", "lemuroid_name", "Cartridge Debug")
        }
    }

    lint {
        disable += setOf("MissingTranslation", "ExtraTranslation", "EnsureInitializerMetadata")
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }
    namespace = "com.swordfish.lemuroid"
}

dependencies {
    implementation(project(":retrograde-util"))
    testImplementation(deps.libs.junit)
    implementation(project(":retrograde-app-shared"))
    implementation(project(":lemuroid-metadata-libretro-db"))
    implementation(project(":lemuroid-touchinput"))

    "baselineProfile"(project(":baselineprofile"))
    implementation(deps.libs.androidx.profileInstaller)

    // Cartridge (spec 0011, passo 10): no lugar de ":bundled-cores" (links simbólicos, que não funcionam no
    // Windows), o sabor bundle lê os .so direto das pastas lemuroid_core_* do submódulo (ver android.sourceSets).
    implementation(project(":cartridge-cores")) // Cartridge: TIC-80 (spec 0007)
    implementation(project(":cartridge-j2me")) // Cartridge: Jogos Java (spec 0014)

    "freeImplementation"(project(":lemuroid-app-ext-free"))
    "playImplementation"(project(":lemuroid-app-ext-play"))

    implementation(deps.libs.androidx.navigation.navigationFragment)
    implementation(deps.libs.androidx.navigation.navigationUi)
    implementation(deps.libs.androidx.navigation.compose)
    implementation(deps.libs.material)
    implementation(deps.libs.coil.coil)
    implementation(deps.libs.coil.coilCompose)
    implementation(deps.libs.androidx.appcompat.constraintLayout)
    implementation(deps.libs.androidx.activity.activity)
    implementation(deps.libs.androidx.activity.activityKtx)
    implementation(deps.libs.androidx.activity.compose)
    implementation(deps.libs.androidx.appcompat.appcompat)
    implementation(deps.libs.androidx.preferences.preferencesKtx)
    implementation(deps.libs.arch.work.runtime)
    implementation(deps.libs.arch.work.runtimeKtx)
    implementation(deps.libs.androidx.lifecycle.commonJava8)
    implementation(deps.libs.androidx.lifecycle.reactiveStreams)

    kapt(deps.libs.androidx.lifecycle.processor)

    implementation(deps.libs.androidx.leanback.leanback)
    implementation(deps.libs.androidx.leanback.leanbackPreference)
    implementation(deps.libs.androidx.leanback.leanbackPaging)

    implementation(deps.libs.androidx.appcompat.recyclerView)
    implementation(deps.libs.androidx.paging.common)
    implementation(deps.libs.androidx.paging.runtime)
    implementation(deps.libs.androidx.room.common)
    implementation(deps.libs.androidx.room.runtime)
    implementation(deps.libs.androidx.room.ktx)
    implementation(deps.libs.dagger.android.core)
    implementation(deps.libs.dagger.android.support)
    implementation(deps.libs.dagger.core)
    implementation(deps.libs.kotlinxCoroutinesAndroid)
    implementation(deps.libs.okHttp3)
    implementation(deps.libs.okio)
    implementation(deps.libs.retrofit)
    implementation(deps.libs.flowPreferences)
    implementation(deps.libs.guava)
    implementation(deps.libs.androidx.documentfile)
    implementation(deps.libs.androidx.leanback.tvProvider)
    implementation(deps.libs.harmony)
    implementation(deps.libs.startup)
    implementation(deps.libs.kotlin.serialization)
    implementation(deps.libs.kotlin.serializationJson)

    implementation(platform(deps.libs.androidx.compose.composeBom))
    implementation(deps.libs.androidx.compose.foundation)
    implementation(deps.libs.androidx.compose.material3)
    implementation(deps.libs.androidx.compose.material3AdaptiveNavigationSuite)
    implementation(deps.libs.androidx.compose.constraintLayout)
    debugImplementation(deps.libs.androidx.compose.tooling)
    implementation(deps.libs.androidx.compose.toolingPreview)
    implementation(deps.libs.androidx.compose.extendedIcons)
    implementation(deps.libs.androidx.compose.accompanist.systemUiController)
    implementation(deps.libs.androidx.compose.accompanist.drawablePainter)
    implementation(deps.libs.androidx.paging.compose)
    implementation(deps.libs.androidx.lifecycle.viewModelCompose)
    implementation(deps.libs.composeHtmlText)

    implementation(deps.libs.composeSettings.uiTiles)
    implementation(deps.libs.composeSettings.uiTilesExtended)
    implementation(deps.libs.composeSettings.diskStorage)
    implementation(deps.libs.composeSettings.memoryStorage)

    implementation(deps.libs.libretrodroid)

    kapt(deps.libs.dagger.android.processor)
    kapt(deps.libs.dagger.compiler)
}

fun usePlayDynamicFeatures(): Boolean {
    val task = gradle.startParameter.taskRequests.toString()
    return task.contains("Play") && task.contains("Dynamic")
}

// The adapted weighted grid uses Foundation internals. Friend access applies to the whole
// app compilation; test tasks retain their normal friend paths. No Foundation version is pinned.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    if (!name.contains("Test")) {
        compilerOptions.freeCompilerArgs.addAll(
            libraries.elements.map { files ->
                val foundationJars =
                    files.map { it.asFile }.filter {
                        it.name.matches(Regex("(?:jetified-)?foundation(?:-android)?(?:-api)?\\.jar"))
                    }
                check(foundationJars.size == 1) {
                    "Expected one Foundation JAR for the adapted lazy grid; found: $foundationJars"
                }
                listOf("-Xfriend-paths=${foundationJars.single().absolutePath}")
            },
        )
    }
}

val generateCoreHashes by tasks.registering {
    description = "Generates SHA-256 hashes for cores downloaded by the freeDynamic variant."
    val cores = fileTree("$rootDir/lemuroid-cores") {
        include("lemuroid_core_*/src/main/jniLibs/*/*.so")
    }
    inputs.files(cores)
    outputs.dir(layout.buildDirectory.dir("generated/core-hashes"))
    doLast {
        val cores = inputs.files
        val output = outputs.files.singleFile.resolve("core-sha256.txt")
        output.parentFile.mkdirs()
        check(!cores.isEmpty) { "Core binaries are missing; initialize the lemuroid-cores submodule" }
        output.printWriter().use { writer ->
            cores.files.sortedBy { it.path }.forEach { file ->
                writer.println("${file.parentFile.name}/${file.name} ${file.calculateSha256()}")
            }
        }
    }
}

tasks.matching { it.name.matches(Regex("mergeFreeDynamic.*Assets")) }.configureEach {
    dependsOn(generateCoreHashes)
}

// Cartridge: o lint do release (lintVital) também lê os assets do freeDynamic; o Gradle 9 exige a dependência.
tasks.matching { it.name.contains("FreeDynamic") && it.name.contains("Lint", ignoreCase = true) }.configureEach {
    dependsOn(generateCoreHashes)
}
