package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Узлы веток с плоскими окнами: Боря, Садовничество, Животноводство, Дружба.
 * 10.12: все описания переписаны — коротко и по делу, что узел реально делает (сверено с кодом);
 * «Пока очень забаговано» убрано отовсюду; у узла есть строка «нужно» — что положить Боре в мешок.
 * Узлы, которые ещё доделывают (роща, пекарь, повар, поводок, загон, пастух, лучший, прикрывает, сторож, мешок2), — по ДИЗАЙН-НАВЫКИ.md.
 */
@Environment(value=EnvType.CLIENT)
final class Branches {
    private static final String[] МАТЕРИАЛ = {"Деревянные", "Каменные и золотые", "Железные", "Алмазные", "Незеритовые"};
    private static final String[] ПРО_ИНСТРУМЕНТЫ = {
        "Боря учится держать в лапах деревянную кирку, топор и лопату. Без этого навыка он их даже не берёт.",
        "Каменные и золотые кирка, топор и лопата. Камнем копать куда быстрее, чем деревом!",
        "Железные инструменты: крепкие и быстрые. Теперь Боря работает по-взрослому.",
        "Алмазные инструменты. Копают быстро и служат очень долго.",
        "Незеритовые — самые крепкие на свете. Сам Боря такие не сделает: только если подаришь."};
    private static final Item[][] ИНСТРУМЕНТЫ;
    static final Ветка БОРЯ;
    static final Ветка САД;
    static final Ветка СТАДО;
    static final Ветка ДРУЖБА;
    /** 11.12: окно «Бой» — такое же плоское, как у остальных веток (было своё, со стенками и замком). */
    static final Ветка БОЙ;
    /** 11.12: окно «Шахта» — плоское, как у остальных. */
    static final Ветка ШАХТА;

    private Branches() {
    }

    static {
        ИНСТРУМЕНТЫ = new Item[][]{{Items.WOODEN_AXE, Items.WOODEN_SHOVEL, Items.WOODEN_HOE}, {Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_HOE}, {Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE}, {Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE}, {Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE}};
        ArrayList<Узел> узлы = new ArrayList<Узел>();
        for (int i = 0; i < 5; ++i) {
            Item[] и = ИНСТРУМЕНТЫ[i];
            узлы.add(new Узел("и" + (i + 1), 0, i + 1, new ItemStack((ItemLike)и[0]), List.of(new Веер(new ItemStack((ItemLike)и[1]), -38.0f), new Веер(new ItemStack((ItemLike)и[2]), 38.0f)), МАТЕРИАЛ[i] + " инструменты", ПРО_ИНСТРУМЕНТЫ[i], null));
        }
        узлы.add(Branches.узел("бой", 1, 1, new ItemStack((ItemLike)Items.IRON_SWORD), "Бой", "Боря учится драться и защищать тебя от монстров. Открывает ветку «Бой» — там новые приёмы за победы.", null));
        узлы.add(Branches.узел("шахта", 1, 2, new ItemStack((ItemLike)Items.LANTERN), "Шахта", "Боря спускается с тобой под землю и копает руду рядом. Открывает ветку «Шахта».", null));
        узлы.add(Branches.узел("добыча", 1, 4, new ItemStack((ItemLike)Items.CRAFTING_TABLE), "Добыча", "Боря сам мастерит себе инструменты на верстаке, когда старые сломались или их нет.", null));
        узлы.add(Branches.узел("ловк", 1, 5, Branches.вещь("feather"), "Ловкость", "Боря ходит и бегает на 15% быстрее — не отстаёт от тебя.", null));
        узлы.add(Branches.узел("выносл1", 2, 1, Branches.вещь("bread"), "Выносливость I", "Боря устаёт на 20% медленнее и дольше работает без отдыха.", null));
        узлы.add(Branches.узел("выносл2", 2, 3, Branches.вещь("golden_apple"), "Выносливость II", "Устаёт ещё на 20% медленнее, а высыпается на четверть быстрее.", null));
        узлы.add(Branches.узел("мешок1", 3, 2, Branches.вещь("chest"), "Мешок нараспашку", "Shift + удар по Боре — заглянешь к нему в мешок и попросишь вещь. Нужное самому он не отдаст.", null));
        узлы.add(Branches.узел("выносл3", 4, 1, Branches.вещь("cake"), "Выносливость III", "Голодный Боря теряет силы вдвое меньше. Но кормить его всё равно надо!", null));
        узлы.add(Branches.узел("мешок2", 4, 3, Branches.вещь("barrel"), "Мешок побольше", "В мешке на 9 мест больше — Боря реже бегает домой разгружаться.", null));
        узлы.add(Branches.узел("мешок3", 4, 4, Branches.вещь("hopper"), "Порядок в сундуках", "Раскладывает вещи в сундуках дома по видам: еда к еде, руда к руде. Не хватит сундуков — сколотит новый из 8 досок или попросит тебя.", null));
        узлы.add(Branches.узел("дружба", 2, 5, Branches.вещь("poppy"), "Дружба", "Открывает ветку «Дружба»: Боря встречает тебя, делится едой и дарит подарки.", null));
        узлы.add(Branches.узел("сад", 3, 3, Branches.вещь("wooden_hoe"), "Садовничество", "Открывает ветку «Садовничество»: Боря собирает урожай, сажает грядки и ухаживает за садом.", null));
        узлы.add(Branches.узел("стадо", 3, 5, Branches.вещь("wheat"), "Животноводство", "Открывает ветку «Животноводство»: Боря кормит и разводит животных у дома.", null));
        САД = Branches.ветка("garden", "Садовничество", List.of("Грядки", "Сад", "Кухня"), new String[][]{
            {"урожай", "0", "1", "wheat", "Урожай", "Собирает спелую пшеницу, морковь, картошку и свёклу у дома и сразу сажает заново.", null},
            {"посадка", "0", "2", "wheat_seeds", "Своя грядка", "Сам находит ровное место у дома (лучше у воды) и спрашивает тебя. Скажешь в колесе «Делай грядку» — вскопает и засеет.", "мотыга и семена"},
            {"мука", "0", "3", "bone_meal", "Костная мука", "Подсыпает костную муку на неспелые грядки у дома — растут быстрее. За раз не больше 8 горстей.", "костная мука"},
            {"тыквы", "0", "4", "pumpkin", "Тыквы и арбузы", "Срезает спелые тыквы и арбузы у дома, а стебли оставляет — вырастут новые.", null},
            {"тростник", "0", "5", "sugar_cane", "Тростник и бамбук", "Срезает тростник и бамбук у дома, нижний блок оставляет — растёт дальше.", null},
            {"ягоды", "1", "2", "sweet_berries", "Ягоды", "Собирает спелые сладкие ягоды с кустов у дома. Кусты остаются целыми.", null},
            {"яблоки", "1", "3", "apple", "Яблоки", "Подбирает упавшие яблоки у дома и в роще.", null},
            {"роща", "1", "4", "oak_sapling", "Роща побольше", "Сажает рощу у дома шире: 7 клеток вместо 5. Больше деревьев — больше дров и яблок.", "саженцы"},
            {"пекарь", "2", "2", "bread", "Пекарь", "Печёт хлеб из пшеницы на своём верстаке.", "пшеница"},
            {"повар", "2", "4", "baked_potato", "Повар", "Жарит картошку в своей печке — получается сытная еда.", "картошка и топливо"}});
        СТАДО = Branches.ветка("herd", "Животноводство", List.of("Корм", "Сбор", "Загон"), new String[][]{
            {"куры", "0", "1", "egg", "Куры", "Кормит кур у дома — они разводятся. Подбирает яйца и перья. Больше 12 кур не разводит.", "семена"},
            {"коровы", "0", "2", "wheat", "Коровы и овцы", "Разводит коров и овец у дома. Каждых — не больше 12.", "пшеница"},
            {"свиньи", "0", "3", "carrot", "Свиньи и кролики", "Разводит свиней и кроликов у дома.", "морковь, картошка или свёкла; кроликам — морковь или одуванчики"},
            {"лошади", "0", "4", "golden_carrot", "Лошади", "Лечит раненых лошадей, ослов и мулов у дома — кормит их.", "яблоки, пшеница, морковь или сено"},
            {"стрижка", "1", "2", "shears", "Стрижка", "Стрижёт овец у дома и подбирает шерсть.", "ножницы"},
            {"дойка", "1", "3", "milk_bucket", "Дойка", "Доит коров у дома. Одну корову — не чаще раза в 5 минут.", "пустое ведро"},
            {"всундук", "1", "4", "chest", "В сундук", "Яйца, перья, шерсть, молоко и кожу относит в сундук у дома — когда набралось 8 штук или вечереет.", null},
            {"поводок", "2", "1", "lead", "На поводке", "Приводит животное к дому на поводке.", "поводок"},
            {"загон", "2", "3", "oak_fence", "Загон", "Строит у дома простой загон из заборов.", "заборы"},
            {"пастух", "2", "5", "iron_sword", "Пастух", "Следит, чтобы животных одного вида не было слишком много. Лишних пускает на мясо.", null}});
        ДРУЖБА = Branches.ветка("friend", "Дружба", List.of("Сердце", "Защита"), new String[][]{
            {"встречает", "0", "1", "poppy", "Встречает", "Если вы долго не виделись, Боря бежит тебе навстречу и радуется.", null},
            {"делится", "0", "2", "cooked_beef", "Делится едой", "Хочешь есть (сытость 3 окорочка и меньше)? Боря подойдёт и кинет еду из мешка. Если сам голодный — не делится.", null},
            {"подарки", "0", "3", "poppy", "Подарки", "Иногда, когда ты рядом, дарит мелочь из мешка: цветок, перо, яблоко или ягоды.", null},
            {"свисток", "0", "4", "goat_horn", "Свисток", "В колесе появляется кнопка «Ко мне». Если Боря дальше 12 блоков — сразу окажется рядом.", null},
            {"лучший", "0", "5", "totem_of_undying", "Лучший друг", "Если тебя убили, Боря соберёт твои вещи и будет ждать у кровати. Всё может не влезть в мешок.", null},
            {"прикрывает", "1", "2", "shield", "Прикрывает", "Если тебя бьёт монстр, Боря бросает дела и бежит на помощь.", null},
            {"сторож", "1", "4", "bell", "Сторож", "Ночью, когда ты дома, Боря сторожит у двери.", null}});
        {
            Object[][] б = {
                {"м1", "wooden_sword", null}, {"м2", "stone_sword", null}, {"м3", "iron_sword", "golden_sword"}, {"м4", "diamond_sword", null}, {"м5", "netherite_sword", null},
                {"б1", "leather_chestplate", "chainmail_chestplate"}, {"б2", "iron_chestplate", "golden_chestplate"}, {"б3", "diamond_chestplate", null}, {"б4", "netherite_chestplate", null},
                {"дыхание", "glistering_melon_slice", null}, {"лук", "bow", null}, {"скелеты", "skeleton_skull", null}, {"крипер", "creeper_head", null}, {"трофеи", "bone", null},
                {"стойкость", "anvil", null}, {"размах", "iron_axe", null}, {"щит", "shield", null}, {"прыжок", "rabbit_foot", null}, {"клич", "blaze_powder", null}};
            ArrayList<Узел> бой = new ArrayList<Узел>();
            for (Object[] x : б) {
                String id = (String) x[0];
                int[] где = net.donila.friend.skills.FightProgress.УЗЛЫ.get(id);
                String[] т = ТекстыБояШахты.БОЙ.get(id);
                List<Веер> веер = x[2] == null ? List.of() : List.of(new Веер(Branches.вещь((String) x[2]), где[0] == 0 ? -38.0f : 30.0f));
                бой.add(new Узел(id, где[0], где[1], Branches.вещь((String) x[1]), веер, т[0], т[1], т[2]));
            }
            БОЙ = new Ветка("fight", "Бой", McFriend.id("textures/gui/skills/branch_borya.png"), List.copyOf(бой), List.of("Мечи", "Броня", "Враги и сила", "Приёмы"));
        }
        {
            Object[][] ш = {
                {"удача1", "rabbit_foot", null}, {"удача2", "rabbit_foot", null}, {"удача3", "rabbit_foot", null},
                {"к1", "wooden_pickaxe", null}, {"к2", "stone_pickaxe", "golden_pickaxe"}, {"к3", "iron_pickaxe", null}, {"к4", "diamond_pickaxe", null}, {"к5", "netherite_pickaxe", null},
                {"сам", "lantern", null}, {"находки", "enchanted_book", null},
                {"факелы", "torch", null}, {"огнеупор", "magma_cream", null}, {"талисман", "emerald", null}};
            ArrayList<Узел> шахта = new ArrayList<Узел>();
            for (Object[] x : ш) {
                String id = (String) x[0];
                int[] где = net.donila.friend.skills.MineProgress.УЗЛЫ.get(id);
                String[] т = ТекстыБояШахты.ШАХТА.get(id);
                List<Веер> веер = x[2] == null ? List.of() : List.of(new Веер(Branches.вещь((String) x[2]), -38.0f));
                шахта.add(new Узел(id, где[0], где[1], Branches.вещь((String) x[1]), веер, т[0], т[1], т[2]));
            }
            ШАХТА = new Ветка("mine", "Шахта", McFriend.id("textures/gui/skills/branch_borya.png"), List.copyOf(шахта), List.of("Удача", "Кирки", "Сам в шахту", "Шахтёр"));
        }
        БОРЯ = new Ветка("borya", "Боря", McFriend.id("textures/gui/skills/branch_borya.png"), List.copyOf(узлы), List.of("Инструменты", "Умения", "Выносливость", "Мешок и ветки", "Ещё"));
    }

    private static Узел узел(String id, int ряд, int ст, ItemStack значок, String имя, String что, String нужно) {
        return new Узел(id, ряд, ст, значок, List.of(), имя, что, нужно);
    }

    private static Ветка ветка(String id, String название, List<String> ряды, String[][] у) {
        ArrayList<Узел> узлы = new ArrayList<Узел>();
        for (String[] x : у) {
            узлы.add(new Узел(x[0], Integer.parseInt(x[1]), Integer.parseInt(x[2]), Branches.вещь(x[3]), List.of(), x[4], x[5], x[6]));
        }
        return new Ветка(id, название, McFriend.id("textures/gui/skills/branch_borya.png"), List.copyOf(узлы), ряды);
    }

    static Ветка поId(String id) {
        return switch (id) {
            case "borya" -> БОРЯ;
            case "garden" -> САД;
            case "herd" -> СТАДО;
            case "friend" -> ДРУЖБА;
            case "fight" -> БОЙ;
            case "mine" -> ШАХТА;
            default -> null;
        };
    }

    private static ItemStack вещь(String имя) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(имя)));
    }

    /** Узел: ряд (0..), колонка-ступень (1..5), значок, веер инструментов, имя, что делает, что нужно в мешке (или null). */
    @Environment(value=EnvType.CLIENT)
    record Узел(String id, int ряд, int ст, ItemStack значок, List<Веер> веер, String имя, String что, String нужно) {
    }

    @Environment(value=EnvType.CLIENT)
    record Веер(ItemStack что, float угол) {
    }

    @Environment(value=EnvType.CLIENT)
    record Ветка(String id, String название, Identifier окно, List<Узел> узлы, List<String> ряды) {
    }
}
