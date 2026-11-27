# VistaK — архитектурный план сабмода

## 1. Анализ исходного Fenrir VK

Fenrir VK — нативный Android-клиент VK на Kotlin + Java + C++:

- UI: **Views / XML**, без Jetpack Compose.
- Темы: `Theme.Material3Expressive.DayNight.NoActionBar`, динамические цвета через
  `DynamicColors`, собственный `ThemesController`.
- Навигация: `MainActivity` + `BottomNavigationView` + `AbsNavigationView` /
  `SideNavigationView` / `AdditionalNavigationView`.
- Лента: `FeedFragment` + `FeedAdapter` + `SwipeRefreshLayout` + `menu_feed`.
- Диалоги: `DialogsFragment` + `DialogsAdapter` + `item_dialog`.
- Профиль: `UserWallFragment` / `GroupWallFragment` + `header_user_profile` / `header_group`.
- Музыка: `MusicPlaybackService`, `MusicPlaybackController`, `AudioPlayerFragment`,
  `MiniPlayerView`, `CustomSeekBar`, Media3/ExoPlayer.
- Нативные обёртки: отдельный Gradle-модуль `:native` (JNI, ThorVG, FFmpeg-совместимый слой).

## 2. Принципы VistaK

1. **Не трогать бизнес-логику.** API-интерфейсы, presenter'ы, база, кэш, longpoll,
   авторизация и сервисы остаются исходными. Изменения — в XML, стилях, view-классах
   и визуальных трансформациях.
2. **Один дизайн-язык.** Все новые элементы используют цветовые роли, типы и формы M3.
3. **Сначала переиспользуемые примитивы.** Cookie-форма, refresh-индикатор и wave-seekbar
   вынесены в отдельный пакет `dev.ragnarok.fenrir.vistak`.
4. **Обратная совместимость.** Старые темы, аватары Circle/Oval, настройки и бэкапы
   продолжают работать; Cookie — новый режим и новый дефолт для чистых установок.
5. **Никаких сетевых или серверных изменений.** Только клиентский UI-слой.

## 3. Слои изменений

### 3.1. Design foundation

- `values/styles.xml`, `values-night/styles.xml`:
  - M3 surface roles и outline-цвета;
  - скругления 14 / 20 / 28 dp;
  - обновлённые `ProfileText`, `ProfileSubText`, `TextAppearance.Toolbar.Title`;
  - новые стили `Vista.ProfileCard`, `Vista.StatsCard`, `Vista.NavigationBar.ActiveIndicator`,
    `TextAppearance.Vista.*`.
- `values/colors.xml`, `values-night/colors.xml`: тёплая fallback-палитра VistaK.
- Dynamic theme не переопределяется — Material You остаётся источником ролей на Android 12+.

### 3.2. Sided cookie

- `VistaCookie` строит `RoundedPolygon` через `androidx.graphics:graphics-shapes`,
  нормализует его и масштабирует в произвольный `RectF`.
- `VistaShapeFactory.java` — Java-мост к `graphics-shapes`, потому что часть Kotlin-деклараций
  библиотеки помечена `internal` для Kotlin-потребителей.
- `VistaCookieImageView` клипует изображение по cookie-path и рисует обводку.
- `CookieTransformation` / `CookieStrokeTransformation` дают cookie-аватары через Picasso,
  поэтому форма работает и в списках диалогов, и в профиле, и в настройках.
- `AvatarStyle.COOKIE` добавлен в настройки, диалог стиля аватара и бэкап.

### 3.3. Refresh-индикатор

- `VistaRefreshDrawable`: рисует внешнее кольцо и вращающийся cookie; поддерживает
  постоянный режим для toolbar-иконки и fade-out для swipe-to-refresh.
- `VistaSwipeRefreshLayout`: drop-in наследник `SwipeRefreshLayout`, скрывает стандартный
  спиннер и рисует свой индикатор поверх.
- `VistaRefreshActionView`: actionView для `menu_feed`; заменяет статическую иконку
  обновления на кастомную и синхронизируется с `showRefreshing()`.
- Заменены layout-теги в ленте, диалогах и стене профиля.

### 3.4. Нижняя навигация

- `bottom_navigation_menu.xml`: floating `MaterialCardView` с corner 28dp,
  `BottomNavigationView` с labels, `itemActiveIndicatorStyle`, M3-селекторами иконок/текста.
- Мини-плеер получил отдельную surface-карточку, обложку 16dp, wave-progress и
  MD3-кнопки раскрытия/закрытия.
- Бейджи используют `Theme.BadgeStyle` (primary/onPrimary) и стандартные API
  `getOrCreateBadge`.

### 3.5. Плеер ArchiveTune

- `fragment_audio_player.xml` переработан: hero-cover, стеклянный scrim, крупная
  типографика, M3-control-row, нижняя action-панель.
- `CustomSeekBar` получил `vistaWaveEnabled`, `vistaWaveAmplitude`, `vistaWaveLength`,
  `vistaWaveAnimated`:
  - прогресс рисуется синусоидой;
  - при паузе амплитуда плавно уходит в прямую;
  - touch/seek-логика не изменилась;
  - при drag отображается текущая позиция и thumb.
- `MiniPlayerView` и `AudioPlayerFragment` синхронизируют wave-состояние с
  `MusicPlaybackController.isPlaying`.

### 3.6. Профиль

- `header_user_profile.xml` пересобран: hero-cover, `VistaCookieImageView`,
  MD3-кнопки, карточка статистики, фильтры.
- Все исходные ID сохранены, поэтому `UserWallFragment.UserHeaderHolder`,
  presenter и действия продолжают работать без изменений API.
- `header_group.xml` получил ту же карточку и cookie-аватар.

### 3.7. Списки и диалоги

- `item_dialog.xml`: секционные заголовки-чипы, круглый ripple, MD3-типографика,
  primary-pill unread-счётчик.
- `item_chip.xml` и `HorizontalOptionsAdapter`: active = `secondaryContainer`,
  inactive = surface + outline; радиус 18dp.
- Карточки ленты наследуют обновлённый `materialCardStyle` (28dp, outlineVariant).

## 4. Сборка и нативные библиотеки

Upstream build ожидает `compiled_native` AAR или модуль `:native` с NDK/CMake.
Чтобы сабмод собирался без 30-минутной нативной сборки:

- `:native` включён в `settings.gradle.kts`;
- `native/build.gradle.kts` собирает Kotlin/Java-обёртки, но не требует NDK/CMake;
- JNI-библиотеки из upstream-релиза 128.2 положены в `native/src/main/jniLibs`;
- `app_fenrir` зависит от `project(":native")`.

Это сохраняет ту же JNI-поверхность, что и официальный APK, и позволяет собрать
подписываемый APK без локального NDK.

## 5. Ручной QA-чек-лист

- [ ] Лента: pull-to-refresh, toolbar-refresh, пагинация, фильтры.
- [ ] Диалоги: открытие чата, unread, pinned, поиск, свайп-обновление.
- [ ] Профиль: аватар/сторис, статус, друзья, группы, фото, аудио, видео,
      подписка, сообщение, фильтры записей.
- [ ] Плеер: play/pause, seek drag, next/prev, shuffle/repeat, очередь, lyrics, download/share.
- [ ] Настройки: темы (включая Dynamic), Circle/Oval/Cookie, тёмная/светлая, RU/EN.
- [ ] Ландшафт, планшет, крупный шрифт, TalkBack (content descriptions сохранены).
