// Cartridge: motor do J2ME Loader 1.9.1 (Apache-2.0) para os Jogos Java (spec 0014).
// Este módulo continua Apache-2.0, inclusive as mudanças do Cartridge (lista no README.md),
// para o módulo separado do 3D da Nokia (EPL-1.0) depender só de código Apache.
// As bibliotecas nativas (micro3d, mmapi_*, oboe) vêm prontas pelo cartridge-cores/cores.txt.

plugins {
    id("com.android.library")
}

android {
    namespace = "ru.playsoftware.j2meloader"

    defaultConfig {
        // Cartridge: o release do app usa R8; os jogos chamam as classes do motor pelo nome.
        consumerProguardFiles("consumer-rules.pro")
        buildConfigField("boolean", "FULL_EMULATOR", "true")
        buildConfigField("String", "FLAVOR", "\"cartridge\"")
        buildConfigField("String", "VERSION_NAME", "\"1.9.1-cartridge\"")
        resValue("string", "app_name", "J2ME Loader")
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
        resValues = true
    }

    lint {
        abortOnError = false
    }

    // Classes no lugar do ACRA e do ffmpeg-kit, que o Cartridge não traz (README.md).
    sourceSets["main"].java.srcDir("src/cartridge/java")
}

dependencies {
    implementation(project(":cartridge-j2me-dexlib"))

    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-rxjava2:2.8.5")
    annotationProcessor("androidx.room:room-compiler:2.8.5")
    implementation("androidx.constraintlayout:constraintlayout:2.2.2")
    implementation("androidx.activity:activity:1.12.4")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("com.google.android.material:material:1.13.0")
    implementation("androidx.preference:preference:1.2.1")
    implementation("com.google.code.gson:gson:2.14.0")
    implementation("com.google.guava:guava:33.7.2-android")
    implementation("io.reactivex.rxjava2:rxandroid:2.1.1")
    implementation("net.lingala.zip4j:zip4j:2.11.6")
    implementation("com.github.nikita36078:pngj:2.2.3")
    implementation("androidx.camera:camera-core:1.6.2")
    implementation("androidx.camera:camera-camera2:1.6.2")
    implementation("androidx.camera:camera-lifecycle:1.6.2")
    implementation("androidx.camera:camera-view:1.6.2")
    implementation("com.github.yukuku:ambilwarna:2.0.1")
    testImplementation("junit:junit:4.13.2")
    compileOnly("com.google.auto.service:auto-service-annotations:1.1.1")
    annotationProcessor("com.google.auto.service:auto-service:1.1.1")
}
