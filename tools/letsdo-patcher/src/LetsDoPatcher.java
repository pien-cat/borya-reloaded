// Патчер Let's Do → Minecraft 26.3 (Fabric).
// Сам не содержит модов: скачивает официальные jar 1.21.1 с Modrinth (или берёт
// их из папки), сверяет SHA-1 и накладывает бинарную разницу до версии 26.3.
// Copyright (c) 2026 silentaloud. Все права защищены.

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

public class LetsDoPatcher {

    // ---------- формат патча ----------
    // patches/<id>.bin (deflate): magic "LDP1", srcName, srcSha1, srcUrl, outName,
    // outSha256 (содержимого), count, затем записи: name, kind(0=как в оригинале,1=дельта), [дельта].
    // Дельта: ops: 1=copy(off,len) из словаря (все файлы оригинала по имени, подряд), 2=insert(len,bytes), 0=конец.

    static final int K = 8;

    // ---------- точка входа ----------
    public static void main(String[] a) throws Exception {
        if (a.length > 0 && a[0].equals("make")) { make(a); return; }
        Path out = null, from = null;
        boolean cli = a.length > 0 || java.awt.GraphicsEnvironment.isHeadless();
        for (int i = 0; i < a.length; i++) {
            if (a[i].equals("--out") && i + 1 < a.length) out = Path.of(a[++i]);
            else if (a[i].equals("--from") && i + 1 < a.length) from = Path.of(a[++i]);
            else if (a[i].equals("--help") || a[i].equals("-h")) { usage(); return; }
        }
        if (cli) {
            if (out == null) out = Path.of("letsdo-26.3");
            int rc = applyAll(out, from, System.out::println) ? 0 : 1;
            System.exit(rc);
        } else Gui.start();
    }

    static void usage() {
        System.out.println("""
            Let's Do → Minecraft 26.3 patcher
              java -jar letsdo-26.3-patcher.jar                 окно
              java -jar letsdo-26.3-patcher.jar --out <папка>   без окна; по умолчанию ./letsdo-26.3
                 --from <папка>  взять официальные jar 1.21.1 из папки, а не качать с Modrinth
            """);
    }

    interface Log { void line(String s); }

    // ---------- применение ----------
    static boolean applyAll(Path out, Path from, Log log) {
        try {
            Files.createDirectories(out);
            List<String> ids = new ArrayList<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(
                    LetsDoPatcher.class.getResourceAsStream("/patches/list.txt"), "UTF-8"))) {
                for (String s; (s = r.readLine()) != null; ) if (!s.isBlank()) ids.add(s.trim());
            }
            for (String id : ids) applyOne(id, out, from, log);
            log.line("Готово. Jar лежат в: " + out.toAbsolutePath());
            log.line("Положи их в папку mods вместе с Architectury и Cloth Config под 26.3.");
            return true;
        } catch (Exception e) {
            log.line("ОШИБКА: " + e.getMessage());
            return false;
        }
    }

    static void applyOne(String id, Path out, Path from, Log log) throws Exception {
        DataInputStream in = new DataInputStream(new BufferedInputStream(new InflaterInputStream(
                LetsDoPatcher.class.getResourceAsStream("/patches/" + id + ".bin"))));
        if (in.readInt() != 0x4C445031) throw new IOException("битый патч " + id);
        String srcName = in.readUTF(), srcSha1 = in.readUTF(), srcUrl = in.readUTF();
        String outName = in.readUTF(), outSha = in.readUTF();
        byte[] src = obtain(srcName, srcSha1, srcUrl, from, log);
        Map<String, byte[]> orig = readZip(src);
        byte[] dict = dictionary(orig);
        Map<String, Integer> offs = offsets(orig);

        int n = in.readInt();
        Path tmp = out.resolve(outName + ".part");
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (ZipOutputStream zo = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            for (int i = 0; i < n; i++) {
                String name = in.readUTF();
                int kind = in.read();
                byte[] data;
                if (kind == 0) {
                    data = orig.get(name);
                    if (data == null) throw new IOException("в оригинале нет " + name);
                } else data = undelta(in, dict);
                md.update(name.getBytes("UTF-8")); md.update((byte) 0); md.update(data);
                ZipEntry e = new ZipEntry(name);
                e.setTime(315532800000L);
                zo.putNextEntry(e); zo.write(data); zo.closeEntry();
            }
        }
        String got = hex(md.digest());
        if (!got.equals(outSha)) { Files.deleteIfExists(tmp); throw new IOException(outName + ": результат не сошёлся с эталоном"); }
        Files.move(tmp, out.resolve(outName), StandardCopyOption.REPLACE_EXISTING);
        log.line("OK  " + outName);
    }

    static byte[] obtain(String name, String sha1, String url, Path from, Log log) throws Exception {
        List<Path> places = new ArrayList<>();
        if (from != null) places.add(from.resolve(name));
        places.add(Path.of(name));
        for (Path p : places) if (Files.isRegularFile(p)) {
            byte[] b = Files.readAllBytes(p);
            if (hex(MessageDigest.getInstance("SHA-1").digest(b)).equals(sha1)) { log.line("Взят " + p); return b; }
            log.line("Не тот файл (SHA-1 не совпал): " + p);
        }
        if (from != null) throw new IOException("нет " + name + " в " + from);
        log.line("Качаю " + name + " с Modrinth…");
        HttpClient c = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
        HttpResponse<byte[]> r = c.send(HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", "letsdo-26.3-patcher").build(), HttpResponse.BodyHandlers.ofByteArray());
        if (r.statusCode() != 200) throw new IOException(name + ": HTTP " + r.statusCode());
        byte[] b = r.body();
        if (!hex(MessageDigest.getInstance("SHA-1").digest(b)).equals(sha1))
            throw new IOException(name + ": SHA-1 не совпал, файл на Modrinth не тот");
        return b;
    }

    static byte[] undelta(DataInputStream in, byte[] dict) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (int op; (op = in.read()) != 0; ) {
            if (op == 1) { int off = vin(in), len = vin(in); o.write(dict, off, len); }
            else if (op == 2) { int len = vin(in); byte[] b = new byte[len]; in.readFully(b); o.write(b); }
            else throw new IOException("битая дельта");
        }
        return o.toByteArray();
    }

    // ---------- общие ----------
    static Map<String, byte[]> readZip(byte[] jar) throws IOException {
        Map<String, byte[]> m = new TreeMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; )
                if (!e.isDirectory()) m.put(e.getName(), z.readAllBytes());
        }
        return m;
    }

    static List<String> order(byte[] jar) throws IOException {
        List<String> l = new ArrayList<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) if (!e.isDirectory()) l.add(e.getName());
        }
        return l;
    }

    static byte[] dictionary(Map<String, byte[]> orig) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte[] b : orig.values()) o.writeBytes(b);
        return o.toByteArray();
    }

    static Map<String, Integer> offsets(Map<String, byte[]> orig) {
        Map<String, Integer> m = new HashMap<>(); int p = 0;
        for (var e : orig.entrySet()) { m.put(e.getKey(), p); p += e.getValue().length; }
        return m;
    }

    static int vin(DataInputStream in) throws IOException {
        int r = 0, s = 0;
        while (true) { int b = in.read(); if (b < 0) throw new EOFException(); r |= (b & 0x7f) << s; if (b < 0x80) return r; s += 7; }
    }

    static void vout(DataOutputStream o, int v) throws IOException {
        while ((v & ~0x7f) != 0) { o.write((v & 0x7f) | 0x80); v >>>= 7; }
        o.write(v);
    }

    static String hex(byte[] d) { StringBuilder s = new StringBuilder(); for (byte b : d) s.append(String.format("%02x", b)); return s.toString(); }

    // ---------- сборка патча (для автора) ----------
    // make <id> <официальный.jar> <url> <наш.jar> <выход.bin>
    static void make(String[] a) throws Exception {
        String id = a[1]; Path srcP = Path.of(a[2]); String url = a[3]; Path dstP = Path.of(a[4]); Path outP = Path.of(a[5]);
        byte[] src = Files.readAllBytes(srcP), dst = Files.readAllBytes(dstP);
        Map<String, byte[]> orig = readZip(src), target = readZip(dst);
        byte[] dict = dictionary(orig);
        Map<String, Integer> offs = offsets(orig);
        Index idx = new Index(dict);
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        List<String> names = order(dst);
        for (String nm : names) { md.update(nm.getBytes("UTF-8")); md.update((byte) 0); md.update(target.get(nm)); }

        long copied = 0, inserted = 0;
        try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new DeflaterOutputStream(
                Files.newOutputStream(outP), new Deflater(9))))) {
            o.writeInt(0x4C445031);
            o.writeUTF(srcP.getFileName().toString());
            o.writeUTF(hex(MessageDigest.getInstance("SHA-1").digest(src)));
            o.writeUTF(url);
            o.writeUTF(dstP.getFileName().toString());
            o.writeUTF(hex(md.digest()));
            o.writeInt(names.size());
            for (String nm : names) {
                byte[] t = target.get(nm);
                o.writeUTF(nm);
                if (Arrays.equals(orig.get(nm), t)) { o.write(0); copied += t.length; continue; }
                o.write(1);
                Integer same = offs.get(nm);
                long[] st = idx.encode(t, o, same == null ? -1 : same, same == null ? 0 : orig.get(nm).length);
                copied += st[0]; inserted += st[1];
                o.write(0);
            }
        }
        System.out.printf("%s: %d файлов, скопировано из оригинала %d байт, своих вставок %d байт, патч %d байт%n",
                id, names.size(), copied, inserted, Files.size(outP));
    }

    static final class Index {
        final byte[] d; final int[] head, prev; static final int BITS = 22;
        Index(byte[] d) {
            this.d = d; head = new int[1 << BITS]; prev = new int[Math.max(1, d.length)];
            Arrays.fill(head, -1);
            for (int i = 0; i + K <= d.length; i++) { int h = hash(d, i); prev[i] = head[h]; head[h] = i; }
        }
        static int hash(byte[] b, int i) {
            long x = 0; for (int k = 0; k < K; k++) x = x * 0x100000001B3L + (b[i + k] & 0xff);
            return (int) ((x ^ (x >>> 29)) * 0x9E3779B97F4A7C15L >>> (64 - BITS));
        }
        // ищет сначала в старой версии того же файла, потом во всём словаре
        long[] encode(byte[] t, DataOutputStream o, int sameOff, int sameLen) throws IOException {
            long cp = 0, ins = 0; int lit = 0, i = 0;
            while (i < t.length) {
                int bestLen = 0, bestOff = 0;
                if (i + K <= t.length) {
                    int h = hash(t, i), chain = 0;
                    for (int p = head[h]; p >= 0 && chain < 256; p = prev[p], chain++) {
                        int l = 0; while (i + l < t.length && p + l < d.length && t[i + l] == d[p + l]) l++;
                        boolean inSame = p >= sameOff && p < sameOff + sameLen;
                        if (l > bestLen || (l == bestLen && inSame)) { bestLen = l; bestOff = p; }
                        if (l > 4096) break;
                    }
                }
                if (bestLen >= 12) {
                    if (lit > 0) { o.write(2); vout(o, lit); o.write(t, i - lit, lit); ins += lit; lit = 0; }
                    o.write(1); vout(o, bestOff); vout(o, bestLen); cp += bestLen; i += bestLen;
                } else { lit++; i++; }
            }
            if (lit > 0) { o.write(2); vout(o, lit); o.write(t, i - lit, lit); ins += lit; }
            return new long[]{cp, ins};
        }
    }

    // ---------- окно ----------
    static final class Gui {
        static void start() {
            javax.swing.SwingUtilities.invokeLater(() -> {
                var f = new javax.swing.JFrame("Let's Do → Minecraft 26.3");
                var area = new javax.swing.JTextArea(14, 60); area.setEditable(false);
                var dir = new javax.swing.JTextField(Path.of(System.getProperty("user.home"), "letsdo-26.3").toString());
                var pick = new javax.swing.JButton("Папка…");
                var go = new javax.swing.JButton("Собрать jar под 26.3");
                pick.addActionListener(e -> {
                    var ch = new javax.swing.JFileChooser(dir.getText());
                    ch.setFileSelectionMode(javax.swing.JFileChooser.DIRECTORIES_ONLY);
                    if (ch.showOpenDialog(f) == javax.swing.JFileChooser.APPROVE_OPTION) dir.setText(ch.getSelectedFile().toString());
                });
                go.addActionListener(e -> {
                    go.setEnabled(false);
                    Log log = s -> javax.swing.SwingUtilities.invokeLater(() -> area.append(s + "\n"));
                    new Thread(() -> {
                        applyAll(Path.of(dir.getText()), null, log);
                        javax.swing.SwingUtilities.invokeLater(() -> go.setEnabled(true));
                    }).start();
                });
                var top = new javax.swing.JPanel(new java.awt.BorderLayout(6, 6));
                top.add(new javax.swing.JLabel("Куда сложить (можно сразу папку mods):"), java.awt.BorderLayout.NORTH);
                top.add(dir, java.awt.BorderLayout.CENTER); top.add(pick, java.awt.BorderLayout.EAST);
                area.setText("Патчер качает официальные Let's Do 1.21.1 с Modrinth\nи переделывает их под Minecraft 26.3 у тебя на компьютере.\n\n");
                f.setLayout(new java.awt.BorderLayout(6, 6));
                f.add(top, java.awt.BorderLayout.NORTH);
                f.add(new javax.swing.JScrollPane(area), java.awt.BorderLayout.CENTER);
                f.add(go, java.awt.BorderLayout.SOUTH);
                f.setDefaultCloseOperation(javax.swing.JFrame.EXIT_ON_CLOSE);
                f.pack(); f.setLocationRelativeTo(null); f.setVisible(true);
            });
        }
    }
}
