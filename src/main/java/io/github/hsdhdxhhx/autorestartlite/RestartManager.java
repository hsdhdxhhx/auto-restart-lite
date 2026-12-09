package io.github.hsdhdxhhx.autorestartlite;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public final class RestartManager {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final DateTimeFormatter DATETIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");

    private final AutoRestartLite plugin;
    private RestartConfig config;
    private BukkitTask task;

    private Instant nextRestartTime;
    private final Set<Integer> announcedStages = new HashSet<>();
    private boolean preCommandsExecuted;

    public RestartManager(AutoRestartLite plugin, RestartConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void start() {
        stop();
        scheduleNext();
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
    }

    public void reload(RestartConfig newConfig) {
        this.config = newConfig;
        scheduleNext();
    }

    public void scheduleNext() {
        this.announcedStages.clear();
        this.preCommandsExecuted = false;

        if (config.getMode() == RestartConfig.Mode.INTERVAL) {
            this.nextRestartTime = Instant.now().plus(Duration.ofMinutes(config.getIntervalMinutes()));
            return;
        }

        ZonedDateTime now = ZonedDateTime.now(config.getTimezone());
        LocalDate today = now.toLocalDate();
        ZonedDateTime candidate = null;

        for (LocalTime time : config.getScheduleTimes()) {
            ZonedDateTime todayCandidate = today.atTime(time).atZone(config.getTimezone());
            if (todayCandidate.isAfter(now.plusSeconds(1))) {
                candidate = todayCandidate;
                break;
            }
        }

        if (candidate == null) {
            LocalTime earliest = config.getScheduleTimes().getFirst();
            candidate = today.plusDays(1).atTime(earliest).atZone(config.getTimezone());
        }

        this.nextRestartTime = candidate.toInstant();
    }

    public void triggerNow(int seconds) {
        int clamped = Math.max(1, seconds);
        this.nextRestartTime = Instant.now().plusSeconds(clamped);
        this.preCommandsExecuted = false;
        this.announcedStages.clear();

        for (int stage : config.getWarningStages()) {
            if (stage > clamped) {
                this.announcedStages.add(stage);
            }
        }
    }

    public boolean delay(long minutes) {
        if (this.nextRestartTime == null || minutes <= 0) {
            return false;
        }
        this.nextRestartTime = this.nextRestartTime.plus(Duration.ofMinutes(minutes));
        this.preCommandsExecuted = false;
        long remaining = getRemainingSeconds();
        this.announcedStages.removeIf(stage -> stage < remaining);
        return true;
    }

    public boolean cancel() {
        if (this.nextRestartTime == null) {
            return false;
        }
        this.nextRestartTime = null;
        this.announcedStages.clear();
        this.preCommandsExecuted = false;
        return true;
    }

    public Optional<Instant> getNextRestartTime() {
        return Optional.ofNullable(this.nextRestartTime);
    }

    public long getRemainingSeconds() {
        if (this.nextRestartTime == null) {
            return -1L;
        }
        long millis = Duration.between(Instant.now(), this.nextRestartTime).toMillis();
        if (millis <= 0L) {
            return 0L;
        }
        return (millis + 999L) / 1000L;
    }

    public String formatNextRestartDateTime() {
        if (this.nextRestartTime == null) {
            return "";
        }
        return ZonedDateTime.ofInstant(this.nextRestartTime, config.getTimezone()).format(DATETIME_FORMAT);
    }

    public static String formatDuration(long totalSeconds) {
        if (totalSeconds <= 0) {
            return "0s";
        }
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder sb = new StringBuilder();
        if (hours > 0) {
            sb.append(hours).append("h ");
        }
        if (minutes > 0 || hours > 0) {
            sb.append(minutes).append("m ");
        }
        sb.append(seconds).append("s");
        return sb.toString().trim();
    }

    private void tick() {
        if (this.nextRestartTime == null) {
            return;
        }

        long remaining = getRemainingSeconds();

        if (!this.preCommandsExecuted && config.getPreRestartDelaySeconds() > 0 && remaining <= config.getPreRestartDelaySeconds()) {
            executePreRestartCommands();
        }

        if (remaining <= 0) {
            if (!this.preCommandsExecuted) {
                executePreRestartCommands();
            }
            this.nextRestartTime = null;
            stop();
            plugin.getLogger().info("Triggering server restart.");
            Bukkit.restart();
            return;
        }

        for (int stage : config.getWarningStages()) {
            if (remaining <= stage && !this.announcedStages.contains(stage)) {
                this.announcedStages.add(stage);
                broadcastCountdown(stage);
                break;
            }
        }
    }

    private void executePreRestartCommands() {
        this.preCommandsExecuted = true;
        for (String command : config.getPreRestartCommands()) {
            plugin.getLogger().info("Executing pre-restart command: " + command);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        }
    }

    private void broadcastCountdown(int seconds) {
        String formattedTime = formatDuration(seconds);

        if (config.isChatEnabled()) {
            Component chat = MINI_MESSAGE.deserialize(config.getChatMessage().replace("{time}", formattedTime));
            Bukkit.broadcast(chat);
        }

        if (config.isTitleEnabled()) {
            Component titleComp = MINI_MESSAGE.deserialize(config.getTitleText().replace("{time}", formattedTime));
            Component subtitleComp = MINI_MESSAGE.deserialize(config.getSubtitleText().replace("{time}", formattedTime));
            Title.Times times = Title.Times.times(
                    Duration.ofMillis(config.getTitleFadeInMs()),
                    Duration.ofMillis(config.getTitleStayMs()),
                    Duration.ofMillis(config.getTitleFadeOutMs())
            );
            Title title = Title.title(titleComp, subtitleComp, times);
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.showTitle(title);
            }
        }

        if (config.isActionBarEnabled()) {
            Component actionBar = MINI_MESSAGE.deserialize(config.getActionBarMessage().replace("{time}", formattedTime));
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.sendActionBar(actionBar);
            }
        }
    }
}
