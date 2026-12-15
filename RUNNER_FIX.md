# Исправление AndroidJUnitRunner

Заменены два файла:
- `app/build.gradle.kts`
- `gradle/libs.versions.toml`

Добавлена тестовая зависимость `androidx.test:runner:1.7.0` для `connectedDebugAndroidTest`.

Команды для запуска (PowerShell в C:\Android\FitTrack):

```powershell
$env:GRADLE_USER_HOME = "C:\Android\GradleHome"
.\gradlew.bat --no-daemon --max-workers=1 :app:connectedDebugAndroidTest :app:assembleDebug
```

Если инструментальный тест продолжит падать, пришлите полный новый лог: runner больше не должен быть причиной.
