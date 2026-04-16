package gg.mylittleplanet.bots;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@Slf4j
@RequiredArgsConstructor
public class MinecraftBot {
    @Getter
    private final @NotNull BotConfig config;
    @Getter
    private @Nullable ClientSession session;
    @Getter
    private volatile boolean loggedIn;

    private volatile CountDownLatch connectedLatch = new CountDownLatch(1);
    private volatile CountDownLatch loginLatch = new CountDownLatch(1);
    private volatile CountDownLatch disconnectLatch = new CountDownLatch(1);

    public void connect() {
        if (this.isConnected())
            throw new IllegalStateException("Bot is already connected.");

        loggedIn = false;
        connectedLatch = new CountDownLatch(1);
        loginLatch = new CountDownLatch(1);
        disconnectLatch = new CountDownLatch(1);

        final MinecraftProtocol protocol = new MinecraftProtocol(config.username());

        session = ClientNetworkSessionFactory.factory()
                .setRemoteSocketAddress(new InetSocketAddress(config.host(), config.port()))
                .setProtocol(protocol)
                .create();

        session.addListener(new SessionAdapter() {
            @Override
            public void connected(ConnectedEvent event) {
                log.info("Socket connected for bot {}", config.username());
                connectedLatch.countDown();
            }

            @Override
            public void packetReceived(Session session, Packet packet) {
                if (packet instanceof ClientboundLoginPacket && !loggedIn) {
                    loggedIn = true;
                    loginLatch.countDown();
                    log.info("Bot {} fully joined the server", config.username());
                }
            }

            @Override
            public void disconnected(DisconnectedEvent event) {
                loggedIn = false;
                disconnectLatch.countDown();

                log.info("Bot {} disconnected: {}", config.username(), event.getReason());

                if (event.getCause() != null)
                    log.error("Disconnect cause", event.getCause());
            }
        });

        session.connect();
    }

    public void disconnect() {
        if (session != null)
            session.disconnect("Manual disconnect");
    }

    public boolean isConnected() {
        return session != null && session.isConnected();
    }

    public boolean isReady() {
        return this.isConnected() && this.isLoggedIn();
    }

    public void awaitConnected() throws InterruptedException {
        connectedLatch.await();
    }

    public boolean awaitConnected(final long timeout, @NotNull final TimeUnit unit) throws InterruptedException {
        return connectedLatch.await(timeout, unit);
    }

    public void awaitLoggedIn() throws InterruptedException {
        loginLatch.await();
    }

    public boolean awaitLoggedIn(final long timeout, @NotNull final TimeUnit unit) throws InterruptedException {
        return loginLatch.await(timeout, unit);
    }

    public void awaitReady() throws InterruptedException {
        this.awaitConnected();
        this.awaitLoggedIn();
    }

    public boolean awaitReady(final long timeout, @NotNull final TimeUnit unit) throws InterruptedException {
        final long timeoutNanos = unit.toNanos(timeout);
        final long start = System.nanoTime();

        if (!connectedLatch.await(timeout, unit))
            return false;

        final long elapsed = System.nanoTime() - start;
        final long remaining = timeoutNanos - elapsed;

        if (remaining <= 0)
            return false;

        return loginLatch.await(remaining, TimeUnit.NANOSECONDS);
    }

    public void sendChat(@NotNull final String message) {
        if (!this.isReady())
            throw new IllegalStateException("Bot is not ready.");

        assert session != null;

        if (message.isBlank())
            throw new IllegalArgumentException("Message cannot be blank.");

        session.send(new ServerboundChatPacket(
                message,
                Instant.now().toEpochMilli(),
                0L,
                null,
                0,
                new BitSet()
        ));
    }

    public void sendCommand(@NotNull final String command) {
        if (!this.isReady())
            throw new IllegalStateException("Bot is not ready.");

        assert session != null;

        if (command.isBlank())
            throw new IllegalArgumentException("Command cannot be blank.");

        final String normalized = command.startsWith("/") ? command.substring(1) : command;
        session.send(new ServerboundChatCommandPacket(normalized));
    }

    public void waitUntilDisconnected() throws InterruptedException {
        disconnectLatch.await();
    }

    public boolean waitUntilDisconnected(long timeout, @NotNull TimeUnit unit) throws InterruptedException {
        return disconnectLatch.await(timeout, unit);
    }
}