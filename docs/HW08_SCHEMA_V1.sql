-- Историческая схема ДЗ08 версии 1, нужная для ручной проверки миграции.
-- В версии 2 колонка type TEXT преобразуется в typeCode INTEGER.
CREATE TABLE IF NOT EXISTS workouts (
    uid TEXT NOT NULL PRIMARY KEY,
    title TEXT NOT NULL,
    type TEXT NOT NULL,
    colorArgb INTEGER NOT NULL,
    scheduledAtEpochMillis INTEGER,
    isDone INTEGER NOT NULL,
    createdAtEpochSeconds INTEGER NOT NULL,
    changedAtEpochSeconds INTEGER NOT NULL,
    dirty INTEGER NOT NULL,
    deleted INTEGER NOT NULL,
    localVersion INTEGER NOT NULL
);
