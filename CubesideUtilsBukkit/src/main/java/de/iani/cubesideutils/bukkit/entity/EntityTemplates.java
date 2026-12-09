package de.iani.cubesideutils.bukkit.entity;

import static de.iani.cubesideutils.bukkit.entity.EntityProperty.enumProperty;
import static de.iani.cubesideutils.bukkit.entity.EntityProperty.registryProperty;

import io.papermc.paper.registry.RegistryKey;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import org.bukkit.DyeColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.AbstractCubeMob;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.Frog;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Llama;
import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.MushroomCow;
import org.bukkit.entity.Ocelot;
import org.bukkit.entity.Panda;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Salmon;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Snowman;
import org.bukkit.entity.SulfurCube;
import org.bukkit.entity.TropicalFish;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.ZombieNautilus;
import org.bukkit.entity.ZombieVillager;

/** Shared parsing, persistence and command suggestions for entity templates. */
public final class EntityTemplates {
    private static final BigDecimal MIN_SCALE = new BigDecimal("0.0625");
    private static final BigDecimal MAX_SCALE = BigDecimal.valueOf(16);

    private static final List<EntityProperty<?, ?>> PROPERTIES = List.of(
            registryProperty("variant", Villager.class, RegistryKey.VILLAGER_TYPE, Villager::setVillagerType),
            registryProperty("variant", ZombieVillager.class, RegistryKey.VILLAGER_TYPE, ZombieVillager::setVillagerType),
            registryProperty("variant", Cat.class, RegistryKey.CAT_VARIANT, Cat::setCatType),
            registryProperty("variant", Wolf.class, RegistryKey.WOLF_VARIANT, Wolf::setVariant),
            registryProperty("variant", Frog.class, RegistryKey.FROG_VARIANT, Frog::setVariant),
            registryProperty("variant", Chicken.class, RegistryKey.CHICKEN_VARIANT, Chicken::setVariant),
            enumProperty("variant", MushroomCow.class, MushroomCow.Variant.class, MushroomCow::setVariant),
            registryProperty("variant", Cow.class, RegistryKey.COW_VARIANT, Cow::setVariant),
            registryProperty("variant", Pig.class, RegistryKey.PIG_VARIANT, Pig::setVariant),
            registryProperty("variant", ZombieNautilus.class, RegistryKey.ZOMBIE_NAUTILUS_VARIANT, ZombieNautilus::setVariant),
            enumProperty("variant", Axolotl.class, Axolotl.Variant.class, Axolotl::setVariant),
            enumProperty("variant", Fox.class, Fox.Type.class, Fox::setFoxType),
            enumProperty("variant", Rabbit.class, Rabbit.Type.class, Rabbit::setRabbitType),
            enumProperty("variant", Parrot.class, Parrot.Variant.class, Parrot::setVariant),
            enumProperty("variant", Salmon.class, Salmon.Variant.class, Salmon::setVariant),
            enumProperty("variant", Ocelot.class, Ocelot.Type.class, Ocelot::setCatType),
            registryProperty("profession", Villager.class, RegistryKey.VILLAGER_PROFESSION, Villager::setProfession),
            registryProperty("profession", ZombieVillager.class, RegistryKey.VILLAGER_PROFESSION, ZombieVillager::setVillagerProfession),
            enumProperty("color", Sheep.class, DyeColor.class, Sheep::setColor),
            enumProperty("color", Horse.class, Horse.Color.class, Horse::setColor),
            enumProperty("style", Horse.class, Horse.Style.class, Horse::setStyle),
            enumProperty("color", Llama.class, Llama.Color.class, Llama::setColor),
            enumProperty("pattern", TropicalFish.class, TropicalFish.Pattern.class, TropicalFish::setPattern),
            enumProperty("body-color", TropicalFish.class, DyeColor.class, TropicalFish::setBodyColor),
            enumProperty("pattern-color", TropicalFish.class, DyeColor.class, TropicalFish::setPatternColor),
            enumProperty("main-gene", Panda.class, Panda.Gene.class, Panda::setMainGene),
            enumProperty("hidden-gene", Panda.class, Panda.Gene.class, Panda::setHiddenGene),
            new EntityProperty<>("pumpkin", Snowman.class, type -> true, EntityTemplates::readBoolean,
                    value -> value, prefix -> List.of("true", "false"), (entity, value) -> entity.setDerp(!value)),
            size(Slime.class, Slime::setSize, 1, 127, List.of("1", "2", "3", "4", "8")),
            size(MagmaCube.class, MagmaCube::setSize, 1, 127, List.of("1", "2", "3", "4", "8")),
            size(SulfurCube.class, AbstractCubeMob::setSize, 1, 2, List.of("1", "2")),
            size(Phantom.class, Phantom::setSize, 0, 64, List.of("0", "1", "2", "3", "4", "8")),
            new EntityProperty<>("scale", LivingEntity.class, type -> type.hasDefaultAttributes()
                    && type.getDefaultAttributes().getAttribute(Attribute.SCALE) != null,
                    EntityTemplates::readScale, value -> value, prefix -> List.of("0.25", "0.5", "0.75", "1", "1.5", "2", "4"),
                    (entity, value) -> {
                        AttributeInstance attribute = entity.getAttribute(Attribute.SCALE);
                        if (attribute == null) {
                            throw new IllegalArgumentException("Entity " + entity.getType() + " has no scale attribute");
                        }
                        attribute.setBaseValue(value);
                    }));

    private EntityTemplates() {
    }

    public static EntityTemplate of(EntityType type) {
        return new EntityTemplate(type, List.of());
    }

    /** Accepts Bukkit enum names and lowercase Minecraft entity keys. */
    public static EntityType parseType(String input) {
        String name = input.toLowerCase(Locale.ROOT);
        if (name.startsWith("minecraft:")) {
            name = name.substring("minecraft:".length());
        }
        try {
            return EntityType.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown entity type '" + input + "'", ex);
        }
    }

    public static EntityTemplate parse(EntityType type, Iterable<String> arguments) {
        return fromOptions(type, readArguments(arguments));
    }

    /** Reads a type name with an optional comma-separated property list in braces. */
    public static EntityTemplate deserialize(String serialized) {
        String input = serialized.strip();
        int open = input.indexOf('{');
        int close = input.indexOf('}');
        if (open < 0 && close < 0) {
            return of(parseType(input));
        }
        if (open < 0 || close <= open || close != input.length() - 1 || input.indexOf('{', open + 1) >= 0) {
            throw new IllegalArgumentException("Expected entity type or entity type{property=value,...}, got '" + serialized + "'");
        }
        EntityType type = parseType(input.substring(0, open).strip());
        String properties = input.substring(open + 1, close);
        return properties.isBlank() ? of(type) : parse(type, Arrays.asList(properties.split(",", -1)));
    }

    /** Writes a compact entity template suitable for storing as a single string. */
    public static String serialize(EntityTemplate template) {
        String type = template.getType().name().toLowerCase(Locale.ROOT);
        if (template.getOptions().isEmpty()) {
            return type;
        }
        return template.getOptions().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> entry.getKey() + "=" + compactValue(entry.getValue()))
                .collect(Collectors.joining(",", type + "{", "}"));
    }

    private static String compactValue(Object value) {
        String text = value.toString();
        String defaultNamespace = "minecraft:";
        return text.startsWith(defaultNamespace) ? text.substring(defaultNamespace.length()) : text;
    }

    /** Returns complete replacements for the current argument. Completed arguments are used to hide already set properties. */
    public static List<String> suggestOptions(EntityType type, Iterable<String> completedArguments, String partial) {
        Map<String, String> used;
        try {
            used = readArguments(completedArguments);
        } catch (IllegalArgumentException ex) {
            return List.of();
        }
        String prefix = partial.toLowerCase(Locale.ROOT);
        int equals = prefix.indexOf('=');
        String valuePrefix = equals < 0 ? "" : prefix.substring(equals + 1);
        Map<String, EntityProperty<?, ?>> available = new LinkedHashMap<>();
        for (EntityProperty<?, ?> property : PROPERTIES) {
            String name = property.name();
            if (!used.containsKey(name) && (name + "=").startsWith(equals < 0 ? prefix : prefix.substring(0, equals + 1))
                    && !available.containsKey(name) && property.supports(type)) {
                available.put(name, property);
            }
        }
        List<String> suggestions = new ArrayList<>();
        for (EntityProperty<?, ?> property : available.values()) {
            String start = property.name() + "=";
            if (equals < 0 && property.name().equals("profession")) {
                suggestions.add(start);
                continue;
            }
            for (String value : property.suggestions().apply(valuePrefix)) {
                if (value.startsWith(valuePrefix)) {
                    suggestions.add(start + value);
                }
            }
        }
        return suggestions;
    }

    private static EntityTemplate fromOptions(EntityType type, Map<String, String> options) {
        Map<EntityProperty<?, ?>, EntityProperty.Value<?, ?>> values = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : options.entrySet()) {
            String name = entry.getKey();
            EntityProperty<?, ?> property = PROPERTIES.stream()
                    .filter(candidate -> candidate.name().equals(name) && candidate.supports(type))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Property '" + name + "' is unavailable for " + type));
            values.put(property, property.parse(entry.getValue()));
        }
        // Apply in schema order, regardless of the order in the command or serialized string.
        List<EntityProperty.Value<?, ?>> ordered = PROPERTIES.stream().filter(values::containsKey).<EntityProperty.Value<?, ?>> map(values::get).toList();
        return new EntityTemplate(type, ordered);
    }

    private static Map<String, String> readArguments(Iterable<String> arguments) {
        Map<String, String> options = new LinkedHashMap<>();
        for (String argument : arguments) {
            int equals = argument.indexOf('=');
            if (equals <= 0 || argument.indexOf('=', equals + 1) >= 0) {
                throw new IllegalArgumentException("Expected property=value, got '" + argument + "'");
            }
            String name = argument.substring(0, equals).strip().toLowerCase(Locale.ROOT);
            String value = argument.substring(equals + 1).strip();
            if (name.isEmpty() || value.isEmpty()) {
                throw new IllegalArgumentException("Expected property=value, got '" + argument + "'");
            }
            if (options.putIfAbsent(name, value) != null) {
                throw new IllegalArgumentException("Duplicate property '" + name + "'");
            }
        }
        return options;
    }

    private static <E extends Entity> EntityProperty<E, Integer> size(Class<E> entityClass, BiConsumer<E, Integer> setter,
            int minimum, int maximum, List<String> suggestions) {
        return new EntityProperty<>("size", entityClass, type -> true, input -> {
            String error = "expected an integer between " + minimum + " and " + maximum;
            int value;
            try {
                value = Integer.parseInt(input);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(error);
            }
            if (value < minimum || value > maximum) {
                throw new IllegalArgumentException(error);
            }
            return value;
        }, value -> value, prefix -> suggestions, setter);
    }

    private static double readScale(String input) {
        String error = "expected a decimal number between " + MIN_SCALE + " and " + MAX_SCALE;
        BigDecimal value;
        try {
            value = new BigDecimal(input);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(error);
        }
        if (value.compareTo(MIN_SCALE) < 0 || value.compareTo(MAX_SCALE) > 0) {
            throw new IllegalArgumentException(error);
        }
        return value.doubleValue();
    }

    private static boolean readBoolean(String input) {
        return switch (input.toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("expected true or false");
        };
    }
}