package net.donila.friend.client.skills;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.Screen;

/** Открыть окно новой ветки (сад, стадо, дружба) — из mixin, которому не видны package-private типы. */
@Environment(value = EnvType.CLIENT)
public final class НовыеВеткиОкно {
    private НовыеВеткиОкно() {}

    public static Screen окно(Screen родитель, String id) {
        Branches.Ветка в = Branches.поId(id);
        return в == null ? null : new BranchScreen(родитель, в);
    }
}
