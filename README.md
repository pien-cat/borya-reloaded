# Borya Reloaded

Неофициальный фанатский форк мода «Боря» от DoNila для Minecraft 26.3 (Fabric).
Оригинал и его автор: https://t.me/mcfriend_borya. Это не официальное продолжение.

Канал форка (новости, вопросы, баги): [t.me/boryareloaded](https://t.me/boryareloaded)
Исходники: https://github.com/pien-cat/borya-reloaded

## Разрешение автора

Автор оригинала разрешил дорабатывать и распространять мод, запретив монетизацию:
- https://t.me/mcfriend_borya/9 (28.11.2026): «создавайте дополнения для мода. Крч делайте шо хотите с борей!»
- https://t.me/mcfriend_borya/10 (28.11.2026): «Рас уж начали сами допиливать борю, не монетезируйте его никак.»

Borya Reloaded бесплатный: без платных версий, подписок и рекламы. Авторство оригинала — DoNila.
Если используете этот код дальше — тоже без монетизации и с указанием DoNila.


## Авторы и лицензия

- **DoNila** — автор оригинального мода: персонаж, модель, звуки, основа ИИ (~80 % текущего кода, 26.3).
- **silentaloud** — форк: перенос на новые версии Minecraft, новые механики и интеграции (~20 % кода, 31 % реплик).

Цифры и методика — `docs/АВТОРСТВО.md`. Условия — `LICENSE.md`: часть DoNila — все права у автора, используется с его разрешения;
доработки форка — PolyForm Noncommercial 1.0.0; установщик — MIT. Монетизация запрещена.

## Установка

Скачать jar: https://github.com/pien-cat/borya-reloaded/releases

Мод работает на Minecraft **26.3**. Что нужно:
- Minecraft **26.3**;
- Fabric Loader **0.19.3** или новее;
- Fabric API **под 26.3** (проверено на 0.161.0+26.3): https://modrinth.com/mod/fabric-api/versions?g=26.3
- Java 25.

> Частая ошибка: Fabric API **не той версии**. Нужен файл, у которого в имени `+26.3`, например `fabric-api-0.161.0+26.3.jar`. Файл с `+26.4` — это Fabric API для Minecraft 26.4, а не для 26.3: с ним Fabric напишет «Incompatible mods found» и не запустит игру. Сам Боря тут ни при чём — замените Fabric API на версию `+26.3`.

Jar кладётся в папку `mods`. Другие моды не обязательны.

Игра не запускается — пришлите `logs/latest.log` или `crash-reports/crash-….txt` из папки игры в Telegram-канал форка: [t.me/boryareloaded](https://t.me/boryareloaded).

Боря ведёт себя странно — нажмите **B**, опишите, что случилось (отметка запишется в лог), и пришлите `logs/latest.log` в Telegram-канал форка: [t.me/boryareloaded](https://t.me/boryareloaded).

## Совместимые моды

Все необязательны: Боря работает и без них. Ставьте версии **под 26.3**. Fabric API нужен всем (он и так стоит ради Бори); остальные зависимости — в последнем столбце, ссылки ведут сразу на версии под 26.3.

| Мод | Что Боря с ним умеет | Нужно поставить ещё |
|---|---|---|
| [Farmer's Delight Refabricated](https://modrinth.com/mod/farmers-delight-refabricated/versions?g=26.3) | сажает и собирает культуры, готовит в кастрюле и на доске, складывает блюда | — |
| [Rustic Delight](https://modrinth.com/mod/rustic-delight/versions?g=26.3) | культуры (перцы, хлопок, кофе) и блюда | [Farmer's Delight Refabricated](https://modrinth.com/mod/farmers-delight-refabricated/versions?g=26.3), [Cloth Config](https://modrinth.com/mod/cloth-config/versions?g=26.3) |
| [More Delight](https://modrinth.com/mod/more-delight/versions?g=26.3) | блюда — в еду на складе | [Farmer's Delight Refabricated](https://modrinth.com/mod/farmers-delight-refabricated/versions?g=26.3), [Delight Lib](https://modrinth.com/mod/delight-lib/versions?g=26.3) |
| [Crate Delight](https://modrinth.com/mod/crate-delight/versions?g=26.3) | ящики и мешки с едой — на склад | — |
| [Storage Delight](https://modrinth.com/mod/storage-delight/versions?g=26.3) | шкафы, ящики и комоды считает сундуками склада | — |
| [Croptopia](https://www.curseforge.com/minecraft/mc-mods/croptopia) | культуры, фруктовые деревья, дикие грядки, готовка | [EpheroLib](https://www.curseforge.com/minecraft/mc-mods/epherolib) |
| [Let's Do Vinery](https://modrinth.com/mod/lets-do-vinery), [Bakery](https://modrinth.com/mod/lets-do-bakery-farmcharm-compat), [Farm & Charm](https://modrinth.com/mod/lets-do-farm-charm) | вино, выпечка, станции готовки. Официально только 1.21.1 — под 26.3 через [патчер](#lets-do-под-263) | [Foundation](https://modrinth.com/mod/lets-do-foundation) (патчер собирает сам), [Architectury API](https://modrinth.com/mod/architectury-api/versions?g=26.3), [Cloth Config](https://modrinth.com/mod/cloth-config/versions?g=26.3) |
| [Biomes O' Plenty](https://modrinth.com/mod/biomes-o-plenty/versions?g=26.3) | рубит деревья и сажает саженцы мода | [TerraBlender](https://modrinth.com/mod/terrablender/versions?g=26.3), [GlitchCore](https://modrinth.com/mod/glitchcore/versions?g=26.3) |
| [Alex's Caves Continued](https://modrinth.com/mod/alexs-caves-continued/versions?g=26.3) | копает руды мода (урановую не трогает), знает его зверей и мобов | [CodxLib](https://modrinth.com/mod/codxlib/versions?g=26.3) |
| [Alex's Mobs Continued](https://modrinth.com/mod/alexs-mobs-continued/versions?g=26.3) | отличает хищников от мирных, реагирует на зверей | [CodxLib](https://modrinth.com/mod/codxlib/versions?g=26.3) |
| [Naturalist](https://modrinth.com/mod/naturalist/versions?g=26.3) | то же для зверей Naturalist | — |
| [Waystones](https://modrinth.com/mod/waystones/versions?g=26.3) | после твоего телепорта Боря догоняет тебя | [Balm](https://modrinth.com/mod/balm/versions?g=26.3), [Shogi](https://modrinth.com/mod/shogi/versions?g=26.3) |
| [Ender Nexus](https://modrinth.com/mod/ender-nexus/versions?g=26.3) | то же после телепорта | — |
| [FallingTree](https://modrinth.com/mod/fallingtree/versions?g=26.3) | не мешает: Боря рубит как обычно | — |
| [VeinMiner](https://modrinth.com/mod/veinminer/versions?g=26.3) | не мешает: Боря копает как обычно | [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin/versions?g=26.3) |

Совместимость сделана через общие теги, без жёстких зависимостей. Глубже с Alex's Caves (биомы, опасные блоки) — в планах.

### Let's Do под 26.3

Официальных сборок Let's Do под 26.3 нет. Готовые jar мы не раздаём: текстуры и модели Let's Do — All Rights Reserved у автора (Satisfy). Вместо этого есть **патчер**, он собирает их у вас на компьютере:

1. Скачайте `letsdo-26.3-patcher.jar` из [релизов](https://github.com/pien-cat/borya-reloaded/releases).
2. Запустите двойным кликом (или `java -jar letsdo-26.3-patcher.jar`), выберите папку — можно сразу `mods`.
3. Патчер сам скачает с Modrinth официальные Vinery 1.5.6, Bakery 2.1.12, Farm & Charm 1.1.31 и Foundation 1.1.0 (версии для 1.21.1) и переделает их под 26.3. В папке появятся 4 файла `letsdo-…+26.3.jar` и строка «Готово».
   - Патчер проверяет себя: скачанный файл должен быть ровно тем, что выложил автор, а готовый jar — байт в байт совпасть с нашей проверенной сборкой.
   - Если что-то не совпало (файл на Modrinth подменили, скачался битым), патчер пишет «ОШИБКА: …» и **не создаёт** jar — сломанный мод в `mods` не попадёт. Запустите ещё раз; не помогло — пришлите текст ошибки в [t.me/boryareloaded](https://t.me/boryareloaded).
4. Положите рядом [Architectury](https://modrinth.com/mod/architectury-api/versions?g=26.3) и [Cloth Config](https://modrinth.com/mod/cloth-config/versions?g=26.3) под 26.3.

Без интернета: `java -jar letsdo-26.3-patcher.jar --from <папка с официальными jar> --out <папка>`. Исходник патчера — [`tools/letsdo-patcher`](tools/letsdo-patcher), MIT. Это неофициальный порт: с багами Let's Do на 26.3 к нам, не к Satisfy.

## Что нового в 1.0.2

- **Подсказка по управлению.** Когда вы впервые встречаете Борю, открывается экран «Как управлять Борей». Потом его можно открыть снова: клавиша **J** → кнопка «Помощь». На экране:
  - **R** — колесо команд;
  - **K** — навыки Бори;
  - **J** — настройки;
  - **H** — окно Бори;
  - **B** — «Боря ведёт себя странно» (запись в лог);
  - и ссылки на канал, исходники и оригинальный мод.
- **Где показывать слова Бори.** Клавиша **J** → «Общее» → кнопка «Реплики». Три варианта: «в чате и на экране» (строка над инвентарём + строка в чате), «только в чате» или «только на экране». У каждого игрока своя настройка.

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
