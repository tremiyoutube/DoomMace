package doom.smoke;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class DoomSmokeClient implements ClientModInitializer {
    private static final double RANGE = 30;
    private static final int DURATION = 100; // 5 seconds

    private LivingEntity target;
    private int ticks;

    @Override
    public void onInitializeClient() {
        // START tick runs before vanilla reads keys, so we can take the off-hand press
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) { target = null; return; }

        if (mc.screen == null && mc.player.isShiftKeyDown() && mc.player.getMainHandItem().is(Items.MACE)) {
            boolean pressed = false;
            while (mc.options.keySwapOffhand.consumeClick()) pressed = true;
            if (pressed) {
                LivingEntity found = lookedAt(mc);
                if (found != null) {
                    target = found;
                    ticks = 0;
                    sound(mc, SoundEvents.EVOKER_PREPARE_ATTACK, 1f, 0.6f);
                    sound(mc, SoundEvents.FIRE_EXTINGUISH, 0.8f, 0.5f);
                }
            }
        }

        if (target == null || mc.isPaused()) return;
        if (!target.isAlive() || target.level() != mc.level || ticks >= DURATION) { target = null; return; }
        smoke(mc);
        if (ticks % 20 == 10) sound(mc, SoundEvents.WARDEN_HEARTBEAT, 1f, 0.8f);
        ticks++;
    }

    private LivingEntity lookedAt(Minecraft mc) {
        Vec3 from = mc.player.getEyePosition();
        // stop at walls
        Vec3 to = mc.player.pick(RANGE, 1f, false).getLocation();
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || !(e instanceof LivingEntity living) || !living.isAlive() || e.isInvisible()) continue;
            var hit = e.getBoundingBox().inflate(0.3).clip(from, to);
            if (hit.isPresent() && from.distanceToSqr(hit.get()) < bestDist) {
                best = living;
                bestDist = from.distanceToSqr(hit.get());
            }
        }
        return best;
    }

    private void smoke(Minecraft mc) {
        var atlas = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
        for (int i = 0; i < 5; i++) {
            TextureAtlasSprite sprite = atlas.getSprite(
                    Identifier.fromNamespaceAndPath("doomsmoke", "smoke_" + (int) (Math.random() * 3)));
            mc.particleEngine.add(new SmokePuff(mc.level, target, sprite, i < 2));
        }
    }

    private void sound(Minecraft mc, SoundEvent s, float volume, float pitch) {
        mc.level.playLocalSound(target.getX(), target.getY(), target.getZ(), s,
                SoundSource.PLAYERS, volume, pitch, false);
    }
}
