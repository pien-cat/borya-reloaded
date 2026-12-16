package net.donila.friend.talk;

import net.donila.friend.port.ЗадачиПорт26;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.face.Trick;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Structures;
import net.donila.friend.task.Enemies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;

public final class Lines {
   private static final String МУРЧИТ = "\u043c\u0443\u0440\u0447\u0438\u0442";
   private static final String МУРЧИТ_СЛОВО = "(\u043c\u0443\u0440\u0447\u0438\u0442)";
   private static final Pattern ПАУЗА = Pattern.compile("^\u043f\u0430\u0443\u0437\u0430\\s+(\\d+(?:[.,]\\d+)?)$");
   private static final String ТЕБЕ = "\u0442\u0435\u0431\u0435";
   private static final String ХРАБРИТСЯ = "\u0445\u0440\u0430\u0431\u0440\u0438\u0442\u0441\u044f";
   private static final String ПРЯЧЕТСЯ = "\u043f\u0440\u044f\u0447\u0435\u0442\u0441\u044f";
   private static final String ПОД_КРОВАТЬ = "\u043f\u043e\u0434 \u043a\u0440\u043e\u0432\u0430\u0442\u044c";
   private static final String НА_ВЕЩИ = "\u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u043d\u0430 \u0432\u0435\u0449\u0438";
   private static final String ВЕНА = "\u0432\u0435\u043d\u0430";
   private static final String НА_РЕЛЬСЫ = "\u043d\u0430 \u0440\u0435\u043b\u044c\u0441\u044b";
   private static final Set<String> ПОВАДКИ = Set.of(
      "\u043f\u044f\u0442\u0438\u0442\u0441\u044f",
      "\u043d\u0435 \u043c\u043e\u0440\u0433\u0430\u0435\u0442",
      "\u0442\u0435\u0431\u0435",
      "\u0445\u0440\u0430\u0431\u0440\u0438\u0442\u0441\u044f",
      "\u043f\u0440\u044f\u0447\u0435\u0442\u0441\u044f",
      "\u043f\u043e\u0434 \u043a\u0440\u043e\u0432\u0430\u0442\u044c",
      "\u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u043d\u0430 \u0432\u0435\u0449\u0438",
      "\u0432\u0435\u043d\u0430",
      "\u043d\u0430 \u0440\u0435\u043b\u044c\u0441\u044b"
   );
   private static final Set<String> ОБСТАНОВКА = обстановка();
   private static final String МОРГНУТЬ = "\u043c\u043e\u0440\u0433\u043d\u0443\u0442\u044c";
   private static final Set<String> УСЛОВИЯ = Set.of(
      "\u043d\u0435\u0442 \u0434\u0440\u0443\u0433\u0438\u0445",
      "\u0432\u043f\u0435\u0440\u0432\u044b\u0435",
      "\u0443\u0436\u0435 \u0432\u0438\u0434\u0435\u043b",
      "\u043e\u0434\u0438\u043d \u0440\u0430\u0437",
      "\u0435\u0441\u0442\u044c \u0448\u0435\u0440\u0441\u0442\u044c",
      "\u0441\u0442\u0440\u0438\u0436\u0435\u043d\u0430\u044f",
      "\u0440\u0443\u0447\u043d\u043e\u0439",
      "\u0434\u0438\u043a\u0438\u0439",
      "\u0441\u0438\u0434\u0438\u0442",
      "\u043d\u0435 \u0441\u0438\u0434\u0438\u0442",
      "\u0441 \u0442\u043e\u0440\u0433\u043e\u0432\u0446\u0435\u043c",
      "\u0431\u0435\u0437 \u0442\u043e\u0440\u0433\u043e\u0432\u0446\u0430",
      "\u0432\u0441\u0442\u0440\u0435\u0447\u0430\u043b \u0442\u043e\u0440\u0433\u043e\u0432\u0446\u0430",
      "\u043d\u0435 \u0432\u0441\u0442\u0440\u0435\u0447\u0430\u043b \u0442\u043e\u0440\u0433\u043e\u0432\u0446\u0430",
      "\u043f\u0435\u0440\u0432\u043e\u0439",
      "\u043b\u0435\u0442\u0430\u0435\u0442",
      "\u0432\u0438\u0441\u0438\u0442",
      "\u0432 \u0441\u043d\u0435\u0433\u0443",
      "\u043d\u0435 \u0432 \u0441\u043d\u0435\u0433\u0443",
      "\u0432\u044b\u0441\u043e\u043a\u043e",
      "\u043f\u043e\u043b\u043d\u043e\u043b\u0443\u043d\u0438\u0435",
      "\u0431\u043b\u0438\u0437\u043a\u043e",
      "\u0440\u044f\u0434\u043e\u043c",
      "\u0432\u0438\u0434\u0435\u043b",
      "\u0443 \u0440\u0435\u043a\u0438",
      "\u0435\u0441\u0442\u044c \u043a\u0440\u043e\u0432\u0430\u0442\u044c",
      "\u043d\u0435\u0442 \u043a\u0440\u043e\u0432\u0430\u0442\u0438",
      "\u0435\u0441\u0442\u044c \u0443\u043a\u0440\u044b\u0442\u0438\u0435",
      "\u043f\u043e\u0434 \u043a\u0440\u044b\u0448\u0435\u0439",
      "\u043d\u0435 \u043f\u043e\u0434 \u043a\u0440\u044b\u0448\u0435\u0439",
      "\u043d\u0430\u0440\u043e\u0447\u043d\u043e",
      "\u0441\u043b\u0443\u0447\u0430\u0439\u043d\u043e"
   );
   private static final Identifier ТОРГОВЕЦ = Identifier.withDefaultNamespace("wandering_trader");
   public static final Identifier СОЛНЦЕ = McFriend.id("sun");
   public static final Identifier ЛУНА = McFriend.id("moon");
   public static final Identifier МЫСЛЬ = McFriend.id("thought");
   public static final Identifier УСТАВИЛСЯ = McFriend.id("stare");
   public static final Identifier РЫБА_В_ДЕЛЕ = McFriend.id("fish_in");
   public static final Identifier ВЗРЫВ = McFriend.id("boom");
   public static final Identifier МОЛНИЯ = McFriend.id("lightning");
   public static final Identifier СПРЯТАЛСЯ = McFriend.id("lightning_hid");
   public static final Identifier КРОВАТЬ = McFriend.id("lightning_bed");
   public static final Identifier ФИТИЛЬ = McFriend.id("fuse");
   public static final Identifier ПОСЛЕ_ФИТИЛЯ = McFriend.id("fuse_after");
   public static final Identifier ПЕРЕД_ВОДОЙ = McFriend.id("water_before");
   public static final Identifier ПЛЮХ = McFriend.id("water_in");
   public static final Identifier ВЫЛЕЗ = McFriend.id("water_out");
   public static final Identifier ДОМ_НАЧАЛ = McFriend.id("home_start");
   public static final Identifier ДОМОЙ_ИДУ = McFriend.id("go_home");
   public static final Identifier ДОМОЙ_ЗЛОЙ = McFriend.id("go_home_angry");
   public static final Identifier ДОМОЙ_БЕЗ_СИЛ = McFriend.id("go_home_tired");
   public static final Identifier ПЕРВАЯ_ФРАЗА = McFriend.id("first_meet");
   public static final Identifier ДОМ_ПОЧТИ = McFriend.id("home_almost");
   public static final Identifier ДОМ_СТАЛ = McFriend.id("home_done");
   public static final Identifier ДОЖДЬ_НАЧАЛСЯ = McFriend.id("rain_start");
   public static final Identifier ДОЖДЬ_БЕЖИТ = McFriend.id("rain_run");
   public static final Identifier ДОЖДЬ_УКРЫЛСЯ = McFriend.id("rain_hid");
   public static final Identifier ДОЖДЬ_ДОМА = McFriend.id("rain_home");
   public static final Identifier ДОЖДЬ_НЕГДЕ = McFriend.id("rain_none");
   public static final Identifier ДОЖДЬ_ЖДЁТ = McFriend.id("rain_wait");
   public static final Identifier ДОЖДЬ_КОНЧИЛСЯ = McFriend.id("rain_end");
   public static final Identifier СНЕГ = McFriend.id("snow");
   // небо и погода: гроза отдельно от дождя, закат, рассвет без сна, полнолуние и новолуние — RainTalk.небо
   public static final Identifier ГРОЗА_НАЧАЛАСЬ = McFriend.id("thunder_start");
   public static final Identifier ЗАКАТ = McFriend.id("sunset");
   public static final Identifier РАССВЕТ = McFriend.id("dawn");
   public static final Identifier ПОЛНОЛУНИЕ = McFriend.id("moon_full");
   public static final Identifier НОВОЛУНИЕ = McFriend.id("moon_new");
   public static final Identifier СПОКОЙНОЙ_НОЧИ = McFriend.id("goodnight");
   public static final Identifier ЖИТЕЛЬ_В_КРОВАТИ = McFriend.id("bed_villager");
   public static final Identifier ЖИТЕЛЬ_В_ЧУЖОЙ = McFriend.id("bed_villager_other");
   public static final Identifier ВСТАЛ_ЗА_ТОБОЙ = McFriend.id("bed_follow_up");
   public static final Identifier УСТАЛ = McFriend.id("tired");
   public static final Identifier ЖДУ_НОЧИ = McFriend.id("tired_wait");
   public static final Identifier БЕЗ_СИЛ = McFriend.id("no_strength");
   public static final Identifier НЕ_ПОЙДУ = McFriend.id("refuse_order");
   public static final Identifier ОЧНУЛСЯ = McFriend.id("woke_faint");
   public static final Identifier РАЗБУДИЛ = McFriend.id("woke_by_you");
   public static final Identifier СПЛЮ_ДНЁМ = McFriend.id("sleep_day");
   public static final Identifier НЕТ_КРОВАТИ = McFriend.id("no_bed");
   public static final Identifier НЕТ_ДОМА = McFriend.id("no_home");
   public static final Identifier СПАТЬ_ПОД_ДОЖДЁМ = McFriend.id("sleep_rain");
   public static final Identifier УДАРИЛИ_СОННОГО = McFriend.id("woke_hit");
   public static final Identifier В_ВОДЕ_БЕЗ_СИЛ = McFriend.id("water_weak");
   public static final Identifier КРОВАТЬ_СЛОМАЛИ = McFriend.id("bed_broken");
   public static final Identifier МОКНУ = McFriend.id("bed_wet");
   public static final Identifier МОКНУ_БЕЗ_СИЛ = McFriend.id("bed_wet_tired");
   public static final Identifier КРОВАТЬ_ЗАНЯЛ = McFriend.id("bed_taken");
   public static final Identifier УСТУПИЛ = McFriend.id("bed_yield");
   public static final Identifier ИДУ_ЗА_ТОБОЙ = McFriend.id("follow_me");
   public static final Identifier ЗА_МНОЙ_ХВАТИТ = McFriend.id("follow_release");
   public static final Identifier ДАЛ_СДАЧИ = McFriend.id("hit_back");
   public static final Identifier ЗЛЮСЬ = McFriend.id("angry_refuse");
   public static final Identifier ШАХТА_НЕ_ПОЛЕЗУ = McFriend.id("follow_mine_stop");
   public static final Identifier ШАХТА_ДОМОЙ = McFriend.id("follow_mine_home");
   public static final Identifier ШАХТА_ВЫШЕЛ = McFriend.id("follow_mine_out");
   public static final Identifier НЕ_ДОГНАЛ = McFriend.id("hit_back_missed");
   public static final Identifier ОТСТАЛ = McFriend.id("left_behind");
   public static final Identifier НОВАЯ_КРОВАТЬ = McFriend.id("bed_new");
   public static final String КОЛЕСОМ = "\u043a\u043e\u043b\u0435\u0441\u043e\u043c";
   public static final String САМ = "\u0441\u0430\u043c";
   public static final Identifier КРОВАТЬ_СМЕНИЛАСЬ_В_ПУТИ = McFriend.id("bed_changed_way");
   public static final Identifier КРОВАТЬ_УЖЕ_НЕ_МОЯ = McFriend.id("bed_changed_here");
   public static final Identifier КРОВАТЬ_НЕ_ПРОЙТИ = McFriend.id("bed_unreachable");
   public static final Identifier ИДУ_СПАТЬ = McFriend.id("bed_go");
   public static final Identifier УТРО = McFriend.id("morning");
   public static final Identifier НЕ_ВЫСПАЛСЯ = McFriend.id("woke_tired");
   public static final Identifier ПРОМОК_ВО_СНЕ = McFriend.id("woke_wet");
   public static final Identifier ДВОЙНАЯ = McFriend.id("bed_double");
   public static final Identifier НЕСУ_КРОВАТЬ = McFriend.id("bed_carry");
   public static final Identifier НЕСУ_А_ТЫ_ЗОВЁШЬ = McFriend.id("bed_carry_follow");
   public static final Identifier ДРОВА_ИДУ = McFriend.id("wood_start");
   public static final Identifier ДРОВА_НЕТ_ТОПОРА = McFriend.id("wood_no_axe");
   public static final Identifier ДРОВА_ВЗЯЛ_ТОПОР = McFriend.id("wood_axe_got");
   public static final Identifier ДРОВА_СПАСИБО_А_ТОПОР = McFriend.id("wood_thanks_more");
   public static final Identifier ДРОВА_РУКАМИ = McFriend.id("wood_by_hand");
   public static final Identifier ДРОВА_ДРУГАЯ_ПОРОДА = McFriend.id("wood_other_kind");
   public static final Identifier ДРОВА_МОЖНО_ТВОЁ = McFriend.id("wood_ask_yours");
   public static final Identifier ДРОВА_МОЖНО = McFriend.id("wood_ask_yes");
   public static final Identifier ДРОВА_НЕЛЬЗЯ = McFriend.id("wood_ask_no");
   public static final Identifier ДРОВА_ДЕРЖИ = McFriend.id("wood_give");
   public static final Identifier ДРОВА_ЯБЛОКО = McFriend.id("wood_apple");
   public static final Identifier ДРОВА_В_СУНДУКЕ = McFriend.id("wood_in_chest");
   public static final Identifier ДРОВА_ИЗ_СУНДУКА = McFriend.id("wood_from_chest");
   public static final Identifier ДРОВА_ПРИ_ВСТРЕЧЕ = McFriend.id("wood_met_give");
   public static final Identifier ДРОВА_ИЩУ_ДАЛЬШЕ = McFriend.id("wood_search_far");
   public static final Identifier ДРОВА_НЕ_НАШЁЛ = McFriend.id("wood_none");
   public static final Identifier ДРОВА_ТОПОР_СЛОМАЛСЯ = McFriend.id("wood_axe_broke");
   public static final Identifier ДРОВА_БЕЗ_СИЛ = McFriend.id("wood_tired_refuse");
   public static final Identifier ДРОВА_УСТАЛ = McFriend.id("wood_tired_stop");
   public static final Identifier ДРОВА_ВЫСПАЛСЯ = McFriend.id("wood_rested_give");
   public static final Identifier ДРОВА_ДОЖДЬ = McFriend.id("wood_rain_refuse");
   public static final Identifier ДРОВА_ДОЖДЬ_ПОШЁЛ = McFriend.id("wood_rain_stop");
   public static final Identifier ДРОВА_ПРЯЧУСЬ = McFriend.id("wood_rain_hide");
   public static final Identifier ДРОВА_УКРЫТИЕ_ДЕРЖИ = McFriend.id("wood_rain_shelter_give");
   public static final Identifier ДРОВА_ДОЖДЬ_ДЕРЖИ = McFriend.id("wood_rain_near_give");
   public static final Identifier ДРОВА_НОЧЬЮ = McFriend.id("wood_night");
   public static final Identifier ДРОВА_ПОМОГУ = McFriend.id("wood_help_offer");
   public static final Identifier ДРОВА_БЕРУСЬ_РЯДОМ = McFriend.id("wood_help_start");
   public static final Identifier ДРОВА_ПОМОГ_ДЕРЖИ = McFriend.id("wood_help_give");
   public static final Identifier ДРОВА_ЗЛЮСЬ = McFriend.id("wood_angry");
   public static final Identifier ДРОВА_НЕ_ПОДНЯЛ = McFriend.id("wood_bag_full");
   public static final Identifier ДРОВА_УЖЕ = McFriend.id("wood_already");
   public static final Identifier ДРОВА_УЖЕ_ПОМОГАЮ = McFriend.id("wood_help_already");
   public static final Identifier ДРОВА_ОТДАМ_СНОВА = McFriend.id("wood_give_again");
   public static final Identifier ДРОВА_БРОСАЮ_СНИЗУ = McFriend.id("wood_toss_from");
   public static final Identifier ДРОВА_БРОСАЮ_ОТСЮДА = McFriend.id("wood_toss_level");
   public static final Identifier ДРОВА_СПУСКАЙСЯ = McFriend.id("wood_come_down");
   public static final Identifier ДРОВА_МЕСТО_ЕСТЬ = McFriend.id("wood_bag_free");
   public static final Identifier ДРОВА_ЕЩЁ_А_В_СУНДУКЕ = McFriend.id("wood_more_chest");
   public static final Identifier ДРОВА_БОЛЬШЕ_НЕТ = McFriend.id("wood_ran_out");
   public static final Identifier ДРОВА_НЕ_УМЕЮ = McFriend.id("wood_axe_too_good");
   public static final Identifier ДРОВА_ПОДОЖДУ = McFriend.id("wood_help_wait");
   public static final Identifier ДРОВА_ДЕРЕВЬЕВ_НЕТ = McFriend.id("wood_help_no_trees");
   public static final Identifier ДРОВА_ДАЛЕКО = McFriend.id("wood_help_far");
   public static final Identifier ДРОВА_ТЫ_УБЕЖАЛ = McFriend.id("wood_help_ran_off");
   public static final Identifier ДРОВА_ТЫ_УШЁЛ = McFriend.id("wood_help_follow_give");
   public static final Identifier ДРОВА_ТЫ_ЗАБРАЛ = McFriend.id("wood_chest_taken");
   public static final Identifier ЗАМУРОВАН_ЗАЧЕМ = McFriend.id("walled_why");
   public static final Identifier ЗАМУРОВАН_ЛОМАЮ = McFriend.id("walled_break");
   public static final Identifier ЗАМУРОВАН_ЗЛЮСЬ = McFriend.id("walled_refuse");
   public static final Identifier ЗАМУРОВАН_ДРОВА_ЗЛЮСЬ = McFriend.id("walled_wood_refuse");
   public static final Identifier ЗАМУРОВАН_УКРЫТИЕ = McFriend.id("walled_shelter");
   public static final Identifier ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ = McFriend.id("walled_warn");
   public static final Identifier ЗАМУРОВАН_УХОЖУ = McFriend.id("walled_leave");
   public static final Identifier ВОДА_СТОЛКНУЛ = McFriend.id("push_water");
   public static final Identifier ВОДА_ЗЛЮСЬ = McFriend.id("push_refuse");
   public static final Identifier ВОДА_ДРОВА_ЗЛЮСЬ = McFriend.id("push_wood_refuse");
   public static final Identifier ЦЕННОЕ = McFriend.id("gift_valuable");
   public static final Identifier ДРОВА_НЕ_УСПЕЛ = McFriend.id("wood_help_follow_empty");
   public static final Identifier ДРОВА_ДОРУБЛЮ = McFriend.id("wood_resume");
   public static final Identifier ДРОВА_ХВАТИТ = McFriend.id("wood_enough");
   public static final Set<Identifier> ДРОВА = Set.of(
      ДРОВА_ИДУ,
      ДРОВА_НЕТ_ТОПОРА,
      ДРОВА_ВЗЯЛ_ТОПОР,
      ДРОВА_СПАСИБО_А_ТОПОР,
      ДРОВА_РУКАМИ,
      ДРОВА_ДРУГАЯ_ПОРОДА,
      ДРОВА_МОЖНО_ТВОЁ,
      ДРОВА_МОЖНО,
      ДРОВА_НЕЛЬЗЯ,
      ДРОВА_ДЕРЖИ,
      ДРОВА_ЯБЛОКО,
      ДРОВА_В_СУНДУКЕ,
      ДРОВА_ИЗ_СУНДУКА,
      ДРОВА_ПРИ_ВСТРЕЧЕ,
      ДРОВА_ИЩУ_ДАЛЬШЕ,
      ДРОВА_НЕ_НАШЁЛ,
      ДРОВА_ТОПОР_СЛОМАЛСЯ,
      ДРОВА_БЕЗ_СИЛ,
      ДРОВА_УСТАЛ,
      ДРОВА_ВЫСПАЛСЯ,
      ДРОВА_ДОЖДЬ,
      ДРОВА_ДОЖДЬ_ПОШЁЛ,
      ДРОВА_ПРЯЧУСЬ,
      ДРОВА_УКРЫТИЕ_ДЕРЖИ,
      ДРОВА_ДОЖДЬ_ДЕРЖИ,
      ДРОВА_НОЧЬЮ,
      ДРОВА_ПОМОГУ,
      ДРОВА_БЕРУСЬ_РЯДОМ,
      ДРОВА_ПОМОГ_ДЕРЖИ,
      ДРОВА_ЗЛЮСЬ,
      ДРОВА_НЕ_ПОДНЯЛ,
      ДРОВА_УЖЕ,
      ДРОВА_ДОРУБЛЮ,
      ДРОВА_ХВАТИТ,
      ДРОВА_УЖЕ_ПОМОГАЮ,
      ДРОВА_ОТДАМ_СНОВА,
      ДРОВА_БРОСАЮ_СНИЗУ,
      ДРОВА_БРОСАЮ_ОТСЮДА,
      ДРОВА_СПУСКАЙСЯ,
      ДРОВА_МЕСТО_ЕСТЬ,
      ДРОВА_ЕЩЁ_А_В_СУНДУКЕ,
      ДРОВА_БОЛЬШЕ_НЕТ,
      ДРОВА_НЕ_УМЕЮ,
      ДРОВА_ПОДОЖДУ,
      ДРОВА_ДЕРЕВЬЕВ_НЕТ,
      ДРОВА_ДАЛЕКО,
      ДРОВА_ТЫ_УБЕЖАЛ,
      ДРОВА_ТЫ_УШЁЛ,
      ДРОВА_НЕ_УСПЕЛ,
      ДРОВА_ТЫ_ЗАБРАЛ
   );
   public static final Identifier УСТАЛ_ЗА_ТОБОЙ = McFriend.id("tired_follow");
   public static final String БОДРЫЙ = "\u0431\u043e\u0434\u0440\u044b\u0439";
   public static final String УСТАВШИЙ = "\u0443\u0441\u0442\u0430\u0432\u0448\u0438\u0439";
   public static final String БЕЗ_СИЛ_МЕТКА = "\u0431\u0435\u0437 \u0441\u0438\u043b";
   public static final String ЛЁГ_С_ТОБОЙ = "\u043b\u0451\u0433 \u0441 \u0442\u043e\u0431\u043e\u0439";
   public static final String В_ОБМОРОКЕ = "\u0432 \u043e\u0431\u043c\u043e\u0440\u043e\u043a\u0435";
   public static final String ДОМ_ДАЛЕКО = "\u0434\u043e\u043c \u0434\u0430\u043b\u0435\u043a\u043e";
   public static final String КРОВАТИ_НЕТ = "\u043a\u0440\u043e\u0432\u0430\u0442\u0438 \u043d\u0435\u0442";
   public static final String СВОЯ = "\u0441\u0432\u043e\u044f";
   public static final String ТВОЯ = "\u0442\u0432\u043e\u044f";
   public static final String НИЧЬЯ = "\u043d\u0438\u0447\u044c\u044f";
   public static final Identifier ПАДАЮ = McFriend.id("faint_fall");
   public static final Identifier ГРОЗА_ДНЁМ = McFriend.id("sleep_storm");
   public static final List<String> ЭНЕРГИЯ_МЕТКИ = List.of(
      "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 0-3",
      "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 3-5",
      "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 5-7",
      "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 7-9",
      "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 9-10"
   );
   public static final Identifier БОЙ_ЗАМЕТИЛ = McFriend.id("foe_seen");
   public static final Identifier БОЙ_К_ТЕБЕ = McFriend.id("foe_to_you");
   public static final Identifier БОЙ_ЗА_СПИНОЙ = McFriend.id("foe_behind");
   public static final Identifier БОЙ_ДОМОЙ = McFriend.id("foe_home");
   public static final Identifier БОЙ_СПАССЯ = McFriend.id("foe_safe");
   public static final Identifier БОЙ_СЗАДИ = McFriend.id("foe_warn");
   public static final Identifier БОЙ_ДЕРЖИСЬ = McFriend.id("foe_cheer");
   public static final Identifier БОЙ_РАНЕН = McFriend.id("foe_hurt");
   public static final Identifier БОЙ_НА_СТОЛБЕ = McFriend.id("foe_pillar");
   public static final Identifier БОЙ_В_ДОМЕ = McFriend.id("foe_in_house");
   public static final Identifier БОЙ_НОРА = McFriend.id("foe_burrow");
   public static final Identifier БОЙ_КРИПЕР = McFriend.id("foe_creeper");
   public static final Identifier БОЙ_НЕ_ЛЕЧЬ = McFriend.id("foe_no_sleep");
   public static final Identifier БОЙ_ОПАСНО = McFriend.id("foe_refuse");
   public static final Identifier БОЙ_ПРОВОДИ = McFriend.id("foe_escort");
   public static final Identifier БОЙ_НЕ_ПРОВОДИЛ = McFriend.id("foe_escort_no");
   public static final Identifier БОЙ_ПОШЛИ = McFriend.id("foe_escort_yes");
   public static final Identifier БОЙ_ДОШЛИ = McFriend.id("foe_escort_home");
   public static final Identifier БОЙ_СТРЕЛЯЕТ = McFriend.id("foe_arrows");
   public static final Identifier БОЙ_НЕ_ТУДА = McFriend.id("foe_escort_wrong");
   public static final Identifier БОЙ_ПО_ДОРОГЕ = McFriend.id("foe_escort_talk");
   public static final Identifier БОЙ_УТРО = McFriend.id("foe_escort_morning");
   public static final Identifier БОЙ_С_ТОБОЙ = McFriend.id("foe_with_you");
   public static final Identifier БОЙ_ПРОВОДИ_СНОВА = McFriend.id("foe_escort_again");
   public static final Identifier БОЙ_ДЕРУСЬ = McFriend.id("fight_start");
   public static final Identifier БОЙ_ПОМОГАЮ = McFriend.id("fight_help");
   public static final Identifier БОЙ_ПОБЕДИЛ = McFriend.id("fight_won");
   public static final Identifier БОЙ_БРОСАЮ = McFriend.id("fight_quit");
   public static final Identifier БОЙ_ИЗВИНИ = McFriend.id("fight_sorry");
   public static final Identifier БОЙ_ВЗЯЛ = McFriend.id("fight_gear_got");
   public static final Identifier БОЙ_НЕ_УМЕЮ = McFriend.id("fight_gear_too_good");
   public static final Identifier ЛОПАТА_НЕ_УМЕЮ = McFriend.id("shovel_too_good");
   public static final Identifier ПОДАРОК_УДОЧКА = McFriend.id("gift_rod");
   public static final Identifier ПОДАРОК_ЗАНЯТ = McFriend.id("gift_busy");
   public static final Identifier ПОДАРОК_ПОЧТИ = McFriend.id("gift_worn");
   public static final Identifier ПОДАРОК_НЕКУДА = McFriend.id("gift_full");
   public static final Identifier ПОДАРОК_МНОГО = McFriend.id("gift_many");
   public static final Set<Identifier> ПОДАРКИ = подарки();
   public static final Identifier БЛОКИ_ИДУ = McFriend.id("blocks_go");
   public static final Identifier БЛОКИ_РЯДОМ = McFriend.id("blocks_dig_near");
   public static final Identifier БЛОКИ_СПАСИБО = McFriend.id("blocks_thanks");
   public static final Identifier БЛОКИ_ПЕРЕЕХАЛ = McFriend.id("blocks_spot_moved");
   public static final Identifier БЛОКИ_УБЕЖАЛ = McFriend.id("blocks_ran_off");
   public static final Identifier БЛОКИ_МНОГО = McFriend.id("blocks_too_many");
   public static final Identifier БЛОКИ_ДАЙ = McFriend.id("blocks_ask");
   public static final Set<Identifier> БЛОКИ = Set.of(БЛОКИ_ИДУ, БЛОКИ_РЯДОМ, БЛОКИ_СПАСИБО, БЛОКИ_ПЕРЕЕХАЛ, БЛОКИ_УБЕЖАЛ, БЛОКИ_МНОГО, БЛОКИ_ДАЙ);
   public static final Identifier САЖЕНЦЫ_ИДУ = McFriend.id("sapling_go");
   public static final Identifier РОЩА_ИДУ = McFriend.id("grove_go");
   public static final Identifier САЖЕНЦЫ_СПАСИБО = McFriend.id("gift_sapling");
   public static final Identifier САЖЕНЦЫ_МНОГО = McFriend.id("gift_sapling_many");
   public static final Identifier ИНСТР_САМ_ТОПОР = McFriend.id("tools_axe_myself");
   public static final Identifier ИНСТР_ТОПОР_В_ЛЕСУ = McFriend.id("tools_axe_forest");
   public static final Identifier ИНСТР_СПАСИБО = McFriend.id("tools_thanks");
   public static final Identifier ИНСТР_ДЕРЕВА_НЕТ = McFriend.id("tools_no_trees");
   public static final Identifier ИНСТР_СДЕЛАЛ = McFriend.id("tools_made");
   public static final Identifier ИНСТР_ИДУ = McFriend.id("tools_go");
   public static final Identifier ВЕРСТАК_ГДЕ = McFriend.id("table_where");
   public static final Identifier ВЕРСТАК_ПОКАЖУ = McFriend.id("table_show");
   public static final Identifier ВЕРСТАК_ГДЕ_ХОЧЕШЬ = McFriend.id("table_anywhere");
   public static final Identifier ВЕРСТАК_ПОСТАВИЛ = McFriend.id("table_placed");
   public static final Set<Identifier> ИНСТРУМЕНТЫ_САМ = Set.of(
      ИНСТР_САМ_ТОПОР, ИНСТР_ТОПОР_В_ЛЕСУ, ИНСТР_СПАСИБО, ИНСТР_ДЕРЕВА_НЕТ, ИНСТР_ИДУ, ВЕРСТАК_ГДЕ, ВЕРСТАК_ПОКАЖУ, ВЕРСТАК_ГДЕ_ХОЧЕШЬ, ВЕРСТАК_ПОСТАВИЛ
   );
   public static final Identifier КАМЕНЬ_ИДУ = McFriend.id("stone_go");
   public static final Identifier КАМЕНЬ_РЯДОМ = McFriend.id("stone_dig_near");
   public static final Identifier КАМЕНЬ_УБЕЖАЛ = McFriend.id("stone_ran_off");
   public static final Identifier КАМЕНЬ_ДАЙ = McFriend.id("stone_ask");
   public static final Identifier КАМЕНЬ_СПАСИБО = McFriend.id("stone_thanks");
   public static final Identifier КАМЕНЬ_КИРКА_ТУТ = McFriend.id("stone_pickaxe_here");
   public static final Identifier КАМЕНЬ_СДЕЛАЛ = McFriend.id("stone_made");
   public static final Set<Identifier> КАМЕНЬ_САМ = Set.of(КАМЕНЬ_ИДУ, КАМЕНЬ_РЯДОМ, КАМЕНЬ_УБЕЖАЛ, КАМЕНЬ_ДАЙ, КАМЕНЬ_СПАСИБО, КАМЕНЬ_КИРКА_ТУТ);
   public static final Identifier ЖЕЛЕЗО_ДАЙ = McFriend.id("iron_ask");
   public static final String ЖЕЛЕЗА_НЕТ = "\u0436\u0435\u043b\u0435\u0437\u0430 \u043d\u0435\u0442";
   public static final Identifier ЖЕЛЕЗО_СПАСИБО = McFriend.id("iron_thanks");
   public static final Identifier ЖЕЛЕЗО_БЕЗ_ПРОСЬБЫ = McFriend.id("iron_thanks_unasked");
   public static final Identifier ПЕЧКА_ГДЕ = McFriend.id("furnace_where");
   public static final Identifier ПЕЧКА_ПОКАЖУ = McFriend.id("furnace_show");
   public static final Identifier ПЕЧКА_ГДЕ_ХОЧЕШЬ = McFriend.id("furnace_anywhere");
   public static final Identifier ПЕЧКА_ПОСТАВИЛ = McFriend.id("furnace_placed");
   public static final Identifier ПЕЧКА_КАМЕНЬ_ДАЙ = McFriend.id("furnace_stone_ask");
   public static final Identifier ПЕЧКА_КАМЕНЬ_СПАСИБО = McFriend.id("furnace_stone_thanks");
   public static final Identifier ПЕЧКА_КАМЕНЬ_МАЛО = McFriend.id("furnace_stone_few");
   public static final Identifier ПЕЧКА_ЖДЁТ = McFriend.id("furnace_wait");
   public static final Identifier ПЕЧКА_ВЕРНИ_СЛИТКИ = McFriend.id("furnace_give_ingots");
   public static final Identifier ПЕЧКА_ВЕРНИ_РУДУ = McFriend.id("furnace_give_ore");
   public static final Identifier ПЕЧКА_ВЕРНИ_ТОПЛИВО = McFriend.id("furnace_give_fuel");
   public static final Identifier ПЕЧКА_ТОПЛИВО = McFriend.id("furnace_fuel_taken");
   public static final Identifier ПЕЧКА_ВЕРНУЛ = McFriend.id("furnace_returned");
   public static final Identifier ПЕЧКА_ЗЛЮСЬ = McFriend.id("furnace_refuse");
   public static final Identifier ПЕЧКА_ДРОВА_ЗЛЮСЬ = McFriend.id("furnace_wood_refuse");
   public static final Identifier НАЙДИ_ЗЛЮСЬ_ПЕЧКА = McFriend.id("hunger_fetch_refuse_furnace");
   public static final Identifier ПЕЧКА_СЛОМАЛ = McFriend.id("furnace_broken");
   public static final Identifier ШАХТА_ОСТАВИЛ_СЕБЕ = McFriend.id("mine_ore_keep");
   public static final Identifier ЖЕЛЕЗО_СДЕЛАЛ = McFriend.id("iron_made");
   public static final Set<Identifier> ЖЕЛЕЗО_САМ = Set.of(
      ЖЕЛЕЗО_ДАЙ,
      ЖЕЛЕЗО_СПАСИБО,
      ЖЕЛЕЗО_БЕЗ_ПРОСЬБЫ,
      ПЕЧКА_ГДЕ,
      ПЕЧКА_ПОКАЖУ,
      ПЕЧКА_ГДЕ_ХОЧЕШЬ,
      ПЕЧКА_ПОСТАВИЛ,
      ПЕЧКА_КАМЕНЬ_ДАЙ,
      ПЕЧКА_КАМЕНЬ_СПАСИБО,
      ПЕЧКА_КАМЕНЬ_МАЛО,
      ПЕЧКА_ЖДЁТ,
      ПЕЧКА_ВЕРНИ_СЛИТКИ,
      ПЕЧКА_ВЕРНИ_РУДУ,
      ПЕЧКА_ВЕРНИ_ТОПЛИВО,
      ПЕЧКА_ТОПЛИВО,
      ПЕЧКА_ВЕРНУЛ,
      ПЕЧКА_СЛОМАЛ,
      ШАХТА_ОСТАВИЛ_СЕБЕ
   );
   public static final Identifier ИНВ_ДОМОЙ = McFriend.id("inv_go_unload");
   public static final Identifier ИНВ_ЗАБИТ = McFriend.id("inv_follow_full");
   public static final Identifier ИНВ_ВЫКИНУЛ = McFriend.id("inv_drop");
   public static final Identifier ИНВ_ДОГОНЮ = McFriend.id("inv_follow_unload");
   public static final Set<Identifier> ИНВЕНТАРЬ = Set.of(ИНВ_ДОМОЙ, ИНВ_ЗАБИТ, ИНВ_ВЫКИНУЛ, ИНВ_ДОГОНЮ);
   public static final Identifier ШАХТА_ВСКРЫЛ = McFriend.id("mine_ore_opened");
   public static final Identifier ШАХТА_ЗАМЕТИЛ = McFriend.id("mine_ore_seen");
   public static final Identifier ШАХТА_СЛЫШУ_БОЮСЬ = McFriend.id("mine_heard_scared");
   public static final Identifier ШАХТА_СЛЫШУ_НЕ_БОЮСЬ = McFriend.id("mine_heard_brave");
   public static final Identifier ШАХТА_ОТДАЮ = McFriend.id("mine_ore_return");
   public static final Identifier ШАХТА_ПРИМЕТА = McFriend.id("mine_danger_signs");
   public static final Identifier ШАХТА_ПЫШНАЯ = McFriend.id("mine_lush_first");
   public static final Identifier ШАХТА_ЯГОДЫ_ЧТО = McFriend.id("mine_berries_ask");
   public static final Identifier ШАХТА_ЯГОДЫ_СЪЕЛ = McFriend.id("mine_berries_ate");
   public static final Identifier ШАХТА_КАРСТОВАЯ = McFriend.id("mine_dripstone_first");
   public static final Identifier ШАХТА_ВСПОМНИЛ = McFriend.id("mine_first_meet_recall");
   public static final Identifier ШАХТА_ПРОСИТСЯ = McFriend.id("mine_ask_along");
   public static final Identifier ШАХТА_ПОШЛИ = McFriend.id("mine_ask_yes");
   public static final Identifier ШАХТА_НЕ_ВЗЯЛ = McFriend.id("mine_ask_no");
   public static final Identifier ШАХТА_ДНЁМ_ПРОСИТСЯ = McFriend.id("ask_mine_day");
   public static final Identifier ШАХТА_ДНЁМ_ПОШЛИ = McFriend.id("ask_mine_day_yes");
   public static final Identifier ШАХТА_ДНЁМ_НЕТ = McFriend.id("ask_mine_day_no");
   public static final Identifier БОЙ_ПРОСИТСЯ_НОЧЬЮ = McFriend.id("ask_fight_night");
   public static final Identifier БОЙ_ХОТЕЛ_ДРАТЬСЯ = McFriend.id("ask_bed_wanted");
   public static final Identifier ДОЛГИЙ_ПУТЬ = McFriend.id("follow_long_way");
   public static final Identifier ДОЛГИЙ_БЕГ = McFriend.id("follow_run_long");
   public static final Identifier ШАХТА_ЗАБРОШЕННАЯ = McFriend.id("mine_mineshaft_first");
   public static final Identifier ШАХТА_ТЕЛЕЖКА = McFriend.id("mine_cart_chest");
   public static final Identifier ШАХТА_ПАУТИНА = McFriend.id("mine_web_stuck");
   public static final Identifier ШАХТА_РЕЛЬСЫ = McFriend.id("mine_rails");
   public static final Identifier ШАХТА_СПАВНЕР_ПАУКОВ = McFriend.id("mine_spawner_spiders");
   public static final Identifier ШАХТА_ТЕМНИЦА = McFriend.id("mine_dungeon_after");
   public static final Identifier ШАХТА_СПАВНЕР = McFriend.id("mine_dungeon_spawner");
   public static final Identifier ШАХТА_СПАВНЕР_СЛОМАН = McFriend.id("mine_spawner_broken");
   public static final Identifier ШАХТА_ФАКЕЛ = McFriend.id("mine_spawner_torch");
   public static final Identifier ШАХТА_КРЕПОСТЬ = McFriend.id("mine_stronghold_first");
   public static final Identifier ШАХТА_БИБЛИОТЕКА = McFriend.id("mine_library");
   public static final Identifier ШАХТА_РАМКА = McFriend.id("mine_end_portal_room");
   public static final Identifier ШАХТА_ЧЕШУЙНИЦА = McFriend.id("mine_silverfish");
   public static final Identifier ШАХТА_ПОРТАЛ_КРАЙ = McFriend.id("mine_end_portal_open");
   public static final Identifier ШАХТА_ГОРОД = McFriend.id("mine_ancient_city_first");
   public static final Identifier ШАХТА_КРИКУН = McFriend.id("mine_shrieker");
   public static final Identifier ШАХТА_ВАРДЕН = McFriend.id("mine_warden");
   public static final Identifier ШАХТА_ЗАЛЫ = McFriend.id("mine_trial_first");
   public static final Identifier ШАХТА_ИСПЫТАНИЕ = McFriend.id("mine_trial_start");
   public static final Identifier ШАХТА_БРИЗ = McFriend.id("mine_breeze_first");
   public static final Identifier ШАХТА_ХРАНИЛИЩЕ = McFriend.id("mine_vault_open");
   public static final Identifier ШАХТА_РАЗРУШЕННЫЙ_ПОРТАЛ = McFriend.id("mine_ruined_portal");
   public static final Identifier ШАХТА_ПОРТАЛ_АД = McFriend.id("mine_nether_portal_lit");
   public static final Identifier ШАХТА_ТЬМА = McFriend.id("mine_deep_dark_first");
   public static final Identifier ШАХТА_ЖЕОДА = McFriend.id("mine_geode_first");
   public static final Identifier ШАХТА_ЖЕОДА_ИГРАЕТ = McFriend.id("mine_geode_play");
   public static final Identifier ШАХТА_КОСТИ = McFriend.id("mine_fossil_first");
   public static final Identifier ШАХТА_КАНЬОН = McFriend.id("mine_canyon_first");
   public static final Identifier ШАХТА_КАНЬОН_ЛАВА = McFriend.id("mine_canyon_lava");
   public static final Identifier ШАХТА_ОГРОМНАЯ = McFriend.id("mine_huge_cave_first");
   public static final Identifier ШАХТА_СЛИЗЕНЬ = McFriend.id("mine_slime_first");
   public static final Identifier ШАХТА_ВЕРНУЛСЯ = McFriend.id("mine_nether_return");
   public static final Identifier ШАХТА_ДРАКОН = McFriend.id("mine_end_dragon_won");
   public static final Identifier ГОРИТ = McFriend.id("on_fire");
   public static final Identifier ШАХТА_НАУЧИЛСЯ = McFriend.id("mine_pickaxe_learned");
   public static final Identifier ШАХТА_ПЕРВЫЙ_УГОЛЬ = McFriend.id("mine_first_coal");
   public static final Identifier ШАХТА_ПЕРВОЕ_ЖЕЛЕЗО = McFriend.id("mine_first_iron");
   public static final Identifier ШАХТА_ПЕРВЫЙ_ЛАЗУРИТ = McFriend.id("mine_first_lapis");
   public static final Identifier ШАХТА_ПЕРВОЕ_ЗОЛОТО = McFriend.id("mine_first_gold");
   public static final Identifier ШАХТА_ПЕРВАЯ_КРАСНАЯ = McFriend.id("mine_first_redstone");
   public static final Identifier ШАХТА_ПЕРВЫЙ_АЛМАЗ = McFriend.id("mine_first_diamond");
   public static final Identifier ШАХТА_ПЕРВЫЙ_ИЗУМРУД = McFriend.id("mine_first_emerald");
   public static final Identifier ШАХТА_ОТДАЛ_РУДУ = McFriend.id("mine_ore_give");
   public static final Identifier САМ_В_ШАХТУ_ИДУ = McFriend.id("mine_solo_go");
   public static final Identifier САМ_В_ШАХТУ_ПОСЛЕ_ДОЖДЯ = McFriend.id("mine_solo_rain");
   public static final Identifier САМ_В_ШАХТУ_ТЫ_ПРИШЁЛ = McFriend.id("mine_solo_guest");
   public static final Identifier САМ_В_ШАХТУ_Я_С_ТОБОЙ = McFriend.id("mine_solo_with_you");
   public static final Identifier ШАХТА_КИРКА_ТРЕЩИТ = McFriend.id("mine_old_pickaxe_worn");
   public static final Identifier ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ = McFriend.id("mine_old_pickaxe_broke");
   public static final Identifier ШАХТА_ДАЙ_КИРКУ = McFriend.id("mine_pickaxe_ask");
   public static final Identifier ШАХТА_КИРКА_ВСЁ = McFriend.id("mine_pickaxe_broke");
   public static final Identifier ШАХТА_НЕ_ВЗЯТЬ = McFriend.id("mine_ore_cant_pickaxe");
   public static final Identifier ШАХТА_ЛАВА_ЗА = McFriend.id("mine_ore_lava_behind");
   public static final Identifier ШАХТА_ЛАВА_У = McFriend.id("mine_ore_lava_near");
   public static final Identifier ШАХТА_УСТАЛ = McFriend.id("mine_tired_stop");
   public static final Identifier ШАХТА_БЕЗ_СИЛ = McFriend.id("mine_exhausted_home");
   public static final Identifier СОН_НЕТ_ВТОРОЙ = McFriend.id("sleep_no_bed_near_you");
   public static final Identifier СОН_ТЫ_ПОСТАВИЛ = McFriend.id("sleep_bed_you_placed");
   public static final Identifier СОН_ОДИН_ДАЛЕКО = McFriend.id("sleep_woke_alone_far");
   public static final Identifier СОН_ТЫ_НЕДАЛЕКО = McFriend.id("sleep_woke_you_near");
   public static final Identifier СОН_ТЫ_ТУТ = McFriend.id("sleep_woke_you_here");
   public static final Set<Identifier> ШАХТА_МЕСТА = Set.of(
      ШАХТА_ЗАБРОШЕННАЯ,
      ШАХТА_ТЕЛЕЖКА,
      ШАХТА_ПАУТИНА,
      ШАХТА_РЕЛЬСЫ,
      ШАХТА_СПАВНЕР_ПАУКОВ,
      ШАХТА_ТЕМНИЦА,
      ШАХТА_СПАВНЕР,
      ШАХТА_СПАВНЕР_СЛОМАН,
      ШАХТА_ФАКЕЛ,
      ШАХТА_КРЕПОСТЬ,
      ШАХТА_БИБЛИОТЕКА,
      ШАХТА_РАМКА,
      ШАХТА_ЧЕШУЙНИЦА,
      ШАХТА_ПОРТАЛ_КРАЙ,
      ШАХТА_ГОРОД,
      ШАХТА_КРИКУН,
      ШАХТА_ВАРДЕН,
      ШАХТА_ЗАЛЫ,
      ШАХТА_ИСПЫТАНИЕ,
      ШАХТА_БРИЗ,
      ШАХТА_ХРАНИЛИЩЕ,
      ШАХТА_РАЗРУШЕННЫЙ_ПОРТАЛ,
      ШАХТА_ПОРТАЛ_АД,
      ШАХТА_ТЬМА,
      ШАХТА_ЖЕОДА,
      ШАХТА_ЖЕОДА_ИГРАЕТ,
      ШАХТА_КОСТИ,
      ШАХТА_КАНЬОН,
      ШАХТА_КАНЬОН_ЛАВА,
      ШАХТА_ОГРОМНАЯ,
      ШАХТА_СЛИЗЕНЬ,
      ШАХТА_ВЕРНУЛСЯ,
      ШАХТА_ДРАКОН
   );
   public static final Set<Identifier> ШАХТА = вместе(
      ШАХТА_МЕСТА,
      ШАХТА_ВСКРЫЛ,
      ШАХТА_ЗАМЕТИЛ,
      ШАХТА_СЛЫШУ_БОЮСЬ,
      ШАХТА_СЛЫШУ_НЕ_БОЮСЬ,
      ШАХТА_ОТДАЮ,
      ШАХТА_ПРИМЕТА,
      ШАХТА_ПЫШНАЯ,
      ШАХТА_ЯГОДЫ_ЧТО,
      ШАХТА_ЯГОДЫ_СЪЕЛ,
      ШАХТА_КАРСТОВАЯ,
      ШАХТА_ВСПОМНИЛ,
      ШАХТА_ПРОСИТСЯ,
      ШАХТА_ПОШЛИ,
      ШАХТА_НЕ_ВЗЯЛ,
      ШАХТА_ДНЁМ_ПРОСИТСЯ,
      ШАХТА_ДНЁМ_ПОШЛИ,
      ШАХТА_ДНЁМ_НЕТ,
      ШАХТА_ПЕРВОЕ_ЖЕЛЕЗО,
      ШАХТА_ПЕРВЫЙ_ЛАЗУРИТ,
      ШАХТА_ПЕРВОЕ_ЗОЛОТО,
      ШАХТА_ПЕРВАЯ_КРАСНАЯ,
      ШАХТА_ПЕРВЫЙ_АЛМАЗ,
      ШАХТА_ПЕРВЫЙ_ИЗУМРУД,
      ШАХТА_НАУЧИЛСЯ,
      ШАХТА_ПЕРВЫЙ_УГОЛЬ,
      ШАХТА_ОТДАЛ_РУДУ,
      САМ_В_ШАХТУ_ИДУ,
      САМ_В_ШАХТУ_ПОСЛЕ_ДОЖДЯ,
      САМ_В_ШАХТУ_ТЫ_ПРИШЁЛ,
      САМ_В_ШАХТУ_Я_С_ТОБОЙ,
      ШАХТА_КИРКА_ТРЕЩИТ,
      ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ,
      ШАХТА_ДАЙ_КИРКУ,
      ШАХТА_КИРКА_ВСЁ,
      ШАХТА_НЕ_ВЗЯТЬ,
      ШАХТА_ЛАВА_ЗА,
      ШАХТА_ЛАВА_У,
      ШАХТА_УСТАЛ,
      ШАХТА_БЕЗ_СИЛ,
      СОН_НЕТ_ВТОРОЙ,
      СОН_ТЫ_ПОСТАВИЛ,
      СОН_ОДИН_ДАЛЕКО,
      СОН_ТЫ_НЕДАЛЕКО,
      СОН_ТЫ_ТУТ
   );
   public static final Identifier БОЙ_ДАЙ = McFriend.id("fight_gear_ask");
   public static final Identifier БОЙ_КУЛАКАМИ = McFriend.id("fight_gear_fists");
   public static final Identifier БОЙ_СЛОМАЛОСЬ = McFriend.id("fight_gear_broke");
   public static final Identifier БОЙ_СТРЕЛ_НЕТ = McFriend.id("fight_arrows_out");
   public static final Identifier БОЙ_МИМО = McFriend.id("fight_dodge");
   public static final Identifier БОЙ_В_ЩИТ = McFriend.id("fight_shield_arrow");
   public static final Identifier БОЙ_КРИПЕР_ОТСКОК = McFriend.id("fight_creeper_hop");
   public static final Identifier БОЙ_КРИПЕР_ЦЕЛ = McFriend.id("fight_creeper_safe");
   public static final Identifier БОЙ_КРИПЕР_ЗАДЕЛО = McFriend.id("fight_creeper_hurt");
   public static final Identifier БОЙ_КРИПЕР_ЩИТ = McFriend.id("fight_creeper_pit");
   public static final Identifier БОЙ_БРОСИЛ = McFriend.id("foe_escort_left");
   public static final Identifier БОЙ_С_ТОБОЙ_СНОВА = McFriend.id("foe_with_you_again");
   public static final Identifier БОЙ_ДАЛЬШЕ_САМ = McFriend.id("foe_escort_self");
   public static final Identifier БОЙ_ИЗ_НОРЫ_ДОМОЙ = McFriend.id("foe_burrow_self");
   public static final Identifier БОЙ_Я_ТУТ = McFriend.id("foe_burrow_here");
   public static final Identifier БОЙ_ОН_ТУТ = McFriend.id("foe_burrow_still");
   public static final Identifier БОЙ_НЕ_УХОДИ = McFriend.id("foe_burrow_dontgo");
   public static final Identifier БОЙ_ВЫЛЕЗ = McFriend.id("foe_burrow_out");
   public static final Identifier БОЙ_КОРОБКА = McFriend.id("foe_box");
   public static final Identifier БОЙ_ДРУГОЕ = McFriend.id("fight_gear_more");
   public static final Set<Identifier> БОЙ = Set.of(
      БОЙ_ЗАМЕТИЛ,
      БОЙ_К_ТЕБЕ,
      БОЙ_ЗА_СПИНОЙ,
      БОЙ_ДОМОЙ,
      БОЙ_СПАССЯ,
      БОЙ_СЗАДИ,
      БОЙ_ДЕРЖИСЬ,
      БОЙ_РАНЕН,
      БОЙ_НА_СТОЛБЕ,
      БОЙ_В_ДОМЕ,
      БОЙ_НОРА,
      БОЙ_КРИПЕР,
      БОЙ_НЕ_ЛЕЧЬ,
      БОЙ_ОПАСНО,
      БОЙ_ПРОВОДИ,
      БОЙ_НЕ_ПРОВОДИЛ,
      БОЙ_ПОШЛИ,
      БОЙ_ДОШЛИ,
      БОЙ_СТРЕЛЯЕТ,
      БОЙ_НЕ_ТУДА,
      БОЙ_ПО_ДОРОГЕ,
      БОЙ_УТРО,
      БОЙ_С_ТОБОЙ,
      БОЙ_ПРОВОДИ_СНОВА,
      БОЙ_БРОСИЛ,
      БОЙ_ДЕРУСЬ,
      БОЙ_ПОМОГАЮ,
      БОЙ_ПОБЕДИЛ,
      БОЙ_БРОСАЮ,
      БОЙ_ИЗВИНИ,
      БОЙ_ВЗЯЛ,
      БОЙ_НЕ_УМЕЮ,
      БОЙ_ДАЙ,
      БОЙ_КУЛАКАМИ,
      БОЙ_СЛОМАЛОСЬ,
      БОЙ_С_ТОБОЙ_СНОВА,
      БОЙ_ДАЛЬШЕ_САМ,
      БОЙ_ИЗ_НОРЫ_ДОМОЙ,
      БОЙ_Я_ТУТ,
      БОЙ_ОН_ТУТ,
      БОЙ_НЕ_УХОДИ,
      БОЙ_ВЫЛЕЗ,
      БОЙ_КОРОБКА,
      БОЙ_ДРУГОЕ,
      БОЙ_СТРЕЛ_НЕТ,
      БОЙ_МИМО,
      БОЙ_В_ЩИТ,
      БОЙ_КРИПЕР_ОТСКОК,
      БОЙ_КРИПЕР_ЦЕЛ,
      БОЙ_КРИПЕР_ЗАДЕЛО,
      БОЙ_КРИПЕР_ЩИТ
   );
   public static final List<String> ЦВЕТЫ_ОБЫЧНЫЕ = List.of(
      "dandelion",
      "poppy",
      "blue_orchid",
      "allium",
      "azure_bluet",
      "red_tulip",
      "orange_tulip",
      "white_tulip",
      "pink_tulip",
      "oxeye_daisy",
      "cornflower",
      "lily_of_the_valley",
      "sunflower",
      "lilac",
      "peony",
      "rose_bush"
   );
   public static final List<String> ЦВЕТЫ_ОСОБЫЕ = List.of("wither_rose", "torchflower", "pitcher_plant");
   public static final Identifier ЦВЕТЫ_РАЗНЫЕ = McFriend.id("flower_many");
   public static final Set<Identifier> ЦВЕТЫ = цветы();
   public static final Identifier ЕДА_ПРОСИТ = McFriend.id("hunger_ask");
   public static final Identifier ЕДА_НАПОМНИТЬ = McFriend.id("hunger_remind");
   public static final Identifier ЕДА_СПАСИБО = McFriend.id("hunger_thanks");
   public static final Identifier ЕДА_НЕ_ЕДА = McFriend.id("hunger_not_food");
   public static final Identifier ЕДА_НУ_ЛАДНО = McFriend.id("hunger_never_mind");
   public static final Identifier ЕДА_СХОЖУ = McFriend.id("hunger_go");
   public static final Identifier ЕДА_ПОЕЛ = McFriend.id("hunger_back");
   public static final Identifier ЕДА_МОЁ = McFriend.id("hunger_mine");
   public static final Identifier ЕДА_МОЁ_СПАСИБО = McFriend.id("hunger_mine_thanks");
   public static final Identifier ЕДА_МОЁ_НЕТ = McFriend.id("hunger_mine_no");
   public static final Identifier ДОБЫЧА_ЗЛЮСЬ = McFriend.id("hunger_mine_refuse");
   public static final Identifier ДОБЫЧА_ДРОВА_ЗЛЮСЬ = McFriend.id("hunger_mine_wood_refuse");
   public static final Identifier ЕДА_ОТДАЁТ_СВОЮ = McFriend.id("hunger_give_own");
   public static final Identifier ЕДА_ОХОТА = McFriend.id("hunger_hunt");
   public static final Identifier ЕДА_ДОБЫЛ = McFriend.id("hunger_got");
   public static final Identifier ЕДА_СЫРОЕ = McFriend.id("hunger_raw");
   public static final Identifier ЕДА_ЛЕНЬ = McFriend.id("hunger_lazy_ask");
   public static final Identifier ЕДА_ОХОТА_НЕ_ВЫШЛА = McFriend.id("hunger_hunt_fail");
   public static final Identifier ЕДА_ЗВЕРЬ_В_ВОДЕ = McFriend.id("hunger_animal_water");
   public static final Identifier ЕДА_МЯСО_В_ВОДЕ = McFriend.id("hunger_meat_water");
   public static final Identifier ЕДА_НЕ_ДОСТАТЬ_КОРОВУ = McFriend.id("hunger_cant_reach_cow");
   public static final Identifier ЕДА_НЕ_ДОСТАТЬ_СВИНЬЮ = McFriend.id("hunger_cant_reach_pig");
   public static final Identifier ЕДА_НЕ_ДОСТАТЬ_ОВЦУ = McFriend.id("hunger_cant_reach_sheep");
   public static final Identifier ЕДА_НЕ_ДОСТАТЬ_КУРИЦУ = McFriend.id("hunger_cant_reach_chicken");
   public static final Identifier ЕДА_ЗАМЕТИЛ = McFriend.id("hunger_spotted");
   public static final Identifier ЕДА_ОБОШЁЛ = McFriend.id("hunger_around_empty");
   public static final Identifier ЕДА_ДОМОЙ = McFriend.id("hunger_go_home");
   public static final Identifier ЕДА_ПРИШЁЛ = McFriend.id("hunger_came_to_you");
   public static final Identifier ЕДА_УБЕЖАЛ = McFriend.id("hunger_escaped");
   public static final Identifier НАЙДИ_ИДУ = McFriend.id("hunger_fetch_ok");
   public static final Identifier НАЙДИ_ДОЖДЬ = McFriend.id("hunger_fetch_rain");
   public static final Identifier НАЙДИ_УСТАЛ = McFriend.id("hunger_fetch_tired");
   public static final Identifier НАЙДИ_ПОД_ЗЕМЛЁЙ = McFriend.id("hunger_fetch_underground");
   public static final Identifier НАЙДИ_ДЕРЖИ = McFriend.id("hunger_fetch_give");
   public static final Identifier НАЙДИ_НИЧЕГО = McFriend.id("hunger_fetch_none");
   public static final Identifier НАЙДИ_СЪЕЛ = McFriend.id("hunger_fetch_eat_own");
   public static final Identifier НАЙДИ_НАШЁЛ_ТЕБЯ = McFriend.id("hunger_fetch_found_you");
   public static final Identifier НАЙДИ_ПОЛНЫЙ = McFriend.id("hunger_fetch_full");
   public static final Identifier НАЙДИ_ЗЛЮСЬ_УДАРЫ = McFriend.id("hunger_fetch_refuse_hit");
   public static final Identifier НАЙДИ_ЗЛЮСЬ_СТЕНА = McFriend.id("hunger_fetch_refuse_wall");
   public static final Identifier НАЙДИ_ЗЛЮСЬ_ДОБЫЧА = McFriend.id("hunger_fetch_refuse_loot");
   public static final Identifier НАЙДИ_ЗЛЮСЬ_ВОДА = McFriend.id("hunger_fetch_refuse_push");
   public static final Identifier НАЙДИ_ЗА_МНОЙ_ДЕРЖИ = McFriend.id("hunger_fetch_follow_give");
   public static final Identifier НАЙДИ_ЗА_МНОЙ_ПУСТО = McFriend.id("hunger_fetch_follow_empty");
   public static final Identifier ЕДА_БУРЧИТ = McFriend.id("hunger_follow_grumble");
   public static final Identifier ЕДА_ТЫ_ЕШЬ = McFriend.id("hunger_you_eat");
   public static final Identifier ЕДА_ЖДАЛ = McFriend.id("hunger_long_waited");
   public static final Identifier ЕДА_ЖИТЕЛЬ = McFriend.id("hunger_village_house");
   public static final Identifier ЕДА_ЗОЛОТО = McFriend.id("hunger_golden_given");
   public static final Identifier ЕДА_ЗОЛОТО_СЪЕЛ = McFriend.id("hunger_golden_eaten");
   public static final Identifier ЕДА_БЕЗ_ПРОСЬБЫ = McFriend.id("hunger_unasked_thanks");
   public static final Identifier ЕДА_БЕЗ_ПРОСЬБЫ_МНОГО = McFriend.id("hunger_unasked_plenty");
   public static final Identifier ЕДА_ЗОЛОТО_ВМЕСТО = McFriend.id("hunger_golden_instead");
   // Реакции на игрока (task/РеакцииИгрока): ранен, при смерти, возродился, вернулся после долгого отсутствия,
   // строит и копает рядом, бьёт мирного зверя, подарил непонятную вещь.
   public static final Identifier ИГРОК_РАНЕН = McFriend.id("player_hurt");
   public static final Identifier ИГРОК_ПРИ_СМЕРТИ = McFriend.id("player_low_hp");
   public static final Identifier ИГРОК_ВОЗРОДИЛСЯ = McFriend.id("player_respawn");
   public static final Identifier ИГРОК_ДАВНО_НЕ_БЫЛ = McFriend.id("player_back_long");
   public static final Identifier ИГРОК_СТРОИТ = McFriend.id("player_build");
   public static final Identifier ИГРОК_КОПАЕТ = McFriend.id("player_dig");
   public static final Identifier ИГРОК_БЬЁТ_ЗВЕРЯ = McFriend.id("player_hit_animal");
   public static final Identifier ПОДАРОК_НЕПОНЯТНЫЙ = McFriend.id("gift_unknown");
   /** Сколько тиков молчать после реакции на игрока (Said.срок) — каждая не чаще раза в несколько минут. */
   public static final Map<Identifier, Long> ИГРОК_СРОК = Map.of(
      ИГРОК_РАНЕН, 6000L,
      ИГРОК_ПРИ_СМЕРТИ, 6000L,
      ИГРОК_ВОЗРОДИЛСЯ, 3600L,
      ИГРОК_ДАВНО_НЕ_БЫЛ, 12000L,
      ИГРОК_СТРОИТ, 12000L,
      ИГРОК_КОПАЕТ, 12000L,
      ИГРОК_БЬЁТ_ЗВЕРЯ, 6000L,
      ПОДАРОК_НЕПОНЯТНЫЙ, 3600L
   );
   public static final Set<Identifier> НАЙДИ = Set.of(
      НАЙДИ_ИДУ,
      НАЙДИ_ДОЖДЬ,
      НАЙДИ_УСТАЛ,
      НАЙДИ_ПОД_ЗЕМЛЁЙ,
      НАЙДИ_ЗЛЮСЬ_УДАРЫ,
      НАЙДИ_ЗЛЮСЬ_СТЕНА,
      НАЙДИ_ЗЛЮСЬ_ДОБЫЧА,
      НАЙДИ_ЗЛЮСЬ_ВОДА,
      НАЙДИ_ЗЛЮСЬ_ПЕЧКА,
      НАЙДИ_ЗА_МНОЙ_ДЕРЖИ,
      НАЙДИ_ЗА_МНОЙ_ПУСТО
   );
   public static final Set<Identifier> ЕДА = Set.of(
      ЕДА_ПРОСИТ, ЕДА_НАПОМНИТЬ, ЕДА_СПАСИБО, ЕДА_НЕ_ЕДА, ЕДА_НУ_ЛАДНО, ЕДА_СХОЖУ, ЕДА_ПОЕЛ, ЕДА_МОЁ, ЕДА_МОЁ_СПАСИБО, ЕДА_МОЁ_НЕТ
   );
   private static final List<Identifier> НЕ_ЗВЕРИ = List.of(
      МЫСЛЬ,
      ЖЕЛЕЗО_ДАЙ,
      ЖЕЛЕЗО_СПАСИБО,
      ЖЕЛЕЗО_БЕЗ_ПРОСЬБЫ,
      ПЕЧКА_ГДЕ,
      ПЕЧКА_ПОКАЖУ,
      ПЕЧКА_ГДЕ_ХОЧЕШЬ,
      ПЕЧКА_ПОСТАВИЛ,
      ПЕЧКА_КАМЕНЬ_ДАЙ,
      ПЕЧКА_КАМЕНЬ_СПАСИБО,
      ПЕЧКА_КАМЕНЬ_МАЛО,
      ПЕЧКА_ЖДЁТ,
      ПЕЧКА_ВЕРНИ_СЛИТКИ,
      ПЕЧКА_ВЕРНИ_РУДУ,
      ПЕЧКА_ВЕРНИ_ТОПЛИВО,
      ПЕЧКА_ТОПЛИВО,
      ПЕЧКА_ВЕРНУЛ,
      ПЕЧКА_ЗЛЮСЬ,
      ПЕЧКА_ДРОВА_ЗЛЮСЬ,
      НАЙДИ_ЗЛЮСЬ_ПЕЧКА,
      ПЕЧКА_СЛОМАЛ,
      ШАХТА_ОСТАВИЛ_СЕБЕ,
      ЖЕЛЕЗО_СДЕЛАЛ,
      ДРОВА_ТЫ_ЗАБРАЛ,
      ЗАМУРОВАН_УКРЫТИЕ,
      ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ,
      ЗАМУРОВАН_УХОЖУ,
      ВОДА_СТОЛКНУЛ,
      ВОДА_ЗЛЮСЬ,
      ВОДА_ДРОВА_ЗЛЮСЬ,
      ЦЕННОЕ,
      НАЙДИ_ЗЛЮСЬ_ВОДА,
      НАЙДИ_ЗА_МНОЙ_ДЕРЖИ,
      НАЙДИ_ЗА_МНОЙ_ПУСТО,
      СОЛНЦЕ,
      ЛУНА,
      УСТАВИЛСЯ,
      ВЗРЫВ,
      МОЛНИЯ,
      СПРЯТАЛСЯ,
      КРОВАТЬ,
      ФИТИЛЬ,
      ПОСЛЕ_ФИТИЛЯ,
      ПЕРЕД_ВОДОЙ,
      ПЛЮХ,
      ВЫЛЕЗ,
      ДОМ_НАЧАЛ,
      ДОМ_ПОЧТИ,
      ДОМ_СТАЛ,
      ДОЖДЬ_НАЧАЛСЯ,
      ДОЖДЬ_БЕЖИТ,
      ДОЖДЬ_УКРЫЛСЯ,
      ДОЖДЬ_ДОМА,
      ДОЖДЬ_НЕГДЕ,
      ДОЖДЬ_ЖДЁТ,
      ДОЖДЬ_КОНЧИЛСЯ,
      СНЕГ,
      ГРОЗА_НАЧАЛАСЬ,
      ЗАКАТ,
      РАССВЕТ,
      ПОЛНОЛУНИЕ,
      НОВОЛУНИЕ,
      СПОКОЙНОЙ_НОЧИ,
      ЖИТЕЛЬ_В_КРОВАТИ,
      ЖИТЕЛЬ_В_ЧУЖОЙ,
      ВСТАЛ_ЗА_ТОБОЙ,
      УСТАЛ,
      ЖДУ_НОЧИ,
      БЕЗ_СИЛ,
      НЕ_ПОЙДУ,
      ОЧНУЛСЯ,
      РАЗБУДИЛ,
      СПЛЮ_ДНЁМ,
      НЕТ_КРОВАТИ,
      НЕТ_ДОМА,
      СПАТЬ_ПОД_ДОЖДЁМ,
      УДАРИЛИ_СОННОГО,
      В_ВОДЕ_БЕЗ_СИЛ,
      КРОВАТЬ_СЛОМАЛИ,
      МОКНУ,
      МОКНУ_БЕЗ_СИЛ,
      ГРОЗА_ДНЁМ,
      ПАДАЮ,
      КРОВАТЬ_ЗАНЯЛ,
      УСТУПИЛ,
      ИДУ_ЗА_ТОБОЙ,
      ЗА_МНОЙ_ХВАТИТ,
      ШАХТА_НЕ_ПОЛЕЗУ,
      ШАХТА_ДОМОЙ,
      ШАХТА_ВЫШЕЛ,
      УСТАЛ_ЗА_ТОБОЙ,
      ДАЛ_СДАЧИ,
      ЗЛЮСЬ,
      ЗАМУРОВАН_ЗЛЮСЬ,
      ЗАМУРОВАН_ДРОВА_ЗЛЮСЬ,
      ДОБЫЧА_ЗЛЮСЬ,
      ДОБЫЧА_ДРОВА_ЗЛЮСЬ,
      ЕДА_ОТДАЁТ_СВОЮ,
      ЕДА_ОХОТА,
      ЕДА_ДОБЫЛ,
      ЕДА_СЫРОЕ,
      ЕДА_ЛЕНЬ,
      ЕДА_ОХОТА_НЕ_ВЫШЛА,
      ЕДА_ЗВЕРЬ_В_ВОДЕ,
      ЕДА_МЯСО_В_ВОДЕ,
      ЕДА_НЕ_ДОСТАТЬ_КОРОВУ,
      ЕДА_НЕ_ДОСТАТЬ_СВИНЬЮ,
      ЕДА_НЕ_ДОСТАТЬ_ОВЦУ,
      ЕДА_НЕ_ДОСТАТЬ_КУРИЦУ,
      ЕДА_ЗАМЕТИЛ,
      ЕДА_ОБОШЁЛ,
      ЕДА_ДОМОЙ,
      ЕДА_ПРИШЁЛ,
      ЕДА_УБЕЖАЛ,
      НАЙДИ_ИДУ,
      НАЙДИ_ДОЖДЬ,
      НАЙДИ_УСТАЛ,
      НАЙДИ_ПОД_ЗЕМЛЁЙ,
      НАЙДИ_ДЕРЖИ,
      НАЙДИ_НИЧЕГО,
      НАЙДИ_СЪЕЛ,
      НАЙДИ_НАШЁЛ_ТЕБЯ,
      НАЙДИ_ПОЛНЫЙ,
      НАЙДИ_ЗЛЮСЬ_УДАРЫ,
      НАЙДИ_ЗЛЮСЬ_СТЕНА,
      НАЙДИ_ЗЛЮСЬ_ДОБЫЧА,
      ЕДА_БУРЧИТ,
      ЕДА_ТЫ_ЕШЬ,
      ЕДА_ЖДАЛ,
      ЕДА_ЖИТЕЛЬ,
      ЕДА_ЗОЛОТО,
      ЕДА_ЗОЛОТО_СЪЕЛ,
      ЕДА_БЕЗ_ПРОСЬБЫ,
      ЕДА_БЕЗ_ПРОСЬБЫ_МНОГО,
      ЕДА_ЗОЛОТО_ВМЕСТО,
      НЕ_ДОГНАЛ,
      ОТСТАЛ,
      НОВАЯ_КРОВАТЬ,
      КРОВАТЬ_СМЕНИЛАСЬ_В_ПУТИ,
      КРОВАТЬ_УЖЕ_НЕ_МОЯ,
      КРОВАТЬ_НЕ_ПРОЙТИ,
      ИДУ_СПАТЬ,
      УТРО,
      НЕ_ВЫСПАЛСЯ,
      ПРОМОК_ВО_СНЕ,
      ДВОЙНАЯ,
      НЕСУ_КРОВАТЬ,
      НЕСУ_А_ТЫ_ЗОВЁШЬ,
      ДРОВА_ИДУ,
      ДРОВА_НЕТ_ТОПОРА,
      ДРОВА_ВЗЯЛ_ТОПОР,
      ДРОВА_СПАСИБО_А_ТОПОР,
      ДРОВА_РУКАМИ,
      ДРОВА_ДРУГАЯ_ПОРОДА,
      ДРОВА_МОЖНО_ТВОЁ,
      ДРОВА_МОЖНО,
      ДРОВА_НЕЛЬЗЯ,
      ДРОВА_ДЕРЖИ,
      ДРОВА_ЯБЛОКО,
      ДРОВА_В_СУНДУКЕ,
      ДРОВА_ИЗ_СУНДУКА,
      ДРОВА_ПРИ_ВСТРЕЧЕ,
      ДРОВА_ИЩУ_ДАЛЬШЕ,
      ДРОВА_НЕ_НАШЁЛ,
      ДРОВА_ТОПОР_СЛОМАЛСЯ,
      ДРОВА_БЕЗ_СИЛ,
      ДРОВА_УСТАЛ,
      ДРОВА_ВЫСПАЛСЯ,
      ДРОВА_ДОЖДЬ,
      ДРОВА_ДОЖДЬ_ПОШЁЛ,
      ДРОВА_ПРЯЧУСЬ,
      ДРОВА_УКРЫТИЕ_ДЕРЖИ,
      ДРОВА_ДОЖДЬ_ДЕРЖИ,
      ДРОВА_НОЧЬЮ,
      ДРОВА_ПОМОГУ,
      ДРОВА_БЕРУСЬ_РЯДОМ,
      ДРОВА_ПОМОГ_ДЕРЖИ,
      ДРОВА_ЗЛЮСЬ,
      ДРОВА_НЕ_ПОДНЯЛ,
      ДРОВА_УЖЕ,
      ДРОВА_ДОРУБЛЮ,
      ДРОВА_ХВАТИТ,
      ДРОВА_УЖЕ_ПОМОГАЮ,
      ДРОВА_ОТДАМ_СНОВА,
      ДРОВА_БРОСАЮ_СНИЗУ,
      ДРОВА_БРОСАЮ_ОТСЮДА,
      ДРОВА_СПУСКАЙСЯ,
      ДРОВА_МЕСТО_ЕСТЬ,
      ДРОВА_ЕЩЁ_А_В_СУНДУКЕ,
      ДРОВА_БОЛЬШЕ_НЕТ,
      ДРОВА_НЕ_УМЕЮ,
      ДРОВА_ПОДОЖДУ,
      ДРОВА_ДЕРЕВЬЕВ_НЕТ,
      ДРОВА_ДАЛЕКО,
      ДРОВА_ТЫ_УБЕЖАЛ,
      ДРОВА_ТЫ_УШЁЛ,
      ДРОВА_НЕ_УСПЕЛ,
      ЗАМУРОВАН_ЗАЧЕМ,
      ЗАМУРОВАН_ЛОМАЮ,
      БОЙ_ЗАМЕТИЛ,
      БОЙ_К_ТЕБЕ,
      БОЙ_ЗА_СПИНОЙ,
      БОЙ_ДОМОЙ,
      БОЙ_СПАССЯ,
      БОЙ_СЗАДИ,
      БОЙ_ДЕРЖИСЬ,
      БОЙ_РАНЕН,
      БОЙ_НА_СТОЛБЕ,
      БОЙ_В_ДОМЕ,
      БОЙ_НОРА,
      БОЙ_КРИПЕР,
      БОЙ_НЕ_ЛЕЧЬ,
      БОЙ_ОПАСНО,
      БОЙ_ПРОВОДИ,
      БОЙ_НЕ_ПРОВОДИЛ,
      БОЙ_ПОШЛИ,
      БОЙ_ДОШЛИ,
      БОЙ_СТРЕЛЯЕТ,
      БОЙ_НЕ_ТУДА,
      БОЙ_ПО_ДОРОГЕ,
      БОЙ_УТРО,
      БОЙ_С_ТОБОЙ,
      БОЙ_ПРОВОДИ_СНОВА,
      БОЙ_БРОСИЛ,
      БОЙ_ДЕРУСЬ,
      БОЙ_ПОМОГАЮ,
      БОЙ_ПОБЕДИЛ,
      БОЙ_БРОСАЮ,
      БОЙ_ИЗВИНИ,
      БОЙ_ВЗЯЛ,
      БОЙ_НЕ_УМЕЮ,
      БОЙ_ДАЙ,
      БОЙ_КУЛАКАМИ,
      БОЙ_СЛОМАЛОСЬ,
      БОЙ_С_ТОБОЙ_СНОВА,
      БОЙ_ДАЛЬШЕ_САМ,
      БОЙ_ИЗ_НОРЫ_ДОМОЙ,
      БОЙ_Я_ТУТ,
      БОЙ_ОН_ТУТ,
      БОЙ_НЕ_УХОДИ,
      БОЙ_ВЫЛЕЗ,
      БОЙ_КОРОБКА,
      БОЙ_ДРУГОЕ,
      БОЙ_СТРЕЛ_НЕТ,
      БОЙ_МИМО,
      БОЙ_В_ЩИТ,
      БОЙ_КРИПЕР_ОТСКОК,
      БОЙ_КРИПЕР_ЦЕЛ,
      БОЙ_КРИПЕР_ЗАДЕЛО,
      БОЙ_КРИПЕР_ЩИТ,
      ЛОПАТА_НЕ_УМЕЮ,
      РЫБА_В_ДЕЛЕ,
      БЛОКИ_ИДУ,
      БЛОКИ_РЯДОМ,
      БЛОКИ_СПАСИБО,
      БЛОКИ_ПЕРЕЕХАЛ,
      БЛОКИ_УБЕЖАЛ,
      БЛОКИ_МНОГО,
      БЛОКИ_ДАЙ,
      САЖЕНЦЫ_ИДУ,
      РОЩА_ИДУ,
      САЖЕНЦЫ_СПАСИБО,
      САЖЕНЦЫ_МНОГО,
      ИНСТР_САМ_ТОПОР,
      ИНСТР_ТОПОР_В_ЛЕСУ,
      ИНСТР_СПАСИБО,
      ИНСТР_ДЕРЕВА_НЕТ,
      ИНСТР_СДЕЛАЛ,
      ИНСТР_ИДУ,
      ВЕРСТАК_ГДЕ,
      ВЕРСТАК_ПОКАЖУ,
      ВЕРСТАК_ГДЕ_ХОЧЕШЬ,
      ВЕРСТАК_ПОСТАВИЛ,
      КАМЕНЬ_ИДУ,
      КАМЕНЬ_РЯДОМ,
      КАМЕНЬ_УБЕЖАЛ,
      КАМЕНЬ_ДАЙ,
      КАМЕНЬ_СПАСИБО,
      КАМЕНЬ_КИРКА_ТУТ,
      КАМЕНЬ_СДЕЛАЛ,
      ШАХТА_ВСКРЫЛ,
      ШАХТА_ЗАМЕТИЛ,
      ШАХТА_СЛЫШУ_БОЮСЬ,
      ШАХТА_СЛЫШУ_НЕ_БОЮСЬ,
      ШАХТА_ОТДАЮ,
      ШАХТА_ПРИМЕТА,
      ШАХТА_ПЫШНАЯ,
      ШАХТА_ЯГОДЫ_ЧТО,
      ШАХТА_ЯГОДЫ_СЪЕЛ,
      ШАХТА_КАРСТОВАЯ,
      ШАХТА_ВСПОМНИЛ,
      ШАХТА_ПРОСИТСЯ,
      ШАХТА_ПОШЛИ,
      ШАХТА_НЕ_ВЗЯЛ,
      ШАХТА_ДНЁМ_ПРОСИТСЯ,
      ШАХТА_ДНЁМ_ПОШЛИ,
      ШАХТА_ДНЁМ_НЕТ,
      БОЙ_ПРОСИТСЯ_НОЧЬЮ,
      БОЙ_ХОТЕЛ_ДРАТЬСЯ,
      ДОЛГИЙ_ПУТЬ,
      ДОЛГИЙ_БЕГ,
      ШАХТА_ЗАБРОШЕННАЯ,
      ШАХТА_ТЕЛЕЖКА,
      ШАХТА_ПАУТИНА,
      ШАХТА_РЕЛЬСЫ,
      ШАХТА_СПАВНЕР_ПАУКОВ,
      ШАХТА_ТЕМНИЦА,
      ШАХТА_СПАВНЕР,
      ШАХТА_СПАВНЕР_СЛОМАН,
      ШАХТА_ФАКЕЛ,
      ШАХТА_КРЕПОСТЬ,
      ШАХТА_БИБЛИОТЕКА,
      ШАХТА_РАМКА,
      ШАХТА_ЧЕШУЙНИЦА,
      ШАХТА_ПОРТАЛ_КРАЙ,
      ШАХТА_ГОРОД,
      ШАХТА_КРИКУН,
      ШАХТА_ВАРДЕН,
      ШАХТА_ЗАЛЫ,
      ШАХТА_ИСПЫТАНИЕ,
      ШАХТА_БРИЗ,
      ШАХТА_ХРАНИЛИЩЕ,
      ШАХТА_РАЗРУШЕННЫЙ_ПОРТАЛ,
      ШАХТА_ПОРТАЛ_АД,
      ШАХТА_ТЬМА,
      ШАХТА_ЖЕОДА,
      ШАХТА_ЖЕОДА_ИГРАЕТ,
      ШАХТА_КОСТИ,
      ШАХТА_КАНЬОН,
      ШАХТА_КАНЬОН_ЛАВА,
      ШАХТА_ОГРОМНАЯ,
      ШАХТА_СЛИЗЕНЬ,
      ШАХТА_ВЕРНУЛСЯ,
      ШАХТА_ДРАКОН,
      ИНВ_ДОМОЙ,
      ИНВ_ЗАБИТ,
      ИНВ_ВЫКИНУЛ,
      ИНВ_ДОГОНЮ,
      ДОМОЙ_ИДУ,
      ДОМОЙ_ЗЛОЙ,
      ДОМОЙ_БЕЗ_СИЛ,
      ПЕРВАЯ_ФРАЗА,
      ГОРИТ,
      ШАХТА_ПЕРВОЕ_ЖЕЛЕЗО,
      ШАХТА_ПЕРВЫЙ_ЛАЗУРИТ,
      ШАХТА_ПЕРВОЕ_ЗОЛОТО,
      ШАХТА_ПЕРВАЯ_КРАСНАЯ,
      ШАХТА_ПЕРВЫЙ_АЛМАЗ,
      ШАХТА_ПЕРВЫЙ_ИЗУМРУД,
      ШАХТА_НАУЧИЛСЯ,
      ШАХТА_ПЕРВЫЙ_УГОЛЬ,
      ШАХТА_ОТДАЛ_РУДУ,
      САМ_В_ШАХТУ_ИДУ,
      САМ_В_ШАХТУ_ПОСЛЕ_ДОЖДЯ,
      САМ_В_ШАХТУ_ТЫ_ПРИШЁЛ,
      САМ_В_ШАХТУ_Я_С_ТОБОЙ,
      ШАХТА_КИРКА_ТРЕЩИТ,
      ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ,
      ШАХТА_ДАЙ_КИРКУ,
      ШАХТА_КИРКА_ВСЁ,
      ШАХТА_НЕ_ВЗЯТЬ,
      ШАХТА_ЛАВА_ЗА,
      ШАХТА_ЛАВА_У,
      ШАХТА_УСТАЛ,
      ШАХТА_БЕЗ_СИЛ,
      СОН_НЕТ_ВТОРОЙ,
      СОН_ТЫ_ПОСТАВИЛ,
      СОН_ОДИН_ДАЛЕКО,
      СОН_ТЫ_НЕДАЛЕКО,
      СОН_ТЫ_ТУТ,
      ИГРОК_РАНЕН,
      ИГРОК_ПРИ_СМЕРТИ,
      ИГРОК_ВОЗРОДИЛСЯ,
      ИГРОК_ДАВНО_НЕ_БЫЛ,
      ИГРОК_СТРОИТ,
      ИГРОК_КОПАЕТ,
      ИГРОК_БЬЁТ_ЗВЕРЯ,
      ПОДАРОК_НЕПОНЯТНЫЙ
   );
   private static final Map<Identifier, Integer> ПРИОРИТЕТ = new LinkedHashMap<>();
   private static final double РЯДОМ = 16.0;
   private static final Pattern МЕТКА = Pattern.compile("\\[([^\\]]+)\\]");
   private static final Pattern ХВОСТ = Pattern.compile("\\s*\\[([^\\]]+)\\]\\s*$");
   private static final Map<Identifier, List<Lines.Реплика>> ПРО = new LinkedHashMap<>();
   private static final Map<Identifier, String> ЗОВУТ = new LinkedHashMap<>();
   private static int отложено;
   private static final String ПАПКА = "assets/mcfriend/lines/";
   private static final Pattern С_НОМЕРОМ = Pattern.compile("^\\d+\\.\\s*(.*)$");
   private static final Pattern ПРИОРИТЕТ_СТРОКА = Pattern.compile("^\u043f\u0440\u0438\u043e\u0440\u0438\u0442\u0435\u0442\\s+(-?\\d+)$");
   private static final Pattern ВЗГЛЯД_СТРОКА = Pattern.compile("^\u0432\u0437\u0433\u043b\u044f\u0434\\s+(.+)$");
   private static final Pattern ГОЛОС_СТРОКА = Pattern.compile("^\u0433\u043e\u043b\u043e\u0441\\s+(.+)$");
   private static final String ПОТОМ = ", \u043f\u043e\u0442\u043e\u043c ";
   private static final Map<String, Integer> ВЗГЛЯДЫ = Map.ofEntries(
      Map.entry("\u0443\u0434\u0438\u0432\u043b\u0435\u043d\u0438\u0435", 6),
      Map.entry("\u043f\u0440\u0438\u0449\u0443\u0440", 3),
      Map.entry("\u0438\u0441\u043f\u0443\u0433", 5),
      Map.entry("\u043e\u0431\u044b\u0447\u043d\u044b\u0439", 0),
      Map.entry("\u0441\u0438\u043b\u044c\u043d\u044b\u0439 \u043f\u0440\u0438\u0449\u0443\u0440", 7),
      Map.entry("\u0432\u043e\u043f\u0440\u043e\u0441", 8),
      Map.entry("\u0440\u0430\u0434\u043e\u0441\u0442\u044c", 9),
      Map.entry("\u043d\u0435 \u0438\u0441\u043f\u0443\u0433\u0430\u043b\u0441\u044f", 10),
      Map.entry("\u0437\u043b\u043e\u0441\u0442\u044c", 11),
      Map.entry("\u0433\u0440\u0443\u0441\u0442\u044c", 12),
      Map.entry("\u043e\u0431\u0438\u0434\u0430", 13),
      Map.entry("\u043d\u0435\u0434\u043e\u0432\u043e\u043b\u044c\u043d\u044b\u0439", 14),
      Map.entry("\u043d\u0430\u0441\u0442\u043e\u0440\u043e\u0436\u0435\u043d\u043d\u044b\u0439", 15),
      Map.entry("\u0441\u0442\u0440\u0430\u0445", 16)
   );
   static final double ТЕБЕ_СЛЫШНО = 16.0;
   private static final Map<Identifier, Integer> ВЗГЛЯД = new LinkedHashMap<>();
   private static final Map<Identifier, String> ГОЛОС = new LinkedHashMap<>();
   private static final Map<Identifier, String> ГОЛОС_СНАЧАЛА = new LinkedHashMap<>();
   private static final Map<Identifier, Identifier> ГРУППА = new LinkedHashMap<>();
   private static final Pattern ГРУППА_СТРОКА = Pattern.compile("^\u0433\u0440\u0443\u043f\u043f\u0430\\s+([a-z0-9_]+)$");
   private static final Set<Identifier> БОИТСЯ = new HashSet<>();
   private static final Set<Identifier> ВЕНОЙ = new HashSet<>();
   private static final Map<Identifier, Double> ИЗДАЛЕКА = new LinkedHashMap<>();
   private static final Pattern ИЗДАЛЕКА_СТРОКА = Pattern.compile("^\u0438\u0437\u0434\u0430\u043b\u0435\u043a\u0430(?:\\s+(\\d+))?$");
   private static final double ИЗДАЛЕКА_ОБЫЧНО = 16.0;
   private static final double ВЫСОКО = Math.sin(Math.toRadians(60.0));

   private Lines() {
   }

   private static Set<String> обстановка() {
      Set<String> все = new LinkedHashSet<>(
         List.of(
            "\u0431\u043b\u0438\u0437\u043a\u043e",
            "\u0440\u044f\u0434\u043e\u043c",
            "\u0432\u0438\u0434\u0435\u043b",
            "\u0443 \u0440\u0435\u043a\u0438",
            "\u0435\u0441\u0442\u044c \u043a\u0440\u043e\u0432\u0430\u0442\u044c",
            "\u043d\u0435\u0442 \u043a\u0440\u043e\u0432\u0430\u0442\u0438",
            "\u0435\u0441\u0442\u044c \u0443\u043a\u0440\u044b\u0442\u0438\u0435",
            "\u043f\u043e\u0434 \u043a\u0440\u044b\u0448\u0435\u0439",
            "\u043d\u0435 \u043f\u043e\u0434 \u043a\u0440\u044b\u0448\u0435\u0439",
            "\u043d\u0430\u0440\u043e\u0447\u043d\u043e",
            "\u0441\u043b\u0443\u0447\u0430\u0439\u043d\u043e",
            "\u0441\u0443\u0445\u043e\u0439",
            "\u0442\u044b \u043f\u043e\u0434 \u0434\u043e\u0436\u0434\u0451\u043c",
            "\u043d\u0435 \u0434\u043e\u043c\u0430",
            "\u0435\u0441\u0442\u044c \u043f\u0435\u0447\u043a\u0430",
            "\u043f\u0435\u0447\u043a\u0430 \u0433\u043e\u0440\u0438\u0442",
            "\u043f\u043e\u0434 \u0434\u0435\u0440\u0435\u0432\u043e\u043c",
            "\u043d\u0435 \u043f\u043e\u0434 \u0434\u0435\u0440\u0435\u0432\u043e\u043c",
            "\u043c\u043e\u043a\u0440\u044b\u0439",
            "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 0-3",
            "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 3-5",
            "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 5-7",
            "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 7-9",
            "\u044d\u043d\u0435\u0440\u0433\u0438\u044f 9-10",
            "\u0431\u043e\u0434\u0440\u044b\u0439",
            "\u0443\u0441\u0442\u0430\u0432\u0448\u0438\u0439",
            "\u0431\u0435\u0437 \u0441\u0438\u043b",
            "\u043b\u0451\u0433 \u0441 \u0442\u043e\u0431\u043e\u0439",
            "\u0432 \u043e\u0431\u043c\u043e\u0440\u043e\u043a\u0435",
            "\u0434\u043e\u043c \u0434\u0430\u043b\u0435\u043a\u043e",
            "\u0441\u0432\u043e\u044f",
            "\u0442\u0432\u043e\u044f",
            "\u043d\u0438\u0447\u044c\u044f",
            "\u043a\u043e\u043b\u0435\u0441\u043e\u043c",
            "\u0441\u0430\u043c",
            "\u043a\u0440\u043e\u0432\u0430\u0442\u0438 \u043d\u0435\u0442"
         )
      );
      все.addAll(Enemies.ГРУППЫ);
      все.addAll(Enemies.ПРИМЕТЫ);
      все.addAll(List.of("\u044f\u0441\u043d\u043e", "\u0443 \u0434\u043e\u043c\u0430", "\u043d\u0430 \u043c\u0435\u043d\u044f"));
      все.addAll(List.of("\u043e\u0434\u0438\u043d \u0437\u043b\u043e\u0439", "\u043c\u043d\u043e\u0433\u043e \u0437\u043b\u044b\u0445"));
      все.addAll(
         List.of(
            "\u043d\u0435\u0443\u0432\u0435\u0440\u0435\u043d\u043d\u044b\u0439",
            "\u043d\u0435\u0439\u0442\u0440\u0430\u043b\u044c\u043d\u044b\u0439",
            "\u0443\u0432\u0435\u0440\u0435\u043d\u043d\u044b\u0439",
            "\u043a\u0443\u043b\u0430\u043a\u0438",
            "\u043c\u043d\u043e\u0433\u043e",
            "\u0440\u0430\u0437\u043d\u044b\u0435",
            "\u0440\u0430\u043d\u0435\u043d",
            "\u0435\u0449\u0451",
            "\u0432\u043c\u0435\u0441\u0442\u0435",
            "\u043c\u0435\u0447",
            "\u0431\u0440\u043e\u043d\u044f",
            "\u043b\u0443\u043a",
            "\u0441\u0442\u0440\u0435\u043b\u044b",
            "\u0449\u0438\u0442",
            "\u0443\u043c\u0435\u0435\u0442 \u0430\u043b\u043c\u0430\u0437\u043d\u044b\u0439",
            "\u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u044b\u0439",
            "\u043a\u0430\u043c\u0435\u043d\u043d\u044b\u0439",
            "\u0436\u0435\u043b\u0435\u0437\u043d\u044b\u0439",
            "\u0437\u043e\u043b\u043e\u0442\u043e\u0439",
            "\u0430\u043b\u043c\u0430\u0437\u043d\u044b\u0439",
            "\u043d\u0435\u0437\u0435\u0440\u0438\u0442\u043e\u0432\u044b\u0439",
            "\u043a\u043e\u0436\u0430\u043d\u0430\u044f",
            "\u043a\u043e\u043b\u044c\u0447\u0443\u0436\u043d\u0430\u044f",
            "\u0436\u0435\u043b\u0435\u0437\u043d\u0430\u044f",
            "\u0437\u043e\u043b\u043e\u0442\u0430\u044f",
            "\u0430\u043b\u043c\u0430\u0437\u043d\u0430\u044f",
            "\u043d\u0435\u0437\u0435\u0440\u0438\u0442\u043e\u0432\u0430\u044f",
            "\u0432 \u0432\u043e\u0434\u0435",
            "\u043d\u0430 \u0441\u0443\u0448\u0435",
            "\u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435"
         )
      );
      все.addAll(List.of("\u0434\u0435\u0440\u0435\u0432\u044f\u043d\u043d\u0430\u044f", "\u043a\u0430\u043c\u0435\u043d\u043d\u0430\u044f"));
      все.add("\u0442\u044b \u043f\u0440\u0438\u0448\u0451\u043b");
      все.add("\u043f\u043e\u0434");
      все.addAll(
         List.of("\u043f\u0435\u0440\u0432\u044b\u0439 \u0442\u0430\u043a\u043e\u0439", "\u0440\u0430\u0437 1", "\u0440\u0430\u0437 2", "\u0440\u0430\u0437 3")
      );
      все.addAll(
         List.of(
            "\u043e\u0445\u043e\u0442\u0430",
            "\u0432\u044b\u0448\u0435",
            "\u043d\u0438\u0436\u0435",
            "\u0437\u0430 \u043f\u0440\u0435\u0433\u0440\u0430\u0434\u043e\u0439",
            "\u0441\u044b\u0440\u043e\u0435",
            "\u0435\u043b \u0441\u0430\u043c"
         )
      );
      все.addAll(
         List.of(
            "\u0443\u0433\u043e\u043b\u044c",
            "\u0436\u0435\u043b\u0435\u0437\u043e",
            "\u0437\u043e\u043b\u043e\u0442\u043e",
            "\u043a\u0440\u0430\u0441\u043d\u0430\u044f \u043f\u044b\u043b\u044c",
            "\u043b\u0430\u0437\u0443\u0440\u0438\u0442",
            "\u0430\u043b\u043c\u0430\u0437",
            "\u0438\u0437\u0443\u043c\u0440\u0443\u0434",
            "\u0432 \u0442\u0435\u043c\u043d\u043e\u0442\u0435",
            "\u043a\u0442\u043e-\u0442\u043e",
            "\u0437\u0430 \u0441\u0442\u0435\u043d\u043e\u0439",
            "\u043b\u0430\u0432\u0430 \u0441\u0432\u0435\u0440\u0445\u0443",
            "\u043b\u0430\u0432\u0430 \u0437\u0432\u0443\u043a",
            "\u0433\u0440\u0430\u0432\u0438\u0439",
            "\u0432\u043e\u0434\u0430 \u0441\u0432\u0435\u0440\u0445\u0443",
            "\u043f\u044b\u0448\u043d\u0430\u044f",
            "\u043a\u0430\u0440\u0441\u0442\u043e\u0432\u0430\u044f",
            "\u043b\u0435\u0442\u0443\u0447\u0430\u044f \u043c\u044b\u0448\u044c",
            "\u0441\u043f\u0440\u0443\u0442",
            "\u0430\u043a\u0441\u043e\u043b\u043e\u0442\u043b\u044c",
            "\u043e\u0431\u0449\u0435\u0435",
            "\u0441\u043d\u043e\u0432\u0430",
            "\u0437\u0430\u0441\u0432\u0435\u0447\u0443\u0441\u044c"
         )
      );
      все.add("\u0442\u0443\u0434\u0430");
      все.addAll(
         List.of(
            "\u0437\u0430\u0447\u0430\u0440\u043e\u0432\u0430\u043d\u043d\u043e\u0435 \u044f\u0431\u043b\u043e\u043a\u043e",
            "\u043d\u0435\u0437\u0435\u0440\u0438\u0442",
            "\u0442\u043e\u0442\u0435\u043c",
            "\u044d\u043b\u0438\u0442\u0440\u044b",
            "\u0441\u0432\u043e\u0439 \u0432 \u0434\u0435\u0440\u0435\u0432\u043d\u0435"
         )
      );
      все.addAll(
         List.of(
            "\u0434\u043e\u043c",
            "\u043f\u0435\u0440\u0432\u044b\u0439 \u0432\u0437\u0433\u043b\u044f\u0434",
            "\u0437\u0430\u0437\u0432\u0435\u043d\u0435\u043b"
         )
      );
      все.addAll(List.of("\u0440\u043e\u0449\u0430 \u0435\u0441\u0442\u044c", "\u0440\u043e\u0449\u0438 \u043d\u0435\u0442"));
      все.add("\u0436\u0435\u043b\u0435\u0437\u0430 \u043d\u0435\u0442");
      все.addAll(Structures.метки());

      for (HomeGuess.Ступень с : HomeGuess.Ступень.values()) {
         все.add(с.слово);
      }

      for (HomeEvents.Как к : HomeEvents.Как.values()) {
         все.add(к.слово);
      }

      return Collections.unmodifiableSet(все);
   }

   public static String меткаЭнергии(double сил) {
      return сил < 3.0
         ? ЭНЕРГИЯ_МЕТКИ.get(0)
         : (сил < 5.0 ? ЭНЕРГИЯ_МЕТКИ.get(1) : (сил < 7.0 ? ЭНЕРГИЯ_МЕТКИ.get(2) : (сил < 9.0 ? ЭНЕРГИЯ_МЕТКИ.get(3) : ЭНЕРГИЯ_МЕТКИ.get(4))));
   }

   public static Identifier подарок(String род, String место) {
      return McFriend.id("gift_" + род + "_" + место);
   }

   private static Set<Identifier> подарки() {
      Set<Identifier> все = new LinkedHashSet<>();

      for (String род : List.of("pickaxe", "axe", "shovel", "hoe")) {
         for (String место : List.of("thanks", "spare", "third", "better_spare", "better_main")) {
            все.add(подарок(род, место));
         }
      }

      все.add(подарок("axe", "too_good"));
      все.add(подарок("hoe", "too_good"));
      все.add(подарок("pickaxe", "too_good"));
      все.addAll(List.of(ПОДАРОК_УДОЧКА, ПОДАРОК_ЗАНЯТ, ПОДАРОК_ПОЧТИ, ПОДАРОК_НЕКУДА, ПОДАРОК_МНОГО));
      return Collections.unmodifiableSet(все);
   }

   private static Set<Identifier> вместе(Set<Identifier> было, Identifier... ещё) {
      Set<Identifier> все = new HashSet<>(было);
      Collections.addAll(все, ещё);
      return Set.copyOf(все);
   }

   public static Identifier цветок(String имя) {
      return McFriend.id("flower_" + имя);
   }

   private static Set<Identifier> цветы() {
      Set<Identifier> все = new LinkedHashSet<>();

      for (String имя : ЦВЕТЫ_ОБЫЧНЫЕ) {
         все.add(цветок(имя));
      }

      for (String имя : ЦВЕТЫ_ОСОБЫЕ) {
         все.add(цветок(имя));
      }

      все.add(ЦВЕТЫ_РАЗНЫЕ);
      return Collections.unmodifiableSet(все);
   }

   public static boolean дождь(Identifier вид) {
      return ДОЖДЬ_НАЧАЛСЯ.equals(вид)
         || ДОЖДЬ_БЕЖИТ.equals(вид)
         || ДОЖДЬ_УКРЫЛСЯ.equals(вид)
         || ДОЖДЬ_ДОМА.equals(вид)
         || ДОЖДЬ_НЕГДЕ.equals(вид)
         || ДОЖДЬ_ЖДЁТ.equals(вид)
         || ДОЖДЬ_КОНЧИЛСЯ.equals(вид)
         || СНЕГ.equals(вид);
   }

   public static boolean грохот(Identifier вид) {
      return ВЗРЫВ.equals(вид) || МОЛНИЯ.equals(вид) || СПРЯТАЛСЯ.equals(вид) || КРОВАТЬ.equals(вид) || ФИТИЛЬ.equals(вид) || ПОСЛЕ_ФИТИЛЯ.equals(вид);
   }

   public static boolean вода(Identifier вид) {
      return ПЕРЕД_ВОДОЙ.equals(вид) || ПЛЮХ.equals(вид) || ВЫЛЕЗ.equals(вид);
   }

   private static Integer взгляд(String слово) {
      Integer встроенное = ВЗГЛЯДЫ.get(слово);
      return встроенное != null ? встроенное : Trick.свой(слово);
   }

   private static boolean тыРядом(Entity кто) {
      return кто.level().getNearestPlayer(кто.getX(), кто.getY(), кто.getZ(), 16.0, ты -> !ты.isSpectator() && ты.isAlive()) != null;
   }

   private static List<String> прочитать(String имя) {
      String файл = "assets/mcfriend/lines/" + имя + ".md";

      try {
         List var3;
         try (InputStream in = Lines.class.getClassLoader().getResourceAsStream(файл)) {
            if (in == null) {
               return null;
            }

            var3 = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList();
         }

         return var3;
      } catch (Exception var7) {
         McFriend.LOGGER
            .warn(
               "\u0420\u0435\u043f\u043b\u0438\u043a\u0438: {} \u043d\u0435 \u043f\u0440\u043e\u0447\u0438\u0442\u0430\u043b\u0441\u044f \u2014 {}",
               файл,
               var7.toString()
            );
         return null;
      }
   }

   private static String группа(List<String> строки) {
      for (String строка : строки) {
         Matcher м = ГРУППА_СТРОКА.matcher(строка.trim().toLowerCase(Locale.ROOT));
         if (м.matches()) {
            return м.group(1);
         }
      }

      return null;
   }

   public static void load() {
      ПРО.clear();
      ЗОВУТ.clear();
      ПРИОРИТЕТ.clear();
      ВЗГЛЯД.clear();
      ГОЛОС.clear();
      ГОЛОС_СНАЧАЛА.clear();
      БОИТСЯ.clear();
      ВЕНОЙ.clear();
      ИЗДАЛЕКА.clear();
      отложено = 0;
      ГРУППА.clear();

      for (Identifier вид : BuiltInRegistries.ENTITY_TYPE.keySet()) {
         List<String> строки = прочитать("minecraft".equals(вид.getNamespace()) ? вид.getPath() : вид.getNamespace() + "_" + вид.getPath());
         if (строки != null) {
            String группа = группа(строки);
            if (группа != null) {
               ГРУППА.put(вид, McFriend.id(группа));
            } else {
               разобрать(вид, строки);
            }
         }
      }

      for (Identifier группа : new LinkedHashSet<>(ГРУППА.values())) {
         List<String> строки = прочитать(группа.getPath());
         if (строки == null) {
            McFriend.LOGGER
               .warn(
                  "\u0420\u0435\u043f\u043b\u0438\u043a\u0438: \u0433\u0440\u0443\u043f\u043f\u044b \u00ab{}\u00bb \u043d\u0435\u0442 \u2014 \u0444\u0430\u0439\u043b\u0430 {}{}.md \u043d\u0435 \u043d\u0430\u0448\u043b\u043e\u0441\u044c",
                  new Object[]{группа.getPath(), "assets/mcfriend/lines/", группа.getPath()}
               );
         } else {
            разобрать(группа, строки);
         }
      }

      for (Identifier что : НЕ_ЗВЕРИ) {
         List<String> строки = прочитать(что.getPath());
         if (строки != null) {
            разобрать(что, строки);
         }
      }

      for (Identifier чтоx : ЦВЕТЫ) {
         List<String> строки = прочитать(чтоx.getPath());
         if (строки != null) {
            разобрать(чтоx, строки);
         }
      }

      for (Identifier чтоxx : ЕДА) {
         List<String> строки = прочитать(чтоxx.getPath());
         if (строки != null) {
            разобрать(чтоxx, строки);
         }
      }

      for (Identifier чтоxxx : ПОДАРКИ) {
         List<String> строки = прочитать(чтоxxx.getPath());
         if (строки != null) {
            разобрать(чтоxxx, строки);
         } else {
            McFriend.LOGGER
               .warn(
                  "\u0420\u0435\u043f\u043b\u0438\u043a\u0438: \u043d\u0435\u0442 \u0444\u0430\u0439\u043b\u0430 {}{}.md (\u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442\u044b, \u0441\u043f\u0438\u0441\u043e\u043a \u0431\u0435\u0442\u044b \u043f. 22)",
                  "assets/mcfriend/lines/",
                  чтоxxx.getPath()
               );
         }
      }

      int всего = ПРО.values().stream().mapToInt(List::size).sum();
      McFriend.LOGGER
         .info(
            "\u0420\u0435\u043f\u043b\u0438\u043a\u0438: {} \u0437\u0432\u0435\u0440\u0435\u0439, {} \u0444\u0440\u0430\u0437; \u0435\u0449\u0451 {} \u0436\u0434\u0443\u0442 \u0443\u0441\u043b\u043e\u0432\u0438\u0439 \u0438 \u043f\u043e\u043a\u0430 \u043c\u043e\u043b\u0447\u0430\u0442",
            new Object[]{ПРО.size(), всего, отложено}
         );
   }

   private static void разобрать(Identifier вид, List<String> строки) {
      ЗОВУТ.put(вид, вид.getPath());
      ПРИОРИТЕТ.put(вид, 1);

      for (String сырая : строки) {
         String строка = сырая.trim();
         if (строка.startsWith("# ")) {
            ЗОВУТ.put(вид, строка.substring(2).trim());
         } else if ("\u0431\u043e\u0438\u0442\u0441\u044f".equals(строка.toLowerCase(Locale.ROOT))) {
            БОИТСЯ.add(вид);
         } else if ("\u0437\u043d\u0430\u0447\u043e\u043a \u0432\u0435\u043d\u0430".equals(строка.toLowerCase(Locale.ROOT))) {
            ВЕНОЙ.add(вид);
         } else {
            Matcher издалека = ИЗДАЛЕКА_СТРОКА.matcher(строка.toLowerCase(Locale.ROOT));
            if (издалека.matches()) {
               ИЗДАЛЕКА.put(вид, издалека.group(1) == null ? 16.0 : Double.parseDouble(издалека.group(1)));
            } else {
               Matcher приоритет = ПРИОРИТЕТ_СТРОКА.matcher(строка.toLowerCase(Locale.ROOT));
               if (приоритет.matches()) {
                  ПРИОРИТЕТ.put(вид, Integer.parseInt(приоритет.group(1)));
               } else {
                  Matcher взгляд = ВЗГЛЯД_СТРОКА.matcher(строка.toLowerCase(Locale.ROOT));
                  if (взгляд.matches()) {
                     Integer какой = взгляд(взгляд.group(1).trim());
                     if (какой != null) {
                        ВЗГЛЯД.put(вид, какой);
                     } else {
                        McFriend.LOGGER
                           .warn(
                              "\u0420\u0435\u043f\u043b\u0438\u043a\u0438: \u0443 \u00ab{}\u00bb \u0432\u0437\u0433\u043b\u044f\u0434 \u00ab{}\u00bb \u043c\u043e\u0434 \u043d\u0435 \u0437\u043d\u0430\u0435\u0442 \u2014 \u0437\u043d\u0430\u0435\u0442 {}",
                              new Object[]{вид, взгляд.group(1).trim(), ВЗГЛЯДЫ.keySet()}
                           );
                     }
                  } else {
                     Matcher голос = ГОЛОС_СТРОКА.matcher(строка.toLowerCase(Locale.ROOT));
                     if (голос.matches()) {
                        String какой = голос.group(1).trim();
                        String сначала = null;
                        int потом = какой.indexOf(", \u043f\u043e\u0442\u043e\u043c ");
                        if (потом >= 0) {
                           сначала = какой.substring(0, потом).trim();
                           какой = какой.substring(потом + ", \u043f\u043e\u0442\u043e\u043c ".length()).trim();
                        }

                        if (Sounds.знаю(какой) && (сначала == null || Sounds.знаю(сначала))) {
                           ГОЛОС.put(вид, какой);
                           if (сначала != null) {
                              ГОЛОС_СНАЧАЛА.put(вид, сначала);
                           }
                        } else {
                           McFriend.LOGGER
                              .warn(
                                 "\u0420\u0435\u043f\u043b\u0438\u043a\u0438: \u0443 \u00ab{}\u00bb \u0433\u043e\u043b\u043e\u0441 \u00ab{}\u00bb \u043c\u043e\u0434 \u043d\u0435 \u0437\u043d\u0430\u0435\u0442",
                                 вид,
                                 голос.group(1).trim()
                              );
                        }
                     } else {
                        Matcher номер = С_НОМЕРОМ.matcher(строка);
                        if (номер.matches()) {
                           String текст = номер.group(1).trim();
                           if (текст.contains("(")) {
                              отложено++;
                           } else {
                              Lines.Реплика реплика = реплика(текст);
                              if (реплика == null) {
                                 отложено++;
                              } else if (!реплика.текст().isEmpty()) {
                                 ПРО.computeIfAbsent(вид, любой -> new ArrayList<>()).add(реплика);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static Lines.Реплика реплика(String строка) {
      List<String> условия = new ArrayList<>();
      List<Lines.Часть> части = new ArrayList<>();
      Integer взгляд = null;
      String голос = null;
      int пауза = 0;
      boolean моргнуть = false;
      Integer взглядВсей = null;
      String голосВсей = null;
      String тело = строка.trim();
      List<String> хвост = new ArrayList<>();

      for (Matcher конец = ХВОСТ.matcher(тело); конец.find(); конец = ХВОСТ.matcher(тело)) {
         хвост.add(0, конец.group(1));
         тело = тело.substring(0, конец.start()).trim();
      }

      boolean мурчитВКонце = false;

      for (String сырая : хвост) {
         if ("\u043c\u0443\u0440\u0447\u0438\u0442".equals(сырая.trim().toLowerCase(Locale.ROOT))) {
            мурчитВКонце = true;
         } else {
            Lines.Что что = разобрать(сырая, строка);
            if (что == null) {
               return null;
            }

            взглядВсей = что.взгляд() != null ? что.взгляд() : взглядВсей;
            голосВсей = что.голос() != null ? что.голос() : голосВсей;
            if (что.условие() != null) {
               условия.add(что.условие());
            }
         }
      }

      for (String сырой : Bubble.нарезать(тело)) {
         Matcher м = МЕТКА.matcher(сырой);

         while (м.find()) {
            Matcher какПауза = ПАУЗА.matcher(м.group(1).trim().toLowerCase(Locale.ROOT));
            if (какПауза.matches()) {
               пауза = Math.round(Float.parseFloat(какПауза.group(1).replace(',', '.')) * 20.0F);
            } else if ("\u043c\u043e\u0440\u0433\u043d\u0443\u0442\u044c".equals(м.group(1).trim().toLowerCase(Locale.ROOT))) {
               моргнуть = true;
            } else if ("\u043c\u0443\u0440\u0447\u0438\u0442".equals(м.group(1).trim().toLowerCase(Locale.ROOT))) {
               части.add(new Lines.Часть("", взгляд, "\u043c\u0443\u0440\u0447\u0438\u0442", пауза, моргнуть));
               пауза = 0;
               моргнуть = false;
            } else {
               Lines.Что чтоx = разобрать(м.group(1), строка);
               if (чтоx == null) {
                  return null;
               }

               взгляд = чтоx.взгляд() != null ? чтоx.взгляд() : взгляд;
               голос = чтоx.голос() != null ? чтоx.голос() : голос;
               if (чтоx.условие() != null) {
                  условия.add(чтоx.условие());
               }
            }
         }

         String текст = МЕТКА.matcher(сырой).replaceAll("").trim();
         if (!текст.isEmpty()) {
            части.add(new Lines.Часть(текст, взгляд, голос, пауза, моргнуть));
            пауза = 0;
            моргнуть = false;
         }
      }

      if (мурчитВКонце) {
         части.add(new Lines.Часть("", взгляд, "\u043c\u0443\u0440\u0447\u0438\u0442", пауза, моргнуть));
      }

      if (взглядВсей != null || голосВсей != null) {
         for (int i = 0; i < части.size(); i++) {
            Lines.Часть ч = части.get(i);
            части.set(
               i, new Lines.Часть(ч.текст(), ч.взгляд() != null ? ч.взгляд() : взглядВсей, ч.голос() != null ? ч.голос() : голосВсей, ч.пауза(), ч.моргнуть())
            );
         }
      }

      StringBuilder текст = new StringBuilder();

      for (Lines.Часть ч : части) {
         текст.append(текст.isEmpty() ? "" : " ")
            .append(ч.текст().isEmpty() && "\u043c\u0443\u0440\u0447\u0438\u0442".equals(ч.голос()) ? "(\u043c\u0443\u0440\u0447\u0438\u0442)" : ч.текст());
      }

      return new Lines.Реплика(текст.toString(), List.copyOf(условия), List.copyOf(части));
   }

   private static Lines.Что разобрать(String сырая, String строка) {
      String метка = сырая.trim().toLowerCase(Locale.ROOT);
      Matcher какВзгляд = ВЗГЛЯД_СТРОКА.matcher(метка);
      if (какВзгляд.matches()) {
         Integer взгляд = взгляд(какВзгляд.group(1).trim());
         if (взгляд == null) {
            McFriend.LOGGER
               .warn(
                  "\u0420\u0435\u043f\u043b\u0438\u043a\u0438: [{}] \u2014 \u0442\u0430\u043a\u043e\u0433\u043e \u0432\u0437\u0433\u043b\u044f\u0434\u0430 \u043c\u043e\u0434 \u043d\u0435 \u0437\u043d\u0430\u0435\u0442, \u0437\u043d\u0430\u0435\u0442 {}; \u00ab{}\u00bb \u043f\u043e\u043a\u0430 \u043c\u043e\u043b\u0447\u0438\u0442",
                  new Object[]{метка, ВЗГЛЯДЫ.keySet(), строка}
               );
            return null;
         } else {
            return new Lines.Что(взгляд, null, null);
         }
      } else {
         Matcher какГолос = ГОЛОС_СТРОКА.matcher(метка);
         if (какГолос.matches()) {
            String голос = какГолос.group(1).trim();
            if (!Sounds.знаю(голос)) {
               McFriend.LOGGER
                  .warn(
                     "\u0420\u0435\u043f\u043b\u0438\u043a\u0438: [{}] \u2014 \u0442\u0430\u043a\u043e\u0433\u043e \u0433\u043e\u043b\u043e\u0441\u0430 \u043c\u043e\u0434 \u043d\u0435 \u0437\u043d\u0430\u0435\u0442; \u00ab{}\u00bb \u043f\u043e\u043a\u0430 \u043c\u043e\u043b\u0447\u0438\u0442",
                     метка,
                     строка
                  );
               return null;
            } else {
               return new Lines.Что(null, голос, null);
            }
         } else if (ПОВАДКИ.contains(метка)) {
            return new Lines.Что(null, null, метка);
         } else if (!УСЛОВИЯ.contains(метка) && !ОБСТАНОВКА.contains(метка)) {
            McFriend.LOGGER
               .warn(
                  "\u0420\u0435\u043f\u043b\u0438\u043a\u0438: \u043c\u0435\u0442\u043a\u0443 [{}] \u043c\u043e\u0434 \u043d\u0435 \u0437\u043d\u0430\u0435\u0442 \u2014 \u00ab{}\u00bb \u043f\u043e\u043a\u0430 \u043c\u043e\u043b\u0447\u0438\u0442",
                  метка,
                  строка
               );
            return null;
         } else {
            return new Lines.Что(null, null, метка);
         }
      }
   }

   public static boolean знаем(Entity кто) {
      return знаем(имя(кто));
   }

   public static boolean знаем(Identifier вид) {
      return !ПРО.getOrDefault(вид, List.of()).isEmpty();
   }

   public static boolean сМетками(Identifier вид, Set<String> метки) {
      for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
         if (р.условия().containsAll(метки)) {
            return true;
         }
      }

      return false;
   }

   public static boolean сМеткой(Identifier вид, String метка) {
      for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
         if (р.условия().contains(метка)) {
            return true;
         }
      }

      return false;
   }

   public static Lines.Фраза про(Entity кто, Met встречи, RandomSource жребий) {
      return про(имя(кто), кто, встречи, жребий);
   }

   public static Lines.Фраза про(Identifier вид, Entity кто, Met встречи, RandomSource жребий) {
      return про(вид, кто, встречи, жребий, Set.of());
   }

   public static Lines.Фраза про(Identifier вид, Entity кто, Met встречи, RandomSource жребий, Set<String> есть) {
      return про(вид, кто, встречи, жребий, есть, Set.of());
   }

   public static Lines.Фраза про(Identifier вид, Entity кто, Met встречи, RandomSource жребий, Set<String> есть, Set<String> нужно) {
      List<Lines.Реплика> можно = new ArrayList<>();

      for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
         if (р.условия().containsAll(нужно) && выполнено(р, вид, кто, встречи, есть)) {
            можно.add(р);
         }
      }

      if (можно.isEmpty()) {
         return new Lines.Фраза(List.of(), взгляд(вид), голос(вид));
      } else {
         if (кто != null
            && можно.stream().anyMatch(рx -> рx.условия().contains("\u0442\u0435\u0431\u0435"))
            && (!тыРядом(кто) || кто instanceof BoryaEntity боря && боря.тебяНеВидит(null))) {
            List<Lines.Реплика> безТебя = new ArrayList<>();

            for (Lines.Реплика рx : можно) {
               if (!рx.условия().contains("\u0442\u0435\u0431\u0435")) {
                  безТебя.add(рx);
               }
            }

            if (!безТебя.isEmpty()) {
               можно = безТебя;
            }
         }

         List<Lines.Реплика> впервые = new ArrayList<>();
         boolean перваяВстреча = встречи.встреч(вид) == 0;

         for (Lines.Реплика рxx : можно) {
            if (рxx.условия().contains("\u0432\u043f\u0435\u0440\u0432\u044b\u0435")
               || перваяВстреча && рxx.условия().contains("\u043f\u0435\u0440\u0432\u043e\u0439")) {
               впервые.add(рxx);
            }
         }

         if (!впервые.isEmpty()) {
            можно = впервые;
         }

         Set<String> было = встречи.колода(вид);
         List<Lines.Реплика> свежие = new ArrayList<>();

         for (Lines.Реплика рxxx : можно) {
            if (!было.contains(рxxx.текст())) {
               свежие.add(рxxx);
            }
         }

         if (свежие.isEmpty()) {
            было.clear();
            String прошлая = встречи.прошлая(вид);

            for (Lines.Реплика рxxxx : можно) {
               if (!рxxxx.текст().equals(прошлая)) {
                  свежие.add(рxxxx);
               }
            }

            if (свежие.isEmpty()) {
               свежие.addAll(можно);
            }
         }

         Lines.Реплика выбрана = свежие.get(жребий.nextInt(свежие.size()));
         String взята = выбрана.текст();
         было.add(взята);
         встречи.прошлая(вид, взята);
         if (выбрана.условия().contains("\u043e\u0434\u0438\u043d \u0440\u0430\u0437")) {
            встречи.сказалРаз(вид, взята);
         }

         return собрать(выбрана, вид);
      }
   }

   public static List<Lines.Фраза> все(Identifier вид) {
      List<Lines.Фраза> все = new ArrayList<>();

      for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
         все.add(собрать(р, вид));
      }

      return все;
   }

   private static Lines.Фраза собрать(Lines.Реплика выбрана, Identifier вид) {
      int взглядЗверя = взгляд(вид);
      String голосЗверя = голос(вид);
      String голосСначала = ГОЛОС_СНАЧАЛА.get(вид);
      List<Lines.Кусок> куски = new ArrayList<>();

      for (Lines.Часть ч : выбрана.части()) {
         String голосКуска = ч.голос() != null ? ч.голос() : (куски.isEmpty() && голосСначала != null ? голосСначала : голосЗверя);
         куски.add(new Lines.Кусок(ч.текст(), ч.взгляд() != null ? ч.взгляд() : взглядЗверя, голосКуска, ч.пауза(), ч.моргнуть()));
      }

      Set<String> повадки = new HashSet<>(выбрана.условия());
      повадки.retainAll(ПОВАДКИ);
      if (ВЕНОЙ.contains(вид)) {
         повадки.add("\u0432\u0435\u043d\u0430");
      }

      return new Lines.Фраза(List.copyOf(куски), взглядЗверя, голосЗверя, Set.copyOf(повадки));
   }

   public static Set<String> тексты(Identifier вид, String условие) {
      Set<String> все = new HashSet<>();

      for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
         if (р.условия().contains(условие)) {
            все.add(р.текст());
         }
      }

      return все;
   }

   private static boolean выполнено(Lines.Реплика р, Identifier вид, Entity кто, Met встречи, Set<String> есть) {
      int встреч = встречи.встреч(вид);

      for (String условие : р.условия()) {
         byte var10 = -1;
         switch (условие.hashCode()) {
            case -2146742124:
               if (условие.equals("\u043f\u0440\u044f\u0447\u0435\u0442\u0441\u044f")) {
                  var10 = 18;
               }
               break;
            case -1790987456:
               if (условие.equals("\u043d\u0435 \u043c\u043e\u0440\u0433\u0430\u0435\u0442")) {
                  var10 = 15;
               }
               break;
            case -1762238025:
               if (условие.equals("\u043d\u0430\u0440\u043e\u0447\u043d\u043e")) {
                  var10 = 32;
               }
               break;
            case -975679531:
               if (условие.equals("\u043f\u043e\u0434 \u043a\u0440\u043e\u0432\u0430\u0442\u044c")) {
                  var10 = 19;
               }
               break;
            case -907576102:
               if (условие.equals("\u043d\u0435 \u043f\u043e\u0434 \u043a\u0440\u044b\u0448\u0435\u0439")) {
                  var10 = 31;
               }
               break;
            case -678335821:
               if (условие.equals("\u0435\u0441\u0442\u044c \u0443\u043a\u0440\u044b\u0442\u0438\u0435")) {
                  var10 = 29;
               }
               break;
            case -308159662:
               if (условие.equals("\u043f\u043e\u0434 \u043a\u0440\u044b\u0448\u0435\u0439")) {
                  var10 = 30;
               }
               break;
            case 33065238:
               if (условие.equals("\u0432\u0435\u043d\u0430")) {
                  var10 = 21;
               }
               break;
            case 33541527:
               if (условие.equals("\u0442\u0435\u0431\u0435")) {
                  var10 = 16;
               }
               break;
            case 50825210:
               if (условие.equals("\u0431\u0435\u0437 \u0442\u043e\u0440\u0433\u043e\u0432\u0446\u0430")) {
                  var10 = 11;
               }
               break;
            case 93231766:
               if (условие.equals("\u0435\u0441\u0442\u044c \u043a\u0440\u043e\u0432\u0430\u0442\u044c")) {
                  var10 = 27;
               }
               break;
            case 136377691:
               if (условие.equals("\u043d\u0435 \u0432\u0441\u0442\u0440\u0435\u0447\u0430\u043b \u0442\u043e\u0440\u0433\u043e\u0432\u0446\u0430")) {
                  var10 = 13;
               }
               break;
            case 491617355:
               if (условие.equals("\u0441 \u0442\u043e\u0440\u0433\u043e\u0432\u0446\u0435\u043c")) {
                  var10 = 10;
               }
               break;
            case 557318710:
               if (условие.equals("\u043d\u0435\u0442 \u043a\u0440\u043e\u0432\u0430\u0442\u0438")) {
                  var10 = 28;
               }
               break;
            case 852619880:
               if (условие.equals("\u0441\u043b\u0443\u0447\u0430\u0439\u043d\u043e")) {
                  var10 = 33;
               }
               break;
            case 901936650:
               if (условие.equals("\u043f\u044f\u0442\u0438\u0442\u0441\u044f")) {
                  var10 = 14;
               }
               break;
            case 1025104340:
               if (условие.equals("\u0432\u0438\u0434\u0435\u043b")) {
                  var10 = 25;
               }
               break;
            case 1025116933:
               if (условие.equals("\u0432\u0438\u0441\u0438\u0442")) {
                  var10 = 36;
               }
               break;
            case 1026957239:
               if (условие.equals("\u0434\u0438\u043a\u0438\u0439")) {
                  var10 = 7;
               }
               break;
            case 1037784490:
               if (условие.equals("\u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u043d\u0430 \u0432\u0435\u0449\u0438")) {
                  var10 = 20;
               }
               break;
            case 1038719107:
               if (условие.equals("\u0440\u044f\u0434\u043e\u043c")) {
                  var10 = 24;
               }
               break;
            case 1038957255:
               if (условие.equals("\u0441\u0438\u0434\u0438\u0442")) {
                  var10 = 8;
               }
               break;
            case 1182450751:
               if (условие.equals("\u043d\u0435 \u0441\u0438\u0434\u0438\u0442")) {
                  var10 = 9;
               }
               break;
            case 1184624580:
               if (условие.equals("\u0441\u0442\u0440\u0438\u0436\u0435\u043d\u0430\u044f")) {
                  var10 = 5;
               }
               break;
            case 1232667568:
               if (условие.equals("\u0443 \u0440\u0435\u043a\u0438")) {
                  var10 = 26;
               }
               break;
            case 1310997110:
               if (условие.equals("\u0443\u0436\u0435 \u0432\u0438\u0434\u0435\u043b")) {
                  var10 = 2;
               }
               break;
            case 1640657378:
               if (условие.equals("\u0435\u0441\u0442\u044c \u0448\u0435\u0440\u0441\u0442\u044c")) {
                  var10 = 4;
               }
               break;
            case 1649733845:
               if (условие.equals("\u043f\u043e\u043b\u043d\u043e\u043b\u0443\u043d\u0438\u0435")) {
                  var10 = 40;
               }
               break;
            case 1651453531:
               if (условие.equals("\u0432 \u0441\u043d\u0435\u0433\u0443")) {
                  var10 = 37;
               }
               break;
            case 1687727021:
               if (условие.equals("\u0431\u043b\u0438\u0437\u043a\u043e")) {
                  var10 = 23;
               }
               break;
            case 1731407354:
               if (условие.equals("\u0432\u044b\u0441\u043e\u043a\u043e")) {
                  var10 = 39;
               }
               break;
            case 1779441732:
               if (условие.equals("\u0432\u043f\u0435\u0440\u0432\u044b\u0435")) {
                  var10 = 1;
               }
               break;
            case 1847856796:
               if (условие.equals("\u0445\u0440\u0430\u0431\u0440\u0438\u0442\u0441\u044f")) {
                  var10 = 17;
               }
               break;
            case 1924563231:
               if (условие.equals("\u043d\u0435\u0442 \u0434\u0440\u0443\u0433\u0438\u0445")) {
                  var10 = 0;
               }
               break;
            case 1941432802:
               if (условие.equals("\u043e\u0434\u0438\u043d \u0440\u0430\u0437")) {
                  var10 = 3;
               }
               break;
            case 1968768437:
               if (условие.equals("\u043b\u0435\u0442\u0430\u0435\u0442")) {
                  var10 = 35;
               }
               break;
            case 2083227651:
               if (условие.equals("\u043f\u0435\u0440\u0432\u043e\u0439")) {
                  var10 = 34;
               }
               break;
            case 2109749715:
               if (условие.equals("\u043d\u0435 \u0432 \u0441\u043d\u0435\u0433\u0443")) {
                  var10 = 38;
               }
               break;
            case 2125005204:
               if (условие.equals("\u0440\u0443\u0447\u043d\u043e\u0439")) {
                  var10 = 6;
               }
               break;
            case 2133712867:
               if (условие.equals("\u0432\u0441\u0442\u0440\u0435\u0447\u0430\u043b \u0442\u043e\u0440\u0433\u043e\u0432\u0446\u0430")) {
                  var10 = 12;
               }
               break;
            case 2140946941:
               if (условие.equals("\u043d\u0430 \u0440\u0435\u043b\u044c\u0441\u044b")) {
                  var10 = 22;
               }
         }

         boolean var10000 = switch (var10) {
            case 0 -> !естьТакиеЖе(кто);
            case 1 -> встреч == 0;
            case 2 -> встреч > 0;
            case 3 -> !встречи.сказанаРаз(вид, р.текст());
            case 4 -> {
               if (кто instanceof Sheep овца && !овца.isSheared()) {
                  yield true;
               }

               yield false;
            }
            case 5 -> {
               if (кто instanceof Sheep овца && овца.isSheared()) {
                  yield true;
               }

               yield false;
            }
            case 6 -> ручной(кто);
            case 7 -> !ручной(кто);
            case 8 -> сидит(кто);
            case 9 -> !сидит(кто);
            case 10 -> сТорговцем(кто);
            case 11 -> !сТорговцем(кто);
            case 12 -> встречи.встреч(ТОРГОВЕЦ) > 0;
            case 13 -> встречи.встреч(ТОРГОВЕЦ) == 0;
            case 14, 15, 16, 17, 18, 19, 20, 21, 22 -> true;
            case 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33 -> есть.contains(условие);
            case 34 -> true;
            case 35 -> летает(кто);
            case 36 -> {
               if (кто instanceof Bat мышь && мышь.isResting()) {
                  yield true;
               }

               yield false;
            }
            case 37 -> вСнегу(кто);
            case 38 -> !вСнегу(кто);
            case 39 -> солнцеВысоко(кто);
            case 40 -> ЗадачиПорт26.фазаЛуны(кто.level()) == 0;
            default -> ОБСТАНОВКА.contains(условие) && есть.contains(условие);
         };

         boolean да = var10000;
         if (!да) {
            return false;
         }
      }

      return true;
   }

   public static boolean ручной(Entity кто) {
      return кто instanceof TamableAnimal зверь ? зверь.isTame() : кто instanceof AbstractHorse лошадь && лошадь.isTamed();
   }

   private static boolean сидит(Entity кто) {
      return кто instanceof TamableAnimal зверь && зверь.isInSittingPose();
   }

   public static boolean боится(Entity кто) {
      return БОИТСЯ.contains(имя(кто));
   }

   public static boolean боится(Identifier вид) {
      return БОИТСЯ.contains(вид);
   }

   public static boolean издалека(Entity кто) {
      return ИЗДАЛЕКА.containsKey(имя(кто));
   }

   public static double издалекаДаль(Entity кто) {
      return ИЗДАЛЕКА.getOrDefault(имя(кто), 0.0);
   }

   private static boolean летает(Entity кто) {
      return кто instanceof Bat мышь && !мышь.isResting();
   }

   private static boolean сТорговцем(Entity кто) {
      return !кто.level().getEntitiesOfClass(WanderingTrader.class, кто.getBoundingBox().inflate(16.0), Entity::isAlive).isEmpty();
   }

   public static int приоритет(Entity кто) {
      return ПРИОРИТЕТ.getOrDefault(имя(кто), 1);
   }

   public static int взгляд(Identifier вид) {
      return ВЗГЛЯД.getOrDefault(вид, 6);
   }

   private static String голос(Identifier вид) {
      return ГОЛОС.getOrDefault(вид, "\u0441\u043f\u043e\u043a\u043e\u0439\u043d\u043e");
   }

   private static boolean вСнегу(Entity кто) {
      BlockPos где = кто.blockPosition();
      return кто.level().getBiome(где).value().coldEnoughToSnow(где, кто.level().getSeaLevel());
   }

   private static boolean солнцеВысоко(Entity кто) {
      return Math.cos(ЗадачиПорт26.уголСолнца(кто.level())) >= ВЫСОКО;
   }

   private static boolean естьТакиеЖе(Entity кто) {
      EntityType<?> вид = кто.getType();
      return !кто.level().getEntities(кто, кто.getBoundingBox().inflate(16.0), рядом -> рядом.getType() == вид && рядом.isAlive()).isEmpty();
   }

   public static Identifier имя(Entity кто) {
      Identifier вид = BuiltInRegistries.ENTITY_TYPE.getKey(кто.getType());
      return ГРУППА.getOrDefault(вид, вид);
   }

   public static String зовут(Identifier вид) {
      return ЗОВУТ.getOrDefault(вид, вид.getPath());
   }

   public static Map<Identifier, String> звери() {
      return Collections.unmodifiableMap(ЗОВУТ);
   }

   public static boolean незверь(Identifier вид) {
      return НЕ_ЗВЕРИ.contains(вид) || ПОДАРКИ.contains(вид);
   }

   public static int сколько(Identifier вид) {
      return ПРО.getOrDefault(вид, List.of()).size();
   }

   public static EntityType<?> вид(Identifier имя) {
      return BuiltInRegistries.ENTITY_TYPE.getOptional(имя).orElse(null);
   }

   public record Кусок(String текст, int взгляд, String голос, int пауза, boolean моргнуть) {
      public Кусок(String текст, int взгляд, String голос) {
         this(текст, взгляд, голос, 0, false);
      }

      public Кусок(String текст, int взгляд, String голос, int пауза) {
         this(текст, взгляд, голос, пауза, false);
      }

      public boolean мурчит() {
         return this.текст.isEmpty() && "\u043c\u0443\u0440\u0447\u0438\u0442".equals(this.голос);
      }

      String слово() {
         return this.мурчит() ? "(\u043c\u0443\u0440\u0447\u0438\u0442)" : this.текст;
      }
   }

   private record Реплика(String текст, List<String> условия, List<Lines.Часть> части) {
   }

   public record Фраза(List<Lines.Кусок> куски, int взгляд, String голос, Set<String> повадки) {
      public Фраза(List<Lines.Кусок> куски, int взгляд, String голос) {
         this(куски, взгляд, голос, Set.of());
      }

      public boolean пусто() {
         return this.куски.isEmpty();
      }

      public boolean пятится() {
         return this.повадки.contains("\u043f\u044f\u0442\u0438\u0442\u0441\u044f");
      }

      public boolean неМоргает() {
         return this.повадки.contains("\u043d\u0435 \u043c\u043e\u0440\u0433\u0430\u0435\u0442");
      }

      public boolean вена() {
         return this.повадки.contains("\u0432\u0435\u043d\u0430");
      }

      public boolean тебе() {
         return this.повадки.contains("\u0442\u0435\u0431\u0435");
      }

      public boolean храбрится() {
         return this.повадки.contains("\u0445\u0440\u0430\u0431\u0440\u0438\u0442\u0441\u044f");
      }

      public boolean прячется() {
         return this.повадки.contains("\u043f\u0440\u044f\u0447\u0435\u0442\u0441\u044f");
      }

      public boolean подКровать() {
         return this.повадки.contains("\u043f\u043e\u0434 \u043a\u0440\u043e\u0432\u0430\u0442\u044c");
      }

      public boolean наРельсы() {
         return this.повадки.contains("\u043d\u0430 \u0440\u0435\u043b\u044c\u0441\u044b");
      }

      public boolean наВещи() {
         return this.повадки.contains("\u0441\u043c\u043e\u0442\u0440\u0438\u0442 \u043d\u0430 \u0432\u0435\u0449\u0438");
      }

      public Lines.Фраза тон(String взгляд, String голос) {
         Integer лицо = взгляд == null ? null : Lines.взгляд(взгляд);
         List<Lines.Кусок> вышло = new ArrayList<>();

         for (Lines.Кусок к : this.куски) {
            вышло.add(new Lines.Кусок(к.текст(), лицо != null ? лицо : к.взгляд(), голос != null ? голос : к.голос(), к.пауза(), к.моргнуть()));
         }

         return new Lines.Фраза(List.copyOf(вышло), лицо != null ? лицо : this.взгляд, голос != null ? голос : this.голос, this.повадки);
      }

      public Lines.Фраза безИспуга() {
         List<Lines.Кусок> тише = new ArrayList<>();

         for (Lines.Кусок к : this.куски) {
            тише.add(
               new Lines.Кусок(
                  к.текст(),
                  к.взгляд() == 5 ? 15 : к.взгляд(),
                  "\u0443\u0440\u043e\u043d".equals(к.голос()) ? "\u0432\u043e\u0440\u0447\u0438\u0442" : к.голос(),
                  к.пауза(),
                  к.моргнуть()
               )
            );
         }

         return new Lines.Фраза(
            List.copyOf(тише),
            this.взгляд == 5 ? 15 : this.взгляд,
            "\u0443\u0440\u043e\u043d".equals(this.голос) ? "\u0432\u043e\u0440\u0447\u0438\u0442" : this.голос,
            this.повадки
         );
      }

      /** Хозяин назвал Борю по-своему — «Я Боря» в фразах становится «Я <имя>». */
      public Lines.Фраза своёИмя(String имя) {
         if (имя == null || имя.isBlank() || имя.equals("Боря")) return this;
         String имяС = Character.toUpperCase(имя.charAt(0)) + имя.substring(1);
         java.util.regex.Pattern я = java.util.regex.Pattern.compile("(?<!\\p{L})(Я|я) Боря(?!\\p{L})");
         List<Lines.Кусок> вышло = new ArrayList<>();
         for (Lines.Кусок к : this.куски) {
            String т = я.matcher(к.текст()).replaceAll("$1 " + java.util.regex.Matcher.quoteReplacement(имяС));
            вышло.add(new Lines.Кусок(т, к.взгляд(), к.голос(), к.пауза(), к.моргнуть()));
         }
         return new Lines.Фраза(List.copyOf(вышло), this.взгляд, this.голос, this.повадки);
      }

      public Lines.Фраза подставить(Map<String, String> слова) {
         if (слова.isEmpty()) {
            return this;
         } else {
            List<Lines.Кусок> вышло = new ArrayList<>();

            for (Lines.Кусок к : this.куски) {
               String т = к.текст();

               for (Entry<String, String> с : слова.entrySet()) {
                  String метка = "{" + с.getKey() + "}";

                  int i;
                  while ((i = т.indexOf(метка)) >= 0) {
                     String до = т.substring(0, i).stripTrailing();
                     boolean сБольшой = до.isEmpty() || до.endsWith(".") || до.endsWith("!") || до.endsWith("?");
                     String слово = с.getValue();
                     if (сБольшой && !слово.isEmpty()) {
                        слово = Character.toUpperCase(слово.charAt(0)) + слово.substring(1);
                     }

                     т = т.substring(0, i) + слово + т.substring(i + метка.length());
                  }
               }

               вышло.add(new Lines.Кусок(т, к.взгляд(), к.голос(), к.пауза(), к.моргнуть()));
            }

            return new Lines.Фраза(List.copyOf(вышло), this.взгляд, this.голос, this.повадки);
         }
      }

      public String текст() {
         StringBuilder всё = new StringBuilder();

         for (Lines.Кусок к : this.куски) {
            всё.append(всё.isEmpty() ? "" : " ").append(к.слово());
         }

         return всё.toString();
      }

      public int взглядНачала() {
         return this.куски.isEmpty() ? this.взгляд : this.куски.get(0).взгляд();
      }

      public int взглядКуска(int с) {
         return с >= 0 && с < this.куски.size() ? this.куски.get(с).взгляд() : this.взгляд;
      }

      public float прогон(int с) {
         if (с >= 0 && с < this.куски.size()) {
            int лицо = this.куски.get(с).взгляд();
            int тиков = 0;

            for (int i = с; i < this.куски.size() && this.куски.get(i).взгляд() == лицо; i++) {
               тиков += Bubble.висеть(this.куски.get(i));
            }

            return тиков / 20.0F;
         } else {
            return 0.0F;
         }
      }

      public float держать(int с) {
         if (с >= 0 && с < this.куски.size()) {
            int лицо = this.куски.get(с).взгляд();
            int тиков = 0;

            for (int i = с; i < this.куски.size() && this.куски.get(i).взгляд() == лицо; i++) {
               тиков += Bubble.висеть(this.куски.get(i)) + this.куски.get(i).пауза();
            }

            return тиков / 20.0F;
         } else {
            return 0.0F;
         }
      }

      public float длится() {
         int тиков = 0;

         for (Lines.Кусок к : this.куски) {
            тиков += Bubble.висеть(к) + к.пауза();
         }

         return тиков / 20.0F;
      }
   }

   private record Часть(String текст, Integer взгляд, String голос, int пауза, boolean моргнуть) {
   }

   private record Что(Integer взгляд, String голос, String условие) {
   }
}
