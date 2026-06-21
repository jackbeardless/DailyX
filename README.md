# DailyParkour

A Spigot plugin that gives players a fresh **Parkour** and **Dropper** challenge every day. Courses rotate on a configurable schedule, completions are stored in SQLite, and a leaderboard tracks the fastest times.

---

## Requirements

| Requirement | Version |
|---|---|
| Spigot / Paper | 1.21.11 |
| Java | 21+ |
| PlaceholderAPI | any (optional — for PAPI placeholders) |
| FancyHolograms | 2.x (optional — for hologram leaderboards) |

---

## Installation

1. Drop `DailyParkour.jar` into your `plugins/` folder.
2. Start the server once to generate `config.yml` and `courses.yml`.
3. Build your parkour/dropper maps and register them using the admin commands below.
4. Restart or run `/daily reload`.

---

## Commands

### Player commands

| Command | Description |
|---|---|
| `/daily` | Opens the daily challenges GUI |
| `/daily leave` | Exit your current run and return to hub |
| `/daily top parkour` | Show today's parkour leaderboard in chat |
| `/daily top dropper` | Show today's dropper leaderboard in chat |
| `/dailyparkour join` | Join today's assigned parkour course |
| `/dailydropper join` | Join today's assigned dropper course |

### Admin commands

| Command | Description |
|---|---|
| `/dailyadmin create <parkour\|dropper> <id>` | Start creating a new course |
| `/dailyadmin edit <id>` | Load an existing course for editing |
| `/dailyadmin setstart` | Set the spawn point at your location |
| `/dailyadmin setfinish` | Set the finish pressure plate at your location |
| `/dailyadmin addcheckpoint` | Add a checkpoint at your location (parkour only) |
| `/dailyadmin clearchk` | Remove all checkpoints from the current course |
| `/dailyadmin setfaily <y>` | Set the Y level below which the player fails (parkour) |
| `/dailyadmin setfinishy <y>` | Set the Y level at which water contact = win (dropper) |
| `/dailyadmin setattempts <n>` | Override the default attempt count for this dropper |
| `/dailyadmin save` | Save the course to `courses.yml` |
| `/dailyadmin cancel` | Discard unsaved changes |
| `/dailyadmin setholopos <parkour\|dropper>` | Move the hologram leaderboard to your location |
| `/dailyadmin reload` | Reload `config.yml` and `courses.yml` |
| `/dailyadmin clear <player\|me> [parkour\|dropper]` | Clear a player's completion for today |

---

## Permissions

| Permission | Default | Description |
|---|---|---|
| `dailyparkour.use` | `true` | Play daily challenges |
| `dailyparkour.admin` | `op` | Access all admin commands |

---

## Courses (`courses.yml`)

Each entry defines one playable course. The plugin assigns one parkour and one dropper per player per day.

```yaml
courses:

  my_parkour:
    type: PARKOUR
    world: world
    start: "0.5,80,0.5,0,0"      # x,y,z[,yaw,pitch]
    checkpoints:
      - "10,80,0"
      - "20,80,0"
    finish: "30,80,0"
    failY: 60                      # fall below this Y = fail (overrides config default)
    seasons: ["halloween"]         # optional — only active during this season

  my_dropper:
    type: DROPPER
    world: world
    start: "100.5,120,100.5,0,0"
    finish: "100,60,100"           # pressure plate (optional if finishY is set)
    finishY: 60                    # touching water at or below this Y = win
    attempts: 5                    # overrides dropper.defaultAttempts in config
```

Use `/dailyadmin create` and the set-* commands to build courses in-game, then `/dailyadmin save` — the YAML is written automatically.

---

## Configuration (`config.yml`)

### Reset schedule

```yaml
reset:
  timezone: "Europe/London"   # any valid Java timezone
  time: "04:00"               # 24-hour reset time
```

### Hub location

Where players are sent after finishing, leaving, or running out of attempts.

```yaml
hub:
  enabled: true
  world: "world"
  x: 0.5
  y: 80
  z: 0.5
```

### Rewards

Console commands run when a player completes a daily. `%player%` is replaced with the player's name.

```yaml
rewards:
  parkour:
    - "eco give %player% 500"
  dropper:
    - "eco give %player% 700"
```

### Seasons

Activate a season to filter which courses are available.

```yaml
seasons:
  active: "all"           # "all" or a season name e.g. "halloween"
  allowUnseasoned: true   # if true, courses without a seasons tag always appear
```

### In-run restrictions

```yaml
restrictions:
  enabled: true
  blockBreak: true
  blockPlace: true
  interact: false
  dropItems: true
  pickupItems: true
  damageEntities: true
  takeDamageFromPlayers: true
  commandBlock:
    enabled: true
    allowed:
      - "/daily"
      - "/daily leave"
      - "/msg"
```

---

## Messages (`config.yml`)

Every line of chat text the plugin sends is in `config.yml` under `messages:`. All entries support `&` color codes and `{placeholder}` substitution.

```yaml
messages:
  prefix: "&8[&b&l★ Daily&8]&r "
  completed: "&a✔ &7Completed in &f{time}&7! Great run!"
  dropper-started: "&a✔ &7Dropper started! &8Course: &f{course} &8| &7Attempts: &e{max}"
  # ... (see config.yml for the full list)
```

Changes take effect immediately with `/daily reload` — no restart needed.

---

## Title screens (`config.yml`)

On-screen titles shown at key moments are fully configurable with text, color, and timing.

```yaml
titles:
  completed:
    title:    "&a&l✔ COMPLETED!"
    subtitle: "&7Time: &f{time}"
    fade-in:  10    # ticks (20 = 1 second)
    stay:     70
    fade-out: 20

  dropper-missed:
    title:    "&c&lMISSED!"
    subtitle: "&7Attempts left: &e{left} &8/ &e{max}"
    fade-in:  5
    stay:     40
    fade-out: 10
```

Set `title` or `subtitle` to `""` to hide it. All seven events are configurable — see `config.yml` for the full list.

---

## Hologram leaderboards (FancyHolograms)

The file `daily_leaderboards.yml` contains two ready-to-use hologram definitions (`DAILY-Parkour` and `DAILY-Dropper`). Copy the contents into your `plugins/FancyHolograms/holograms.yml` (or wherever your version loads holograms from).

Position holograms in-game with:
```
/dailyadmin setholopos parkour
/dailyadmin setholopos dropper
```

The plugin updates the holograms every 10 seconds (configurable via `holograms.updateSeconds`).

---

## PlaceholderAPI

Register the expansion by having PlaceholderAPI installed — it registers automatically on startup.

| Placeholder | Returns |
|---|---|
| `%dailyparkour_reset_time%` | Time until next daily reset (`2h 34m`) |
| `%dailyparkour_my_time_PARKOUR%` | Viewer's best time today, or `---` |
| `%dailyparkour_my_time_DROPPER%` | Viewer's best dropper time today |
| `%dailyparkour_my_position_PARKOUR%` | Viewer's rank today, or `---` |
| `%dailyparkour_my_position_DROPPER%` | Viewer's dropper rank today |
| `%dailyparkour_top_name_PARKOUR_1%` | Name of the #1 parkour player today |
| `%dailyparkour_top_time_PARKOUR_1%` | Their time |
| `%dailyparkour_top_name_DROPPER_1%` | Name of the #1 dropper player today |
| `%dailyparkour_top_time_DROPPER_1%` | Their time |
| `%dailyparkour_top_fails_DROPPER_1%` | Their fail count |
| `%dailyparkour_completed_PARKOUR%` | `Completed` / `Not Completed` |
| `%dailyparkour_completed_DROPPER%` | `Completed` / `Not Completed` |

Replace `_1` with `_2` through `_10` for other leaderboard positions. Placeholder data is cached for 30 seconds.

---

## Building from source

Requires Maven and Java 21.

```bash
mvn clean package
```

The shaded jar is output to `target/DailyParkour-1.0.jar`.
