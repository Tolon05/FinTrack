# FinTrack — управление личными финансами

Android-приложение для учёта доходов, расходов и месячных бюджетов. Данные хранятся локально (Room), интернет нужен только для обновления курсов валют.

## Возможности
- Главная: баланс, доходы и расходы за месяц, прогресс бюджета, последние операции.
- Транзакции: добавление, изменение, удаление, поиск, фильтры, сортировка.
- Категории: стандартные и свои, выбор иконки и цвета.
- Бюджеты: общий и по категориям, уведомления на 80% и 100%.
- Аналитика: круговая, столбчатая и линейная диаграммы, 5 периодов.
- Валюты (по умолчанию KGS): конвертер, кеш курсов, офлайн-работа.
- Настройки: темы, уведомления, напоминания, экспорт CSV, очистка данных.

## Технологии
Kotlin, Jetpack Compose, Material 3, Navigation Compose, MVVM + Clean Architecture, Hilt, Room, Coroutines/Flow/StateFlow, Retrofit, OkHttp, kotlinx.serialization, Preferences DataStore, WorkManager, NotificationCompat, JUnit, Compose UI Testing. minSdk 24, targetSdk 35.

## Архитектура
```mermaid
flowchart LR
  UI[Compose Screens] --> VM[ViewModel / UiState] --> UC[Use Cases] --> R[Repository]
  VM --> R
  R --> DB[(Room)]
  R --> API[Retrofit API]
  WM[WorkManager] --> R
```
Простые чтения идут из ViewModel прямо в Repository; расчёты и правила вынесены в Use Cases.

## База данных (версия 1)
```mermaid
erDiagram
  categories ||--o{ transactions : categoryId
  categories |o--o{ budgets : categoryId
  categories { long id string name string icon string color string type boolean isDefault }
  transactions { long id string title long amountMinor string type long categoryId string description string currencyCode long transactionDate long createdAt }
  budgets { long id string name long amountMinor string currencyCode long categoryId int year int month long createdAt }
  exchange_rates { long id string baseCurrency string targetCurrency double rate long updatedAt }
```
Суммы хранятся в минимальных единицах (`amountMinor`) и при конвертации не меняются. `categoryId = null` у бюджета означает общий бюджет. Для новых версий нужны явные `Migration`; разрушающая миграция не используется.

## API курсов
`GET https://open.er-api.com/v6/latest/USD` (без ключа). Используются поля `result`, `base_code`, `time_last_update_utc`, `time_last_update_unix`, `rates`. Синхронизация — каждые 12 часов при наличии сети. Источник: [Rates By Exchange Rate API](https://www.exchangerate-api.com).

## Запуск
1. Открыть папку проекта в свежей Android Studio (нужны JDK 17+ и Android SDK 35).
2. Дождаться Gradle Sync (первый раз нужен интернет).
3. Запустить конфигурацию `app` на эмуляторе или телефоне.

Release APK: `./gradlew assembleRelease` → `app/build/outputs/apk/release/`. Подписывается debug-ключом, для публикации нужен свой ключ.

## Тестирование
```
./gradlew test                      # unit-тесты
./gradlew lint
./gradlew connectedDebugAndroidTest # 3 UI-теста, нужен эмулятор
```
После отправки на GitHub те же проверки запускает `.github/workflows/android.yml`.

## Скриншоты
Добавьте после запуска в `docs/screenshots/`: главная, транзакции, бюджеты, аналитика, настройки — в светлой и тёмной темах.

## Соответствие требованиям
Пути относительно `app/src/main/java/com/fintrack/`.

| Требование ТЗ | Файлы |
|---|---|
| Dashboard | `presentation/screens/dashboard/`, `viewmodel/DashboardViewModel.kt` |
| Транзакции, детали, форма | `presentation/screens/transactions/`, `transaction_details/`, `add_transaction/` |
| Категории | `presentation/screens/categories/`, `data/local/database/FinTrackDatabase.kt` |
| Бюджеты | `presentation/screens/budgets/`, `domain/usecase/Calculations.kt` |
| Аналитика | `presentation/screens/analytics/`, `components/Charts.kt`, `domain/usecase/Analytics.kt` |
| Настройки, DataStore | `presentation/screens/settings/`, `datastore/` |
| Навигация | `presentation/navigation/Navigation.kt` |
| Состояния UI | `presentation/state/UiState.kt`, `components/Common.kt` |
| Room | `data/local/` |
| Retrofit, DTO | `data/remote/` |
| Repository | `domain/repository/`, `data/repository/implementation/` |
| Hilt | `di/` |
| WorkManager | `worker/` |
| Уведомления | `notification/` |
| Unit-тесты | `app/src/test/` |
| UI-тесты | `app/src/androidTest/` |
