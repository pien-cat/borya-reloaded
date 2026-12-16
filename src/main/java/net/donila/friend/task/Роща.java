/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.Container
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.BlockItem
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.level.block.ChestBlock
 *  net.minecraft.core.BlockPos
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.core.Vec3i
 *  net.minecraft.world.level.block.LeavesBlock
 *  net.minecraft.world.phys.Vec3
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.ListTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.block.state.properties.ChestType
 *  net.minecraft.world.level.block.state.properties.Property
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.tags.BlockTags
 *  net.minecraft.tags.ItemTags
 *  net.minecraft.util.Mth
 *  net.minecraft.world.level.LevelReader
 *  net.minecraft.world.level.gameevent.GameEvent
 *  net.minecraft.world.level.gameevent.GameEvent$Context
 *  net.minecraft.util.RandomSource
 *  net.minecraft.core.Holder
 *  net.minecraft.core.registries.BuiltInRegistries
 */
package net.donila.friend.task;

import net.donila.friend.port.Порт26;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.entity.Хозяева;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.НовыеВетки;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Wood;
import net.donila.friend.task.ЗапасБлоков;
import net.donila.friend.wood.Trees;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Роща Бори (класс из беты, декомпилят CFR + правки 10.12):
 *  - «Роща побольше» (garden.роща): 5×5 → 7×7 клеток; старая роща пристраивается на месте ({@link #расширить});
 *  - просторная посадка: между деревьями пустая клетка, у широких — две ({@link #просторно}).
 * Размер рощи хранится длиной массива высот в NBT (400 — 5×5, 784 — 7×7).
 */
public final class Роща {
    static final int КЛЕТОК = 5;
    /** «Роща побольше» (garden.роща): 7×7 клеток. */
    static final int БОЛЬШЕ_КЛЕТОК = 7;
    static final int КЛЕТКА = 4;
    static final int СТОРОНА = 20;
    static final double ОТ_ДОМА = 32.0;
    static final double ДО_ДОМА = 64.0;
    public static final double У_ДОМА = 64.0;
    static final int ИДТИ_С = 10;
    static final long СОБРАТЬ_ПОСЛЕ = 1200L;
    static final long ПРОПАДУТ = 6000L;
    static final double ЗА_САЖЕНЦАМИ_ДО = 64.0;
    static final int СРУБЛЕННЫХ = 12;
    static final long ИСКАТЬ_СНОВА = 1200L;
    static final int ПЛОХИХ = 24;
    static final int КАНДИДАТОВ = 400;
    static final int СТАК = 64;
    static final double ТЕБЕ_СЛЫШНО = 16.0;
    static final int СУНДУКИ_ДО = 24;
    static final long ВТОРОЙ_НЕ_ПОЗЖЕ = 4800L;
    static final long ДЕРЖИТ = 60L;
    public static boolean наСтенде = Boolean.getBoolean("mcfriend.grove.stand");
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private BlockPos угол;
    private int[] верх;
    private boolean сажал;
    private boolean досадить;
    private final List<Срубленное> срубленные = new ArrayList<Срубленное>();
    private long держитДо = -4611686018427387904L;
    private long искалВ = -4611686018427387904L;
    private Object ответилНа;
    private int клеток = КЛЕТОК;
    private long расширялВ = -4611686018427387904L;

    public static boolean выключена() {
        return СТЕНД && !наСтенде;
    }

    public boolean есть() {
        return this.угол != null && this.сажал;
    }

    boolean досадить() {
        return this.досадить;
    }

    void досадить(boolean да) {
        this.досадить = да;
    }

    public Set<String> метки() {
        return Set.of(this.есть() ? "роща есть" : "рощи нет");
    }

    public boolean вРоще(BlockPos p) {
        return this.угол != null && p.getX() >= this.угол.getX() && p.getX() < this.угол.getX() + this.стор() && p.getZ() >= this.угол.getZ() && p.getZ() < this.угол.getZ() + this.стор();
    }

    public boolean своё(Trees.Дерево д) {
        return д != null && !Роща.выключена() && this.вРоще(д.низ());
    }

    public boolean гигант(Trees.Дерево д) {
        return д != null && д.гигант() && !this.своё(д);
    }

    public static boolean уДома(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        return дом != null && ЗапасБлоков.отКраяДома(дом, who.getX(), who.getZ()) <= 64.0;
    }

    public void срубил(ServerLevel мир, Trees.Дерево д) {
        if (д == null || Роща.выключена()) {
            return;
        }
        long сейчас = мир.getGameTime();
        this.срубленные.removeIf(с -> с.низ().equals((Object)д.низ()) || сейчас - с.когда() >= 6000L || с.когда() > сейчас);
        this.срубленные.add(new Срубленное(д.низ().immutable(), д.рамка(), сейчас, this.вРоще(д.низ()), 0));
        while (this.срубленные.size() > 12) {
            this.срубленные.remove(0);
        }
        McFriend.LOGGER.info("Боря: роща — срубил дерево {}{}, через минуту за саженцами", (Object)д.низ().toShortString(), (Object)(this.вРоще(д.низ()) ? " (в роще)" : ""));
    }

    List<Срубленное> заход(ServerLevel мир, BoryaEntity who) {
        boolean второй;
        long сейчас = мир.getGameTime();
        this.срубленные.removeIf(с -> сейчас - с.когда() >= 6000L || с.когда() > сейчас);
        long последняя = Long.MIN_VALUE;
        long раннийВторой = Long.MAX_VALUE;
        for (Срубленное с2 : this.срубленные) {
            последняя = Math.max(последняя, с2.когда());
            if (с2.заходов() <= 0) continue;
            раннийВторой = Math.min(раннийВторой, с2.когда());
        }
        boolean первый = последняя != Long.MIN_VALUE && сейчас - последняя >= 1200L;
        boolean bl = второй = раннийВторой != Long.MAX_VALUE && (сейчас - раннийВторой >= 4800L || !this.листваВисит(мир));
        if (второй) {
            this.срубленные.removeIf(с -> с.заходов() > 0 && мир.isLoaded(с.низ()) && !Роща.саженцыЛежат(мир, с));
        }
        ArrayList<Срубленное> куда = new ArrayList<Срубленное>();
        for (Срубленное с3 : this.срубленные) {
            if (!(с3.заходов() == 0 ? первый : второй) || !мир.isLoaded(с3.низ()) || Math.sqrt(who.distanceToSqr(Vec3.atBottomCenterOf((Vec3i)с3.низ()))) > 64.0) continue;
            куда.add(с3);
        }
        if (куда.stream().noneMatch(с -> Роща.саженцыЛежат(мир, с))) {
            return List.of();
        }
        куда.sort(Comparator.comparingDouble(с -> who.distanceToSqr(Vec3.atBottomCenterOf((Vec3i)с.низ()))));
        return куда;
    }

    private boolean листваВисит(ServerLevel мир) {
        for (Срубленное с : this.срубленные) {
            if (с.заходов() == 0 || !мир.isLoaded(с.низ())) continue;
            AABB р = с.рамка();
            for (BlockPos p : BlockPos.betweenClosed((int)Mth.floor((double)р.minX), (int)Mth.floor((double)р.minY), (int)Mth.floor((double)р.minZ), (int)(Mth.ceil((double)р.maxX) - 1), (int)(Mth.ceil((double)р.maxY) - 1), (int)(Mth.ceil((double)р.maxZ) - 1))) {
                BlockState s = мир.getBlockState(p);
                if (!(s.getBlock() instanceof LeavesBlock) || ((Boolean)s.getValue((Property)LeavesBlock.PERSISTENT)).booleanValue() || (Integer)s.getValue((Property)LeavesBlock.DISTANCE) < 7) continue;
                return true;
            }
        }
        return false;
    }

    static List<ItemEntity> лежит(ServerLevel мир, Срубленное с) {
        return мир.getEntitiesOfClass(ItemEntity.class, с.рамка(), e -> e.isAlive() && Wood.упавшееСДерева(e.getItem()) && !(e.getOwner() instanceof Player) && Роща.наЗемле(мир, e, с));
    }

    private static boolean наЗемле(ServerLevel мир, ItemEntity e, Срубленное с) {
        if (e.getY() > (double)с.низ().getY() + 1.5) {
            return false;
        }
        BlockPos под = BlockPos.containing((double)e.getX(), (double)(e.getY() - 0.2), (double)e.getZ());
        return !мир.getBlockState(под).is(BlockTags.LEAVES);
    }

    static boolean саженцыЛежат(ServerLevel мир, Срубленное с) {
        return Роща.лежит(мир, с).stream().anyMatch(e -> e.getItem().is(ItemTags.SAPLINGS));
    }

    void собрал(List<Срубленное> какие) {
        for (Срубленное с : какие) {
            int i = this.срубленные.indexOf(с);
            if (i < 0) continue;
            if (с.заходов() == 0) {
                this.срубленные.set(i, new Срубленное(с.низ(), с.рамка(), с.когда(), с.вРоще(), 1));
                continue;
            }
            this.срубленные.remove(i);
        }
    }

    public boolean держит(long сейчас) {
        return сейчас < this.держитДо;
    }

    void держать(long сейчас) {
        this.держитДо = сейчас + 60L;
    }

    void отпустить() {
        this.держитДо = -4611686018427387904L;
    }

    boolean пораСажать(ServerLevel мир, BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !Роща.можноИдти(мир, who)) {
            return false;
        }
        int есть = Роща.вСундуках(мир, дом) + Роща.вМешке(who);
        if (!(есть >= 10 || this.досадить && есть > 0)) {
            return false;
        }
        return this.место(мир, who) && !Роща.льёт(мир, this.середина()) && this.надо(мир) > 0;
    }

    boolean досадитьЕщё(ServerLevel мир) {
        return this.досадить && this.угол != null && this.надо(мир) > 0;
    }

    boolean рядом(BoryaEntity who) {
        if (who.запасБлоков().уСвоегоДома(who)) {
            return true;
        }
        BlockPos ц = this.угол == null ? null : this.середина();
        return ц != null && Math.hypot(who.getX() - ((double)ц.getX() + 0.5), who.getZ() - ((double)ц.getZ() + 0.5)) <= (double)this.стор();
    }

    static int клетокВМешке(BoryaEntity who) {
        int тёмных = Box.count(who.bag(), s -> s.is(Items.DARK_OAK_SAPLING));
        return Роща.вМешке(who) - тёмных + тёмных / 4;
    }

    static List<BlockPos> сундуки(ServerLevel мир, HomeMemory.Дом дом) {
        ArrayList<BlockPos> все = new ArrayList<BlockPos>();
        int cx = Mth.floor((double)дом.x());
        int cz = Mth.floor((double)дом.z());
        for (BlockPos p : BlockPos.betweenClosed((int)(cx - 24), (int)(дом.низ() - 1), (int)(cz - 24), (int)(cx + 24), (int)(дом.верх() + 1), (int)(cz + 24))) {
            BlockState s;
            if (!мир.isLoaded(p) || !((s = мир.getBlockState(p)).getBlock() instanceof ChestBlock) || Box.trapped((Level)мир, p) || !BoryaBed.вДоме(дом, p) || s.hasProperty((Property)ChestBlock.TYPE) && s.getValue((Property)ChestBlock.TYPE) == ChestType.LEFT || Box.at((Level)мир, p) == null) continue;
            все.add(p.immutable());
        }
        return все;
    }

    static boolean саженец(ItemStack s) {
        // фруктовые саженцы модов (Croptopia) — не в рощу на дрова: их сажают «Грядки модов» у дома — агент еды из модов
        return !s.isEmpty() && s.is(ItemTags.SAPLINGS) && s.getItem() instanceof BlockItem && ЕдаМодов.фруктовыйСаженец(s) == null;
    }

    static int вСундуках(ServerLevel мир, HomeMemory.Дом дом) {
        int n = 0;
        for (BlockPos p : Роща.сундуки(мир, дом)) {
            n += Box.count(Box.at((Level)мир, p), Роща::саженец);
        }
        return n;
    }

    static int вМешке(BoryaEntity who) {
        return Box.count(who.bag(), Роща::саженец);
    }

    static boolean местоЕсть(Container ящик) {
        if (ящик == null) {
            return false;
        }
        for (int i = 0; i < ящик.getContainerSize(); ++i) {
            ItemStack s = ящик.getItem(i);
            if (!s.isEmpty() && (!Роща.саженец(s) || s.getCount() >= s.getMaxStackSize())) continue;
            return true;
        }
        return false;
    }

    static BlockPos сундукСМестом(ServerLevel мир, BoryaEntity who, HomeMemory.Дом дом) {
        BlockPos ближе = null;
        double даль = Double.MAX_VALUE;
        for (BlockPos p : Роща.сундуки(мир, дом)) {
            double d = who.distanceToSqr(Vec3.atCenterOf((Vec3i)p));
            if (!(d < даль) || !Роща.местоЕсть(Box.at((Level)мир, p))) continue;
            ближе = p;
            даль = d;
        }
        return ближе;
    }

    static BlockPos сундукССаженцами(ServerLevel мир, HomeMemory.Дом дом) {
        BlockPos лучше = null;
        int больше = 0;
        for (BlockPos p : Роща.сундуки(мир, дом)) {
            int n = Box.count(Box.at((Level)мир, p), Роща::саженец);
            if (n <= больше) continue;
            лучше = p;
            больше = n;
        }
        return лучше;
    }

    static int взять(BoryaEntity who, Container ящик, int клеток) {
        int взял = 0;
        int осталось = клеток;
        for (int i = 0; i < ящик.getContainerSize() && осталось > 0; ++i) {
            int надо;
            ItemStack s = ящик.getItem(i);
            if (!Роща.саженец(s)) continue;
            Item что = s.getItem();
            int n = надо = что == Items.DARK_OAK_SAPLING ? Math.min(s.getCount() / 4, осталось) * 4 : Math.min(s.getCount(), осталось);
            if (надо <= 0) continue;
            int n2 = Box.move(ящик, who.bag(), x -> x.is(что), надо);
            взял += n2;
            осталось -= что == Items.DARK_OAK_SAPLING ? n2 / 4 : n2;
        }
        ящик.setChanged();
        who.bag().setChanged();
        return взял;
    }

    /** Сколько клеток в стороне рощи сейчас (5, с узлом «Роща побольше» — 7). */
    int клеток() {
        return this.клеток;
    }

    /** Сторона рощи в блоках. */
    int стор() {
        return this.клеток * 4;
    }

    /** Сколько клеток должно быть: 7 с узлом garden.роща (навыки хозяина тикающего Бори), иначе 5. */
    static int нужноКлеток() {
        return OpenSkills.открыт("garden", "роща") ? БОЛЬШЕ_КЛЕТОК : КЛЕТОК;
    }

    static boolean краяДалеко(HomeMemory.Дом дом, int x, int z, int s) {
        double h = s / 2.0;
        return ЗапасБлоков.отКраяДома(дом, x, z) >= 32.0 && ЗапасБлоков.отКраяДома(дом, x + s, z) >= 32.0 && ЗапасБлоков.отКраяДома(дом, x, z + s) >= 32.0 && ЗапасБлоков.отКраяДома(дом, x + s, z + s) >= 32.0 && ЗапасБлоков.отКраяДома(дом, x + h, z) >= 32.0 && ЗапасБлоков.отКраяДома(дом, x + h, z + s) >= 32.0 && ЗапасБлоков.отКраяДома(дом, x, z + h) >= 32.0 && ЗапасБлоков.отКраяДома(дом, x + s, z + h) >= 32.0;
    }

    boolean место(ServerLevel мир, BoryaEntity who) {
        long сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) {
            return false;
        }
        if (this.угол != null) {
            double от = ЗапасБлоков.отКраяДома(дом, (double)this.угол.getX() + this.стор() / 2.0, (double)this.угол.getZ() + this.стор() / 2.0);
            if (от > 32.0 && от <= 104.0) {
                int n = Роща.нужноКлеток();
                if (n > this.клеток && мир.getGameTime() - this.расширялВ >= 1200L) {
                    this.расширялВ = мир.getGameTime();
                    this.расширить(мир, дом, n);
                }
                return true;
            }
            McFriend.LOGGER.info("Боря: роща — дом теперь в {} блоках от неё, ищу новое место", (Object)Math.round(от));
            this.угол = null;
            this.верх = null;
            this.сажал = false;
            this.досадить = false;
        }
        if ((сейчас = мир.getGameTime()) - this.искалВ < 1200L) {
            return false;
        }
        this.искалВ = сейчас;
        return this.найти(мир, who, дом);
    }

    /**
     * «Роща побольше»: старая роща 5×5 становится 7×7 на том же месте — новые клетки пристраиваются с той стороны,
     * где хватает ровной земли и до дома не ближе 32 бл. Посаженное не трогаем.
     */
    boolean расширить(ServerLevel мир, HomeMemory.Дом дом, int n) {
        int было = this.стор();
        int s = n * 4;
        int d = s - было;
        int ux = this.угол.getX();
        int uz = this.угол.getZ();
        ArrayList<int[]> сдвиги = new ArrayList<int[]>(List.of(new int[]{0, 0}, new int[]{-d, 0}, new int[]{0, -d}, new int[]{-d, -d}));
        сдвиги.sort(Comparator.comparingDouble(с -> ЗапасБлоков.отКраяДома(дом, ux + с[0] + s / 2.0, uz + с[1] + s / 2.0)));
        Placed стройка = Placed.of(мир);
        String почему = "";
        for (int[] с : сдвиги) {
            int x0 = ux + с[0];
            int z0 = uz + с[1];
            double ц = ЗапасБлоков.отКраяДома(дом, x0 + s / 2.0, z0 + s / 2.0);
            if (ц > 104.0 || !Роща.краяДалеко(дом, x0, z0, s)) {
                почему = "близко к дому";
                continue;
            }
            int[] в = new int[s * s];
            int плохих = 0;
            int новых = 0;
            boolean годно = true;
            for (int dx = 0; dx < s && годно; ++dx) {
                for (int dz = 0; dz < s; ++dz) {
                    int x = x0 + dx;
                    int z = z0 + dz;
                    int ox = x - ux;
                    int oz = z - uz;
                    if (ox >= 0 && ox < было && oz >= 0 && oz < было) {
                        в[dx * s + dz] = this.верх[ox * было + oz];
                        continue;
                    }
                    ++новых;
                    if (!мир.isLoaded(new BlockPos(x, 0, z))) {
                        годно = false;
                        почему = "не загружено";
                        break;
                    }
                    int y = ЗапасБлоков.Яма.верхСтолба(мир, x, z);
                    в[dx * s + dz] = y;
                    BlockPos верхний = new BlockPos(x, y, z);
                    if (стройка.есть(верхний) || стройка.есть(верхний.above()) || мир.getBlockState(верхний).is(Blocks.FARMLAND)) {
                        годно = false;
                        почему = "постройки или пашня";
                        break;
                    }
                    if (!Роща.столбГоден(мир, x, z)) {
                        ++плохих;
                    }
                }
            }
            if (!годно) {
                continue;
            }
            if (плохих * 16 > новых) {
                почему = "неровно (" + плохих + " из " + новых + ")";
                continue;
            }
            this.угол = new BlockPos(x0, в[0], z0);
            this.верх = в;
            this.клеток = n;
            McFriend.LOGGER.info("Боря: роща — роща побольше: теперь {}×{}, {} … {}", new Object[]{n, n, this.угол.toShortString(), new BlockPos(x0 + s - 1, в[в.length - 1], z0 + s - 1).toShortString()});
            return true;
        }
        McFriend.LOGGER.info("Боря: роща — роща побольше: расширить некуда ({})", (Object)почему);
        return false;
    }

    private boolean найти(ServerLevel мир, BoryaEntity who, HomeMemory.Дом дом) {
        int n = Роща.нужноКлеток();
        int s = n * 4;
        double minX = дом.x();
        double maxX = дом.x();
        double minZ = дом.z();
        double maxZ = дом.z();
        for (float x : дом.углыX()) {
            minX = Math.min(minX, (double)x);
            maxX = Math.max(maxX, (double)x);
        }
        for (float z : дом.углыZ()) {
            minZ = Math.min(minZ, (double)z);
            maxZ = Math.max(maxZ, (double)z);
        }
        ArrayList<double[]> кандидаты = new ArrayList<double[]>();
        for (int x = Mth.floor((double)(minX - 64.0 - s)); x <= Mth.ceil((double)(maxX + 64.0)); x += 4) {
            for (int z = Mth.floor((double)(minZ - 64.0 - s)); z <= Mth.ceil((double)(maxZ + 64.0)); z += 4) {
                double ц = ЗапасБлоков.отКраяДома(дом, (double)x + s / 2.0, (double)z + s / 2.0);
                if (ц > 64.0 || !Роща.краяДалеко(дом, x, z, s)) continue;
                кандидаты.add(new double[]{x, z, ц});
            }
        }
        кандидаты.sort((a, b) -> Double.compare(a[2], b[2]));
        ЗапасБлоков.Яма яма = who.запасБлоков().место();
        int проверено = 0;
        for (double[] к : кандидаты) {
            int[] высоты;
            if (проверено++ >= 400) break;
            int x = (int)к[0];
            int z = (int)к[1];
            if (яма != null && яма.центр.getX() > x - 12 && яма.центр.getX() < x + s + 12 && яма.центр.getZ() > z - 12 && яма.центр.getZ() < z + s + 12 || (высоты = Роща.снять(мир, x, z, n)) == null) continue;
            this.угол = new BlockPos(x, высоты[0], z);
            this.верх = высоты;
            this.клеток = n;
            this.сажал = false;
            McFriend.LOGGER.info("Боря: роща — место {} … {}, середина в {} блоках от края дома{}", new Object[]{this.угол.toShortString(), new BlockPos(x + s - 1, высоты[высоты.length - 1], z + s - 1).toShortString(), Math.round(к[2]), n > КЛЕТОК ? " (роща побольше, " + n + "×" + n + ")" : ""});
            return true;
        }
        McFriend.LOGGER.info("Боря: роща — места нет (кандидатов {}, проверил {})", (Object)кандидаты.size(), (Object)Math.min(проверено, кандидаты.size()));
        return false;
    }

    private static int[] снять(ServerLevel мир, int x0, int z0, int n) {
        int s = n * 4;
        for (int i = 0; i < n; ++i) {
            for (int j = 0; j < n; ++j) {
                if (Роща.столбГоден(мир, x0 + i * 4 + 1, z0 + j * 4 + 1)) continue;
                return null;
            }
        }
        int[] верх = new int[s * s];
        int плохих = 0;
        int можноПлохих = 24 * s * s / 400;
        int низ = Integer.MAX_VALUE;
        int выс = Integer.MIN_VALUE;
        for (int dx = 0; dx < s; ++dx) {
            for (int dz = 0; dz < s; ++dz) {
                int y;
                int x = x0 + dx;
                int z = z0 + dz;
                if (!мир.isLoaded(new BlockPos(x, 0, z))) {
                    return null;
                }
                верх[dx * s + dz] = y = ЗапасБлоков.Яма.верхСтолба(мир, x, z);
                if (!Роща.столбГоден(мир, x, z)) {
                    if (++плохих <= можноПлохих) continue;
                    return null;
                }
                низ = Math.min(низ, y);
                выс = Math.max(выс, y);
            }
        }
        BlockPos ц = new BlockPos(x0 + s / 2, (низ + выс) / 2, z0 + s / 2);
        if (Placed.of(мир).естьРядом(ц, 16 + (s - 20) / 2)) {
            return null;
        }
        for (BlockPos p : BlockPos.betweenClosed((int)(x0 - 4), (int)(низ - 1), (int)(z0 - 4), (int)(x0 + s + 3), (int)(выс + 1), (int)(z0 + s + 3))) {
            if (!мир.getBlockState(p).is(Blocks.FARMLAND)) continue;
            return null;
        }
        return верх;
    }

    private static boolean столбГоден(ServerLevel мир, int x, int z) {
        if (!мир.isLoaded(new BlockPos(x, 0, z))) {
            return false;
        }
        BlockPos земля = new BlockPos(x, ЗапасБлоков.Яма.верхСтолба(мир, x, z), z);
        if (!ЗапасБлоков.Яма.земля(мир.getBlockState(земля))) {
            return false;
        }
        BlockPos над = земля.above();
        return ЗапасБлоков.Яма.сверхуМожно(мир.getBlockState(над)) && мир.getFluidState(над).isEmpty() && мир.canSeeSky(над.above());
    }

    private int верх(int x, int z) {
        return this.верх[(x - this.угол.getX()) * this.стор() + z - this.угол.getZ()];
    }

    BlockPos середина() {
        if (this.угол == null) {
            return null;
        }
        int x = this.угол.getX() + this.стор() / 2;
        int z = this.угол.getZ() + this.стор() / 2;
        return new BlockPos(x, this.верх(x, z) + 1, z);
    }

    Клетка клетка(ServerLevel мир, int i, int j) {
        for (int dx = 0; dx < 4; ++dx) {
            for (int dz = 0; dz < 4; ++dz) {
                int z;
                int x = this.угол.getX() + i * 4 + dx;
                BlockPos над = new BlockPos(x, this.верх(x, z = this.угол.getZ() + j * 4 + dz) + 1, z);
                if (!мир.isLoaded(над)) {
                    return Клетка.НЕЛЬЗЯ;
                }
                BlockState s = мир.getBlockState(над);
                if (!s.is(BlockTags.SAPLINGS) && !s.is(Blocks.MANGROVE_PROPAGULE) && !s.is(BlockTags.LOGS)) continue;
                return Клетка.ЗАНЯТО;
            }
        }
        return Клетка.ПУСТО;
    }

    /*
     * Просторная роща (просьба игрока 10.12: «слишком близко деревья сажает»).
     * Было: саженец в каждую клетку 4×4 → стволы через 3–5 бл, кроны срастались.
     * Стало: между занятыми клетками — хотя бы одна пустая клетка (стволы не ближе 7 бл),
     * у широких деревьев (тёмный дуб 2×2, вишня, акация) — две (стволы не ближе 11 бл).
     * Сначала сажает в чётные клетки (шахматка через одну), так влезает больше: 5×5 → 9, 7×7 → 16 деревьев.
     */

    static boolean широкое(String id) {
        return id.startsWith("dark_oak") || id.startsWith("cherry") || id.startsWith("acacia");
    }

    /** Что стоит в клетке: 0 — пусто, 1 — дерево/саженец, 2 — широкое дерево/саженец, -1 — нельзя (не загружено). */
    int[][] занятость(ServerLevel мир) {
        int n = this.клеток;
        int[][] з = new int[n][n];
        for (int i = 0; i < n; ++i) {
            for (int j = 0; j < n; ++j) {
                Клетка к = this.клетка(мир, i, j);
                if (к == Клетка.НЕЛЬЗЯ) {
                    з[i][j] = -1;
                    continue;
                }
                if (к == Клетка.ПУСТО) continue;
                з[i][j] = 1;
                for (int dx = 0; dx < 4 && з[i][j] == 1; ++dx) {
                    for (int dz = 0; dz < 4; ++dz) {
                        int x = this.угол.getX() + i * 4 + dx;
                        int z = this.угол.getZ() + j * 4 + dz;
                        for (int dy = 1; dy <= 2; ++dy) {
                            BlockState s = мир.getBlockState(new BlockPos(x, this.верх(x, z) + dy, z));
                            if (s.isAir() || !(s.is(BlockTags.SAPLINGS) || s.is(BlockTags.LOGS))) continue;
                            if (!Роща.широкое(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath())) continue;
                            з[i][j] = 2;
                        }
                    }
                }
            }
        }
        return з;
    }

    /** Можно ли в клетку (i,j) посадить: сама пуста, соседние (через одну — для широких) не заняты. */
    static boolean просторно(int[][] з, int i, int j, boolean широкое) {
        int n = з.length;
        if (з[i][j] != 0) return false;
        for (int ci = i - 2; ci <= i + 2; ++ci) {
            for (int cj = j - 2; cj <= j + 2; ++cj) {
                if (ci < 0 || cj < 0 || ci >= n || cj >= n || ci == i && cj == j || з[ci][cj] <= 0) continue;
                int r = Math.max(Math.abs(ci - i), Math.abs(cj - j));
                if (r <= 1 || широкое || з[ci][cj] == 2) return false;
            }
        }
        return true;
    }

    /** Порядок клеток: сначала чётные (шахматка через одну), внутри — вперемешку. */
    static List<int[]> порядок(int n, RandomSource случай) {
        ArrayList<int[]> чётные = new ArrayList<int[]>();
        ArrayList<int[]> прочие = new ArrayList<int[]>();
        for (int i = 0; i < n; ++i) {
            for (int j = 0; j < n; ++j) {
                (i % 2 == 0 && j % 2 == 0 ? чётные : прочие).add(new int[]{i, j});
            }
        }
        if (случай != null) {
            Роща.перемешать(чётные, случай);
            Роща.перемешать(прочие, случай);
        }
        чётные.addAll(прочие);
        return чётные;
    }

    int надо(ServerLevel мир) {
        if (this.угол == null) {
            int n = Роща.нужноКлеток();
            return (n + 1) / 2 * ((n + 1) / 2);
        }
        int[][] з = this.занятость(мир);
        int n = 0;
        for (int[] к : Роща.порядок(this.клеток, null)) {
            if (!Роща.просторно(з, к[0], к[1], false)) continue;
            з[к[0]][к[1]] = 1;
            ++n;
        }
        return n;
    }

    /** Для теста: самое малое расстояние между стволами в роще (по саженцам и брёвнам у земли), -1 — меньше двух. */
    public double теснотаДляПроверки(ServerLevel мир) {
        if (this.угол == null) return -1;
        ArrayList<BlockPos> стволы = new ArrayList<BlockPos>();
        int s = this.стор();
        for (int dx = 0; dx < s; ++dx) {
            for (int dz = 0; dz < s; ++dz) {
                int x = this.угол.getX() + dx;
                int z = this.угол.getZ() + dz;
                BlockPos p = new BlockPos(x, this.верх(x, z) + 1, z);
                BlockState st = мир.getBlockState(p);
                if (st.is(BlockTags.SAPLINGS) || st.is(BlockTags.LOGS)) стволы.add(p);
            }
        }
        double мин = -1;
        for (int a = 0; a < стволы.size(); ++a) {
            for (int b = a + 1; b < стволы.size(); ++b) {
                BlockPos p = стволы.get(a);
                BlockPos q = стволы.get(b);
                if (Math.abs(p.getX() - q.getX()) <= 1 && Math.abs(p.getZ() - q.getZ()) <= 1) continue; // один ствол 2×2
                double d = Math.max(Math.abs(p.getX() - q.getX()), Math.abs(p.getZ() - q.getZ()));
                if (мин < 0 || d < мин) мин = d;
            }
        }
        return мин;
    }

    List<Лунка> план(ServerLevel мир, BoryaEntity who, RandomSource случай) {
        ArrayList<Лунка> план = new ArrayList<Лунка>();
        if (this.угол == null) {
            return план;
        }
        int[][] з = this.занятость(мир);
        ArrayList<Item> одиночки = new ArrayList<Item>();
        int тёмных = 0;
        Container мешок = who.bag();
        for (int k = 0; k < мешок.getContainerSize(); ++k) {
            ItemStack s = мешок.getItem(k);
            if (!Роща.саженец(s)) continue;
            if (s.is(Items.DARK_OAK_SAPLING)) {
                тёмных += s.getCount();
                continue;
            }
            for (int c = 0; c < s.getCount(); ++c) {
                одиночки.add(s.getItem());
            }
        }
        Роща.перемешать(одиночки, случай);
        int квадратов = тёмных / 4;
        for (int[] к : Роща.порядок(this.клеток, случай)) {
            if (квадратов == 0 && одиночки.isEmpty()) break;
            BlockPos p;
            if (квадратов > 0 && (одиночки.isEmpty() || случай.nextInt(квадратов + одиночки.size()) < квадратов) && Роща.просторно(з, к[0], к[1], true) && (p = this.лунка(мир, к[0], к[1], true, Blocks.DARK_OAK_SAPLING.defaultBlockState(), случай)) != null) {
                план.add(new Лунка(List.of(p, p.east(), p.south(), p.south().east()), Items.DARK_OAK_SAPLING));
                з[к[0]][к[1]] = 2;
                --квадратов;
                continue;
            }
            if (одиночки.isEmpty()) continue;
            Item что = одиночки.get(одиночки.size() - 1);
            boolean шир = Роща.широкое(BuiltInRegistries.ITEM.getKey(что).getPath());
            if (!Роща.просторно(з, к[0], к[1], шир) || (p = this.лунка(мир, к[0], к[1], false, ((BlockItem)что).getBlock().defaultBlockState(), случай)) == null) continue;
            план.add(new Лунка(List.of(p), что));
            з[к[0]][к[1]] = шир ? 2 : 1;
            одиночки.remove(одиночки.size() - 1);
        }
        return план;
    }

    private BlockPos лунка(ServerLevel мир, int i, int j, boolean квадрат, BlockState саженец, RandomSource случай) {
        ArrayList<int[]> сдвиги = new ArrayList<int[]>(квадрат ? List.of(new int[]{0, 0}) : List.of(new int[]{0, 0}, new int[]{0, 1}, new int[]{1, 0}, new int[]{1, 1}));
        Роща.перемешать(сдвиги, случай);
        for (int[] с : сдвиги) {
            int z;
            int x = this.угол.getX() + i * 4 + с[0];
            BlockPos p = new BlockPos(x, this.верх(x, z = this.угол.getZ() + j * 4 + с[1]) + 1, z);
            if (!Роща.годно(мир, p, саженец)) continue;
            if (квадрат) {
                boolean все = true;
                for (BlockPos q : List.of(p.east(), p.south(), p.south().east())) {
                    if (this.верх(q.getX(), q.getZ()) + 1 == p.getY() && Роща.годно(мир, q, саженец)) continue;
                    все = false;
                    break;
                }
                if (!все) continue;
            }
            return p;
        }
        return null;
    }

    static boolean годно(ServerLevel мир, BlockPos p, BlockState саженец) {
        return мир.isLoaded(p) && ЗапасБлоков.Яма.сверхуМожно(мир.getBlockState(p)) && мир.getFluidState(p).isEmpty() && саженец.canSurvive((LevelReader)мир, p) && мир.getBlockState(p.above()).getCollisionShape((BlockGetter)мир, p.above()).isEmpty();
    }

    boolean посадить(ServerLevel мир, BoryaEntity who, Лунка л) {
        BlockState s = ((BlockItem)л.что()).getBlock().defaultBlockState();
        for (BlockPos p : л.где()) {
            if (Роща.годно(мир, p, s)) continue;
            return false;
        }
        if (Box.count(who.bag(), x -> x.is(л.что())) < л.где().size()) {
            return false;
        }
        Toss.take(who.bag(), new ItemStack((ItemLike)л.что()), л.где().size());
        who.bag().setChanged();
        for (BlockPos p : л.где()) {
            мир.setBlock(p, s, 3);
            мир.gameEvent((Holder)GameEvent.BLOCK_PLACE, p, GameEvent.Context.of((Entity)who, (BlockState)s));
        }
        мир.playSound(null, л.где().get(0), s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0f, 0.8f);
        Порт26.swing(who, InteractionHand.MAIN_HAND);
        Gaze.глазами(who, Vec3.atCenterOf((Vec3i)((Vec3i)л.где().get(0))));
        this.сажал = true;
        McFriend.LOGGER.info("Боря: роща — посадил {} в {}", (Object)BuiltInRegistries.ITEM.getKey(л.что()).getPath(), (Object)л.где().get(0).toShortString());
        if (this.клеток > КЛЕТОК && OpenSkills.открыт("garden", "роща")) {
            java.util.UUID чей = Хозяева.хозяин(who);
            Runnable опыт = () -> НовыеВетки.опыт("garden", 1, "роща побольше");
            if (чей != null) Хозяева.дляНавыков(чей, опыт); else опыт.run();
        }
        return true;
    }

    private static <T> void перемешать(List<T> что, RandomSource случай) {
        for (int i = что.size() - 1; i > 0; --i) {
            int j = случай.nextInt(i + 1);
            T t = что.get(i);
            что.set(i, что.get(j));
            что.set(j, t);
        }
    }

    public void тик(BoryaEntity who) {
        int надо;
        ServerLevel мир;
        block10: {
            block9: {
                Level class_19372 = who.level();
                if (!(class_19372 instanceof ServerLevel)) break block9;
                мир = (ServerLevel)class_19372;
                if (who.tickCount % 5 == 0 && !Роща.выключена()) break block10;
            }
            return;
        }
        BoryaEntity.Подобрал п = who.подобрал();
        if (п == null || п == this.ответилНа) {
            return;
        }
        this.ответилНа = п;
        if (п.от() == null || !Роща.саженец(п.что())) {
            return;
        }
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) {
            return;
        }
        int было = Роща.вМешке(who) - п.что().getCount() + Роща.вСундуках(мир, дом);
        if (было < (надо = this.надо(мир))) {
            who.ответить(Lines.САЖЕНЦЫ_СПАСИБО, п.от(), this.метки());
        } else if (было >= надо + 64) {
            who.ответить(Lines.САЖЕНЦЫ_МНОГО, п.от(), this.метки());
        }
    }

    static boolean свободен(BoryaEntity who) {
        if (Роща.выключена() || who.ordered() || who.isSleeping() || who.isInWater() || who.вОбмороке()) {
            return false;
        }
        Task дело = who.tasks().current();
        return дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle;
    }

    static boolean можноИдти(ServerLevel мир, BoryaEntity who) {
        return ЗапасБлоков.днём(мир) && !Sleep.тыЛёг(мир, who) && who.meters().value("энергия") >= 5.0;
    }

    static boolean пораБросить(ServerLevel мир, BoryaEntity who) {
        return ЗапасБлоков.закат(мир) || Sleep.тыЛёг(мир, who) || who.meters().value("энергия") < 3.0;
    }

    static boolean льёт(ServerLevel мир, BlockPos где) {
        return где != null && мир.isRaining() && мир.isRainingAt(где.above(2));
    }

    static boolean тыРядом(BoryaEntity who) {
        Player ты = who.level().getNearestPlayer((Entity)who, 16.0);
        return ты != null && !ты.isSpectator();
    }

    public void сохранить(CompoundTag tag) {
        if (this.угол != null && this.верх != null) {
            tag.putLong("РощаУгол", this.угол.asLong());
            tag.putIntArray("РощаВерх", this.верх);
        }
        tag.putBoolean("РощаСажал", this.сажал);
        tag.putBoolean("РощаДосадить", this.досадить);
        ListTag список = new ListTag();
        for (Срубленное с : this.срубленные) {
            CompoundTag t = new CompoundTag();
            t.putLong("Низ", с.низ().asLong());
            t.putLong("Когда", с.когда());
            t.putBoolean("ВРоще", с.вРоще());
            t.putInt("Заходов", с.заходов());
            AABB р = с.рамка();
            t.putDouble("X0", р.minX);
            t.putDouble("Y0", р.minY);
            t.putDouble("Z0", р.minZ);
            t.putDouble("X1", р.maxX);
            t.putDouble("Y1", р.maxY);
            t.putDouble("Z1", р.maxZ);
            список.add(t);
        }
        tag.put("РощаСрубленные", список);
    }

    public void прочитать(CompoundTag tag, long сейчас) {
        int[] в;
        this.угол = null;
        this.верх = null;
        this.клеток = КЛЕТОК;
        if (tag.contains("РощаУгол") && tag.contains("РощаВерх") && ((в = tag.getIntArray("РощаВерх").orElse(new int[0])).length == 400 || в.length == 784)) {
            this.угол = BlockPos.of((long)tag.getLongOr("РощаУгол", 0L));
            this.верх = в;
            this.клеток = в.length == 784 ? БОЛЬШЕ_КЛЕТОК : КЛЕТОК;
        }
        this.сажал = tag.getBooleanOr("РощаСажал", false);
        this.досадить = tag.getBooleanOr("РощаДосадить", false);
        this.срубленные.clear();
        ListTag список = tag.getListOrEmpty("РощаСрубленные");
        for (int i = 0; i < список.size(); ++i) {
            CompoundTag t = список.getCompoundOrEmpty(i);
            AABB р = new AABB(t.getDoubleOr("X0", 0.0), t.getDoubleOr("Y0", 0.0), t.getDoubleOr("Z0", 0.0), t.getDoubleOr("X1", 0.0), t.getDoubleOr("Y1", 0.0), t.getDoubleOr("Z1", 0.0));
            this.срубленные.add(new Срубленное(BlockPos.of((long)t.getLongOr("Низ", 0L)), р, Math.min(t.getLongOr("Когда", 0L), сейчас), t.getBooleanOr("ВРоще", false), t.getIntOr("Заходов", 0)));
        }
    }

    public void поставитьДляПроверки(ServerLevel мир, BlockPos угол, boolean сажал) {
        int s = this.стор();
        int[] в = new int[s * s];
        for (int dx = 0; dx < s; ++dx) {
            for (int dz = 0; dz < s; ++dz) {
                в[dx * s + dz] = ЗапасБлоков.Яма.верхСтолба(мир, угол.getX() + dx, угол.getZ() + dz);
            }
        }
        this.угол = new BlockPos(угол.getX(), в[0], угол.getZ());
        this.верх = в;
        this.сажал = сажал;
    }

    public void срубленоДляПроверки(ServerLevel мир, BlockPos низ) {
        AABB рамка = new AABB(низ).expandTowards(0.0, 6.0, 0.0).inflate(4.0, 3.0, 4.0);
        this.срубленные.add(new Срубленное(низ.immutable(), рамка, мир.getGameTime() - 1200L, this.вРоще(низ), 0));
    }

    public BlockPos клеткаДляПроверки(int i, int j) {
        if (this.угол == null) {
            return null;
        }
        int x = this.угол.getX() + i * 4;
        int z = this.угол.getZ() + j * 4;
        return new BlockPos(x, this.верх(x, z) + 1, z);
    }

    public BlockPos угол() {
        return this.угол;
    }

    public boolean найтиДляПроверки(ServerLevel мир, BoryaEntity who) {
        this.искалВ = -4611686018427387904L;
        return this.место(мир, who);
    }

    public static int сторона() {
        return 20;
    }

    public String дляОтметки(ServerLevel мир, BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        long искал = мир.getGameTime() - this.искалВ;
        String поиск = this.угол != null ? "" : (this.искалВ <= -2305843009213693952L ? ", место ещё не искал" : ", места нет (искал " + искал / 20L + " с назад)");
        return this.кратко() + поиск + "; саженцев в сундуках дома " + String.valueOf(дом == null ? "— (дома нет)" : Integer.valueOf(Роща.вСундуках(мир, дом))) + ", с собой " + Роща.вМешке(who) + (Роща.выключена() ? "; роща выключена (стенд)" : "");
    }

    public String кратко() {
        return this.угол == null ? "рощи нет" : "роща " + this.угол.toShortString() + " " + this.клеток + "×" + this.клеток + (this.сажал ? ", сажал" : ", ещё не сажал") + ", срубленных " + this.срубленные.size();
    }

    record Срубленное(BlockPos низ, AABB рамка, long когда, boolean вРоще, int заходов) {
    }

    static enum Клетка {
        ПУСТО,
        ЗАНЯТО,
        НЕЛЬЗЯ;

    }

    record Лунка(List<BlockPos> где, Item что) {
    }
}

