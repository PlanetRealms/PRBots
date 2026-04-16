package gg.mylittleplanet.bots;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class Main {
    public static void main(String[] args) throws Exception {
        final MinecraftBot bot = new MinecraftBot("MLP_BOT1");

        bot.connect("10.102.232.20", 25565)
                .thenRun(() -> bot.sendChat("Hello!"))
                .exceptionally(ex -> {
                    log.error("Failed to connect", ex);
                    return null;
                });

        Runtime.getRuntime().addShutdownHook(new Thread(() ->
                bot.disconnect("Goodbye").thenRun(() -> log.info("Fully disconnected"))
        ));
        
        Thread.sleep(1000);
    }
}