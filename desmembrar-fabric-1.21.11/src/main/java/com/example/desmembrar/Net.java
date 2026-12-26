package com.example.desmembrar;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public final class Net {
    /** id = mob a agarrar, -1 = soltar */
    public record Grab(int id) implements CustomPayload {
        public static final Id<Grab> ID = new Id<>(Identifier.of("desmembrar", "grab"));
        public static final PacketCodec<RegistryByteBuf, Grab> CODEC =
                PacketCodec.tuple(PacketCodecs.VAR_INT, Grab::id, Grab::new);
        public Id<? extends CustomPayload> getId() { return ID; }
    }
    public record Rip(int unused) implements CustomPayload {
        public static final Id<Rip> ID = new Id<>(Identifier.of("desmembrar", "rip"));
        public static final PacketCodec<RegistryByteBuf, Rip> CODEC =
                PacketCodec.tuple(PacketCodecs.VAR_INT, Rip::unused, Rip::new);
        public Id<? extends CustomPayload> getId() { return ID; }
    }
    public record Part(int entity, int slot) implements CustomPayload {
        public static final Id<Part> ID = new Id<>(Identifier.of("desmembrar", "part"));
        public static final PacketCodec<RegistryByteBuf, Part> CODEC =
                PacketCodec.tuple(PacketCodecs.VAR_INT, Part::entity, PacketCodecs.VAR_INT, Part::slot, Part::new);
        public Id<? extends CustomPayload> getId() { return ID; }
    }
}
