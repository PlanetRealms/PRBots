package gg.mylittleplanet.bots;

import org.jetbrains.annotations.NotNull;

public record BotConfig(@NotNull String host, int port, @NotNull String username) {
}