package net.donila.friend.task;

import net.donila.friend.port.ДанныеМира;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.skills.НовыеВетки;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Lines;
import net.donila.friend.wheel.Wheel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;

/**
 * Боря рассказывает о прошлом: ведьма, у которой он жил, хижина, зелья, огород, их походы, как она нашла котёнка,
 * как он остался один, её кирка. Рассказы — past_story_1.md (знакомый: коротко и осторожно), past_story_2.md
 * (приятель: походы и смешное), past_story_3.md (друг: личное и грустное).
 *
 * <p>Ступень отношений — по ветке «Дружба» хозяина: закрыта — знакомый (1), уровень 1–3 — приятель (2), 4+ — друг (3).
 * Доступны рассказы своей ступени и ниже. Первым на каждой ступени идёт первый рассказ её файла (вступление), дальше —
 * случайный из нерассказанных. Каждый рассказ — один раз за мир (память по хозяину в мире); кончились — Боря больше
 * не вспоминает, пока не откроется следующая ступень.
 *
 * <p>Когда: Боря давно молчал — 5 мин без реплик (мысли вслух не в счёт: они сами начинаются после 3 мин тишины,
 * а ещё 30 с тишины нужны и после мысли), ты не дальше 8 бл, Боря тебя видит, спокойно — не спит, не в обмороке,
 * не в беде, без поручения, без вопроса в колесе, злых рядом нет, сам не злится. Откат: знакомому 45 мин игрового
 * времени, приятелю 35, другу 30. Ранг 11, как у Замечает: при бое и бегстве (ранг выше) не спрашивается.
 */
public final class Вспоминает implements Task {
    public static final List<Identifier> СТУПЕНИ = List.of(McFriend.id("past_story_1"), McFriend.id("past_story_2"), McFriend.id("past_story_3"));
    static final long МОЛЧАЛ = 6000L, ТИШЕ_МЫСЛИ = 600L, ШАГ = 100L;
    static final long[] ОТКАТ = {54000L, 42000L, 36000L};
    static final double РЯДОМ = 8.0;
    static final String МЫСЛЬ = "thought";
    static final int ДРУГ_С_УРОВНЯ = 4;

    /** Для проверок: последний рассказ («ступень:текст») и сколько раз находился повод. */
    public static volatile String последняя = "";
    public static volatile int поводов;
    public static volatile String почемуНет = "";

    private long следующая;

    @Override public String name() { return "вспоминает"; }
    @Override public int rank() { return 11; }
    @Override public void begin(BoryaEntity who) {}
    @Override public void tick(BoryaEntity who) {}
    @Override public void end(BoryaEntity who) {}
    @Override public boolean done(BoryaEntity who) { return true; }

    /** Ступень отношений хозяина, чьи навыки сейчас в силе (в тике Бори — его хозяина). */
    public static int ступень() {
        if (!НовыеВетки.открыта("friend")) return 1;
        return НовыеВетки.уровень("friend") >= ДРУГ_С_УРОВНЯ ? 3 : 2;
    }

    /** Сколько тиков Боря молчит, не считая мыслей вслух. */
    static long молчал(BoryaEntity who, long т) {
        long тишина = who.bubble().молчит();
        long последняя = Long.MIN_VALUE;
        boolean всё = true;
        for (Bubble.Прозвучала п : who.bubble().прозвучали()) {
            if (МЫСЛЬ.equals(п.место())) continue;
            всё = false;
            последняя = Math.max(последняя, п.когда());
        }
        if (всё && who.bubble().прозвучали().size() >= 1) {
            // в памяти пузыря одни мысли: до самой старой из них молчал не меньше 3 мин — считаем от неё
            long старая = Long.MAX_VALUE;
            for (Bubble.Прозвучала п : who.bubble().прозвучали()) старая = Math.min(старая, п.когда());
            return Math.max(тишина, т - старая + NothingToDo.МЫСЛЬ_МОЛЧАТЬ);
        }
        return последняя == Long.MIN_VALUE ? тишина : Math.max(тишина, т - последняя);
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) return false;
        long т = мир.getGameTime();
        if (т < this.следующая) return false;
        this.следующая = т + ШАГ;
        boolean рассказы = net.donila.friend.entity.НастройкиБори.вкл(who, net.donila.friend.entity.НастройкиБори.РАССКАЗЫ);
        if (who.isSleeping() || who.вОбмороке() || Цветы.беда(who) || who.ordered() || who.злится() || Wheel.ждётОтвета(who)) return нет("занят");
        if (who.враги().настороже() || who.враги().рядом(who, 16.0)) return нет("злые рядом");
        Player ты = Встречает.хозяин(who);
        if (ты == null || ты.level() != мир || ты.isSpectator() || ты.distanceTo(who) > РЯДОМ) return нет("тебя нет рядом");
        if (who.bubble().говорит() || who.bubble().молчит() < ТИШЕ_МЫСЛИ) return нет("говорит");
        if (молчал(who, т) < МОЛЧАЛ) return нет("недавно говорил");
        if (who.тебяНеВидит(this) || who.молчитБезТебя()) return нет("не видит тебя");
        Память п = Память.из(мир.getServer());
        String ключ = ключ(who);
        int ступень = ступень();
        long было = п.когда(ключ);
        if (было != Long.MIN_VALUE && т - было >= 0 && т - было < ОТКАТ[ступень - 1]) return нет("откат");
        // скука по зверям-друзьям — в той же очереди, общий откат (милые мобы)
        if (ЗвериДрузья.скучает(who, т, this)) { п.отметить(ключ, т); return нет("скучает по зверю"); }
        if (!рассказы) return нет("выключены в настройках");
        Выбор выбор = выбрать(п.рассказано(ключ), ступень, who);
        if (выбор == null) return нет("рассказы кончились");
        поводов++;
        СвоиРеплики.загрузить(СТУПЕНИ.get(выбор.ступень - 1));
        if (who.злитсяМолчит(this)) return нет("злится");
        who.bubble().сказатьСЛицом(выбор.фраза, this, СТУПЕНИ.get(выбор.ступень - 1).getPath());
        who.said().сказал(СТУПЕНИ.get(выбор.ступень - 1), т);
        п.рассказал(ключ, выбор.ключ, т);
        последняя = выбор.ступень + ":" + выбор.фраза.текст();
        почемуНет = "";
        McFriend.LOGGER.info("Боря: вспоминает — ступень {} (твоя {}), рассказано {} — «{}»", выбор.ступень, ступень, п.рассказано(ключ).size(), выбор.фраза.текст());
        return false;
    }

    private static boolean нет(String почему) {
        почемуНет = почему;
        return false;
    }

    static String ключ(BoryaEntity who) {
        UUID х = Хозяева.хозяин(who);
        return х != null ? х.toString() : "боря:" + who.getUUID();
    }

    record Выбор(int ступень, String ключ, Lines.Фраза фраза) {}

    /** Первым — вступление самой низкой ступени, где его ещё не было; иначе случайный нерассказанный из доступных. */
    static Выбор выбрать(Set<String> было, int ступень, BoryaEntity who) {
        List<Выбор> можно = new ArrayList<>();
        for (int с = 1; с <= ступень; с++) {
            Identifier вид = СТУПЕНИ.get(с - 1);
            СвоиРеплики.загрузить(вид);
            List<Lines.Фраза> все = Lines.все(вид);
            for (int i = 0; i < все.size(); i++) {
                String к = с + ":" + все.get(i).текст();
                if (было.contains(к)) continue;
                if (i == 0) return new Выбор(с, к, все.get(i));
                можно.add(new Выбор(с, к, все.get(i)));
            }
        }
        return можно.isEmpty() ? null : можно.get(who.getRandom().nextInt(можно.size()));
    }

    /** Память рассказов в мире: кто (хозяин) → что рассказано и когда последний раз. */
    public static final class Память extends ДанныеМира {
        static final ДанныеМира.Фабрика<Память> ТИП = new ДанныеМира.Фабрика<>(Память::new, Память::загрузить, null);
        final Map<String, Set<String>> рассказано = new HashMap<>();
        final Map<String, Long> когда = new HashMap<>();

        public static Память из(MinecraftServer сервер) {
            return ДанныеМира.данные(сервер.overworld(), ТИП, "mcfriend_past");
        }

        static Память загрузить(CompoundTag тег, HolderLookup.Provider реестры) {
            Память п = new Память();
            CompoundTag все = тег.getCompoundOrEmpty("кто");
            for (String кто : все.keySet()) {
                CompoundTag з = все.getCompoundOrEmpty(кто);
                Set<String> было = new LinkedHashSet<>();
                ListTag список = з.getListOrEmpty("было");
                for (int i = 0; i < список.size(); i++) было.add(список.getStringOr(i, ""));
                п.рассказано.put(кто, было);
                if (з.contains("когда")) п.когда.put(кто, з.getLongOr("когда", 0L));
            }
            return п;
        }

        @Override
        public CompoundTag save(CompoundTag тег, HolderLookup.Provider реестры) {
            CompoundTag все = new CompoundTag();
            for (Map.Entry<String, Set<String>> е : this.рассказано.entrySet()) {
                CompoundTag з = new CompoundTag();
                ListTag список = new ListTag();
                for (String с : е.getValue()) список.add(StringTag.valueOf(с));
                з.put("было", список);
                Long к = this.когда.get(е.getKey());
                if (к != null) з.putLong("когда", к);
                все.put(е.getKey(), з);
            }
            тег.put("кто", все);
            return тег;
        }

        public Set<String> рассказано(String кто) {
            return this.рассказано.getOrDefault(кто, Set.of());
        }

        public long когда(String кто) {
            return this.когда.getOrDefault(кто, Long.MIN_VALUE);
        }

        void рассказал(String кто, String что, long т) {
            this.рассказано.computeIfAbsent(кто, к -> new LinkedHashSet<>()).add(что);
            this.когда.put(кто, т);
            this.setDirty();
        }

        /** Скука по зверю заняла очередь рассказов: только время, без рассказа. */
        void отметить(String кто, long т) {
            this.когда.put(кто, т);
            this.setDirty();
        }

        /** Для проверок: забыть всё. */
        public void забыть() {
            this.рассказано.clear();
            this.когда.clear();
            this.setDirty();
        }
    }
}
