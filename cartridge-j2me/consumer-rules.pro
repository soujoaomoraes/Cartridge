# Cartridge: regras do R8 para quem usa este módulo (o APK de release).
# Os jogos Java são convertidos para dex na hora e chamam estas classes pelo nome; o 3D da Nokia
# (cartridge-m3g.zip, carregado por DexClassLoader) também. Nada aqui pode ser apagado nem renomeado.
-keep class javax.microedition.** { *; }
-keep class javax.bluetooth.** { *; }
-keep class javax.obex.** { *; }
-keep class javax.wireless.** { *; }
-keep class com.j_phone.** { *; }
-keep class com.jblend.** { *; }
-keep class com.kddi.** { *; }
-keep class com.mascotcapsule.** { *; }
-keep class com.mexa.** { *; }
-keep class com.mot.** { *; }
-keep class com.motorola.** { *; }
-keep class com.nokia.** { *; }
-keep class com.samsung.** { *; }
-keep class com.siemens.** { *; }
-keep class com.sonyericsson.** { *; }
-keep class com.sprintpcs.** { *; }
-keep class com.sun.midp.** { *; }
-keep class com.vodafone.** { *; }
-keep class mmpp.** { *; }
-keep class org.microemu.** { *; }
-keep class ru.playsoftware.j2meloader.** { *; }
-keep class ru.woesss.** { *; }
-keep class com.soujoaomoraes.cartridge.j2me.** { *; }
-keep class com.arthenica.ffmpegkit.** { *; }
-keep class org.acra.** { *; }
