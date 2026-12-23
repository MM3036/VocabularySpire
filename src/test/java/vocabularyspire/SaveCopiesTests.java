package vocabularyspire;

import com.google.gson.Gson;
import java.lang.reflect.*;
import java.util.*;

/** Walk every persisted field so additions cannot silently disappear or alias live state. */
public final class SaveCopiesTests {
    private static int checks;
    private static void check(boolean yes, String message) { if (!yes) throw new AssertionError(message); checks++; }
    private static boolean immutable(Object value) {
        return value == null || value instanceof String || value instanceof Number || value instanceof Boolean
                || value instanceof Character || value instanceof Enum<?> || value instanceof EnemyPressure.Snapshot;
    }
    private static Object seed(Type generic) throws Exception {
        Class<?> type = (Class<?>)(generic instanceof ParameterizedType ? ((ParameterizedType)generic).getRawType() : generic);
        if (type == String.class) return "中文 checkpoint";
        if (type == int.class || type == Integer.class) return 7;
        if (type == long.class || type == Long.class) return 19L;
        if (type == boolean.class || type == Boolean.class) return true;
        if (type.isEnum()) return type.getEnumConstants()[0];
        if (type == EnemyPressure.Snapshot.class) return new EnemyPressure.Snapshot(JourneyTests.course(1, 2), Collections.<String,Integer>emptyMap(), 4, 10, true);
        if (Map.class.isAssignableFrom(type)) {
            Type[] arguments = ((ParameterizedType)generic).getActualTypeArguments();
            Map<Object,Object> result = new HashMap<Object,Object>(); result.put(seed(arguments[0]), seed(arguments[1])); return result;
        }
        if (Collection.class.isAssignableFrom(type)) {
            Collection<Object> result = Set.class.isAssignableFrom(type) ? new HashSet<Object>() : new ArrayList<Object>();
            result.add(seed(((ParameterizedType)generic).getActualTypeArguments()[0])); return result;
        }
        Constructor<?> constructor = type.getDeclaredConstructor(); constructor.setAccessible(true); Object value = constructor.newInstance();
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers()) || field.isSynthetic()) continue;
            field.setAccessible(true); field.set(value, seed(field.getGenericType()));
        }
        return value;
    }
    private static void isolated(Object source, Object copy) throws Exception {
        if (immutable(source)) return;
        check(source != copy, "mutable save object is detached: " + source.getClass().getName());
        if (source instanceof Map<?,?>) {
            for (Map.Entry<?,?> entry : ((Map<?,?>)source).entrySet()) isolated(entry.getValue(), ((Map<?,?>)copy).get(entry.getKey()));
        } else if (source instanceof List<?>) {
            for (int i = 0; i < ((List<?>)source).size(); i++) isolated(((List<?>)source).get(i), ((List<?>)copy).get(i));
        } else if (!(source instanceof Set<?>)) {
            for (Field field : source.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers()) || field.isSynthetic()) continue;
                field.setAccessible(true); isolated(field.get(source), field.get(copy));
            }
        }
    }
    public static void run() throws Exception {
        Gson json = new Gson();
        for (Class<?> type : new Class<?>[] {JourneyRunSave.State.class, ExamRunSave.State.class}) {
            Object source = seed(type), copy = SaveCopies.copy(source);
            check(json.toJsonTree(source).equals(json.toJsonTree(copy)), "every persisted field agrees with JSON: " + type.getSimpleName());
            isolated(source, copy);
            check(json.toJsonTree(copy).equals(json.toJsonTree(json.fromJson(json.toJson(source), type))), "legacy JSON round trip agrees");
        }
        JourneyRunSave.State empty = new JourneyRunSave.State(); empty.roomReview = null; empty.notebook = null;
        check(json.toJsonTree(empty).equals(json.toJsonTree(SaveCopies.copy(empty))), "null and empty defaults preserved");
        MasteryProgress.Record record = new MasteryProgress.Record(); record.remembered = 9;
        MasteryProgress.Record detached = SaveCopies.copy(record); detached.remembered++;
        check(record.remembered == 9, "editing a checkpoint cannot grade the live record");
        System.out.println("PASS: " + checks + " save-copy field parity / nested isolation / legacy JSON checks");
    }
}
