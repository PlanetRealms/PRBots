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

@Slf4j
@Getter
@RequiredArgsConstructor
public class MinecraftBot {
    private final @NotNull BotConfig config;
    private @Nullable ClientSession session;
    private volatile boolean loggedIn;

    public void connect() {
        if (this.isConnected()) 
            throw new IllegalStateException("Bot is already connected.");

        loggedIn = false;

        final MinecraftProtocol protocol = new MinecraftProtocol(config.username());

        session = ClientNetworkSessionFactory.factory()
                .setRemoteSocketAddress(new InetSocketAddress(config.host(), config.port()))
                .setProtocol(protocol)
                .create();

        session.addListener(new SessionAdapter() {
            @Override
            public void connected(ConnectedEvent event) {
                log.info("Socket connected for bot {}", config.username());
            }

            @Override
            public void packetReceived(Session session, Packet packet) {
                if (packet instanceof ClientboundLoginPacket) {
                    loggedIn = true;
                    log.info("Bot {} fully joined the server", config.username());
                }
            }

            @Override
            public void disconnected(DisconnectedEvent event) {
                loggedIn = false;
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

    public void sendChat(@NotNull String message) {
        if (!this.isConnected()) 
            throw new IllegalStateException("Bot is not connected.");

        session.send(new ServerboundChatPacket(
                message,
                Instant.now().toEpochMilli(),
                0L,
                null,
                0,
                new BitSet()
        ));
    }

    public void sendCommand(@NotNull String command) {
        if (!this.isConnected()) 
            throw new IllegalStateException("Bot is not connected.");
        
        if (command.isBlank()) 
            throw new IllegalArgumentException("Command cannot be blank.");

        final String normalized = command.startsWith("/") ? command.substring(1) : command;
        session.send(new ServerboundChatCommandPacket(normalized));
    }

    public void waitUntilDisconnected() {
        while (this.isConnected()) {
            try {
                Thread.sleep(100L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}