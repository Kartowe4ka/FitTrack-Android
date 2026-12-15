# Подготовка к защите FitTrack: 8 домашних работ

1. **Kotlin** — `Workout` с `val`, enum, nullable датой, `copy`; `WorkoutJson` — сериализация отдельно, повреждённый UUID даёт `null`, FileStorage сохраняет список на диск.
2. **SDK** — `compileSdk` / `minSdk` / `targetSdk`, Kotlin DSL, версии через TOML, адаптивная иконка, Splash Screen, Timber/Logcat.
3. **Compose** — `EditWorkoutScreen`, многострочное поле, DatePicker, Checkbox, цвет карточки, независимая палитра; UI — функция состояния.
4. **Navigation** — три маршрута, `NavHost`, передаём uid, отдельный Editor ViewModel, свайп, динамическая высота LazyColumn. Если заявлено усложнение с анимацией — показать, что она отличается от стандартной.
5. **Architecture** — domain/network/Room entity не смешаны; UI пишет Action, reducer строит `WorkoutsState`, зависимости задаются `AppContainer`.
6. **Concurrency** — файловый `WorkoutCache` + `FakeWorkoutApi` остались как пример этапа 6. В финальном приложении Room `Flow`, suspend-DAO, `viewModelScope`, без глобального `GlobalScope`. Ошибки идут через одноразовый `Channel`.
7. **Networking** — Retrofit GET/POST/PUT/DELETE `/objects`, Bearer interceptor, обязательный revision, UUID и `payload` со схемой. Без учебного токена offline-only. При ошибке локальные данные не откатываются.
8. **Persistence** — Room v2, DAO, `withTransaction`, наблюдение Flow, ручное `MIGRATION_1_2` из строки категории в число. Инструментальный тест создаёт БД v1 и проверяет обновление.

### Вопросы, которые могут задать

- Почему `Instant` / `LocalDateTime`, а не числа или строки?
- Почему при неверном UUID нельзя придумать новый?
- Чем payload DTO отличается от Room Entity и Workout?
- Почему `Room` и Retrofit созданы в контейнере и не в UI?
- Зачем `X-Last-Known-Revision` и что означает `unsynchronizedData`?
- Что произойдёт при ошибке POST после локального сохранения?
- Что произойдёт при втором изменении, пока ещё выполняется первый HTTP-запрос?
- Почему `pendingCount` хранится в Room и переживает перезапуск?
- Почему миграция создаёт новую таблицу вместо `ALTER COLUMN`?
- Как доказать, что миграция срабатывает на установленной старой версии БД?
- Как надо хранить секреты и почему токен в debug APK — лишь учебный компромисс?

**Защита считается подготовленной после реальной сборки и демонстрации.** Этот файл — сценарий, а не заявление об успешных тестах.
