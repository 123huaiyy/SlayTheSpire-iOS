package io.sts1ios.tests;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Verifies every cross-class field/method bytecode access in our built iOS/MTS/compat JARs
 * against real desktop-1.0.jar, dependencies, and JDK classes to prevent runtime IllegalAccessError,
 * NoSuchMethodError, NoSuchFieldError, or IncompatibleClassChangeError on device.
 */
final class BytecodeVisibilityVerifier {
    private BytecodeVisibilityVerifier() {}

    private static final class MemberInfo {
        final String owner;
        final String name;
        final String desc;
        final int access;

        MemberInfo(String owner, String name, String desc, int access) {
            this.owner = owner;
            this.name = name;
            this.desc = desc;
            this.access = access;
        }
    }

    private static final class ClassInfo {
        final String name;
        final int access;
        final String superName;
        final List<String> interfaces;
        final String nestHost;
        final Map<String, MemberInfo> fields = new LinkedHashMap<>();
        final Map<String, MemberInfo> methods = new LinkedHashMap<>();

        ClassInfo(String name, int access, String superName, String[] interfaces, String nestHost) {
            this.name = name;
            this.access = access;
            this.superName = superName;
            this.interfaces = interfaces == null ? Collections.emptyList() : Arrays.asList(interfaces);
            this.nestHost = nestHost;
        }
    }

    private static void loadJarClasses(File jar, Map<String, ClassInfo> universe) throws IOException {
        try (JarFile jf = new JarFile(jar)) {
            Enumeration<JarEntry> en = jf.entries();
            byte[] buf = new byte[16384];
            while (en.hasMoreElements()) {
                JarEntry je = en.nextElement();
                if (!je.getName().endsWith(".class")) continue;
                try (InputStream is = jf.getInputStream(je)) {
                    byte[] bytes = readAll(is, buf);
                    ClassReader cr = new ClassReader(bytes);
                    String[] nestHostRef = new String[1];
                    ClassInfo[] holder = new ClassInfo[1];
                    cr.accept(new ClassVisitor(Opcodes.ASM9) {
                        @Override
                        public void visit(int version, int access, String name, String signature,
                                          String superName, String[] interfaces) {
                            holder[0] = new ClassInfo(name, access, superName, interfaces, name);
                        }

                        @Override
                        public void visitNestHost(String nestHost) {
                            nestHostRef[0] = nestHost;
                        }

                        @Override
                        public FieldVisitor visitField(int access, String name, String descriptor,
                                                       String signature, Object value) {
                            holder[0].fields.put(name + ":" + descriptor,
                                    new MemberInfo(holder[0].name, name, descriptor, access));
                            return null;
                        }

                        @Override
                        public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                         String signature, String[] exceptions) {
                            holder[0].methods.put(name + descriptor,
                                    new MemberInfo(holder[0].name, name, descriptor, access));
                            return null;
                        }
                    }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);

                    ClassInfo raw = holder[0];
                    if (raw != null) {
                        String fallbackHost = raw.name.contains("$")
                                ? raw.name.substring(0, raw.name.indexOf('$')) : raw.name;
                        String resolvedHost = nestHostRef[0] != null ? nestHostRef[0] : fallbackHost;
                        ClassInfo ci = new ClassInfo(
                                raw.name, raw.access, raw.superName,
                                raw.interfaces.toArray(new String[0]), resolvedHost);
                        ci.fields.putAll(raw.fields);
                        ci.methods.putAll(raw.methods);
                        universe.put(ci.name, ci);
                    }
                }
            }
        }
    }

    private static byte[] readAll(InputStream is, byte[] buf) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        int n;
        while ((n = is.read(buf)) > 0) out.write(buf, 0, n);
        return out.toByteArray();
    }

    private static String pkgOf(String internalName) {
        int i = internalName.lastIndexOf('/');
        return i < 0 ? "" : internalName.substring(0, i);
    }

    private static boolean isSubclass(String sub, String sup, Map<String, ClassInfo> universe) {
        if (sub.equals(sup)) return true;
        Set<String> seen = new HashSet<>();
        Deque<String> q = new ArrayDeque<>();
        q.add(sub);
        while (!q.isEmpty()) {
            String cur = q.poll();
            if (!seen.add(cur)) continue;
            if (cur.equals(sup)) return true;
            ClassInfo ci = universe.get(cur);
            if (ci != null) {
                if (ci.superName != null) q.add(ci.superName);
                q.addAll(ci.interfaces);
            } else {
                try {
                    Class<?> jc = Class.forName(cur.replace('/', '.'), false,
                            BytecodeVisibilityVerifier.class.getClassLoader());
                    if (jc.getSuperclass() != null) q.add(jc.getSuperclass().getName().replace('.', '/'));
                    for (Class<?> itf : jc.getInterfaces()) q.add(itf.getName().replace('.', '/'));
                } catch (Throwable ignored) {}
            }
        }
        return false;
    }

    private static MemberInfo resolveMember(String owner, String key, boolean isMethod, Map<String, ClassInfo> universe) {
        Set<String> seen = new HashSet<>();
        Deque<String> q = new ArrayDeque<>();
        q.add(owner);
        while (!q.isEmpty()) {
            String cur = q.poll();
            if (!seen.add(cur)) continue;
            ClassInfo ci = universe.get(cur);
            if (ci != null) {
                MemberInfo mi = isMethod ? ci.methods.get(key) : ci.fields.get(key);
                if (mi != null) return mi;
                if (ci.superName != null) q.add(ci.superName);
                q.addAll(ci.interfaces);
            } else {
                try {
                    Class<?> jc = Class.forName(cur.replace('/', '.'), false,
                            BytecodeVisibilityVerifier.class.getClassLoader());
                    if (isMethod) {
                        int p = key.indexOf('(');
                        String mName = key.substring(0, p);
                        String mDesc = key.substring(p);
                        if ("<init>".equals(mName)) {
                            for (Constructor<?> c : jc.getDeclaredConstructors()) {
                                if (Type.getConstructorDescriptor(c).equals(mDesc)) {
                                    return new MemberInfo(cur, mName, mDesc, c.getModifiers());
                                }
                            }
                        } else {
                            for (Method m : jc.getDeclaredMethods()) {
                                if (m.getName().equals(mName) && Type.getMethodDescriptor(m).equals(mDesc)) {
                                    return new MemberInfo(cur, mName, mDesc, m.getModifiers());
                                }
                            }
                        }
                    } else {
                        String fName = key.substring(0, key.indexOf(':'));
                        try {
                            Field f = jc.getDeclaredField(fName);
                            return new MemberInfo(cur, fName, Type.getDescriptor(f.getType()), f.getModifiers());
                        } catch (NoSuchFieldException ignored) {}
                    }
                    if (jc.getSuperclass() != null) q.add(jc.getSuperclass().getName().replace('.', '/'));
                    for (Class<?> itf : jc.getInterfaces()) q.add(itf.getName().replace('.', '/'));
                } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private static Integer classAccess(String name, Map<String, ClassInfo> universe) {
        ClassInfo ci = universe.get(name);
        if (ci != null) return ci.access;
        try {
            return Class.forName(name.replace('/', '.'), false,
                    BytecodeVisibilityVerifier.class.getClassLoader()).getModifiers();
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean isMemberAccessible(ClassInfo callerCi, MemberInfo target, String refOwner,
                                              int opcode, Map<String, ClassInfo> universe) {
        if ((target.access & Opcodes.ACC_PUBLIC) != 0) return true;
        String caller = callerCi.name;
        if ((target.access & Opcodes.ACC_PRIVATE) != 0) {
            ClassInfo targetCi = universe.get(target.owner);
            String tNest = targetCi != null ? targetCi.nestHost
                    : (target.owner.contains("$") ? target.owner.substring(0, target.owner.indexOf('$')) : target.owner);
            return caller.equals(target.owner) || callerCi.nestHost.equals(tNest);
        }
        if ((target.access & Opcodes.ACC_PROTECTED) != 0) {
            if (pkgOf(caller).equals(pkgOf(target.owner))) return true;
            if (!isSubclass(caller, target.owner, universe)) return false;
            // Subclass `super.m(...)` uses INVOKESPECIAL with refOwner == superclass; always legal
            if (opcode == Opcodes.INVOKESPECIAL && isSubclass(caller, refOwner, universe)) return true;
            if ((target.access & Opcodes.ACC_STATIC) == 0 && !"<init>".equals(target.name)) {
                return isSubclass(refOwner, caller, universe);
            }
            return true;
        }
        return pkgOf(caller).equals(pkgOf(target.owner));
    }

    private static boolean isOwnedByThisRepo(String entryName) {
        if (!entryName.endsWith(".class")) return false;
        return entryName.startsWith("io/sts1ios/")
                || entryName.startsWith("com/evacipated/cardcrawl/modthespire/")
                || entryName.startsWith("com/codedisaster/")
                || entryName.startsWith("com/badlogic/gdx/backends/lwjgl/")
                || entryName.equals("com/badlogic/gdx/utils/GdxNativesLoader.class")
                || entryName.equals("com/badlogic/gdx/utils/SharedLibraryLoader.class");
    }

    static int verifyAgainstDesktopJar(File desktopJar) throws Exception {
        Map<String, ClassInfo> universe = new HashMap<>();
        File cacheDir = new File("java/libs/cache");
        File[] cacheJars = cacheDir.listFiles((d, n) -> n.endsWith(".jar"));
        if (cacheJars != null) {
            for (File cj : cacheJars) loadJarClasses(cj, universe);
        }
        loadJarClasses(desktopJar, universe);

        List<File> targetJars = Arrays.asList(
                new File("java/build/gdx-ios-sdl2.jar"),
                new File("java/build/modthespire.jar"),
                new File("java/build/mts-extra-res/corepatches.jar"),
                new File("java/build/sts1-boot.jar"),
                new File("java/build/sts1-runtime-compat.jar")
        );
        for (File tj : targetJars) {
            if (tj.isFile()) loadJarClasses(tj, universe);
        }

        List<String> issues = new ArrayList<>();
        int checkedClasses = 0;
        byte[] buf = new byte[16384];
        for (File jfPath : targetJars) {
            if (!jfPath.isFile()) continue;
            try (JarFile jf = new JarFile(jfPath)) {
                Enumeration<JarEntry> en = jf.entries();
                while (en.hasMoreElements()) {
                    JarEntry je = en.nextElement();
                    if (!isOwnedByThisRepo(je.getName())) continue;
                    checkedClasses++;
                    try (InputStream is = jf.getInputStream(je)) {
                        ClassReader cr = new ClassReader(readAll(is, buf));
                        cr.accept(new ClassVisitor(Opcodes.ASM9) {
                            ClassInfo callerCi;
                            String currentMethod;

                            @Override
                            public void visit(int version, int access, String name, String signature,
                                              String superName, String[] interfaces) {
                                callerCi = universe.getOrDefault(name,
                                        new ClassInfo(name, access, superName, interfaces, name));
                            }

                            @Override
                            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                             String signature, String[] exceptions) {
                                currentMethod = name + descriptor;
                                return new MethodVisitor(Opcodes.ASM9) {
                                    int line = -1;

                                    @Override
                                    public void visitLineNumber(int ln, Label start) {
                                        line = ln;
                                    }

                                    @Override
                                    public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
                                        if (owner.startsWith("[")) return;
                                        Integer ownerAcc = classAccess(owner, universe);
                                        if (ownerAcc == null) {
                                            issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                    + ":" + line + " missing owner " + owner + "." + fname);
                                            return;
                                        }
                                        if ((ownerAcc & Opcodes.ACC_PUBLIC) == 0
                                                && !pkgOf(callerCi.name).equals(pkgOf(owner))) {
                                            issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                    + ":" + line + " inaccessible class " + owner);
                                        }
                                        MemberInfo mi = resolveMember(owner, fname + ":" + fdesc, false, universe);
                                        if (mi == null) {
                                            issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                    + ":" + line + " missing field " + owner + "." + fname + ":" + fdesc);
                                        } else {
                                            boolean staticOp = opcode == Opcodes.GETSTATIC || opcode == Opcodes.PUTSTATIC;
                                            if (staticOp != ((mi.access & Opcodes.ACC_STATIC) != 0)) {
                                                issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                        + ":" + line + " static mismatch field " + owner + "." + fname);
                                            }
                                            if (!isMemberAccessible(callerCi, mi, owner, opcode, universe)) {
                                                issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                        + ":" + line + " illegal field access " + mi.owner + "." + fname);
                                            }
                                        }
                                    }

                                    @Override
                                    public void visitMethodInsn(int opcode, String owner, String mname,
                                                                String mdesc, boolean isInterface) {
                                        if (owner.startsWith("[")) return;
                                        if ("java/lang/invoke/MethodHandle".equals(owner)
                                                || "java/lang/invoke/VarHandle".equals(owner)) return;
                                        Integer ownerAcc = classAccess(owner, universe);
                                        if (ownerAcc == null) {
                                            issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                    + ":" + line + " missing owner " + owner + "." + mname + mdesc);
                                            return;
                                        }
                                        if ((ownerAcc & Opcodes.ACC_PUBLIC) == 0
                                                && !pkgOf(callerCi.name).equals(pkgOf(owner))) {
                                            issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                    + ":" + line + " inaccessible class " + owner);
                                        }
                                        MemberInfo mi = resolveMember(owner, mname + mdesc, true, universe);
                                        if (mi == null) {
                                            issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                    + ":" + line + " missing method " + owner + "." + mname + mdesc);
                                        } else {
                                            boolean staticOp = opcode == Opcodes.INVOKESTATIC;
                                            if (staticOp != ((mi.access & Opcodes.ACC_STATIC) != 0)) {
                                                issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                        + ":" + line + " static mismatch method " + owner + "." + mname + mdesc);
                                            }
                                            if (!isMemberAccessible(callerCi, mi, owner, opcode, universe)) {
                                                issues.add(jfPath.getName() + " " + callerCi.name + "." + currentMethod
                                                        + ":" + line + " illegal method access " + mi.owner + "." + mname + mdesc);
                                            }
                                        }
                                    }
                                };
                            }
                        }, 0);
                    }
                }
            }
        }
        if (!issues.isEmpty()) {
            StringBuilder sb = new StringBuilder("Bytecode audit found ")
                    .append(issues.size()).append(" issues:\n");
            for (String s : issues) sb.append("  - ").append(s).append('\n');
            throw new AssertionError(sb.toString());
        }
        return checkedClasses;
    }
}
