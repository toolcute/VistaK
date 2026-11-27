# VistaK

**VistaK** — визуальный сабмод для [Fenrir VK](https://github.com/umerov1999/Fenrir-for-VK) (ветка 128.2),
собранный на 100% поверх оригинальной API-логики, аккаунтов, диалогов, ленты, профиля,
настроек и музыкального плеера FenrirVK.

Сабмод не меняет VK API, авторизацию, кэш, базу данных, longpoll или бизнес-правила.
Всё, что изменено, — слой представления и упаковка нативных библиотек.

## Что внутри

- **Вездесущий Material Design 3 / M3 Expressive**: роли `primary`, `onPrimary`, `primaryContainer`,
  `secondaryContainer`, `surfaceContainerLowest…Highest`, `onSurface`, `onSurfaceVariant`,
  `outline`, `outlineVariant`; тёплые выразительные светлая и глубокая тёмная палитры.
- **Material You сохранён**: тема `App.DayNight.Dynamic` по-прежнему использует DynamicColors/Monet
  на Android 12+, без подмены системной палитры.
- **Нижняя навигация в духе exteraGram + M3 NavigationBar**: floating-контейнер, подписи,
  active indicator, аккуратные бейджи, переработанный мини-плеер.
- **Архивный плеер ArchiveTune**: крупная скруглённая обложка, выразительная типографика,
  нижняя action-панель, **волнистый прогресс/seek** (`CustomSeekBar` + wave-анимация).
- **Профиль и сообщества**: карточка с hero-cover, cookie-аватар, MD3-статистика,
  чипы фильтров, выразительные кнопки действий.
- **Sided cookie**: переиспользуемая геометрия `androidx.graphics:graphics-shapes`
  (`VistaCookie`, `VistaCookieImageView`, `CookieTransformation`) используется для аватаров,
  бейджей, кнопок и индикатора обновления.
- **Кастомный refresh-индикатор**: внешнее кольцо + вращающийся sided cookie
  (`VistaSwipeRefreshLayout`, `VistaRefreshDrawable`, `VistaRefreshActionView`).
- **Единая типографика и формы**: Roboto/sans-serif, M3 shape tokens, увеличенные радиусы,
  spring-подобные переходы там, где они уже поддерживаются Material Components.

## Структура VistaK

```
app_fenrir/src/main/kotlin/dev/ragnarok/fenrir/vistak/
  VistaCookie.kt                 — генерация sided-cookie из graphics-shapes
  VistaCookieImageView.kt        — cookie-маска + обводка для ImageView
  VistaRefreshDrawable.kt        — кольцо + вращающийся cookie
  VistaSwipeRefreshLayout.kt     — drop-in замена SwipeRefreshLayout
  VistaRefreshActionView.kt      — refresh-кнопка в шапке ленты
app_fenrir/src/main/java/dev/ragnarok/fenrir/vistak/
  VistaShapeFactory.java         — Java-мост к graphics-shapes (Kotlin internal API)
app_fenrir/src/main/kotlin/dev/ragnarok/fenrir/picasso/transforms/
  CookieTransformation.kt        — cookie-маска аватаров и story-ring
```

Подробный план переноса и чек-лист ручной проверки: [`VISTAK.md`](VISTAK.md).

## Сборка

Требования:

- JDK 21 (Temurin 21 проверен);
- Android SDK 37.2 и Build-Tools 37.0.0;
- интернет для первой синхронизации Gradle.

```bash
export JAVA_HOME="/path/to/jdk-21"
./gradlew :app_fenrir:assembleFenrirDebug
```

Готовый APK:

```
app_fenrir/build/outputs/apk/fenrir/debug/app_fenrir-fenrir-debug.apk
```

В репозитории уже лежат prebuilt JNI-библиотеки `libfenrir_jni.so` и
`libdatastore_shared_counter.so` из upstream-релиза 128.2 для `arm64-v8a`,
`armeabi-v7a` и `x86_64`. Поэтому NDK/CMake для обычной сборки не нужны.

## Ручная проверка на устройстве

1. Лента: pull-to-refresh и кнопка в шапке — кольцо с вращающимся cookie.
2. Диалоги: заголовки-секции, cookie-аватары, unread-бейджи, свайп-обновление.
3. Профиль: hero-cover, cookie-аватар, статистика, фильтры, действия.
4. Плеер: обложка, волнистый прогресс, drag/seek, пауза/воспроизведение, очередь.
5. Настройки: смена темы (включая Dynamic), стиль аватаров (Circle / Oval / Cookie).
6. Тёмная/светлая тема, русский язык, крупный системный шрифт.

## Лицензия и авторство

Проект является производной работой **Fenrir VK** © umerov1999 и распространяется
на условиях **GNU GPL v3**. Оригинальный API-клиент, сетевой слой и бизнес-логика
принадлежат автору Fenrir VK. VistaK добавляет только UI-слой и оформление.
