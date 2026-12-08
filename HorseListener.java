package dev.hollowpine.nametagmodels;

import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;

final class HorseListener implements Listener {

    private final NameTagModelsPlugin plugin;

    HorseListener(NameTagModelsPlugin plugin) {
        this.plugin = plugin;
    }

    /** Перейменування биркою. Ім'я ставиться вже після події, тому перевіряємо на наступному тіку. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onNameTag(PlayerInteractEntityEvent event) {
        ItemStack item = event.getPlayer().getInventory().getItem(event.getHand());
        if (item.getType() != Material.NAME_TAG) return;
        Entity target = event.getRightClicked();
        if (!plugin.modelConfig().allows(target.getType())) return;
        plugin.getServer().getScheduler().runTask(plugin, () -> plugin.applier().sync(target));
    }

    /** Чанк з кіньми завантажився (зокрема після рестарту) — повертаємо моделі. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        var entities = event.getEntities().stream()
                .filter(e -> plugin.modelConfig().allows(e.getType()))
                .toList();
        if (entities.isEmpty()) return;
        // Тік затримки, щоб ModelEngine встиг побачити сутності у світі.
        plugin.getServer().getScheduler().runTask(plugin, () -> entities.forEach(plugin.applier()::sync));
    }

    /** Коні, що з'являються вже з іменем (яйце призову з іменем, /summon з CustomName). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        Entity e = event.getEntity();
        if (e.customName() == null || !plugin.modelConfig().allows(e.getType())) return;
        plugin.getServer().getScheduler().runTask(plugin, () -> plugin.applier().sync(e));
    }
}
