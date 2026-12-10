package vocabularyspire;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Copies only our save DTOs. Persistence/migration still uses the existing JSON format. */
final class SaveCopies {
    private static final Map<Class<?>, Field[]> FIELDS = new ConcurrentHashMap<Class<?>, Field[]>();
    @SuppressWarnings("unchecked")
    static <T> T copy(T value) { return (T) duplicate(value, new IdentityHashMap<Object, Object>()); }

    private static Object duplicate(Object value, IdentityHashMap<Object, Object> seen) {
        if (value == null || value instanceof String || value instanceof Integer || value instanceof Long
                || value instanceof Boolean || value instanceof Float || value instanceof Double
                || value instanceof Short || value instanceof Byte || value instanceof Character || value instanceof Enum<?>) return value;
        // This snapshot contains only final primitive fields and has no no-arg constructor.
        if (value instanceof EnemyPressure.Snapshot) return value;
        Object prior = seen.get(value); if (prior != null) return prior;
        if (value instanceof Map<?, ?>) {
            Map<Object, Object> result = new HashMap<Object, Object>(); seen.put(value, result);
            for (Map.Entry<?, ?> e : ((Map<?, ?>)value).entrySet()) result.put(duplicate(e.getKey(), seen), duplicate(e.getValue(), seen));
            return result;
        }
        if (value instanceof Collection<?>) {
            Collection<Object> result = value instanceof Set<?> ? new HashSet<Object>() : new ArrayList<Object>(); seen.put(value, result);
            for (Object item : (Collection<?>)value) result.add(duplicate(item, seen));
            return result;
        }
        Class<?> type = value.getClass();
        if (type.isArray()) {
            int length = Array.getLength(value); Object result = Array.newInstance(type.getComponentType(), length); seen.put(value, result);
            for (int i = 0; i < length; i++) Array.set(result, i, duplicate(Array.get(value, i), seen));
            return result;
        }
        if (!type.getName().startsWith("vocabularyspire.")) throw new IllegalArgumentException("Unsupported save value: " + type.getName());
        try {
            Constructor<?> constructor = type.getDeclaredConstructor(); constructor.setAccessible(true);
            Object result = constructor.newInstance(); seen.put(value, result);
            for (Field field : fields(type)) field.set(result, duplicate(field.get(value), seen));
            return result;
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot copy save: " + type.getName(), e); }
    }

    private static Field[] fields(Class<?> type) {
        Field[] cached = FIELDS.get(type); if (cached != null) return cached;
        List<Field> fields = new ArrayList<Field>();
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                int modifiers = field.getModifiers();
                if (Modifier.isStatic(modifiers) || Modifier.isTransient(modifiers) || field.isSynthetic()) continue;
                field.setAccessible(true); fields.add(field);
            }
        }
        cached = fields.toArray(new Field[fields.size()]); FIELDS.put(type, cached); return cached;
    }
    private SaveCopies() {}
}
