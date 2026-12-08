package dev.hollowpine.nametagmodels;

import com.ticxo.modelengine.api.ModelEngineAPI;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

public final class NameTagModelsPlugin extends JavaPlugin {

    private ModelConfig modelConfig;
    private ModelApplier applier;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        modelConfig = ModelConfig.load(this);
        applier = new ModelApplier(this);
        getServer().getPluginManager().registerEvents(new HorseListener(this), this);

        // ModelEngine генерує blueprints уже після старту сервера.
        // Чекаємо, поки з'являться потрібні моделі, і тоді проходимо всіх
        // коней, які вже завантажені (спавн-чанки тощо).
        new BukkitRunnable() {
            int attempts = 0;

            @Override
            public void run() {
                attempts++;
                if (blueprintsReady() || attempts >= 60) {
                    if (attempts >= 60) {
                        getLogger().warning("ModelEngine не віддав частину моделей за 60 с. "
                                + "Перевірте id у config.yml і /meg reload, потім /ntm reload.");
                    }
                    rescanAll();
                    cancel();
                }
            }
        }.runTaskTimer(this, 20L, 20L);
    }

    boolean blueprintsReady() {
        for (ModelConfig.Entry e : modelConfig.entries()) {
            if (ModelEngineAPI.getBlueprint(e.modelId()) == null) return false;
        }
        return true;
    }

    void rescanAll() {
        int count = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (applier.sync(entity)) count++;
            }
        }
        getLogger().info("Перевірено завантажених мобів, моделей застосовано/знято: " + count);
    }

    ModelConfig modelConfig() {
        return modelConfig;
    }

    ModelApplier applier() {
        return applier;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            modelConfig = ModelConfig.load(this);
            rescanAll();
            sender.sendMessage("NameTagModels: конфіг перезавантажено, моделей у мапі: "
                    + modelConfig.entries().size());
            return true;
        }
        return false;
    }
}
