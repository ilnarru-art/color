# ColorFinder (Android)

Порт iOS-приложения для определения цвета: камера, прицел в центре, название цвета, HEX, RGB,
кнопки «Стоп», «Копировать», «Фонарик».

## Как собрать APK

1. Установи Android Studio (Ladybug или новее).
2. File → Open → выбери папку ColorFinder. Дождись синхронизации Gradle (нужен интернет).
3. Build → Build Bundle(s) / APK(s) → Build APK(s).
4. Готовый файл: `app/build/outputs/apk/debug/app-debug.apk`.

Из командной строки (если установлен Gradle и Android SDK):

    gradle assembleDebug

## Установка на телефон

Скопируй app-debug.apk на телефон, разреши установку из неизвестных источников и открой файл.
Или подключи телефон по USB с включённой отладкой и нажми Run в Android Studio.

## Параметры

- minSdk 24 (Android 7.0), targetSdk 34
- Цвет берётся усреднением квадрата 13×13 пикселей в центре кадра
- Список названий цветов: app/src/main/java/com/example/colorfinder/ColorNames.kt
