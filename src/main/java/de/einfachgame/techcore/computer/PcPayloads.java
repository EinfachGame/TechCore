package de.einfachgame.techcore.computer;

import de.einfachgame.techcore.TechCore;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Nachrichten zwischen Spiel (Client) und Server für den PC. */
public final class PcPayloads {

    private PcPayloads() {
    }

    public static final int ACTION_REFRESH = 0;
    public static final int ACTION_SEND_MESSAGE = 1;
    public static final int ACTION_SAVE_NOTE = 2;
    public static final int ACTION_CLEAR_INBOX = 3;
    /** Speicher des PCs (Dateien, Apps, Einstellungen als JSON-Text) sichern. */
    public static final int ACTION_SAVE_STORAGE = 4;
    /** Bank: Überweisung (Ziel = Spielername, Text = Betrag). */
    public static final int ACTION_BANK_TRANSFER = 10;
    /** TechBay: den Stapel in der Hand verkaufen (Text = Preis). */
    public static final int ACTION_MARKET_SELL = 11;
    /** TechBay: kaufen (Ziel = Angebots-Nummer). */
    public static final int ACTION_MARKET_BUY = 12;
    /** TechBay: eigenes Angebot zurücknehmen (Ziel = Angebots-Nummer). */
    public static final int ACTION_MARKET_CANCEL = 13;
    /** Zähler-Vertrag kündigen (Ziel = Zähler-Schlüssel). */
    public static final int ACTION_CONTRACT_END = 14;

    /** Web: Seite holen (Ziel = Adresse, Text = Kennung der anfragenden App, "edit" = Quelltext). */
    public static final int ACTION_WEB_GET = 20;
    /** Web: Seite speichern (Ziel = "domain/seite", Text = Inhalt). */
    public static final int ACTION_WEB_SAVE = 21;
    /** Web: neue Webseite anlegen oder Titel ändern (Ziel = Adresse, Text = Titel). */
    public static final int ACTION_WEB_CREATE = 22;
    /** Web: Seite löschen (Ziel = "domain/seite") oder ganze Webseite (Ziel = "domain"). */
    public static final int ACTION_WEB_DELETE = 23;
    /** Web: eigene Webseiten und Server abfragen. */
    public static final int ACTION_WEB_MY = 24;
    /** Web: Gästebuch-Eintrag (Ziel = domain, Text = Eintrag). */
    public static final int ACTION_WEB_GUESTBOOK = 25;
    /** Web: an den Besitzer einer Webseite bezahlen (Ziel = domain, Text = Betrag). */
    public static final int ACTION_WEB_PAY = 26;

    /**
     * Erkennungszeichen für das Smartphone (statt der Position eines PCs). Liegt hinter der Weltgrenze, also gibt es
     * dort nie einen PC. Wichtig: Positionen werden beim Senden gepackt (Y nur -2048..2047, X/Z bis 33.554.431),
     * deshalb muss der Wert so gewählt sein, dass er unverändert ankommt.
     */
    public static final BlockPos PHONE_POS = new BlockPos(33_000_000, 0, 33_000_000);

    public static final int STATUS_RUNNING = 0;
    public static final int STATUS_NO_POWER = 1;
    public static final int STATUS_NO_SIGNAL = 2;

    /** Client -> Server. Bei Nachrichten: target = Empfänger, text = Inhalt. Bei Notiz: text = Notiz. */
    public record Action(BlockPos pos, int action, String target, String text) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Action> ID =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "pc_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Action::pos,
                ByteBufCodecs.VAR_INT, Action::action,
                ByteBufCodecs.STRING_UTF8, Action::target,
                ByteBufCodecs.STRING_UTF8, Action::text,
                Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }

    /**
     * Server -> Client: Antwort aus dem TechNet. tag = Kennung der anfragenden App, status = siehe WebStore,
     * extra = Zusatzdaten als JSON (Verzeichnis, eigene Seiten, Gästebuch).
     */
    public record WebPage(String tag, int status, String address, String title, String body, String extra)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<WebPage> ID =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "web_page"));
        public static final StreamCodec<RegistryFriendlyByteBuf, WebPage> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, WebPage::tag,
                ByteBufCodecs.VAR_INT, WebPage::status,
                ByteBufCodecs.STRING_UTF8, WebPage::address,
                ByteBufCodecs.STRING_UTF8, WebPage::title,
                ByteBufCodecs.STRING_UTF8, WebPage::body,
                ByteBufCodecs.STRING_UTF8, WebPage::extra,
                WebPage::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }

    /** Server -> Client: Zustand des PCs (öffnet oder aktualisiert den Bildschirm). */
    public record State(BlockPos pos, int status, int energy, int towerDistance, String note,
                        List<String> inbox, List<String> players, String storage, long uptime, String economy)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<State> ID =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(TechCore.MOD_ID, "pc_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, State::pos,
                ByteBufCodecs.VAR_INT, State::status,
                ByteBufCodecs.VAR_INT, State::energy,
                ByteBufCodecs.VAR_INT, State::towerDistance,
                ByteBufCodecs.STRING_UTF8, State::note,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), State::inbox,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), State::players,
                ByteBufCodecs.STRING_UTF8, State::storage,
                ByteBufCodecs.VAR_LONG, State::uptime,
                ByteBufCodecs.STRING_UTF8, State::economy,
                State::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }
}
