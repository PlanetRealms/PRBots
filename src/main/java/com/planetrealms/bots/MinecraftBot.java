package com.planetrealms.bots;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.geysermc.mcprotocollib.network.ClientSession;
import org.geysermc.mcprotocollib.network.Session;
import org.geysermc.mcprotocollib.network.event.session.ConnectedEvent;
import org.geysermc.mcprotocollib.network.event.session.DisconnectedEvent;
import org.geysermc.mcprotocollib.network.event.session.SessionAdapter;
import org.geysermc.mcprotocollib.network.factory.ClientNetworkSessionFactory;
import org.geysermc.mcprotocollib.network.packet.Packet;
import org.geysermc.mcprotocollib.protocol.MinecraftProtocol;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundLoginPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundChatCommandPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundChatPacket;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.BitSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class MinecraftBot {

    private final @NotNull MinecraftProtocol minecraftProtocol;

    @Getter
    private @Nullable ClientSession session;

    @Getter
    private volatile boolean loggedIn;

    public MinecraftBot(@NotNull String username) {
        this.minecraftProtocol = new MinecraftProtocol(username);
    }

    public @NotNull String getUsername() {
        return minecraftProtocol.getProfile().getName();
    }

    public @NotNull UUID getPlayerId() {
        return minecraftProtocol.getProfile().getId();
    }

    /**
     * Asynchronously connects the bot to the given server.
     * <p>
     * The returned future completes normally once the bot has fully joined
     * (i.e. the {@link ClientboundLoginPacket} has been received).
     * It completes exceptionally if the session is disconnected before login
     * succeeds — the cause is the disconnect reason wrapped in an
     * {@link IllegalStateException}, with the original throwable (if any)
     * attached as the cause.
     *
     * @param host server hostname or IP
     * @param port server port
     * @return a {@link CompletableFuture} that resolves on successful login
     * @throws IllegalStateException if the bot is already connected
     */
    public @NotNull CompletableFuture<Void> connect(@NotNull final String host, final int port) {
        if (loggedIn)
            throw new IllegalStateException("Bot is already connected.");

        loggedIn = false;
        final CompletableFuture<Void> future = new CompletableFuture<>();

        session = ClientNetworkSessionFactory.factory()
                .setRemoteSocketAddress(new InetSocketAddress(host, port))
                .setProtocol(minecraftProtocol)
                .create();

        final String username = this.getUsername();

        session.addListener(new SessionAdapter() {

            @Override
            public void connected(ConnectedEvent event) {
                log.info("Socket connected for bot {}", username);
            }

            @Override
            public void packetReceived(Session session, Packet packet) {
                if (packet instanceof ClientboundLoginPacket && !loggedIn) {
                    loggedIn = true;
                    log.info("Bot {} fully joined the server", username);
                    future.complete(null);
                }
            }

            @Override
            public void disconnected(DisconnectedEvent event) {
                loggedIn = false;
                log.info("Bot {} disconnected: {}", username, PlainTextComponentSerializer.plainText().serialize(event.getReason()));

                if (event.getCause() != null)
                    log.error("Disconnect cause", event.getCause());

                // If the future is not yet done, the disconnect happened before
                // a successful login — complete it exceptionally so callers are notified.
                if (!future.isDone()) {
                    final String reason = event.getReason() != null
                            ? event.getReason().toString()
                            : "Unknown reason";
                    future.completeExceptionally(
                            new IllegalStateException("Disconnected before login: " + reason, event.getCause()));
                }
            }
        });

        session.connect();
        return future;
    }

    /**
     * Asynchronously disconnects the bot from the server.
     * <p>
     * The returned future completes normally once the {@link DisconnectedEvent}
     * has been fired (i.e. the underlying session has fully closed).
     * If the bot is not connected the future completes immediately without
     * doing anything.
     *
     * @param reason human-readable disconnect reason sent to the server
     * @return a {@link CompletableFuture} that resolves when the session is closed
     */
    public @NotNull CompletableFuture<Void> disconnect(@NotNull final String reason) {
        final CompletableFuture<Void> future = new CompletableFuture<>();

        final String username = this.getUsername();

        if (!loggedIn || session == null) {
            log.warn("disconnect() called on bot {} that is not connected — ignoring.", username);
            future.complete(null);
            return future;
        }

        session.addListener(new SessionAdapter() {

            @Override
            public void disconnected(DisconnectedEvent event) {
                loggedIn = false;
                log.info("Bot {} disconnected: {}", username, PlainTextComponentSerializer.plainText().serialize(event.getReason()));
                future.complete(null);
            }
        });

        session.disconnect(reason);

        return future;
    }

    /**
     * Convenience overload that disconnects with a generic "Disconnecting" reason.
     *
     * @see #disconnect(String)
     */
    public @NotNull CompletableFuture<Void> disconnect() {
        return this.disconnect("Disconnecting");
    }

    public void sendChat(@NotNull final String message) {
        if (!loggedIn)
            throw new IllegalStateException("Bot is not connected.");
        assert session != null;
        if (message.isBlank())
            throw new IllegalArgumentException("Message cannot be blank.");

        session.send(new ServerboundChatPacket(
                message,
                Instant.now().toEpochMilli(),
                0L,
                null,
                0,
                new BitSet(),
                0
        ));
    }

    public void sendCommand(@NotNull final String command) {
        if (!loggedIn)
            throw new IllegalStateException("Bot is not connected.");
        assert session != null;
        if (command.isBlank())
            throw new IllegalArgumentException("Command cannot be blank.");

        final String normalized = command.startsWith("/") ? command.substring(1) : command;
        session.send(new ServerboundChatCommandPacket(normalized));
    }
}