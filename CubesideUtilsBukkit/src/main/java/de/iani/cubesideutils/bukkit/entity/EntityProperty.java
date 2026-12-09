package de.iani.cubesideutils.bukkit.entity;

import de.iani.cubesideutils.bukkit.RegistryUtil;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

record EntityProperty<E extends Entity, V>(String name, Class<E> entityClass, Predicate<EntityType> applicable,
        Function<String, V> read, Function<V, Object> write, Function<String, List<String>> suggestions, BiConsumer<E, V> setter) {

    boolean supports(EntityType type) {
        Class<? extends Entity> typeClass = type.getEntityClass();
        return typeClass != null && entityClass.isAssignableFrom(typeClass) && applicable.test(type);
    }

    Value<E, V> parse(String input) {
        try {
            return new Value<>(this, read.apply(input));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid value '" + input + "' for '" + name + "': " + ex.getMessage(), ex);
        }
    }

    static <E extends Entity, V extends Enum<V>> EntityProperty<E, V> enumProperty(String name, Class<E> entityClass,
            Class<V> enumClass, BiConsumer<E, V> setter) {
        List<String> values = Arrays.stream(enumClass.getEnumConstants()).map(v -> v.name().toLowerCase(Locale.ROOT)).toList();
        return new EntityProperty<>(name, entityClass, type -> true, input -> {
            try {
                return Enum.valueOf(enumClass, input.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("expected one of " + String.join(", ", values));
            }
        }, v -> v.name().toLowerCase(Locale.ROOT), prefix -> values, setter);
    }

    static <E extends Entity, V extends Keyed> EntityProperty<E, V> registryProperty(String name, Class<E> entityClass,
            RegistryKey<V> registry, BiConsumer<E, V> setter) {
        return new EntityProperty<>(name, entityClass, type -> true, input -> {
            NamespacedKey key = NamespacedKey.fromString(input.toLowerCase(Locale.ROOT));
            V value = key == null ? null : RegistryAccess.registryAccess().getRegistry(registry).get(key);
            if (value == null) {
                throw new IllegalArgumentException("unknown registry key");
            }
            return value;
        }, value -> value.getKey().toString(), prefix -> RegistryUtil.getRegistryValues(registry).stream()
                .map(Keyed::getKey)
                .map(key -> key.getNamespace().equals(NamespacedKey.MINECRAFT) && !prefix.contains(":") ? key.getKey() : key.toString())
                .toList(), setter);
    }

    record Value<E extends Entity, V>(EntityProperty<E, V> property, V value) {
        Object serialized() {
            return property.write().apply(value);
        }

        void applyTo(Entity entity) {
            property.setter().accept(property.entityClass().cast(entity), value);
        }
    }
}