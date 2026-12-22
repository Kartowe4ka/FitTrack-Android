# FitTrack — дневник тренировок для Android

**Учебный проект по дисциплине «Разработка Android» (УрФУ).** В одном приложении реализованы темы восьми домашних работ: от Kotlin-модели до HTTP-синхронизации и локальной базы Room.

[Исходный код (main)](https://github.com/Kartowe4ka/FitTrack-Android/tree/main) · [Все теги](https://github.com/Kartowe4ka/FitTrack-Android/tags) · [Материалы к защите](docs/DEFENSE_GUIDE.md) · [Проверочный список](docs/QA_CHECKLIST.md)

## Возможности приложения

- Создание тренировки с названием, типом, датой и цветом.
- Просмотр списка, редактирование, отметка о выполнении и удаление свайпом.
- Навигация между списком и редактором на Jetpack Compose.
- Сохранение тренировок в Room и работа без подключения к интернету.
- Локальная очередь изменений и предусмотренная синхронизация с учебным HTTP API (при наличии Bearer-токена).
- Обработка ошибок загрузки и сохранение более поздних локальных правок при завершении старого запроса.

## Домашние работы

Для сдачи подготовлены **ретроспективно восстановленные учебные снимки** проекта. Это отдельные состояния кода по темам курса, **не первоначальная хронология разработки**. Рабочая итоговая версия находится в ветке `main`.

| № | Модуль | Исходники по тегу | Пояснение |
|---|---|---|---|
| 1 | Kotlin: типы, модель, JSON и файловое хранение | [hw-01-v2](https://github.com/Kartowe4ka/FitTrack-Android/tree/hw-01-v2) | [HW01](homeworks/HW01.md) |
| 2 | Android SDK, Gradle, Splash Screen и логирование | [hw-02-v2](https://github.com/Kartowe4ka/FitTrack-Android/tree/hw-02-v2) | [HW02](homeworks/HW02.md) |
| 3 | UI на Jetpack Compose, редактор и выбор цвета | [hw-03-v2](https://github.com/Kartowe4ka/FitTrack-Android/tree/hw-03-v2) | [HW03](homeworks/HW03.md) |
| 4 | State, Navigation, список и удаление свайпом | [hw-04-v2](https://github.com/Kartowe4ka/FitTrack-Android/tree/hw-04-v2) | [HW04](homeworks/HW04.md) |
| 5 | MVI, reducer, внедрение зависимостей и тесты | [hw-05-v2](https://github.com/Kartowe4ka/FitTrack-Android/tree/hw-05-v2) | [HW05](homeworks/HW05.md) |
| 6 | Coroutines, Flow, файловый кэш и mock API | [hw-06-v2](https://github.com/Kartowe4ka/FitTrack-Android/tree/hw-06-v2) | [HW06](homeworks/HW06.md) |
| 7 | Retrofit, OkHttp и HTTP API | [hw-07-v3](https://github.com/Kartowe4ka/FitTrack-Android/tree/hw-07-v3) | [HW07](homeworks/HW07.md) |
| 8 | Room, DAO, Flow и миграция схемы | [hw-08-v1](https://github.com/Kartowe4ka/FitTrack-Android/tree/hw-08-v1) | [HW08](homeworks/HW08.md) |

Теги `hw-01-v2`–`hw-06-v2` исправляют обработку `uid` в JSON-парсере и добавляют unit-тесты. Тег `hw-07-v3` исправляет повтор HTTP-операции после конфликта ревизии и сверку локального списка с сервером; в нём добавлены тесты с имитацией API. Предыдущие версии сохранены для истории; `hw-07-v1` и `hw-07-v2` не используются для сдачи. Ветка `homework-history` содержит реконструированную последовательность первоначальных этапов.

## Технологии и архитектура

- **Kotlin**, Android SDK 35 (`minSdk 26`), Java 17, Gradle 8.11.1, Kotlin DSL.
- **Jetpack Compose + Material 3**, Navigation Compose, DatePicker и ColorPicker.
- **MVI / UDF:** иммутабельный `WorkoutsState`, действия `WorkoutsAction`, чистый reducer, `StateFlow` для состояния.
- **Coroutines / Flow:** асинхронная работа с локальными данными и сетью.
- **Retrofit + OkHttp:** HTTP-запросы, Bearer-interceptor, отдельные сетевые DTO и обработка ошибок.
- **Room:** отдельные `Entity` и `DAO`, запросы `suspend` / `Flow`, ручная миграция `MIGRATION_1_2`.
- **Ручной DI-контейнер:** `AppContainer` связывает зависимости; доменная модель отделена от сетевого и локального представлений.

Основные пакеты:

~~~text
app/src/main/java/ru/fittrack/app/
  model/          # Workout, типы, JSON
  data/           # репозиторий, файловое хранилище, заглушка API
    local/        # Room, DAO, миграция, импорт старого JSON
    remote/       # Retrofit и сетевые DTO
  di/             # AppContainer
  presentation/   # MVI-состояния, действия, reducer
  ui/             # экраны Jetpack Compose
homeworks/        # описания ДЗ №1–8
docs/             # инструкции, проверки и защита
~~~

## Запуск в Android Studio (Windows)

1. Открыть корень репозитория в **Android Studio** (File → Open).
2. Использовать **JDK 17** и установленный **Android SDK Platform 35**.
3. Если в каталоге `gradle/wrapper` отсутствует `gradle-wrapper.jar`, запустить `setup-windows.bat` или скопировать официальный JAR Gradle Wrapper из существующего Android-проекта.
4. Выполнить Gradle Sync.
5. Выбрать эмулятор **Pixel 4 / Android 15 (API 35)** и запустить конфигурацию `app`.

Если Windows-профиль содержит кириллицу и Gradle Test Executor не запускается, можно задать для Gradle отдельную папку без кириллицы:

~~~powershell
$env:GRADLE_USER_HOME = "C:\Android\GradleHome"
.\gradlew.bat --no-daemon --max-workers=1 testDebugUnitTest
.\gradlew.bat --no-daemon --max-workers=1 connectedDebugAndroidTest assembleDebug
~~~

Для инструментальных тестов эмулятор должен быть запущен. Для тестовой конфигурации с устаревшими версиями Android Studio/SDK Tools может появляться предупреждение о версии SDK XML — само по себе оно не означает провал сборки.

## Проверки и фактический статус

| Проверка | Результат |
|---|---|
| Сборка восьми учебных версий (APK + доступные unit-тесты) | Пройдена локально; исправленные версии `hw-01-v2`–`hw-06-v2`, `hw-07-v3` и `hw-08-v1` проверены |
| Сборка финального APK | `BUILD SUCCESSFUL` |
| Unit-тесты финального приложения | `BUILD SUCCESSFUL` |
| Инструментальный запуск на Pixel 4 | **1 тест, 0 ошибок, 0 пропущено** |
| Создание, редактирование, удаление тренировок | Проверено вручную |
| Сохранение после перезапуска и работа без Wi-Fi | Проверено вручную |
| Реальные запросы к учебному серверу | **Не проверены: нужен Bearer-токен преподавателя** |

Отчёты Gradle генерируются локально в `app/build/reports/`. Подробный план проверки — [docs/QA_CHECKLIST.md](docs/QA_CHECKLIST.md). Для `hw-07-v3` дополнительно выполнены unit-тесты с имитацией конфликтов ревизии и сверки серверных данных. Успешная сборка и mock-тесты не заменяют проверку реального HTTP-обмена.

## Подключение учебного API

Для ДЗ №7 используется учебный сервер, описанный в [материале модуля](https://hive.mrdekk.ru/android/07-url-loading/). Bearer-токен выдаёт преподаватель.

Добавьте параметр `FITTRACK_API_TOKEN=...` в **пользовательский** файл `gradle.properties` внутри фактически используемой папки `GRADLE_USER_HOME` (например, `C:\Android\GradleHome\gradle.properties`). После этого пересоберите debug-приложение. **Не добавляйте токен в репозиторий и не публикуйте APK со встроенным токеном.** Без токена приложение остаётся локальным.

Проверка ДЗ №7 с реальным сервером (GET/POST/PUT/DELETE, обработка ошибок и повторная синхронизация после офлайна) ещё требуется.

## Дополнительные материалы

- [Схема базы версии 1](docs/HW08_SCHEMA_V1.sql)
- [Разбор архитектурных замечаний с семинаров](docs/LECTURE_REVIEW.md)
- [Подготовка к защите](docs/DEFENSE_GUIDE.md)
- [Все домашние задания](homeworks/README.md)
- [Материал курса №8 — Persistence](https://hive.mrdekk.ru/android/08-persistence/)

> Проект учебный. Синхронизация с сервером и хранение токена в debug-сборке рассчитаны на демонстрацию в рамках курса, а не на публикацию приложения в магазине.
