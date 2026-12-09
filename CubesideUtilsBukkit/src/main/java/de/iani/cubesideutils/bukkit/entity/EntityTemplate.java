package de.iani.cubesideutils.bukkit.entity;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

/** A reusable, immutable description of a spawnable entity and its explicitly configured properties. */
public final class EntityTemplate {
    private final EntityType type;
    private final List<EntityProperty.Value<?, ?>> values;
    private final Map<String, Object> options;

    EntityTemplate(EntityType type, List<EntityProperty.Value<?, ?>> values) {
        this.type = Objects.requireNonNull(type, "type");
        if (!type.isSpawnable() || type.getEntityClass() == null) {
            throw new IllegalArgumentException("Entity type " + type + " cannot be spawned");
        }
        this.values = List.copyOf(values);
        Map<String, Object> serialized = new LinkedHashMap<>();
        for (EntityProperty.Value<?, ?> value : values) {
            serialized.put(value.property().name(), value.serialized());
        }
        options = Collections.unmodifiableMap(serialized);
    }

    public EntityType getType() {
        return type;
    }

    /** Returns the explicitly configured options as immutable, configuration-ready scalar values. */
    public Map<String, Object> getOptions() {
        return options;
    }

    public void applyTo(Entity entity) {
        if (entity.getType() != type) {
            throw new IllegalArgumentException("Expected " + type + ", got " + entity.getType());
        }
        for (EntityProperty.Value<?, ?> value : values) {
            value.applyTo(entity);
        }
    }

    public Entity spawn(Location location) {
        return spawn(location, entity -> {
        });
    }

    /**
     * Spawns the entity on the server thread. The initializer runs after Paper's spawn initialization
     * and before the template properties are applied and the entity is added to the world.
     *
     * @throws IllegalStateException
     *             if the spawn was cancelled
     */
    public Entity spawn(Location location, Consumer<? super Entity> initializer) {
        Objects.requireNonNull(initializer, "initializer");
        Entity entity = location.getWorld().spawn(location, type.getEntityClass(), spawned -> {
            initializer.accept(spawned);
            applyTo(spawned);
        });
        if (!entity.isValid()) {
            throw new IllegalStateException("Spawn of " + type + " was cancelled");
        }
        return entity;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EntityTemplate template && type == template.type && options.equals(template.options);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, options);
    }
}