# Borya Reloaded

Неофициальный фанатский форк мода «Боря» от DoNila для Minecraft 26.3 (Fabric).
Оригинал и его автор: https://t.me/mcfriend_borya. Это не официальное продолжение.

Канал форка: https://t.me/boryareloaded
Исходники: https://github.com/pien-cat/borya-reloaded

## Разрешение автора

Автор оригинала разрешил дорабатывать и распространять мод, запретив монетизацию:
- https://t.me/mcfriend_borya/9 (28.11.2026): «создавайте дополнения для мода. Крч делайте шо хотите с борей!»
- https://t.me/mcfriend_borya/10 (28.11.2026): «Рас уж начали сами допиливать борю, не монетезируйте его никак.»

Borya Reloaded бесплатный: без платных версий, подписок и рекламы. Авторство оригинала — DoNila.
Если используете этот код дальше — тоже без монетизации и с указанием DoNila.

## Установка

Скачать jar: https://github.com/pien-cat/borya-reloaded/releases

Нужно строго:
- Minecraft **26.3**;
- Fabric Loader **0.19.3** или новее;
- Fabric API **для 26.3** (проверено на 0.161.0+26.3): https://modrinth.com/mod/fabric-api/versions?g=26.3 — берите файл с `+26.3` в имени. Fabric API для 26.4 (`+26.4`) на 26.3 не запустится: «Incompatible mods found».
- Java 25.

Jar кладётся в папку `mods`. Другие моды не обязательны.

Игра не запускается — пришлите `logs/latest.log` или `crash-reports/crash-….txt` из папки игры.

Боря ведёт себя странно — нажмите **B**, опишите, что случилось, и пришлите `logs/latest.log` в канал.

## Совместимые моды

Все необязательны: Боря работает и без них. Ставьте версии **под 26.3**.

| Мод | Что Боря с ним умеет |
|---|---|
| [Farmer's Delight Refabricated](https://modrinth.com/mod/farmers-delight-refabricated) | сажает и собирает культуры, готовит в кастрюле и на доске, складывает блюда |
| [Rustic Delight](https://modrinth.com/mod/rustic-delight) | культуры (перцы, хлопок, кофе) и блюда |
| [More Delight](https://modrinth.com/mod/more-delight) | блюда — в еду на складе |
| [Crate Delight](https://modrinth.com/mod/crate-delight) | ящики и мешки с едой — на склад |
| [Storage Delight](https://modrinth.com/mod/storage-delight) | шкафы, ящики и комоды считает сундуками склада |
| [Croptopia](https://www.curseforge.com/minecraft/mc-mods/croptopia) (+ [EpheroLib](https://www.curseforge.com/minecraft/mc-mods/epherolib)) | культуры, фруктовые деревья, дикие грядки, готовка |
| [Let's Do Vinery](https://modrinth.com/mod/lets-do-vinery), [Bakery](https://modrinth.com/mod/lets-do-bakery), [Farm & Charm](https://modrinth.com/mod/lets-do-farm-charm) | вино, выпечка, станции готовки. Официальных сборок под 26.3 на 16.12 нет |
| [Biomes O' Plenty](https://modrinth.com/mod/biomes-o-plenty) | рубит деревья и сажает саженцы мода |
| [Alex's Caves Continued](https://modrinth.com/mod/alexs-caves-continued) | копает руды мода (урановую не трогает), знает его зверей и мобов |
| [Alex's Mobs Continued](https://modrinth.com/mod/alexs-mobs-continued) | отличает хищников от мирных, реагирует на зверей |
| [Naturalist](https://modrinth.com/mod/naturalist) | то же для зверей Naturalist |
| [Waystones](https://modrinth.com/mod/waystones), [Ender Nexus](https://modrinth.com/mod/ender-nexus) | после твоего телепорта Боря догоняет тебя |
| [FallingTree](https://modrinth.com/mod/fallingtree), [VeinMiner](https://modrinth.com/mod/veinminer) | не мешают: Боря рубит и копает как обычно |

Совместимость сделана через общие теги, без жёстких зависимостей. Глубже с Alex's Caves (биомы, опасные блоки) — в планах.

## Что нового в 1.0.2

- Экран «Как управлять Борей»: после первой встречи и кнопкой «Помощь» в настройках (J) — клавиши (R колесо, K навыки, J настройки, H окно Бори, B странность) и ссылки на канал, исходники и оригинал.
- «Реплики» в настройках (J), «Общее»: что говорит Боря — в чате и на экране, только в чате или только на экране. Своя настройка у каждого игрока.

## Что нового в 1.0

- Перенос на 26.3.
- Мультиплеер: у каждого игрока свой Боря (до 4), свои навыки; имя и один из 10 окрасов.
- Новые ветки навыков: Дружба, Садовничество, Животноводство; новые узлы шахты.
- Звери-друзья: приручение до трёх, купание, расчёсывание, ревность; на ночь и в дождь Боря уводит их домой и закрывает дверь, защищает мечом даже от толпы зомби.
- Алмазы, «Накопай угля», рыбалка, «Повоюем», «Проводи домой», лестницы, склад по категориям.
- Окно настроек (J): дом углами, зоны огорода и фермы, болтливость, цвет свечения, обращение она/он/нейтрально.
- Сотни новых реплик; реакции на игрока и на мир вокруг (закат, гроза, фазы луны), ~180 мобов из модов.
- Совместимость с Farmer's Delight, Croptopia, Let's Do, Storage Delight, Biomes O' Plenty, Alex's Caves, Alex's Mobs, Naturalist — через общие теги, без жёстких зависимостей.
- Около двадцати исправлений беты оригинала.

## Сборка из исходников

Исходники — полное дерево мода в именах Mojang (`src/main/java`, `src/main/resources`). Gradle/Loom не используется.

```sh
OUT=work/port26-jar tools/port/jar26.sh
```

`jar26.sh`:
1. `compile26.sh` — javac против 26.3 с classpath из `work/port26/cp.txt` (копия jar игры, где всё public: `tools/port/java/AllPublic.java`);
2. строгая проверка против настоящего jar игры — доступ к закрытым членам игры не соберётся;
3. упаковка `mcfriend-<версия>-26.3.jar`;
4. `CheckMixins` — каждый селектор миксина обязан найти цель.

Окружение `work/port26` (jar игры, библиотеки Fabric, `cp.txt`) в репозиторий не входит, его нужно собрать под свою машину.
Переменные: `WORK` — папка окружения (по умолчанию `./work`), `JH` — папка `bin` с Java 25.
