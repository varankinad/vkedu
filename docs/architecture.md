# Архитектура VkEducation

Проект — Android-приложение (`:app`) на Kotlin с Jetpack Compose, Hilt, Retrofit и Room. Код разделён по слоям: `presentation`, `domain`, `data` и `di`. Направление зависимостей: UI и ViewModel зависят от `domain`, реализация `data` зависит от `domain`; `domain` не знает об Android, Retrofit и Room.

## Пакеты

| Пакет | Ответственность | Основные файлы |
|---|---|---|
| `presentation` | Экраны и элементы Compose, ViewModel, UI-состояния и односторонние потоки данных (state down, events up). | [`presentation/appslist/AppsListScreen.kt`](../app/src/main/java/com/example/vkedu/presentation/appslist/AppsListScreen.kt), [`presentation/viewmodel/AppsViewModel.kt`](../app/src/main/java/com/example/vkedu/presentation/viewmodel/AppsViewModel.kt), [`presentation/viewmodel/AppDetailsViewModel.kt`](../app/src/main/java/com/example/vkedu/presentation/viewmodel/AppDetailsViewModel.kt), [`presentation/viewmodel/AppDetailsState.kt`](../app/src/main/java/com/example/vkedu/presentation/viewmodel/AppDetailsState.kt) |
| `domain` | Бизнес-модели, интерфейс репозитория и use case'ы. Не зависит от Android, Retrofit и Room; из внешнего — только `javax.inject.Inject` на конструкторах. | [`domain/model/App.kt`](../app/src/main/java/com/example/vkedu/domain/model/App.kt), [`domain/repository/AppRepository.kt`](../app/src/main/java/com/example/vkedu/domain/repository/AppRepository.kt), [`domain/usecase/GetAppByIdUseCase.kt`](../app/src/main/java/com/example/vkedu/domain/usecase/GetAppByIdUseCase.kt), [`domain/usecase/ToggleWishlistUseCase.kt`](../app/src/main/java/com/example/vkedu/domain/usecase/ToggleWishlistUseCase.kt) |
| `data` | Реализация репозитория: сеть (Retrofit + DTO), локальный кэш (Room + Entity/DAO), мапперы DTO/Entity/domain. | [`data/remote/api/CatalogHttpApi.kt`](../app/src/main/java/com/example/vkedu/data/remote/api/CatalogHttpApi.kt), [`data/remote/dto/AppDetailDto.kt`](../app/src/main/java/com/example/vkedu/data/remote/dto/AppDetailDto.kt), [`data/local/AppDatabase.kt`](../app/src/main/java/com/example/vkedu/data/local/AppDatabase.kt), [`data/local/AppDetailsDao.kt`](../app/src/main/java/com/example/vkedu/data/local/AppDetailsDao.kt), [`data/mapper/AppMapper.kt`](../app/src/main/java/com/example/vkedu/data/mapper/AppMapper.kt), [`data/repository/AppRepositoryImpl.kt`](../app/src/main/java/com/example/vkedu/data/repository/AppRepositoryImpl.kt) |
| `di` | Hilt-модули: создание сетевых клиентов, базы данных и DAO, привязка интерфейса репозитория к реализации. | [`di/NetworkModule.kt`](../app/src/main/java/com/example/vkedu/di/NetworkModule.kt), [`di/DatabaseModule.kt`](../app/src/main/java/com/example/vkedu/di/DatabaseModule.kt), [`di/RepositoryModule.kt`](../app/src/main/java/com/example/vkedu/di/RepositoryModule.kt) |

Особенности текущего дерева:

- Точка входа и экраны верхнего уровня лежат в корневом пакете `com.example.vkedu`: [`MainActivity.kt`](../app/src/main/java/com/example/vkedu/MainActivity.kt) (навигация), [`AppDetails.kt`](../app/src/main/java/com/example/vkedu/AppDetails.kt) (карточка приложения). Это presentation-слой, хотя пакет `presentation` он не содержит.
- [`presentation/appslist/App.kt`](../app/src/main/java/com/example/vkedu/presentation/appslist/App.kt) и [`presentation/appslist/Category.kt`](../app/src/main/java/com/example/vkedu/presentation/appslist/Category.kt) — старые UI-модели, используемые только устаревшим [`SimilarApps.kt`](../app/src/main/java/com/example/vkedu/SimilarApps.kt). Актуальные экраны работают с `domain.model.App` и `domain.model.Category`.
- `data/dto/AppDto.kt`, `data/source/AppsDataSource.kt` и `data/mapper/CategoryMapper.kt` — наследие локальных данных; основной экран каталога и карточка их не используют. `AppsDataSource` нужен тесту бенчмарка рейтингов ([`RatingsBenchmarkTest.kt`](../app/src/test/java/com/example/vkedu/data/repository/RatingsBenchmarkTest.kt)), `CategoryMapper` — своему тесту [`CategoryMapperTest.kt`](../app/src/test/java/com/example/vkedu/data/mapper/CategoryMapperTest.kt).

## Как карточка приложения получает данные

Последовательность для маршрута `app_details/{appId}`:

1. **Навигация и создание ViewModel.** В [`MainActivity.kt`](../app/src/main/java/com/example/vkedu/MainActivity.kt) `NavHost` объявляет маршрут с аргументом `appId`; при переходе в карточку вызывается `AppDetailsScreen`, которому передаётся `hiltViewModel<AppDetailsViewModel>(backStackEntry)` ([строки 54–65](../app/src/main/java/com/example/vkedu/MainActivity.kt#L54-L65)). Аргумент маршрута автоматически попадает в `SavedStateHandle` ViewModel.
2. **Запуск загрузки.** [`AppDetailsViewModel`](../app/src/main/java/com/example/vkedu/presentation/viewmodel/AppDetailsViewModel.kt#L18-L87) помечен `@HiltViewModel`. В `init` вызывается `loadApp()`, который достаёт `appId` из `SavedStateHandle`, ставит состояние `AppDetailsState.Loading` и в `viewModelScope` собирает `Flow`, полученный из `GetAppByIdUseCase(id)`.
3. **Use case и репозиторий.** [`GetAppByIdUseCase`](../app/src/main/java/com/example/vkedu/domain/usecase/GetAppByIdUseCase.kt#L10-L16) сначала вызывает `appRepository.getAppById(id)` (однократная загрузка, ошибка превращается в исключение через `getOrThrow()`), а затем подписывается на `appRepository.observeAppDetails(app.id)` через `emitAll`.
4. **Сеть и кэш.** [`AppRepositoryImpl`](../app/src/main/java/com/example/vkedu/data/repository/AppRepositoryImpl.kt#L52-L74):
   - `getAppById(id)` вызывает `CatalogApi.getAppDetail(id)`. Реализация `CatalogApi` создаётся в [`NetworkModule`](../app/src/main/java/com/example/vkedu/di/NetworkModule.kt#L42-L50) и делегирует запрос в Retrofit-интерфейс [`CatalogHttpApi`](../app/src/main/java/com/example/vkedu/data/remote/api/CatalogHttpApi.kt#L8-L14) (`GET catalog/{id}`);
   - ответ `AppDetailDto` маппится в доменную модель [`App`](../app/src/main/java/com/example/vkedu/domain/model/App.kt) через [`AppDetailDto.toDomain()`](../app/src/main/java/com/example/vkedu/data/mapper/AppMapper.kt#L23-L35);
   - успешный ответ сохраняется в Room через `AppDetailsDao.cacheAppDetails` ([`AppDetailsDao.kt`](../app/src/main/java/com/example/vkedu/data/local/AppDetailsDao.kt#L23-L29)), при этом сохраняется локальный статус `isInWishlist`;
   - если сеть недоступна, `getAppById` возвращает ранее сохранённую строку из Room, иначе — `Result.failure`;
   - `observeAppDetails(id)` возвращает `Flow<App>` из `AppDetailsDao.getAppDetails(id)`: `null` до первой записи отфильтровывается, дубликаты убираются `distinctUntilChanged()`, а `AppDetailsEntity` маппится в `App` через [`toDomain()`](../app/src/main/java/com/example/vkedu/data/mapper/AppMapper.kt#L37-L48).
5. **Обновление состояния.** Когда `Flow` из Room эмитит `App`, `AppDetailsViewModel` обновляет `MutableStateFlow` `_state`: создаёт `AppDetailsState.Content(app)` или делает `copy(app = app)` у уже существующего `Content` ([строки 65–87](../app/src/main/java/com/example/vkedu/presentation/viewmodel/AppDetailsViewModel.kt#L65-L87)). Так сохраняются `installState` и другие UI-поля. Ошибка загрузки без кэша переводит экран в `AppDetailsState.Error`; `retry()` повторяет загрузку из состояния ошибки. Полноэкранный просмотр снимков хранится отдельно в `viewerState: StateFlow<ScreenshotViewerState?>` и управляется `openScreenshot(index)` / `previousScreenshot()` / `nextScreenshot()` / `closeScreenshot()` ([строки 28–63](../app/src/main/java/com/example/vkedu/presentation/viewmodel/AppDetailsViewModel.kt#L28-L63)).
6. **Изменение wishlist.** [`toggleWishlistUseCase`](../app/src/main/java/com/example/vkedu/domain/usecase/ToggleWishlistUseCase.kt#L6-L10) вызывает `AppRepository.toggleWishlist(id)`, тот — транзакцию `AppDetailsDao.toggleWishlist` в Room. Room эмитит изменённую строку в `Flow`, подписка `observeAppDetails` получает новый `App`, ViewModel делает `copy(app = ...)`, и UI перерисовывается без отдельного локального флага.

### Как Compose узнаёт об изменении состояния

В [`AppDetails.kt`](../app/src/main/java/com/example/vkedu/AppDetails.kt#L63-L86) `AppDetailsScreen` получает ViewModel через `hiltViewModel()` и подписывается на состояние:

```kotlin
val state by viewModel.state.collectAsStateWithLifecycle()
val viewerState by viewModel.viewerState.collectAsStateWithLifecycle()
AppDetailsContent(state = state, ...)
```

- `viewModel.state` — это `StateFlow<AppDetailsState>`, обёрнутый в `asStateFlow()` ([`AppDetailsViewModel.kt`](../app/src/main/java/com/example/vkedu/presentation/viewmodel/AppDetailsViewModel.kt#L25-L26)). Второй поток, `viewerState`, аналогично сообщает о открытом полноэкранном просмотре снимков.
- `collectAsStateWithLifecycle()` собирает Flow только пока lifecycle владельца (экрана/активности) не менее `STARTED`, и при новой эмиссии обновляет Compose `State`. Чтение `state` в `AppDetailsContent` вызывает рекомпозицию затронутых Composable.
- `AppDetailsContent` — stateless-функция: получает данные и колбэки (`onInstallClick`, `onToggleWishlist`, `onRetry`, `onBack`, `onShowcaseAppClick`) и не обращается к ViewModel напрямую. Это упрощает preview и Compose-тесты.
- Список приложений устроен аналогично: [`AppsListScreen`](../app/src/main/java/com/example/vkedu/presentation/appslist/AppsListScreen.kt#L40-L60) собирает несколько `StateFlow` из [`AppsViewModel`](../app/src/main/java/com/example/vkedu/presentation/viewmodel/AppsViewModel.kt#L23-L45) через `collectAsStateWithLifecycle()`.
- Снимки в карточке загружаются Coil через `AsyncImage` из `state.app.screenshotUrlList` ([`AppDetails.kt`](../app/src/main/java/com/example/vkedu/AppDetails.kt#L353-L381)); сам список URL приходит из `App` и обновляется тем же потоком состояния. Нажатие на снимок вызывает `openScreenshot(index)`, а `ScreenshotViewer` показывает полноэкранный `Dialog` с `rememberAsyncImagePainter`, счётчиком и кнопками навигации ([`AppDetails.kt`](../app/src/main/java/com/example/vkedu/AppDetails.kt#L383-L511)).

## Как ViewModel получает зависимости

DI построен на Hilt:

- [`VkeduApplication`](../app/src/main/java/com/example/vkedu/VkeduApplication.kt) помечен `@HiltAndroidApp`, а [`MainActivity`](../app/src/main/java/com/example/vkedu/MainActivity.kt#L24-L25) — `@AndroidEntryPoint`.
- `AppDetailsViewModel` помечен `@HiltViewModel`, а его конструктор — `@Inject`:

  ```kotlin
  @HiltViewModel
  class AppDetailsViewModel @Inject constructor(
      private val getAppByIdUseCase: GetAppByIdUseCase,
      private val toggleWishlistUseCase: ToggleWishlistUseCase,
      savedStateHandle: SavedStateHandle,
  ) : ViewModel()
  ```

  Hilt сам создаёт фабрику ViewModel и предоставляет `SavedStateHandle` с аргументами навигации. В Compose (`MainActivity.kt` / `AppDetails.kt`) используется `hiltViewModel()`.

- Use case'ы имеют `@Inject constructor(private val appRepository: AppRepository)`, например [`GetAppByIdUseCase`](../app/src/main/java/com/example/vkedu/domain/usecase/GetAppByIdUseCase.kt#L10-L12). Их создаёт Hilt.
- Интерфейс `AppRepository` привязан к `AppRepositoryImpl` в [`RepositoryModule`](../app/src/main/java/com/example/vkedu/di/RepositoryModule.kt#L10-L16):

  ```kotlin
  @Module
  @InstallIn(SingletonComponent::class)
  abstract class RepositoryModule {
      @Binds
      abstract fun bindAppRepository(impl: AppRepositoryImpl): AppRepository
  }
  ```

- `AppRepositoryImpl` получает `CatalogApi` и `AppDetailsDao` через `@Inject constructor`. `CatalogApi` (вместе с Retrofit и OkHttpClient) и `AppDatabase` создаются `@Provides @Singleton`-методами в [`NetworkModule`](../app/src/main/java/com/example/vkedu/di/NetworkModule.kt#L14-L50) и [`DatabaseModule`](../app/src/main/java/com/example/vkedu/di/DatabaseModule.kt#L14-L24), установленных в `SingletonComponent` (то есть живут как singleton на приложение). `provideAppDetailsDao` в `DatabaseModule` не помечен `@Singleton` и просто берёт DAO из singleton-базы, поэтому отдельного кэша у DAO нет.
- В тестах Hilt не используется: ViewModel создаётся напрямую с fake-репозиторием и `SavedStateHandle`, как в [`AppDetailsViewModelTest`](../app/src/test/java/com/example/vkedu/presentation/viewmodel/AppDetailsViewModelTest.kt#L609-L623).

Итого цепочка зависимостей карточки: `AppDetailsScreen` → `hiltViewModel()` → `AppDetailsViewModel` → `GetAppByIdUseCase` / `ToggleWishlistUseCase` → `AppRepository` (биндинг на `AppRepositoryImpl`) → `CatalogApi` (Retrofit) и `AppDetailsDao` (Room). Состояние поднимается обратно в Compose через `StateFlow` и `collectAsStateWithLifecycle()`; изменения в Room автоматически доходят до UI как новые эмиссии `Flow`.
