import java.io.*;
import java.util.zip.*;
import org.objectweb.asm.*;

/** Копия игры, где всё public — только чтобы javac проверял код без access widener'ов Fabric.
 *  В рантайме их честно применяет загрузчик. */
public class AllPublic {
    static int pub(int a) { return (a & Opcodes.ACC_PROTECTED) != 0 ? a : (a & ~Opcodes.ACC_PRIVATE) | Opcodes.ACC_PUBLIC; }
    public static void main(String[] args) throws Exception {
        try (ZipInputStream in = new ZipInputStream(new FileInputStream(args[0]));
             ZipOutputStream out = new ZipOutputStream(new FileOutputStream(args[1]))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                byte[] b = in.readAllBytes();
                if (e.getName().endsWith(".class")) {
                    ClassReader r = new ClassReader(b);
                    ClassWriter w = new ClassWriter(0);
                    r.accept(new ClassVisitor(Opcodes.ASM9, w) {
                        public void visit(int v, int a, String n, String s, String sup, String[] i) { super.visit(v, pub(a), n, s, sup, i); }
                        public void visitInnerClass(String n, String o, String in2, int a) { super.visitInnerClass(n, o, in2, pub(a)); }
                        public FieldVisitor visitField(int a, String n, String d, String s, Object v) { return super.visitField(pub(a), n, d, s, v); }
                        public MethodVisitor visitMethod(int a, String n, String d, String s, String[] x) { return super.visitMethod(pub(a), n, d, s, x); }
                    }, 0);
                    b = w.toByteArray();
                }
                out.putNextEntry(new ZipEntry(e.getName()));
                out.write(b);
            }
        }
    }
}
