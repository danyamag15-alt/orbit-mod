# Петрик Капусточка (Fabric, Minecraft 1.21.11, только клиент)

## Как собрать .jar (Windows)
1. Поставь Java 21 (JDK): https://adoptium.net/temurin/releases/?version=21
2. Распакуй архив в обычную папку (например C:\petrik).
3. Запусти build.bat. Первый раз качает Minecraft и Fabric, нужен интернет, это несколько минут.
4. Готовый файл: build\libs\petrik-kapustochka-1.0.0.jar

Linux/macOS: `sh gradlew build`.
Без Java на компе: залей содержимое папки (вместе с .github) в репозиторий на GitHub,
вкладка Actions -> build -> скачай petrik-mod.

Если сборка упала, скинь Claude весь текст ошибки.

## Как поставить
1. Fabric Loader для 1.21.11: https://fabricmc.net/use/installer/
2. Fabric API для 1.21.11: https://modrinth.com/mod/fabric-api
3. Fabric API и собранный jar - в папку mods.

## Что делает
- Петрик и Жёлтик бегают за тобой; отстали далеко - телепортируются.
- Смотришь на зверька ближе 3,5 блока и жмёшь клавишу инвентаря (E) - гладишь.
  Не смотришь - E открывает инвентарь как обычно.
- Петрик: прижимает уши, появляются капуста и сердечки, играет фраза из твоей записи
  (она нарезана на 8 кусков, они идут по очереди).
- Жёлтик: крутится на 360 и говорит твой звук.
- Клавиша K открывает меню, где каждого можно выключить и включить.
- Их видишь только ты.

## Что поменять
- Цвета и форму: tools/make_models.py, затем `python tools/make_models.py`.
- Звуки: src/main/resources/assets/petrik/sounds (ogg, моно). Длительности в тиках - в Companion.java.
