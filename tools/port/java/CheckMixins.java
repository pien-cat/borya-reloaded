import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Статическая проверка: у каждого инжектора миксина Бори (method = ...) есть хоть один метод-цель.
 *  CheckMixins <jar мода> <jar игры> — печатает промахи; код выхода 1, если они есть.
 *  Ловит то, что иначе вылезает по одному на запуске: кириллица без регулярки, сменившиеся
 *  номера лямбд, переименованные методы игры. */
public class CheckMixins {
    static Map<String, ClassNode> classes = new HashMap<>();

    static void load(String jar, boolean code) throws IOException {
        try (ZipInputStream in = new ZipInputStream(new FileInputStream(jar))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (!e.getName().endsWith(".class")) continue;
                ClassNode n = new ClassNode();
                new ClassReader(in.readAllBytes()).accept(n, code ? ClassReader.SKIP_DEBUG : ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                classes.put(n.name, n);
            }
        }
    }

    static List<MethodNode> methods(String owner) {
        List<MethodNode> out = new ArrayList<>();
        // Mixin ищет метод цели только в самом классе-цели, не в родителях (12.12: СонБезХозяина → hurt прошёл проверку, упал в игре)
        ClassNode c = classes.get(owner);
        if (c != null) out.addAll(c.methods);
        return out;
    }

    static List<MethodNode> pick(String sel, List<MethodNode> ms) {
        List<MethodNode> out = new ArrayList<>();
        for (MethodNode m : ms) if (matches(sel, List.of(m))) out.add(m);
        return out;
    }

    static boolean calls(MethodNode m, String target) {
        if (m.instructions == null || m.instructions.size() == 0) return true;  // кода нет — не судим
        String owner = target.substring(1, target.indexOf(';'));
        String rest = target.substring(target.indexOf(';') + 1);
        String name = rest.contains("(") ? rest.substring(0, rest.indexOf('(')) : rest;
        String desc = rest.contains("(") ? rest.substring(rest.indexOf('(')) : null;
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode x && x.owner.equals(owner) && x.name.equals(name) && (desc == null || x.desc.equals(desc))) return true;
        return false;
    }

    static boolean matches(String sel, List<MethodNode> ms) {
        String s = sel;
        if (s.startsWith("L") && s.contains(";")) s = s.substring(s.indexOf(';') + 1);
        if (s.startsWith("/")) {
            int end = s.indexOf('/', 1);
            while (end > 0 && s.charAt(end - 1) == '\\') end = s.indexOf('/', end + 1);
            Pattern p = Pattern.compile(s.substring(1, end));
            Matcher dm = Pattern.compile("desc=/(.*)/").matcher(s.substring(end + 1));
            Pattern d = dm.find() ? Pattern.compile(dm.group(1)) : null;
            for (MethodNode m : ms) if (p.matcher(m.name).find() && (d == null || d.matcher(m.desc).find())) return true;
            return false;
        }
        String name = s.contains("(") ? s.substring(0, s.indexOf('(')) : s;
        String desc = s.contains("(") ? s.substring(s.indexOf('(')) : null;
        if (name.contains(":")) name = name.substring(0, name.indexOf(':'));
        for (MethodNode m : ms) if (m.name.equals(name) && (desc == null || m.desc.equals(desc))) return true;
        return false;
    }

    static String invokeTarget(AnnotationNode inj) {
        for (int i = 0; i < inj.values.size(); i += 2) {
            if (!inj.values.get(i).equals("at")) continue;
            Object at = inj.values.get(i + 1);
            AnnotationNode a = (AnnotationNode) (at instanceof List<?> l ? l.get(0) : at);
            String v = null, tg = null;
            for (int k = 0; k < a.values.size(); k += 2) {
                if (a.values.get(k).equals("value")) v = (String) a.values.get(k + 1);
                if (a.values.get(k).equals("target")) tg = (String) a.values.get(k + 1);
            }
            if ("INVOKE".equals(v) && tg != null && tg.startsWith("L") && tg.contains(";")) return tg;
        }
        return null;
    }

    static int checkAt(ClassNode c, MethodNode m, AnnotationNode at) {
        if (at.values == null) return 0;
        String target = null;
        for (int i = 0; i < at.values.size(); i += 2) if (at.values.get(i).equals("target")) target = (String) at.values.get(i + 1);
        if (target == null || !target.startsWith("L") || !target.contains(";")) return 0;
        String owner = target.substring(1, target.indexOf(';'));
        if (!classes.containsKey(owner)) return 0;  // не наш и не игры — не проверяем
        String rest = target.substring(target.indexOf(';') + 1);
        boolean field = rest.contains(":");
        String name = field ? rest.substring(0, rest.indexOf(':')) : rest.contains("(") ? rest.substring(0, rest.indexOf('(')) : rest;
        String desc = field ? rest.substring(rest.indexOf(':') + 1) : rest.contains("(") ? rest.substring(rest.indexOf('(')) : null;
        Deque<String> todo = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            ClassNode k = classes.get(todo.pop());
            if (k == null || !seen.add(k.name)) continue;
            if (field) { for (FieldNode f : k.fields) if (f.name.equals(name) && f.desc.equals(desc)) return 0; }
            else for (MethodNode x : k.methods) if (x.name.equals(name) && (desc == null || x.desc.equals(desc))) return 0;
            if (k.superName != null) todo.add(k.superName);
            todo.addAll(k.interfaces);
        }
        System.out.println("НЕТ @At " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " → " + target);
        return 1;
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] a) throws Exception {
        load(a[1], false);
        load(a[0], true);
        int bad = 0, checked = 0;
        for (ClassNode c : new ArrayList<>(classes.values())) {
            if (c.invisibleAnnotations == null) continue;
            List<String> targets = new ArrayList<>();
            for (AnnotationNode an : c.invisibleAnnotations) {
                if (!an.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || an.values == null) continue;
                for (int i = 0; i < an.values.size(); i += 2) {
                    Object v = an.values.get(i + 1);
                    if (an.values.get(i).equals("value")) for (Object t : (List<Object>) v) targets.add(((Type) t).getInternalName());
                    if (an.values.get(i).equals("targets")) for (Object t : (List<Object>) v) targets.add(((String) t).replace('.', '/'));
                }
            }
            if (targets.isEmpty()) continue;
            for (MethodNode m : c.methods) {
                if (m.visibleAnnotations == null) continue;
                for (AnnotationNode an : m.visibleAnnotations) {
                    if (!an.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") && !an.desc.startsWith("Lcom/llamalad7/mixinextras/injector/")) continue;
                    if (an.values == null) continue;
                    for (int i = 0; i < an.values.size(); i += 2) {
                        if (an.values.get(i).equals("at")) {
                            Object at = an.values.get(i + 1);
                            List<Object> ats = at instanceof List ? (List<Object>) at : List.of(at);
                            for (Object o : ats) bad += checkAt(c, m, (AnnotationNode) o);
                        }
                        if (!an.values.get(i).equals("method")) continue;
                        for (Object sel : (List<Object>) an.values.get(i + 1)) {
                            checked++;
                            boolean ok = false;
                            for (String t : targets) if (matches((String) sel, methods(t))) { ok = true; break; }
                            if (!ok) { bad++; System.out.println("НЕТ ЦЕЛИ " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " → " + sel + " в " + targets); continue; }
                            String inv = invokeTarget(an);
                            if (inv == null) continue;
                            boolean has = false;
                            for (String t : targets) for (MethodNode x : pick((String) sel, methods(t))) if (calls(x, inv)) has = true;
                            if (!has) { bad++; System.out.println("НЕТ ВЫЗОВА " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name + " → в " + sel + " нет " + inv); }
                        }
                    }
                }
            }
        }
        System.out.println("проверено селекторов: " + checked + ", без цели: " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
