// Cartridge: conversor de .jar para dex do J2ME Loader 1.9.1 (dexlib, Apache-2.0), spec 0014.

plugins {
    id("com.android.library")
}

android {
    namespace = "ru.playsoftware.j2meloader.dexlib"

    // Cartridge: o release do app usa R8; o conversor e as classes que ele põe nos jogos ficam inteiros.
    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }

    lint {
        abortOnError = false
    }
}

dependencies {
    implementation("net.lingala.zip4j:zip4j:2.11.6")
    implementation("org.ow2.asm:asm:9.11")
}
