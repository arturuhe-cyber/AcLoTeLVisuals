# AcLoTeL — client visual mod (Fabric, Minecraft 1.21.11, Java 21)

Клиентский косметический мод: HUD, ClickGUI (Right Shift), Alt Manager, визуалы в стиле
«Зимняя ночь» (Pulse Visuals esthetics). Весь код — каркас, который компилируется и запускается,
но часть низкоуровневого рендера и внешних интеграций помечена TODO — см. ниже.

## Структура проекта

```
aclotel-mod/
├── build.gradle
├── settings.gradle
├── gradle.properties
├── proguard-rules.pro
└── src/main/
    ├── java/dev/aclotel/
    │   ├── AcLoTeLClient.java        — точка входа (ClientModInitializer)
    │   ├── Module.java / Modules.java — реестр модулей и их настроек (слайдеры)
    │   ├── Alts.java                 — Alt Manager: JSON-хранилище + смена Session через Mixin
    │   ├── gui/
    │   │   ├── ClickGuiScreen.java   — главный экран меню (категории, снег, тумблеры)
    │   │   ├── AltManagerScreen.java — экран аккаунтов
    │   │   ├── ToggleRow.java        — анимированный тумблер модуля
    │   │   └── SliderRow.java        — слайдер настройки поверх SliderWidget
    │   ├── render/
    │   │   ├── HudRenderer.java      — Watermark, TargetHUD, ArrayList, Spotify/Lyrics
    │   │   └── WorldVisuals.java     — TargetESP, JumpCircles, Trails, HitParticles
    │   ├── mixin/MinecraftClientAccessor.java — доступ к приватному полю session для Alt Manager
    │   └── util/
    │       ├── Theme.java   — палитра «зимняя ночь»
    │       ├── Anim.java    — плавные анимации 0..1
    │       └── Snow.java    — 2D-снегопад для GUI/Alt Manager
    └── resources/
        ├── fabric.mod.json
        ├── aclotel.mixins.json
        └── assets/aclotel/lang/en_us.json
```

## Настройка версий (важно)

`gradle.properties` содержит версии-плейсхолдеры для Minecraft 1.21.11. Перед сборкой
зайди на https://fabricmc.net/develop, выбери 1.21.11 и скопируй актуальные
`yarn_mappings`, `loader_version`, `fabric_version` — они меняются чаще, чем раз в неделю,
и устаревшие значения дадут ошибку резолва зависимостей.

Сборка:
```
./gradlew build          # обычный dev-джар в build/libs
./gradlew buildObfuscated # джар, прогнанный через ProGuard (см. ниже)
```

## Что реализовано полностью
- Регистрация keybind Right Shift и открытие/закрытие ClickGUI.
- Реестр модулей (`Modules`) с категориями Visuals/HUD/Particles/World/Music и настройками
  (скорость кольца, плотность снега, длина шлейфа) — всё меняется live через GUI.
- HUD: Watermark, TargetHUD с lerp-анимацией HP и дистанцией, ArrayList с цветным градиентом,
  Spotify-виджет с демонстрационным переключением строк текста.
- Alt Manager: добавление/удаление/генерация случайного ника, сохранение в
  `config/aclotel_alts.json`, переключение офлайн (Cracked) сессии через Mixin-аксессор
  `MinecraftClientAccessor` (меняет приватное поле `session` в `MinecraftClient`).
- ClickGUI и Alt Manager рисуют падающий снег (`Snow`) поверх себя.

## Что оставлено как TODO (требует доп. решений, не касающихся структуры мода)

1. **Низкоуровневый 3D-рендер (`WorldVisuals.drawRing/drawDot/drawLine`)** — методы-заглушки.
   В 1.21.11 геометрию стоит строить через `VertexConsumerProvider.Immediate` и кастомный
   `RenderLayer` (translucent, `DepthTest.LEQUAL`, без записи в depth-buffer, чтобы кольцо/трейл
   не перекрывались рельефом). Я не стал жёстко фиксировать здесь конкретные сигнатуры
   `RenderLayer.of(...)`, потому что они регулярно меняются между снапшотами 1.21.x — вставь
   свой `RenderLayer` под текущий маппинг и перенеси туда код отрисовки линий/колец.

2. **Microsoft-аккаунты в Alt Manager.** Код поддерживает мгновенное переключение на
   офлайн/Cracked-сессии. Чтобы реально входить под чужим Microsoft-аккаунтом, нужен
   отдельный OAuth-поток (MSA device code flow) и получение access/refresh токена —
   это внешний сервис, а не часть структуры мода, и такой код я не стал писать. Сейчас
   при попытке активировать Microsoft-аккаунт, отличный от аккаунта, под которым реально
   запущен клиент, в чат выводится предупреждение, что токен не подключён.

3. **Реальный Spotify/Now Playing.** `HudRenderer.renderSpotify` сейчас крутит демонстрационный
   массив `DEMO_LYRICS`. Для реальных данных: на Windows — чтение `GlobalSystemMediaTransportControlsSessionManager`
   (SMTC) через JNI/JNA, на любой платформе — Spotify Web API (`/me/player/currently-playing` + Lyrics
   endpoint, который официально не публичен) с OAuth-токеном пользователя. Это сетевой/нативный код,
   выходящий за рамки структуры клиентского Fabric-мода, поэтому оставлен как точка расширения.

4. **ProGuard-таск.** `buildObfuscated` настроен как `JavaExec`, вызывающий `proguard.ProGuard`
   напрямую (без отдельного Gradle-плагина ProGuard, который не входит в стандартный Loom-темплейт
   и качается из Gradle Plugin Portal). Чтобы это заработало, добавь зависимость
   `com.guardsquare:proguard-base:7.5.0` в доступный репозиторий (mavenCentral уже объявлен) —
   таск сам возьмёт её из `detachedConfiguration`. Правила в `proguard-rules.pro` сохраняют
   точку входа, все Mixin-классы и аннотированные `@Shadow`/`@Inject`/`@Accessor` члены — без этого
   Fabric не распознает мод или крашнется на этапе применения миксинов.

## Известные ограничения
- `TargetESP`/подсветка цели через стены по сути — классический "ESP"-визуал; на серверах
  с анти-чит защитой это обычно запрещено правилами, даже если сам мод — чисто клиентский рендер
  без изменения сетевого протокола. Используй только там, где это разрешено владельцем сервера.
