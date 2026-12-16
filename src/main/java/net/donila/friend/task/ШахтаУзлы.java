package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.skills.MineProgress;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.DamageTypeTags;

/**
 * Новые узлы ветки «Шахта» (11.12):
 *  - «Факелы»: под землёй (небо не видно, ниже уровня моря) в темноте (свет от блоков ≤ 1) ставит факел из мешка под себя;
 *  - «Огнеупорный»: огонь и лава Борю не жгут (урон с тегом is_fire отменяется, огонь гаснет);
 *  - «Талисман»: ты ломаешь руду, а твой Боря в 8 бл — 1 раз из 5 выпадает ещё одна штука добычи.
 * Навыки — хозяина этого Бори. События подключаются при первом тике Бори.
 */
public final class ШахтаУзлы {
    static final int ТЕМНО = 1;
    static final double ТАЛИСМАН_БЛИЖЕ = 16.0;
    static final float ТАЛИСМАН_ШАНС = 0.2f;
    /** для тестов: талисман срабатывает всегда */
    public static volatile boolean ТОЧНО;
    private static boolean подключено;

    private ШахтаУзлы() {}

    public static boolean взят(BoryaEntity who, String id) {
        UUID х = Хозяева.хозяин(who);
        boolean[] да = {false};
        if (х != null) Хозяева.дляНавыков(х, () -> да[0] = MineProgress.взят(id));
        else да[0] = MineProgress.взят(id);
        return да[0];
    }

    /** Из тика Бори (сервер), раз в секунду. */
    public static void тик(BoryaEntity б) {
        if (!подключено) подключить();
        if (б.tickCount % 40 == 11) факел(б);
    }

    static boolean факел(BoryaEntity б) {
        if (!(б.level() instanceof ServerLevel мир) || !б.onGround() || б.isInWater()) return false;
        // 12.12: пока добывает руду (строит столб к потолку, лестницу) — факел под ноги не ставим: он занимает клетку столба,
        // и дальше Боря ни строить, ни пройти не может (тест diamonds, сцена «потолок»).
        if (б.tasks().current() instanceof Добывает || КАлмазам.достаёт(б)) return false;
        BlockPos где = б.blockPosition();
        if (где.getY() >= мир.getSeaLevel() - 2 || мир.canSeeSky(где)) return false;
        if (мир.getBrightness(LightLayer.BLOCK, где) > ТЕМНО || !мир.getBlockState(где).isAir()) return false;
        BlockState факел = Blocks.TORCH.defaultBlockState();
        if (!факел.canSurvive(мир, где)) return false;
        if (!взят(б, "факелы")) return false;
        Container мешок = б.bag();
        int слот = -1;
        for (int i = 0; i < мешок.getContainerSize(); i++) if (мешок.getItem(i).is(Items.TORCH)) { слот = i; break; }
        if (слот < 0) return false;
        ItemStack s = мешок.getItem(слот);
        s.shrink(1);
        мешок.setItem(слот, s.isEmpty() ? ItemStack.EMPTY : s);
        мешок.setChanged();
        мир.setBlock(где, факел, 3);
        мир.playSound(null, где, факел.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0f, 1.0f);
        McFriend.LOGGER.info("Боря: шахта — поставил факел в {}", где.toShortString());
        сказатьПроФакел(б, мир.getGameTime());
        return true;
    }

    /** Отметка 3 (12.12): «нет фразы на факелы». Первый факел за 5 минут — всегда, дальше не чаще раза в минуту и через раз. — сессия алмазов */
    static final Identifier ФАКЕЛ = McFriend.id("mine_torch");
    static final long ФАКЕЛ_СНОВА = 6000L;
    static final long ФАКЕЛ_НЕ_ЧАЩЕ = 1200L;
    private static final java.util.Map<BoryaEntity, Long> ФАКЕЛ_ГОВОРИЛ = new java.util.WeakHashMap<>();

    static void сказатьПроФакел(BoryaEntity б, long сейчас) {
        Long было = ФАКЕЛ_ГОВОРИЛ.get(б);
        boolean первый = было == null || сейчас - было >= ФАКЕЛ_СНОВА;
        if (!первый && (сейчас - было < ФАКЕЛ_НЕ_ЧАЩЕ || б.getRandom().nextInt(2) != 0)) return;
        ФАКЕЛ_ГОВОРИЛ.put(б, сейчас);
        СвоиРеплики.сказать(б, ФАКЕЛ, Встречает.хозяин(б));
    }

    private static synchronized void подключить() {
        if (подключено) return;
        подключено = true;
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(ШахтаУзлы::можноЖечь);
        PlayerBlockBreakEvents.AFTER.register(ШахтаУзлы::сломал);
    }

    private static boolean можноЖечь(LivingEntity кто, DamageSource откуда, float сколько) {
        if (!(кто instanceof BoryaEntity б) || !откуда.is(DamageTypeTags.IS_FIRE) || !взят(б, "огнеупор")) return true;
        б.clearFire();
        return false;
    }

    private static void сломал(Level мир, Player ты, BlockPos где, BlockState что, BlockEntity ящик) {
        // руды модов без «_ore» в имени — по тегу c:ores (Alex's Caves и др.)
        if (!(мир instanceof ServerLevel с) || !BuiltInRegistries.BLOCK.getKey(что.getBlock()).getPath().endsWith("_ore") && !СовместимостьМодов.руда(что)) return;
        var рядом = с.getEntitiesOfClass(BoryaEntity.class, ты.getBoundingBox().inflate(ТАЛИСМАН_БЛИЖЕ),
            б -> б.isAlive() && (Хозяева.хозяин(б) == null || ты.getUUID().equals(Хозяева.хозяин(б))) && взят(б, "талисман"));
        if (рядом.isEmpty()) return;
        if (!ТОЧНО && с.getRandom().nextFloat() >= ТАЛИСМАН_ШАНС) return;
        var выпало = Block.getDrops(что, с, где, ящик);
        if (выпало.isEmpty()) return;
        ItemStack ещё = выпало.get(0).copy();
        ещё.setCount(1);
        Block.popResource(с, где, ещё);
        // заметно: зелёные искры над рудой и звонкий звук, иначе лишняя руда теряется среди обычной
        с.sendParticles(ParticleTypes.HAPPY_VILLAGER, где.getX() + 0.5, где.getY() + 0.6, где.getZ() + 0.5, 14, 0.4, 0.4, 0.4, 0.0);
        с.playSound(null, где, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.6f);
        McFriend.LOGGER.info("Боря: шахта — талисман, ещё {} с руды", BuiltInRegistries.ITEM.getKey(ещё.getItem()).getPath());
    }
}
