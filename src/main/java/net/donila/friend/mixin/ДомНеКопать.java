package net.donila.friend.mixin;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Moves;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * T25-1: дом в пещере (ноги ниже поверхности) Ходок считал шахтой и с киркой копал стены и потолок
 * напролом — защищены были только блоки, поставленные игроком. Теперь все непустые клетки зоны дома
 * с запасом вбок — стена и ещё 2 блока за ней, от пола (низ-1) до потолка (верх+2), добавляются в «чужое» при любой поездке.
 *
 * 12.12, склад: в доме (и на 2 бл. вокруг, от низ-2 до верх+2) Боря без прямого приказа не кладёт блоков — ни столбов,
 * ни мостов. Было (журнал 11.12, мир «юрийная», подвал-склад): идя «за мной» по рядам сундуков, ходок ставил столб
 * из своего запаса булыжника («Ходок: положил блок в 21, 58, 320 (столб)»), потом не мог его разобрать («свой блок
 * не достать — оставляю») и шёл добирать булыжник из сундуков склада («Блоки — иду взять из сундука»). Запас был
 * свой (ЗапасБлоков, до 128) плюс вещи игрока, оставшиеся в мешке после прерванной сортировки. Приказ (ordered) —
 * как раньше: о нём попросили явно.
 */
@Mixin(value = BoryaEntity.class, remap = false)
public abstract class ДомНеКопать {
    /** От края зоны (внутренняя площадь дома) — 3 бл: стена и ещё 2 блока за ней. */
    private static final int ЗАПАС = 3;
    private static final int ЗАПАС_ВВЕРХ = 2;
    private static final double ДАЛЬШЕ_НЕ_СЧИТАТЬ = 96.0;

    /** не класть блоков: столько вокруг дома и выше/ниже его */
    private static final int НЕ_СТРОИТЬ = 2;
    private static long сказалВ;

    @Inject(method = "body", at = @At("RETURN"), cancellable = true, remap = false)
    private void домНеКопать(CallbackInfoReturnable<Moves.Body> cir) {
        BoryaEntity who = (BoryaEntity)(Object)this;
        if (!(who.level() instanceof ServerLevel мир) || мир.dimension() != Level.OVERWORLD) return;
        HomeMemory память = who.дом();
        HomeMemory.Дом дом = память == null ? null : память.дом();
        if (дом == null || дом.углыX() == null || дом.углыX().length < 3) return;
        if (Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > ДАЛЬШЕ_НЕ_СЧИТАТЬ) return;
        Moves.Body body = cir.getReturnValue();
        if (body.laying().allowed() && !who.ordered() && вДоме(who, дом)) {
            body = body.laying(Moves.Laying.NO);
            cir.setReturnValue(body);
            net.donila.friend.task.Склад.хотелСтроитьДома(who);  // скажет «тут ничего ставить не буду» (раз в день, если ты рядом)
            if (мир.getGameTime() - сказалВ > 1200) {
                сказалВ = мир.getGameTime();
                net.donila.friend.McFriend.LOGGER.info("Боря: в доме и на складе блоков не кладу (столбы, мосты) — стою в {}", who.blockPosition().toShortString());
            }
        }
        Set<BlockPos> клетки = клеткиДома(мир, дом);
        if (клетки.isEmpty()) return;
        HashSet<BlockPos> чужое = new HashSet<>(body.digging().чужое());
        чужое.addAll(клетки);
        cir.setReturnValue(body.digging(body.digging().чужое(чужое)));
    }

    /** Боря в доме или рядом с ним (вбок 2 бл., по высоте от низ-2 до верх+2) — тут не строить */
    private static boolean вДоме(BoryaEntity who, HomeMemory.Дом дом) {
        double y = who.getY();
        if (y < дом.низ() - НЕ_СТРОИТЬ || y > дом.верх() + НЕ_СТРОИТЬ) return false;
        return рядом(дом.углыX(), дом.углыZ(), who.getX(), who.getZ(), НЕ_СТРОИТЬ);
    }

    private static Set<BlockPos> клеткиДома(ServerLevel мир, HomeMemory.Дом дом) {
        float[] xs = дом.углыX(), zs = дом.углыZ();
        double x0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, z0 = Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
        for (int i = 0; i < xs.length; i++) {
            x0 = Math.min(x0, xs[i]); x1 = Math.max(x1, xs[i]);
            z0 = Math.min(z0, zs[i]); z1 = Math.max(z1, zs[i]);
        }
        HashSet<BlockPos> клетки = new HashSet<>();
        BlockPos.MutableBlockPos б = new BlockPos.MutableBlockPos();
        for (int x = (int)Math.floor(x0) - ЗАПАС; x <= (int)Math.ceil(x1) + ЗАПАС; x++) {
            for (int z = (int)Math.floor(z0) - ЗАПАС; z <= (int)Math.ceil(z1) + ЗАПАС; z++) {
                if (!рядом(xs, zs, x + 0.5, z + 0.5, ЗАПАС)) continue;
                for (int y = дом.низ() - 1; y <= дом.верх() + ЗАПАС_ВВЕРХ; y++) {
                    б.set(x, y, z);
                    if (!мир.getBlockState(б).isAir()) клетки.add(б.immutable());
                }
            }
        }
        return клетки;
    }

    /** Точка внутри выпуклого многоугольника или не дальше запаса от его края. */
    private static boolean рядом(float[] xs, float[] zs, double px, double pz, double запас) {
        int n = xs.length;
        boolean внутри = true, против = true;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double cross = (xs[j] - xs[i]) * (pz - zs[i]) - (zs[j] - zs[i]) * (px - xs[i]);
            if (cross < -1e-9) внутри = false;
            if (cross > 1e-9) против = false;
        }
        if (внутри || против) return true;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double ax = xs[i], az = zs[i], dx = xs[j] - ax, dz = zs[j] - az;
            double len = dx * dx + dz * dz;
            double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / len));
            if (Math.hypot(px - ax - t * dx, pz - az - t * dz) <= запас) return true;
        }
        return false;
    }
}
