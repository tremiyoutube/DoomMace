package doom.smoke;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.entity.Entity;

/** A soft cloud of smoke that swirls around its target and follows it. */
class SmokePuff extends SingleQuadParticle {
    private final Entity target;
    private final double radius;
    private final double height;
    private final float size;
    private final float spin;
    private final float strength;
    private double angle;

    SmokePuff(ClientLevel level, Entity target, TextureAtlasSprite sprite, boolean green) {
        super(level, target.getX(), target.getY(), target.getZ(), sprite);
        this.target = target;
        this.angle = Math.random() * Math.PI * 2;
        this.radius = 0.3 + Math.random() * 0.45;
        this.height = Math.random() * target.getBbHeight() * 0.85;
        this.size = 0.3f + (float) Math.random() * 0.25f;
        this.spin = (float) (Math.random() - 0.5) * 0.12f;
        this.strength = green ? 0.75f : 0.9f;
        this.lifetime = 20 + (int) (Math.random() * 15);
        this.roll = this.oRoll = (float) (Math.random() * Math.PI * 2);
        this.quadSize = size * 0.6f;
        this.alpha = 0f;
        this.hasPhysics = false;
        if (green) setColor(0.18f, 0.95f, 0.08f);
        else setColor(0.02f, 0.04f, 0.02f);
        follow();
        this.xo = x;
        this.yo = y;
        this.zo = z;
    }

    private void follow() {
        double r = radius * (1 + 0.4 * age / lifetime);
        setPos(target.getX() + Math.cos(angle) * r,
                target.getY() + height + age * 0.025,
                target.getZ() + Math.sin(angle) * r);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime || !target.isAlive()) {
            remove();
            return;
        }
        float t = (float) age / lifetime;
        angle += 0.14;
        roll += spin;
        quadSize = size * (0.6f + t);
        alpha = strength * (float) Math.sin(Math.PI * t);
        follow();
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }
}
