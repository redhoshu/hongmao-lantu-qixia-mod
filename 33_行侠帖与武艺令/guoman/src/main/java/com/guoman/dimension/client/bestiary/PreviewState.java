package com.guoman.dimension.client.bestiary;


import com.mojang.logging.LogUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;


import java.lang.reflect.Field;

/** Accesses renderer inputs which lack public setters in NeoForge 1.21.1 (adapted from r582). Never calls entity AI or world-mutating ticks. */
final class PreviewState {
    private final Field field;

    PreviewState(Class<?> owner, String named) {
        Field found;
        try {
            found = owner.getDeclaredField(named);
            found.setAccessible(true);
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            LogUtils.getLogger().warn("No preview field {}.{}", owner.getSimpleName(), named);
            found = null;
        }
        field = found;
    }

    void set(Entity entity, Object value) {
        if (field == null) return;
        try { field.set(entity, value); }
        catch (IllegalAccessException error) { throw new IllegalStateException(error); }
    }

    <T> void synced(Entity entity, T value) {
        if (field == null) return;
        try {
            @SuppressWarnings("unchecked") var accessor = (EntityDataAccessor<T>) field.get(null);
            entity.getEntityData().set(accessor, value);
        } catch (IllegalAccessException error) { throw new IllegalStateException(error); }
    }
}
