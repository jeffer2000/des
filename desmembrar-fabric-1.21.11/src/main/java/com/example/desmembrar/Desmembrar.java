package com.example.desmembrar;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public class Desmembrar implements ModInitializer {
    private static final class Hold {
        MobEntity mob; boolean hadAiOff; int parts; int cooldown;
    }
    private static final Map<UUID, Hold> HOLDS = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Net.Grab.ID, Net.Grab.CODEC);
        PayloadTypeRegistry.playC2S().register(Net.Rip.ID, Net.Rip.CODEC);
        PayloadTypeRegistry.playS2C().register(Net.Part.ID, Net.Part.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(Net.Grab.ID, (p, ctx) -> grab(ctx.player(), p.id()));
        ServerPlayNetworking.registerGlobalReceiver(Net.Rip.ID, (p, ctx) -> rip(ctx.player()));
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> release(h.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> new ArrayList<>(HOLDS.keySet()).forEach(Desmembrar::release));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (UUID id : new ArrayList<>(HOLDS.keySet())) {
                Hold h = HOLDS.get(id);
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
                if (player == null || !player.isAlive() || !h.mob.isAlive()
                        || h.mob.getEntityWorld() != player.getEntityWorld()) {
                    release(id);
                    continue;
                }
                // El mob queda suspendido frente al jugador; tiembla justo despues de arrancarle algo
                Vec3d pos = player.getEyePos().add(player.getRotationVector().multiply(1.5 + h.mob.getWidth()));
                double shake = h.cooldown > 0 ? Math.sin(h.cooldown * 2.5) * 0.15 : 0;
                if (h.cooldown > 0) h.cooldown--;
                h.mob.requestTeleport(pos.x + shake, pos.y - h.mob.getHeight() / 2, pos.z);
                h.mob.setVelocity(Vec3d.ZERO);
                h.mob.fallDistance = 0;
            }
        });
    }

    private static void grab(ServerPlayerEntity player, int entityId) {
        release(player.getUuid());
        if (entityId < 0 || player.isSpectator()) return;
        Entity e = player.getEntityWorld().getEntityById(entityId);
        if (!(e instanceof MobEntity mob) || !mob.isAlive() || player.squaredDistanceTo(mob) > 36) return;
        if (HOLDS.values().stream().anyMatch(h -> h.mob == mob)) return;
        Hold h = new Hold();
        h.mob = mob;
        h.hadAiOff = mob.isAiDisabled();
        mob.setAiDisabled(true);
        HOLDS.put(player.getUuid(), h);
    }

    private static void release(UUID id) {
        Hold h = HOLDS.remove(id);
        if (h != null) h.mob.setAiDisabled(h.hadAiOff);
    }

    private static void rip(ServerPlayerEntity player) {
        Hold h = HOLDS.get(player.getUuid());
        if (h == null || h.cooldown > 0 || h.parts >= 5) return;
        MobEntity mob = h.mob;
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        int slot = h.parts++; // 0,1 brazos  2,3 piernas  4 cabeza
        h.cooldown = 12;

        Net.Part packet = new Net.Part(mob.getId(), slot);
        Set<ServerPlayerEntity> viewers = new HashSet<>(PlayerLookup.tracking(mob));
        viewers.add(player);
        viewers.forEach(v -> ServerPlayNetworking.send(v, packet));

        double y = mob.getY() + mob.getHeight() * (slot == 4 ? 0.9 : slot < 2 ? 0.6 : 0.3);
        world.spawnParticles(new DustParticleEffect(0xAA0000, 1.6f), mob.getX(), y, mob.getZ(), 60, 0.25, 0.25, 0.25, 0.1);
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.getDefaultState()),
                mob.getX(), y, mob.getZ(), 40, 0.2, 0.2, 0.2, 0.15);
        world.playSound(null, mob.getX(), y, mob.getZ(), SoundEvents.ENTITY_SLIME_SQUISH, SoundCategory.NEUTRAL, 1.2f, 0.7f);
        player.swingHand(Hand.MAIN_HAND, true);

        if (slot == 4) {
            release(player.getUuid());
            mob.kill(world);
        } else {
            mob.damage(world, world.getDamageSources().playerAttack(player), 0.01f); // destello rojo
        }
    }
}
