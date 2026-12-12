package mcjty.lostcities.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;

final class NativeFields {
    static Field instanceField(Class<?> owner, Class<?> fieldType, String... names) throws NoSuchFieldException {
        for (Class<?> type = owner; type != null; type = type.getSuperclass()) {
            for (String name : names) {
                Field field;
                try {
                    field = type.getDeclaredField(name);
                } catch (NoSuchFieldException missing) {
                    continue;
                }
                if (field.getType() != fieldType || Modifier.isStatic(field.getModifiers())) {
                    throw new NoSuchFieldException("Invalid native field: " + field);
                }
                field.setAccessible(true);
                return field;
            }
        }
        throw new NoSuchFieldException(owner.getName() + " " + Arrays.toString(names));
    }

    private NativeFields() {}
}
