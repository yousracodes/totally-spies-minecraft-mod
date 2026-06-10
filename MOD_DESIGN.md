# WOOHP Agents: Forge 1.20.1 Mod Design and Technical Specification

Target platform: Minecraft Forge 1.20.1  
Target Java: Java 21  
Design goal: A progression-based spy adventure mod inspired by Totally Spies, where players become WOOHP agents, receive missions from Jerry, unlock gadgets and spy suits, infiltrate villain bases, and grow from Recruit to Legendary Agent.

## 1. Mod Vision

The mod transforms Minecraft into a colorful spy-action sandbox. The player is recruited by WOOHP, gains access to a secret headquarters dimension, and completes repeatable and story-driven missions across the Overworld, Nether, End, and generated mission sites.

Core fantasy:

- Receive urgent alerts through the Compowder.
- Visit WOOHP Headquarters for missions, training, crafting, and upgrades.
- Use gadgets to investigate, infiltrate, fight, rescue, escape, and solve puzzles.
- Face stylish original villains with themed lairs, minions, traps, and boss mechanics.
- Progress through agent ranks that unlock stronger equipment, higher-risk missions, and late-game mobility.

The mod should feel fast, bright, tactical, and playful. Combat is important, but the best experience comes from combining traversal, scanning, hacking, stealth, investigation, and gadget upgrades.

## 2. Gameplay Loop

Primary loop:

1. Player receives an alert on the Compowder.
2. Player opens the mission menu and accepts a mission.
3. Player travels to WOOHP Headquarters or directly to a mission site.
4. Player prepares gadgets, suit, consumables, and vehicle.
5. Player completes objectives: scan clues, infiltrate areas, rescue NPCs, sabotage devices, defeat minions, or fight a villain.
6. Player extracts or reports back to Jerry.
7. Player receives Agent XP, WOOHP Credits, gadget materials, suit modules, and possible villain trophies.
8. Player unlocks new gadgets, upgrades, ranks, mission tiers, and HQ rooms.

Secondary loops:

- Gather rare materials to craft gadget components.
- Train in HQ rooms to improve passive agent stats.
- Replay procedural missions for rank XP and upgrade resources.
- Complete villain arcs to unlock unique rewards.
- Cooperate with other players in multiplayer mission squads.

## 3. Progression System

Progression is built around Agent XP, ranks, WOOHP Credits, gadget tiers, suit tiers, mission clearance levels, and villain arc completion.

Agent XP sources:

- Complete mission objectives.
- Rescue civilians or captured agents.
- Scan all clues in a mission.
- Finish without triggering alarms.
- Defeat bosses.
- Complete optional objectives.
- Assist squad members in multiplayer.

WOOHP Credits sources:

- Mission completion.
- Villain bounties.
- Daily training simulations.
- Recovering stolen artifacts.

Player progression should avoid pure combat grinding. Non-combat actions such as scanning, stealth, hacking, and rescue should award meaningful XP.

## 4. Agent Ranks

| Rank | XP Requirement | Unlocks | Rewards |
| --- | ---: | --- | --- |
| Recruit | 0 | Compowder, basic missions, Gadget Workbench | Starter Compowder, Recruit Badge |
| Junior Agent | 500 | Spy Watch, Laser Lipstick, Investigation missions | 250 WOOHP Credits, basic suit recipe |
| Agent | 1,500 | Grappling Hook, Spy Backpack, Infiltration missions | Gadget upgrade slot 1 |
| Senior Agent | 3,500 | X-Ray Glasses, Compact Mirror Scanner, Rescue missions | Suit tier 2 modules |
| Elite Agent | 7,000 | Jetpack, EMP Device, Sabotage missions | Advanced Gadget Workbench access |
| Special Agent | 12,000 | Mini Drone, Hacking Device, Boss Hunt missions | WOOHP teleport clearance |
| Legendary Agent | 20,000 | Hoverboard, Shrink Ray, late-game villain arcs | WOOHP Fabricator, legendary suit modules |

Rank data should be stored per player and synchronized to clients.

## 5. Spy Suits

All spy suits are armor sets with shared spy-themed stats and unique set bonuses. Each suit has three upgrade tiers: Basic, Advanced, Elite.

### Sam Suit

Theme: analysis, scanning, precision.

Armor stats:

- Basic: same as iron armor, lower durability.
- Advanced: between iron and diamond, +10 percent scan range.
- Elite: near diamond, +20 percent scan range, reduced gadget cooldowns.

Special abilities:

- Full set: scanners reveal mission clues longer.
- Advanced full set: hacking minigame timer increased.
- Elite full set: chance to refund energy on scan gadgets.

### Clover Suit

Theme: mobility, charm, social infiltration.

Armor stats:

- Basic: lighter than iron, +5 percent movement speed.
- Advanced: iron-level protection, +8 percent movement speed.
- Elite: diamond-adjacent protection, +12 percent movement speed.

Special abilities:

- Full set: Voice Changer checks are easier.
- Advanced full set: hostile mobs lose target faster after decoys.
- Elite full set: short dodge burst after sprint-jump cooldown.

### Alex Suit

Theme: strength, defense, rescue.

Armor stats:

- Basic: iron-level durability.
- Advanced: high knockback resistance.
- Elite: diamond-level protection with rescue bonuses.

Special abilities:

- Full set: carry rescued NPCs faster.
- Advanced full set: reduced damage while shielding allies.
- Elite full set: brief resistance when mission target is below 30 percent health.

## 6. Gadget System

All gadgets share a base data model:

- Tier: Basic, Advanced, Elite, Prototype.
- Energy capacity.
- Cooldown.
- Upgrade modules.
- Durability or charge state.
- Required rank.
- Optional mission-only behavior.

Recommended implementation:

- `BaseGadgetItem extends Item`
- `IEnergyGadget` interface for energy use.
- `ICooldownGadget` interface for cooldown data.
- `IGadgetModeItem` interface for mode switching.
- Item NBT or data components for tier, charge, modules, and selected mode.

### 6.1 Compowder

- Description: Portable WOOHP communicator and mission interface.
- Gameplay purpose: Mission menu, objectives, alerts, Jerry messages.
- Right click action: Opens mission screen.
- Cooldown: 1 second.
- Energy usage: None.
- Crafting requirements: Pink dye, redstone, copper ingot, glass pane, WOOHP circuit.
- Upgrade path: Basic communicator -> Objective tracker -> Emergency extraction beacon.
- Technical notes: Opens client GUI via networking; reads player mission capability; receives server mission alerts.

### 6.2 Spy Watch

- Description: Wrist device for agent information and late-game HQ teleport.
- Gameplay purpose: Shows rank, XP, suit stats, active mission, squad members.
- Right click action: Opens agent profile; shift-right-click teleports to WOOHP when unlocked.
- Cooldown: 5 seconds; teleport cooldown 10 minutes.
- Energy usage: 20 energy for teleport.
- Crafting requirements: Clock, redstone, gold nugget, WOOHP circuit.
- Upgrade path: Profile display -> Squad tracker -> WOOHP teleport module.
- Technical notes: Teleport validates dimension, combat state, cooldown, and mission restrictions server-side.

### 6.3 Laser Lipstick

- Description: Compact laser weapon disguised as lipstick.
- Gameplay purpose: Ranged damage, cutting iron bars, disabling security blocks.
- Right click action: Fires raycast laser.
- Cooldown: 1.5 seconds.
- Energy usage: 8 energy per shot.
- Crafting requirements: Red dye, amethyst shard, copper ingot, redstone, focusing lens.
- Upgrade path: Damage boost -> Longer range -> Security cutter -> Piercing beam.
- Technical notes: Server raycast; damage entity hit; block interaction whitelist for bars, cameras, alarms.

### 6.4 Grappling Hook Launcher

- Description: Wrist or handheld hook launcher.
- Gameplay purpose: Fast traversal and vertical movement.
- Right click action: Launch hook and pull player toward valid surface.
- Cooldown: 3 seconds.
- Energy usage: 5 energy per launch.
- Crafting requirements: Tripwire hook, string, iron ingot, piston, WOOHP spring.
- Upgrade path: Longer range -> Faster pull -> Fall protection -> Double grapple.
- Technical notes: Projectile entity or raycast anchor; apply velocity on server; prevent wall clipping.

### 6.5 Jetpack

- Description: Back-mounted limited-flight gadget.
- Gameplay purpose: Controlled flight and aerial infiltration.
- Right click action: Toggle active if equipped.
- Cooldown: 1 second toggle.
- Energy usage: Fuel consumed every tick while active.
- Crafting requirements: Blaze powder, iron ingots, copper, redstone, compressed fuel cell.
- Upgrade path: Fuel capacity -> Thrust control -> Hover mode -> Silent flight.
- Technical notes: Curios/back slot preferred if available, otherwise chest item; server validates flight ticks.

### 6.6 X-Ray Glasses

- Description: High-tech glasses revealing hidden information.
- Gameplay purpose: Highlight ores, hidden rooms, mission enemies.
- Right click action: Toggle scan overlay mode.
- Cooldown: 2 seconds.
- Energy usage: 1 energy per second.
- Crafting requirements: Glass panes, amethyst, redstone, gold, scanner lens.
- Upgrade path: Ore mode -> Hidden room mode -> Enemy silhouette mode -> Thermal overlay.
- Technical notes: Client rendering overlay fed by server-approved block/entity scan packets.

### 6.7 Compact Mirror Scanner

- Description: Mirror-like scanner for clues and suspicious objects.
- Gameplay purpose: Scan blocks, entities, clues, villain residue.
- Right click action: Scans targeted block or entity.
- Cooldown: 2 seconds.
- Energy usage: 4 energy.
- Crafting requirements: Glass, iron nugget, quartz, WOOHP circuit.
- Upgrade path: Faster scan -> Wider scan -> Clue history -> Villain signature analysis.
- Technical notes: Emits scan result packet; mission objective listens for scan events.

### 6.8 Spy Backpack

- Description: Gadget storage backpack.
- Gameplay purpose: Extra inventory and quick gadget slots.
- Right click action: Opens backpack inventory.
- Cooldown: None.
- Energy usage: None.
- Crafting requirements: Leather, wool, iron nugget, WOOHP fabric.
- Upgrade path: More slots -> Dedicated gadget wheel -> Auto-charge dock.
- Technical notes: ItemStack capability/inventory; protect against duplication; sync menu state.

### 6.9 Holographic Projector

- Description: Creates temporary decoy agents.
- Gameplay purpose: Distracts hostile mobs and security systems.
- Right click action: Spawn decoy at targeted block.
- Cooldown: 20 seconds.
- Energy usage: 15 energy.
- Crafting requirements: Glowstone dust, glass, redstone, lapis, hologram emitter.
- Upgrade path: Longer duration -> More health -> Taunt radius -> Multiple decoys.
- Technical notes: Decoy entity with fake target behavior and despawn timer.

### 6.10 Tracking Device

- Description: Directional target tracker.
- Gameplay purpose: Tracks mission targets, clues, extraction points.
- Right click action: Cycles tracked target.
- Cooldown: 1 second.
- Energy usage: 1 energy every 5 seconds while tracking.
- Crafting requirements: Compass, redstone, iron, WOOHP signal chip.
- Upgrade path: Longer range -> Vertical indicator -> Multiple targets -> Squad sharing.
- Technical notes: Client HUD indicator from server mission target positions with distance obfuscation if needed.

### 6.11 Voice Changer

- Description: Alters player voice for deception.
- Gameplay purpose: Special NPC interactions and alternate mission paths.
- Right click action: Opens disguise voice selection or toggles active voice.
- Cooldown: 5 seconds.
- Energy usage: 10 energy per dialogue check.
- Crafting requirements: Note block, copper, redstone, echo shard, modulation chip.
- Upgrade path: Basic disguise -> Faction voices -> Boss minion voice -> Perfect mimic.
- Technical notes: Dialogue system checks active voice mode and mission flags.

### 6.12 EMP Device

- Description: Short-range pulse disabling electronics.
- Gameplay purpose: Disables cameras, alarms, robotic enemies, force fields.
- Right click action: Emits area pulse.
- Cooldown: 30 seconds.
- Energy usage: 25 energy.
- Crafting requirements: Redstone block, copper coil, iron, glowstone, capacitor.
- Upgrade path: Larger radius -> Longer disable -> Robotic stun -> Shield drain.
- Technical notes: Area event; affected blocks/entities implement `IEMPReactable`.

### 6.13 Mini Drone

- Description: Remote controlled camera drone.
- Gameplay purpose: Scout rooms, trigger small switches, mark enemies.
- Right click action: Deploy drone and enter remote camera mode.
- Cooldown: 10 seconds.
- Energy usage: Drone battery drains while active.
- Crafting requirements: Copper, iron nuggets, redstone, glass, propeller module.
- Upgrade path: Longer battery -> Night vision -> Marker dart -> Tiny item pickup.
- Technical notes: Drone entity controlled by packets; camera switch must be client-safe and server-authoritative.

### 6.14 Spy Scanner

- Description: Handheld area scanner.
- Gameplay purpose: Detect nearby enemies and hidden objects.
- Right click action: Pulse scan around player.
- Cooldown: 8 seconds.
- Energy usage: 12 energy.
- Crafting requirements: Amethyst, redstone, copper, quartz, sensor plate.
- Upgrade path: Enemy scan -> Object scan -> Trap scan -> Mission-wide pulse.
- Technical notes: Server searches radius and sends temporary markers to client overlay.

### 6.15 Night Vision Contact Lens

- Description: Wearable lens for vision enhancement.
- Gameplay purpose: Night vision and thermal vision upgrades.
- Right click action: Toggle active mode.
- Cooldown: 2 seconds.
- Energy usage: 1 energy per 2 seconds.
- Crafting requirements: Glass pane, glow ink sac, amethyst dust, micro lens.
- Upgrade path: Night vision -> Thermal mobs -> Heat trails -> Alarm laser visibility.
- Technical notes: Potion effects plus custom overlay; thermal mode highlights living entities.

### 6.16 Freeze Spray

- Description: Freezing aerosol gadget.
- Gameplay purpose: Temporarily freezes enemies and cools overheated machinery.
- Right click action: Short cone spray.
- Cooldown: 8 seconds.
- Energy usage: 10 energy or spray can charge.
- Crafting requirements: Snowball, packed ice, iron, pressure nozzle.
- Upgrade path: Longer freeze -> Wider cone -> Boss slow -> Platform ice patch.
- Technical notes: Apply custom frozen effect; immobilize AI carefully to avoid permanent stuck state.

### 6.17 Shrink Ray

- Description: Experimental beam that shrinks mobs.
- Gameplay purpose: Puzzle mechanics, enemy weakening, access through tiny vents.
- Right click action: Fires shrink beam.
- Cooldown: 20 seconds.
- Energy usage: 30 energy.
- Crafting requirements: Ender pearl, amethyst, nether quartz, prototype core.
- Upgrade path: Longer duration -> Larger mob support -> Puzzle anchor shrinking -> Self-shrink module.
- Technical notes: Use entity scale attributes where possible; support only whitelisted mobs initially.

### 6.18 Hoverboard

- Description: Fast stylish transport board.
- Gameplay purpose: High-speed travel and chase missions.
- Right click action: Mount or dismount hoverboard.
- Cooldown: 2 seconds.
- Energy usage: Fuel cell drains while moving.
- Crafting requirements: Slime block, iron, redstone, blue ice, hover stabilizer.
- Upgrade path: Speed -> Handling -> Water glide -> Trick boost.
- Technical notes: Custom rideable entity; server movement validation for multiplayer.

### 6.19 Magnetic Gloves

- Description: Gloves that interact with metal.
- Gameplay purpose: Climb metallic surfaces and pull items.
- Right click action: Pull metallic item/entity; hold near metal wall to climb.
- Cooldown: Pull cooldown 4 seconds.
- Energy usage: 3 energy per pull, 1 energy per second climbing.
- Crafting requirements: Iron, redstone, leather, lodestone shard, magnet coil.
- Upgrade path: Stronger pull -> Climb speed -> Disarm minions -> Metal shield latch.
- Technical notes: Define metallic block/item tags; apply movement assist when touching tagged blocks.

### 6.20 Hacking Device

- Description: Portable hacking terminal.
- Gameplay purpose: Open secure doors, disable alarms, solve minigames.
- Right click action: Opens hacking minigame on compatible block.
- Cooldown: 3 seconds after success, 10 seconds after failure.
- Energy usage: 15 energy per attempt.
- Crafting requirements: Redstone, copper, quartz, button, encrypted chip.
- Upgrade path: Easier puzzles -> Remote hacking -> Multi-system hack -> Boss firewall bypass.
- Technical notes: Server starts hack session; client GUI minigame submits result; server validates puzzle seed and timing.

## 7. NPCs

### Jerry

- Role: Mission handler, tutorial guide, rank evaluator.
- Location: WOOHP Mission Control.
- Interactions: Mission selection, briefings, rank rewards, story dialogue.
- Technical notes: Custom NPC entity with dialogue/menu provider and mission board integration.

### WOOHP Scientist

- Role: Gadget research and upgrade tutorials.
- Location: Gadget Laboratory.
- Interactions: Unlock workbench recipes, explain energy/fuel systems.

### Training Instructor

- Role: Combat, traversal, stealth, and hacking simulation challenges.
- Location: Training Room.
- Interactions: Repeatable training missions with small XP rewards.

### Captured Agent

- Role: Rescue objective NPC.
- Location: Mission structures.
- Interactions: Follow player, hide, extract.

### Civilian Witness

- Role: Investigation clue source.
- Location: Villages, cities if added, mission sites.
- Interactions: Dialogue and clue unlocks.

### Villain Minion

- Role: Enemy guard archetype.
- Variants: Guard, technician, drone pilot, elite bodyguard, robot.

## 8. WOOHP System

### WOOHP Headquarters Dimension

The HQ is a safe hub dimension accessed by mission onboarding, Spy Watch teleport, or mission extraction.

Major areas:

- Mission Control Center: Jerry, mission board, squad assembly.
- Gadget Laboratory: workbenches, upgrades, battery charging.
- Training Room: parkour, laser dodging, hacking simulation, combat arena.
- Vehicle Bay: hoverboard and future vehicle crafting.
- Suit Locker: suit crafting, dye variants, modules.
- Containment Wing: villain trophies, captured boss lore, replay selectors.

Dimension rules:

- No hostile mob spawning except training simulations.
- No block griefing outside editable player rooms unless configured.
- Optional personal agent quarters for cosmetic storage.

Technical notes:

- Custom dimension type and chunk generator for fixed HQ layout, or generated structure placed in a void/superflat dimension.
- Use protected region logic to prevent accidental destruction of important HQ blocks.

## 9. Missions

Mission model:

- Mission ID.
- Category.
- Difficulty.
- Rank requirement.
- Objective list.
- Optional objectives.
- Target dimension or generated site.
- Villain or faction.
- Rewards.
- Time pressure flag.
- Multiplayer scaling settings.

### Investigation

Examples:

- "The Glitter Trail": scan strange sparkling residue in a village.
- "Missing Models": question witnesses and locate hidden backstage tunnel.
- "Static on the Signal": trace hacked WOOHP transmissions through three signal points.

### Rescue

Examples:

- "Agent Down": extract a captured WOOHP scout from a guarded bunker.
- "Civilians in the Catwalks": escort villagers out of a villain fashion facility.
- "Drone Cage": free prisoners from a drone-patrolled warehouse.

### Infiltration

Examples:

- "Silent Runway": enter a high-security show without triggering alarms.
- "Undercover at the Spa": use Voice Changer to bypass staff-only areas.
- "Vault Beneath the Mall": hack doors and dodge laser grids.

### Sabotage

Examples:

- "Signal Scrambler": disable three antenna towers.
- "Makeup Meltdown": destroy chemical mixers before launch.
- "Botnet Ballroom": EMP robotic servers while avoiding drones.

### Boss Hunt

Examples:

- "The Chrome Duchess": track and defeat a mirror-armored villain.
- "Professor Pose": stop a hypnotic statue machine.
- "DJ Doomsday": survive rhythm shockwaves in a music lair.

### Artifact Recovery

Examples:

- "The Prism Compact": recover a stolen WOOHP prototype.
- "Ruby of Reversal": retrieve an artifact that swaps mob behaviors.
- "The Pearl Circuit": locate tech hidden in ocean ruins.

### Protection Missions

Examples:

- "Guard the Gala": protect VIP NPCs from disguised minions.
- "Village Witness": keep a witness safe until extraction.
- "HQ Firewall": defend WOOHP systems from waves of robot attackers.

## 10. Villains

Each villain should have a short story arc, unique lair style, minion palette, boss mechanics, and reward table.

### 1. Velvet Vortex

- Backstory: Former luxury designer using hypnotic fabric to control crowds.
- Powers: Cloth traps, charm waves, binding ribbons.
- Minions: Runway guards, fabric drones.
- Boss mechanics: Ribbon walls split arena; players must cut anchors with Laser Lipstick.
- Rewards: Velvet Circuit, charm-resistant suit module.

### 2. Dr. Gloss

- Backstory: Cosmetic chemist obsessed with perfect shine.
- Powers: Slippery gloss pools, reflective shields.
- Minions: Gloss golems, lab technicians.
- Boss mechanics: Reflects lasers until scanner reveals weak formula vents.
- Rewards: Reflective Lens, Laser Lipstick upgrade.

### 3. The Chrome Duchess

- Backstory: Aristocrat thief in mirror armor.
- Powers: Mirror clones, deflection, flash blinds.
- Minions: Chrome knights, mirror wisps.
- Boss mechanics: Find real boss with X-Ray Glasses or scanner pulses.
- Rewards: Chrome Plating, suit defense module.

### 4. Professor Pose

- Backstory: Art professor turning people into living mannequins.
- Powers: Freeze poses, statue minions.
- Minions: Mannequin mobs, chisel drones.
- Boss mechanics: Players must move during safe beats and freeze during pose waves.
- Rewards: Pose Stabilizer, Freeze Spray upgrade.

### 5. DJ Doomsday

- Backstory: Rejected producer weaponizing sound systems.
- Powers: Sonic waves, rhythm mines, bass knockback.
- Minions: Speaker bots, dancer drones.
- Boss mechanics: Dodge rhythm patterns; disable speakers with EMP.
- Rewards: Sonic Capacitor, Voice Changer upgrade.

### 6. Madame Mirage

- Backstory: Illusionist using holograms to stage impossible crimes.
- Powers: Decoys, fake walls, invisibility.
- Minions: Holo guards, prism bats.
- Boss mechanics: Scanners reveal true platforms and real boss.
- Rewards: Mirage Prism, Holographic Projector upgrade.

### 7. Baron Byte

- Backstory: Cybercriminal trying to auction hacked WOOHP data.
- Powers: Firewalls, turret control, digital traps.
- Minions: Security bots, hacker minions.
- Boss mechanics: Hacking phases disable his shield before combat windows.
- Rewards: Encrypted Core, Hacking Device upgrade.

### 8. Queen Quake

- Backstory: Geologist villain destabilizing mines for rare crystals.
- Powers: Shockwaves, falling rocks, crystal spikes.
- Minions: Crystal crawlers, drill bots.
- Boss mechanics: Grapple to safe platforms during quake attacks.
- Rewards: Resonant Crystal, Grappling Hook upgrade.

### 9. The Perfumer

- Backstory: Fragrance mogul creating mind-control mist.
- Powers: Gas clouds, confusion, scent trails.
- Minions: Perfume sprayers, mist slimes.
- Boss mechanics: Track real scent source using scanner and contact lens.
- Rewards: Aroma Filter, suit hazard module.

### 10. Lady Lumen

- Backstory: Ex-lighting engineer stealing city power for fame.
- Powers: Laser grids, flash bursts, solar shields.
- Minions: Light drones, prism guards.
- Boss mechanics: Redirect beams by hacking mirror blocks.
- Rewards: Solar Cell, Jetpack efficiency module.

### 11. Captain Carousel

- Backstory: Theme park owner trapping guests in endless rides.
- Powers: Spin attacks, moving platforms, dizzy debuffs.
- Minions: Clockwork mascots, ticket bots.
- Boss mechanics: Hoverboard chase before arena fight.
- Rewards: Gyro Stabilizer, Hoverboard handling module.

### 12. Ms. Malachite

- Backstory: Gem collector mutating minerals into living guards.
- Powers: Poison crystals, gem shields, ore camouflage.
- Minions: Gemlings, armored miners.
- Boss mechanics: X-Ray Glasses reveal hidden healing crystals.
- Rewards: Malachite Shard, X-Ray Glasses upgrade.

### 13. The Dollmaker

- Backstory: Toymaker building tiny spy replicas to replace agents.
- Powers: Shrink traps, puppet strings, toy swarms.
- Minions: Wind-up dolls, plush decoys.
- Boss mechanics: Shrink Ray used to enter toy maze and break control core.
- Rewards: Miniaturized Servo, Shrink Ray upgrade.

### 14. Countess Circuit

- Backstory: Socialite robot builder replacing elites with androids.
- Powers: Robotic summons, electric fences, fake NPCs.
- Minions: Android guests, waiter bots.
- Boss mechanics: Voice Changer identifies impostors; EMP opens damage windows.
- Rewards: Android Heart, EMP upgrade.

### 15. Frostelle

- Backstory: Former ice-skating champion freezing cities for a perfect rink.
- Powers: Ice paths, freezing wind, skating dash.
- Minions: Ice skaters, snow drones.
- Boss mechanics: Magnetic Gloves or Grapple prevent sliding into hazards.
- Rewards: Cryo Nozzle, Freeze Spray upgrade.

## 11. Crafting Systems

### Gadget Workbench

Purpose: Early gadget crafting and basic repairs.

Available gadgets:

- Compowder
- Spy Watch
- Laser Lipstick
- Grappling Hook Launcher
- Compact Mirror Scanner
- Spy Backpack
- Tracking Device
- Night Vision Contact Lens

### Advanced Gadget Workbench

Purpose: Mid-game gadgets, tier upgrades, energy modules.

Available gadgets:

- Jetpack
- X-Ray Glasses
- Holographic Projector
- Voice Changer
- EMP Device
- Spy Scanner
- Freeze Spray
- Magnetic Gloves

### WOOHP Fabricator

Purpose: Late-game prototype gear and advanced modules.

Available gadgets:

- Mini Drone
- Shrink Ray
- Hoverboard
- Hacking Device
- Prototype upgrades
- Legendary suit modules

Core materials:

- WOOHP Circuit: base electronic component.
- Focusing Lens: laser and scanner component.
- Capacitor: energy storage component.
- Signal Chip: tracking and communication component.
- Prototype Core: late-game boss reward component.
- WOOHP Fabric: suit and backpack material.

## 12. Technology Tree

Tier 1: Recruitment Tech

- Compowder
- Gadget Workbench
- Basic suit recipes
- Basic mission menu

Tier 2: Field Agent Tech

- Spy Watch
- Laser Lipstick
- Compact Mirror Scanner
- Tracking Device
- Spy Backpack

Tier 3: Infiltration Tech

- Grappling Hook
- Voice Changer
- Hacking Device basic mode
- Night Vision Contact Lens

Tier 4: Advanced Recon Tech

- X-Ray Glasses
- Spy Scanner
- Mini Drone
- Holographic Projector

Tier 5: Sabotage and Mobility Tech

- EMP Device
- Jetpack
- Magnetic Gloves
- Freeze Spray

Tier 6: Prototype Tech

- Shrink Ray
- Hoverboard
- WOOHP teleport
- Legendary suit modules

Research unlocks should depend on rank, mission completions, and villain rewards.

## 13. Multiplayer Considerations

Mission squads:

- Players can form squads of 1 to 4 agents.
- Mission difficulty scales by squad size.
- Objectives can support parallel work: one player hacks, one distracts, one scans, one rescues.
- Rewards are per player, with shared completion credit.

Progression:

- Rank remains per player.
- Mission completion can count for all squad members if they participated.
- Rare villain rewards should be instanced to avoid loot conflict.

Networking:

- All gadget activation must be server-authoritative.
- Client overlays are visual only.
- Mission state is stored server-side and synced to participating clients.
- Anti-cheese checks for teleport, jetpack, hoverboard, and drone camera are required.

Balancing:

- Boss health scales with player count.
- Puzzle objectives should scale by adding simultaneous terminals, longer timers, or more guards, not just health.
- Support roles should be rewarded through assist XP.

## 14. Technical Architecture

### Package Structure

Recommended root package:

`com.example.woohpagents`

Suggested packages:

- `core` - mod entrypoint, config, common setup.
- `registry` - deferred registers and registry helpers.
- `item` - gadgets, suit armor, materials.
- `item.gadget` - gadget base classes and interfaces.
- `block` - workbenches, HQ blocks, security blocks.
- `blockentity` - fabricator, workbench, mission terminal.
- `entity` - NPCs, minions, bosses, drone, hoverboard, decoy.
- `entity.ai` - goals and behavior.
- `mission` - mission definitions, objectives, runtime state.
- `mission.objective` - scan, rescue, kill, hack, sabotage objectives.
- `mission.reward` - reward calculations.
- `capability` - player agent data, energy, backpack inventory.
- `network` - packet registration and handlers.
- `client` - screens, HUD overlays, renderers, keybinds.
- `client.screen` - Compowder, mission board, hacking, backpack.
- `client.renderer` - entity and overlay renderers.
- `world` - dimension, structures, mission site generation.
- `villain` - boss profiles and villain arc data.
- `data` - data generation.

### Registry Structure

Use Forge `DeferredRegister` for:

- Items.
- Blocks.
- Block entities.
- Entity types.
- Menus.
- Creative mode tabs.
- Sounds.
- Mob effects.
- Attributes if needed.
- Dimension keys.
- Structure types if mission sites are generated.

Registry classes:

- `ModItems`
- `ModBlocks`
- `ModBlockEntities`
- `ModEntities`
- `ModMenus`
- `ModSounds`
- `ModEffects`
- `ModCreativeTabs`
- `ModDimensions`

### Item Architecture

Base classes:

- `BaseGadgetItem`
- `EnergyGadgetItem`
- `ModeGadgetItem`
- `SuitArmorItem`
- `FuelBackedGadgetItem`

Important methods:

- `use`
- `useOn`
- `inventoryTick`
- custom server activation method
- tooltip building
- energy read/write
- upgrade module read/write

Use item tags for gadget categories:

- `woohpagents:gadgets`
- `woohpagents:scanner_gadgets`
- `woohpagents:energy_gadgets`
- `woohpagents:metallic_items`

### Entity Architecture

Entity categories:

- NPCs: Jerry, scientists, instructors, witnesses, captured agents.
- Utility entities: drone, decoy, hoverboard, grappling hook projectile.
- Enemies: minions, drones, robots.
- Bosses: villain-specific entities or configurable boss base.

Recommended boss architecture:

- `BaseVillainBossEntity`
- Boss phase controller.
- Ability scheduler.
- Arena objective hooks.
- Reward drop table.

### Mission Architecture

Mission definitions should be data-driven where possible.

Core classes:

- `MissionDefinition`
- `MissionInstance`
- `MissionManager`
- `MissionObjective`
- `MissionProgress`
- `MissionReward`
- `MissionDifficulty`
- `MissionCategory`

Objective examples:

- `ScanObjective`
- `RescueObjective`
- `DefeatEntityObjective`
- `HackBlockObjective`
- `ReachLocationObjective`
- `ProtectNpcObjective`
- `CollectArtifactObjective`
- `DisableSecurityObjective`

Mission lifecycle:

1. Offered.
2. Accepted.
3. Preparing.
4. Active.
5. Complete.
6. Failed.
7. Rewarded.

Store active mission IDs and objective progress per player or squad.

### Capability System

Player capabilities:

- Agent rank.
- Agent XP.
- WOOHP Credits.
- Active mission.
- Completed missions.
- Unlocked gadgets.
- Tech tree unlocks.
- Spy Watch teleport cooldown.
- Squad ID.

Item capabilities:

- Gadget energy.
- Backpack inventory.
- Upgrade modules.

World saved data:

- Active squad missions.
- Global villain arc states.
- HQ unlock state if shared per server.
- Mission site references.

### Networking Requirements

Packets client to server:

- Activate gadget.
- Switch gadget mode.
- Accept mission.
- Abandon mission.
- Submit hacking minigame result.
- Drone control input.
- Request WOOHP teleport.
- Open synced menu request.

Packets server to client:

- Sync agent data.
- Sync mission state.
- Show mission alert.
- Show objective update.
- Spawn HUD markers.
- Sync scan results.
- Sync hacking puzzle seed.
- Sync drone camera state.

Security rules:

- Server validates rank, cooldown, energy, item ownership, mission state, and target range.
- Client never grants rewards directly.
- Client GUI only displays server-approved state.

### Save Data Requirements

Per player:

- Rank and XP.
- WOOHP Credits.
- Current mission.
- Completed mission history.
- Gadget unlocks.
- Tech unlocks.
- Teleport cooldowns.
- Tutorial flags.

Per world/server:

- Villain arcs completed.
- HQ room unlocks.
- Generated mission site data.
- Active squad mission states.

Item NBT/data:

- Energy.
- Fuel.
- Upgrade modules.
- Selected mode.
- Backpack inventory.

## 15. Implementation Roadmap

### Phase 1: Core Gadgets

Goal: Establish item architecture, energy, cooldowns, and early agent fantasy.

Deliverables:

- Forge 1.20.1 project setup with Java 21.
- Creative tab.
- Gadget Workbench.
- Compowder GUI placeholder.
- Agent capability with rank, XP, credits.
- Compowder, Spy Watch, Laser Lipstick, Grappling Hook, Compact Mirror Scanner.
- Basic networking for gadget activation and GUI opening.

### Phase 2: Mission System

Goal: Make missions playable from acceptance to rewards.

Deliverables:

- Mission definitions.
- Mission manager.
- Objective framework.
- Mission menu in Compowder.
- Investigation and rescue mission prototypes.
- Reward distribution and XP/rank progression.
- HUD objective tracker.

### Phase 3: NPCs

Goal: Add characters and mission interactions.

Deliverables:

- Jerry NPC.
- WOOHP Scientist.
- Training Instructor.
- Civilian Witness.
- Captured Agent.
- Dialogue screen.
- Rescue follow/extraction behavior.

### Phase 4: WOOHP Headquarters

Goal: Create the safe hub and progression center.

Deliverables:

- WOOHP dimension.
- Fixed HQ structure or protected generated layout.
- Mission Control Center.
- Gadget Laboratory.
- Training Room.
- Suit Locker.
- HQ teleport unlock through Spy Watch.

### Phase 5: Villains

Goal: Add memorable villain arcs and boss fights.

Deliverables:

- Base villain boss entity.
- Minion archetypes.
- First three villain arcs: Velvet Vortex, Dr. Gloss, Chrome Duchess.
- Boss arenas and reward components.
- Boss Hunt mission category.

### Phase 6: Multiplayer

Goal: Support squads and reliable server play.

Deliverables:

- Squad formation.
- Shared mission instances.
- Reward participation tracking.
- Scaled objectives and boss health.
- Server-authoritative drone, jetpack, hoverboard, and teleport checks.
- Sync testing on dedicated server.

### Phase 7: Polish and Balancing

Goal: Make the mod feel complete and expressive.

Deliverables:

- Gadget sounds and particles.
- Suit models or armor trims.
- Better HUD indicators.
- Hacking minigames.
- Training simulations.
- Config options for mission frequency, XP rates, gadget energy, and griefing.
- Data generation for recipes, loot tables, tags, and language files.
- Balance pass for cooldowns, energy costs, and boss rewards.

## 16. Recommended MVP Scope

The first playable version should include:

- Recruit to Agent rank.
- WOOHP Credits and XP.
- Compowder mission menu.
- Gadget Workbench.
- Laser Lipstick, Grappling Hook, Compact Mirror Scanner, Tracking Device.
- One basic spy suit set or all three suits at Basic tier.
- Jerry NPC.
- Investigation and rescue missions.
- One villain: Dr. Gloss.

This creates a complete vertical slice without requiring every dimension, boss, vehicle, and late-game system at once.

