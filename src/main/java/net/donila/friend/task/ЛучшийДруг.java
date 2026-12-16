package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.mixin.ItemAgeAccess;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.HolderLookup;

/**
 * Дружба, узел «Лучший друг» (friend.лучший, 10.12). Ты умерла, Боря был не дальше 64 бл — твои выпавшие вещи
 * помечаются (поднять их можешь только ты, пока они лежат — не исчезают). Боря бросает дело, обходит их и складывает
 * в отдельный узелок — не в мешок: мешок не переполнится, свои вещи он с твоими не смешает и твоё не потратит.
 * Узелок вмещает всё (больше твоего инвентаря выпасть не может). Потом идёт к тебе; если ты ещё не возродилась —
 * ждёт у твоей кровати (точки возрождения). Подошёл — отдаёт всё в инвентарь, что не влезло — кладёт под ноги (поднять можешь только ты).
 * Сохранность: вещь переходит с земли в узелок за один тик (сущность удаляется в том же месте) — ни пропасть, ни удвоиться;
 * узелок пишется в NBT Бори (mixin УзелокБори); если Борю убрали насовсем (ушёл, убит) — узелок высыпается на месте.
 * Сначала ближние; к вещи, к которой 5 с не удаётся подойти ближе, — откладывает и берётся за другие, потом пробует снова (до 3 кругов).
 * Не достал за 3 круга или собирает дольше 3 мин — оставляет лежать (вещь твоя, исчезнет как обычно). Пока ты мертва — после сбора ждёт у точки возрождения.
 * Опыт дружбе: +5 за отданный узелок. Мультиплеер: только вещи своего хозяина.
 */
public final class ЛучшийДруг implements Task {
    public static final Identifier СОБИРАЮ = McFriend.id("friend_best_pick");
    public static final Identifier ДЕРЖИ = McFriend.id("friend_best_give");
    static final double РЯДОМ_СО_СМЕРТЬЮ = 64.0;
    static final int НЕ_БЛИЖЕ_ТИКОВ = 100;
    static final int КРУГОВ = 3;
    static final int СОБИРАТЬ_ТИКОВ = 3600;
    static final int НЕСТИ_ТИКОВ = 2400;
    static final double К_КРОВАТИ = 160.0;

    /** Вещи, выпавшие при смерти хозяина: что ещё лежит и где умерла. */
    static final class Смерть {
        final ResourceKey<Level> мир;
        final Vec3 где;
        final Set<UUID> вещи = new LinkedHashSet<>();
        final Set<UUID> бросил = new HashSet<>();
        final UUID чья;

        Смерть(ResourceKey<Level> мир, Vec3 где, UUID чья) {
            this.мир = мир;
            this.где = где;
            this.чья = чья;
        }
    }

    private static final Map<BoryaEntity, Смерть> СМЕРТИ = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BoryaEntity, List<ItemStack>> УЗЕЛОК = Collections.synchronizedMap(new WeakHashMap<>());
    private static boolean подписан;

    private final Посылка посылка = new Посылка();
    private boolean кончил;
    private int начал;
    private UUID цель;
    private double лучше;
    private int лучшеВ;
    private int кругов;
    private final Set<UUID> отложены = new HashSet<>();
    private boolean ждёт;
    /** Собирать больше нечего — несёт узелок тебе или к точке возрождения. */
    private boolean несёт;
    private long можноС = Long.MIN_VALUE / 2;

    public ЛучшийДруг() {
        подписаться();
    }

    static synchronized void подписаться() {
        if (подписан) return;
        подписан = true;
        ServerLivingEntityEvents.AFTER_DEATH.register((кто, откуда) -> {
            if (кто instanceof ServerPlayer игрок) {
                try {
                    умерла(игрок);
                } catch (RuntimeException e) {
                    McFriend.LOGGER.error("Боря: лучший друг — ошибка при твоей смерти", e);
                }
            }
        });
    }

    /** Сразу после смерти игрока (вещи уже выпали): пометить их для его Бори. */
    static void умерла(ServerPlayer игрок) {
        ServerLevel мир = игрок.level();
        BoryaEntity боря = Хозяева.свойБоря(игрок, РЯДОМ_СО_СМЕРТЬЮ);
        if (боря == null) return;
        UUID х = Хозяева.хозяин(боря);
        if (х != null && !х.equals(игрок.getUUID())) return;
        boolean[] можно = {false};
        Хозяева.какВТике(боря, () -> можно[0] = OpenSkills.открыт("friend", "лучший"));
        if (!можно[0]) return;
        List<ItemEntity> выпало = мир.getEntitiesOfClass(ItemEntity.class, игрок.getBoundingBox().inflate(3.0),
                e -> e.isAlive() && e.getAge() <= 1 && !e.getItem().isEmpty() && !ЯйцаПерья.чья(e));
        if (выпало.isEmpty()) {
            McFriend.LOGGER.info("Боря: лучший друг — ты умерла, но вещей не выпало");
            return;
        }
        Смерть с = СМЕРТИ.get(боря);
        if (с == null || !с.мир.equals(мир.dimension())) {
            с = new Смерть(мир.dimension(), игрок.position(), игрок.getUUID());
            СМЕРТИ.put(боря, с);
        }
        int штук = 0;
        for (ItemEntity e : выпало) {
            e.setTarget(игрок.getUUID());
            с.вещи.add(e.getUUID());
            штук += e.getItem().getCount();
        }
        McFriend.LOGGER.info("Боря: лучший друг — ты умерла в {}, выпало {} стаков ({} шт.), я в {} бл — соберу",
                игрок.blockPosition().toShortString(), выпало.size(), штук, String.format("%.0f", боря.distanceTo(игрок)));
    }

    // ---------- узелок: доступ, NBT, высыпать ----------

    public static List<ItemStack> узелок(BoryaEntity who) {
        return УЗЕЛОК.computeIfAbsent(who, к -> new ArrayList<>());
    }

    public static int вУзелке(BoryaEntity who) {
        List<ItemStack> у = УЗЕЛОК.get(who);
        int n = 0;
        if (у != null) for (ItemStack s : у) n += s.getCount();
        return n;
    }

    public static void записать(BoryaEntity who, CompoundTag тег) {
        List<ItemStack> у = УЗЕЛОК.get(who);
        if (у == null || у.isEmpty()) return;
        ListTag список = new ListTag();
        for (ItemStack s : у) {
            if (s.isEmpty()) continue;
            список.add(Порт26.сохранить(s, who.registryAccess()));
        }
        тег.put("узелок", список);
    }

    public static void прочитать(BoryaEntity who, CompoundTag тег) {
        if (!тег.contains("узелок")) return;
        ListTag список = тег.getListOrEmpty("узелок");
        List<ItemStack> у = new ArrayList<>();
        for (int i = 0; i < список.size(); ++i) {
            Порт26.разобрать(who.registryAccess(), список.getCompoundOrEmpty(i)).ifPresent(у::add);
        }
        УЗЕЛОК.put(who, у);
        if (!у.isEmpty()) McFriend.LOGGER.info("Боря: лучший друг — в узелке после загрузки {} стаков ({} шт.)", у.size(), вУзелке(who));
    }

    /** Борю убрали насовсем (ушёл, убит, стёрт) — узелок высыпается, ничего не пропадает. */
    public static void высыпать(BoryaEntity who) {
        List<ItemStack> у = УЗЕЛОК.remove(who);
        СМЕРТИ.remove(who);
        if (у == null || у.isEmpty() || !(who.level() instanceof ServerLevel мир)) return;
        UUID х = Хозяева.хозяин(who);
        int n = 0;
        for (ItemStack s : у) {
            if (s.isEmpty()) continue;
            ItemEntity e = new ItemEntity(мир, who.getX(), who.getY() + 0.5, who.getZ(), s);
            if (х != null) e.setTarget(х);
            e.setDefaultPickUpDelay();
            мир.addFreshEntity(e);
            n += s.getCount();
        }
        McFriend.LOGGER.info("Боря: лучший друг — меня убрали, узелок высыпан на месте: {} шт.", n);
    }

    // ---------- занятие ----------

    @Override
    public String name() {
        return this.несёт ? "несёт тебе твои вещи" : "собирает твои вещи";
    }

    @Override
    public String doing() {
        return this.ждёт ? "ждёт у кровати" : "";
    }

    @Override
    public int rank() {
        return 13; // выше обычных дел (≤ 12) и «за тобой»; драка, огонь, обморок — важнее
    }

    static boolean можетИдти(BoryaEntity who) {
        return who.isAlive() && !who.погиб() && !who.isSleeping() && !who.вОбмороке();
    }

    /** Ещё лежащие помеченные вещи в мире Бори. */
    private static List<ItemEntity> лежат(BoryaEntity who, ServerLevel мир) {
        Смерть с = СМЕРТИ.get(who);
        List<ItemEntity> есть = new ArrayList<>();
        if (с == null || !с.мир.equals(мир.dimension())) return есть;
        for (var it = с.вещи.iterator(); it.hasNext(); ) {
            UUID id = it.next();
            if (с.бросил.contains(id)) continue;
            Entity e = мир.getEntity(id);
            if (e instanceof ItemEntity в && в.isAlive()) есть.add(в);
            else if (e == null && мир.isLoaded(BlockPos.containing(с.где)) || e != null) {
                it.remove(); // подняла сама, сгорела или ушла в пустоту
            }
        }
        if (с.вещи.isEmpty() || с.вещи.size() == с.бросил.size()) СМЕРТИ.remove(who);
        return есть;
    }

    private static ServerPlayer хозяинОнлайн(BoryaEntity who, ServerLevel мир) {
        UUID х = Хозяева.хозяин(who);
        if (х != null) return мир.getServer().getPlayerList().getPlayer(х);
        Смерть с = СМЕРТИ.get(who);
        if (с != null) return мир.getServer().getPlayerList().getPlayer(с.чья);
        Player ты = Встречает.хозяин(who);
        return ты instanceof ServerPlayer и ? и : null;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир) || who.tickCount % 10 != 0 || мир.getGameTime() < this.можноС) return false;
        if (!можетИдти(who)) return false;
        boolean есть = СМЕРТИ.containsKey(who);
        List<ItemStack> у = УЗЕЛОК.get(who);
        if (!есть && (у == null || у.isEmpty())) return false;
        if (есть && !лежат(who, мир).isEmpty()) return true;
        if (у == null || у.isEmpty()) return false;
        ServerPlayer ты = хозяинОнлайн(who, мир);
        return ты != null && ты.level() == мир && (ты.isAlive() ? ты.distanceTo(who) <= 128.0 : кровать(ты, мир) != null);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.начал = who.tickCount;
        this.цель = null;
        this.кругов = 0;
        this.отложены.clear();
        this.ждёт = false;
        this.несёт = false;
        this.посылка.сброс();
        boolean собирать = СМЕРТИ.containsKey(who);
        McFriend.LOGGER.info("Боря: лучший друг — {} (в узелке {} шт.)", собирать ? "иду собирать твои вещи" : "несу тебе узелок", вУзелке(who));
        if (собирать) СвоиРеплики.сказать(who, СОБИРАЮ, this);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        if (!можетИдти(who)) { this.кончил = true; return; }
        List<ItemEntity> лежат = СМЕРТИ.containsKey(who) ? лежат(who, мир) : List.of();
        if (!лежат.isEmpty()) {
            this.несёт = false;
            this.собирать(who, мир, лежат);
            return;
        }
        if (узелок(who).isEmpty()) { this.кончил = true; return; }
        this.несёт = true;
        this.нести(who, мир);
    }

    private void собирать(BoryaEntity who, ServerLevel мир, List<ItemEntity> лежат) {
        Смерть с = СМЕРТИ.get(who);
        if (who.tickCount % 20 == 0) for (ItemEntity e : лежат) ((ItemAgeAccess) e).mcfriend$возраст(0); // пока несу — не исчезают
        if (who.tickCount - this.начал > СОБИРАТЬ_ТИКОВ) {
            for (ItemEntity e : лежат) с.бросил.add(e.getUUID());
            McFriend.LOGGER.info("Боря: лучший друг — собираю дольше 3 мин, оставил лежать {} стаков", лежат.size());
            return;
        }
        // сначала то, до чего ещё не пробовал достать; отложенные — следующим кругом (не больше 3 кругов)
        List<ItemEntity> можно = new ArrayList<>();
        for (ItemEntity e : лежат) if (!this.отложены.contains(e.getUUID())) можно.add(e);
        if (можно.isEmpty()) {
            if (++this.кругов >= КРУГОВ) {
                for (ItemEntity e : лежат) с.бросил.add(e.getUUID());
                McFriend.LOGGER.info("Боря: лучший друг — {} стаков не достать и за {} круга, оставил лежать", лежат.size(), КРУГОВ);
                return;
            }
            McFriend.LOGGER.info("Боря: лучший друг — круг {}: снова пробую отложенные ({} стаков)", this.кругов + 1, лежат.size());
            this.отложены.clear();
            можно = лежат;
        }
        ItemEntity цель = null;
        for (ItemEntity e : можно) if (e.getUUID().equals(this.цель)) цель = e;
        if (цель == null) { // новая цель — ближайшая; пока не взята или не отложена, не меняется
            for (ItemEntity e : можно) if (цель == null || e.distanceToSqr(who) < цель.distanceToSqr(who)) цель = e;
            this.цель = цель.getUUID();
            this.лучше = Double.MAX_VALUE;
            this.лучшеВ = who.tickCount;
            this.посылка.сброс();
        }
        // взять всё, что уже под лапами (не только цель)
        net.minecraft.world.phys.AABB лапы = who.getBoundingBox().inflate(1.2, 0.8, 1.2);
        for (ItemEntity e : лежат) {
            if (e.getBoundingBox().intersects(лапы)) {
                this.взять(who, e);
                if (e.getUUID().equals(this.цель)) this.цель = null;
            }
        }
        if (this.цель == null) return;
        double д = Math.sqrt(цель.distanceToSqr(who));
        if (д < this.лучше - 0.3) { this.лучше = д; this.лучшеВ = who.tickCount; }
        if (who.tickCount - this.лучшеВ > НЕ_БЛИЖЕ_ТИКОВ) { // 5 с не подходит ближе — отложить, взяться за другие
            this.отложены.add(цель.getUUID());
            McFriend.LOGGER.info("Боря: лучший друг — к {} в {} не подойти ({} бл), откладываю", цель.getItem().getHoverName().getString(), цель.blockPosition().toShortString(), String.format("%.1f", д));
            this.цель = null;
            who.stop();
            return;
        }
        if (!this.посылка.идёт(who) || who.tickCount - this.лучшеВ > 40) { // стоит на месте — заново проложить путь
            if (who.tickCount - this.лучшеВ > 40 && this.посылка.идёт(who)) who.stop();
            this.посылка.к(who, цель.blockPosition(), цель.position(), 0.5);
        }
    }

    /** С земли — в узелок, за один тик: сущность удаляется, стопка уходит в узелок целиком. */
    private void взять(BoryaEntity who, ItemEntity e) {
        if (!e.isAlive() || e.getItem().isEmpty()) return;
        ItemStack s = e.getItem().copy();
        who.take(e, s.getCount());
        e.discard();
        узелок(who).add(s);
        Смерть с = СМЕРТИ.get(who);
        if (с != null) с.вещи.remove(e.getUUID());
        McFriend.LOGGER.info("Боря: лучший друг — подобрал твоё: {} ×{} (в узелке {} шт.)", s.getHoverName().getString(), s.getCount(), вУзелке(who));
    }

    /** Точка возрождения игрока в этом мире не дальше 160 бл от Бори, иначе null. */
    static BlockPos кровать(ServerPlayer ты, ServerLevel мир) {
        BlockPos к = Порт26.respawnPos(ты);
        if (к == null || !Порт26.respawnDim(ты).equals(мир.dimension())) return null;
        return к;
    }

    private void нести(BoryaEntity who, ServerLevel мир) {
        ServerPlayer ты = хозяинОнлайн(who, мир);
        if (ты == null || ты.level() != мир) { this.кончил = true; return; }
        if (who.tickCount - this.начал > СОБИРАТЬ_ТИКОВ + НЕСТИ_ТИКОВ) {
            McFriend.LOGGER.info("Боря: лучший друг — не дошёл до тебя, узелок пока у меня ({} шт.)", вУзелке(who));
            this.можноС = мир.getGameTime() + 200L;
            this.кончил = true;
            return;
        }
        if (who.tickCount % 100 == 0) McFriend.LOGGER.info("Боря: лучший друг — несу: ты {} в {}, точка возрождения {}, я в {}",
                ты.isAlive() ? "жива" : "не возродилась", ты.blockPosition().toShortString(), Порт26.respawnPos(ты), who.blockPosition().toShortString());
        if (!ты.isAlive()) {
            BlockPos к = кровать(ты, мир);
            if (к == null || Math.sqrt(к.distSqr(who.blockPosition())) > К_КРОВАТИ) { this.кончил = true; return; }
            if (Math.sqrt(к.distToCenterSqr(who.position())) > 3.0) {
                if (this.посылка.к(who, к, Vec3.atCenterOf(к), 1.0) == false && who.tickCount % 100 == 0)
                    McFriend.LOGGER.info("Боря: лучший друг — к кровати {} пока не иду (дорога не найдена или уже иду)", к.toShortString());
            } else if (!this.ждёт) {
                this.ждёт = true;
                who.stop();
                McFriend.LOGGER.info("Боря: лучший друг — жду тебя у кровати {} с узелком ({} шт.)", к.toShortString(), вУзелке(who));
            }
            return;
        }
        this.ждёт = false;
        double даль = who.distanceTo(ты);
        if (даль > 64.0 && Teleport.поближе(who, ты)) {
            this.посылка.сброс();
            return;
        }
        if (даль > 3.0) {
            this.посылка.кТебе(who, ты.blockPosition(), ты.position(), 1.0);
            return;
        }
        who.stop();
        who.getLookControl().setLookAt(ты.getX(), ты.getEyeY(), ты.getZ());
        this.отдать(who, мир, ты);
        this.кончил = true;
    }

    private void отдать(BoryaEntity who, ServerLevel мир, ServerPlayer ты) {
        List<ItemStack> у = УЗЕЛОК.remove(who);
        if (у == null) return;
        int вРуки = 0, подНоги = 0;
        for (ItemStack s : у) {
            if (s.isEmpty()) continue;
            ItemStack к = s.copy();
            int было = к.getCount();
            // броня — сразу на тебя, если это место пустое (иначе полный инвентарь не вместит своё же)
            net.minecraft.world.entity.EquipmentSlot куда = ты.getEquipmentSlotForItem(к);
            if (куда.getType() == net.minecraft.world.entity.EquipmentSlot.Type.HUMANOID_ARMOR && ты.getItemBySlot(куда).isEmpty()) {
                ты.setItemSlot(куда, к.copy());
                к.setCount(0);
            }
            if (!к.isEmpty()) ты.getInventory().add(к);
            вРуки += было - к.getCount();
            if (!к.isEmpty()) {
                ItemEntity e = new ItemEntity(мир, ты.getX(), ты.getY() + 0.3, ты.getZ(), к, 0.0, 0.1, 0.0);
                e.setTarget(ты.getUUID());
                e.setPickUpDelay(10);
                мир.addFreshEntity(e);
                подНоги += к.getCount();
            }
        }
        СвоиРеплики.сказать(who, ДЕРЖИ, ты);
        McFriend.LOGGER.info("Боря: лучший друг — отдал узелок: {} шт. в инвентарь, {} шт. под ноги (не влезло)", вРуки, подНоги);
        UUID чей = Хозяева.хозяин(who);
        Runnable опыт = () -> НовыеВетки.опыт("friend", 5, "вернул вещи после смерти");
        if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        this.кончил = true;
        this.ждёт = false;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }
}
