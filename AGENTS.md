# AGENTS.md

Инструкции для AI-агента по работе с проектом VkEducation (`:app`).

## Проект и стек

- Android-приложение на Kotlin, один модуль `:app`.
- UI: Jetpack Compose + Material 3, навигация через Navigation Compose.
- DI: Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`).
- Данные: Retrofit + Gson, Room (кэш деталей приложений), корутины и `Flow`.
- Загрузка изображений: Coil 3 (`coil-compose`, `coil-network-okhttp`).
- Версии зависимостей и плагинов задаются в `gradle/libs.versions.toml`; не дублируйте версии в `app/build.gradle.kts`.
- `minSdk = 24`, `targetSdk = 36`, `compileSdk = 37`.
- Устройство проекта и путь данных карточки приложения описаны в [docs/architecture.md](docs/architecture.md). Перед изменениями в UI, ViewModel, репозитории или DI прочитайте этот документ.

## Стиль кода

- Kotlin, официальный стиль (`kotlin.code.style=official`), отступ 4 пробела, без `*`-импортов.
- Именование: классы и Composable в `UpperCamelCase`, функции и свойства в `lowerCamelCase`, константы в `UPPER_SNAKE_CASE`.
- Следуйте существующей архитектуре: `presentation` (экраны, ViewModel, состояние UI), `domain` (модели, интерфейс репозитория, use case), `data` (Retrofit, Room, мапперы, реализация репозитория), `di` (Hilt-модули).
- ViewModel хранит состояние в `StateFlow` (обычно `MutableStateFlow` + `asStateFlow()`), экран собирает его через `collectAsStateWithLifecycle()`.
- Composable-экраны разделяются на контейнер (получает ViewModel/состояние и передаёт колбэки) и stateless `Content`-функцию, которую удобно тестировать и использовать в preview. Не храните бизнес-состояние в Compose, если его место в ViewModel; локальное UI-состояние (например, открытый диалог) допустимо хранить в `rememberSaveable`.
- Новые пользовательские тексты добавляйте в `app/src/main/res/values/strings.xml` и получайте через `stringResource`. Не хардкодьте строки в новом UI-коде.
- В корутинах пробрасывайте `CancellationException`, не превращайте отмену в ошибку. Ошибки загрузки показывайте в состоянии экрана, а не падением.
- Не меняйте контракт удалённого API и схему Room без необходимости. При изменении сущностей Room обновляйте версию БД и схему в `app/schemas`, не включайте `fallbackToDestructiveMigration`.
- Не добавляйте зависимости без реальной необходимости; если зависимость нужна, оформляйте её через version catalog.
- Комментарии в коде добавляйте только там, где они объясняют неочевидное решение; не комментируйте очевидные действия.
- Не рефакторьте попутно несвязанный код (в частности, устаревшие `SimilarApps.kt`, `presentation/appslist/App.kt`, `Category.kt`, `AppsDataSource` и т. п.) без отдельной задачи.

## Тесты и проверка изменений

Порядок проверки после изменений:

1. Модульные тесты:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
   Для точечного запуска:
   ```bash
   ./gradlew :app:testDebugUnitTest --tests com.example.vkedu.presentation.viewmodel.AppDetailsViewModelTest
   ```
2. Сборка debug-приложения:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. Инструментальные и Compose-тесты (нужен запущенный эмулятор или устройство):
   ```bash
   ./gradlew :app:connectedDebugAndroidTest
   ```
4. Ручная проверка UI-изменений на эмуляторе:
   ```bash
   ./gradlew :app:installDebug
   adb shell am start -n com.example.vkedu/.MainActivity
   ```

Требования к тестам:

- Новая логика состояния/ViewModel покрывается unit-тестами в `app/src/test`; UI и навигация — Compose-тестами в `app/src/androidTest`.
- Тесты называйте поведенчески (`...ReturnsError...`, `...Opens...`), используйте существующие fakes и стиль `AppDetailsViewModelTest` / `AppScreensTest`.
- После изменений в UI обязательно проверьте сборку и существующие тесты; новые строки и сценарии добавьте в тесты.
- Отдельного линтера/ktlint в проекте нет; фактическая проверка — компиляция, unit-тесты и `connectedDebugAndroidTest`.
- Бенчмарк рейтингов запускается отдельно и только по запросу:
  ```bash
  RUN_RATINGS_BENCHMARK=1 ./gradlew :app:testDebugUnitTest --tests com.example.vkedu.data.repository.RatingsBenchmarkTest --rerun-tasks --info
  ```

## Эмуляторы и устройства

В окружении доступны AVD `Medium_Phone` (телефон) и `Medium_Tablet` (планшет). SDK обычно находится в `~/Library/Android/sdk` (`ANDROID_HOME`).

Запуск эмулятора без окна (пример для телефона):
```bash
~/Library/Android/sdk/emulator/emulator -avd Medium_Phone -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot
```
Для планшета замените `Medium_Phone` на `Medium_Tablet`. Проверка готовности:
```bash
adb wait-for-device
adb shell getprop sys.boot_completed
adb devices
```
UI-задачи проверяйте на обоих профилях, если требование задачи не ограничивает проверку одним устройством. Если эмулятор не стартует из-за нехватки места, не удаляйте пользовательские данные проекта; можно запускать с `-no-snapshot`.

## Правила коммитов

- Стиль сообщений — Conventional Commits, как в истории проекта:
  - `feat: ...` — новая функциональность;
  - `feat(scope): ...` — функциональность в рамках слоя/модуля (`domain`, `data`, `presentation`, ...);
  - `fix: ...` / `fix(scope): ...` — исправление ошибки;
  - `test: ...` — только тесты;
  - `docs: ...` — только документация;
  - `refactor: ...` — изменения без изменения поведения.
- Описание короткое, в повелительном наклонении, на русском языке, если это соответствует последним коммитам ветки; одна логическая единица работы на коммит.
- В коммит не попадают секреты, локальные файлы (`local.properties`), артефакты сборки и несвязанные изменения. Перед коммитом просмотрите `git status` и `git diff`.
- Не создавайте коммит, если пользователь явно не попросил об этом. При подготовке описания PR/MR используйте навык `.agents/skills/prepare-pr/SKILL.md`.

## Что делать в типовых задачах

- **UI-задача:** найдите экран и ViewModel, прочитайте `docs/architecture.md`, добавьте строки в `strings.xml`, вынесите переиспользуемое состояние в ViewModel/state holder, покройте сценарий Compose-тестом, проверьте на эмуляторе.
- **Данные/сеть:** соблюдайте направление зависимостей `presentation -> domain <- data`; DTO и Entity не должны попадать в UI. Маппинг — в `data/mapper`.
- **DI:** новые зависимости регистрируйте в существующих Hilt-модулях (`di/NetworkModule.kt`, `di/DatabaseModule.kt`, `di/RepositoryModule.kt`) или в новом модуле в пакете `di`.
- **Неизвестное поведение:** сначала найдите код и тесты, затем проверяйте предположения запуском тестов. Не додумывайте контракт API — проверьте DTO и фактический ответ сервера.
