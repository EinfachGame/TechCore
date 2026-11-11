package de.einfachgame.techcore.electronics;

import de.einfachgame.techcore.TechCore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Nachrichten für die Elektronik-Werkbank. */
public final class BenchPayloads {

    private BenchPayloads() {
    }

    /** Server -> Client: Werkbank-Bildschirm öffnen. */
    public record Open(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Open> ID = new Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "bench_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Open::pos, Open::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }

    /**
     * Client -> Server: Gerät bauen. transfer = das Handy in der Hand umbauen (Daten übernehmen, alte Bauteile
     * zurück).
     */
    public record Build(BlockPos pos, String design, boolean transfer) implements CustomPacketPayload {
        public static final Type<Build> ID = new Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "bench_build"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Build> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Build::pos,
                ByteBufCodecs.STRING_UTF8, Build::design,
                ByteBufCodecs.BOOL, Build::transfer,
                Build::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }
}
