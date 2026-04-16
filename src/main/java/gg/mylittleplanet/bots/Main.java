package gg.mylittleplanet.bots;

public class Main {
    public static void main(String[] args) throws Exception {
        final MinecraftBot bot = new MinecraftBot(
                new BotConfig(
                        "10.102.232.20",
                        25565,
                        "BOT1"
                )
        );

        bot.connect();

        while (!bot.isConnected() || !bot.isLoggedIn()) 
            Thread.sleep(100L);

        if (bot.isLoggedIn()) 
            bot.sendCommand("tp Tomousek");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (bot.isConnected()) 
                bot.disconnect();
        }));

        bot.waitUntilDisconnected();
    }
}