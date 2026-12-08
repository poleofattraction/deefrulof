package dev.hollowpine.nametagmodels;

import com.ticxo.modelengine.api.ModelEngineAPI;
import com.ticxo.modelengine.api.model.ActiveModel;
import com.ticxo.modelengine.api.model.ModeledEntity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Optional;

/**
 * Приводить модель моба у відповідність до його імені.
 * Сам моб не замінюється: модель лише малюється поверх, тож усі
 * ванільні механіки коня (їзда, сідло, приручення) лишаються.
 */
final class ModelApplier {

    private final NameTagModelsPlugin plugin;
    /** Яку модель поставив саме цей плагін: щоб не чіпати чужі моделі. */
    private final NamespacedKey appliedKey;

    ModelApplier(NameTagModelsPlugin plugin) {
        this.plugin = plugin;
        this.appliedKey = new NamespacedKey(plugin, "applied_model");
    }

    /** @return true, якщо щось змінилося (модель додано або знято). */
    boolean sync(Entity entity) {
        ModelConfig cfg = plugin.modelConfig();
        if (!entity.isValid() || !cfg.allows(entity.getType())) return false;

        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        String applied = pdc.get(appliedKey, PersistentDataType.STRING);
        Optional<ModelConfig.Entry> wanted = cfg.forName(plainName(entity));

        // Ім'я змінили / прибрали з конфігу — знімаємо нашу стару модель.
        if (applied != null && (wanted.isEmpty() || !wanted.get().modelId().equals(applied))) {
            remove(entity, applied);
            pdc.remove(appliedKey);
            if (wanted.isEmpty()) return true;
        }
        if (wanted.isEmpty()) return false;

        ModelConfig.Entry entry = wanted.get();
        if (ModelEngineAPI.getBlueprint(entry.modelId()) == null) {
            // Blueprints ще генеруються або id з помилкою — спробуємо при наступній перевірці.
            return false;
        }

        ModeledEntity modeled = ModelEngineAPI.getOrCreateModeledEntity(entity);
        if (modeled.getModels().containsKey(entry.modelId())) {
            // Модель уже є (наприклад, ModelEngine сам відновив її з диска).
            pdc.set(appliedKey, PersistentDataType.STRING, entry.modelId());
            modeled.setBaseEntityVisible(!cfg.hideBase());
            return false;
        }

        ActiveModel model = ModelEngineAPI.createActiveModel(entry.modelId());
        if (model == null) return false;
        if (entry.scale() != 1.0) model.setScale(entry.scale());
        // false: хітбокс лишається ванільним кінським — сідати й годувати як завжди.
        modeled.addModel(model, false);
        modeled.setBaseEntityVisible(!cfg.hideBase());
        pdc.set(appliedKey, PersistentDataType.STRING, entry.modelId());
        return true;
    }

    private void remove(Entity entity, String modelId) {
        ModeledEntity modeled = ModelEngineAPI.getModeledEntity(entity.getUniqueId());
        if (modeled == null) return;
        ActiveModel model = modeled.getModels().get(modelId);
        modeled.removeModel(modelId);
        if (model != null) model.destroy();
        if (modeled.getModels().isEmpty()) {
            modeled.setBaseEntityVisible(true);
            ModelEngineAPI.removeModeledEntity(entity.getUniqueId());
        }
    }

    private static String plainName(Entity entity) {
        Component name = entity.customName();
        return name == null ? null : PlainTextComponentSerializer.plainText().serialize(name);
    }
}
