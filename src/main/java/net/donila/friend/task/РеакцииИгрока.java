package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.home.Placed;
import net.donila.friend.port.ДанныеМира;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Реакции Бори на то, что делает его игрок (14.12):
 * <ul>
 *   <li>player_hurt — тебя заметно ранило (≥ 2 сердец за раз) не злым и не игроком: упала, обожглась, утонула…;</li>
 *   <li>player_low_hp — у тебя ≤ 3 сердец, а злых рядом нет (раз за «эпизод»: снова скажет, когда подлечишься);</li>
 *   <li>player_respawn — ты умерла и возродилась, Боря тебя увидел (если он несёт твои вещи — молчит: скажет friend_best_give);</li>
 *   <li>player_back_long — ты зашла в игру, а не была 3+ часа реального времени или 3+ игровых дня; вместо «Встречает»;</li>
 *   <li>player_build / player_dig — за минуту рядом поставила / сломала 16+ блоков (брёвна, руду и траву не считаем:
 *       для них свои реплики);</li>
 *   <li>player_hit_animal — ударила мирного зверя (не друга Бори — для друзей cute_player_hit, не ручного);</li>
 *   <li>gift_unknown — бросила Боре вещь, на которую у него нет своей реплики, и он 3 с промолчал.</li>
 * </ul>
 * Всегда: только свой Боря (ничей — если своего нет), не дальше 16 бл и видит тебя; не в бою (злые рядом с ним или с тобой,
 * пауза боя), не во сне и не в обмороке, не перебивает (пузырь занят — молчит); между любыми двумя такими репликами
 * у одного Бори — минута, а каждая — не чаще срока в Lines.ИГРОК_СРОК (5–10 мин).
 */
public final class РеакцииИгрока {
    /** Пороги — не final: стенд QA их меняет. */
    public static float УРОН = 4.0F;
    public static float МАЛО = 6.0F;
    public static long ДАВНО_МС = 3L * 60 * 60 * 1000;
    public static long ДАВНО_ТИКОВ = 72000L;
    public static int БЛОКОВ = 16;
    public static long ОКНО = 1200L;
    static final double РЯДОМ = 16.0;
    static final double ИСКАТЬ = 32.0;
    static final long ПАУЗА = 1200L;
    static final long ЖДАТЬ_ВСТРЕЧИ = 6000L;
    static final long ПОДАРОК_ПОДОЖДАТЬ = 60L;
    static final long ПОДАРОК_ДО = 200L;

    /** Для стенда: сколько раз и что сказал последним. */
    public static int СКАЗАНО;
    public static String ПОСЛЕДНЕЕ = "";

    private static final Map<BoryaEntity, Long> ПОСЛЕДНЯЯ = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BoryaEntity, Long> ВИДЕЛ_ПОДАРОК = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BoryaEntity, Long> ПОДАРОК_ЖДЁТ = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<UUID, Long> ВОЗРОДИЛАСЬ = new HashMap<>();
    private static final Map<UUID, Long> ВЕРНУЛАСЬ = new HashMap<>();
    private static final Map<UUID, ArrayDeque<Long>> ЛОМАЕТ = new HashMap<>();
    private static final Set<UUID> ПЛОХО = new java.util.HashSet<>();
    private static boolean подключено;

    private РеакцииИгрока() {
    }

    public static synchronized void подключить() {
        if (подключено) return;
        подключено = true;
        ServerLivingEntityEvents.AFTER_DAMAGE.register((кто, откуда, было, сколько, щит) -> {
            try {
                if (кто instanceof ServerPlayer ты) ранена(ты, откуда, сколько);
                else if (кто instanceof Animal зверь) зверя(зверь, откуда, сколько);
            } catch (RuntimeException ошибка) {
                McFriend.LOGGER.error("Боря: реакции — ошибка при уроне", ошибка);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((старый, новый, живой) -> {
            if (!живой) ВОЗРОДИЛАСЬ.put(новый.getUUID(), новый.level().getGameTime());
        });
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> сервер.execute(() -> {
            try { вошла(связь.getPlayer()); } catch (RuntimeException ошибка) { McFriend.LOGGER.error("Боря: реакции — ошибка при входе", ошибка); }
        }));
        ServerPlayConnectionEvents.DISCONNECT.register((связь, сервер) -> {
            try { Память.of(сервер).был(связь.getPlayer(), сервер); } catch (RuntimeException ошибка) { McFriend.LOGGER.error("Боря: реакции — ошибка при выходе", ошибка); }
        });
        PlayerBlockBreakEvents.AFTER.register((мир, игрок, где, было, сущность) -> {
            try { if (игрок instanceof ServerPlayer ты && мир instanceof ServerLevel м) сломала(ты, м, где, было); }
            catch (RuntimeException ошибка) { McFriend.LOGGER.error("Боря: реакции — ошибка при ломании", ошибка); }
        });
        ServerTickEvents.END_SERVER_TICK.register(сервер -> {
            try { тик(сервер); } catch (RuntimeException ошибка) { McFriend.LOGGER.error("Боря: реакции — ошибка тика", ошибка); }
        });
    }

    // ---------- события ----------

    static void ранена(ServerPlayer ты, DamageSource откуда, float сколько) {
        if (сколько < УРОН || ты.getHealth() <= 0.0F || ты.getHealth() <= МАЛО) return; // мало здоровья — скажет player_low_hp
        if (откуда.getEntity() instanceof LivingEntity) return; // злой или игрок — это бой, там свои реплики
        BoryaEntity б = Хозяева.свойБоря(ты, ИСКАТЬ);
        if (б != null) сказать(б, ты, Lines.ИГРОК_РАНЕН, Map.of(), "урон " + сколько);
    }

    static void зверя(Animal зверь, DamageSource откуда, float сколько) {
        if (сколько <= 0.0F || !(откуда.getEntity() instanceof ServerPlayer ты) || зверь instanceof Enemy) return;
        if (зверь instanceof TamableAnimal р && р.isTame() || зверь instanceof AbstractHorse л && л.isTamed()) return;
        if (!(зверь.level() instanceof ServerLevel мир)) return;
        if (ЗвериДрузья.память(мир.getServer()).клички.containsKey(зверь.getUUID())) return; // друг Бори — cute_player_hit
        BoryaEntity б = Хозяева.свойБоря(ты, ИСКАТЬ);
        if (б == null || б.distanceTo(зверь) > РЯДОМ) return;
        String вид = EntityType.getKey(зверь.getType()).getPath();
        сказать(б, ты, Lines.ИГРОК_БЬЁТ_ЗВЕРЯ, Map.of("кого", кого(вид)), вид);
    }

    static void сломала(ServerPlayer ты, ServerLevel мир, BlockPos где, BlockState было) {
        if (было.is(BlockTags.LOGS) || было.getDestroySpeed(мир, где) <= 0.0F) return; // брёвна — «помогает рубить», трава — не копка
        String id = BuiltInRegistries.BLOCK.getKey(было.getBlock()).getPath();
        if (id.endsWith("_ore") || id.equals("ancient_debris")) return; // руда — реплики шахты
        BoryaEntity б = Хозяева.свойБоря(ты, ИСКАТЬ);
        if (б == null || б.distanceTo(ты) > РЯДОМ) return;
        long сейчас = мир.getGameTime();
        ArrayDeque<Long> когда = ЛОМАЕТ.computeIfAbsent(ты.getUUID(), к -> new ArrayDeque<>());
        while (!когда.isEmpty() && сейчас - когда.peekFirst() > ОКНО) когда.pollFirst();
        когда.addLast(сейчас);
        if (когда.size() >= БЛОКОВ && сказать(б, ты, Lines.ИГРОК_КОПАЕТ, Map.of(), когда.size() + " блоков за минуту")) когда.clear();
    }

    /** Вход в игру: давно не была — поздороваться, когда Боря увидит. Публично — для стенда. */
    public static void вошла(ServerPlayer ты) {
        MinecraftServer сервер = ты.level().getServer();
        Память п = Память.of(сервер);
        long[] было = п.когда(ты.getUUID());
        long сейчасМс = System.currentTimeMillis(), сейчас = сервер.overworld().getGameTime();
        п.был(ты, сервер);
        if (было == null) return;
        long мс = сейчасМс - было[0], тиков = сейчас - было[1];
        if (мс >= ДАВНО_МС || тиков >= ДАВНО_ТИКОВ) {
            ВЕРНУЛАСЬ.put(ты.getUUID(), сейчас);
            McFriend.LOGGER.info("Боря: реакции — тебя не было {} мин ({} игровых мин), жду встречи", мс / 60000, тиков / 1200);
        }
    }

    // ---------- тик ----------

    static void тик(MinecraftServer сервер) {
        int т = сервер.getTickCount();
        if (т % 10 != 0) return;
        for (ServerPlayer ты : сервер.getPlayerList().getPlayers()) {
            if (т % 1200 == 0) Память.of(сервер).был(ты, сервер);
            ServerLevel мир = ты.level();
            long сейчас = мир.getGameTime();
            UUID кто = ты.getUUID();
            if (ты.getHealth() > МАЛО + 4.0F) ПЛОХО.remove(кто);
            BoryaEntity б = Хозяева.свойБоря(ты, ИСКАТЬ);
            if (б == null) {
                забыть(ВОЗРОДИЛАСЬ, кто, сейчас, ЖДАТЬ_ВСТРЕЧИ);
                забыть(ВЕРНУЛАСЬ, кто, сейчас, ЖДАТЬ_ВСТРЕЧИ * 2);
                continue;
            }
            подарок(б, ты, сейчас);
            Long вернулась = ВЕРНУЛАСЬ.get(кто);
            if (вернулась != null) {
                if (сейчас - вернулась > ЖДАТЬ_ВСТРЕЧИ * 2 || б.tasks().current() instanceof Встречает) ВЕРНУЛАСЬ.remove(кто);
                else if (сказать(б, ты, Lines.ИГРОК_ДАВНО_НЕ_БЫЛ, Map.of(), "вход")) {
                    ВЕРНУЛАСЬ.remove(кто);
                    ВОЗРОДИЛАСЬ.remove(кто);
                    Встречает.уже(б);
                }
                continue;
            }
            Long возродилась = ВОЗРОДИЛАСЬ.get(кто);
            if (возродилась != null) {
                if (сейчас - возродилась > ЖДАТЬ_ВСТРЕЧИ || ЛучшийДруг.вУзелке(б) > 0 || б.tasks().current() instanceof ЛучшийДруг) ВОЗРОДИЛАСЬ.remove(кто);
                else if (сказать(б, ты, Lines.ИГРОК_ВОЗРОДИЛСЯ, Map.of(), "респаун")) ВОЗРОДИЛАСЬ.remove(кто);
                continue;
            }
            if (т % 20 == 0 && ты.getHealth() > 0.0F && ты.getHealth() <= МАЛО && !ПЛОХО.contains(кто)
                && сказать(б, ты, Lines.ИГРОК_ПРИ_СМЕРТИ, Map.of(), "здоровье " + ты.getHealth())) {
                ПЛОХО.add(кто);
            }
            if (т % 40 == 0) {
                int поставила = Placed.of(мир).свежие(ты.blockPosition(), 8, сейчас - ОКНО).size();
                if (поставила >= БЛОКОВ) сказать(б, ты, Lines.ИГРОК_СТРОИТ, Map.of(), поставила + " блоков за минуту");
            }
        }
    }

    private static void забыть(Map<UUID, Long> где, UUID кто, long сейчас, long срок) {
        Long с = где.get(кто);
        if (с != null && сейчас - с > срок) где.remove(кто);
    }

    /** Подобрал брошенное тобой: если вещь «непонятная» и за 3 с он ничего не сказал — gift_unknown. */
    static void подарок(BoryaEntity б, ServerPlayer ты, long сейчас) {
        BoryaEntity.Подобрал п = б.подобрал();
        if (п != null && п.от() == ты && п.когда() > ВИДЕЛ_ПОДАРОК.getOrDefault(б, Long.MIN_VALUE)) {
            ВИДЕЛ_ПОДАРОК.put(б, п.когда());
            if (непонятная(п.что())) ПОДАРОК_ЖДЁТ.put(б, п.когда());
        }
        Long когда = ПОДАРОК_ЖДЁТ.get(б);
        if (когда == null || сейчас - когда < ПОДАРОК_ПОДОЖДАТЬ) return;
        if (сейчас - когда > ПОДАРОК_ДО || говорилПосле(б, когда)) {
            ПОДАРОК_ЖДЁТ.remove(б);
            return;
        }
        String что = п == null ? "?" : BuiltInRegistries.ITEM.getKey(п.что().getItem()).getPath();
        if (сказать(б, ты, Lines.ПОДАРОК_НЕПОНЯТНЫЙ, Map.of(), что)) ПОДАРОК_ЖДЁТ.remove(б);
    }

    static boolean говорилПосле(BoryaEntity б, long когда) {
        for (Bubble.Прозвучала з : б.bubble().прозвучали()) if (з.когда() >= когда) return true;
        return false;
    }

    /** Вещь, на которую у Бори своих реплик нет: не еда, не блок, не инструмент, оружие или броня, не руда и не ценность. */
    public static boolean непонятная(ItemStack s) {
        if (s.isEmpty() || s.getItem() instanceof BlockItem) return false;
        if (s.has(DataComponents.FOOD) || s.has(DataComponents.CONSUMABLE) || s.has(DataComponents.POTION_CONTENTS)) return false;
        if (s.has(DataComponents.TOOL) || s.has(DataComponents.WEAPON) || s.has(DataComponents.EQUIPPABLE) || s.has(DataComponents.MAX_DAMAGE)) return false;
        if (Ценности.метка(s) != null) return false;
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (id.endsWith("_ingot") || id.endsWith("_nugget") || id.startsWith("raw_") || id.endsWith("_arrow") || id.endsWith("_trial_key")) return false;
        return !Set.of(
            "stick", "coal", "charcoal", "diamond", "emerald", "lapis_lazuli", "redstone", "quartz", "amethyst_shard", "netherite_scrap",
            "arrow", "flint", "clay_ball", "leather", "feather", "bone_meal", "wheat", "name_tag", "lead", "trial_key", "ender_eye", "brush"
        ).contains(id);
    }

    static String кого(String вид) {
        return switch (вид) {
            case "cow" -> "корову";
            case "mooshroom" -> "грибную корову";
            case "pig" -> "свинку";
            case "sheep" -> "овечку";
            case "chicken" -> "курочку";
            case "rabbit" -> "кролика";
            case "horse" -> "лошадку";
            case "donkey" -> "ослика";
            case "mule" -> "мула";
            case "llama", "trader_llama" -> "ламу";
            case "camel" -> "верблюда";
            case "goat" -> "козу";
            case "fox" -> "лису";
            case "cat" -> "кошку";
            case "wolf" -> "волка";
            case "ocelot" -> "оцелота";
            case "parrot" -> "попугая";
            case "panda" -> "панду";
            case "polar_bear" -> "мишку";
            case "turtle" -> "черепаху";
            case "frog" -> "лягушку";
            case "axolotl" -> "аксолотля";
            case "armadillo" -> "броненосца";
            case "sniffer" -> "нюхача";
            case "bee" -> "пчёлку";
            default -> "зверушку";
        };
    }

    // ---------- сказать ----------

    /** Можно ли сейчас отвлечься на тебя: не бой, не сон, не перебивает, ты рядом и он тебя видит. */
    static boolean можно(BoryaEntity б, ServerPlayer ты, Identifier вид, long сейчас) {
        if (!б.isAlive() || б.isSleeping() || б.вОбмороке() || !ты.isAlive() || ты.isSpectator()) return false;
        if (!Lines.знаем(вид) || !б.said().можно(вид, сейчас)) return false;
        Long было = ПОСЛЕДНЯЯ.get(б);
        if (было != null && сейчас - было < ПАУЗА) return false;
        if (б.bubble().говорит() || б.said().паузаБоя(сейчас) || б.враги().рядом(б, РЯДОМ)) return false;
        Task дело = б.tasks().current();
        if (дело instanceof Fight || дело instanceof Воюет || дело instanceof Foe || дело instanceof Fear || дело instanceof Hide
            || дело instanceof Faint || дело instanceof Sleep) return false;
        if (б.level() != ты.level() || б.distanceTo(ты) > РЯДОМ || !Sights.видитТебя((Entity) б, (Entity) ты)) return false;
        return ты.level().getEntitiesOfClass(Mob.class, ты.getBoundingBox().inflate(12.0), м -> м.isAlive() && м instanceof Enemy).isEmpty();
    }

    static boolean сказать(BoryaEntity б, ServerPlayer ты, Identifier вид, Map<String, String> слова, String подробно) {
        long сейчас = б.level().getGameTime();
        if (!можно(б, ты, вид, сейчас)) return false;
        boolean[] ок = {false};
        Хозяева.какВТике(б, () -> ок[0] = Remark.сказать(б, вид, null, Set.of(), Set.of(), слова));
        if (ок[0]) {
            ПОСЛЕДНЯЯ.put(б, сейчас);
            СКАЗАНО++;
            ПОСЛЕДНЕЕ = вид.getPath();
            б.смотретьПокаГоворит(ты.getEyePosition(), null);
            McFriend.LOGGER.info("Боря: реакция на игрока — {} ({})", вид.getPath(), подробно);
        }
        return ок[0];
    }

    // ---------- память: когда игрок был в игре ----------

    /** Когда игрок последний раз был в игре: мс реального времени и игровой тик. Пишется раз в минуту и при выходе. */
    public static final class Память extends ДанныеМира {
        private static final String ФАЙЛ = "mcfriend_player_seen";
        private static final ДанныеМира.Фабрика<Память> ТИП = new ДанныеМира.Фабрика<>(Память::new, Память::загрузить, null);
        private final Map<UUID, long[]> был = new HashMap<>();

        public static Память of(MinecraftServer сервер) {
            return ДанныеМира.данные(сервер.overworld(), ТИП, ФАЙЛ);
        }

        private static Память загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
            Память п = new Память();
            for (String к : тег.keySet()) {
                CompoundTag о = тег.getCompoundOrEmpty(к);
                try { п.был.put(UUID.fromString(к), new long[]{о.getLongOr("мс", 0L), о.getLongOr("тик", 0L)}); } catch (IllegalArgumentException ignored) {}
            }
            return п;
        }

        @Override
        public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
            this.был.forEach((к, з) -> {
                CompoundTag о = new CompoundTag();
                о.putLong("мс", з[0]);
                о.putLong("тик", з[1]);
                тег.put(к.toString(), о);
            });
            return тег;
        }

        public long[] когда(UUID кто) {
            return this.был.get(кто);
        }

        void был(Player ты, MinecraftServer сервер) {
            this.был(ты.getUUID(), System.currentTimeMillis(), сервер.overworld().getGameTime());
        }

        /** Публично — для стенда: «была тогда-то». */
        public void был(UUID кто, long мс, long тик) {
            this.был.put(кто, new long[]{мс, тик});
            this.setDirty();
        }
    }
}
