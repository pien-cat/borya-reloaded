package net.donila.friend.task;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Боря замечает вокруг и говорит (сам делом не становится: claims() только говорит и всегда отвечает «нет»).
 * Ранг 11 — как у ревности и подарков: при обычной работе (ранг ниже 11), «за мной» и безделье говорит; в бою, сне, обмороке, беде молчит.
 * Поводы (еда — проверка раз в 0,5 с: блюдо съедается за 1,6 с; ульи — раз в 2 с; у каждого повода свой откат):
 *  - bee_honey — рядом (6 бл) улей или гнездо с мёдом (honey_level=5), ты не дальше 10 бл; откат 10 мин;
 *  - home_mushroom_first / home_mushroom — Боря в грибном доме (≥10 ульев в 6 бл — пол второго этажа из ульев),
 *    ты рядом; первая реплика один раз за запуск игры, потом изредка (откат 20 мин, шанс 1 из 3);
 *  - food_mod_you_eat — ты ешь еду из модов (croptopia, farmersdelight, bakery, farm_and_charm, vinery) в 8 бл:
 *    для каждого блюда один раз за запуск, общий откат 5 мин; {что} — название блюда;
 *  - food_mod_seen — держишь такую еду в руке (не ешь) не меньше 3 с, в 6 бл; откат 15 мин.
 * Реплики — src/main/resources/assets/mcfriend/lines/*.md.
 */
public final class Замечает implements Task {
    public static final Identifier МЁД = McFriend.id("bee_honey");
    public static final Identifier ГРИБ_ПЕРВЫЙ = McFriend.id("home_mushroom_first");
    public static final Identifier ГРИБ = McFriend.id("home_mushroom");
    public static final Identifier ЕДА_ЕШЬ = McFriend.id("food_mod_you_eat");
    public static final Identifier ЕДА_В_РУКЕ = McFriend.id("food_mod_seen");
    static final Set<String> МОДЫ_ЕДЫ = СовместимостьМодов.МОДЫ_ЕДЫ;
    static final long МЁД_ОТКАТ = 12000L, ГРИБ_ОТКАТ = 24000L, ЕДА_ОТКАТ = 6000L, В_РУКЕ_ОТКАТ = 18000L;
    static final int ШАГ = 10, ШАГ_УЛЬИ = 40;

    /** Для проверок: последняя реплика («вид:сказал») и сколько раз находился повод. */
    public static volatile String последняя = "";
    public static volatile int поводов;
    /** Грибной дом: первая реплика — один раз за запуск игры (на всех Борь). */
    static volatile boolean грибВидел;
    /** Для проверок: сбросить «один раз за запуск» и откаты. */
    public static void сброс() { грибВидел = false; последняя = ""; поводов = 0; }

    private final Map<Identifier, Long> откат = new HashMap<>();
    private final Set<String> блюдаВидел = new HashSet<>();
    private long следующая, ульиПосле, держитС;
    private String держит;

    @Override public String name() { return "замечает"; }
    @Override public int rank() { return 11; }
    @Override public void begin(BoryaEntity who) {}
    @Override public void tick(BoryaEntity who) {}
    @Override public void end(BoryaEntity who) {}
    @Override public boolean done(BoryaEntity who) { return true; }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) return false;
        long т = мир.getGameTime();
        if (т < this.следующая) return false;
        this.следующая = т + ШАГ;
        if (who.isSleeping() || who.вОбмороке() || Цветы.беда(who) || who.ordered()) return false;
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.level() != мир || ты.distanceTo(who) > 10.0) return false;
        if (who.bubble().говорит()) return false;

        // еда из модов: ешь — сильнее, чем просто держишь
        ItemStack ешь = ты.isUsingItem() ? ты.getUseItem() : ItemStack.EMPTY;
        if (изМода(ешь) && ты.distanceTo(who) <= 8.0) {
            String id = ЕдаМодов.id(ешь).toString();
            if (!this.блюдаВидел.contains(id) && можно(ЕДА_ЕШЬ, т)) {
                this.блюдаВидел.add(id);
                сказать(who, ЕДА_ЕШЬ, т, ЕДА_ОТКАТ, Map.of("что", название(ешь)));
                return false;
            }
        }
        ItemStack вРуке = ты.getMainHandItem();
        if (!ты.isUsingItem() && изМода(вРуке)) {
            String id = ЕдаМодов.id(вРуке).toString();
            if (!id.equals(this.держит)) { this.держит = id; this.держитС = т; }
            if (т - this.держитС >= 60L && ты.distanceTo(who) <= 6.0 && можно(ЕДА_В_РУКЕ, т)) {
                сказать(who, ЕДА_В_РУКЕ, т, В_РУКЕ_ОТКАТ, Map.of("что", название(вРуке)));
                return false;
            }
        } else this.держит = null;

        // ульи вокруг Бори: мёд и грибной дом
        if (т < this.ульиПосле) return false;
        this.ульиПосле = т + ШАГ_УЛЬИ;
        BlockPos ц = who.blockPosition();
        int ульев = 0;
        boolean мёд = false;
        for (int dx = -6; dx <= 6; dx++)
            for (int dy = -4; dy <= 6; dy++)
                for (int dz = -6; dz <= 6; dz++) {
                    BlockState с = мир.getBlockState(ц.offset(dx, dy, dz));
                    String п = BuiltInRegistries.BLOCK.getKey(с.getBlock()).getPath();
                    if (!п.equals("beehive") && !п.equals("bee_nest")) continue;
                    ульев++;
                    if (!мёд && с.toString().contains("honey_level=5")) мёд = true;
                }
        if (мёд && можно(МЁД, т)) {
            сказать(who, МЁД, т, МЁД_ОТКАТ, Map.of());
            return false;
        }
        if (ульев >= 10) {
            if (!грибВидел) {
                грибВидел = true;
                сказать(who, ГРИБ_ПЕРВЫЙ, т, ГРИБ_ОТКАТ, Map.of());
                this.откат.put(ГРИБ, т + ГРИБ_ОТКАТ);
            } else if (можно(ГРИБ, т) && who.getRandom().nextInt(3) == 0) {
                сказать(who, ГРИБ, т, ГРИБ_ОТКАТ, Map.of());
            } else if (можно(ГРИБ, т)) {
                this.откат.put(ГРИБ, т + ГРИБ_ОТКАТ / 4);       // не повезло — следующая попытка через 5 мин
            }
        }
        return false;
    }

    static boolean изМода(ItemStack s) {
        return ЕдаМодов.еда(s) && МОДЫ_ЕДЫ.contains(ЕдаМодов.id(s).getNamespace());
    }

    static String название(ItemStack s) {
        String н = s.getHoverName().getString();
        return н.isEmpty() ? н : Character.toLowerCase(н.charAt(0)) + н.substring(1);
    }

    private boolean можно(Identifier вид, long т) {
        return т >= this.откат.getOrDefault(вид, Long.MIN_VALUE);
    }

    private void сказать(BoryaEntity who, Identifier вид, long т, long пауза, Map<String, String> слова) {
        поводов++;
        СвоиРеплики.загрузить(вид);
        who.said().забыть(вид);
        boolean ок = Remark.сказать(who, вид, this, Set.of(), Set.of(), слова);
        if (ок) this.откат.put(вид, т + пауза);
        else this.откат.put(вид, т + 200L);                   // не вышло (занят пузырь) — попробовать через 10 с
        последняя = вид.getPath() + ":" + (ок ? "сказал" : "молча");
        McFriend.LOGGER.info("Боря: замечает — {} {}{}", вид.getPath(), ок ? "сказал" : "не вышло сказать", слова.isEmpty() ? "" : " " + слова);
    }
}
