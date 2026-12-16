package com.evacipated.cardcrawl.modthespire;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ReflectionHelper {
    private static final Object UNSAFE;
    private static final Method M_ENSURE_INIT;
    private static final Method M_ALLOCATE;
    private static final Method M_OBJ_OFFSET;
    private static final Method M_STATIC_BASE;
    private static final Method M_STATIC_OFFSET;
    private static final Method M_PUT_OBJECT;
    private static final Method M_PUT_INT;
    private static final Method M_PUT_LONG;
    private static final Method M_PUT_BOOLEAN;
    private static final Method M_PUT_FLOAT;
    private static final Method M_PUT_DOUBLE;
    private static final Method M_PUT_BYTE;
    private static final Method M_PUT_SHORT;
    private static final Method M_PUT_CHAR;

    static {
        try {
            Class<?> unsafeCls;
            Object inst;
            try {
                unsafeCls = Class.forName("sun.misc.Unsafe");
                Field f = unsafeCls.getDeclaredField("theUnsafe");
                f.setAccessible(true);
                inst = f.get(null);
            } catch (Throwable ignored) {
                unsafeCls = Class.forName("jdk.internal.misc.Unsafe");
                Method getUnsafe = unsafeCls.getMethod("getUnsafe");
                inst = getUnsafe.invoke(null);
            }
            UNSAFE = inst;
            M_ENSURE_INIT = unsafeCls.getMethod("ensureClassInitialized", Class.class);
            M_ALLOCATE = unsafeCls.getMethod("allocateInstance", Class.class);
            M_OBJ_OFFSET = unsafeCls.getMethod("objectFieldOffset", Field.class);
            M_STATIC_BASE = unsafeCls.getMethod("staticFieldBase", Field.class);
            M_STATIC_OFFSET = unsafeCls.getMethod("staticFieldOffset", Field.class);
            M_PUT_OBJECT = unsafeCls.getMethod("putObject", Object.class, long.class, Object.class);
            M_PUT_INT = unsafeCls.getMethod("putInt", Object.class, long.class, int.class);
            M_PUT_LONG = unsafeCls.getMethod("putLong", Object.class, long.class, long.class);
            M_PUT_BOOLEAN = unsafeCls.getMethod("putBoolean", Object.class, long.class, boolean.class);
            M_PUT_FLOAT = unsafeCls.getMethod("putFloat", Object.class, long.class, float.class);
            M_PUT_DOUBLE = unsafeCls.getMethod("putDouble", Object.class, long.class, double.class);
            M_PUT_BYTE = unsafeCls.getMethod("putByte", Object.class, long.class, byte.class);
            M_PUT_SHORT = unsafeCls.getMethod("putShort", Object.class, long.class, short.class);
            M_PUT_CHAR = unsafeCls.getMethod("putChar", Object.class, long.class, char.class);
        } catch (Throwable t) {
            throw new ExceptionInInitializerError(t);
        }
    }

    public static Object unsafeAllocate(Class<?> clazz) throws Exception {
        return M_ALLOCATE.invoke(UNSAFE, clazz);
    }

    public static void setInstanceField(Object target, Field field, Object value) {
        try {
            long offset = ((Number) M_OBJ_OFFSET.invoke(UNSAFE, field)).longValue();
            putTyped(target, offset, field.getType(), value);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to set instance field: " + field, e);
        }
    }

    public static void setStaticFinalField(Field field, Object value)
            throws NoSuchFieldException, IllegalAccessException {
        try {
            Class<?> decl = field.getDeclaringClass();
            if (decl != null) {
                try {
                    Class.forName(decl.getName(), true, decl.getClassLoader());
                } catch (Throwable ignored) {}
                try {
                    M_ENSURE_INIT.invoke(UNSAFE, decl);
                } catch (Throwable ignored) {}
            }
            Object base = M_STATIC_BASE.invoke(UNSAFE, field);
            long offset = ((Number) M_STATIC_OFFSET.invoke(UNSAFE, field)).longValue();
            putTyped(base, offset, field.getType(), value);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalAccessException("Failed to set static final field " + field + ": " + e);
        }
    }

    private static void putTyped(Object base, long offset, Class<?> type, Object value) throws Exception {
        if (type == int.class) {
            M_PUT_INT.invoke(UNSAFE, base, offset, ((Number) value).intValue());
        } else if (type == long.class) {
            M_PUT_LONG.invoke(UNSAFE, base, offset, ((Number) value).longValue());
        } else if (type == boolean.class) {
            M_PUT_BOOLEAN.invoke(UNSAFE, base, offset, (Boolean) value);
        } else if (type == float.class) {
            M_PUT_FLOAT.invoke(UNSAFE, base, offset, ((Number) value).floatValue());
        } else if (type == double.class) {
            M_PUT_DOUBLE.invoke(UNSAFE, base, offset, ((Number) value).doubleValue());
        } else if (type == byte.class) {
            M_PUT_BYTE.invoke(UNSAFE, base, offset, ((Number) value).byteValue());
        } else if (type == short.class) {
            M_PUT_SHORT.invoke(UNSAFE, base, offset, ((Number) value).shortValue());
        } else if (type == char.class) {
            M_PUT_CHAR.invoke(UNSAFE, base, offset, (Character) value);
        } else {
            M_PUT_OBJECT.invoke(UNSAFE, base, offset, value);
        }
    }
}
