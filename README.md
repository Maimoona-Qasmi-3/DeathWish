# DeathWish

A complete Java 21 Swing platformer. The game uses a 2D tile grid, deterministic seeded procedural generation, platform reachability validation, BFS, Dijkstra risk evaluation, explicit game states, animated sprites, scripted setpieces, and a two-phase boss fight.

## Environment
- **JDK:** Java 21
- **Graphics:** Java Swing / AWT (`javax.swing`, `java.awt`)
- **IDE:** Visual Studio Code

## Compile & Run (Windows PowerShell)
From the repository root:

```powershell
javac --release 21 -d out src/deathwish/*.java
java -cp out deathwish.Main
```
3A assets and source are promoted directly into `src/`, `assets/`, and the repository root.

## Controls
- **Menu Navigation:** `Up` / `Down` Arrows or `W` / `S`, `Enter` or `Space` to select, `Esc` to go back
- **Mouse:** Click or hover menu buttons directly
- **Move Left / Right:** `A` / `D` or `Left` / `Right` Arrow
- **Jump / Double Jump:** `W`, `Up` Arrow, or `Space`
- **Interact with Room Doors:** `E` or `Enter` (or walk to the exit door)
- **Manual Retry from Checkpoint:** `R`
- **Pause / Resume:** `Esc`
- **Boss Attack:** `F` when near Cora

## Phase 1 Changelog
- Fixed continuous checkpoint trapping bug in `World.java`.
- Wired the top-left HUD **Sleep Meter** to Max's actual sleep accumulation and removed the overhead player bar.
- Added floating-point vector normalization, tile-range expiration (6 tiles), and solid/wall collision to `Projectile.java`.
- Added damage hazard tiles (`TileType.DAMAGE`) and clean checkpoint/sleep resets (restoring player position, sleep meter, and clearing projectiles).
- Updated build configuration and documentation to target **Java 21**.

## Phase 2 Changelog
- Added explicit `GameState` enum (`MAIN_MENU`, `CONTROLS`, `PLAYING_CHECKPOINT`, `PLAYING_GAME_ROOM`, `PLAYING_SETPIECE`, `BOSS_FIGHT`, `PAUSED`, `PLAYER_FAILED`, `LEVEL_TRANSITION`, `ENDING`).
- Implemented `MenuRenderer` with **Main Menu** (Play, Controls, Exit), **Controls Screen** (with Back button), **Pause Menu** (Resume, Restart Level, Controls, Return to Main Menu, Exit), and **Ending Screen**.
- Supported full keyboard navigation (`Up`/`Down`/`W`/`S`/`Enter`/`Esc`) and mouse hover/click interaction with zero accidental gameplay input bleed-through.
- Froze all physics, enemy AI, projectile movement, and timers while in `PAUSED`, `MAIN_MENU`, or `CONTROLS`.
- Implemented the 3-room level loop (`Checkpoint Room -> Game Room -> Setpiece Room -> Next Level`) across all 4 named levels (*1. Open Fields*, *2. Cityscape*, *3. Nuclear Research Facility*, *4. Hell*), plus a failure/sleep transition back to the Checkpoint Room.


## Phase 3 Changelog
- Added `AssetLoader` with cached `BufferedImage` loading, horizontal sprite mirroring, and multi-frame sequence loading from `assets/`.
- Added `SpriteAnimator` for frame-timed animation playback across all entity states.
- Integrated animated sprites for **Max** (`max_idle`, `max_run`, `max_jump`, `max_fall`, `max_hurt`, `max_sleep`, `max_death`) and **Sleep Fairies** (`fairy_idle`, `fairy_fly`, `fairy_attack`, `fairy_projectile`) with horizontal direction flipping while preserving exact hitboxes (`22x28` for Max, `24x24` for Fairies, `8x8` for projectiles).
- Integrated level-specific backgrounds, Checkpoint Room art, Setpiece Room art, themed platform tiles, hazards, and environmental props across all 4 realms (*Open Fields*, *Cityscape*, *Nuclear Research Facility*, *Hell*).
- Updated `MenuRenderer` and HUD with character portraits (`max_portrait.png` and `angel_portrait.png`) and atmospheric backdrops while retaining clean fallback primitives if any asset path is missing.

## Phase 4 Changelog
- Added deterministic `LevelGenerator` with bounded retry generation and a guaranteed fallback layout.
- Added `PathValidator` with standing-platform nodes, BFS reachability checks, and Dijkstra-based risk-cost evaluation.
- Replaced fixed Levels 1–3 layouts with validated seeded layouts.
- Added FAIRY_SPAWN, WALL, DAMAGE, PLATFORM, EMPTY, and DOOR tile handling.

## Phase 5 Changelog
- Added visually layered setpiece rooms for Levels 1–3.
- Integrated level setpiece backgrounds, death sprites, environmental props, fade overlays, and scripted timing.

## Phase 6 Changelog
- Added `BossCora` for Level 4.
- Implemented a two-phase boss state machine, telegraphed attacks, green orb projectiles, enraged-phase behavior, scythe sweeps, and a boss health bar.
- Added Level 4 arena integration and ending transition after Cora is defeated.

## Validation
```powershell
javac --release 21 -d out src/deathwish/*.java
java -cp out deathwish.GenerationTest
java -cp out deathwish.Main
```

## Project Files
- `src/deathwish/` — Java game source.
- `assets/` — game sprites, backgrounds, and other runtime assets.
- `run.bat` — compile and launch the game on Windows with Java 21.
- `DeathWish-Complete.zip` — source and assets package for the project.
