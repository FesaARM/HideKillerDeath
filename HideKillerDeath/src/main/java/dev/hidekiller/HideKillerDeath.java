package dev.hidekiller;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

/**
 * If the killer is invisible (potion) or vanished (SuperVanish / PremiumVanish / Essentials),
 * the death message no longer shows the killer's name or weapon.
 *   normal kill  -> "<victim> was killed"
 *   fire / lava  -> "<victim> burned to death"
 */
public final class HideKillerDeath extends JavaPlugin implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Component original = event.deathMessage();
        if (original == null) return;

        Player victim = event.getEntity();

        Entity cause = event.getDamageSource().getCausingEntity();
        boolean direct = cause instanceof Player;
        Player killer = direct ? (Player) cause : victim.getKiller();

        if (killer == null || killer.equals(victim)) return;
        if (!isHidden(killer)) return;

        String key = (original instanceof TranslatableComponent t) ? t.key() : "";

        // Indirect deaths (burned / fell / lava "whilst fighting X") only count when the
        // vanilla message really mentions the fight. Prevents rewriting mob kills.
        if (!direct && !isFightMessage(key)) return;

        String template = isFireKey(key)
                ? getConfig().getString("messages.burned", "<victim> burned to death")
                : getConfig().getString("messages.killed", "<victim> was killed");

        event.deathMessage(MM.deserialize(template,
                Placeholder.unparsed("victim", victim.getName())));
    }

    private boolean isHidden(Player p) {
        if (getConfig().getBoolean("detect.invisibility-potion", true)
                && p.hasPotionEffect(PotionEffectType.INVISIBILITY)) {
            return true;
        }
        if (getConfig().getBoolean("detect.vanish-plugins", true)) {
            for (MetadataValue v : p.getMetadata("vanished")) {
                if (v.asBoolean()) return true;
            }
        }
        return false;
    }

    private static boolean isFightMessage(String key) {
        return key.endsWith(".player") || key.contains(".assist") || key.contains(".finish");
    }

    private static boolean isFireKey(String key) {
        return key.contains("onFire") || key.contains("inFire")
                || key.contains("lava") || key.contains("hotFloor");
    }
}
