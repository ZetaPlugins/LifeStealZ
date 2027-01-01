<p align="center">
  <img width="900" alt="LifeStealZ, a lifesteal SMP plugin for Minecraft" src="https://raw.githubusercontent.com/KartoffelChipss/LifeStealZ/main/.github/assets/banner.png" />
</p>

<h3 align="center">Kill players and steal their hearts</h3>

<p align="center">
  <a href="https://modrinth.com/plugin/lifestealz"><img alt="Download on Modrinth" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/modrinth_vector.svg" /></a>
  <a href="https://docs.zetaplugins.com/lifestealz"><img alt="Read the docs" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/documentation/gitbook_vector.svg" /></a>
  <a href="https://strassburger.org/discord"><img alt="Join the Discord" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/social/discord-plural_vector.svg" /></a>
</p>

**LifeStealZ** is a **lifesteal SMP plugin** for Minecraft servers running **Paper** or **Purpur**. Every kill takes a heart from your victim and adds it to your health bar. Lose your last heart and you're eliminated, until a friend brings you back.

Drop it in your plugins folder and your lifesteal server is ready to play. If you want, you can then customize the plugin to whatever you want.

## How it works

1. **Steal:** kill a player to take one of their hearts, up to 20 by default.
2. **Trade:** turn your hearts into items with `/withdrawheart`, then gift them, sell them or hide them in your base.
3. **Craft:** make new hearts from rare materials.
4. **Survive:** at zero hearts, you're out.
5. **Revive:** craft a **Revive Beacon**, place it and protect it while it brings your teammate back. If someone breaks it, the revive fails!

## Features

- **Heart items** you can withdraw, craft, drop and trade
- **Revive Beacons** with lasers, particles and an optional boss bar
- **Your choice of elimination:** ban players, make them spectators or let them respawn. Bans and spectating can end on their own after a time you set
- **Grace periods** for new players, or for the whole server at the start of a season
- **Alt account detection** to spot heart farming
- **Heart gain cooldowns** to slow down kill streaks
- **In-game recipe viewer**, so nobody has to ask how to craft a heart
- **Discord webhooks** that announce eliminations and revives
- **Admin commands** to manage hearts, items, revives and player data
- **SQLite, MySQL and MariaDB** storage
- Works with **PlaceholderAPI**, **WorldGuard** and **PvPManager**

## Custom textures

<p align="center">
  <img width="900" alt="LifeStealZ resource pack textures: custom hearts, a revive crystal, ankh and feather, and five Revive Beacon designs" src="https://raw.githubusercontent.com/KartoffelChipss/LifeStealZ/main/.github/assets/textures.png" />
</p>

LifeStealZ has its own **resource pack** with 10 hearts, 5 Revive Beacons and 3 revive item textures to choose from. Turn it on in the config and players are asked to load it when they join. No extra plugins or mods needed.

Got your own pack? Use your own item models instead.

## Make it yours

- **Create your own items:** a heart worth 5 hearts? A heart that only works when you're almost out? Go for it.
- **Design your own recipes:** add as many as you like, and even use custom items as ingredients.
- **Set your own rules:** choose starting hearts, maximum hearts, hearts per kill, revive limits and what happens on natural deaths.
- **Rewrite every message:** with HEX colors, gradients and [MiniMessage](https://docs.advntr.dev/minimessage/format.html) formatting.
- **Run your own commands** when someone is eliminated, gets revived or uses a heart.

Everything is explained in the [documentation](https://docs.zetaplugins.com/lifestealz/).

## Speaks your language

LifeStealZ comes with **15 languages**:

English, German, Spanish, French, Italian, Portuguese (Brazil), Dutch, Polish, Czech, Hungarian, Russian, Turkish, Vietnamese, Japanese and Chinese (Simplified)

Yours is missing, or something sounds off? [Help translate LifeStealZ](https://twoglot.com/@KartoffelChipss/lifestealz/) or add your own language file.

## Get started

1. Download LifeStealZ from [Modrinth](https://modrinth.com/plugin/lifestealz) or [Hangar](https://hangar.papermc.io/KartoffelChipss/LifestealZ).
2. Put the file in your server's `plugins` folder.
3. Restart the server and start stealing hearts.

You need **Paper** or **Purpur** (or any other fork of Paper) for Minecraft **1.21.4 or newer**.

### Why not Spigot?

LifeStealZ is built on Paper's API, which is more modern than Spigot's. It gives us better text formatting, items, events and resource pack handling, so we can spend our time on features instead of workarounds for older server software.

Still on Spigot? We recommend **switching to [Paper](https://papermc.io/downloads/paper)**. It's faster, actively developed and runs almost all Spigot plugins, so you can usually keep your setup as it is:

1. Back up your server.
2. Replace your Spigot jar with the Paper jar for the same Minecraft version.
3. Start the server. Your worlds, plugins and configs stay in place.

<details>
<summary><b>Commands and permissions</b></summary>

**Players** (allowed by default)

| Command | What it does | Permission |
| --- | --- | --- |
| `/hearts` | Shows your hearts | `lifestealz.viewhearts` |
| `/withdrawheart [amount]` | Turns your hearts into items | `lifestealz.withdraw` |
| `/lifestealz recipe` | Shows the recipes of custom items | `lifestealz.viewrecipes` |
| `/lifestealz help` | Shows the help page | `lifestealz.help` |

**Admins** (operators only by default)

| Command | What it does | Permission |
| --- | --- | --- |
| `/lifestealz hearts` | Views or changes a player's hearts | `lifestealz.admin.setlife` |
| `/lifestealz giveitem` | Gives custom items | `lifestealz.admin.giveitem` |
| `/lifestealz revive` | Revives a player | `lifestealz.admin.revive` |
| `/lifestealz eliminate` | Eliminates a player | `lifestealz.admin.eliminate` |
| `/lifestealz graceperiod` | Manages grace periods | `lifestealz.admin.graceperiod` |
| `/lifestealz checkbypass` | Checks a player's bypass status | `lifestealz.admin.bypasscheck` |
| `/lifestealz data` | Imports or exports player data | `lifestealz.managedata` |
| `/lifestealz debug` | Generates or uploads a debug report for support | `lifestealz.admin.debug` |
| `/lifestealz reload` | Reloads the config, items and language files | `lifestealz.admin.reload` |

**Other permissions**

| Permission | What it does | Default |
| --- | --- | --- |
| `lifestealz.revive` | Lets players use revive items and beacons | Everyone |
| `lifestealz.bypassrevivelimit` | Lets players revive beyond the revive limit | Operators |
| `lifestealz.maxhearts.<number>` | Sets a player's maximum hearts | Nobody |
| `lifestealz.bypass` | Protects a player's hearts on death | Nobody |
| `lifestealz.item.<item id>` | Lets players use an item that requires a permission | Operators |

</details>

<details>
<summary><b>PlaceholderAPI placeholders</b></summary>

These work for online players.

| Placeholder | What it shows |
| --- | --- |
| `%lifestealz_name%` | The player's name |
| `%lifestealz_hearts%` | How many hearts the player has |
| `%lifestealz_maxhearts%` | The most hearts the player can have |
| `%lifestealz_health%` | Current health in hearts, rounded up |
| `%lifestealz_revived%` | How often the player has been revived |
| `%lifestealz_maxrevives%` | How often a player can be revived (`-1` for unlimited) |
| `%lifestealz_heartCooldown%` | Time until the player can use a heart again |
| `%lifestealz_isInGracePeriod%` | Whether the player is in a grace period |
| `%lifestealz_gracePeriodRemaining%` | Time left in the grace period (`-1` if there is none on the server, `∞` if it has no end) |
| `%lifestealz_hasBypass%` | Whether the player's hearts are protected by the bypass permission |

</details>

<details>
<summary><b>WorldGuard flag</b></summary>

Set the `heartloss` flag to `deny` to stop players from losing hearts in a region, for example at spawn:

```
/rg flag spawn heartloss deny
```

</details>

## Need help?

- **[Docs](https://docs.zetaplugins.com/lifestealz)** for setup and configuration
- **[Discord](https://strassburger.org/discord)** for support, ideas and updates
- **[GitHub Issues](https://github.com/KartoffelChipss/LifeStealZ/issues)** for bugs and feature requests
- **[lifestealz.com](https://lifestealz.com)**, the official website

## Stats

<p align="center">
  <a href="https://modrinth.com/plugin/lifestealz"><img alt="Modrinth downloads" src="https://img.shields.io/modrinth/dt/lifestealz?style=for-the-badge&logo=modrinth&label=Downloads&color=ff5555&labelColor=232526" /></a>
  <a href="https://bstats.org/plugin/bukkit/LifeStealZ/18735"><img alt="Servers using LifeStealZ" src="https://img.shields.io/bstats/servers/18735?style=for-the-badge&label=Servers&color=ff5555&labelColor=232526" /></a>
  <a href="https://bstats.org/plugin/bukkit/LifeStealZ/18735"><img alt="Players on LifeStealZ servers" src="https://img.shields.io/bstats/players/18735?style=for-the-badge&label=Players&color=ff5555&labelColor=232526" /></a>
</p>

<p align="center">
  <a href="https://bstats.org/plugin/bukkit/LifeStealZ/18735"><img alt="LifeStealZ usage over time on bStats" src="https://bstats.org/signatures/bukkit/LifeStealZ.svg" /></a>
</p>
