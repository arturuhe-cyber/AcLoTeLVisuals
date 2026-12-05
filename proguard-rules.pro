# ---- AcLoTeL ProGuard rules ----
# Не трогаем точку входа Fabric и Mixin-классы — иначе лоадер не найдёт их и игра крашнется.

-keep class dev.aclotel.AcLoTeLClient { *; }
-keep class dev.aclotel.mixin.** { *; }

# Аннотации Mixin должны остаться читаемыми для Mixin-процессора на этапе запуска
-keepattributes *Annotation*
-keepclassmembers class dev.aclotel.mixin.** {
    @org.spongepowered.asm.mixin.* <methods>;
    @org.spongepowered.asm.mixin.* <fields>;
}
-keepclassmembers class * {
    @org.spongepowered.asm.mixin.injection.Inject <methods>;
    @org.spongepowered.asm.mixin.gen.Accessor <methods>;
    @org.spongepowered.asm.mixin.gen.Invoker <methods>;
    @org.spongepowered.asm.mixin.Shadow <fields>;
    @org.spongepowered.asm.mixin.Shadow <methods>;
}

# Fabric loader находит entrypoints по именам классов из fabric.mod.json — не переименовывать пакет верхнего уровня класса входа
-keepnames class dev.aclotel.AcLoTeLClient

# Можно обфусцировать все остальные внутренние классы (gui, render, util) — они вызываются только из кода мода
-keep class dev.aclotel.Modules { public static *; }
-keep class dev.aclotel.Module { *; }

# Оставляем номера строк выключенными, убираем отладочные имена
-renamesourcefileattribute ""
-keepattributes !LocalVariableTable,!LocalVariableTypeTable
-dontwarn **
-optimizationpasses 3
-allowaccessmodification
-overloadaggressively
