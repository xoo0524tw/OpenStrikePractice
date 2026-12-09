import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import org.objectweb.asm.tree.*;

import java.io.*;
import java.util.*;
import java.util.jar.*;

/**
 * Generates deps/provided-api-stubs.jar (compile-only, never shaded): 1. Merges spigot-api 1.8.8
 * (base) + paper-api 1.21.4 (newer API methods & classes) with name+paramDesc deduplication so
 * multi-version Bukkit/Paper calls compile cleanly. 2. Copies referenced NMS/CraftBukkit classes
 * from local spigot 1.8.8, 1.12.2, 1.13.2, 1.14.4, 1.15.2, 1.16.5 jars. 3. Remaps v1_8_R3 NMS/CB
 * classes to v1_9_R2 (plus v1_9_R2 specific signatures used by NMS_1_9_R2). 4. Emits
 * BadlionClientTimerAPI (Timer, TimerApi) stubs.
 */
public class BuildApiStubs {

    private static final String M2 =
            System.getProperty(
                    "maven.repo.local", System.getProperty("user.home") + "\\.m2\\repository");

    public static void main(String[] args) throws Exception {
        if (args.length != 1)
            throw new IllegalArgumentException("Usage: BuildApiStubs <new-output.jar>");
        File outJar = new File(args[0]);
        if (outJar.exists()) throw new IllegalArgumentException("Output already exists: " + outJar);
        outJar.getParentFile().mkdirs();

        File spigotApi18 =
                new File(
                        M2
                                + "\\org\\spigotmc\\spigot-api\\1.8.8-R0.1-SNAPSHOT\\spigot-api-1.8.8-R0.1-SNAPSHOT.jar");
        File paperApi121 =
                new File(
                        M2
                                + "\\io\\papermc\\paper\\paper-api\\1.21.4-R0.1-SNAPSHOT\\paper-api-1.21.4-R0.1-SNAPSHOT.jar");

        File[] nmsJars =
                new File[] {
                    new File(
                            M2
                                    + "\\org\\spigotmc\\spigot\\1.8.8-R0.1-SNAPSHOT\\spigot-1.8.8-R0.1-SNAPSHOT.jar"),
                    new File(
                            M2
                                    + "\\org\\spigotmc\\spigot\\1.12.2-R0.1-SNAPSHOT\\spigot-1.12.2-R0.1-SNAPSHOT.jar"),
                    new File(
                            M2
                                    + "\\org\\spigotmc\\spigot\\1.13.2-R0.1-SNAPSHOT\\spigot-1.13.2-R0.1-SNAPSHOT.jar"),
                    new File(
                            M2
                                    + "\\org\\spigotmc\\spigot\\1.14.4-R0.1-SNAPSHOT\\spigot-1.14.4-R0.1-SNAPSHOT.jar"),
                    new File(
                            M2
                                    + "\\org\\spigotmc\\spigot\\1.15.2-R0.1-SNAPSHOT\\spigot-1.15.2-R0.1-SNAPSHOT.jar"),
                    new File(
                            M2
                                    + "\\org\\spigotmc\\spigot\\1.16.5-R0.1-SNAPSHOT\\spigot-1.16.5-R0.1-SNAPSHOT.jar"),
                };

        List<File> required = new ArrayList<>(Arrays.asList(nmsJars));
        required.add(spigotApi18);
        required.add(paperApi121);
        for (File input : required) {
            if (!input.isFile())
                throw new FileNotFoundException("Required API input is missing: " + input);
        }

        Map<String, byte[]> outClasses = new LinkedHashMap<>();

        // 1. Load spigot-api 1.8.8 as base and merge paper-api 1.21.4 methods/fields/new classes
        Map<String, ClassNode> base18 = readAllClasses(spigotApi18);
        Map<String, ClassNode> modern121 = readAllClasses(paperApi121);

        int mergedCount = 0;
        int addedModernCount = 0;

        for (Map.Entry<String, ClassNode> e : modern121.entrySet()) {
            String name = e.getKey();
            ClassNode mod = e.getValue();
            // Skip module-info or package-info collisions
            if (name.equals("module-info") || name.endsWith("/package-info")) continue;

            ClassNode base = base18.get(name);
            if (base == null) {
                // Copy newer-version-only org/bukkit/** and io/papermc/paper/** classes
                if (name.startsWith("org/bukkit/")
                        || name.startsWith("io/papermc/paper/")
                        || name.startsWith("com/destroystokyo/paper/")) {
                    // Add legacy 1.12-1.20 Particle enum constants removed in 1.21 (e.g.
                    // CRIT_MAGIC)
                    if (name.equals("org/bukkit/Particle")) {
                        mod.fields.add(
                                new FieldNode(
                                        Opcodes.ACC_PUBLIC
                                                | Opcodes.ACC_STATIC
                                                | Opcodes.ACC_FINAL
                                                | Opcodes.ACC_ENUM,
                                        "CRIT_MAGIC",
                                        "Lorg/bukkit/Particle;",
                                        null,
                                        null));
                    }
                    outClasses.put(name, toBytes(mod));
                    addedModernCount++;
                }
            } else {
                // Merge missing methods (dedup by name + paramDesc) and enum constants / static
                // fields
                Set<String> existingMethods = new HashSet<>();
                for (MethodNode m : base.methods) {
                    existingMethods.add(m.name + paramDesc(m.desc));
                }
                Set<String> existingFields = new HashSet<>();
                for (FieldNode f : base.fields) {
                    existingFields.add(f.name);
                }

                boolean changed = false;
                for (MethodNode m : mod.methods) {
                    if (m.name.equals("<clinit>")) continue;
                    if ((m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0) continue;
                    String key = m.name + paramDesc(m.desc);
                    if (!existingMethods.contains(key)) {
                        // Make added interface methods default or abstract as in modern; strip
                        // method body to minimal stub
                        MethodNode stub =
                                new MethodNode(
                                        m.access & ~Opcodes.ACC_NATIVE,
                                        m.name,
                                        m.desc,
                                        m.signature,
                                        m.exceptions == null
                                                ? null
                                                : m.exceptions.toArray(new String[0]));
                        if ((stub.access & Opcodes.ACC_ABSTRACT) == 0) {
                            stub.instructions.add(
                                    new TypeInsnNode(
                                            Opcodes.NEW,
                                            "java/lang/UnsupportedOperationException"));
                            stub.instructions.add(new InsnNode(Opcodes.DUP));
                            stub.instructions.add(
                                    new MethodInsnNode(
                                            Opcodes.INVOKESPECIAL,
                                            "java/lang/UnsupportedOperationException",
                                            "<init>",
                                            "()V",
                                            false));
                            stub.instructions.add(new InsnNode(Opcodes.ATHROW));
                            stub.maxStack = 2;
                            stub.maxLocals = 16;
                        }
                        base.methods.add(stub);
                        existingMethods.add(key);
                        changed = true;
                    }
                }
                for (FieldNode f : mod.fields) {
                    if ((f.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC))
                            == (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)) {
                        if (!existingFields.contains(f.name)) {
                            base.fields.add(
                                    new FieldNode(f.access, f.name, f.desc, f.signature, f.value));
                            existingFields.add(f.name);
                            changed = true;
                        }
                    }
                }
                if (changed) {
                    outClasses.put(name, toBytes(base));
                    mergedCount++;
                }
            }
        }

        // 2. Copy NMS & CraftBukkit classes + io.netty.channel from local spigot jars
        int nmsCopied = 0;
        for (File jar : nmsJars) {
            try (JarFile jf = new JarFile(jar)) {
                Enumeration<JarEntry> en = jf.entries();
                while (en.hasMoreElements()) {
                    JarEntry je = en.nextElement();
                    String n = je.getName();
                    if (!n.endsWith(".class")) continue;
                    String internal = n.substring(0, n.length() - 6);
                    if (internal.startsWith("net/minecraft/server/v1_")
                            || internal.startsWith("org/bukkit/craftbukkit/v1_")
                            || internal.startsWith("io/netty/")
                            || internal.startsWith("com/mojang/authlib/")
                            || internal.startsWith("com/mojang/brigadier/")) {
                        if (!outClasses.containsKey(internal)) {
                            try (InputStream is = jf.getInputStream(je)) {
                                outClasses.put(internal, is.readAllBytes());
                                nmsCopied++;
                            }
                        }
                    }
                }
            }
        }

        // 3. Create v1_9_R2 stubs by remapping v1_8_R3 NMS/CB classes and patching v1_9_R2
        // differences
        int v19Count = 0;
        Remapper to19 =
                new Remapper(Opcodes.ASM9) {
                    @Override
                    public String map(String internalName) {
                        return internalName.replace("v1_8_R3", "v1_9_R2");
                    }
                };
        List<String> v18Keys = new ArrayList<>();
        for (String k : outClasses.keySet()) {
            if (k.startsWith("net/minecraft/server/v1_8_R3/")
                    || k.startsWith("org/bukkit/craftbukkit/v1_8_R3/")) {
                v18Keys.add(k);
            }
        }
        for (String k : v18Keys) {
            ClassNode cn = new ClassNode();
            new ClassReader(outClasses.get(k)).accept(new ClassRemapper(cn, to19), 0);
            // Patch PacketPlayInUpdateSign.b() to return String[] in v1_9_R2 (was
            // IChatBaseComponent[] in 1.8)
            if (cn.name.equals("net/minecraft/server/v1_9_R2/PacketPlayInUpdateSign")) {
                cn.methods.removeIf(
                        m ->
                                m.name.equals("b")
                                        && m.desc.equals(
                                                "()[Lnet/minecraft/server/v1_9_R2/IChatBaseComponent;"));
                MethodNode m =
                        new MethodNode(
                                Opcodes.ACC_PUBLIC, "b", "()[Ljava/lang/String;", null, null);
                m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
                m.instructions.add(new InsnNode(Opcodes.ARETURN));
                m.maxStack = 1;
                m.maxLocals = 1;
                cn.methods.add(m);
            }
            // Patch EntityLightning constructor (World, double, double, double, boolean, boolean)
            // in v1_9_R2
            if (cn.name.equals("net/minecraft/server/v1_9_R2/EntityLightning")) {
                boolean has6 =
                        cn.methods.stream()
                                .anyMatch(
                                        m ->
                                                m.name.equals("<init>")
                                                        && m.desc.equals(
                                                                "(Lnet/minecraft/server/v1_9_R2/World;DDDZZ)V"));
                if (!has6) {
                    MethodNode m =
                            new MethodNode(
                                    Opcodes.ACC_PUBLIC,
                                    "<init>",
                                    "(Lnet/minecraft/server/v1_9_R2/World;DDDZZ)V",
                                    null,
                                    null);
                    m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    m.instructions.add(new VarInsnNode(Opcodes.DLOAD, 2));
                    m.instructions.add(new VarInsnNode(Opcodes.DLOAD, 4));
                    m.instructions.add(new VarInsnNode(Opcodes.DLOAD, 6));
                    m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 8));
                    m.instructions.add(
                            new MethodInsnNode(
                                    Opcodes.INVOKESPECIAL,
                                    cn.name,
                                    "<init>",
                                    "(Lnet/minecraft/server/v1_9_R2/World;DDDZ)V",
                                    false));
                    m.instructions.add(new InsnNode(Opcodes.RETURN));
                    m.maxStack = 10;
                    m.maxLocals = 10;
                    cn.methods.add(m);
                }
            }
            // Patch DedicatedPlayerList / PlayerList sendPacketNearby(EntityHuman, double, double,
            // double, double, int, Packet)
            if (cn.name.equals("net/minecraft/server/v1_9_R2/PlayerList")) {
                boolean has7 =
                        cn.methods.stream()
                                .anyMatch(
                                        m ->
                                                m.name.equals("sendPacketNearby")
                                                        && m.desc.equals(
                                                                "(Lnet/minecraft/server/v1_9_R2/EntityHuman;DDDDILnet/minecraft/server/v1_9_R2/Packet;)V"));
                if (!has7) {
                    MethodNode m =
                            new MethodNode(
                                    Opcodes.ACC_PUBLIC,
                                    "sendPacketNearby",
                                    "(Lnet/minecraft/server/v1_9_R2/EntityHuman;DDDDILnet/minecraft/server/v1_9_R2/Packet;)V",
                                    null,
                                    null);
                    m.instructions.add(new InsnNode(Opcodes.RETURN));
                    m.maxStack = 1;
                    m.maxLocals = 12;
                    cn.methods.add(m);
                }
            }
            outClasses.put(cn.name, toBytes(cn));
            v19Count++;
        }

        // 4. Emit BadlionClientTimerAPI stubs
        outClasses.put("net/badlion/timers/api/Timer", buildBadlionTimer());
        outClasses.put("net/badlion/timers/api/TimerApi", buildBadlionTimerApi());

        // Write stub JAR
        try (JarOutputStream jos = new JarOutputStream(new FileOutputStream(outJar))) {
            for (Map.Entry<String, byte[]> e : new TreeMap<>(outClasses).entrySet()) {
                JarEntry entry = new JarEntry(e.getKey() + ".class");
                entry.setTime(0L);
                jos.putNextEntry(entry);
                jos.write(e.getValue());
                jos.closeEntry();
            }
        }

        System.out.printf(
                "Built %s: mergedBukkit=%d, addedModern=%d, nmsCopied=%d, v1_9_R2=%d, totalClasses=%d%n",
                outJar, mergedCount, addedModernCount, nmsCopied, v19Count, outClasses.size());
    }

    private static byte[] buildBadlionTimer() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(
                Opcodes.V1_8,
                Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT,
                "net/badlion/timers/api/Timer",
                null,
                "java/lang/Object",
                null);
        cw.visitMethod(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT,
                        "addReceiver",
                        "(Lorg/bukkit/entity/Player;)V",
                        null,
                        null)
                .visitEnd();
        cw.visitMethod(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT,
                        "removeReceiver",
                        "(Lorg/bukkit/entity/Player;)V",
                        null,
                        null)
                .visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static byte[] buildBadlionTimerApi() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(
                Opcodes.V1_8,
                Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT,
                "net/badlion/timers/api/TimerApi",
                null,
                "java/lang/Object",
                null);
        MethodVisitor mv =
                cw.visitMethod(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "getInstance",
                        "()Lnet/badlion/timers/api/TimerApi;",
                        null,
                        null);
        mv.visitCode();
        mv.visitInsn(Opcodes.ACONST_NULL);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(1, 0);
        mv.visitEnd();
        cw.visitMethod(
                        Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT,
                        "createTimeTimer",
                        "(Lorg/bukkit/inventory/ItemStack;ZJLjava/util/concurrent/TimeUnit;)Lnet/badlion/timers/api/Timer;",
                        null,
                        null)
                .visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static Map<String, ClassNode> readAllClasses(File jar) throws Exception {
        Map<String, ClassNode> map = new LinkedHashMap<>();
        try (JarFile jf = new JarFile(jar)) {
            Enumeration<JarEntry> en = jf.entries();
            while (en.hasMoreElements()) {
                JarEntry je = en.nextElement();
                if (!je.getName().endsWith(".class")) continue;
                try (InputStream is = jf.getInputStream(je)) {
                    ClassNode cn = new ClassNode();
                    new ClassReader(is).accept(cn, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                    map.put(cn.name, cn);
                }
            }
        }
        return map;
    }

    private static String paramDesc(String desc) {
        int idx = desc.indexOf(')');
        return idx >= 0 ? desc.substring(0, idx + 1) : desc;
    }

    private static byte[] toBytes(ClassNode cn) {
        // Normalize class version to Java 8 (52) so default methods in merged 1.8.8 (v50) + 1.21.4
        // (v65) interfaces are valid
        cn.version = Opcodes.V1_8;
        ClassWriter cw = new ClassWriter(0);
        cn.accept(cw);
        return cw.toByteArray();
    }
}
