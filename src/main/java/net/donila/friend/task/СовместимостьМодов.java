package net.donila.friend.task;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Совместимость с модами сервера (13.12, сервер на 26.3: Delight-моды, Biomes O' Plenty, Alex's Caves/Mobs, Naturalist,
 * Storage Delight, Waystones, Ender Nexus…). Без зависимостей: только теги (c:, minecraft:, свои mcfriend:) и имена
 * пространств модов; мод не стоит — его строки просто ни с чем не совпадут. Что покрыто тегами — см. README порта.
 *
 * <ul>
 * <li>Хранилища склада: сундуки и бочки, плюс блоки с тегами c:chests / c:barrels и шкафы, ящики, комоды
 *     Storage Delight (у них нет тегов, только пространство storagedelight).</li>
 * <li>Моды еды: пространства, чьи несъедобные вещи (мука, соль, соки) — «еда» на складе; плюс теги c:foods, c:drinks.</li>
 * <li>Злые по виду: моб из категории MONSTER или с тегом mcfriend:hostile (звери модов, которые нападают сами, но
 *     не помечены как Enemy — список в data/mcfriend/tags/entity_type/hostile.json, записи необязательные).</li>
 * <li>Руда: тег c:ores (руды Alex's Caves там есть), кроме mcfriend:not_ore (урановая руда — радиоактивная).</li>
 * <li>Сырое мясо и рыба: теги c:foods/raw_meat, c:foods/raw_fish.</li>
 * </ul>
 */
public final class СовместимостьМодов {
    private СовместимостьМодов() {}

    /** моды еды: несъедобное из них — ингредиенты на кухню (склад «еда»), посуда — «инструменты» */
    public static final Set<String> МОДЫ_ЕДЫ = Set.of("croptopia", "farmersdelight", "bakery", "farm_and_charm", "vinery",
        "rusticdelight", "moredelight", "cratedelight", "delightlib");
    /** моды, чьи блоки с хранилищем — мебель для вещей (шкафы, ящики, комоды); склад считает их сундуками */
    static final Set<String> МОДЫ_ХРАНИЛИЩ = Set.of("storagedelight");

    private static final Map<String, TagKey<Item>> ВЕЩИ = new ConcurrentHashMap<>();
    private static final Map<String, TagKey<Block>> БЛОКИ = new ConcurrentHashMap<>();
    private static final Map<String, TagKey<EntityType<?>>> ВИДЫ = new ConcurrentHashMap<>();

    static TagKey<Item> тегВещи(String id) {
        return ВЕЩИ.computeIfAbsent(id, к -> TagKey.create(Registries.ITEM, Identifier.parse(к)));
    }

    static TagKey<Block> тегБлока(String id) {
        return БЛОКИ.computeIfAbsent(id, к -> TagKey.create(Registries.BLOCK, Identifier.parse(к)));
    }

    static TagKey<EntityType<?>> тегВида(String id) {
        return ВИДЫ.computeIfAbsent(id, к -> TagKey.create(Registries.ENTITY_TYPE, Identifier.parse(к)));
    }

    public static boolean естьМод(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    public static boolean модЕды(String пространство) {
        return МОДЫ_ЕДЫ.contains(пространство);
    }

    // ---------- хранилища ----------

    /** блок, в который склад кладёт вещи: сундук, бочка, c:chests / c:barrels, мебель Storage Delight */
    public static boolean хранилище(BlockState s) {
        Block б = s.getBlock();
        if (б instanceof ChestBlock || б instanceof BarrelBlock) return true;
        if (!(б instanceof EntityBlock)) return false;
        if (s.is(тегБлока("c:chests")) || s.is(тегБлока("c:barrels"))) return true;
        return МОДЫ_ХРАНИЛИЩ.contains(BuiltInRegistries.BLOCK.getKey(б).getNamespace());
    }

    // ---------- злые ----------

    /** злой по виду (без Enemy): категория MONSTER или тег mcfriend:hostile; нейтральный — только пока злится */
    public static boolean злойПоВиду(Mob м) {
        // категория MONSTER — только у мобов модов: ванильные злые и так Enemy, а без Enemy в MONSTER у ванили
        // лошадь-зомби, верблюд-кадавр, наутилус-зомби, серный куб — сами не нападают, Боря их бил. Приручённых не трогаем.
        if (м instanceof net.minecraft.world.entity.OwnableEntity о && о.getOwnerReference() != null) return false;
        if (м instanceof net.minecraft.world.entity.animal.equine.AbstractHorse л && л.isTamed()) return false;
        boolean мод = !"minecraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(м.getType()).getNamespace());
        boolean вид = мод && м.getType().getCategory() == MobCategory.MONSTER || м.getType().builtInRegistryHolder().is(тегВида("mcfriend:hostile"));
        if (!вид) return false;
        return !(м instanceof NeutralMob н) || н.isAngry();
    }

    // ---------- руда ----------

    /** руда мода: тег c:ores, кроме mcfriend:not_ore */
    public static boolean руда(BlockState s) {
        return s.is(тегБлока("c:ores")) && !s.is(тегБлока("mcfriend:not_ore"));
    }

    // ---------- еда ----------

    public static boolean сырое(ItemStack s) {
        return !s.isEmpty() && (s.is(тегВещи("c:foods/raw_meat")) || s.is(тегВещи("c:foods/raw_fish")));
    }

    /** всё съедобное и питьё модов по тегам c:foods / c:drinks (у питья бывает без компонента FOOD) */
    public static boolean едаПоТегу(ItemStack s) {
        return !s.isEmpty() && (s.is(тегВещи("c:foods")) || s.is(тегВещи("c:drinks")));
    }

    static {
        McFriend.LOGGER.info("Боря: совместимость модов — еда {}, хранилища {}", МОДЫ_ЕДЫ, МОДЫ_ХРАНИЛИЩ);
    }
}
