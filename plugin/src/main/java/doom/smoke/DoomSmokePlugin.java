package doom.smoke;

import org.bukkit.*;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DoomSmokePlugin extends JavaPlugin implements Listener {
    private final Map<UUID, BukkitTask> active = new HashMap<>();

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!player.isSneaking() || player.getInventory().getItemInMainHand().getType() != Material.MACE) return;
        event.setCancelled(true);

        RayTraceResult hit = player.getWorld().rayTrace(player.getEyeLocation(),
                player.getEyeLocation().getDirection(), 30, FluidCollisionMode.NEVER, true, 0.3,
                e -> e != player && e instanceof LivingEntity living && !living.isInvisible()
                        && player.canSee(e));
        if (hit == null || !(hit.getHitEntity() instanceof LivingEntity target)) return;

        BukkitTask old = active.remove(player.getUniqueId());
        if (old != null) old.cancel();

        // player.playSound and player.spawnParticle are only sent to the caster
        player.playSound(target.getLocation(), Sound.ENTITY_EVOKER_PREPARE_ATTACK, 1f, 0.6f);
        player.playSound(target.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 0.5f);

        BukkitTask task = new BukkitRunnable() {
            int ticks;

            @Override
            public void run() {
                if (ticks >= 100 || !player.isOnline() || !target.isValid()
                        || target.getWorld() != player.getWorld()) {
                    cancel();
                    return;
                }
                smoke(player, target, ticks);
                if (ticks % 20 == 10) player.playSound(target.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1f, 0.8f);
                ticks++;
            }
        }.runTaskTimer(this, 0L, 1L);
        active.put(player.getUniqueId(), task);
    }

    private void smoke(Player viewer, LivingEntity target, int ticks) {
        var green = new Particle.DustTransition(Color.fromRGB(0x39FF14), Color.fromRGB(0x020502), 2.0f);
        Location base = target.getLocation();
        double h = target.getHeight();
        for (int i = 0; i < 8; i++) {
            double a = ticks * 0.25 + i * Math.PI / 4;
            double y = ((ticks * 0.05 + i * 0.25) % 1.0) * (h + 0.4);
            viewer.spawnParticle(Particle.DUST_COLOR_TRANSITION,
                    base.clone().add(Math.cos(a) * 0.8, y, Math.sin(a) * 0.8), 1, 0, 0, 0, 0, green);
        }
        viewer.spawnParticle(Particle.LARGE_SMOKE, base.clone().add(0, h * 0.35, 0), 3, 0.4, h * 0.25, 0.4, 0.01);
        viewer.spawnParticle(Particle.SQUID_INK, base.clone().add(0, 0.2, 0), 1, 0.4, 0.1, 0.4, 0.01);
    }
}
