package mcjty.lostcities.compat;

import net.minecraft.world.World;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.structure.MapGenStructure;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Queries the authoritative structure generator without loading terrain. */
public final class NativeStructureQueries {
    private static final MethodHandle WORLD;
    private static final MethodHandle CAN_SPAWN;

    static {
        try {
            Field world = NativeFields.instanceField(MapGenBase.class, World.class, "world", "field_75039_c");
            Method spawn = findPlacementMethod();
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            WORLD = lookup.unreflectSetter(world);
            CAN_SPAWN = lookup.unreflect(spawn).asType(
                    MethodType.methodType(boolean.class, MapGenStructure.class, int.class, int.class));
        } catch (ReflectiveOperationException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    private static Method findPlacementMethod() throws NoSuchMethodException {
        for (Class<?> owner = MapGenStructure.class; owner != null; owner = owner.getSuperclass()) {
            for (String name : new String[]{"canSpawnStructureAtCoords", "func_75047_a"}) {
                Method method;
                try {
                    method = owner.getDeclaredMethod(name, int.class, int.class);
                } catch (NoSuchMethodException missing) {
                    continue;
                }
                int modifiers = method.getModifiers();
                if (method.getReturnType() != boolean.class || Modifier.isStatic(modifiers)
                        || Modifier.isPrivate(modifiers)) {
                    throw new NoSuchMethodException("Invalid native structure placement method: " + method);
                }
                method.setAccessible(true);
                return method;
            }
        }
        throw new NoSuchMethodException("MapGenStructure.canSpawnStructureAtCoords / func_75047_a");
    }

    public static boolean hasStructure(MapGenStructure generator, World world, int x, int z) {
        if (generator == null) return false;
        try {
            WORLD.invokeExact((MapGenBase) generator, world);
            // A virtual handle dispatches to the active Forge or modded structure implementation.
            return (boolean) CAN_SPAWN.invokeExact(generator, x, z);
        } catch (Throwable error) {
            throw new IllegalStateException("Structure placement query failed for " + generator.getClass().getName(), error);
        }
    }

    private NativeStructureQueries() {}
}
