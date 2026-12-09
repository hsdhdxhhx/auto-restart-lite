package io.github.hsdhdxhhx.autorestartlite;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AutoRestartCommand implements CommandExecutor, TabCompleter {

    private static final String ADMIN_PERMISSION = "autorestartlite.admin";
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final List<String> SUBCOMMANDS = List.of("status", "now", "delay", "cancel", "reload");

    private final AutoRestartLite plugin;
    private final RestartManager manager;

    public AutoRestartCommand(AutoRestartLite plugin, RestartManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        RestartConfig cfg = plugin.getRestartConfig();
        if (!sender.hasPermission(ADMIN_PERMISSION)) {
            sendPrefixed(sender, cfg, cfg.getNoPermissionMsg());
            return true;
        }

        if (args.length == 0) {
            handleStatus(sender, cfg);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "status" -> handleStatus(sender, cfg);
            case "now" -> handleNow(sender, cfg, args);
            case "delay" -> handleDelay(sender, cfg, args);
            case "cancel" -> handleCancel(sender, cfg);
            case "reload" -> handleReload(sender, cfg);
            default -> sendPrefixed(sender, cfg, cfg.getUsageMsg());
        }
        return true;
    }

    private void handleStatus(CommandSender sender, RestartConfig cfg) {
        if (manager.getNextRestartTime().isEmpty()) {
            sendPrefixed(sender, cfg, cfg.getStatusNoneMsg());
            return;
        }
        String formattedTime = RestartManager.formatDuration(manager.getRemainingSeconds());
        String datetime = manager.formatNextRestartDateTime();
        String msg = cfg.getStatusScheduledMsg()
                .replace("{datetime}", datetime)
                .replace("{time}", formattedTime);
        sendPrefixed(sender, cfg, msg);
    }

    private void handleNow(CommandSender sender, RestartConfig cfg, String[] args) {
        int seconds = 10;
        if (args.length >= 2) {
            Integer parsed = parsePositiveInt(args[1]);
            if (parsed == null) {
                sendPrefixed(sender, cfg, cfg.getInvalidNumberMsg());
                return;
            }
            seconds = parsed;
        }
        manager.triggerNow(seconds);
        String msg = cfg.getNowStartedMsg().replace("{time}", RestartManager.formatDuration(seconds));
        sendPrefixed(sender, cfg, msg);
    }

    private void handleDelay(CommandSender sender, RestartConfig cfg, String[] args) {
        if (args.length < 2) {
            sendPrefixed(sender, cfg, cfg.getUsageMsg());
            return;
        }
        Integer minutes = parsePositiveInt(args[1]);
        if (minutes == null) {
            sendPrefixed(sender, cfg, cfg.getInvalidNumberMsg());
            return;
        }
        if (!manager.delay(minutes)) {
            sendPrefixed(sender, cfg, cfg.getDelayNoneMsg());
            return;
        }
        String remaining = RestartManager.formatDuration(manager.getRemainingSeconds());
        String msg = cfg.getDelayedMsg()
                .replace("{minutes}", String.valueOf(minutes))
                .replace("{time}", remaining);
        sendPrefixed(sender, cfg, msg);
    }

    private void handleCancel(CommandSender sender, RestartConfig cfg) {
        if (!manager.cancel()) {
            sendPrefixed(sender, cfg, cfg.getCancelNoneMsg());
            return;
        }
        sendPrefixed(sender, cfg, cfg.getCancelledMsg());
    }

    private void handleReload(CommandSender sender, RestartConfig cfg) {
        plugin.reloadPluginConfig();
        RestartConfig updated = plugin.getRestartConfig();
        sendPrefixed(sender, updated, updated.getReloadedMsg());
    }

    private static Integer parsePositiveInt(String raw) {
        try {
            int val = Integer.parseInt(raw);
            return val > 0 ? val : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static void sendPrefixed(CommandSender sender, RestartConfig cfg, String rawMessage) {
        Component component = MINI_MESSAGE.deserialize(cfg.getPrefix() + rawMessage);
        sender.sendMessage(component);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(ADMIN_PERMISSION)) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> matches = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(prefix)) {
                    matches.add(sub);
                }
            }
            return matches;
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if ("now".equals(sub)) {
                return filterPrefix(List.of("10", "30", "60"), args[1]);
            }
            if ("delay".equals(sub)) {
                return filterPrefix(List.of("5", "10", "15", "30", "60"), args[1]);
            }
        }
        return List.of();
    }

    private static List<String> filterPrefix(List<String> options, String prefix) {
        List<String> result = new ArrayList<>();
        for (String opt : options) {
            if (opt.startsWith(prefix)) {
                result.add(opt);
            }
        }
        return result;
    }
}
