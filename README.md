# JJS - Jujutsu Shenanigans (Forge 1.20.1)

Roblox-style anime fighting abilities for Minecraft. All names and effects are original.

## Controls (rebindable in Options > Controls > JJS)

| Key | Technique | Cost | Cooldown | Effect |
|-----|-----------|------|----------|--------|
| Z | Cursed Blast | 20 | 3s | Piercing beam, 8 damage, 24 blocks |
| X | Dash Slash | 25 | 4s | Lunge forward, 6 damage to everything in the path |
| C | Domain Burst | 50 | 10s | 7-block blast, 10 damage, knockback + slowness |
| V | Reverse Technique | 40 | 8s | Heal 4 hearts |

- Cursed energy: 100 max, regenerates 2 per second.
- Black Flash: 10% chance on a melee hit for 2.5x damage and +15 energy.

## Build

Requires JDK 17 and internet access.

1. Download the official Forge 1.20.1 MDK (47.3.0) from files.minecraftforge.net and copy its
   `gradlew`, `gradlew.bat` and `gradle/` folder into this directory
   (or run `gradle wrapper --gradle-version 8.1.1` if you have Gradle installed).
2. Run `./gradlew build`.
3. The mod jar is at `build/libs/jjs-1.0.0.jar`. Drop it in your `mods` folder (Forge 1.20.1).

Test in dev with `./gradlew runClient`. Import the folder into IntelliJ or Eclipse as a Gradle project.

## Tweaking

Costs, cooldowns and damage are in `Abilities.java`. Regen and Black Flash odds are in `ServerEvents.java`.
