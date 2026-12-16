package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ЗоныИгрока;
import net.donila.friend.move.Terrain;
import net.donila.friend.port.Порт26;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * «Звери-друзья»: Боря провожает прирученных домой — вечером и ночью, в дождь и грозу, по кнопке «Отведи зверей
 * домой» (J, вкладка «Звери»). Дом — зона дома из настроек. Боря идёт к двери, звери — за ним; у двери открывает
 * её (если закрыта — и запоминает, что открывал), ждёт, пока все зайдут, заходит сам и закрывает за собой.
 * Крупных (в дверь не пройдут) — к загону-ферме из настроек, если есть, иначе к дому. Отстал — Боря ждёт,
 * потом подтягивает к себе (только в безопасном месте); не вышло дважды — честно говорит, что не дойдёт, и
 * идёт без него. Без бесконечных циклов: на всё 90 с.
 * Утром (и когда дождь кончился) звери выходят сами — «Ручные» снимают «дома», а закрытую дверь они обходят
 * тем, что Боря подтягивает их к себе.
 */
public final class ПровожаетЗверей implements Task {
    public static volatile int ПРОВОДИЛ, НЕ_ВЫШЛО;
    public static volatile String почемуНет = "";
    /** кнопка в окне: по ключу хозяина — когда нажали */
    static final Map<String, Long> КНОПКА = new HashMap<>();

    private final Посылка посылка = new Посылка();
    private final List<Mob> ведёт = new ArrayList<>();
    private final Set<UUID> бросил = new HashSet<>();
    private final Map<UUID, Integer> подтягивал = new HashMap<>();
    /** сколько тиков маленький зверь топчется в проёме и не заходит (лиса залезает на открытую створку) */
    private final Map<UUID, Integer> вПроёме = new HashMap<>();
    /** зверь снаружи идёт к двери: {ближе всего было, секунд без продвижения} */
    private final Map<UUID, double[]> кДвери = new HashMap<>();
    private BlockPos дверь, снаружи, внутри;
    private Vec3 сбоку;
    private boolean открывал;
    private int фаза, фазаС, с, ждалС;
    private boolean кончил;
    private long проверкаПосле, откатДо;
    private String почему = "";

    @Override
    public String name() {
        return "провожает зверей домой";
    }

    @Override
    public String doing() {
        return "ведёт зверей домой" + (this.почему.isEmpty() ? "" : " · " + this.почему);
    }

    @Override
    public int rank() {
        return 12;
    }

    private static boolean нет(String п) {
        почемуНет = п;
        return false;
    }

    static String зачем(BoryaEntity who, ServerLevel мир) {
        Long к = КНОПКА.get(ЗвериДрузья.ключ(who));
        if (к != null && мир.getGameTime() - к < 2400L) return "кнопка";
        if (мир.isThundering()) return "гроза";
        if (мир.isRaining()) return "дождь";
        long ч = мир.getOverworldClockTime() % 24000L;
        if (ч >= 12000L || Sleep.ночь(мир)) return "ночь";
        return null;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) return !this.кончил;
        if (!(who.level() instanceof ServerLevel мир)) return false;
        long т = мир.getGameTime();
        if (т < this.проверкаПосле) return false;
        this.проверкаПосле = т + 40L;
        if (т < this.откатДо && !"кнопка".equals(зачем(who, мир))) return нет("откат");
        if (!who.isAlive() || who.погиб() || who.isSleeping() || who.вОбмороке() || who.ordered()) return нет("не может");
        if (Ручные.вОпасности(who) && !Ручные.впуститьИзДома(who)) return нет("опасно — звери и так ждут у дома");
        Vec3 дом = Ручные.центрДома(who);
        if (дом == null) return нет("дома нет");
        if (who.position().distanceTo(дом) > 96.0) return нет("дом далеко");
        String з = зачем(who, мир);
        if (з == null) return нет("день и ясно");
        Ручные р = Ручные.память(мир.getServer());
        Map<UUID, Ручные.Ручной> мои = р.мои(ЗвериДрузья.ключ(who));
        this.ведёт.clear();
        if (Ручные.ОТЛАДКА) McFriend.LOGGER.info("Боря: звери [отладка] проводы: зачем «{}», моих {}, загружены {}", з, мои.size(), Ручные.загружены(who).size());
        for (Mob м : Ручные.загружены(who)) {
            Ручные.Ручной ч = мои.get(м.getUUID());
            if (Ручные.ОТЛАДКА) McFriend.LOGGER.info("Боря: звери [отладка]   {} — мой {}, до Бори {}, дома {}, вДоме {}, крупный {}", ЗвериДрузья.память(мир.getServer()).имя(м.getUUID()), ч != null,
                String.format(java.util.Locale.ROOT, "%.1f", м.distanceTo(who)), ч != null && ч.дома, Ручные.вДоме(who, м), Ручные.крупный(м));
            if (ч == null || м.level() != мир || м.distanceTo(who) > 48.0) continue;
            if (ч.дома && (Ручные.вДоме(who, м) || Ручные.крупный(м))) continue;
            if (Ручные.вДоме(who, м) && !Ручные.крупный(м)) { ч.дома = true; р.setDirty(); continue; }
            this.ведёт.add(м);
        }
        if (this.ведёт.isEmpty()) {
            if (з.equals("кнопка")) КНОПКА.remove(ЗвериДрузья.ключ(who));
            return нет("все дома");
        }
        this.почему = з;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.фаза = 0;
        this.фазаС = who.tickCount;
        this.с = who.tickCount;
        this.ждалС = -1;
        this.бросил.clear();
        this.подтягивал.clear();
        this.вПроёме.clear();
        this.кДвери.clear();
        this.открывал = false;
        this.посылка.сброс();
        ServerLevel мир = (ServerLevel) who.level();
        this.найтиДверь(who, мир);
        ЗвериДрузья д = ЗвериДрузья.память(мир.getServer());
        List<String> имена = new ArrayList<>();
        for (Mob м : this.ведёт) имена.add(д.имя(м.getUUID()));
        String файл = Ручные.впуститьИзДома(who) ? "cute_tame_home_letin"
            : switch (this.почему) { case "дождь", "гроза" -> "cute_tame_home_rain"; case "кнопка" -> "cute_tame_home_go"; default -> "cute_tame_home_night"; };
        ЗвериДрузья.сказать(who, файл, this, Map.of("кличка", String.join(", ", имена)));
        McFriend.LOGGER.info("Боря: звери — веду домой ({}): {}; дверь {}", this.почему, String.join(", ", имена), this.дверь == null ? "нет" : this.дверь.toShortString());
    }

    /** ближайшая к Боре дверь/калитка на краю дома: снаружи и внутри от неё */
    private void найтиДверь(BoryaEntity who, ServerLevel мир) {
        this.дверь = this.снаружи = this.внутри = null;
        BlockPos[] д = дверьДома(who, who.blockPosition());
        if (д == null) return;
        this.дверь = д[0];
        this.снаружи = д[1];
        this.внутри = д[2];
    }

    /** Дверь/калитка на краю дома, ближайшая к точке «от»: {дверь, снаружи, внутри} или null. Ищет по всей высоте
     *  коробки дома: у дома на склоне или с подвалом низ коробки бывает на 15–20 бл ниже пола (грибной дом в её мире —
     *  коробка 57..94, дверь и пол на 67), раньше дверь искалась только в низ..низ+3 и не находилась. */
    static BlockPos[] дверьДома(BoryaEntity who, BlockPos от) {
        BoundingBox к = ЗоныИгрока.коробкаДома(who);
        if (Ручные.ОТЛАДКА) McFriend.LOGGER.info("Боря: звери [отладка] дверь: коробка дома {}, от {}", к, от.toShortString());
        if (к == null) return null;
        Level мир = who.level();
        BlockPos[] лучшая = null;
        double лучше = Double.MAX_VALUE;
        for (int x = к.minX() - 1; x <= к.maxX() + 1; x++) for (int z = к.minZ() - 1; z <= к.maxZ() + 1; z++) for (int y = к.minY(); y <= к.maxY(); y++) {
            BlockPos п = new BlockPos(x, y, z);
            BlockState st = мир.getBlockState(п);
            boolean дв = Terrain.openableDoor(st) && st.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
            boolean кал = Terrain.openableGate(st);
            if (!дв && !кал) continue;
            Direction вдоль = st.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos а = п.relative(вдоль), б = п.relative(вдоль.getOpposite());
            boolean аВнутри = ЗоныИгрока.вДоме(who, а, 0), бВнутри = ЗоныИгрока.вДоме(who, б, 0);
            if (Ручные.ОТЛАДКА) McFriend.LOGGER.info("Боря: звери [отладка]   {} {} — {} в доме {}, {} в доме {}", дв ? "дверь" : "калитка", п.toShortString(), а.toShortString(), аВнутри, б.toShortString(), бВнутри);
            if (аВнутри == бВнутри) continue;
            // к двери должно быть можно подойти с обеих сторон: калитка на стене над обрывом (её грибной дом, 19,70,308 —
            // снаружи 6 бл пустоты) — не вход, звери оставались под ней
            BlockPos сн = аВнутри ? б : а, вн = аВнутри ? а : б;
            boolean подойти = (Ручные.стоять(мир, сн) || Ручные.стоять(мир, сн.below())) && (Ручные.стоять(мир, вн) || Ручные.стоять(мир, вн.below()));
            if (Ручные.ОТЛАДКА && !подойти) McFriend.LOGGER.info("Боря: звери [отладка]   {} — не подойти, не вход", п.toShortString());
            if (!подойти) continue;
            double д = от.distSqr(п);
            if (д < лучше) {
                лучше = д;
                лучшая = new BlockPos[]{п, аВнутри ? б : а, аВнутри ? а : б};
            }
        }
        return лучшая;
    }

    private void закончить(String п) {
        if (this.кончил) return;
        this.кончил = true;
        McFriend.LOGGER.info("Боря: звери — проводы домой: {}", п);
    }

    private boolean открыта(ServerLevel мир) {
        BlockState st = мир.getBlockState(this.дверь);
        return Terrain.openableDoor(st) ? !Terrain.shut(st) : Terrain.openableGate(st) && !Terrain.shutGate(мир, this.дверь);
    }

    /** открытые двери в двух блоках от нашей по той же стене (двойная дверь, соседний вход) — закрыть; true, если закрыл хоть одну */
    private boolean закрытьСоседние(BoryaEntity who, ServerLevel мир) {
        if (this.дверь == null) return false;
        boolean закрыл = false;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (dx == 0 && dz == 0 || dx != 0 && dz != 0) continue;
            BlockPos п = this.дверь.offset(dx, 0, dz);
            BlockState st = мир.getBlockState(п);
            if (Terrain.openableDoor(st) && !Terrain.shut(st) && st.getBlock() instanceof DoorBlock db) { выпихнуть(who, мир, п); db.setOpen(null, мир, st, п, false); закрыл = true; }
        }
        return закрыл;
    }

    /** Злой в проёме двери — наружу, на клетку вне дома. Иначе закрытая створка оставляет его в доме: в её грибном доме
     *  зомби стоял в проёме второй створки (29,67,306) — дверь закрыли, и он оказался внутри (z 306.7). */
    static int выпихнуть(BoryaEntity who, ServerLevel мир, BlockPos дверь) {
        BlockState st = мир.getBlockState(дверь);
        if (!st.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)) return 0;
        net.minecraft.core.Direction вдоль = st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
        BlockPos а = дверь.relative(вдоль), б = дверь.relative(вдоль.getOpposite());
        BlockPos наружу = !ЗоныИгрока.вДоме(who, а, 0) ? а : !ЗоныИгрока.вДоме(who, б, 0) ? б : null;
        if (наружу == null) return 0;
        int n = 0;
        for (Mob м : мир.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(дверь).inflate(0.1, 0, 0.1), м -> м.isAlive() && Enemies.злой(м))) {
            м.snapTo(наружу.getX() + 0.5, наружу.getY(), наружу.getZ() + 0.5, м.getYRot(), м.getXRot());
            м.getNavigation().stop();
            n++;
            McFriend.LOGGER.info("Боря: звери — {} в проёме двери {}, выпихнул наружу ({})", м.getName().getString(), кратко(дверь), кратко(наружу));
        }
        if (n > 0) {
            Порт26.swing(who, InteractionHand.MAIN_HAND);
            long т = мир.getGameTime();
            if (ЗвериДрузья.можно(who, "выпихнул", т)) {
                ЗвериДрузья.откат(who, "выпихнул", т + 600L);
                ЗвериДрузья.сказать(who, "cute_door_push", "ручные", Map.of());
            }
        }
        return n;
    }

    /** раз в секунду, пока ручные дома: злой в проёме закрытой двери дома (и соседней створки) — наружу */
    static void дверьНаЗамке(BoryaEntity who, ServerLevel мир) {
        BlockPos[] вход = дверьДома(who, who.blockPosition());
        if (вход == null) return;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (dx != 0 && dz != 0) continue;
            BlockPos п = вход[0].offset(dx, 0, dz);
            BlockState st = мир.getBlockState(п);
            if (Terrain.openableDoor(st) && Terrain.shut(st)) выпихнуть(who, мир, п);
        }
    }

    private void дверь(BoryaEntity who, ServerLevel мир, boolean открыть) {
        if (this.дверь == null) return;
        BlockState st = мир.getBlockState(this.дверь);
        if (Terrain.openableDoor(st) && st.getBlock() instanceof DoorBlock db) db.setOpen(who, мир, st, this.дверь, открыть);
        else if (Terrain.openableGate(st)) мир.setBlock(this.дверь, st.setValue(FenceGateBlock.OPEN, открыть), 10);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || !(who.level() instanceof ServerLevel мир)) return;
        int прошло = who.tickCount - this.с;
        if (прошло > 1800) { this.неВышло(who, мир, "90 с не дошли"); return; }
        ЗвериДрузья д = ЗвериДрузья.память(мир.getServer());
        this.ведёт.removeIf(м -> !м.isAlive() || м.isRemoved() || м.level() != мир || this.бросил.contains(м.getUUID()));
        if (this.ведёт.isEmpty() && this.фаза < 2) { закончить("вести некого"); return; }
        Vec3 дом = Ручные.центрДома(who);
        if (дом == null) { закончить("дома нет"); return; }
        boolean сек = прошло % 20 == 0;

        if (this.фаза == 0) {
            // к двери (снаружи) или к дому; звери — за Борей вплотную
            for (Mob м : this.ведёт) ЦельЗверя.у(м).поверх(ЦельЗверя.Задание.рядом(who, 2.0, 1.25), 60);
            if (сек && this.отстали(who, мир, д)) return;
            BlockPos куда = this.снаружи != null ? this.снаружи : BlockPos.containing(дом);
            boolean боряДома = ЗоныИгрока.вДоме(who, who.blockPosition(), 0);
            if (this.снаружи != null && боряДома) куда = BlockPos.containing(дом);
            if (Vec3.atBottomCenterOf(куда).distanceTo(who.position()) > 1.6) {
                this.посылка.к(who, куда, Vec3.atBottomCenterOf(куда), 1.0);
                return;
            }
            who.stop();
            this.фаза = 1;
            this.фазаС = who.tickCount;
            if (this.дверь != null && !this.открыта(мир)) { this.дверь(who, мир, true); this.открывал = true; }
            McFriend.LOGGER.info("Боря: звери — у {}, завожу{}", this.дверь == null ? "дома" : "двери", this.открывал ? " (открыл дверь)" : "");
            return;
        }
        if (this.фаза == 1) {
            // звери заходят: маленькие — в дом, крупные — к загону/дому
            boolean все = true;
            for (Mob м : this.ведёт) {
                Vec3 к = this.куда(who, м);
                boolean готов = Ручные.крупный(м) ? м.position().distanceTo(к) <= 6.0 : Ручные.вДоме(who, м);
                if (!готов) {
                    все = false;
                    // снаружи — сначала к двери с улицы: к точке на полу дома из-за дома (её грибной дом, лиса за задней
                    // стеной 30,65,320) путь не находился — обход длиннее поиска, зверь стоял у стены все 30 с. Не ближе
                    // к двери 5 с — перенести к двери
                    Vec3 цель = к;
                    if (!Ручные.крупный(м) && this.снаружи != null && !Ручные.вДоме(who, м)) {
                        Vec3 сн = Vec3.atBottomCenterOf(this.снаружи);
                        double дс = м.position().distanceTo(сн);
                        if (дс > 2.0) {
                            цель = сн;
                            double[] было = this.кДвери.computeIfAbsent(м.getUUID(), u -> new double[]{дс, 0});
                            if (дс < было[0] - 0.5) { было[0] = дс; было[1] = 0; }
                            else if (сек && ++было[1] >= 5) {
                                this.кДвери.remove(м.getUUID());
                                м.getNavigation().stop();
                                м.snapTo(сн.x, сн.y, сн.z, м.getYRot(), м.getXRot());
                                McFriend.LOGGER.info("Боря: звери — {} не нашёл дороги к двери ({} бл), перенёс к двери ({})", д.имя(м.getUUID()), String.format(java.util.Locale.ROOT, "%.1f", дс), кратко(this.снаружи));
                            }
                        } else this.кДвери.remove(м.getUUID());
                    }
                    ЦельЗверя.у(м).поверх(ЦельЗверя.Задание.к(цель, 0.8, true), 60);
                    // застрял в проёме (на створке, в углу у двери) дольше 5 с — подтолкнуть внутрь, на пол дома
                    if (!Ручные.крупный(м) && this.дверь != null && к != null && м.position().distanceTo(Vec3.atBottomCenterOf(this.дверь)) < 2.5) {
                        int т = this.вПроёме.merge(м.getUUID(), 1, Integer::sum);
                        if (т >= 100) {
                            this.вПроёме.remove(м.getUUID());
                            м.getNavigation().stop();
                            м.snapTo(к.x, к.y, к.z, м.getYRot(), м.getXRot());
                            Порт26.swing(who, InteractionHand.MAIN_HAND);
                            McFriend.LOGGER.info("Боря: звери — {} застрял в двери, подтолкнул внутрь ({})", д.имя(м.getUUID()), кратко(BlockPos.containing(к)));
                        }
                    } else this.вПроёме.remove(м.getUUID());
                } else ЦельЗверя.у(м).поверх(ЦельЗверя.Задание.гулять(к, Ручные.крупный(м) ? 3.0 : 1.5), 100);  // зашёл — пусть там и остаётся, не выходит к Боре
            }
            if (this.дверь != null) Gaze.at(who, Vec3.atCenterOf(this.дверь));
            if (сек && this.отстали(who, мир, д)) return;
            if (!все && who.tickCount - this.фазаС < 600) return;
            this.фаза = 2;
            this.фазаС = who.tickCount;
            return;
        }
        if (this.фаза == 2) {
            // заходит сам и закрывает за собой; звери пока гуляют там, куда дошли
            for (Mob м : this.ведёт) {
                Vec3 к = this.куда(who, м);
                ЦельЗверя.у(м).поверх(ЦельЗверя.Задание.гулять(к, Ручные.крупный(м) ? 3.0 : 1.5), 100);
            }
            BlockPos куда = this.внутри != null ? this.внутри : BlockPos.containing(дом);
            if (Vec3.atBottomCenterOf(куда).distanceTo(who.position()) > 1.2 && who.tickCount - this.фазаС < 300) {
                this.посылка.к(who, куда, Vec3.atBottomCenterOf(куда), 0.5);
                return;
            }
            who.stop();
            // закрыть и ту дверь, что была открыта до проводов (утром осталась открытой), и вторую створку рядом:
            // в её грибном доме дверь стояла открытой всю ночь — зашёл крипер и взорвал ежа в доме
            if (this.дверь != null) выпихнуть(who, мир, this.дверь);
            if (this.дверь != null && this.открыта(мир)) { this.дверь(who, мир, false); this.открывал = true; }
            if (this.закрытьСоседние(who, мир)) this.открывал = true;
            Ручные р = Ручные.память(мир.getServer());
            Map<UUID, Ручные.Ручной> мои = р.мои(ЗвериДрузья.ключ(who));
            List<String> дома = new ArrayList<>(), нет = new ArrayList<>();
            for (Mob м : this.ведёт) {
                Ручные.Ручной ч = мои.get(м.getUUID());
                boolean готов = Ручные.крупный(м) ? м.position().distanceTo(this.куда(who, м)) <= 8.0 : Ручные.вДоме(who, м);
                if (ч != null && готов) { ч.дома = true; дома.add(д.имя(м.getUUID())); } else { нет.add(д.имя(м.getUUID())); ЦельЗверя.у(м).снятьПоверх(); }
            }
            р.setDirty();
            if (this.почему.equals("кнопка")) {
                КНОПКА.remove(ЗвериДрузья.ключ(who));
                if (!дома.isEmpty()) Ручные.ПО_КНОПКЕ.put(ЗвериДрузья.ключ(who), мир.getOverworldClockTime() / 24000L);  // до утра
            }
            if (нет.isEmpty()) {
                ЗвериДрузья.сказать(who, "cute_tame_home_done", this, Map.of("кличка", String.join(", ", дома)));
                ПРОВОДИЛ++;
                Ручные.ПОСЛЕДНЕЕ = "все дома: " + String.join(", ", дома);
                закончить("все дома: " + String.join(", ", дома) + (this.открывал ? ", дверь закрыл" : ""));
            } else {
                this.неВышло(who, мир, "не зашли: " + String.join(", ", нет));
            }
        }
    }

    /** Куда вести зверя: маленького — в дом; крупного — в загон, а без загона — снаружи сбоку от двери,
     *  чтобы не стоял в проходе и не загораживал дверь остальным. */
    private Vec3 куда(BoryaEntity who, Mob м) {
        Vec3 к = Ручные.домДля(who, м);
        if (!Ручные.крупный(м) || к == null || this.дверь == null || this.снаружи == null || !ЗоныИгрока.фермы(who).isEmpty()) return к;
        if (this.сбоку != null) return this.сбоку;
        int dx = Integer.signum(this.снаружи.getX() - this.дверь.getX()), dz = Integer.signum(this.снаружи.getZ() - this.дверь.getZ());
        Level мир = who.level();
        for (int шаг = 3; шаг <= 5 && this.сбоку == null; шаг++) {
            for (int знак : new int[]{1, -1}) {
                BlockPos т = this.снаружи.offset(-dz * шаг * знак, 0, dx * шаг * знак);
                for (int dy = 1; dy >= -2; dy--) {
                    BlockPos з = т.above(dy);
                    if (мир.getBlockState(з.below()).isFaceSturdy(мир, з.below(), net.minecraft.core.Direction.UP)
                        && мир.getBlockState(з).getCollisionShape(мир, з).isEmpty() && мир.getBlockState(з.above()).getCollisionShape(мир, з.above()).isEmpty()) {
                        this.сбоку = Vec3.atBottomCenterOf(з);
                        break;
                    }
                }
                if (this.сбоку != null) break;
            }
        }
        if (this.сбоку == null) this.сбоку = Vec3.atBottomCenterOf(this.снаружи.offset(dx * 3, 0, dz * 3));  // отойти от двери наружу
        return this.сбоку;
    }

    /** Отставшие (дальше 16 бл): подождать до 10 с, потом подтянуть к себе; не вышло дважды — бросить с честной репликой. */
    private boolean отстали(BoryaEntity who, ServerLevel мир, ЗвериДрузья д) {
        Mob далеко = null;
        for (Mob м : this.ведёт) if (м.distanceTo(who) > 16.0) { далеко = м; break; }
        if (далеко == null) { this.ждалС = -1; return false; }
        if (this.ждалС < 0) {
            this.ждалС = who.tickCount;
            who.stop();
            McFriend.LOGGER.info("Боря: звери — {} отстал, жду", д.имя(далеко.getUUID()));
        }
        Gaze.at(who, далеко.getEyePosition());
        if (who.tickCount - this.ждалС < 200) return true;
        int раз = this.подтягивал.merge(далеко.getUUID(), 1, Integer::sum);
        if (раз <= 2 && Ручные.подтянуть(who, далеко)) {
            this.ждалС = -1;
            return true;
        }
        if (раз <= 2 && this.посылка.к(who, далеко.blockPosition(), далеко.position(), 2.0)) {
            this.ждалС = who.tickCount;
            return true;
        }
        this.бросил.add(далеко.getUUID());
        ЗвериДрузья.сказать(who, "cute_tame_lost", this, Map.of("кличка", д.имя(далеко.getUUID())));
        McFriend.LOGGER.info("Боря: звери — {} не дойти, иду без него", д.имя(далеко.getUUID()));
        this.ждалС = -1;
        return false;
    }

    private void неВышло(BoryaEntity who, ServerLevel мир, String п) {
        if (this.открывал && this.дверь != null && this.открыта(мир)) this.дверь(who, мир, false);
        for (Mob м : this.ведёт) { ЦельЗверя ц = ЦельЗверя.есть(м); if (ц != null) ц.снятьПоверх(); }
        НЕ_ВЫШЛО++;
        this.откатДо = мир.getGameTime() + 2400L;
        ЗвериДрузья.сказать(who, "cute_tame_home_fail", this, Map.of("кличка", ""));
        закончить("не вышло — " + п);
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир && this.открывал && this.дверь != null && this.открыта(мир)) this.дверь(who, мир, false);
        for (Mob м : this.ведёт) { ЦельЗверя ц = ЦельЗверя.есть(м); if (ц != null) ц.снятьПоверх(); }
        if (this.посылка.идёт(who)) who.stop();
        who.hurry(false);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    static String кратко(BlockPos п) {
        return п == null ? "-" : String.format(Locale.ROOT, "%d,%d,%d", п.getX(), п.getY(), п.getZ());
    }
}
