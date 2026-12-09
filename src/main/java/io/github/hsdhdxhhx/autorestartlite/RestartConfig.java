package io.github.hsdhdxhhx.autorestartlite;

import org.bukkit.configuration.file.FileConfiguration;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

public final class RestartConfig {

    public enum Mode {
        SCHEDULE,
        INTERVAL
    }

    private static final DateTimeFormatter TIME_PARSER = DateTimeFormatter.ofPattern("H:mm");

    private final Mode mode;
    private final ZoneId timezone;
    private final List<LocalTime> scheduleTimes;
    private final long intervalMinutes;
    private final List<Integer> warningStages;

    private final boolean chatEnabled;
    private final String chatMessage;

    private final boolean titleEnabled;
    private final String titleText;
    private final String subtitleText;
    private final long titleFadeInMs;
    private final long titleStayMs;
    private final long titleFadeOutMs;

    private final boolean actionBarEnabled;
    private final String actionBarMessage;

    private final int preRestartDelaySeconds;
    private final List<String> preRestartCommands;

    private final String prefix;
    private final String noPermissionMsg;
    private final String statusScheduledMsg;
    private final String statusNoneMsg;
    private final String nowStartedMsg;
    private final String delayedMsg;
    private final String delayNoneMsg;
    private final String cancelledMsg;
    private final String cancelNoneMsg;
    private final String reloadedMsg;
    private final String invalidNumberMsg;
    private final String usageMsg;

    private RestartConfig(
            Mode mode,
            ZoneId timezone,
            List<LocalTime> scheduleTimes,
            long intervalMinutes,
            List<Integer> warningStages,
            boolean chatEnabled,
            String chatMessage,
            boolean titleEnabled,
            String titleText,
            String subtitleText,
            long titleFadeInMs,
            long titleStayMs,
            long titleFadeOutMs,
            boolean actionBarEnabled,
            String actionBarMessage,
            int preRestartDelaySeconds,
            List<String> preRestartCommands,
            String prefix,
            String noPermissionMsg,
            String statusScheduledMsg,
            String statusNoneMsg,
            String nowStartedMsg,
            String delayedMsg,
            String delayNoneMsg,
            String cancelledMsg,
            String cancelNoneMsg,
            String reloadedMsg,
            String invalidNumberMsg,
            String usageMsg
    ) {
        this.mode = mode;
        this.timezone = timezone;
        this.scheduleTimes = scheduleTimes;
        this.intervalMinutes = intervalMinutes;
        this.warningStages = warningStages;
        this.chatEnabled = chatEnabled;
        this.chatMessage = chatMessage;
        this.titleEnabled = titleEnabled;
        this.titleText = titleText;
        this.subtitleText = subtitleText;
        this.titleFadeInMs = titleFadeInMs;
        this.titleStayMs = titleStayMs;
        this.titleFadeOutMs = titleFadeOutMs;
        this.actionBarEnabled = actionBarEnabled;
        this.actionBarMessage = actionBarMessage;
        this.preRestartDelaySeconds = preRestartDelaySeconds;
        this.preRestartCommands = preRestartCommands;
        this.prefix = prefix;
        this.noPermissionMsg = noPermissionMsg;
        this.statusScheduledMsg = statusScheduledMsg;
        this.statusNoneMsg = statusNoneMsg;
        this.nowStartedMsg = nowStartedMsg;
        this.delayedMsg = delayedMsg;
        this.delayNoneMsg = delayNoneMsg;
        this.cancelledMsg = cancelledMsg;
        this.cancelNoneMsg = cancelNoneMsg;
        this.reloadedMsg = reloadedMsg;
        this.invalidNumberMsg = invalidNumberMsg;
        this.usageMsg = usageMsg;
    }

    public static RestartConfig fromConfig(FileConfiguration config, Logger logger) {
        String rawMode = config.getString("mode", "SCHEDULE").trim().toUpperCase(Locale.ROOT);
        Mode mode;
        if ("INTERVAL".equals(rawMode)) {
            mode = Mode.INTERVAL;
        } else {
            if (!"SCHEDULE".equals(rawMode)) {
                logger.warning("Invalid mode '" + rawMode + "' in config.yml, defaulting to SCHEDULE.");
            }
            mode = Mode.SCHEDULE;
        }

        String rawZone = config.getString("schedule.timezone", "UTC").trim();
        ZoneId timezone;
        if ("system".equalsIgnoreCase(rawZone)) {
            timezone = ZoneId.systemDefault();
        } else {
            try {
                timezone = ZoneId.of(rawZone);
            } catch (Exception ex) {
                logger.warning("Invalid timezone '" + rawZone + "' in config.yml, defaulting to UTC.");
                timezone = ZoneId.of("UTC");
            }
        }

        List<LocalTime> times = new ArrayList<>();
        for (String rawTime : config.getStringList("schedule.times")) {
            if (rawTime == null || rawTime.isBlank()) {
                continue;
            }
            try {
                times.add(LocalTime.parse(rawTime.trim(), TIME_PARSER));
            } catch (DateTimeParseException ex) {
                logger.warning("Invalid schedule time '" + rawTime + "' in config.yml. Expected HH:mm.");
            }
        }
        if (mode == Mode.SCHEDULE && times.isEmpty()) {
            logger.warning("No valid schedule.times configured; defaulting to 04:00.");
            times.add(LocalTime.of(4, 0));
        }
        times.sort(Comparator.naturalOrder());

        long intervalMinutes = Math.max(1L, config.getLong("interval.minutes", 360L));

        List<Integer> stages = new ArrayList<>();
        for (int s : config.getIntegerList("countdown.warning-stages")) {
            if (s > 0 && !stages.contains(s)) {
                stages.add(s);
            }
        }
        stages.sort(Comparator.reverseOrder());

        boolean chatEnabled = config.getBoolean("countdown.chat.enabled", true);
        String chatMessage = config.getString("countdown.chat.message",
                "<gold>[AutoRestart]</gold> <white>Server restarting in <yellow>{time}</yellow>.</white>");

        boolean titleEnabled = config.getBoolean("countdown.title.enabled", true);
        String titleText = config.getString("countdown.title.title", "<red>Server Restart</red>");
        String subtitleText = config.getString("countdown.title.subtitle", "<white>Restarting in <yellow>{time}</yellow></white>");
        long fadeIn = Math.max(0L, config.getLong("countdown.title.fade-in-ms", 250L));
        long stay = Math.max(0L, config.getLong("countdown.title.stay-ms", 1500L));
        long fadeOut = Math.max(0L, config.getLong("countdown.title.fade-out-ms", 250L));

        boolean actionBarEnabled = config.getBoolean("countdown.action-bar.enabled", true);
        String actionBarMessage = config.getString("countdown.action-bar.message",
                "<gold>Restarting in <yellow>{time}</yellow></gold>");

        int preRestartDelay = Math.max(0, config.getInt("pre-restart.delay-seconds", 3));
        List<String> preRestartCommands = new ArrayList<>();
        for (String cmd : config.getStringList("pre-restart.commands")) {
            if (cmd != null && !cmd.isBlank()) {
                preRestartCommands.add(cmd.trim());
            }
        }

        String prefix = config.getString("messages.prefix", "<gold>[AutoRestart]</gold> ");
        String noPermission = config.getString("messages.no-permission", "<red>You do not have permission to use this command.</red>");
        String statusScheduled = config.getString("messages.status-scheduled", "<white>Next restart at <yellow>{datetime}</yellow> (<aqua>{time}</aqua> remaining).</white>");
        String statusNone = config.getString("messages.status-none", "<gray>No restart is currently scheduled.</gray>");
        String nowStarted = config.getString("messages.now-started", "<white>Manual restart countdown started: <yellow>{time}</yellow>.</white>");
        String delayed = config.getString("messages.delayed", "<white>Restart delayed by <yellow>{minutes}</yellow> minute(s). New time: <aqua>{time}</aqua>.</white>");
        String delayNone = config.getString("messages.delay-none", "<red>No active restart is scheduled to delay.</red>");
        String cancelled = config.getString("messages.cancelled", "<white>Scheduled restart has been cancelled. Run <yellow>/autorestart reload</yellow> to re-enable.</white>");
        String cancelNone = config.getString("messages.cancel-none", "<gray>No active restart is scheduled to cancel.</gray>");
        String reloaded = config.getString("messages.reloaded", "<green>Configuration reloaded. Next restart updated.</green>");
        String invalidNumber = config.getString("messages.invalid-number", "<red>Please provide a valid positive integer.</red>");
        String usage = config.getString("messages.usage", "<gray>Usage: /autorestart <status|now|delay|cancel|reload></gray>");

        return new RestartConfig(
                mode,
                timezone,
                Collections.unmodifiableList(times),
                intervalMinutes,
                Collections.unmodifiableList(stages),
                chatEnabled,
                chatMessage,
                titleEnabled,
                titleText,
                subtitleText,
                fadeIn,
                stay,
                fadeOut,
                actionBarEnabled,
                actionBarMessage,
                preRestartDelay,
                Collections.unmodifiableList(preRestartCommands),
                prefix,
                noPermission,
                statusScheduled,
                statusNone,
                nowStarted,
                delayed,
                delayNone,
                cancelled,
                cancelNone,
                reloaded,
                invalidNumber,
                usage
        );
    }

    public Mode getMode() {
        return mode;
    }

    public ZoneId getTimezone() {
        return timezone;
    }

    public List<LocalTime> getScheduleTimes() {
        return scheduleTimes;
    }

    public long getIntervalMinutes() {
        return intervalMinutes;
    }

    public List<Integer> getWarningStages() {
        return warningStages;
    }

    public boolean isChatEnabled() {
        return chatEnabled;
    }

    public String getChatMessage() {
        return chatMessage;
    }

    public boolean isTitleEnabled() {
        return titleEnabled;
    }

    public String getTitleText() {
        return titleText;
    }

    public String getSubtitleText() {
        return subtitleText;
    }

    public long getTitleFadeInMs() {
        return titleFadeInMs;
    }

    public long getTitleStayMs() {
        return titleStayMs;
    }

    public long getTitleFadeOutMs() {
        return titleFadeOutMs;
    }

    public boolean isActionBarEnabled() {
        return actionBarEnabled;
    }

    public String getActionBarMessage() {
        return actionBarMessage;
    }

    public int getPreRestartDelaySeconds() {
        return preRestartDelaySeconds;
    }

    public List<String> getPreRestartCommands() {
        return preRestartCommands;
    }

    public String getPrefix() {
        return prefix;
    }

    public String getNoPermissionMsg() {
        return noPermissionMsg;
    }

    public String getStatusScheduledMsg() {
        return statusScheduledMsg;
    }

    public String getStatusNoneMsg() {
        return statusNoneMsg;
    }

    public String getNowStartedMsg() {
        return nowStartedMsg;
    }

    public String getDelayedMsg() {
        return delayedMsg;
    }

    public String getDelayNoneMsg() {
        return delayNoneMsg;
    }

    public String getCancelledMsg() {
        return cancelledMsg;
    }

    public String getCancelNoneMsg() {
        return cancelNoneMsg;
    }

    public String getReloadedMsg() {
        return reloadedMsg;
    }

    public String getInvalidNumberMsg() {
        return invalidNumberMsg;
    }

    public String getUsageMsg() {
        return usageMsg;
    }
}
