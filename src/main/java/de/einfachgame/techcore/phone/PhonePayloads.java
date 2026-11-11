package de.einfachgame.techcore.phone;

import de.einfachgame.techcore.TechCore;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Die Nachrichten zwischen Spiel (Client) und Server für die Telefone. */
public final class PhonePayloads {

    private PhonePayloads() {
    }

    public static final int ACTION_REFRESH = 0;
    public static final int ACTION_SET_NAME = 1;
    public static final int ACTION_CALL = 2;
    public static final int ACTION_ACCEPT = 3;
    public static final int ACTION_HANG_UP = 4;
    public static final int ACTION_SAY = 5;

    public static final int STATUS_NEED_NAME = 0;
    public static final int STATUS_IDLE = 1;
    public static final int STATUS_CALLING = 2;
    public static final int STATUS_RINGING = 3;
    public static final int STATUS_IN_CALL = 4;

    /** Client -> Server: Knopf im Telefon gedrückt. */
    public record Action(BlockPos pos, int action, String text) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Action> ID =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "phone_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Action::pos,
                ByteBufCodecs.VAR_INT, Action::action,
                ByteBufCodecs.STRING_UTF8, Action::text,
                Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }

    /** Server -> Client: Zustand des Telefons (öffnet oder aktualisiert den Bildschirm). */
    public record State(BlockPos pos, String ownName, int status, String partner, List<String> phones)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<State> ID =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "phone_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, State::pos,
                ByteBufCodecs.STRING_UTF8, State::ownName,
                ByteBufCodecs.VAR_INT, State::status,
                ByteBufCodecs.STRING_UTF8, State::partner,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), State::phones,
                State::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }

    /** Server -> Client: eine Zeile im Gespräch. */
    public record Line(String text) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Line> ID =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "phone_line"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Line> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Line::text, Line::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }
}
