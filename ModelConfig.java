package dev.hollowpine.nametagmodels;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;

import java.util.*;

/** Знімок config.yml: мапа «ім'я на бирці → модель» і налаштування. */
final class ModelConfig {

    record Entry(String name, String modelId, double scale) {}

    private final Map<String, Entry> byName = new HashMap<>();
    private final Set<EntityType> entityTypes = EnumSet.noneOf(EntityType.class);
    private final boolean caseSensitive;
    private final boolean hideBase;

    private ModelConfig(boolean caseSensitive, boolean hideBase) {
        this.caseSensitive = caseSensitive;
        this.hideBase = hideBase;
    }

    static ModelConfig load(NameTagModelsPlugin plugin) {
        FileConfiguration cfg = plugin.getConfig();
        ModelConfig mc = new ModelConfig(
                cfg.getBoolean("case-sensitive", false),
                cfg.getBoolean("hide-base-entity", true));

        for (String raw : cfg.getStringList("entity-types")) {
            try {
                mc.entityTypes.add(EntityType.valueOf(raw.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Невідомий тип моба в entity-types: " + raw);
            }
        }
        if (mc.entityTypes.isEmpty()) mc.entityTypes.add(EntityType.HORSE);

        ConfigurationSection models = cfg.getConfigurationSection("models");
        if (models != null) {
            for (String name : models.getKeys(false)) {
                String modelId;
                double scale = 1.0;
                if (models.isConfigurationSection(name)) {
                    ConfigurationSection s = models.getConfigurationSection(name);
                    modelId = s.getString("model");
                    scale = s.getDouble("scale", 1.0);
                } else {
                    modelId = models.getString(name);
                }
                if (modelId == null || modelId.isBlank()) {
                    plugin.getLogger().warning("Для імені \"" + name + "\" не вказано model");
                    continue;
                }
                Entry e = new Entry(name, modelId.trim(), scale);
                mc.byName.put(mc.normalize(name), e);
            }
        }
        return mc;
    }

    String normalize(String name) {
        return caseSensitive ? name : name.trim().toLowerCase(Locale.ROOT);
    }

    Optional<Entry> forName(String name) {
        if (name == null) return Optional.empty();
        return Optional.ofNullable(byName.get(normalize(name)));
    }

    Collection<Entry> entries() {
        return byName.values();
    }

    boolean allows(EntityType type) {
        return entityTypes.contains(type);
    }

    boolean hideBase() {
        return hideBase;
    }
}
