/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.nodes.built.Built;
import net.donila.friend.task.Afar;
import net.donila.friend.task.Ashore;
import net.donila.friend.task.BedCarry;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fallen;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Grumble;
import net.donila.friend.task.Hide;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Tell;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Блоки;
import net.donila.friend.task.Вернуть;
import net.donila.friend.task.ГрустьОКирке;
import net.donila.friend.task.ДелаетВещи;
import net.donila.friend.task.ДержитРыбу;
import net.donila.friend.task.ДержитЦенное;
import net.donila.friend.task.Добывает;
import net.donila.friend.task.ДомойПешком;
import net.donila.friend.task.ЗаПодарком;
import net.donila.friend.task.ЗаСаженцами;
import net.donila.friend.task.Замурован;
import net.donila.friend.task.ИграетСКристаллами;
import net.donila.friend.task.Инструмент;
import net.donila.friend.task.КопаетКамень;
import net.donila.friend.task.НоваяКирка;
import net.donila.friend.task.ОтдаётРуду;
import net.donila.friend.task.ПодбираетРуду;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.ПоказываетРуду;
import net.donila.friend.task.Получил;
import net.donila.friend.task.ПослеСна;
import net.donila.friend.task.Прислушивается;
import net.donila.friend.task.ПроситКусочек;
import net.donila.friend.task.ПроситсяВШахту;
import net.donila.friend.task.ПроситсяДнём;
import net.donila.friend.task.ПроситсяНочью;
import net.donila.friend.task.Разглядывает;
import net.donila.friend.task.Разгрузиться;
import net.donila.friend.task.Разгрузка;
import net.donila.friend.task.Разобрать;
import net.donila.friend.task.РудаВСундук;
import net.donila.friend.task.РудуТебе;
import net.donila.friend.task.СажаетРощу;
import net.donila.friend.task.СаженцыВСундук;
import net.donila.friend.task.СамВШахту;
import net.donila.friend.task.Тушится;
import net.donila.friend.task.УВхода;
import net.donila.friend.task.Уступает;
import net.donila.friend.task.УчитсяКопать;
import net.donila.friend.task.Цветок;
import net.donila.friend.task.Ягоды;

public final class Tasks {
    private static final int BROKEN_TICKS = 600;
    static final Set<String> ВЫКЛЮЧЕНЫ = Set.of("Поесть");
    private final List<Task> all;
    private Task current;
    private Task вытесняет;
    private final Map<Task, Long> retryAfter = new IdentityHashMap<>();
    private long tickNumber;
    private long looseFaults;
    private long looseFaultLogAfter;

    /** Экземпляр занятия заданного класса (для сохранения состояния из mixin). */
    public <T extends Task> T найти(Class<T> тип) {
        for (Task t : this.all) if (тип.isInstance(t)) return тип.cast(t);
        return null;
    }

    private Tasks(List<Task> tasks) {
        this.all = new ArrayList<Task>(tasks);
        this.all.sort(Comparator.comparingInt(Task::rank).reversed());
    }

    public static Tasks forBorya() {
        ArrayList<Task> tasks = new ArrayList<Task>(List.of(new Fallen(), new Faint(), new Тушится(), new Fight(), new Foe(), new Воюет(), new ВедётДомой(), new Замурован(), new Разгрузиться(), new ДомойПешком(), new УчитсяКопать(), new ГрустьОКирке(), new НоваяКирка(), new РудуТебе(), new ПослеСна(), new Уступает(), new Цветок(), new ПоказываетРуду(), new КАлмазам(), new ПодбираетРуду(), new Добывает(), new Прислушивается(), new ОтдаётРуду(), new Разглядывает(), new ИграетСКристаллами(), new Ягоды(), new ДержитРыбу(), new ЗаПодарком(), new Получил(), new Вернуть(), new Инструмент(), new ДержитЦенное(), new ЕдаТебе(), new Поесть(), new СорватьПоПути(), new ПроситКусочек(), new ПроситсяВШахту(), new ПроситсяДнём(), new ПроситсяНочью(), new ДомойСРудой(), new ВЛодку(), new Встречает(), new ДелитсяЕдой(), new Подарки(), new Прикрывает(), new ЛучшийДруг(), new Сторож(), new Ревнует(), new РевнуетКЗверю(), new Замечает(), new Вспоминает(), new КормитПитомцев(), new ПровожаетЗверей(), new Приручает(), new СМилыми(), new Follow(), new Boom(), new Ashore(), new Fear(), new Sleep(), new Pickup(), new BedCarry(), new Grumble(), new Tell(), new Hide(), new Рыбалка(), new Wood(), new СамВШахту(), new Afar(), new Разобрать(), new Разгрузка(), new РудаВСундук(), new ЗаСаженцами(), new СажаетРощу(), new Урожай(), new Грядка(), new ГрядкиМодов(), new Кухня(Кухня.Режим.ЕДА), new Кухня(Кухня.Режим.ВИНО), new ДикиеКультуры(), new Подкормка(), new Готовит("пекарь"), new Готовит("повар"), new Срезает("тыквы"), new Срезает("тростник"), new Срезает("ягоды"), new ЯйцаПерья("garden", "яблоки", java.util.Set.of("apple"), "подбирает яблоки", 24), new ЗапасСтаду(), new Куры(), new ЯйцаПерья(), new ЗаЖивотными("стрижка"), new ЯйцаПерья("herd", "стрижка", java.util.Set.of("white_wool", "orange_wool", "magenta_wool", "light_blue_wool", "yellow_wool", "lime_wool", "pink_wool", "gray_wool", "light_gray_wool", "cyan_wool", "purple_wool", "blue_wool", "brown_wool", "green_wool", "red_wool", "black_wool"), "подбирает шерсть", 16), new ЗаЖивотными("дойка"), new ЗаЖивотными("лошади"), new ДобычуВСундук(), new Пастух(), new НаПоводке(), new Загон(), new УрожайМодовВСундук(), new ПорядокВСундуках(), new Куры("коровы", net.minecraft.world.entity.animal.cow.Cow.class, net.minecraft.world.entity.animal.sheep.Sheep.class), new Куры("свиньи", net.minecraft.world.entity.animal.pig.Pig.class, net.minecraft.world.entity.animal.rabbit.Rabbit.class), new СаженцыВСундук(), new КопаетКамень(), new Блоки(), new ДелаетВещи(), new HomeIdle(), new УВхода(), new NothingToDo()));
        for (Task нарисованное : Built.all()) {
            if (ВЫКЛЮЧЕНЫ.contains(нарисованное.name())) continue;
            tasks.add(нарисованное);
        }
        return new Tasks(tasks);
    }

    public boolean безДела() {
        return this.current == null || this.current instanceof Follow || this.current instanceof NothingToDo || this.current instanceof HomeIdle || this.current instanceof УВхода || this.current instanceof Блоки;
    }

    public boolean стоитЗаТобой(BoryaEntity who) {
        Follow за;
        Task task = this.current;
        return task instanceof Follow && (за = (Follow)task).стоитРядом(who);
    }

    public boolean ведётВТоннеле(BoryaEntity who) {
        Follow за;
        Task task = this.current;
        return task instanceof Follow && (за = (Follow)task).ведётВТоннеле(who);
    }

    public boolean заТобой() {
        return this.current instanceof Follow;
    }

    public Task current() {
        return this.current;
    }

    public Task вытесняет() {
        return this.вытесняет;
    }

    public String откуда() {
        if (this.current == null) {
            return null;
        }
        String где = this.current.откуда();
        return где != null ? где : this.current.getClass().getSimpleName() + ".claims";
    }

    public String now() {
        if (this.current == null) {
            return "—";
        }
        String doing = this.current.doing();
        return doing.isEmpty() ? this.current.name() : this.current.name() + " · " + doing;
    }

    public void tick(BoryaEntity who) {
        ++this.tickNumber;
        try {
            this.step(who);
        }
        catch (RuntimeException fault) {
            this.fault(who, fault);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void step(BoryaEntity who) {
        if (who.ordered()) {
            this.drop(who, "приказ человека", true);
            return;
        }
        if (who.fleeing()) {
            this.drop(who, "жар — отходит", true);
            return;
        }
        if (who.выбирается()) {
            this.drop(who, "застрял — выбирается", true);
            return;
        }
        Task ended = null;
        if (this.current != null && this.current.done(who)) {
            ended = this.current;
            this.drop(who, "кончилось само", false);
            who.освободился();
        }
        for (Task task : this.all) {
            if (this.current != null && task.rank() <= this.current.rank()) break;
            if (task == ended || tickNumber < retryAfter.getOrDefault(task, 0L)) continue;
            try {
                if (!task.claims(who)) continue;
            } catch (RuntimeException fault) {
                quarantine(task, fault);
                continue;
            }
            if (this.current != null && this.current.держит(who) && task.rank() < 60) break;
            this.вытесняет = task;
            try {
                this.drop(who, "важнее «" + task.name() + "»", true);
            }
            finally {
                this.вытесняет = null;
            }
            this.current = task;
            McFriend.LOGGER.info("Боря: взялся за «{}»", (Object)task.name());
            task.begin(who);
            break;
        }
        if (this.current != null) {
            this.current.tick(who);
        }
    }

    public void прервать(BoryaEntity who, String why) {
        try {
            this.drop(who, why, true);
        }
        catch (RuntimeException fault) {
            this.fault(who, fault);
        }
    }

    private void drop(BoryaEntity who, String why, boolean прервали) {
        if (this.current == null) {
            return;
        }
        Task was = this.current;
        this.current = null;
        McFriend.LOGGER.info("Боря: бросил «{}» — {}", (Object)was.name(), (Object)why);
        try {
            if (прервали && !(was instanceof Foe && this.вытесняет instanceof Fight)) {
                who.bubble().оборвать(was);
            }
        } catch (RuntimeException fault) {
            quarantine(was, fault);
        } finally {
            try {
                was.end(who);
            } catch (RuntimeException fault) {
                quarantine(was, fault);
                who.stop();
            }
        }
    }

    private void fault(BoryaEntity who, RuntimeException fault) {
        Task was = this.current;
        this.current = null;
        if (was == null) {
            // Ошибка вне занятия может повторяться каждый тик: полный стек — раз в BROKEN_TICKS.
            ++this.looseFaults;
            if (this.tickNumber >= this.looseFaultLogAfter) {
                McFriend.LOGGER.error("Ошибка выбора занятия Бори (повторов с прошлой записи: " + this.looseFaults + ")", fault);
                this.looseFaults = 0;
                this.looseFaultLogAfter = this.tickNumber + BROKEN_TICKS;
            }
            return;
        }
        quarantine(was, fault);
        try {
            who.bubble().оборвать(was);
        } catch (RuntimeException cleanup) {
            McFriend.LOGGER.error("Не удалось прервать реплику", cleanup);
        } finally {
            try {
                was.end(who);
            } catch (RuntimeException cleanup) {
                McFriend.LOGGER.error("Не удалось завершить занятие " + was.name(), cleanup);
            } finally {
                who.stop();
            }
        }
    }

    private void quarantine(Task task, RuntimeException fault) {
        retryAfter.put(task, tickNumber + BROKEN_TICKS + 1);
        McFriend.LOGGER.error("Боря: занятие «" + task.name() + "» отложено после ошибки", fault);
    }
}
