<p align="center">
  <img src="docs/icon.png" alt="YoloSMS" width="112">
</p>

<h1 align="center">YoloSMS</h1>

<p align="center">Большой, плотный и круглый SMS-клиент для Android без доступа в интернет.</p>

<p align="center"><a href="https://github.com/pyfoldek/yolosms/releases/latest"><b>Скачать APK</b></a></p>

## Скриншоты

<p align="center">
  <img src="docs/screens/chats.png" width="23%" alt="Чаты">
  <img src="docs/screens/chat.png" width="23%" alt="Переписка">
  <img src="docs/screens/settings.png" width="23%" alt="Настройки">
  <img src="docs/screens/dark.png" width="23%" alt="Тёмная тема">
</p>

## Приватность

- У приложения нет разрешения на интернет: сообщения некуда отправить. MMS передаёт сама система.
- Блокировка приложения отпечатком, лицом или PIN телефона
- Скрытые чаты: пропадают из списка, поиска и виджета, а в уведомлении нет ни имени, ни текста
- Режим «от чужих глаз»: тексты в списке чатов и виджете закрыты
- Из ссылок убираются метки слежки, о подозрительных адресах приложение предупреждает
- Запрет снимков экрана, автоудаление одноразовых кодов

## Удобство

- Код из SMS копируется одной кнопкой прямо из уведомления или чата
- Фильтры: непрочитанные, люди, сервисы, коды
- Отложенная отправка, отмена отправки, резервные копии, блокировка номеров, свайпы

## Оформление

- Material Design 3, тёмная тема и AMOLED
- Двенадцать цветовых схем, одна из них берёт цвета с обоев (Android 12+), или свой цвет
- Скругления, плотность списка, фон чата, форма аватарок, цвет пузырей

## Какой файл скачать

`arm64-v8a` подходит почти всем телефонам. Если не уверены, берите `universal`. Нужен Android 6.0 или новее.

## Сборка

```bash
./gradlew :presentation:assembleRelease
```

Нужны JDK 17 и ключ подписи `presentation/my-release-key.keystore`. APK для релизов собирает [GitHub Actions](.github/workflows/build.yml): там же приложение запускается в эмуляторе и проходит по основным экранам.

## Лицензия

[GPL v3](LICENSE). Форк [QUIK](https://github.com/octoshrimpy/quik), который продолжает [QKSMS](https://github.com/moezbhatti/qksms) Моэза Бхатти. Оформление в духе [Yologram](https://github.com/pyfoldek/yologram).
