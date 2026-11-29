package net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.client;
import net.chickalo.bugsbugsandmorebugs.entity.titanrhinobeetle.*;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRenderers;
import java.util.Map;
import java.util.WeakHashMap;

public final class TitanRhinoBeetleClient {
    public static final String MOD_ID = "bugsbugsandmorebugs";
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(TitanRhinoBeetleContent.id("titan_rhino_beetle"), "main");
    private static final Map<TitanRhinoBeetleEntity, Controller> CONTROLLERS = new WeakHashMap<>();
    private static final class Controller {
        final TitanRhinoBeetleAnimator animator = new TitanRhinoBeetleAnimator();
        int lastAction = -1, lastTick = -1;
        boolean hurt;
        void update(TitanRhinoBeetleEntity e) {
            if (lastTick == e.tickCount) return;
            lastTick = e.tickCount;
            var desired = !e.isAlive() ? TitanRhinoBeetleAnimator.State.DEAD : e.action() == TitanRhinoBeetleEntity.RESTING && !e.isVehicle() ? TitanRhinoBeetleAnimator.State.RESTING : TitanRhinoBeetleAnimator.State.STANDING;
            if (lastAction != e.action()) {
                if (lastAction == TitanRhinoBeetleEntity.EATING) animator.stop("rhino_beetle.eat");
                if (e.action() == TitanRhinoBeetleEntity.EATING) animator.play("rhino_beetle.eat");
                lastAction = e.action();
            }
            if (e.hurtTime > 0 && !hurt && e.isAlive()) animator.play("rhino_beetle.hurt");
            hurt = e.hurtTime > 0;
            animator.tick(e.getX(), e.getZ(), e.yBodyRot, e.animationGrounded(), e.isVehicle(), desired, null);
        }
    }
    static TitanRhinoBeetleAnimator animator(TitanRhinoBeetleEntity e) {
        Controller c = CONTROLLERS.computeIfAbsent(e, ignored -> new Controller()); c.update(e); return c.animator;
    }
    public static void register() {
        ModelLayerRegistry.registerModelLayer(LAYER, TitanRhinoBeetleModel::createBodyLayer);
        try (var stream = TitanRhinoBeetleClient.class.getResourceAsStream("/assets/" + MOD_ID + "/animations/titan_rhino_beetle.animation.json")) {
            if (stream == null) throw new IllegalStateException("Missing Titan Rhino Beetle animations");
            TitanRhinoBeetleAnimator.loadLibrary(stream);
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        EntityRenderers.register(TitanRhinoBeetleContent.BEETLE, TitanRhinoBeetleRenderer::new);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null) { CONTROLLERS.clear(); return; }
            if (client.isPaused()) return;
            for (var entity : client.level.entitiesForRendering()) if (entity instanceof TitanRhinoBeetleEntity beetle) animator(beetle);
        });
    }
}
