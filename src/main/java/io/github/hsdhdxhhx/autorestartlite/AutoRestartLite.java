package io.github.hsdhdxhhx.autorestartlite;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class AutoRestartLite extends JavaPlugin {

    private RestartConfig restartConfig;
    private RestartManager restartManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.restartConfig = RestartConfig.fromConfig(getConfig(), getLogger());
        this.restartManager = new RestartManager(this, restartConfig);

        PluginCommand command = getCommand("autorestart");
        if (command != null) {
            AutoRestartCommand executor = new AutoRestartCommand(this, restartManager);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        this.restartManager.start();
        getLogger().info("AutoRestartLite enabled.");
    }

    @Override
    public void onDisable() {
        if (this.restartManager != null) {
            this.restartManager.stop();
        }
    }

    public void reloadPluginConfig() {
        reloadConfig();
        this.restartConfig = RestartConfig.fromConfig(getConfig(), getLogger());
        this.restartManager.reload(this.restartConfig);
    }

    public RestartConfig getRestartConfig() {
        return restartConfig;
    }
}
