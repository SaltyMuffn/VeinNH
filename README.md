# VeinNH

**A veinminer for Minecraft 1.7.10, built for GregTech: New Horizons (GTNH 2.9.2).**
Hold a key, aim at a block, and VeinNH previews and mines the whole connected vein in one go.

> **Unofficial third-party mod.** VeinNH is an independent, community-made mod. It is not made by,
> affiliated with, or endorsed by the GregTech: New Horizons team, FTB, or the authors of any other mod mentioned here.
> Please report any issues or bugs to this mod's own [issue tracker](https://github.com/SaltyMuffn/VeinNH/issues),
> not to the official GregTech: New Horizons team or any of the other authors mentioned here.

## Why it exists

Veinminers for 1.7.10 already exist, and the people who made them did the hard groundwork long before
VeinNH. Mods like **Bandit Legacy**, which works great in GTNH and has a wireframe preview, and
[**ChainMiner**](https://www.curseforge.com/minecraft/mc-mods/chainminer), a configurable mining
utility developed primarily for GTNH with ore-vein excavation and an in-world preview, are excellent
and are well worth trying. VeinNH is not meant to replace or compete with them.

It exists because I wanted a veinminer shaped around a particular combination of ideas: the
quality-of-life features of FTB Ultimine (a live wireframe preview, selectable shapes, an in-game
settings screen), GregTech-aware ore matching (GT ores are all one block, with the real ore stored in a
tile entity), and server-side controls and balance options (such as hunger cost) tuned for GTNH.
If another mod already suits you better, use it; a different take on the same idea is all this is.

## Thanks and credit

Sincere thanks to the authors of the other veinminers mentioned above and to everyone who has worked on
veinmining for 1.7.10 and on GregTech: New Horizons. Their work made this possible, and VeinNH builds
on the ideas and expectations they established.

## What it does

- **Live preview.** A wireframe outline shows exactly which blocks will be mined, and a small HUD shows the
  selection count, limits and hunger cost. The preview and the real mining use the same search, so what you
  see is what gets mined.
- **GTNH-aware matching.** Reads GregTech and BartWorks ores, so the same ore in different background stones
  (stone, granite, basalt, ...) is mined together, and small ores can be kept separate. Other blocks match
  by item identity, ignoring orientation, so logs, machines and pipes work too. Three modes: *Same Ore*,
  *Strict* and *Ore Family* (any ore in a mixed vein).
- **Three main limits.** Block limit, jump limit (reach across gaps) and search radius, all clamped by the server.
- **Shapes.** Shapeless vein, small tunnel, 3x3 tunnel, staircase up/down and mining column
  (Shift + mouse wheel cycles them while active).
- **Real mining.** Blocks are broken as the player, so protection mods, Fortune, Silk Touch, GT drops and XP
  behave normally. Works with Tinkers' Construct and modded tools, with durability, broken-tool and
  energy checks. Drops can be merged at the origin or sent straight to your inventory.
- **Optional hunger cost**, with a minimum hunger level, or free mining.
- **In-game settings** (a keybind or Mod Options): player settings, visual settings (HUD position, offset and
  size, outline colour and opacity) and an OP-only server admin tab. Numbers can be typed in directly.
- **Server control.** Hard caps, defaults, a block blacklist, batching over ticks to protect TPS, and a
  `/veinnh` command (`status`, `set`, `server`, `reload`, `debug`) with tab completion.

## Built to respect GTNH balance

A veinminer can trivialise the early game if it is unrestricted, so VeinNH is designed with limits that
keep GTNH's progression intact. Every one of these is a server setting the pack maker or admin can tune.

- **Hunger is a real cost.** Early GTNH is hunger-limited, and VeinNH taps into that. Each extra block
  mined adds food exhaustion on top of vanilla's normal mining cost (default `0.025` per block), and
  veinmining stops at a minimum hunger level (default 4, i.e. two drumsticks) so it can never starve you.
  Big veins therefore cost food, which makes feeding yourself a real part of how you mine. Servers that
  want a gentler or purely convenience-focused experience can turn hunger off with one setting.
- **Jump distance is limited.** By default the search only follows touching blocks (jump 0). Reaching
  across gaps is capped on the server (default max 3), so the mod cannot sweep up everything in range.
  Block count and search radius are capped the same way (defaults 256 blocks, radius 32).
- **Ore types stay distinct.** Ores are matched by their actual material, so veinmining copper does not
  pull in unrelated ores. Small ores are kept separate from normal ores by default, and the broad
  "Ore Family" mode (any ore in a mixed vein) can be switched off by the server.
- **Tools still matter.** The tool must be able to harvest each block, durability is protected with a
  configurable reserve, and broken or drained tools stop the veinmine.
- **Admins stay in control.** Hard caps, a block blacklist, and an optional tick-spread so large veins
  cannot spike server lag. Operators are not exempt from the caps unless the server opts in.

## Using it

VeinNH is a single `.jar`. Download it from the [Releases page](https://github.com/SaltyMuffn/VeinNH/releases) and simply drop it into your GTNH 2.9.2 `mods/` folder.

Hold the activation key (default `` ` ``, rebindable; hold or toggle), aim at a block and break it.
Install on both client and server; a client without the mod can still join, but gets no preview or GUI.

## Compatibility

- **Minecraft 1.7.10** with Forge 10.13.4.1614, as used by GTNH 2.9.2.
- **Java 8 and newer.** The mod is compiled to Java 8 bytecode, so it loads on the Java 8 builds of GTNH and
  on the Java 17+ builds (lwjgl3ify) alike.
- **No extra dependencies.** VeinNH needs nothing besides Minecraft and Forge. GregTech, BartWorks,
  Tinkers' Construct, IC2 and CoFH are all optional: if present they are detected at runtime, and if
  they are missing or change, the mod simply falls back to generic block matching instead of crashing.

## License

MIT, see [LICENSE](LICENSE).

## Building

Requires JDK 25 to run Gradle (the mod source itself is Java 8 compatible).
`./gradlew build` produces `build/libs/veinnh-<version>.jar`; the version comes from the latest git tag.
Use `./gradlew runClient` / `runServer` to test.

## Note from the Human

Hey yall, yup this isnt claude this is the human talking, yes this mod is pretty much all claude code, but i did direct an do the research for most of it, i 100% understand anyone who doesnt support this mod cause of it, im also an avid anti-ai person when it comes to art (been doing digital 3d art for like 7 years now haha, work on game assets n such), but i made this for me and my buddy for GTNH and i thought it was pretty darn neat, so id thought id share it. Sadly i suck butt at coding, to even my own hard efforts of trying to learn, id 100% love to work with a human dev to make a VeinNH V2 or something so i can NOT use AI at all!