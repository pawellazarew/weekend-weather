# На выходные

Прогноз погоды на субботу и воскресенье для восьми городов. Приложение показывает температуру около полудня, её диапазон за день и почасовую вероятность осадков. Даты и время рассчитываются в часовом поясе города.

## Скриншоты

| | Суббота | Воскресенье | Выбор города |
|---|---|---|---|
| iOS | <img src="screenshots/ios-forecast.jpg" width="220" alt="Суббота на iOS"> | <img src="screenshots/ios-sunday.jpg" width="220" alt="Воскресенье на iOS"> | <img src="screenshots/ios-city.jpg" width="220" alt="Выбор города на iOS"> |
| Android | <img src="screenshots/android-forecast.jpg" width="220" alt="Суббота на Android"> | <img src="screenshots/android-sunday.jpg" width="220" alt="Воскресенье на Android"> | <img src="screenshots/android-city.jpg" width="220" alt="Выбор города на Android"> |

На iOS показан реальный прогноз Казани. На Android открыт встроенный пример с вымышленными данными, который работает без сети.

## Сборка

**iOS** — Xcode 26 или новее, iOS 26 или новее, XcodeGen.

```sh
cd ios
xcodegen generate
open WeekendWeather.xcodeproj
```

Запустите схему WeekendWeather в симуляторе iPhone.

**Android** — JDK 17, Android SDK 35, Build Tools 35.0.1. Минимальная версия Android — 8.0 (API 26).

```sh
cd android
./gradlew :app:assembleDebug
```

APK появится в `android/app/build/outputs/apk/debug/app-debug.apk`.

## Данные

Прогноз загружается из [Open-Meteo](https://open-meteo.com/en/docs) и хранится локально отдельно для каждого города. Если обновление не удалось, интерфейс показывает сохранённые данные с временем обновления. В меню выбора города доступен отдельный режим «Посмотреть пример» с вымышленными данными.

Геопозиция устройства не запрашивается. В API отправляются координаты выбранного города из встроенного списка. Бесплатная конечная точка Open-Meteo предназначена для некоммерческого использования. Для коммерческой интеграции предусмотрен тариф Open-Meteo. Данные прогноза распространяются по CC BY 4.0. [Тарифы и лицензирование](https://open-meteo.com/en/pricing)

Код и векторные иллюстрации распространяются под [лицензией MIT](LICENSE).
