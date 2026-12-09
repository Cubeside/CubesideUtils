package de.iani.cubesideutils.bukkit.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

class EntityTemplatesTest {
    @Test
    void commandAndYamlRoundTrip() throws Exception {
        EntityTemplate original = EntityTemplates.parse(EntityType.HORSE, List.of("style=white_dots", "color=BLACK"));
        YamlConfiguration yaml = new YamlConfiguration();
        String serialized = EntityTemplates.serialize(original);
        assertEquals("horse{color=black,style=white_dots}", serialized);
        yaml.set("mount", serialized);

        YamlConfiguration reloaded = new YamlConfiguration();
        reloaded.loadFromString(yaml.saveToString());
        assertEquals(Map.of("color", "black", "style", "white_dots"), original.getOptions());
        assertEquals(original, EntityTemplates.deserialize(reloaded.getString("mount")));
        assertThrows(UnsupportedOperationException.class, () -> original.getOptions().clear());
    }

    @Test
    void validatesNativeSizeRanges() {
        assertEquals(127, EntityTemplates.parse(EntityType.SLIME, List.of("size=127")).getOptions().get("size"));
        assertEquals(1, EntityTemplates.parse(EntityType.MAGMA_CUBE, List.of("size=1")).getOptions().get("size"));
        assertEquals(0, EntityTemplates.parse(EntityType.PHANTOM, List.of("size=0")).getOptions().get("size"));
        assertEquals(64, EntityTemplates.parse(EntityType.PHANTOM, List.of("size=64")).getOptions().get("size"));
        assertEquals(2, EntityTemplates.parse(EntityType.SULFUR_CUBE, List.of("size=2")).getOptions().get("size"));

        assertThrows(IllegalArgumentException.class, () -> EntityTemplates.parse(EntityType.SLIME, List.of("size=0")));
        assertThrows(IllegalArgumentException.class, () -> EntityTemplates.parse(EntityType.MAGMA_CUBE, List.of("size=128")));
        assertThrows(IllegalArgumentException.class, () -> EntityTemplates.parse(EntityType.PHANTOM, List.of("size=65")));
        assertThrows(IllegalArgumentException.class, () -> EntityTemplates.parse(EntityType.SULFUR_CUBE, List.of("size=3")));
        assertThrows(IllegalArgumentException.class, () -> EntityTemplates.parse(EntityType.PHANTOM, List.of("size=1.5")));
    }

    @Test
    void rejectsUnsupportedDuplicateAndMalformedOptions() {
        assertThrows(IllegalArgumentException.class, () -> EntityTemplates.parse(EntityType.SHEEP, List.of("profession=librarian")));
        assertThrows(IllegalArgumentException.class, () -> EntityTemplates.parse(EntityType.SHEEP, List.of("color=blue", "COLOR=red")));
        assertThrows(IllegalArgumentException.class, () -> EntityTemplates.parse(EntityType.SHEEP, List.of("color=")));

    }

    @Test
    void acceptsOriginalTypeNamesAndNormalizesWhitespace() {
        EntityTemplate villager = EntityTemplates.of(EntityType.VILLAGER);
        assertEquals(villager, EntityTemplates.deserialize("VILLAGER"));
        assertEquals(villager, EntityTemplates.deserialize(" villager { } "));
        assertEquals("villager", EntityTemplates.serialize(villager));

        var horse = EntityTemplates.deserialize(" HORSE { style = white_dots , color = black } ");
        assertEquals("horse{color=black,style=white_dots}", EntityTemplates.serialize(horse));
    }

    @Test
    void roundTripsNumericAndBooleanProperties() {
        for (String serialized : List.of("phantom{size=3}", "snow_golem{pumpkin=false}", "snow_golem{pumpkin=true}")) {
            assertEquals(serialized, EntityTemplates.serialize(EntityTemplates.deserialize(serialized)));
        }
    }

    @Test
    void rejectsMalformedSerializedTemplates() {
        for (String serialized : List.of("villager{", "villager}", "villager{}}", "villager{{}}", "villager{}trailing",
                "sheep{color=}", "sheep{color=blue,}", "sheep{color=blue,COLOR=red}", "sheep{profession=librarian}",
                "sheep{color=blue=red}", "sheep{color}")) {
            assertThrows(IllegalArgumentException.class, () -> EntityTemplates.deserialize(serialized), serialized);
        }
    }

    @Test
    void suggestsValuesForThisTypeAndHidesUsedProperties() {
        assertTrue(EntityTemplates.suggestOptions(EntityType.FOX, List.of(), "v").contains("variant=snow"));
        assertEquals(List.of("variant=snow"), EntityTemplates.suggestOptions(EntityType.FOX, List.of(), "variant=sn"));
        assertEquals(List.of(), EntityTemplates.suggestOptions(EntityType.FOX, List.of("variant=red"), "v"));
        assertEquals(List.of(), EntityTemplates.suggestOptions(EntityType.SHEEP, List.of(), "v"));
        assertEquals(List.of("size=1", "size=2"), EntityTemplates.suggestOptions(EntityType.SULFUR_CUBE, List.of(), "size="));
    }
}