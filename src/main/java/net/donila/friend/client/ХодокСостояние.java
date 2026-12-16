package net.donila.friend.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.LivingEntity;

/**
 * Состояние отрисовки ходока, Бори и лупоглазыча (26.3: модели рисуют из состояния, а не из сущности).
 * Лицо (FaceLayer) и облачко ведут живую анимацию глаз по сущности, поэтому ссылка на неё тоже здесь.
 *
 */
@Environment(EnvType.CLIENT)
public class ХодокСостояние extends AvatarRenderState {
   /** кого рисуем в этом кадре; нужен лицу и облачку */
   public LivingEntity кто;
   /** доля кадра (partialTick) */
   public float доля;
   public boolean спит;
   /** левая рука вперёд: показывает что-то или держит цветок/рыбу/меч/топор в левой */
   public boolean леваяВперёд;
   /** номер раскраски Бори, -1 — исходная */
   public int раскраска = -1;
   /** 26.3: диспетчер любое AvatarRenderState отдаёт рендеру игрока (Стив); РендерХодока возвращает сюда наш.
    * */
   public EntityRenderer<?, ?> рендер;
}
