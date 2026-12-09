# AutoRestartLite

AutoRestartLite is a zero-dependency Paper plugin that schedules automatic server restarts at fixed times or intervals. It broadcasts configurable countdown warnings, runs pre-restart console commands, and triggers `Bukkit.restart()`.

## Features

- Schedule restarts at fixed 24-hour times with timezone support or at a fixed interval in minutes.
- Broadcast multi-stage countdown warnings via chat, Title/Subtitle, and ActionBar using MiniMessage formatting.
- Execute `save-all` or custom console commands before restarting.
- Manage active restarts in-game or from console with status, immediate countdown, delay, cancel, and reload commands.

## Commands and Permissions

| Command | Alias | Description | Permission |
| --- | --- | --- | --- |
| `/autorestart status` | `/ar status` | Show the next scheduled restart time and remaining duration. | `autorestartlite.admin` |
| `/autorestart now [seconds]` | `/ar now` | Start an immediate restart countdown (default 10 seconds). | `autorestartlite.admin` |
| `/autorestart delay <minutes>` | `/ar delay` | Delay the currently scheduled restart by the given minutes. | `autorestartlite.admin` |
| `/autorestart cancel` | `/ar cancel` | Cancel the currently scheduled restart. | `autorestartlite.admin` |
| `/autorestart reload` | `/ar reload` | Reload `config.yml` and reschedule the next restart. | `autorestartlite.admin` |

## Default Configuration

```yaml
# AutoRestartLite Configuration

# Scheduling mode:
# - SCHEDULE: Restart at fixed times of day listed under "schedule.times".
# - INTERVAL: Restart every N minutes configured under "interval.minutes".
mode: SCHEDULE

schedule:
  # Timezone ID (e.g., "UTC", "Asia/Taipei", "America/New_York", or "system" for server local time)
  timezone: "UTC"
  # 24-hour HH:mm format
  times:
    - "04:00"
    - "16:00"

interval:
  # Restart interval in minutes when mode is INTERVAL
  minutes: 360

countdown:
  # Countdown stages in seconds when warnings are broadcast
  warning-stages: [300, 180, 60, 30, 10, 5, 4, 3, 2, 1]

  chat:
    enabled: true
    message: "<gold>[AutoRestart]</gold> <white>Server restarting in <yellow>{time}</yellow>.</white>"

  title:
    enabled: true
    title: "<red>Server Restart</red>"
    subtitle: "<white>Restarting in <yellow>{time}</yellow></white>"
    fade-in-ms: 250
    stay-ms: 1500
    fade-out-ms: 250

  action-bar:
    enabled: true
    message: "<gold>Restarting in <yellow>{time}</yellow></gold>"

pre-restart:
  # Seconds before restart to execute pre-restart commands (0 runs immediately before Bukkit.restart())
  delay-seconds: 3
  # Console commands executed before restarting (without leading slash)
  commands:
    - "save-all"
```

Requirements: Paper or Purpur 26.1+ (26.1 - 26.4), Java 25+

## Support
If this plugin is useful to your server, you can donate via Bitcoin:
`bc1qs80pt6h38dfefuq058tmclzxmm9fmlzqqzmyqy`
