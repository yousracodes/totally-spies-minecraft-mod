# WOOHP Headquarters — Optimization & Redesign Roadmap

Future update plan to make the WOOHP HQ building feel denser, more show-accurate, and visually alive instead of a large open box.

**Relevant files:**
- Builder: `src/main/java/com/totallyspies/world/WoohpHeadquartersBuilder.java`
- Blocks: `src/main/java/com/totallyspies/registry/ModBlocks.java`
- Dimension: `src/main/resources/data/totallyspies/dimension/woohp.json`
- Optional Structure Template: `src/main/resources/data/totallyspies/structures/woohp_hq.nbt`

---

## 1. Scale, Zoning & Structural Depth

Currently each floor is a 45×45 (`HALF_SIZE = 22`) open box with 6-block ceilings and almost no interior partitions.

- [x] **Tighten footprint or subdivide rooms:** Divided Floors 0–2 into glass-walled wings, corridors, support pillars, and `WOOHP_BLAST_DOOR` entrances.
- [x] **Add ceiling depth:** Build dropped ceiling soffits/beams (`WOOHP_TRIM` + slabs) around room perimeters and recessed `WOOHP_LIGHT_STRIP` channels instead of flat floor undersides. *(Implemented across Floors 0, 1, and 2 with `WOOHP_CEILING_LAMP` fixtures)*
- [x] **Overhead pneumatic tubes:** Run horizontal `WOOHP_TUBE_GLASS` pipes across ceilings connecting the central elevator shaft to each wing. *(Implemented across Floors 0, 1, and 2)*
- [x] **Use themed room blocks:** Replace uniform `WOOHP_FLOOR_TILE` / `WOOHP_PANEL` areas with the existing themed blocks in `ModBlocks`:
  - `MISSION_ROOM_BLOCK`
  - `LABORATORY_BLOCK`
  - `TRAINING_ROOM_BLOCK`
  - `JERRY_OFFICE_BLOCK`
  - `SECRET_BASE_BLOCK`

---

## 2. Floor-by-Floor Interior Upgrades

### Floor 0 — Arrival Lobby & Training Holodeck
- [x] **Reception & Lounge:** Add a curved reception/security desk, waiting lounge seating (custom `woohp_lounge_chair` + `woohp_coffee_table` + carpets), café refreshment bar, and illuminated planters (`woohp_planter`).
- [x] **Trophy Gallery:** Enclose the `TROPHY_PEDESTAL` blocks in sleek glass display cases showcasing gadgets/trophies with `woohp_holo_display` plaques.
- [x] **Holodeck Arena:** Replaced the 5 bare pillars with a `TRAINING_ROOM_BLOCK`-zoned multi-level combat/parkour course featuring an elevated catwalk with 1:1 stairs & safety railings, slime jump pad, target blocks + redstone lamps, laser-grid obstacle corridor (end rods + magenta stained glass panes), tactical cover, and ceiling beams/lamps visible from the lobby observation lounge.

### Floor 1 — Gadget Lab & Suit Locker
- [x] **Split into 4 distinct rooms** using glass partitions and `WOOHP_BLAST_DOOR` entrances:
  - [x] **Cyber & Hacking Lab (NW):** Mainframe `woohp_server_rack` wall, dual rows of `HACKING_TERMINAL` + `woohp_lab_table` workstations, `woohp_holo_display` monitors, and `MISSION_TERMINAL`.
  - [x] **Gadget R&D Workshop (SW):** Dual `GADGET_WORKBENCH` + `woohp_lab_table` islands displaying placeable gadgets (`COMPOWDER`, `LASER_LIPSTICK`, `FREEZE_SPRAY`, `JETPACK_BACKPACK`, `TRACKING_DEVICE`), west-wall `woohp_display_case` prototype gallery, and south counter.
  - [x] **Suit Locker / Changing Pods (NE):** 3 illuminated glass changing booths around the `SUIT_WARDROBE` blocks with Sam/Clover/Alex color-coded mats, runway carpet, and holo-mirror vanity islands.
  - [x] **Mobility / Vehicle Bay (SE):** Expanded iron Suction Boots climbing wall + upside-down ceiling overhang, glowing Hoverboard/Jetpack flight test hoops, Trampoline Boots jump pad, and telemetry station.

### Floor 2 — Jerry's Office & Mission Control
- [x] **Giant World Map / Briefing Screen:** Added a large curved 3-segment panoramic world map screen behind Jerry's desk (blue concrete, cyan/lime terracotta, sea lantern global crime hotspots).
- [x] **Briefing Area:** Placed the shape-locked quartz sofa on a framed magenta/purple briefing rug with coffee tables and an overhead WOOHP drop-tube halo.
- [x] **Office Details:** Added Jerry's tea station (cauldron, flower pot, brewing stand on a sleek counter), bookshelves/filing cabinets, executive lounge, plus West Global Intel Analyst Ops (desks, server racks, tactical war-room table) and East Mission Briefing Conference Room & Top-Secret Archives behind glass partitions and `WOOHP_BLAST_DOOR` entrances.
- [x] **Utilize the Crown Tower interior (`x=-10..10, z=-10..10`):** Converted into a 4-quadrant **WOOHP Sky Command Atrium** (Flight Traffic Control, Satellite & Comms Control, VIP Sky Lounge, and Pilot Ready Vault) with 4 blast-door exits to the roof decks.

### Roof — Helipad & Crown
- [x] **Active Helipad:** Built a parked futuristic **WOOHP Spy Jet** on the East helipad, air-traffic beacon/maintenance station, plus a West Wing **Jetpack/Hoverboard Sky Launchpad** & Satellite Dish, and North/South rooftop garden & solar terraces.
- [x] **Roof Tube Canopy:** Capped the central pneumatic elevator tube with a sleek glass canopy, glowing halo, and ceiling lamps.

---

## 3. Exterior Silhouette & Void Dimension Polish

- [x] **Upgrade skyscraper silhouette:** Extended stepped corner buttresses, vertical structural fins, cantilevered floor-line ledges, and South spine framing ribs down Floors 0–2.
- [x] **Address the empty void (`minecraft:the_void`):**
  - [x] Built a tapered plinth and lower skyscraper shaft extending down to `Y=42` (`dy = -22`).
  - [x] Added 3 organic layered white/light-blue stained-glass cloud/mist rings around the lower tower for a high-altitude Beverly Hills skyscraper feel.
  - [ ] Optionally add distant silhouette skyline towers or a floating landing dock outside the windows.

---

## 4. Architectural Decor, Animated Props & Interactive Functional Blocks *(HQ v3 — Performance Optimized)*

- [x] **Architectural & Visual Polish (Static Baked Models — Zero BlockEntity, Zero Tick):**
  - `woohp_railing` (frameless glass balustrades), `woohp_neon_trim` (wall neon accents), `woohp_wall_sign` (4-mode backlit wing plaques), `woohp_halo_light` (suspended ceiling halo chandeliers), `woohp_wall_screen` (animated panoramic monitors), `woohp_tea_service` (Jerry's silver tea set), `woohp_dossier_pad` (spy dossier tablet), `woohp_message_chute` (pneumatic message tube).
- [x] **Interactive Functional Blocks (Event-Driven `scheduleTick` — Zero Continuous Server Tick):**
  - `woohp_smart_glass` (click/redstone switchable clear/frosted privacy glass), `woohp_sliding_door` (pneumatic auto-closing sliding blast door), `woohp_drop_chute` (iconic WOOHP floor suction portal launching to Jerry's Briefing Area / Lobby), `gladis_terminal` (G.L.A.D.I.S. gadget recharge & Spy Focus pillar), `woohp_beverage_bar` (Earl Grey Tea & Beverly Hills Latte buff station), `woohp_holo_target` (retractable Holodeck combat targets).
- [x] **3D-Animated Distance-Culled BlockEntities (Tight 24–32 Block View Distance, Minimal/Zero Server Tick):**
  - `woohp_display_case` (auto-populated floating, spinning 3D gadget showcase — 0 server tick), `woohp_holo_globe` (rotating 3D holographic Earth with pulsing villain hotspots — 0 server tick), `woohp_security_camera` (panning corridor camera that tracks nearby players client-side — 0 server tick), `woohp_laser_emitter` (glowing security laser beams with 4-tick staggered check & `hasNearbyAlivePlayer` early-out).
- [x] **GPU-Driven `.mcmeta` Animations & Sparse Ambient Particles:**
  - Animated `.mcmeta` textures for `woohp_server_rack`, `woohp_holo_display`, `woohp_light_strip`, `woohp_wall_screen`, `gladis_terminal`, and `woohp_drop_chute`.
  - Sparse client-only rising pneumatic particles inside `woohp_tube_glass` & `woohp_tube_pad`.

---

## 5. NPCs & Ambient Polish

- [x] **Ambient WOOHP Staff:** Added lightweight, non-hostile `WoohpStaffEntity` NPCs with 3 custom uniform skins (WOOHP Agent, Lab Scientist, Intel Analyst), home-tethered patrol AI, and interactive dialogue across Floors 0–3.
- [x] **Particles & Audio:** Added sparse upward glowing particles inside the pneumatic elevator tube (`woohp_tube_glass` & `woohp_tube_pad`), steam on `woohp_beverage_bar`, and electric sparks on `gladis_terminal`.

---

## 5. Implementation Workflow Options

`WoohpHeadquartersBuilder.create()` already supports loading a custom NBT structure template (`data/totallyspies/structures/woohp_hq.nbt`) before falling back to procedural generation.

- **Option A — Procedural Builder Refactor:** Split `buildStarterHeadquarters` into reusable helper methods (`buildRoom`, `buildDisplayCase`, `buildDesk`, `buildServerRack`, `buildCeilingBeams`, etc.) and update the layout directly in Java.
- **Option B — NBT Structure Template (Recommended for maximum detail):** Detail the HQ in-game using Structure Blocks (starting from the current generated shell), export to `src/main/resources/data/totallyspies/structures/woohp_hq.nbt`, and let `WoohpHeadquartersBuilder` place it automatically.
