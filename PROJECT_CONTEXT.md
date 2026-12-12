# Rise & Solve Alarm Clock

Kotlin, Jetpack Compose Material 3, модуль `app`, пакет `com.example.alarmnew`, minSdk 24, targetSdk 37. [Релиз 1.1.0](https://github.com/lKreKerl/rise-and-solve-alarm-clock/releases/tag/v1.1.0) (`versionCode 3`, `93b4042`) содержит подписанный APK и `SHA256SUMS.txt`. Для обновлений нужен тот же ключ. Ключ и пароли хранятся вне Git.

## Поведение и код

- `ui/AlarmApp`, `AlarmTimeText`. Сохранение всегда включает будильник. Вверху отсчёт до ближайшего, внизу сообщение о сохранённом. Дни в одну строку, без дней — одно срабатывание. Системная мелодия общая или своя, отсрочка 5 минут.
- `alarm/AlarmController`, `AlarmScheduler`, `AlarmReceiver`. Точные сигналы, повторы, восстановление после загрузки, обновления и смены времени. Репозитории поддерживают Direct Boot.
- `RingingService`, `RingingActivity`, `AlarmSignal`. С заданиями первые 15 секунд тихо. Касание или ввод останавливает звук и вибрацию и сбрасывает таймер. Через 15 секунд бездействия оба сигнала возвращаются. Без заданий оба включаются сразу.
- `AlarmTasks`, `ChallengeGames`, `Maze`, `ui/TaskSettingsEditor`, `RingingChallenges`, `ChallengeRounds`. 11 заданий с примерами, сложностью и повторами. Все или случайные N из M без дубликатов при каждом звонке. Арифметика, память и «Догони меня» используют старые поля, остальные — `options` по имени задания.
- `ui/theme` поддерживает Material и Liquid Glass, акцент и светлую, тёмную или системную тему. Строки EN/RU в `res/values` и `values-ru`. Выбор языка приложения доступен с Android 13.

## Работа и проверка

Один этап должен укладываться в пять часов. Писать простой читаемый Kotlin, сохранять рабочую версию и запускать проверки в конце этапа. После готового изменения сделать коммит и отправить `main` на GitHub. Физический телефон не использовать, разрешена проверка на компьютере и в Android Emulator. Не включать в коммит посторонние локальные файлы.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

JDK из Android Studio (`jbr`). AVD `Medium_Phone_API_37.0`, команды только с `adb -s emulator-<порт>`. Проверить редактирование выключенного будильника, экран блокировки, таймер обоих сигналов, прохождение и остановку, отсрочку, оба языка и стиля. Тесты заданий — `ChallengeGamesTest` и `ChallengeRoundTest`.
