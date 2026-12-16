package net.donila.friend.client.skills;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

@Environment(EnvType.CLIENT)
final class SkillClip {
   final int fps;
   final int кадров;
   final int удар;
   final int замер;
   final float[][] меч;
   final float эx;
   final float эy;
   final float эw;
   final float эh;
   final boolean[] эффект;
   final boolean под;

   private SkillClip(JsonObject д) {
      this.fps = д.get("fps").getAsInt();
      this.кадров = д.get("\u043a\u0430\u0434\u0440\u043e\u0432").getAsInt();
      JsonElement у = д.get("\u0443\u0434\u0430\u0440");
      this.удар = у != null && !у.isJsonNull() ? у.getAsInt() : Integer.MAX_VALUE;
      JsonArray м = д.getAsJsonArray("\u043c\u0435\u0447");
      this.меч = new float[this.кадров][7];

      for (int i = 0; i < this.кадров; i++) {
         JsonArray к = м.get(i).getAsJsonArray();

         for (int j = 0; j < 7; j++) {
            this.меч[i][j] = к.get(j).getAsFloat();
         }
      }

      this.эффект = new boolean[this.кадров];
      JsonElement э = д.get("\u044d\u0444\u0444\u0435\u043a\u0442\u044b");
      if (э != null && э.isJsonObject()) {
         JsonObject о = э.getAsJsonObject();
         this.эx = о.get("x").getAsFloat();
         this.эy = о.get("y").getAsFloat();
         this.эw = о.get("w").getAsFloat();
         this.эh = о.get("h").getAsFloat();

         for (JsonElement k : о.getAsJsonArray("\u043a\u0430\u0434\u0440\u044b")) {
            int i = k.getAsInt();
            if (i >= 0 && i < this.кадров) {
               this.эффект[i] = true;
            }
         }

         this.под = о.get("\u043f\u043e\u0434").getAsBoolean();
      } else {
         this.эx = this.эy = this.эw = this.эh = 0.0F;
         this.под = false;
      }

      int n = this.кадров;
      int kx = n - 1;

      while (kx > 0 && одинаковы(this.меч[kx - 1], this.меч[n - 1])) {
         kx--;
      }

      for (int i = n - 1; i >= 0; i--) {
         if (this.эффект[i]) {
            kx = Math.max(kx, i + 1);
            break;
         }
      }

      this.замер = Math.min(kx, n - 1);
   }

   private static boolean одинаковы(float[] а, float[] б) {
      for (int j = 0; j < 7; j++) {
         if (Math.abs(а[j] - б[j]) >= 0.001) {
            return false;
         }
      }

      return true;
   }

   static SkillClip загрузить(ResourceManager ресурсы) {
      Optional<Resource> r = ресурсы.getResource(McFriend.id("skills/clip.json"));
      if (r.isEmpty()) {
         return null;
      } else {
         try {
            SkillClip var3;
            try (InputStream in = r.get().open()) {
               var3 = прочитать(in);
            }

            return var3;
         } catch (Exception var7) {
            McFriend.LOGGER
               .warn(
                  "\u041d\u0430\u0432\u044b\u043a\u0438: \u0443\u0434\u0430\u0440 \u043c\u0435\u0447\u0430 \u043d\u0435 \u043f\u0440\u043e\u0447\u0438\u0442\u0430\u043b\u0441\u044f \u2014 {}",
                  var7.toString()
               );
            return null;
         }
      }
   }

   static SkillClip прочитать(InputStream in) {
      return new SkillClip(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
   }

   static SkillClip.Разбор разобрать(double[] т) {
      double ux = т[2] - т[0];
      double uy = т[3] - т[1];
      double vx = т[4] - т[0];
      double vy = т[5] - т[1];
      double з = Math.signum(ux * vy - uy * vx);
      return new SkillClip.Разбор(
         т[0] + (ux + vx) / 2.0, т[1] + (uy + vy) / 2.0, Math.atan2(uy, ux), Math.hypot(ux, uy), Math.hypot(vx, vy), з == 0.0 ? 1.0 : з
      );
   }

   static double[] собрать(SkillClip.Разбор р) {
      double c = Math.cos(р.a());
      double s = Math.sin(р.a());
      double ux = c * р.su();
      double uy = s * р.su();
      double vx = -s * р.sv() * р.зерк();
      double vy = c * р.sv() * р.зерк();
      double x0 = р.x() - (ux + vx) / 2.0;
      double y0 = р.y() - (uy + vy) / 2.0;
      return new double[]{x0, y0, x0 + ux, y0 + uy, x0 + vx, y0 + vy};
   }

   static SkillClip.Разбор смешать(SkillClip.Разбор а, SkillClip.Разбор б, double e) {
      double да = ((б.a() - а.a() + Math.PI) % (Math.PI * 2) + (Math.PI * 2)) % (Math.PI * 2) - Math.PI;
      return new SkillClip.Разбор(
         а.x() + (б.x() - а.x()) * e,
         а.y() + (б.y() - а.y()) * e,
         а.a() + да * e,
         а.su() + (б.su() - а.su()) * e,
         а.sv() + (б.sv() - а.sv()) * e,
         e < 0.5 ? а.зерк() : б.зерк()
      );
   }

   @Environment(EnvType.CLIENT)
   record Разбор(double x, double y, double a, double su, double sv, double зерк) {
   }
}
