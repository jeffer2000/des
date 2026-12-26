package com.example.desmembrar.client;

import com.example.desmembrar.Net;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class DesmembrarClient implements ClientModInitializer {
    private static final class Piece {
        ModelPart part; Identifier texture; Vec3d pos, vel; int age; boolean grounded;
    }
    private static final List<Piece> PIECES = new ArrayList<>();
    private boolean holding;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("desmembrar", "main"));
        KeyBinding grab = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.desmembrar.grab", GLFW.GLFW_KEY_G, cat));
        KeyBinding rip = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.desmembrar.rip", GLFW.GLFW_KEY_R, cat));

        ClientPlayNetworking.registerGlobalReceiver(Net.Part.ID, (p, ctx) -> onPart(ctx.client(), p));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> { Limbs.REMOVED.clear(); PIECES.clear(); holding = false; });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) return;
            while (grab.wasPressed()) {
                if (holding) {
                    ClientPlayNetworking.send(new Net.Grab(-1));
                    holding = false;
                } else if (client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof MobEntity mob) {
                    ClientPlayNetworking.send(new Net.Grab(mob.getId()));
                    holding = true;
                }
            }
            while (rip.wasPressed()) ClientPlayNetworking.send(new Net.Rip(0));
            tickPieces(client);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.world == null) return;
            Vec3d cam = context.worldState().cameraRenderState.pos;
            MatrixStack m = context.matrices();
            for (Piece p : PIECES) {
                int light = WorldRenderer.getLightmapCoordinates(client.world, BlockPos.ofFloored(p.pos));
                m.push();
                m.translate(p.pos.x - cam.x, p.pos.y - cam.y, p.pos.z - cam.z);
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(p.grounded ? 90 : p.age * 25));
                if (!p.grounded) m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(p.age * 13));
                m.scale(-1, -1, 1);
                context.commandQueue().submitCustom(m, RenderLayers.entityCutoutNoCull(p.texture), (entry, vertices) -> {
                    MatrixStack local = new MatrixStack();
                    local.peek().copy(entry);
                    ModelTransform saved = p.part.getTransform();
                    boolean visible = p.part.visible;
                    p.part.resetTransform();
                    p.part.setOrigin(0, 0, 0);
                    p.part.visible = true;
                    p.part.render(local, vertices, light, OverlayTexture.DEFAULT_UV);
                    p.part.visible = visible;
                    p.part.setTransform(saved);
                });
                m.pop();
            }
        });
    }

    @SuppressWarnings("unchecked")
    private void onPart(MinecraftClient client, Net.Part packet) {
        if (client.world == null || !(client.world.getEntityById(packet.entity()) instanceof LivingEntity mob)) return;
        Limbs.REMOVED.merge(packet.entity(), 1 << packet.slot(), (a, b) -> a | b);
        if (packet.slot() == 4) holding = false;
        if (!(client.getEntityRenderDispatcher().getRenderer(mob) instanceof LivingEntityRenderer<?, ?, ?> raw)) return;
        LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?> renderer =
                (LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>) raw;
        ModelPart part = Limbs.find(renderer.getModel().getRootPart(), packet.slot());
        if (part == null) return;
        Piece p = new Piece();
        p.part = part;
        p.texture = renderer.getTexture(renderer.getAndUpdateRenderState(mob, 1f));
        p.pos = new Vec3d(mob.getX(), mob.getY() + mob.getHeight() * (packet.slot() == 4 ? 0.95 : 0.6), mob.getZ());
        var random = client.world.getRandom();
        p.vel = new Vec3d((random.nextDouble() - 0.5) * 0.4, 0.35, (random.nextDouble() - 0.5) * 0.4);
        PIECES.add(p);
    }

    private static void tickPieces(MinecraftClient client) {
        if (client.isPaused()) return;
        PIECES.removeIf(p -> ++p.age > 200); // desaparecen a los 10 segundos
        for (Piece p : PIECES) {
            if (p.grounded) continue;
            Vec3d next = p.pos.add(p.vel);
            BlockPos below = BlockPos.ofFloored(next.x, next.y - 0.15, next.z);
            if (p.vel.y < 0 && !client.world.getBlockState(below).getCollisionShape(client.world, below).isEmpty()) {
                p.grounded = true;
                p.pos = new Vec3d(next.x, below.getY() + 1.15, next.z);
            } else {
                p.pos = next;
                p.vel = p.vel.add(0, -0.04, 0);
            }
        }
    }
}
