package net.donila.friend.task;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.skills.FightProgress;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.util.RandomSource;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Новые узлы ветки «Бой» (11.12):
 *  - «Второе дыхание»: Боря победил монстра — лечится на 3 (1,5 сердца);
 *  - «Стойкость»: сопротивление отбрасыванию 0,6 (атрибут, ставится раз в секунду из тика Бори);
 *  - «Трофеи»: с монстра, которого победил Боря, в половине случаев падает лишнее по виду монстра;
 *  - «Боевой клич»: Боря ударил монстра — хозяину в 16 бл «Сила I» на 10 с, не чаще раза в минуту.
 * Навыки — хозяина этого Бори (как Находки). События подключаются при первом тике Бори.
 */
public final class БойУзлы {
    static final float ЛЕЧИТЬ = 3.0f;
    static final double СТОЙКОСТЬ = 0.6;
    static final float ТРОФЕЙ_ШАНС = 0.5f;
    static final int КЛИЧ_ТИКОВ = 200;
    static final long КЛИЧ_ПАУЗА = 1200L;
    private static final Identifier СТОЙКО = McFriend.id("stoikost");
    private static final Map<BoryaEntity, Long> КЛИЧ_БЫЛ = new WeakHashMap<>();
    private static boolean подключено;

    private БойУзлы() {}

    public static boolean взят(BoryaEntity who, String id) {
        UUID х = Хозяева.хозяин(who);
        boolean[] да = {false};
        if (х != null) Хозяева.дляНавыков(х, () -> да[0] = FightProgress.взят(id));
        else да[0] = FightProgress.взят(id);
        return да[0];
    }

    /** Из тика Бори (сервер), раз в секунду. */
    public static void тик(BoryaEntity б) {
        if (!подключено) подключить();
        AttributeInstance отброс = б.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (отброс == null) return;
        boolean надо = взят(б, "стойкость");
        if (надо == отброс.hasModifier(СТОЙКО)) return;
        if (надо) отброс.addTransientModifier(new AttributeModifier(СТОЙКО, СТОЙКОСТЬ, AttributeModifier.Operation.ADD_VALUE));
        else отброс.removeModifier(СТОЙКО);
    }

    private static synchronized void подключить() {
        if (подключено) return;
        подключено = true;
        ServerLivingEntityEvents.AFTER_DEATH.register(БойУзлы::умер);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((кто, откуда, база, урон, блок) -> БойУзлы.ударил(кто, откуда));
    }

    private static BoryaEntity боря(DamageSource откуда) {
        Entity кто = откуда.getEntity();
        return кто instanceof BoryaEntity б && б.isAlive() ? б : null;
    }

    private static void умер(LivingEntity кто, DamageSource откуда) {
        if (!(кто instanceof Monster) || !(кто.level() instanceof ServerLevel мир)) return;
        BoryaEntity б = боря(откуда);
        if (б == null) return;
        БойУзлы.ударил(кто, откуда); // убил с одного удара — AFTER_DAMAGE не приходит, клич тоже считается
        if (взят(б, "дыхание") && б.getHealth() < б.getMaxHealth()) {
            б.heal(ЛЕЧИТЬ);
            мир.sendParticles(ParticleTypes.HEART, б.getX(), б.getY() + 1.2, б.getZ(), 3, 0.3, 0.3, 0.3, 0.0);
            McFriend.LOGGER.info("Боря: бой — второе дыхание, +{} здоровья", ЛЕЧИТЬ);
        }
        if (взят(б, "трофеи")) {
            RandomSource r = мир.getRandom();
            if (r.nextFloat() < ТРОФЕЙ_ШАНС) {
                ItemStack что = трофей(кто, r);
                if (!что.isEmpty()) {
                    ItemEntity вещь = new ItemEntity(мир, кто.getX(), кто.getY() + 0.5, кто.getZ(), что);
                    вещь.setDefaultPickUpDelay();
                    мир.addFreshEntity(вещь);
                    McFriend.LOGGER.info("Боря: бой — трофей {} x{}", BuiltInRegistries.ITEM.getKey(что.getItem()).getPath(), что.getCount());
                }
            }
        }
    }

    static ItemStack трофей(LivingEntity кто, RandomSource r) {
        int n = 1 + r.nextInt(2);
        if (кто instanceof Zombie) return new ItemStack(вещь("rotten_flesh"), n);
        if (кто instanceof AbstractSkeleton) return r.nextBoolean() ? new ItemStack(вещь("bone"), n) : new ItemStack(вещь("arrow"), 2 + r.nextInt(3));
        if (кто instanceof Spider) return new ItemStack(вещь("string"), n);
        if (кто instanceof Creeper) return new ItemStack(вещь("gunpowder"), n);
        if (кто instanceof Enderman) return new ItemStack(вещь("ender_pearl"), 1);
        return ItemStack.EMPTY;
    }

    private static void ударил(LivingEntity кто, DamageSource откуда) {
        if (!(кто instanceof Monster) || !(кто.level() instanceof ServerLevel мир)) return;
        BoryaEntity б = боря(откуда);
        if (б == null || !взят(б, "клич")) return;
        long сейчас = мир.getGameTime();
        Long было = КЛИЧ_БЫЛ.get(б);
        if (было != null && сейчас - было < КЛИЧ_ПАУЗА) return;
        Player ты = Встречает.хозяин(б);
        if (ты == null || ты.level() != мир || ты.distanceTo(б) > 16.0f) return;
        КЛИЧ_БЫЛ.put(б, сейчас);
        ты.addEffect(new MobEffectInstance(MobEffects.STRENGTH, КЛИЧ_ТИКОВ, 0));
        мир.sendParticles(ParticleTypes.ANGRY_VILLAGER, б.getX(), б.getY() + 1.6, б.getZ(), 8, 0.4, 0.3, 0.4, 0.0);
        McFriend.LOGGER.info("Боря: бой — боевой клич, тебе сила на {} с", КЛИЧ_ТИКОВ / 20);
    }

    static Item вещь(String id) {
        return (Item) BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id));
    }
}
