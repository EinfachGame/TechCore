package de.einfachgame.techcore.security;

import de.einfachgame.techcore.TechCore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Nachrichten für das Zahlenschloss. Der Code selbst wird nie zum Client geschickt. */
public final class KeypadPayloads {

    private KeypadPayloads() {
    }

    public static final int ENTER = 0;
    public static final int SET_CODE = 1;
    public static final int LOCK = 2;
    public static final int AUTOLOCK = 3;
    public static final int REDSTONE = 4;
    public static final int AUTHORIZE = 5;
    public static final int DEAUTHORIZE = 6;
    public static final int OPEN_TRUSTED = 7;

    /**
     * Server -> Client: Zahlenschloss öffnen bzw. Anzeige erneuern.
     * flags: 1 = Besitzer, 2 = Code gesetzt, 4 = freigegeben, 8 = Redstone erlaubt.
     */
    public record Open(BlockPos pos, int kind, String title, int flags, int failed, int autoLock, String owner,
                       String authorized, int countdown, String message) implements CustomPacketPayload {
        public static final Type<Open> ID = new Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "keypad_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of(
                (buf, p) -> {
                    BlockPos.STREAM_CODEC.encode(buf, p.pos());
                    buf.writeVarInt(p.kind());
                    buf.writeUtf(p.title(), 256);
                    buf.writeVarInt(p.flags());
                    buf.writeVarInt(p.failed());
                    buf.writeVarInt(p.autoLock());
                    buf.writeUtf(p.owner(), 64);
                    buf.writeUtf(p.authorized(), 2048);
                    buf.writeVarInt(p.countdown() + 1);
                    buf.writeUtf(p.message(), 256);
                },
                buf -> new Open(BlockPos.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readUtf(256), buf.readVarInt(),
                        buf.readVarInt(), buf.readVarInt(), buf.readUtf(64), buf.readUtf(2048), buf.readVarInt() - 1,
                        buf.readUtf(256)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }

    /** Client -> Server: Eingabe am Zahlenschloss. */
    public record Action(BlockPos pos, int action, String text) implements CustomPacketPayload {
        public static final Type<Action> ID = new Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "keypad_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Action::pos,
                ByteBufCodecs.VAR_INT, Action::action,
                ByteBufCodecs.stringUtf8(64), Action::text,
                Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }
}
