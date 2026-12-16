package net.donila.friend.task;

import net.donila.friend.port.ДанныеМира;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.talk.Talk;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;

/**
 * Выбор игрока: считать ли рудой медь (сырая медь и медная руда блоком) и светокамень (пыль и блок; решение 09.12).
 * По умолчанию — нет, как в бете. Впервые увидев медь у себя в мешке рядом с игроком, Боря спрашивает
 * «носить в сундук?» (кнопки в чате). Ответ хранится в мире; поменять — /mcfriend медь|светокамень да|нет.
 * Включённая медь для Бори — как руда: несёт в сундук, не выбрасывает, подбирает.
 * Сама проверка ПодЗемлёй.рудное дополняется mixin'ом МедьВРуде.
 */
public final class МедьРуда {
    /** Один выбор «считать рудой?» — медь или светокамень. */
    static final class Выбор {
        final String имя, слово, кто, вопрос;
        final java.util.function.Predicate<ItemStack> подходит;
        volatile boolean вкл;
        Память память;
        Talk.Line ждём;
        long молчалДо;

        Выбор(String имя, String слово, String кто, String вопрос, java.util.function.Predicate<ItemStack> подходит) {
            this.имя = имя; this.слово = слово; this.кто = кто; this.вопрос = вопрос; this.подходит = подходит;
        }
    }

    private static final String ДА = "да, носи";
    private static final String НЕТ = "нет, не надо";
    private static final int ПОВТОР = 6000;
    static final Выбор МЕДЬ = new Выбор("mcfriend_med", "медь", "Медь",
        "Я медь накопал. Медь тоже носить в сундук, как руду?", МедьРуда::медь);
    static final Выбор СВЕТ = new Выбор("mcfriend_glow", "светокамень", "Светокамень",
        "У меня светокамень. Его тоже носить в сундук, как руду?", МедьРуда::светокамень);
    static final List<Выбор> ВСЕ = List.of(МЕДЬ, СВЕТ);

    private МедьРуда() {}

    /** Вызывается из ПодЗемлёй.рудное: медь и светокамень — руда, если игрок так решил. */
    public static boolean руда(ItemStack s) {
        for (Выбор в : ВСЕ) if (в.вкл && в.подходит.test(s)) return true;
        return false;
    }

    public static boolean медь(ItemStack s) {
        if (s == null || s.isEmpty()) return false;
        if (s.is(Items.RAW_COPPER)) return true;
        return s.getItem() instanceof BlockItem блок && блок.getBlock().defaultBlockState().is(BlockTags.COPPER_ORES);
    }

    public static boolean светокамень(ItemStack s) {
        if (s == null || s.isEmpty()) return false;
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        return id.equals("glowstone_dust") || id.equals("glowstone");
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(сервер -> {
            for (Выбор в : ВСЕ) {
                в.память = ДанныеМира.данные(сервер.overworld(), Память.ТИП, в.имя);
                в.вкл = в.память.вкл;
                в.ждём = null;
                в.молчалДо = 0;
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(сервер -> { for (Выбор в : ВСЕ) { в.вкл = false; в.память = null; в.ждём = null; } });
        ServerTickEvents.END_SERVER_TICK.register(МедьРуда::тик);
        CommandRegistrationCallback.EVENT.register((d, r, e) -> {
            var корень = Commands.literal("mcfriend");
            for (Выбор в : ВСЕ) корень.then(Commands.literal(в.слово)
                .executes(c -> { c.getSource().sendSuccess(() -> Component.literal(состояние(в)), false); return 1; })
                // да/нет — отдельные слова команды: аргумент-строка Brigadier кириллицу не читает
                .then(Commands.literal("да").executes(c -> команда(в, c.getSource(), true)))
                .then(Commands.literal("нет").executes(c -> команда(в, c.getSource(), false))));
            d.register(корень);
        });
    }

    private static int команда(Выбор в, net.minecraft.commands.CommandSourceStack кто, boolean да) {
        решить(в, да, "команда");
        кто.sendSuccess(() -> Component.literal(состояние(в)), false);
        return 1;
    }

    private static String состояние(Выбор в) {
        if (в.память == null) return "Мир не загружен.";
        String к = "/mcfriend " + в.слово;
        return !в.память.спрошено ? в.кто + " для Бори пока не руда; спросит, когда накопает. Решить сразу: " + к + " да или " + к + " нет."
            : в.вкл ? в.кто + " для Бори — руда: бережёт и несёт в сундук вместе с рудой. Выключить: " + к + " нет."
            : в.кто + " для Бори не руда. Включить: " + к + " да.";
    }

    private static void решить(Выбор в, boolean да, String как) {
        if (в.память == null) return;
        в.память.спрошено = true;
        в.память.вкл = да;
        в.память.setDirty();
        в.вкл = да;
        if (в.ждём != null) { Talk.cancel(в.ждём); в.ждём = null; }
        McFriend.LOGGER.info("Боря: {} — {} ({})", в.слово, да ? "руда, ношу в сундук" : "не руда", как);
    }

    private static void тик(MinecraftServer сервер) {
        if (сервер.getTickCount() % 20 != 0) return;
        for (Выбор в : ВСЕ) if (тик(сервер, в)) return;
    }

    /** true — занят вопросом (второй вопрос в тот же тик не задаём). */
    private static boolean тик(MinecraftServer сервер, Выбор в) {
        if (в.память == null || в.память.спрошено) return false;
        if (в.ждём != null) {
            String ответ = в.ждём.answer();
            if (ответ == null) return true;
            в.ждём = null;
            if (ДА.equals(ответ)) решить(в, true, "ответ");
            else if (НЕТ.equals(ответ)) решить(в, false, "ответ");
            else в.молчалДо = сервер.getTickCount() + ПОВТОР;
            return true;
        }
        for (Выбор другой : ВСЕ) if (другой.ждём != null) return false;
        if (сервер.getTickCount() < в.молчалДо) return false;
        for (ServerLevel мир : сервер.getAllLevels()) {
            for (BoryaEntity боря : мир.getEntities(ModEntities.BORYA, b -> b.isAlive())) {
                if (!есть(боря, в)) continue;
                var кто = мир.getNearestPlayer(боря.getX(), боря.getY(), боря.getZ(), 8.0,
                    e -> e instanceof ServerPlayer p && !p.isSpectator() && p.isAlive());
                if (!(кто instanceof ServerPlayer игрок)) continue;
                в.ждём = Talk.begin(боря, игрок, в.слово, в.вопрос, List.of(ДА, НЕТ), true, 120, false, null);
                McFriend.LOGGER.info("Боря: спросил, носить ли {} в сундук", в.слово);
                return true;
            }
        }
        return false;
    }

    private static boolean есть(BoryaEntity боря, Выбор в) {
        var мешок = боря.bag();
        for (int i = 0; i < мешок.getContainerSize(); i++) if (в.подходит.test(мешок.getItem(i))) return true;
        return в.подходит.test(боря.getMainHandItem());
    }

    public static final class Память extends ДанныеМира {
        static final ДанныеМира.Фабрика<Память> ТИП = new ДанныеМира.Фабрика<>(Память::new, Память::загрузить, null);
        boolean спрошено;
        boolean вкл;

        static Память загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
            Память п = new Память();
            п.спрошено = тег.getBooleanOr("спрошено", false);
            п.вкл = тег.getBooleanOr("вкл", false);
            return п;
        }

        @Override
        public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
            тег.putBoolean("спрошено", спрошено);
            тег.putBoolean("вкл", вкл);
            return тег;
        }
    }
}
