package net.donila.friend.task;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;

/**
 * «Звери-друзья»: кого Боря считает милым. Белый список по ID сущностей: ванильные и из модов сервера
 * (Alex's Mobs 2.3.0, Naturalist 2.0.7, Alex's Caves 1.1.3 под 26.3 — ID и русские названия взяты из lang-файлов
 * их jar). Враждебных и опасных нейтральных (медведи, кабаны, носороги, слоны, лоси, кенгуру, гелады, барсы,
 * мармеладные мишки и т. п.) в списке нет. Коты и волки — питомцы, про них «Ревнует» и «Кормит питомцев»;
 * фермерские животные — работа фермы; рыбы и прочие водные — их не погладить.
 * Мода нет на сервере — его ID просто не находятся в реестре, ничего не ломается.
 *
 * Имена — пул по группе вида, в мире без повторов (ЗвериДрузья.занятые). Пул кончился — общий, потом с номером.
 * Имена только в именительном падеже: реплики построены так, чтобы кличку не склонять.
 */
public final class МилыеЗвери {
    private МилыеЗвери() {}

    /** вид (по-русски, именительный, со строчной), группа имён, пометки: {@link #ПУШИСТЫЙ}, {@link #ВОДНЫЙ}, {@link #НЕ_ПЛАВАЕТ} */
    record Вид(String вид, String группа, int пометки) {}

    /** шерсть — расчёсывать (этап 2) */
    public static final int ПУШИСТЫЙ = 1;
    /** водный/полуводный — купать не надо */
    public static final int ВОДНЫЙ = 2;
    /** тонет или вода вредит — в воду не водить */
    public static final int НЕ_ПЛАВАЕТ = 4;
    private static final int П = ПУШИСТЫЙ, В = ВОДНЫЙ, Н = НЕ_ПЛАВАЕТ;

    private static final Map<String, Вид> ВИДЫ = new HashMap<>();
    /** редкие: на первую встречу и потом изредка Боря зовёт посмотреть */
    static final Set<String> РЕДКИЕ = Set.of(
        "minecraft:panda", "minecraft:axolotl", "minecraft:sniffer", "minecraft:armadillo", "minecraft:allay",
        "alexsmobs:sunbird", "alexsmobs:endergrade", "alexsmobs:cosmaw", "alexsmobs:flutter", "alexsmobs:platypus",
        "alexsmobs:sugar_glider", "alexsmobs:mungus", "alexsmobs:raccoon",
        "naturalist:hedgehog", "naturalist:capybara", "naturalist:giraffe",
        "alexscaves:raycat", "alexscaves:candicorn", "alexscaves:subterranodon");

    private static void в(String id, String вид, String группа) {
        в(id, вид, группа, 0);
    }

    private static void в(String id, String вид, String группа, int пометки) {
        ВИДЫ.put(id, new Вид(вид, группа, пометки));
    }

    static {
        // ванильные
        в("minecraft:fox", "лиса", "лиса", П);
        в("minecraft:rabbit", "кролик", "кролик", П);
        в("minecraft:panda", "панда", "панда", П);
        в("minecraft:axolotl", "аксолотль", "аксолотль", В);
        в("minecraft:ocelot", "оцелот", "кошачьи", П);
        в("minecraft:parrot", "попугай", "птица");
        в("minecraft:turtle", "черепаха", "черепаха", В);
        в("minecraft:frog", "лягушка", "лягушка", В);
        в("minecraft:armadillo", "броненосец", "мелкие", Н);
        в("minecraft:sniffer", "нюхач", "диво", П | Н);
        в("minecraft:allay", "тихоня", "насекомые", Н);
        // Alex's Mobs
        в("alexsmobs:raccoon", "енот", "енот", П);
        в("alexsmobs:roadrunner", "кукушка-подорожник", "птица");
        в("alexsmobs:gazelle", "газель", "копытные", П);
        в("alexsmobs:hummingbird", "колибри", "птица", Н);
        в("alexsmobs:sunbird", "жар-птица", "птица", Н);
        в("alexsmobs:capuchin_monkey", "капуцин", "обезьяна", П);
        в("alexsmobs:seal", "тюлень", "тюлень", П | В);
        в("alexsmobs:crow", "ворона", "птица");
        в("alexsmobs:mungus", "мунгус", "мелкие", П);
        в("alexsmobs:emu", "эму", "птица");
        в("alexsmobs:platypus", "утконос", "мелкие", П | В);
        в("alexsmobs:toucan", "тукан", "птица");
        в("alexsmobs:maned_wolf", "гривистый волк", "копытные", П);
        в("alexsmobs:anteater", "муравьед", "мелкие", П);
        в("alexsmobs:flutter", "пархун", "насекомые", Н);
        в("alexsmobs:jerboa", "тушканчик", "мелкие", П);
        в("alexsmobs:terrapin", "черепашка", "черепаха", В);
        в("alexsmobs:bunfungus", "грибной кролик", "кролик", Н);
        в("alexsmobs:sugar_glider", "белка-летяга", "мелкие", П);
        в("alexsmobs:potoo", "козодой", "птица");
        в("alexsmobs:rain_frog", "узкорот", "лягушка", Н);
        в("alexsmobs:mudskipper", "илистый прыгун", "мелкие", В);
        в("alexsmobs:skunk", "скунс", "мелкие", П);
        в("alexsmobs:banana_slug", "банановый слизняк", "мелкие", Н);
        в("alexsmobs:blue_jay", "сойка", "птица");
        в("alexsmobs:seagull", "чайка", "птица");
        в("alexsmobs:endergrade", "эндерград", "диво", Н);
        в("alexsmobs:cosmaw", "космав", "диво", Н);
        в("alexsmobs:warped_toad", "искажённая жаба", "лягушка", В);
        в("alexsmobs:bald_eagle", "орёл", "птица");
        в("alexsmobs:lobster", "омар", "мелкие", В);
        // Naturalist
        в("naturalist:bird", "птичка", "птица");
        в("naturalist:butterfly", "бабочка", "насекомые", Н);
        в("naturalist:capybara", "капибара", "капибара", П | В);
        в("naturalist:deer", "олень", "копытные", П);
        в("naturalist:duck", "утка", "птица", В);
        в("naturalist:firefly", "светлячок", "насекомые", Н);
        в("naturalist:hedgehog", "ёж", "ёж");
        в("naturalist:mole", "крот", "мелкие", П | Н);
        в("naturalist:snail", "улитка", "мелкие", Н);
        в("naturalist:tortoise", "черепаха", "черепаха");
        в("naturalist:turkey", "индейка", "птица");
        в("naturalist:zebra", "зебра", "копытные", П);
        в("naturalist:giraffe", "жираф", "копытные", П);
        в("naturalist:lizard", "ящерица", "мелкие");
        в("naturalist:dragonfly", "стрекоза", "насекомые", Н);
        в("naturalist:caterpillar", "гусеница", "насекомые", Н);
        в("naturalist:crab", "краб", "мелкие", В);
        // Alex's Caves
        в("alexscaves:raycat", "лучекот", "кошачьи", П);
        в("alexscaves:candicorn", "леденорог", "диво", П);
        в("alexscaves:subterranodon", "подтерранодон", "диво", Н);
    }

    static final Map<String, List<String>> ИМЕНА = Map.ofEntries(
        Map.entry("енот", List.of("Шуршик", "Полоскун", "Бандит", "Тимоха", "Носик", "Мойдодыр", "Шпион", "Ластик", "Пыжик", "Хвостик")),
        Map.entry("лиса", List.of("Рыжик", "Огонёк", "Плутишка", "Искорка", "Хитрюга", "Лучик", "Морковка", "Ржавчик")),
        Map.entry("кролик", List.of("Пушок", "Ушастик", "Комочек", "Снежок", "Клевер", "Попрыгун", "Шмыг", "Груша")),
        Map.entry("панда", List.of("Бамбук", "Пончик", "Кругляш", "Соня", "Тюфяк", "Пельмень", "Плюшка")),
        Map.entry("аксолотль", List.of("Бульк", "Улыбка", "Пузырь", "Розочка", "Капелька", "Жабрик")),
        Map.entry("птица", List.of("Чирик", "Пёрышко", "Свистун", "Клювик", "Зёрнышко", "Чижик", "Трель", "Крылик", "Щебет", "Кнопка", "Фьють", "Перчинка")),
        Map.entry("ёж", List.of("Колючка", "Фырка", "Иголочка", "Топотун", "Шиш", "Ёжка")),
        Map.entry("капибара", List.of("Ватрушка", "Капа", "Булка", "Дзен", "Пирожок", "Мусик")),
        Map.entry("черепаха", List.of("Панцирь", "Неспешка", "Камушек", "Шустрик", "Мох", "Тортик")),
        Map.entry("лягушка", List.of("Квак", "Лупоглаз", "Бульба", "Кувшинка", "Плюх")),
        Map.entry("кошачьи", List.of("Пятнышко", "Тень", "Светик", "Уголёк", "Мурзик")),
        Map.entry("обезьяна", List.of("Шалун", "Банан", "Чучундра", "Хватайка")),
        Map.entry("копытные", List.of("Копытце", "Пятнашка", "Полоска", "Ходуля", "Стройняшка", "Рожок", "Ветерок")),
        Map.entry("тюлень", List.of("Ласт", "Пузик", "Тюля", "Нерпик")),
        Map.entry("мелкие", List.of("Кроха", "Носопырка", "Пуговка", "Фантик", "Шнырь", "Ворчун", "Хвостушка", "Норушка", "Бусинка", "Шорох")),
        Map.entry("насекомые", List.of("Крылышко", "Огонёчек", "Мотылёк", "Порхушка", "Пыльца", "Блёстка")),
        Map.entry("диво", List.of("Звёздочка", "Леденец", "Космик", "Нюх", "Дракоша", "Чудик")),
        Map.entry("общий", List.of("Малыш", "Дружок", "Пушистик", "Тихоня", "Солнышко", "Бублик", "Кнопочка", "Лапушка")));

    static String id(Entity кто) {
        Identifier и = BuiltInRegistries.ENTITY_TYPE.getKey(кто.getType());
        return и == null ? "" : и.toString();
    }

    /** вид в белом списке (без проверки настроения) */
    public static boolean вСписке(Entity кто) {
        return ВИДЫ.containsKey(id(кто));
    }

    /** милый и сейчас не злой: живой, не враждебный, нейтральный не рассержен, не нацелен на игрока */
    public static boolean милый(Entity кто) {
        if (!(кто instanceof Mob м) || !м.isAlive() || м.isRemoved() || !вСписке(кто)) return false;
        if (м instanceof Enemy || Enemies.злой(м)) return false;
        if (м instanceof NeutralMob н && н.isAngry()) return false;
        return !(м.getTarget() instanceof net.minecraft.world.entity.player.Player);
    }

    public static String вид(Entity кто) {
        return вид(id(кто));
    }

    public static String вид(String id) {
        Вид в = ВИДЫ.get(id);
        return в == null ? "зверёк" : в.вид();
    }

    static String группа(String id) {
        Вид в = ВИДЫ.get(id);
        return в == null ? "общий" : в.группа();
    }

    /** пометки вида (см. {@link #ПУШИСТЫЙ} и др.) */
    public static int пометки(Entity кто) {
        Вид в = ВИДЫ.get(id(кто));
        return в == null ? 0 : в.пометки();
    }

    public static boolean есть(Entity кто, int пометка) {
        return (пометки(кто) & пометка) != 0;
    }

    /** родное приручение — у мода/игры свой владелец (TamableAnimal); иначе Боря приручает запасным вариантом */
    public static boolean родноеПриручение(Entity кто) {
        return кто instanceof net.minecraft.world.entity.TamableAnimal;
    }

    static boolean редкий(String id) {
        return РЕДКИЕ.contains(id);
    }

    /** Новое имя: из пула группы, потом общий, потом с номером. занято — в нижнем регистре. */
    static String новоеИмя(String id, Set<String> занято, net.minecraft.util.RandomSource жребий) {
        for (String группа : new String[]{группа(id), "общий"}) {
            List<String> пул = ИМЕНА.getOrDefault(группа, List.of());
            List<String> свободные = пул.stream().filter(и -> !занято.contains(и.toLowerCase(java.util.Locale.ROOT))).toList();
            if (!свободные.isEmpty()) return свободные.get(жребий.nextInt(свободные.size()));
        }
        List<String> пул = ИМЕНА.getOrDefault(группа(id), ИМЕНА.get("общий"));
        String основа = пул.get(жребий.nextInt(пул.size()));
        for (int n = 2; n < 1000; n++) {
            String и = основа + " " + n;
            if (!занято.contains(и.toLowerCase(java.util.Locale.ROOT))) return и;
        }
        return основа;
    }

    /** Для журнала при старте: какие виды из списка есть в реестре. */
    static int естьВРеестре() {
        int n = 0;
        for (String id : ВИДЫ.keySet()) {
            Identifier и = Identifier.tryParse(id);
            if (и != null && BuiltInRegistries.ENTITY_TYPE.containsKey(и)) n++;
        }
        return n;
    }

    static int всего() {
        return ВИДЫ.size();
    }
}
