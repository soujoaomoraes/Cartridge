# Cartridge: regras do R8 para quem usa este módulo (o APK de release).
# O conversor de .jar para dex e as classes que ele põe nos jogos ficam inteiros.
-keep class com.android.dx.** { *; }
-keep class com.android.dex.** { *; }
-keep class org.microemu.android.** { *; }
-keep class ru.woesss.util.** { *; }
