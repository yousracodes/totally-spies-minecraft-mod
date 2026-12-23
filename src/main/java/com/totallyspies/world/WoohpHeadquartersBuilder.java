package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import com.totallyspies.block.WoohpDirectionalDecorBlock;
import com.totallyspies.block.WoohpForceFieldBlock;
import com.totallyspies.block.WoohpLaserEmitterBlock;
import com.totallyspies.block.WoohpSlidingDoorBlock;
import com.totallyspies.block.WoohpTubePipeBlock;
import com.totallyspies.block.WoohpWallDecorBlock;
import com.totallyspies.block.WoohpWallSignBlock;
import com.totallyspies.block.glam.GlamMultiblockBlock;
import com.totallyspies.block.glam.GlamVanityWallBlock;
import com.totallyspies.block.glam.WoohpDressingPodBlock;
import com.totallyspies.blockentity.WoohpDisplayCaseBlockEntity;
import com.totallyspies.entity.JerryEntity;
import com.totallyspies.entity.WoohpStaffEntity;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Optional;

public final class WoohpHeadquartersBuilder {
    public static final int CURRENT_HQ_VERSION = 8;
    public static final BlockPos HQ_ORIGIN = new BlockPos(0, 64, 0);
    public static final int SUB_LEVEL_Y = 56;
    public static final int FLOOR_0_Y = 64;
    public static final int FLOOR_1_Y = 71;
    public static final int FLOOR_2_Y = 78;
    public static final int ROOF_Y = 85;
    public static final BlockPos ARRIVAL_POS = new BlockPos(0, FLOOR_0_Y + 1, 10);
    public static final BlockPos JERRY_OFFICE_ARRIVAL_POS = new BlockPos(0, FLOOR_2_Y + 1, -7);

    private static final int HALF_SIZE = 22; // 45 x 45 footprint (-22 .. +22)
    private static final ResourceLocation HQ_TEMPLATE_ID = new ResourceLocation(TotallySpies.MOD_ID, "woohp_hq");

    private WoohpHeadquartersBuilder() {
    }

    public static void create(ServerLevel level, BlockPos origin) {
        // 1. If a custom data/totallyspies/structures/woohp_hq.nbt exists, place it!
        Optional<StructureTemplate> templateOpt = level.getStructureManager().get(HQ_TEMPLATE_ID);
        if (templateOpt.isPresent()) {
            StructureTemplate template = templateOpt.get();
            BlockPos start = origin.offset(-HALF_SIZE, 0, -HALF_SIZE);
            StructurePlaceSettings settings = new StructurePlaceSettings();
            template.placeInWorld(level, start, start, settings, level.random, Block.UPDATE_ALL);
            ensureJerrySpawned(level, origin.offset(0, (FLOOR_2_Y - FLOOR_0_Y) + 1, -13));
            ensureWoohpStaffSpawned(level, origin);
            TotallySpies.LOGGER.info("Placed WOOHP Headquarters from NBT structure template {} at {}", HQ_TEMPLATE_ID, origin);
            return;
        }

        // 2. Otherwise build the full multi-floor starter WOOHP HQ procedurally
        buildStarterHeadquarters(level, origin);
    }

    private static void buildStarterHeadquarters(ServerLevel level, BlockPos origin) {
        BlockState panel = ModBlocks.WOOHP_PANEL.get().defaultBlockState();
        BlockState trim = ModBlocks.WOOHP_TRIM.get().defaultBlockState();
        BlockState floor = ModBlocks.WOOHP_FLOOR_TILE.get().defaultBlockState();
        BlockState glass = ModBlocks.WOOHP_GLASS.get().defaultBlockState();
        BlockState light = ModBlocks.WOOHP_LIGHT_STRIP.get().defaultBlockState();
        BlockState logo = ModBlocks.WOOHP_LOGO_BLOCK.get().defaultBlockState();
        BlockState tubeGlass = ModBlocks.WOOHP_TUBE_GLASS.get().defaultBlockState();
        BlockState tubePad = ModBlocks.WOOHP_TUBE_PAD.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        int floorHeight = 7;
        int totalHeight = floorHeight * 3; // 21 blocks (Y+0 .. Y+21 is roof)

        // Clear building volume and build structural shell for 3 floors (skipping redundant AIR->AIR sets!)
        for (int dy = 0; dy <= totalHeight + 14; dy++) {
            for (int dx = -HALF_SIZE; dx <= HALF_SIZE; dx++) {
                for (int dz = -HALF_SIZE; dz <= HALF_SIZE; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (dy > totalHeight) {
                        fastSet(level, p, air);
                        continue;
                    }

                    boolean isOuterX = Math.abs(dx) == HALF_SIZE;
                    boolean isOuterZ = Math.abs(dz) == HALF_SIZE;
                    boolean isFloorSlab = (dy == 0 || dy == floorHeight || dy == floorHeight * 2 || dy == totalHeight);

                    if (isFloorSlab) {
                        if (isOuterX || isOuterZ) {
                            fastSet(level, p, trim);
                        } else if (dy == totalHeight) {
                            // Roof plaza with light grid
                            boolean grid = (Math.abs(dx) % 6 == 0 || Math.abs(dz) % 6 == 0);
                            fastSet(level, p, grid ? panel : floor);
                        } else {
                            // Interior floors with sleek light strips along corridors
                            boolean strip = (Math.abs(dx) == 6 || Math.abs(dz) == 6) && (Math.abs(dx) <= 18 && Math.abs(dz) <= 18);
                            fastSet(level, p, strip ? light : floor);
                        }
                    } else if (isOuterX || isOuterZ) {
                        int localY = dy % floorHeight;
                        boolean isCornerPillar = (Math.abs(dx) >= HALF_SIZE - 1 && Math.abs(dz) >= HALF_SIZE - 1)
                                || (isOuterX && Math.abs(dz) % 8 == 0)
                                || (isOuterZ && Math.abs(dx) % 8 == 0);
                        if (isCornerPillar) {
                            fastSet(level, p, trim);
                        } else if (localY >= 2 && localY <= 5) {
                            fastSet(level, p, glass);
                        } else if (localY == 6) {
                            fastSet(level, p, trim);
                        } else {
                            fastSet(level, p, panel);
                        }
                    } else {
                        fastSet(level, p, air);
                    }
                }
            }
        }

        // Build central glowing Pneumatic Elevator Tube (3x3 ring around x=0, z=0, extending down to Sub-Level B1 at dy = -8)
        int subDy = SUB_LEVEL_Y - FLOOR_0_Y; // -8
        for (int dy = subDy; dy <= totalHeight; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    boolean isCenter = (dx == 0 && dz == 0);
                    boolean isCorner = (Math.abs(dx) == 1 && Math.abs(dz) == 1);
                    boolean isFloorLevel = (dy == subDy || dy == 0 || dy == floorHeight || dy == floorHeight * 2 || dy == totalHeight);
                    int localY = dy < 0 ? (dy - subDy) : (dy % floorHeight);

                    if (isCenter) {
                        fastSet(level, p, isFloorLevel ? tubePad : air);
                    } else if (isCorner) {
                        fastSet(level, p, isFloorLevel ? trim : tubeGlass);
                    } else if (!isFloorLevel && localY >= 3) {
                        fastSet(level, p, tubeGlass);
                    } else if (isFloorLevel) {
                        fastSet(level, p, trim);
                    } else {
                        fastSet(level, p, air);
                    }
                }
            }
        }

        // ==================== PASS 1-3: LOWER SKYSCRAPER SHAFT, CLOUDS, SKYLINE & EXTERIOR FACADE DEPTH ====================
        buildLowerShaftAndExterior(level, origin, panel, trim, glass, light, totalHeight, floorHeight);

        // ==================== SUB-LEVEL B1: VILLAIN CONTAINMENT VAULT & UNDERGROUND VEHICLE BAY ====================
        buildSubLevelB1(level, origin, subDy, panel, trim, floor, glass, light, logo, tubeGlass, tubePad);

        // ==================== FLOOR 0: ARRIVAL LOBBY & TRAINING HOLODECK ====================
        // Partition wall separating Lobby (south) from Training Holodeck (north) at z = -4
        // Wide 3-wide x 3-tall open illuminated archway (dx = -1..+1, dy = 1..3) — no cramped 1-wide door!
        for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
            for (int dy = 1; dy < floorHeight; dy++) {
                if (Math.abs(dx) <= 1 && dy <= 3) {
                    continue; // wide open archway into holodeck
                }
                BlockState wallState;
                if (Math.abs(dx) == 2 && dy <= 4) {
                    wallState = trim; // archway frame pillars
                } else if (Math.abs(dx) <= 1 && dy == 4) {
                    wallState = light; // glowing archway header
                } else if (dy == 1 || dy == floorHeight - 1) {
                    wallState = trim;
                } else if (Math.abs(dx) > 4 && dy >= 2 && dy <= 4) {
                    wallState = glass;
                } else {
                    wallState = panel;
                }
                fastSet(level, origin.offset(dx, dy, -4), wallState);
            }
        }

        buildFloor0Lobby(level, origin, panel, trim, floor, glass, light, logo, tubeGlass, tubePad);

        // Training Holodeck (North of z = -4): Multi-level parkour catwalk, laser grid & target range
        buildFloor0Holodeck(level, origin, panel, trim, floor, glass, light, logo, tubeGlass);

        // ==================== FLOOR 1: GADGET LAB & SUIT LOCKER ====================
        int f1 = floorHeight;
        buildFloor1(level, origin, f1, panel, trim, floor, glass, light, logo, tubeGlass);

        // ==================== FLOOR 2: JERRY'S OFFICE & MISSION CONTROL ====================
        int f2 = floorHeight * 2;
        buildFloor2(level, origin, f2, panel, trim, floor, glass, light, logo, tubeGlass);

        // ==================== FLOOR 3 / ROOF: ICONIC SHOW SKYSCRAPER CROWN ====================
        int roofY = totalHeight;
        buildFloor3Roof(level, origin, roofY, panel, trim, floor, glass, light, logo, tubeGlass);

        // ==================== ARCHITECTURAL & INTERACTIVE POLISH PASS ====================
        applyArchitecturalUpgrades(level, origin, floorHeight, roofY);

        // Spawn Jerry behind his desk on Floor 2 + ambient WOOHP Staff across Floors 0-3
        ensureJerrySpawned(level, origin.offset(0, f2 + 1, -13));
        ensureWoohpStaffSpawned(level, origin);
        TotallySpies.LOGGER.info("Built starter multi-floor WOOHP Headquarters at {}", origin);
    }

    private static void buildLowerShaftAndExterior(
            ServerLevel level,
            BlockPos origin,
            BlockState panel,
            BlockState trim,
            BlockState glass,
            BlockState light,
            int totalHeight,
            int floorHeight
    ) {
        BlockState topTrimSlab = ModBlocks.WOOHP_TRIM_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState whiteCloud = Blocks.WHITE_STAINED_GLASS.defaultBlockState();
        BlockState blueCloud = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();

        // 1. Tapered Structural Plinth under Floor 0 (dy = -1 .. -3) to eliminate floating-box look
        for (int depth = 1; depth <= 3; depth++) {
            int dy = -depth;
            int radius = HALF_SIZE - (depth - 1) * 2; // 22, 20, 18
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    boolean edge = (Math.abs(dx) == radius || Math.abs(dz) == radius);
                    boolean innerRim = (Math.abs(dx) >= radius - 2 || Math.abs(dz) >= radius - 2);
                    if (edge) {
                        boolean beacon = (Math.abs(dx) == radius && dz == 0) || (Math.abs(dz) == radius && dx == 0);
                        level.setBlock(origin.offset(dx, dy, dz), beacon ? light : trim, Block.UPDATE_CLIENTS);
                    } else if (innerRim || depth == 3) {
                        level.setBlock(origin.offset(dx, dy, dz), panel, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 2. Lower Skyscraper Shaft (dy = -4 .. -22, outer shell at |dx|==17 or |dz|==17)
        int shaftRadius = 17;
        for (int dy = -4; dy >= -22; dy--) {
            boolean isBand = (Math.abs(dy) % 6 == 0) || dy == -22;
            for (int dx = -shaftRadius; dx <= shaftRadius; dx++) {
                for (int dz = -shaftRadius; dz <= shaftRadius; dz++) {
                    boolean outerX = Math.abs(dx) == shaftRadius;
                    boolean outerZ = Math.abs(dz) == shaftRadius;
                    if (!outerX && !outerZ) {
                        if (dy == -22) {
                            level.setBlock(origin.offset(dx, dy, dz), panel, Block.UPDATE_CLIENTS);
                        }
                        continue;
                    }
                    boolean corner = (Math.abs(dx) >= shaftRadius - 1 && Math.abs(dz) >= shaftRadius - 1);
                    boolean pier = (outerX && Math.abs(dz) % 8 == 0) || (outerZ && Math.abs(dx) % 8 == 0);
                    boolean spineBeacon = isBand && ((outerX && dz == 0) || (outerZ && dx == 0));

                    BlockState state;
                    if (spineBeacon) {
                        state = light;
                    } else if (corner || pier || isBand) {
                        state = trim;
                    } else if (Math.abs(dy) % 6 >= 2 && Math.abs(dy) % 6 <= 4) {
                        state = glass;
                    } else {
                        state = panel;
                    }
                    level.setBlock(origin.offset(dx, dy, dz), state, Block.UPDATE_CLIENTS);
                }
            }
        }

        // 3. High-Altitude Layered Cloud / Mist Rings around Lower Shaft (dy = -12, -15, -18)
        int[][] cloudLayers = {
                {-12, 22, 31},
                {-15, 24, 35},
                {-18, 20, 29}
        };
        for (int layerIdx = 0; layerIdx < cloudLayers.length; layerIdx++) {
            int cy = cloudLayers[layerIdx][0];
            double minR = cloudLayers[layerIdx][1];
            double maxR = cloudLayers[layerIdx][2];
            for (int dx = -38; dx <= 38; dx++) {
                for (int dz = -38; dz <= 38; dz++) {
                    if (Math.abs(dx) <= shaftRadius + 1 && Math.abs(dz) <= shaftRadius + 1) {
                        continue;
                    }
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    double angle = Math.atan2(dz, dx);
                    double wave = Math.sin(angle * 3.0D + layerIdx * 1.4D) * 2.5D
                            + Math.cos(angle * 5.0D - layerIdx * 0.9D) * 1.5D;
                    if (dist >= minR + wave * 0.4D && dist <= maxR + wave) {
                        boolean tint = ((dx + dz + layerIdx) & 3) == 0;
                        level.setBlock(origin.offset(dx, cy, dz), tint ? blueCloud : whiteCloud, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 4. Exterior Facade Depth on Floors 0-2: Stepped Corner Buttresses, Vertical Fins & Cantilevered Ledges
        int outer = HALF_SIZE + 1; // 23
        int[] finOffsets = {-16, -8, 8, 16};
        for (int dy = 0; dy <= totalHeight; dy++) {
            boolean isFloorLine = (dy == 0 || dy == floorHeight || dy == floorHeight * 2 || dy == totalHeight);

            // Corner buttress fins projecting 1 block outward
            for (int sx : new int[]{-1, 1}) {
                for (int sz : new int[]{-1, 1}) {
                    BlockState cornerState = isFloorLine ? light : trim;
                    level.setBlock(origin.offset(sx * outer, dy, sz * HALF_SIZE), cornerState, Block.UPDATE_CLIENTS);
                    level.setBlock(origin.offset(sx * HALF_SIZE, dy, sz * outer), cornerState, Block.UPDATE_CLIENTS);
                    level.setBlock(origin.offset(sx * outer, dy, sz * (HALF_SIZE - 1)), trim, Block.UPDATE_CLIENTS);
                    level.setBlock(origin.offset(sx * (HALF_SIZE - 1), dy, sz * outer), trim, Block.UPDATE_CLIENTS);
                }
            }

            // Vertical structural fins along all 4 facades
            for (int offset : finOffsets) {
                BlockState finState = isFloorLine ? light : trim;
                level.setBlock(origin.offset(outer, dy, offset), finState, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(-outer, dy, offset), finState, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(offset, dy, outer), finState, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(offset, dy, -outer), finState, Block.UPDATE_CLIENTS);
            }

            // Framing ribs around the South recessed cyan glass spine (dx = +-5, dz = +23)
            BlockState spineFrame = isFloorLine ? light : trim;
            level.setBlock(origin.offset(-5, dy, outer), spineFrame, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(5, dy, outer), spineFrame, Block.UPDATE_CLIENTS);

            // Cantilevered horizontal floor-line ledges between Floors 0-1 and 1-2
            if (dy == floorHeight || dy == floorHeight * 2) {
                for (int i = -HALF_SIZE + 2; i <= HALF_SIZE - 2; i++) {
                    if (Math.abs(i) == 16 || Math.abs(i) == 8) {
                        continue; // preserve vertical fins
                    }
                    level.setBlock(origin.offset(outer, dy, i), topTrimSlab, Block.UPDATE_CLIENTS);
                    level.setBlock(origin.offset(-outer, dy, i), topTrimSlab, Block.UPDATE_CLIENTS);
                    level.setBlock(origin.offset(i, dy, -outer), topTrimSlab, Block.UPDATE_CLIENTS);
                    if (Math.abs(i) > 5) {
                        level.setBlock(origin.offset(i, dy, outer), topTrimSlab, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // South spine roof-line overhang arch (dy = totalHeight, dx = -5..+5, dz = +23)
        for (int dx = -4; dx <= 4; dx++) {
            level.setBlock(origin.offset(dx, totalHeight, outer), Math.abs(dx) <= 1 ? light : trim, Block.UPDATE_CLIENTS);
        }

        // 5. Distant Futuristic Beverly Hills Skyline Silhouettes rising out of the clouds
        buildDistantSkyline(level, origin, light);
    }

    private static void buildFloor0Lobby(
            ServerLevel level,
            BlockPos origin,
            BlockState panel,
            BlockState trim,
            BlockState floor,
            BlockState glass,
            BlockState light,
            BlockState logo,
            BlockState tubeGlass,
            BlockState tubePad
    ) {
        BlockState chair = ModBlocks.WOOHP_LOUNGE_CHAIR.get().defaultBlockState();
        BlockState table = ModBlocks.WOOHP_COFFEE_TABLE.get().defaultBlockState();
        BlockState holo = ModBlocks.WOOHP_HOLO_DISPLAY.get().defaultBlockState();
        BlockState planter = ModBlocks.WOOHP_PLANTER.get().defaultBlockState();
        BlockState scanner = ModBlocks.WOOHP_SECURITY_SCANNER.get().defaultBlockState();
        BlockState lamp = ModBlocks.WOOHP_CEILING_LAMP.get().defaultBlockState();
        BlockState pedestal = ModBlocks.TROPHY_PEDESTAL.get().defaultBlockState();
        BlockState missionTerm = ModBlocks.MISSION_TERMINAL.get().defaultBlockState();
        BlockState hackTerm = ModBlocks.HACKING_TERMINAL.get().defaultBlockState();
        BlockState beverageBar = ModBlocks.WOOHP_BEVERAGE_BAR.get().defaultBlockState();
        BlockState teaService = ModBlocks.WOOHP_TEA_SERVICE.get().defaultBlockState();
        BlockState dossierPad = ModBlocks.WOOHP_DOSSIER_PAD.get().defaultBlockState();
        BlockState pipeX = ModBlocks.WOOHP_TUBE_PIPE.get().defaultBlockState().setValue(WoohpTubePipeBlock.AXIS, Direction.Axis.X);
        BlockState pipeZ = ModBlocks.WOOHP_TUBE_PIPE.get().defaultBlockState().setValue(WoohpTubePipeBlock.AXIS, Direction.Axis.Z);
        BlockState missionFloor = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState labFloor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState officeFloor = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BlockState purpleCarpet = Blocks.PURPLE_CARPET.defaultBlockState();
        BlockState magentaCarpet = Blocks.MAGENTA_CARPET.defaultBlockState();
        BlockState cyanCarpet = Blocks.CYAN_CARPET.defaultBlockState();

        // 1. Zoned Lobby Flooring & Illuminated Wayfinding (dy = 0, dz = -3 .. +21)
        for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
            for (int dz = -3; dz <= HALF_SIZE - 1; dz++) {
                // Keep central elevator tube footprint intact
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    continue;
                }
                BlockState tile = floor;
                boolean inNorthSouthSpine = Math.abs(dx) <= 3 && dz <= 16;
                boolean inEastWestPromenade = dz >= 8 && dz <= 12;

                if (inNorthSouthSpine) {
                    if (Math.abs(dx) == 3) {
                        tile = trim;
                    } else if (Math.abs(dx) == 2 && dz % 2 == 0) {
                        tile = light;
                    }
                } else if (inEastWestPromenade) {
                    if (dz == 8 || dz == 12) {
                        tile = (Math.abs(dx) % 4 == 0) ? light : trim;
                    }
                } else if (dz >= 15 && dz <= 20 && Math.abs(dx) >= 7 && Math.abs(dx) <= 20) {
                    // South-West & South-East Lounge inlays
                    boolean border = (dz == 15 || dz == 20 || Math.abs(dx) == 7 || Math.abs(dx) == 20);
                    tile = border ? trim : officeFloor;
                } else if (dz >= -3 && dz <= 4 && dx <= -6 && dx >= -20) {
                    // North-West Security & Intel Ops inlay
                    boolean border = (dz == -3 || dz == 4 || dx == -6 || dx == -20);
                    tile = border ? trim : missionFloor;
                } else if (dz >= -3 && dz <= 4 && dx >= 6 && dx <= 20) {
                    // North-East Holodeck Observation & Gadget Showcase inlay
                    boolean border = (dz == -3 || dz == 4 || dx == 6 || dx == 20);
                    tile = border ? trim : labFloor;
                } else if (dz >= 6 && dz <= 14 && dx >= 6 && dx <= 20) {
                    // East Trophy Hallway accents
                    boolean border = (dz == 6 || dz == 14 || dx == 6 || dx == 20);
                    tile = border ? trim : ((dx + dz) % 4 == 0 ? labFloor : floor);
                }
                level.setBlock(origin.offset(dx, 0, dz), tile, Block.UPDATE_CLIENTS);
            }
        }

        // 2. Ceiling Coffer Beams (dy = 6), Suspended Ceiling Lamps & Overhead Pneumatic Tubes (dy = 5)
        int[] beamZs = {4, 13, 19};
        int[] beamXs = {-14, -5, 5, 14};
        for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
            for (int bz : beamZs) {
                if (Math.abs(dx) <= 1 && Math.abs(bz) <= 1) {
                    continue;
                }
                level.setBlock(origin.offset(dx, 6, bz), trim, Block.UPDATE_CLIENTS);
            }
        }
        for (int dz = -3; dz <= HALF_SIZE - 1; dz++) {
            for (int bx : beamXs) {
                level.setBlock(origin.offset(bx, 6, dz), trim, Block.UPDATE_CLIENTS);
            }
        }
        // Suspended sleek ceiling light fixtures centered in each ceiling coffer
        int[] lampXs = {-18, -10, 0, 10, 18};
        int[] lampZs = {0, 9, 16};
        for (int lx : lampXs) {
            for (int lz : lampZs) {
                if (Math.abs(lx) <= 2 && Math.abs(lz) <= 2) {
                    continue;
                }
                level.setBlock(origin.offset(lx, 6, lz), lamp, Block.UPDATE_CLIENTS);
            }
        }
        // Overhead horizontal cylindrical pneumatic glass pipes radiating from central elevator
        for (int dx = -10; dx <= 16; dx++) {
            if (Math.abs(dx) > 1) {
                level.setBlock(origin.offset(dx, 5, 0), pipeX, Block.UPDATE_CLIENTS);
            }
        }
        for (int dz = 1; dz <= 10; dz++) {
            level.setBlock(origin.offset(-10, 5, dz), pipeZ, Block.UPDATE_CLIENTS);
        }
        for (int dz = 2; dz <= 15; dz++) {
            level.setBlock(origin.offset(0, 5, dz), pipeZ, Block.UPDATE_CLIENTS);
        }

        // 3. Grand Arrival Plaza (dx = -2..+2, dz = 8..12) — ARRIVAL_POS is (0, 65, 10)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 8; dz <= 12; dz++) {
                boolean centerLogo = (dx == 0 && dz == 10);
                boolean ring = (Math.abs(dx) == 2 || dz == 8 || dz == 12);
                level.setBlock(origin.offset(dx, 0, dz), centerLogo ? logo : (ring ? trim : light), Block.UPDATE_CLIENTS);
            }
        }
        // Biometric security scanner pillars & overhead glowing gate flanking the arrival pad
        placeFacing(level, origin.offset(-3, 1, 7), scanner, Direction.SOUTH);
        placeFacing(level, origin.offset(3, 1, 7), scanner, Direction.SOUTH);
        placeFacing(level, origin.offset(-3, 1, 13), scanner, Direction.NORTH);
        placeFacing(level, origin.offset(3, 1, 13), scanner, Direction.NORTH);
        for (int dy = 2; dy <= 4; dy++) {
            level.setBlock(origin.offset(-3, dy, 7), dy == 4 ? trim : glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(3, dy, 7), dy == 4 ? trim : glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-3, dy, 13), dy == 4 ? trim : glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(3, dy, 13), dy == 4 ? trim : glass, Block.UPDATE_CLIENTS);
        }
        for (int dx = -2; dx <= 2; dx++) {
            level.setBlock(origin.offset(dx, 4, 7), dx == 0 ? logo : light, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, 4, 13), dx == 0 ? logo : light, Block.UPDATE_CLIENTS);
        }

        // 4. Central Elevator Atrium Accents & Holodeck Security Arch
        level.setBlock(origin.offset(-4, 1, -2), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(4, 1, -2), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-4, 1, 4), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(4, 1, 4), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-3, 1, 3), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(3, 1, 3), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(-2, 1, -3), scanner, Direction.SOUTH);
        placeFacing(level, origin.offset(2, 1, -3), scanner, Direction.SOUTH);

        // 5. South Center: Curved WOOHP Reception & Concierge Desk (dx = -5..+5, dz = 16..20)
        for (int dx = -4; dx <= 4; dx++) {
            BlockState deskFront = (dx == 0) ? logo : (Math.abs(dx) == 4 ? trim : panel);
            level.setBlock(origin.offset(dx, 1, 17), deskFront, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(-5, 1, 18), trim, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, 1, 18), trim, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-5, 1, 19), panel, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, 1, 19), panel, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-2, 2, 17), holo, Direction.NORTH);
        placeFacing(level, origin.offset(2, 2, 17), holo, Direction.NORTH);
        level.setBlock(origin.offset(0, 2, 17), ModBlocks.COMPOWDER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-1, 2, 17), dossierPad, Direction.NORTH);
        // Behind reception: agent consoles, chairs, planters & glowing WOOHP emblem totem
        placeFacing(level, origin.offset(-2, 1, 19), chair, Direction.NORTH);
        placeFacing(level, origin.offset(2, 1, 19), chair, Direction.NORTH);
        level.setBlock(origin.offset(-4, 1, 19), missionTerm, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(4, 1, 19), hackTerm, Direction.NORTH);
        level.setBlock(origin.offset(-6, 1, 17), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(6, 1, 17), planter, Block.UPDATE_CLIENTS);
        for (int dy = 1; dy <= 4; dy++) {
            level.setBlock(origin.offset(-1, dy, 20), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(1, dy, 20), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(0, dy, 20), (dy == 2 || dy == 3) ? logo : light, Block.UPDATE_CLIENTS);
        }

        // 6. South-West Corner: VIP Agent Lounge (dx = -20..-7, dz = 14..20)
        for (int dx = -20; dx <= -8; dx++) {
            if (dx >= -14 && dx <= -12) {
                continue; // Lounge entryway
            }
            level.setBlock(origin.offset(dx, 1, 14), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, 2, 14), glass, Block.UPDATE_CLIENTS);
        }
        // Lounge rug
        for (int dx = -18; dx <= -10; dx++) {
            for (int dz = 16; dz <= 19; dz++) {
                boolean inner = (dx >= -17 && dx <= -11 && dz >= 17 && dz <= 18);
                level.setBlock(origin.offset(dx, 1, dz), inner ? magentaCarpet : purpleCarpet, Block.UPDATE_CLIENTS);
            }
        }
        // Seating pods & coffee tables
        placeFacing(level, origin.offset(-17, 1, 19), chair, Direction.NORTH);
        placeFacing(level, origin.offset(-15, 1, 19), chair, Direction.NORTH);
        placeFacing(level, origin.offset(-13, 1, 19), chair, Direction.NORTH);
        placeFacing(level, origin.offset(-11, 1, 19), chair, Direction.NORTH);
        placeFacing(level, origin.offset(-19, 1, 17), chair, Direction.EAST);
        placeFacing(level, origin.offset(-19, 1, 18), chair, Direction.EAST);
        placeFacing(level, origin.offset(-9, 1, 17), chair, Direction.WEST);
        placeFacing(level, origin.offset(-9, 1, 18), chair, Direction.WEST);
        level.setBlock(origin.offset(-16, 1, 17), table, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-14, 1, 17), table, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-12, 1, 17), table, Block.UPDATE_CLIENTS);
        // Corner planters & lounge holo screen
        level.setBlock(origin.offset(-20, 1, 20), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-8, 1, 20), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-20, 1, 15), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-17, 1, 15), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(-10, 1, 15), holo, Direction.SOUTH);

        // 7. South-East Corner: Espresso & Briefing Cafe Lounge (dx = 7..20, dz = 14..20)
        for (int dx = 8; dx <= 20; dx++) {
            if (dx >= 12 && dx <= 14) {
                continue; // Cafe entryway
            }
            level.setBlock(origin.offset(dx, 1, 14), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, 2, 14), glass, Block.UPDATE_CLIENTS);
        }
        // Cafe rug
        for (int dx = 9; dx <= 17; dx++) {
            for (int dz = 16; dz <= 19; dz++) {
                level.setBlock(origin.offset(dx, 1, dz), (dx + dz) % 2 == 0 ? cyanCarpet : purpleCarpet, Block.UPDATE_CLIENTS);
            }
        }
        // Two conversation pods
        placeFacing(level, origin.offset(9, 1, 17), chair, Direction.EAST);
        level.setBlock(origin.offset(11, 1, 17), table, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(13, 1, 17), chair, Direction.WEST);
        placeFacing(level, origin.offset(9, 1, 19), chair, Direction.EAST);
        level.setBlock(origin.offset(11, 1, 19), table, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(13, 1, 19), chair, Direction.WEST);
        placeFacing(level, origin.offset(16, 1, 17), chair, Direction.NORTH);
        placeFacing(level, origin.offset(16, 1, 19), chair, Direction.NORTH);
        level.setBlock(origin.offset(16, 1, 18), table, Block.UPDATE_CLIENTS);
        // East wall WOOHP Refreshment Bar (proper WOOHP Beverage Bar & Silver Tea Service)
        for (int dz = 15; dz <= 19; dz++) {
            level.setBlock(origin.offset(20, 1, dz), dz == 17 ? logo : panel, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(20, 4, dz), light, Block.UPDATE_CLIENTS);
        }
        placeFacing(level, origin.offset(20, 2, 16), beverageBar, Direction.WEST);
        placeFacing(level, origin.offset(20, 2, 17), teaService, Direction.WEST);
        placeFacing(level, origin.offset(20, 2, 18), beverageBar, Direction.WEST);
        level.setBlock(origin.offset(20, 1, 20), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, 1, 20), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(18, 1, 15), holo, Direction.SOUTH);

        // 8. West Wing: Pneumatic Return / Departure Bay (dx = -20..-6, dz = 6..13)
        level.setBlock(origin.offset(-10, 0, 10), tubePad, Block.UPDATE_CLIENTS);
        for (int dy = 1; dy <= 5; dy++) {
            level.setBlock(origin.offset(-11, dy, 9), dy == 1 ? trim : tubeGlass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-9, dy, 9), dy == 1 ? trim : tubeGlass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-11, dy, 11), dy == 1 ? trim : tubeGlass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-9, dy, 11), dy == 1 ? trim : tubeGlass, Block.UPDATE_CLIENTS);
            if (dy >= 3) {
                level.setBlock(origin.offset(-10, dy, 9), tubeGlass, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(-10, dy, 11), tubeGlass, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(-11, dy, 10), tubeGlass, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(-9, dy, 10), tubeGlass, Block.UPDATE_CLIENTS);
            }
        }
        // Departure security scanners, schedule kiosks & waiting benches
        placeFacing(level, origin.offset(-7, 1, 8), scanner, Direction.EAST);
        placeFacing(level, origin.offset(-7, 1, 12), scanner, Direction.EAST);
        placeFacing(level, origin.offset(-13, 1, 8), holo, Direction.EAST);
        placeFacing(level, origin.offset(-13, 1, 12), holo, Direction.EAST);
        for (int dz = 8; dz <= 12; dz += 2) {
            placeFacing(level, origin.offset(-18, 1, dz), chair, Direction.EAST);
        }
        level.setBlock(origin.offset(-16, 1, 9), table, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-16, 1, 11), table, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-20, 1, 7), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-20, 1, 10), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-20, 1, 13), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-15, 1, 6), holo, Direction.SOUTH);

        // 9. East Wing: Illuminated Trophy & Gadget Gallery (dx = 6..20, dz = 6..13)
        BlockState[] showcaseItems = {
                ModBlocks.LASER_LIPSTICK.get().defaultBlockState(),
                ModBlocks.FREEZE_SPRAY.get().defaultBlockState(),
                ModBlocks.JETPACK_BACKPACK.get().defaultBlockState(),
                ModBlocks.WOOHP_LOGO_BLOCK.get().defaultBlockState(),
                ModBlocks.TRACKING_DEVICE.get().defaultBlockState(),
                ModBlocks.COMPOWDER.get().defaultBlockState()
        };
        int[][] trophyCoords = {
                {10, 7}, {10, 12},
                {15, 7}, {15, 12},
                {19, 8}, {19, 11}
        };
        for (int i = 0; i < trophyCoords.length; i++) {
            int tx = trophyCoords[i][0];
            int tz = trophyCoords[i][1];
            level.setBlock(origin.offset(tx, 1, tz), pedestal, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(tx, 2, tz), showcaseItems[i % showcaseItems.length], Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(tx, 3, tz), glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(tx, 4, tz), light, Block.UPDATE_CLIENTS);
        }
        placeFacing(level, origin.offset(7, 1, 7), holo, Direction.WEST);
        placeFacing(level, origin.offset(7, 1, 12), holo, Direction.WEST);
        placeFacing(level, origin.offset(12, 1, 9), chair, Direction.NORTH);
        placeFacing(level, origin.offset(12, 1, 10), chair, Direction.SOUTH);
        level.setBlock(origin.offset(20, 1, 6), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(20, 1, 13), planter, Block.UPDATE_CLIENTS);

        // 10. North-West Wing: Security Checkpoint & Intel Operations Alcove (dx = -20..-5, dz = -3..4)
        for (int dx = -20; dx <= -6; dx++) {
            if (dx >= -13 && dx <= -11) {
                continue; // Ops room entrance
            }
            level.setBlock(origin.offset(dx, 1, 4), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, 2, 4), glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, 3, 4), glass, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(-14, 1, 5), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-10, 1, 5), planter, Block.UPDATE_CLIENTS);
        // Operator console island inside NW booth
        for (int dx = -16; dx <= -8; dx++) {
            level.setBlock(origin.offset(dx, 1, 0), (dx == -12) ? logo : panel, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(-15, 1, 0), missionTerm, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-9, 1, 0), hackTerm, Direction.SOUTH);
        placeFacing(level, origin.offset(-13, 2, 0), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(-11, 2, 0), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(-15, 1, 2), chair, Direction.NORTH);
        placeFacing(level, origin.offset(-12, 1, 2), chair, Direction.NORTH);
        placeFacing(level, origin.offset(-9, 1, 2), chair, Direction.NORTH);
        // Server rack columns along the west wall (dx = -20, dz = -2..2)
        BlockState serverRack = ModBlocks.WOOHP_SERVER_RACK.get().defaultBlockState();
        for (int dz = -2; dz <= 2; dz += 2) {
            placeFacing(level, origin.offset(-20, 1, dz), serverRack, Direction.EAST);
            placeFacing(level, origin.offset(-20, 2, dz), serverRack, Direction.EAST);
            level.setBlock(origin.offset(-20, 3, dz), light, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-20, 4, dz), trim, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(-18, 1, -2), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-7, 1, -2), planter, Block.UPDATE_CLIENTS);

        // 11. North-East Wing: Holodeck Observation Lounge & Gear Showcase (dx = 5..20, dz = -3..4)
        for (int dx = 6; dx <= 20; dx++) {
            if (dx >= 11 && dx <= 13) {
                continue; // Observation lounge entrance
            }
            level.setBlock(origin.offset(dx, 1, 4), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, 2, 4), glass, Block.UPDATE_CLIENTS);
        }
        // Observation chairs facing the Holodeck glass wall (dz = -4)
        for (int dx = 8; dx <= 16; dx += 2) {
            placeFacing(level, origin.offset(dx, 1, -1), chair, Direction.NORTH);
        }
        level.setBlock(origin.offset(9, 1, 1), table, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(13, 1, 1), table, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(7, 1, -2), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(17, 1, -2), holo, Direction.SOUTH);
        // East wall illuminated gear display alcoves (dx = 20, dz = -2..2)
        for (int dz = -2; dz <= 2; dz += 2) {
            level.setBlock(origin.offset(20, 1, dz), pedestal, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(20, 2, dz), glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(20, 3, dz), light, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(19, 1, -3), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(19, 1, 3), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(10, 1, 5), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(14, 1, 5), planter, Block.UPDATE_CLIENTS);
    }

    private static void buildFloor0Holodeck(
            ServerLevel level,
            BlockPos origin,
            BlockState panel,
            BlockState trim,
            BlockState floor,
            BlockState glass,
            BlockState light,
            BlockState logo,
            BlockState tubeGlass
    ) {
        BlockState trainingFloor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState lamp = ModBlocks.WOOHP_CEILING_LAMP.get().defaultBlockState();
        BlockState labTable = ModBlocks.WOOHP_LAB_TABLE.get().defaultBlockState();
        BlockState holo = ModBlocks.WOOHP_HOLO_DISPLAY.get().defaultBlockState();
        BlockState scanner = ModBlocks.WOOHP_SECURITY_SCANNER.get().defaultBlockState();
        BlockState planter = ModBlocks.WOOHP_PLANTER.get().defaultBlockState();
        BlockState rail = ModBlocks.WOOHP_RAILING.get().defaultBlockState().setValue(WoohpWallDecorBlock.FACING, Direction.SOUTH);
        BlockState holoTarget = ModBlocks.WOOHP_HOLO_TARGET.get().defaultBlockState();
        BlockState laserEmitter = ModBlocks.WOOHP_LASER_EMITTER.get().defaultBlockState();
        BlockState pipeZ = ModBlocks.WOOHP_TUBE_PIPE.get().defaultBlockState().setValue(WoohpTubePipeBlock.AXIS, Direction.Axis.Z);
        BlockState air = Blocks.AIR.defaultBlockState();

        // 1. Zoned Holodeck Flooring (dy = 0, dx = -21..+21, dz = -21..-5)
        for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
            for (int dz = -HALF_SIZE + 1; dz <= -5; dz++) {
                boolean perimeter = (Math.abs(dx) == HALF_SIZE - 1 || dz == -HALF_SIZE + 1 || dz == -5);
                boolean centralRunway = Math.abs(dx) <= 2 && dz >= -16;
                BlockState tile = trainingFloor;
                if (perimeter) {
                    tile = trim;
                } else if (centralRunway) {
                    if (Math.abs(dx) == 2) {
                        tile = (dz % 2 == 0) ? light : trim;
                    } else {
                        tile = floor;
                    }
                } else if (dx <= -8 && dz <= -7 && dz >= -16) {
                    // West Laser-Grid Gauntlet grid inlay
                    tile = (Math.abs(dx) == 8 || dz == -7 || dz == -16) ? trim : trainingFloor;
                } else if (dx >= 8 && dz <= -7 && dz >= -16) {
                    // East Combat & Target Range inlay
                    tile = (Math.abs(dx) == 8 || dz == -7 || dz == -16) ? trim : trainingFloor;
                }
                level.setBlock(origin.offset(dx, 0, dz), tile, Block.UPDATE_CLIENTS);
            }
        }

        // 2. Ceiling Coffer Beams (dy = 6), Suspended Lamps (>= 1 per 4x4) & Overhead Pneumatic Tube (dy = 5)
        for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
            level.setBlock(origin.offset(dx, 6, -13), trim, Block.UPDATE_CLIENTS);
        }
        for (int dz = -HALF_SIZE + 1; dz <= -5; dz++) {
            for (int bx : new int[]{-13, -5, 5, 13}) {
                level.setBlock(origin.offset(bx, 6, dz), trim, Block.UPDATE_CLIENTS);
            }
        }
        for (int lx : new int[]{-17, -9, 0, 9, 17}) {
            for (int lz : new int[]{-17, -9}) {
                level.setBlock(origin.offset(lx, 6, lz), lamp, Block.UPDATE_CLIENTS);
            }
        }
        for (int dz = -5; dz >= -13; dz--) {
            level.setBlock(origin.offset(0, 5, dz), pipeZ, Block.UPDATE_CLIENTS);
        }

        // 3. Entry Security Gate & Training Control Console (keeps dz = -5..-6 clear for doorway)
        placeFacing(level, origin.offset(-3, 1, -6), scanner, Direction.EAST);
        placeFacing(level, origin.offset(3, 1, -6), scanner, Direction.WEST);
        level.setBlock(origin.offset(0, 1, -8), ModBlocks.TRAINING_CONSOLE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-1, 1, -8), labTable, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(1, 1, -8), labTable, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-1, 2, -8), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(1, 2, -8), holo, Direction.SOUTH);
        level.setBlock(origin.offset(-5, 1, -6), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, 1, -6), planter, Block.UPDATE_CLIENTS);

        // 4. North Elevated Parkour Catwalk Deck (dy = 3, dx = -16..+16, dz = -20..-18)
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -20; dz <= -18; dz++) {
                boolean edge = (dz == -18 || Math.abs(dx) == 16);
                BlockState deckBlock = edge ? trim : (dx % 4 == 0 ? light : glass);
                level.setBlock(origin.offset(dx, 3, dz), deckBlock, Block.UPDATE_CLIENTS);
                // Ensure 2-block walkable headroom above deck (dy = 4..5)
                level.setBlock(origin.offset(dx, 4, dz), air, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(dx, 5, dz), air, Block.UPDATE_CLIENTS);
            }
            // Safety railing along south edge (dz = -18, dy = 4) with openings at stair landings (dx = +-6) & jump pad (dx = -15..-14)
            boolean isOpening = Math.abs(dx) == 6 || (dx == -15 || dx == -14);
            if (!isOpening) {
                level.setBlock(origin.offset(dx, 4, -18), (Math.abs(dx) % 8 == 0) ? trim : rail, Block.UPDATE_CLIENTS);
            }
        }
        // Structural support pillars beneath the elevated catwalk
        for (int px : new int[]{-16, -8, 0, 8, 16}) {
            for (int dy = 1; dy <= 2; dy++) {
                level.setBlock(origin.offset(px, dy, -20), dy == 2 ? light : trim, Block.UPDATE_CLIENTS);
            }
        }
        // Center catwalk command emblem
        level.setBlock(origin.offset(0, 3, -19), logo, Block.UPDATE_CLIENTS);

        // 5. Two Symmetrical 1:1 Staircases up to Catwalk (dx = -6 and dx = +6, dz = -15..-17 -> top landing at dz = -18)
        BlockState northStair = ModBlocks.WOOHP_PANEL_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, Direction.NORTH)
                .setValue(StairBlock.HALF, Half.BOTTOM)
                .setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        for (int sx : new int[]{-6, 6}) {
            for (int step = 0; step < 3; step++) {
                int sy = 1 + step;
                int sz = -15 - step;
                level.setBlock(origin.offset(sx, sy, sz), northStair, Block.UPDATE_CLIENTS);
                // Carve 3 blocks of headroom above each ascending step (without touching ceiling slab at dy = 7)
                for (int h = 1; h <= 3; h++) {
                    if (sy + h <= 6) {
                        level.setBlock(origin.offset(sx, sy + h, sz), air, Block.UPDATE_CLIENTS);
                    }
                }
            }
            // Support block under top steps so no floating stairs
            level.setBlock(origin.offset(sx, 1, -16), panel, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(sx, 1, -17), panel, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(sx, 2, -17), trim, Block.UPDATE_CLIENTS);
        }

        // 6. West Wing: Live Security Laser-Grid Gauntlet & Parkour Jump Pad (dx = -19..-10, dz = -16..-8)
        int[] laserZs = {-9, -12, -15};
        for (int idx = 0; idx < laserZs.length; idx++) {
            int lz = laserZs[idx];
            int beamY = (idx == 1) ? 2 : 1;
            for (int dy = 1; dy <= 4; dy++) {
                level.setBlock(origin.offset(-19, dy, lz), dy == 4 ? light : trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(-10, dy, lz), dy == 4 ? light : trim, Block.UPDATE_CLIENTS);
            }
            // Live WOOHP Security Laser Emitters controlled by the Training Console!
            level.setBlock(origin.offset(-19, beamY, lz),
                    laserEmitter.setValue(WoohpLaserEmitterBlock.FACING, Direction.EAST)
                            .setValue(WoohpLaserEmitterBlock.ACTIVE, true),
                    Block.UPDATE_CLIENTS);
            if (idx == 2) {
                level.setBlock(origin.offset(-19, 3, lz),
                        laserEmitter.setValue(WoohpLaserEmitterBlock.FACING, Direction.EAST)
                                .setValue(WoohpLaserEmitterBlock.ACTIVE, true),
                        Block.UPDATE_CLIENTS);
            }
        }
        // Slime jump pad to launch directly onto the West catwalk
        for (int dx = -16; dx <= -13; dx++) {
            for (int dz = -17; dz <= -16; dz++) {
                boolean pad = (dx == -15 || dx == -14) && dz == -16;
                level.setBlock(origin.offset(dx, 0, dz), pad ? Blocks.SLIME_BLOCK.defaultBlockState() : trim, Block.UPDATE_CLIENTS);
            }
        }

        // 7. East Wing: Live Holographic Pop-Up Target Range & Tactical Combat Cover (dx = +9..+20, dz = -16..-7)
        for (int tz : new int[]{-15, -13, -11, -9, -7}) {
            level.setBlock(origin.offset(20, 1, tz), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(20, 2, tz), panel, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(20, 3, tz), light, Block.UPDATE_CLIENTS);
            placeFacing(level, origin.offset(19, 1, tz), holoTarget, Direction.WEST);
        }
        // Tactical L-shaped cover barriers with clear >= 2-block lanes around them
        for (int dx = 10; dx <= 12; dx++) {
            level.setBlock(origin.offset(dx, 1, -13), panel, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, 2, -13), dx == 11 ? glass : trim, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(10, 1, -12), trim, Block.UPDATE_CLIENTS);

        for (int dx = 14; dx <= 16; dx++) {
            level.setBlock(origin.offset(dx, 1, -9), panel, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, 2, -9), dx == 15 ? glass : trim, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(16, 1, -10), trim, Block.UPDATE_CLIENTS);
        // Central combat cover pillar
        for (int dy = 1; dy <= 3; dy++) {
            level.setBlock(origin.offset(0, dy, -13), dy == 3 ? light : trim, Block.UPDATE_CLIENTS);
        }
    }

    private static void buildFloor1(
            ServerLevel level,
            BlockPos origin,
            int f1,
            BlockState panel,
            BlockState trim,
            BlockState floor,
            BlockState glass,
            BlockState light,
            BlockState logo,
            BlockState tubeGlass
    ) {
        BlockState chair = ModBlocks.WOOHP_LOUNGE_CHAIR.get().defaultBlockState();
        BlockState table = ModBlocks.WOOHP_COFFEE_TABLE.get().defaultBlockState();
        BlockState holo = ModBlocks.WOOHP_HOLO_DISPLAY.get().defaultBlockState();
        BlockState planter = ModBlocks.WOOHP_PLANTER.get().defaultBlockState();
        BlockState scanner = ModBlocks.WOOHP_SECURITY_SCANNER.get().defaultBlockState();
        BlockState lamp = ModBlocks.WOOHP_CEILING_LAMP.get().defaultBlockState();
        BlockState serverRack = ModBlocks.WOOHP_SERVER_RACK.get().defaultBlockState();
        BlockState labTable = ModBlocks.WOOHP_LAB_TABLE.get().defaultBlockState();
        BlockState displayCase = ModBlocks.WOOHP_DISPLAY_CASE.get().defaultBlockState();
        BlockState pedestal = ModBlocks.TROPHY_PEDESTAL.get().defaultBlockState();
        BlockState workbench = ModBlocks.GADGET_WORKBENCH.get().defaultBlockState();
        BlockState woohpCraft = ModBlocks.WOOHP_CRAFTING_TABLE.get().defaultBlockState();
        BlockState hackTerm = ModBlocks.HACKING_TERMINAL.get().defaultBlockState();
        BlockState missionTerm = ModBlocks.MISSION_TERMINAL.get().defaultBlockState();
        BlockState railing = ModBlocks.WOOHP_RAILING.get().defaultBlockState();
        BlockState pipeX = ModBlocks.WOOHP_TUBE_PIPE.get().defaultBlockState().setValue(WoohpTubePipeBlock.AXIS, Direction.Axis.X);
        BlockState pipeZ = ModBlocks.WOOHP_TUBE_PIPE.get().defaultBlockState().setValue(WoohpTubePipeBlock.AXIS, Direction.Axis.Z);
        BlockState missionFloor = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState labFloor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState officeFloor = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BlockState trainingFloor = Blocks.SMOOTH_STONE.defaultBlockState();

        // 1. Zoned Flooring for all 4 wings + Illuminated Cross-Corridors
        for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
            for (int dz = -HALF_SIZE + 1; dz <= HALF_SIZE - 1; dz++) {
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    continue; // Central elevator shaft
                }
                BlockState tile = floor;
                boolean inNsCorridor = Math.abs(dx) <= 4;
                boolean inEwCorridor = Math.abs(dz) <= 3;

                if (inNsCorridor || inEwCorridor) {
                    if (Math.abs(dx) == 4 && Math.abs(dz) > 3) {
                        tile = trim;
                    } else if (Math.abs(dz) == 3 && Math.abs(dx) > 4) {
                        tile = trim;
                    } else if ((Math.abs(dx) == 2 && Math.abs(dz) % 2 == 0) || (Math.abs(dz) == 2 && Math.abs(dx) % 2 == 0)) {
                        tile = light;
                    }
                } else if (dx <= -6 && dz <= -5) {
                    // NW: Cyber & Hacking Lab
                    boolean border = (dx == -6 || dx == -21 || dz == -5 || dz == -21);
                    tile = border ? trim : ((dx + dz) % 6 == 0 ? light : missionFloor);
                } else if (dx <= -6 && dz >= 5) {
                    // SW: Gadget R&D Workshop
                    boolean border = (dx == -6 || dx == -21 || dz == 5 || dz == 21);
                    tile = border ? trim : labFloor;
                } else if (dx >= 6 && dz <= -5) {
                    // NE: Spy Suit Locker & Boutique
                    boolean border = (dx == 6 || dx == 21 || dz == -5 || dz == -21);
                    tile = border ? trim : officeFloor;
                } else if (dx >= 6 && dz >= 5) {
                    // SE: Mobility & Flight Test Bay
                    boolean border = (dx == 6 || dx == 21 || dz == 5 || dz == 21);
                    tile = border ? trim : ((dx == 12 || dz == 13) ? light : trainingFloor);
                }
                level.setBlock(origin.offset(dx, f1, dz), tile, Block.UPDATE_CLIENTS);
            }
        }

        // 2. Glass & Trim Partition Walls creating 4 distinct rooms (2-wide double doors on West Labs, wide 3-wide open archways elsewhere!)
        for (int dy = 1; dy <= 5; dy++) {
            // Vertical walls at x = -5 (West Lab double doors) and x = +5 (East Boutique/Mobility wide 3-wide open archways)
            for (int dz = -HALF_SIZE + 1; dz <= HALF_SIZE - 1; dz++) {
                if (Math.abs(dz) <= 4) {
                    continue; // East-West corridor opening
                }
                // West wall (x = -5): 2-wide sealed double doors at dz = -12..-11 and dz = +11..+12
                if (!((dz == -12 || dz == -11 || dz == 11 || dz == 12) && dy <= 2)) {
                    BlockState wWest = (dy == 1 || dy == 5) ? trim : ((Math.abs(dz) % 4 == 0) ? panel : glass);
                    level.setBlock(origin.offset(-5, f1 + dy, dz), wWest, Block.UPDATE_CLIENTS);
                }
                // East wall (x = +5): wide 3-wide x 3-tall open archways at dz = -13..-11 and dz = +11..+13
                if (!((Math.abs(dz - (-12)) <= 1 || Math.abs(dz - 12) <= 1) && dy <= 3)) {
                    BlockState wEast = ((Math.abs(dz - (-12)) <= 1 || Math.abs(dz - 12) <= 1) && dy == 4)
                            ? light
                            : ((dy == 1 || dy == 5) ? trim : ((Math.abs(dz) % 4 == 0) ? panel : glass));
                    level.setBlock(origin.offset(5, f1 + dy, dz), wEast, Block.UPDATE_CLIENTS);
                }
            }
            // Horizontal walls at z = -4 and z = +4: wide 3-wide x 3-tall open archways at dx = -14..-12 and dx = +12..+14 (no doors!)
            for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
                if (Math.abs(dx) <= 5) {
                    continue; // North-South corridor opening
                }
                if ((Math.abs(dx - (-13)) <= 1 || Math.abs(dx - 13) <= 1) && dy <= 3) {
                    continue; // wide open archway
                }
                BlockState w = ((Math.abs(dx - (-13)) <= 1 || Math.abs(dx - 13) <= 1) && dy == 4)
                        ? light
                        : ((dy == 1 || dy == 5) ? trim : ((Math.abs(dx) % 4 == 0) ? panel : glass));
                level.setBlock(origin.offset(dx, f1 + dy, -4), w, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(dx, f1 + dy, 4), w, Block.UPDATE_CLIENTS);
            }
        }
        placeDoubleDoor(level, origin.offset(-5, f1 + 1, -12), Direction.WEST, Direction.SOUTH);
        placeDoubleDoor(level, origin.offset(-5, f1 + 1, 11), Direction.WEST, Direction.SOUTH);

        // 2b. Double-Height Atrium Lightwells around Central Elevator (4 corner openings looking down into Floor 0 Lobby!)
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                for (int ax = 2; ax <= 3; ax++) {
                    for (int az = 2; az <= 3; az++) {
                        int px = sx * ax;
                        int pz = sz * az;
                        level.setBlock(origin.offset(px, f1, pz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        level.setBlock(origin.offset(px, f1 - 1, pz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
                // Sleek glass balustrades framing the outer edges of each lightwell on Floor 1
                Direction railFaceZ = sz > 0 ? Direction.NORTH : Direction.SOUTH;
                Direction railFaceX = sx > 0 ? Direction.WEST : Direction.EAST;
                level.setBlock(origin.offset(sx * 2, f1 + 1, sz * 4), railing.setValue(WoohpWallDecorBlock.FACING, railFaceZ), Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(sx * 3, f1 + 1, sz * 4), railing.setValue(WoohpWallDecorBlock.FACING, railFaceZ), Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(sx * 4, f1 + 1, sz * 2), railing.setValue(WoohpWallDecorBlock.FACING, railFaceX), Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(sx * 4, f1 + 1, sz * 3), railing.setValue(WoohpWallDecorBlock.FACING, railFaceX), Block.UPDATE_CLIENTS);
            }
        }

        // 3. Ceiling Coffer Beams (f1 + 6), Suspended Ceiling Lamps & Overhead Pneumatic Tubes (f1 + 5)
        int[] beamCoords = {-13, -5, 5, 13};
        for (int i = -HALF_SIZE + 1; i <= HALF_SIZE - 1; i++) {
            for (int bc : beamCoords) {
                if (Math.abs(i) > 1 || Math.abs(bc) > 1) {
                    level.setBlock(origin.offset(i, f1 + 6, bc), trim, Block.UPDATE_CLIENTS);
                    level.setBlock(origin.offset(bc, f1 + 6, i), trim, Block.UPDATE_CLIENTS);
                }
            }
        }
        int[] lampGrid = {-17, -9, 0, 9, 17};
        for (int lx : lampGrid) {
            for (int lz : lampGrid) {
                if (Math.abs(lx) <= 2 && Math.abs(lz) <= 2) {
                    continue;
                }
                level.setBlock(origin.offset(lx, f1 + 6, lz), lamp, Block.UPDATE_CLIENTS);
            }
        }
        for (int i = -18; i <= 18; i++) {
            if (Math.abs(i) > 1) {
                level.setBlock(origin.offset(i, f1 + 5, 0), pipeX, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(0, f1 + 5, i), pipeZ, Block.UPDATE_CLIENTS);
            }
        }

        // 4. Central Elevator Atrium & North/South Corridor Lounges (keeping lightwell edges clean)
        level.setBlock(origin.offset(-4, f1 + 1, -4), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(4, f1 + 1, -4), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-4, f1 + 1, 4), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(4, f1 + 1, 4), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-4, f1 + 1, -1), holo, Direction.EAST);
        placeFacing(level, origin.offset(4, f1 + 1, -1), holo, Direction.WEST);
        placeFacing(level, origin.offset(-4, f1 + 1, 1), holo, Direction.EAST);
        placeFacing(level, origin.offset(4, f1 + 1, 1), holo, Direction.WEST);
        // Corridor end window seating (North & South)
        level.setBlock(origin.offset(-3, f1 + 1, -20), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, f1 + 1, -20), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-2, f1 + 1, -19), chair, Direction.SOUTH);
        placeFacing(level, origin.offset(2, f1 + 1, -19), chair, Direction.SOUTH);
        level.setBlock(origin.offset(0, f1 + 1, -19), table, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(0, f1 + 1, -20), holo, Direction.SOUTH);

        level.setBlock(origin.offset(-3, f1 + 1, 20), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, f1 + 1, 20), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-2, f1 + 1, 19), chair, Direction.NORTH);
        placeFacing(level, origin.offset(2, f1 + 1, 19), chair, Direction.NORTH);
        level.setBlock(origin.offset(0, f1 + 1, 19), table, Block.UPDATE_CLIENTS);
        for (int dy = 1; dy <= 3; dy++) {
            level.setBlock(origin.offset(0, f1 + dy, 20), dy == 2 ? logo : light, Block.UPDATE_CLIENTS);
        }

        // 5. NORTH-WEST WING: Cyber Security & Hacking Lab (dx = -20..-6, dz = -20..-5)
        // North wall Mainframe Server Bank (dz = -20)
        for (int dx = -19; dx <= -7; dx++) {
            if (dx == -13) {
                for (int dy = 1; dy <= 4; dy++) {
                    level.setBlock(origin.offset(dx, f1 + dy, -20), dy == 2 ? logo : light, Block.UPDATE_CLIENTS);
                }
            } else if (dx % 2 != 0) {
                for (int dy = 1; dy <= 3; dy++) {
                    placeFacing(level, origin.offset(dx, f1 + dy, -20), serverRack, Direction.SOUTH);
                }
                level.setBlock(origin.offset(dx, f1 + 4, -20), light, Block.UPDATE_CLIENTS);
            } else {
                level.setBlock(origin.offset(dx, f1 + 1, -20), trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(dx, f1 + 2, -20), glass, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(dx, f1 + 3, -20), glass, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(dx, f1 + 4, -20), trim, Block.UPDATE_CLIENTS);
            }
        }
        // Two rows of Hacking Practice Workstations (dz = -15 and dz = -10)
        int[] hackRows = {-15, -10};
        for (int rz : hackRows) {
            for (int dx = -17; dx <= -9; dx++) {
                boolean isTerminal = (dx == -16 || dx == -13 || dx == -10);
                if (isTerminal) {
                    placeFacing(level, origin.offset(dx, f1 + 1, rz), hackTerm, Direction.SOUTH);
                } else {
                    level.setBlock(origin.offset(dx, f1 + 1, rz), labTable, Block.UPDATE_CLIENTS);
                }
                if (dx == -14 || dx == -12) {
                    placeFacing(level, origin.offset(dx, f1 + 2, rz), holo, Direction.SOUTH);
                }
            }
            placeFacing(level, origin.offset(-16, f1 + 1, rz + 2), chair, Direction.NORTH);
            placeFacing(level, origin.offset(-13, f1 + 1, rz + 2), chair, Direction.NORTH);
            placeFacing(level, origin.offset(-10, f1 + 1, rz + 2), chair, Direction.NORTH);
        }
        // West wall server racks & Mission Terminal
        for (int dz = -17; dz <= -7; dz += 2) {
            placeFacing(level, origin.offset(-20, f1 + 1, dz), serverRack, Direction.EAST);
            placeFacing(level, origin.offset(-20, f1 + 2, dz), serverRack, Direction.EAST);
            level.setBlock(origin.offset(-20, f1 + 3, dz), light, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(-20, f1 + 1, -12), missionTerm, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-7, f1 + 1, -6), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-19, f1 + 1, -6), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-7, f1 + 1, -18), scanner, Direction.WEST);

        // 6. SOUTH-WEST WING: Gadget R&D Workshop & Prototype Showcase (dx = -20..-6, dz = +5..+20)
        // Two long R&D Workbench Islands (dz = +9 and dz = +15) featuring the custom WOOHP Crafting Table!
        for (int dx = -17; dx <= -9; dx++) {
            BlockState benchState = (dx == -13) ? woohpCraft : ((dx % 2 != 0) ? workbench : labTable);
            level.setBlock(origin.offset(dx, f1 + 1, 9), benchState, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, f1 + 1, 15), benchState, Block.UPDATE_CLIENTS);
        }
        // Gadgets & holo-schematics on the lab islands
        level.setBlock(origin.offset(-16, f1 + 2, 9), ModBlocks.LASER_LIPSTICK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-14, f1 + 2, 9), holo, Direction.SOUTH);
        level.setBlock(origin.offset(-12, f1 + 2, 9), ModBlocks.COMPOWDER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-10, f1 + 2, 9), ModBlocks.FREEZE_SPRAY.get().defaultBlockState(), Block.UPDATE_CLIENTS);

        level.setBlock(origin.offset(-16, f1 + 2, 15), ModBlocks.JETPACK_BACKPACK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-14, f1 + 2, 15), holo, Direction.NORTH);
        level.setBlock(origin.offset(-12, f1 + 2, 15), ModBlocks.TRACKING_DEVICE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-10, f1 + 2, 15), Blocks.BREWING_STAND.defaultBlockState(), Block.UPDATE_CLIENTS);

        // Seating between islands
        placeFacing(level, origin.offset(-15, f1 + 1, 12), chair, Direction.NORTH);
        placeFacing(level, origin.offset(-13, f1 + 1, 12), chair, Direction.SOUTH);
        placeFacing(level, origin.offset(-11, f1 + 1, 12), chair, Direction.NORTH);
        // West wall Gadget Prototype Display Cases
        for (int dz = 7; dz <= 19; dz += 3) {
            level.setBlock(origin.offset(-20, f1 + 1, dz), pedestal, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-20, f1 + 2, dz), displayCase, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-20, f1 + 3, dz), light, Block.UPDATE_CLIENTS);
        }
        placeFacing(level, origin.offset(-20, f1 + 1, 12), serverRack, Direction.EAST);
        placeFacing(level, origin.offset(-20, f1 + 2, 12), serverRack, Direction.EAST);
        // South wall Lab Counter & Mission Terminal
        for (int dx = -17; dx <= -9; dx++) {
            level.setBlock(origin.offset(dx, f1 + 1, 20), dx == -13 ? missionTerm : labTable, Block.UPDATE_CLIENTS);
        }
        placeFacing(level, origin.offset(-15, f1 + 2, 20), holo, Direction.NORTH);
        placeFacing(level, origin.offset(-11, f1 + 2, 20), holo, Direction.NORTH);
        level.setBlock(origin.offset(-7, f1 + 1, 19), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-19, f1 + 1, 19), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-7, f1 + 1, 6), planter, Block.UPDATE_CLIENTS);

        // 7. NORTH-EAST WING: Spy Suit Boutique & Mini WOOHP Dressing Pods (dx = +6..+20, dz = -20..-5)
        // Runway carpet leading from corridor to the 3 Mini WOOHP Dressing Pods
        for (int dz = -16; dz <= -6; dz++) {
            level.setBlock(origin.offset(13, f1 + 1, dz), Blocks.MAGENTA_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(12, f1 + 1, dz), Blocks.PURPLE_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(14, f1 + 1, dz), Blocks.PURPLE_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        // 3 Mini WOOHP Dressing Pods (Sam = Green, Clover = Red, Alex = Yellow) facing South into the boutique
        int[] podXs = {9, 13, 17};
        WoohpDressingPodBlock.Suit[] podSuits = {
                WoohpDressingPodBlock.Suit.SAM,
                WoohpDressingPodBlock.Suit.CLOVER,
                WoohpDressingPodBlock.Suit.ALEX
        };
        BlockState[] spyCarpets = {
                Blocks.LIME_CARPET.defaultBlockState(),
                Blocks.RED_CARPET.defaultBlockState(),
                Blocks.YELLOW_CARPET.defaultBlockState()
        };
        for (int i = 0; i < podXs.length; i++) {
            int px = podXs[i];
            placeDressingPod(level, origin.offset(px, f1 + 1, -18), Direction.SOUTH, podSuits[i]);
            // Signature 3-wide color-coded welcome mat in front of each Dressing Pod
            for (int mx = px - 1; mx <= px + 1; mx++) {
                level.setBlock(origin.offset(mx, f1 + 1, -17), spyCarpets[i], Block.UPDATE_CLIENTS);
            }
        }
        // Illuminated boutique divider pillars & sleek overhead canopy bar framing the 3 Dressing Pods
        for (int pillarX : new int[]{7, 11, 15, 19}) {
            for (int dy = 1; dy <= 4; dy++) {
                BlockState col = (dy == 1 || dy == 4) ? trim : (dy == 2 ? light : tubeGlass);
                level.setBlock(origin.offset(pillarX, f1 + dy, -20), col, Block.UPDATE_CLIENTS);
            }
        }
        for (int hx = 7; hx <= 19; hx++) {
            BlockState header = (hx == 13) ? logo : ((hx == 9 || hx == 17) ? light : trim);
            level.setBlock(origin.offset(hx, f1 + 4, -18), header, Block.UPDATE_CLIENTS);
        }
        // West Vanity & Holo-Mirror Lounge Island
        level.setBlock(origin.offset(9, f1 + 1, -11), labTable, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(9, f1 + 1, -10), labTable, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(9, f1 + 2, -11), holo, Direction.EAST);
        placeFacing(level, origin.offset(7, f1 + 1, -11), chair, Direction.EAST);
        placeFacing(level, origin.offset(7, f1 + 1, -10), chair, Direction.EAST);

        // East Wall: Glam Gadget Vanity Wall (3x3x1, facing West into the boutique) flanked by accessory showcases
        placeVanityWall(level, origin.offset(20, f1 + 1, -11), Direction.WEST);
        placeFacing(level, origin.offset(17, f1 + 1, -11), chair, Direction.EAST);
        for (int dz : new int[]{-15, -7}) {
            level.setBlock(origin.offset(20, f1 + 1, dz), pedestal, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(20, f1 + 2, dz), displayCase, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(20, f1 + 3, dz), light, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(7, f1 + 1, -6), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(19, f1 + 1, -6), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(6, f1 + 1, -19), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(20, f1 + 1, -19), planter, Block.UPDATE_CLIENTS);

        // 8. SOUTH-EAST WING: Mobility, Suction Boots & Flight Test Bay (dx = +6..+20, dz = +5..+20)
        // Upgraded Iron Suction Boots Climbing Wall + Ceiling Overhang (east side)
        for (int dz = 7; dz <= 19; dz++) {
            for (int dy = 1; dy <= 5; dy++) {
                boolean isGuide = (dz == 7 || dz == 13 || dz == 19) && dy == 5;
                level.setBlock(origin.offset(19, f1 + dy, dz), isGuide ? light : Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            // Iron ceiling overhang for testing upside-down ceiling suction walking
            for (int dx = 16; dx <= 18; dx++) {
                level.setBlock(origin.offset(dx, f1 + 5, dz), Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        // Two glowing Hoverboard / Jetpack Flight Test Hoops (dz = +9 and dz = +16)
        int[] hoopZs = {9, 16};
        for (int hz : hoopZs) {
            for (int dy = 1; dy <= 5; dy++) {
                level.setBlock(origin.offset(10, f1 + dy, hz), dy == 1 || dy == 5 ? trim : light, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(14, f1 + dy, hz), dy == 1 || dy == 5 ? trim : light, Block.UPDATE_CLIENTS);
            }
            for (int dx = 11; dx <= 13; dx++) {
                level.setBlock(origin.offset(dx, f1 + 5, hz), dx == 12 ? logo : light, Block.UPDATE_CLIENTS);
            }
        }
        // Central Trampoline Boots Jump Pad & Hoverboard Launch Pad
        for (int dx = 11; dx <= 13; dx++) {
            for (int dz = 11; dz <= 14; dz++) {
                boolean center = (dx == 12 && (dz == 12 || dz == 13));
                level.setBlock(origin.offset(dx, f1, dz), center ? Blocks.SLIME_BLOCK.defaultBlockState() : trim, Block.UPDATE_CLIENTS);
            }
        }
        // West-side Mobility Bay Telemetry & Gear Prep Station
        placeFacing(level, origin.offset(7, f1 + 1, 7), scanner, Direction.EAST);
        placeFacing(level, origin.offset(7, f1 + 1, 18), scanner, Direction.EAST);
        for (int dz = 9; dz <= 15; dz += 2) {
            level.setBlock(origin.offset(7, f1 + 1, dz), labTable, Block.UPDATE_CLIENTS);
        }
        placeFacing(level, origin.offset(7, f1 + 2, 11), holo, Direction.EAST);
        placeFacing(level, origin.offset(7, f1 + 2, 13), holo, Direction.EAST);
        level.setBlock(origin.offset(7, f1 + 2, 9), ModBlocks.JETPACK_BACKPACK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(7, f1 + 2, 15), ModBlocks.COMPOWDER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        // South Telemetry Observation Corner
        placeFacing(level, origin.offset(9, f1 + 1, 19), chair, Direction.NORTH);
        placeFacing(level, origin.offset(11, f1 + 1, 19), chair, Direction.NORTH);
        level.setBlock(origin.offset(10, f1 + 1, 19), table, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(14, f1 + 1, 19), displayCase, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(16, f1 + 1, 19), displayCase, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(7, f1 + 1, 20), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(18, f1 + 1, 20), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(18, f1 + 1, 6), planter, Block.UPDATE_CLIENTS);
    }

    private static void buildFloor2(
            ServerLevel level,
            BlockPos origin,
            int f2,
            BlockState panel,
            BlockState trim,
            BlockState floor,
            BlockState glass,
            BlockState light,
            BlockState logo,
            BlockState tubeGlass
    ) {
        BlockState chair = ModBlocks.WOOHP_LOUNGE_CHAIR.get().defaultBlockState();
        BlockState table = ModBlocks.WOOHP_COFFEE_TABLE.get().defaultBlockState();
        BlockState holo = ModBlocks.WOOHP_HOLO_DISPLAY.get().defaultBlockState();
        BlockState planter = ModBlocks.WOOHP_PLANTER.get().defaultBlockState();
        BlockState scanner = ModBlocks.WOOHP_SECURITY_SCANNER.get().defaultBlockState();
        BlockState lamp = ModBlocks.WOOHP_CEILING_LAMP.get().defaultBlockState();
        BlockState serverRack = ModBlocks.WOOHP_SERVER_RACK.get().defaultBlockState();
        BlockState labTable = ModBlocks.WOOHP_LAB_TABLE.get().defaultBlockState();
        BlockState displayCase = ModBlocks.WOOHP_DISPLAY_CASE.get().defaultBlockState();
        BlockState pedestal = ModBlocks.TROPHY_PEDESTAL.get().defaultBlockState();
        BlockState missionTerm = ModBlocks.MISSION_TERMINAL.get().defaultBlockState();
        BlockState hackTerm = ModBlocks.HACKING_TERMINAL.get().defaultBlockState();
        BlockState sofa = ModBlocks.WOOHP_SOFA.get().defaultBlockState();
        BlockState worldMap = ModBlocks.WOOHP_WORLD_MAP.get().defaultBlockState();
        BlockState neonTrim = ModBlocks.WOOHP_NEON_TRIM.get().defaultBlockState();
        BlockState teaService = ModBlocks.WOOHP_TEA_SERVICE.get().defaultBlockState();
        BlockState beverageBar = ModBlocks.WOOHP_BEVERAGE_BAR.get().defaultBlockState();
        BlockState dossierPad = ModBlocks.WOOHP_DOSSIER_PAD.get().defaultBlockState();
        BlockState pipeX = ModBlocks.WOOHP_TUBE_PIPE.get().defaultBlockState().setValue(WoohpTubePipeBlock.AXIS, Direction.Axis.X);
        BlockState pipeZ = ModBlocks.WOOHP_TUBE_PIPE.get().defaultBlockState().setValue(WoohpTubePipeBlock.AXIS, Direction.Axis.Z);
        BlockState officeFloor = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BlockState missionFloor = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState secretFloor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState purpleCarpet = Blocks.PURPLE_CARPET.defaultBlockState();
        BlockState magentaCarpet = Blocks.MAGENTA_CARPET.defaultBlockState();
        BlockState bookshelf = Blocks.BOOKSHELF.defaultBlockState();

        // 1. Zoned Flooring for Central Executive Atrium, West Analyst Ops & East Conference/Archives
        for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
            for (int dz = -HALF_SIZE + 1; dz <= HALF_SIZE - 1; dz++) {
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    continue; // Central elevator shaft
                }
                BlockState tile = floor;
                if (dx <= -12) {
                    boolean border = (dx == -12 || dx == -21 || Math.abs(dz) == 21);
                    tile = border ? trim : ((dx + dz) % 6 == 0 ? light : missionFloor);
                } else if (dx >= 12) {
                    boolean border = (dx == 12 || dx == 21 || Math.abs(dz) == 21);
                    tile = border ? trim : (dz <= 0 ? officeFloor : secretFloor);
                } else if (Math.abs(dx) <= 10) {
                    if (dz <= -2) {
                        boolean border = (Math.abs(dx) == 10 || dz == -21 || dz == -2);
                        tile = border ? trim : officeFloor;
                    } else if (Math.abs(dx) <= 2) {
                        tile = (Math.abs(dx) == 2 && dz % 2 == 0) ? light : floor;
                    } else if (dz >= 9 && dz <= 20 && Math.abs(dx) <= 8) {
                        boolean border = (dz == 9 || dz == 20 || Math.abs(dx) == 8);
                        tile = border ? trim : officeFloor;
                    }
                }
                level.setBlock(origin.offset(dx, f2, dz), tile, Block.UPDATE_CLIENTS);
            }
        }

        // 2. Glass & Trim Partition Walls at dx = -11 and dx = +11 (1 paired 2-wide door north + 1 wide 3-wide open archway south per wing)
        for (int dy = 1; dy <= 5; dy++) {
            for (int dz = -HALF_SIZE + 1; dz <= HALF_SIZE - 1; dz++) {
                boolean isNorthDoor = (dz == -8 || dz == -7) && dy <= 2;
                boolean isSouthArch = (dz >= 7 && dz <= 9) && dy <= 3;
                if (isNorthDoor || isSouthArch) {
                    continue;
                }
                BlockState w = (dz >= 7 && dz <= 9 && dy == 4)
                        ? light
                        : ((dy == 1 || dy == 5) ? trim : ((Math.abs(dz) % 4 == 0) ? panel : glass));
                level.setBlock(origin.offset(-11, f2 + dy, dz), w, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(11, f2 + dy, dz), w, Block.UPDATE_CLIENTS);
            }
        }
        placeDoubleDoor(level, origin.offset(-11, f2 + 1, -8), Direction.WEST, Direction.SOUTH);
        placeDoubleDoor(level, origin.offset(11, f2 + 1, -8), Direction.EAST, Direction.SOUTH);

        // 3. Ceiling Coffer Beams (f2 + 6), Suspended Lamps (>= 1 per 4x4) & Overhead Pneumatic Tubes (f2 + 5)
        for (int i = -HALF_SIZE + 1; i <= HALF_SIZE - 1; i++) {
            for (int bc : new int[]{-13, -4, 4, 13}) {
                level.setBlock(origin.offset(i, f2 + 6, bc), trim, Block.UPDATE_CLIENTS);
            }
            for (int bx : new int[]{-11, -5, 5, 11}) {
                level.setBlock(origin.offset(bx, f2 + 6, i), trim, Block.UPDATE_CLIENTS);
            }
        }
        int[] lampGrid = {-17, -9, 0, 9, 17};
        for (int lx : lampGrid) {
            for (int lz : lampGrid) {
                if (Math.abs(lx) <= 2 && Math.abs(lz) <= 2) {
                    continue;
                }
                level.setBlock(origin.offset(lx, f2 + 6, lz), lamp, Block.UPDATE_CLIENTS);
            }
        }
        for (int i = -18; i <= 18; i++) {
            if (Math.abs(i) > 1) {
                level.setBlock(origin.offset(i, f2 + 5, 0), pipeX, Block.UPDATE_CLIENTS);
                if (i >= -15 && i <= 15) {
                    level.setBlock(origin.offset(0, f2 + 5, i), pipeZ, Block.UPDATE_CLIENTS);
                }
            }
        }

        // 4. Giant Curved Holographic World Map / Crime Hotspot Briefing Screen behind Jerry (dz = -20..-18, dx = -8..+8)
        for (int dx = -8; dx <= 8; dx++) {
            int screenZ = (Math.abs(dx) <= 4) ? -20 : (Math.abs(dx) <= 6 ? -19 : -18);
            level.setBlock(origin.offset(dx, f2 + 1, screenZ), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, f2 + 5, screenZ), Math.abs(dx) % 4 == 0 ? light : trim, Block.UPDATE_CLIENTS);
            for (int dy = f2 + 2; dy <= f2 + 4; dy++) {
                if (Math.abs(dx) == 8) {
                    level.setBlock(origin.offset(dx, dy, screenZ), trim, Block.UPDATE_CLIENTS);
                } else {
                    level.setBlock(origin.offset(dx, dy, screenZ), panel, Block.UPDATE_CLIENTS);
                    level.setBlock(origin.offset(dx, dy, screenZ + 1), worldMap.setValue(WoohpWallDecorBlock.FACING, Direction.SOUTH), Block.UPDATE_CLIENTS);
                }
            }
            if (Math.abs(dx) <= 7) {
                level.setBlock(origin.offset(dx, f2 + 5, screenZ + 1), neonTrim.setValue(WoohpWallDecorBlock.FACING, Direction.SOUTH), Block.UPDATE_CLIENTS);
            }
        }

        // 5. Jerry's Curved Executive Desk (z = -11, x = -4..+4) & Briefing Area
        for (int dx = -4; dx <= 4; dx++) {
            level.setBlock(origin.offset(dx, f2 + 1, -11), Math.abs(dx) == 4 ? trim : panel, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(0, f2 + 1, -11), logo, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-5, f2 + 1, -12), trim, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, f2 + 1, -12), trim, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-3, f2 + 2, -11), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(3, f2 + 2, -11), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(-2, f2 + 2, -11), dossierPad, Direction.SOUTH);
        placeFacing(level, origin.offset(2, f2 + 2, -11), teaService, Direction.SOUTH);
        level.setBlock(origin.offset(0, f2 + 2, -11), ModBlocks.COMPOWDER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        // Subtle carpet under Jerry's spawn at (0, f2 + 1, -13) without colliding with him
        for (int dx = -2; dx <= 2; dx++) {
            level.setBlock(origin.offset(dx, f2 + 1, -14), purpleCarpet, Block.UPDATE_CLIENTS);
        }

        // Flanking Mission Control Terminals & Security Scanners
        level.setBlock(origin.offset(-8, f2 + 1, -10), missionTerm, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, f2 + 1, -10), missionTerm, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-8, f2 + 2, -10), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(8, f2 + 2, -10), holo, Direction.SOUTH);
        level.setBlock(origin.offset(-9, f2 + 1, -15), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(9, f2 + 1, -15), planter, Block.UPDATE_CLIENTS);

        // Framed Briefing Area Rug, Sofa (explicit STRAIGHT shape, backrest South -> sits facing North) & Drop-Tube Halo
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -9; dz <= -6; dz++) {
                if (dx == 0 && dz == -8) {
                    continue; // keep floor WOOHP emblem visible
                }
                boolean inner = (Math.abs(dx) <= 3 && dz >= -8 && dz <= -7);
                level.setBlock(origin.offset(dx, f2 + 1, dz), inner ? magentaCarpet : purpleCarpet, Block.UPDATE_CLIENTS);
            }
        }
        level.setBlock(origin.offset(0, f2, -8), logo, Block.UPDATE_CLIENTS);
        for (int dx = -4; dx <= 4; dx++) {
            placeFacing(level, origin.offset(dx, f2 + 1, -5), sofa, Direction.NORTH);
        }
        level.setBlock(origin.offset(-5, f2 + 1, -5), trim, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, f2 + 1, -5), trim, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-2, f2 + 1, -7), table, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(2, f2 + 1, -7), table, Block.UPDATE_CLIENTS);
        // Overhead WOOHP Drop-Tube Halo above briefing area (f2 + 5)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -9; dz <= -5; dz++) {
                boolean ring = (Math.abs(dx) == 2 || dz == -9 || dz == -5);
                if (ring) {
                    boolean corner = (Math.abs(dx) == 2 && (dz == -9 || dz == -5));
                    level.setBlock(origin.offset(dx, f2 + 5, dz), corner ? light : tubeGlass, Block.UPDATE_CLIENTS);
                }
            }
        }

        // Elevator atrium accents
        level.setBlock(origin.offset(-3, f2 + 1, -3), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, f2 + 1, -3), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-3, f2 + 1, 3), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, f2 + 1, 3), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-4, f2 + 1, 0), scanner, Direction.EAST);
        placeFacing(level, origin.offset(4, f2 + 1, 0), scanner, Direction.WEST);

        // 6. South Central: Jerry's Tea Station, Filing Cabinets & Executive Lounge (dx = -8..+8, dz = +10..+20)
        for (int dx = -4; dx <= 4; dx++) {
            level.setBlock(origin.offset(dx, f2 + 1, 19), dx == 0 ? logo : panel, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, f2 + 4, 19), Math.abs(dx) % 2 == 0 ? light : trim, Block.UPDATE_CLIENTS);
        }
        placeFacing(level, origin.offset(-2, f2 + 2, 19), beverageBar, Direction.NORTH);
        placeFacing(level, origin.offset(0, f2 + 2, 19), teaService, Direction.NORTH);
        placeFacing(level, origin.offset(2, f2 + 2, 19), beverageBar, Direction.NORTH);
        // Bookshelves / Filing Cabinets flanking Tea Bar
        for (int side : new int[]{-1, 1}) {
            for (int off = 5; off <= 7; off++) {
                for (int dy = 1; dy <= 3; dy++) {
                    level.setBlock(origin.offset(side * off, f2 + dy, 20), dy == 3 ? trim : bookshelf, Block.UPDATE_CLIENTS);
                }
            }
            level.setBlock(origin.offset(side * 8, f2 + 1, 19), planter, Block.UPDATE_CLIENTS);
        }
        // Executive Lounge seating pods
        placeFacing(level, origin.offset(-6, f2 + 1, 12), chair, Direction.EAST);
        placeFacing(level, origin.offset(-6, f2 + 1, 14), chair, Direction.EAST);
        level.setBlock(origin.offset(-4, f2 + 1, 13), table, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(6, f2 + 1, 12), chair, Direction.WEST);
        placeFacing(level, origin.offset(6, f2 + 1, 14), chair, Direction.WEST);
        level.setBlock(origin.offset(4, f2 + 1, 13), table, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(0, f2 + 1, 13), pedestal, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(0, f2 + 2, 13), displayCase, Block.UPDATE_CLIENTS);

        // 7. WEST WING: Global Intel & Analyst Operations (dx = -20..-12, dz = -20..+20)
        // Two rows of Analyst Desks in North Half (dz = -16 and dz = -11)
        for (int rz : new int[]{-16, -11}) {
            for (int dx = -18; dx <= -13; dx++) {
                boolean term = (dx == -17 || dx == -14);
                if (term && rz == -11) {
                    placeFacing(level, origin.offset(dx, f2 + 1, rz), hackTerm, Direction.SOUTH);
                } else {
                    level.setBlock(origin.offset(dx, f2 + 1, rz), term ? missionTerm : labTable, Block.UPDATE_CLIENTS);
                }
                if (dx == -16 || dx == -13) {
                    placeFacing(level, origin.offset(dx, f2 + 2, rz), holo, Direction.SOUTH);
                }
            }
            placeFacing(level, origin.offset(-17, f2 + 1, rz + 2), chair, Direction.NORTH);
            placeFacing(level, origin.offset(-14, f2 + 1, rz + 2), chair, Direction.NORTH);
        }
        // West Wall Mainframe Server Bank
        for (int dz = -18; dz <= 18; dz += 3) {
            placeFacing(level, origin.offset(-20, f2 + 1, dz), serverRack, Direction.EAST);
            placeFacing(level, origin.offset(-20, f2 + 2, dz), serverRack, Direction.EAST);
            level.setBlock(origin.offset(-20, f2 + 3, dz), light, Block.UPDATE_CLIENTS);
        }
        // South Half: Tactical Holo-Map War Table (dx = -17..-14, dz = +10..+12)
        for (int dx = -17; dx <= -14; dx++) {
            for (int dz = 10; dz <= 12; dz++) {
                boolean center = (dx >= -16 && dx <= -15 && dz == 11);
                level.setBlock(origin.offset(dx, f2 + 1, dz), center ? light : trim, Block.UPDATE_CLIENTS);
                if (center) {
                    level.setBlock(origin.offset(dx, f2 + 2, dz), glass, Block.UPDATE_CLIENTS);
                }
            }
        }
        placeFacing(level, origin.offset(-16, f2 + 1, 8), chair, Direction.SOUTH);
        placeFacing(level, origin.offset(-15, f2 + 1, 8), chair, Direction.SOUTH);
        placeFacing(level, origin.offset(-16, f2 + 1, 14), chair, Direction.NORTH);
        placeFacing(level, origin.offset(-15, f2 + 1, 14), chair, Direction.NORTH);
        level.setBlock(origin.offset(-13, f2 + 1, 19), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-19, f2 + 1, 19), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-13, f2 + 1, -19), planter, Block.UPDATE_CLIENTS);

        // 8. EAST WING: Mission Briefing Conference Room & Secret Archives (dx = +12..+20, dz = -20..+20)
        // North Half: Executive Conference Table (dx = 15..16, dz = -15..-6) & Presentation Screen
        for (int dz = -15; dz <= -6; dz++) {
            level.setBlock(origin.offset(15, f2 + 1, dz), (dz == -11 || dz == -10) ? logo : labTable, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(16, f2 + 1, dz), (dz == -11 || dz == -10) ? logo : labTable, Block.UPDATE_CLIENTS);
        }
        placeFacing(level, origin.offset(15, f2 + 2, -11), holo, Direction.WEST);
        placeFacing(level, origin.offset(16, f2 + 2, -10), holo, Direction.EAST);
        for (int cz : new int[]{-14, -11, -7}) {
            placeFacing(level, origin.offset(13, f2 + 1, cz), chair, Direction.EAST);
            placeFacing(level, origin.offset(18, f2 + 1, cz), chair, Direction.WEST);
        }
        // North Presentation Wall (dz = -20, dx = 13..19)
        for (int dx = 13; dx <= 19; dx++) {
            level.setBlock(origin.offset(dx, f2 + 1, -20), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, f2 + 2, -20), (dx == 16) ? logo : glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, f2 + 3, -20), (dx % 2 == 0) ? light : glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, f2 + 4, -20), trim, Block.UPDATE_CLIENTS);
        }
        // South Half: WOOHP Top-Secret Archive & Artifact Library
        for (int dz = 4; dz <= 18; dz += 2) {
            for (int dy = 1; dy <= 3; dy++) {
                level.setBlock(origin.offset(20, f2 + dy, dz), dy == 3 ? light : bookshelf, Block.UPDATE_CLIENTS);
            }
        }
        for (int dx = 13; dx <= 19; dx++) {
            for (int dy = 1; dy <= 3; dy++) {
                level.setBlock(origin.offset(dx, f2 + dy, 20), (dx == 16 && dy == 2) ? logo : (dy == 3 ? trim : bookshelf), Block.UPDATE_CLIENTS);
            }
        }
        // Artifact Display Cases & Reading Lounge
        level.setBlock(origin.offset(14, f2 + 1, 11), pedestal, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(14, f2 + 2, 11), displayCase, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(18, f2 + 1, 11), pedestal, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(18, f2 + 2, 11), displayCase, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(15, f2 + 1, 15), chair, Direction.EAST);
        level.setBlock(origin.offset(16, f2 + 1, 15), table, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(17, f2 + 1, 15), chair, Direction.WEST);
        level.setBlock(origin.offset(13, f2 + 1, 19), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(19, f2 + 1, 19), planter, Block.UPDATE_CLIENTS);
    }

    private static void buildFloor3Roof(
            ServerLevel level,
            BlockPos origin,
            int roofY,
            BlockState panel,
            BlockState trim,
            BlockState floor,
            BlockState glass,
            BlockState light,
            BlockState logo,
            BlockState tubeGlass
    ) {
        BlockState purpleOval = Blocks.PURPLE_CONCRETE.defaultBlockState();
        BlockState magentaBody = Blocks.MAGENTA_CONCRETE.defaultBlockState();
        BlockState lavenderW = Blocks.MAGENTA_TERRACOTTA.defaultBlockState();
        BlockState antenna = Blocks.IRON_BARS.defaultBlockState();
        BlockState chair = ModBlocks.WOOHP_LOUNGE_CHAIR.get().defaultBlockState();
        BlockState table = ModBlocks.WOOHP_COFFEE_TABLE.get().defaultBlockState();
        BlockState holo = ModBlocks.WOOHP_HOLO_DISPLAY.get().defaultBlockState();
        BlockState planter = ModBlocks.WOOHP_PLANTER.get().defaultBlockState();
        BlockState scanner = ModBlocks.WOOHP_SECURITY_SCANNER.get().defaultBlockState();
        BlockState lamp = ModBlocks.WOOHP_CEILING_LAMP.get().defaultBlockState();
        BlockState serverRack = ModBlocks.WOOHP_SERVER_RACK.get().defaultBlockState();
        BlockState labTable = ModBlocks.WOOHP_LAB_TABLE.get().defaultBlockState();
        BlockState displayCase = ModBlocks.WOOHP_DISPLAY_CASE.get().defaultBlockState();
        BlockState pedestal = ModBlocks.TROPHY_PEDESTAL.get().defaultBlockState();
        BlockState missionTerm = ModBlocks.MISSION_TERMINAL.get().defaultBlockState();
        BlockState hackTerm = ModBlocks.HACKING_TERMINAL.get().defaultBlockState();
        BlockState railing = ModBlocks.WOOHP_RAILING.get().defaultBlockState();
        BlockState panelSlab = ModBlocks.WOOHP_PANEL_SLAB.get().defaultBlockState();
        BlockState trimSlab = ModBlocks.WOOHP_TRIM_SLAB.get().defaultBlockState();
        BlockState secretFloor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // 1. Sleek WOOHP Glass Balustrade Railing around main roof perimeter with glowing corner/interval posts
        for (int i = -HALF_SIZE; i <= HALF_SIZE; i++) {
            boolean post = (Math.abs(i) == HALF_SIZE || Math.abs(i) % 8 == 0);
            level.setBlock(origin.offset(i, roofY + 1, -HALF_SIZE), post ? trim : railing.setValue(WoohpWallDecorBlock.FACING, Direction.SOUTH), Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(i, roofY + 1, HALF_SIZE), post ? trim : railing.setValue(WoohpWallDecorBlock.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-HALF_SIZE, roofY + 1, i), post ? trim : railing.setValue(WoohpWallDecorBlock.FACING, Direction.EAST), Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(HALF_SIZE, roofY + 1, i), post ? trim : railing.setValue(WoohpWallDecorBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);
            if (post) {
                level.setBlock(origin.offset(i, roofY + 2, -HALF_SIZE), light, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(i, roofY + 2, HALF_SIZE), light, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(-HALF_SIZE, roofY + 2, i), light, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(HALF_SIZE, roofY + 2, i), light, Block.UPDATE_CLIENTS);
            }
        }

        // 2. Curved Deep-Indigo Side Wings (West: x=-22..-13, East: x=+13..+22) rising +3 with rounded corners
        for (int dy = 1; dy <= 3; dy++) {
            for (int dz = -18; dz <= 18; dz++) {
                int maxWingW = Math.abs(dz) > 14 ? 5 : (Math.abs(dz) > 10 ? 7 : 9);
                for (int w = 0; w < maxWingW; w++) {
                    int wxWest = -13 - w;
                    int wxEast = 13 + w;
                    boolean edge = (w == maxWingW - 1 || Math.abs(dz) == 18 || dy == 3);
                    if (edge) {
                        BlockState wingBlock = (dy == 3 && w > 0 && w < maxWingW - 1 && Math.abs(dz) < 18) ? floor : trim;
                        level.setBlock(origin.offset(wxWest, roofY + dy, dz), wingBlock, Block.UPDATE_CLIENTS);
                        level.setBlock(origin.offset(wxEast, roofY + dy, dz), wingBlock, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // Sleek illuminated stairways connecting Main Roof Plaza (y=roofY) up to East & West Wing Decks (y=roofY+3)
        BlockState eastStair = ModBlocks.WOOHP_PANEL_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, Direction.EAST)
                .setValue(StairBlock.HALF, Half.BOTTOM)
                .setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        BlockState westStair = ModBlocks.WOOHP_PANEL_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, Direction.WEST)
                .setValue(StairBlock.HALF, Half.BOTTOM)
                .setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        for (int step = 0; step < 3; step++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(origin.offset(11 + step, roofY + 1 + step, dz), eastStair, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(-11 - step, roofY + 1 + step, dz), westStair, Block.UPDATE_CLIENTS);
            }
            // Illuminated trim side rails
            level.setBlock(origin.offset(11 + step, roofY + 1 + step, -2), step == 1 ? light : trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(11 + step, roofY + 1 + step, 2), step == 1 ? light : trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-11 - step, roofY + 1 + step, -2), step == 1 ? light : trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-11 - step, roofY + 1 + step, 2), step == 1 ? light : trim, Block.UPDATE_CLIENTS);
        }

        // 3. East Wing Deck: Glowing Cyan Helipad ("H") + Parked WOOHP Spy Jet + Air Traffic Control
        int heliX = 17;
        int heliZ = 4;
        int heliY = roofY + 3;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq <= 18.5D) {
                    boolean isRing = distSq >= 12.0D;
                    boolean isH = (Math.abs(dx) == 2 && Math.abs(dz) <= 2) || (dz == 0 && Math.abs(dx) <= 2);
                    BlockState padBlock = isRing ? trim : (isH ? light : panel);
                    level.setBlock(origin.offset(heliX + dx, heliY, heliZ + dz), padBlock, Block.UPDATE_CLIENTS);
                }
            }
        }
        // Parked Sleek Futuristic WOOHP Spy Jet centered on the East Helipad (facing North)
        BlockState jetNose = ModBlocks.WOOHP_PANEL_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, Direction.SOUTH)
                .setValue(StairBlock.HALF, Half.BOTTOM);
        BlockState jetTail = ModBlocks.WOOHP_PANEL_STAIRS.get().defaultBlockState()
                .setValue(StairBlock.FACING, Direction.NORTH)
                .setValue(StairBlock.HALF, Half.BOTTOM);
        BlockState jetCanopy = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
        BlockState wingTip = Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.NORTH);

        level.setBlock(origin.offset(heliX, heliY + 1, heliZ - 4), panelSlab, Block.UPDATE_CLIENTS); // needle nose tip
        level.setBlock(origin.offset(heliX, heliY + 1, heliZ - 3), jetNose, Block.UPDATE_CLIENTS);   // sloped nose cone
        for (int dz = -2; dz <= 2; dz++) {
            level.setBlock(origin.offset(heliX, heliY + 1, heliZ + dz), trim, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(heliX, heliY + 2, heliZ - 1), jetCanopy, Block.UPDATE_CLIENTS); // tinted cockpit
        level.setBlock(origin.offset(heliX, heliY + 2, heliZ), jetCanopy, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(heliX, heliY + 2, heliZ + 1), magentaBody, Block.UPDATE_CLIENTS); // spine
        level.setBlock(origin.offset(heliX, heliY + 2, heliZ + 2), jetTail, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(heliX, heliY + 3, heliZ + 2), magentaBody, Block.UPDATE_CLIENTS); // vertical stabilizer
        level.setBlock(origin.offset(heliX, heliY + 3, heliZ + 3), trimSlab, Block.UPDATE_CLIENTS);
        // Swept delta wings, end-rod wingtip lasers & glowing twin thrusters
        for (int side : new int[]{-1, 1}) {
            level.setBlock(origin.offset(heliX + side, heliY + 1, heliZ - 1), panelSlab, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(heliX + side, heliY + 1, heliZ), magentaBody, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(heliX + side, heliY + 1, heliZ + 1), panel, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(heliX + side * 2, heliY + 1, heliZ + 1), magentaBody, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(heliX + side * 2, heliY + 1, heliZ + 2), trimSlab, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(heliX + side * 3, heliY + 1, heliZ + 2), trimSlab, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(heliX + side * 3, heliY + 1, heliZ + 1), wingTip, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(heliX + side, heliY + 1, heliZ + 2), light, Block.UPDATE_CLIENTS); // twin thrusters
        }
        // North-East Wing Deck: Air-Traffic Beacon & Maintenance Station
        for (int dy = 1; dy <= 4; dy++) {
            level.setBlock(origin.offset(17, heliY + dy, -13), dy == 4 ? light : trim, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(17, heliY + 5, -13), antenna, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(17, heliY + 6, -13), light, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(15, heliY + 1, -11), serverRack, Direction.SOUTH);
        level.setBlock(origin.offset(16, heliY + 1, -11), labTable, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(16, heliY + 2, -11), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(19, heliY + 1, -11), serverRack, Direction.SOUTH);
        level.setBlock(origin.offset(15, heliY + 1, -15), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(19, heliY + 1, -15), planter, Block.UPDATE_CLIENTS);
        // South-East Wing Deck: Pilot Ready Bench & Scanners
        placeFacing(level, origin.offset(15, heliY + 1, 12), scanner, Direction.NORTH);
        placeFacing(level, origin.offset(19, heliY + 1, 12), scanner, Direction.NORTH);
        placeFacing(level, origin.offset(15, heliY + 1, 14), chair, Direction.NORTH);
        level.setBlock(origin.offset(16, heliY + 1, 14), table, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(17, heliY + 1, 14), chair, Direction.NORTH);
        level.setBlock(origin.offset(15, heliY + 1, 16), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(17, heliY + 1, 16), planter, Block.UPDATE_CLIENTS);

        // 4. West Wing Deck: Jetpack / Hoverboard Sky Launchpad & Satellite Array
        int westY = roofY + 3;
        // Glowing launch runway (x = -18..-16, z = -4..+11)
        for (int dz = -4; dz <= 11; dz++) {
            level.setBlock(origin.offset(-18, westY, dz), dz % 2 == 0 ? light : trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-17, westY, dz), dz == 3 ? logo : panel, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-16, westY, dz), dz % 2 == 0 ? light : trim, Block.UPDATE_CLIENTS);
        }
        // Two illuminated Sky Launch Gate Arches at z = -2 and z = +8
        for (int gz : new int[]{-2, 8}) {
            for (int dy = 1; dy <= 4; dy++) {
                level.setBlock(origin.offset(-19, westY + dy, gz), dy == 1 || dy == 4 ? trim : light, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(-15, westY + dy, gz), dy == 1 || dy == 4 ? trim : light, Block.UPDATE_CLIENTS);
            }
            for (int dx = -18; dx <= -16; dx++) {
                level.setBlock(origin.offset(dx, westY + 4, gz), dx == -17 ? logo : light, Block.UPDATE_CLIENTS);
            }
        }
        // Launchpad prep racks
        level.setBlock(origin.offset(-20, westY + 1, 2), labTable, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-20, westY + 2, 2), ModBlocks.JETPACK_BACKPACK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-20, westY + 1, 4), displayCase, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-20, westY + 1, 6), holo, Direction.EAST);
        // North-West Wing Deck: WOOHP Satellite Dish & Radar Array
        for (int dx = -18; dx <= -16; dx++) {
            for (int dz = -14; dz <= -12; dz++) {
                level.setBlock(origin.offset(dx, westY + 1, dz), trim, Block.UPDATE_CLIENTS);
            }
        }
        level.setBlock(origin.offset(-17, westY + 2, -13), panel, Block.UPDATE_CLIENTS);
        for (int dx = -19; dx <= -15; dx++) {
            for (int dz = -15; dz <= -11; dz++) {
                if (Math.abs(dx + 17) + Math.abs(dz + 13) <= 3) {
                    int dishY = (Math.abs(dx + 17) <= 1 && Math.abs(dz + 13) <= 1) ? westY + 3 : westY + 4;
                    level.setBlock(origin.offset(dx, dishY, dz), dishY == westY + 3 ? light : panel, Block.UPDATE_CLIENTS);
                }
            }
        }
        level.setBlock(origin.offset(-17, westY + 4, -13), antenna, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-17, westY + 5, -13), antenna, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-17, westY + 6, -13), light, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-15, westY + 1, -10), serverRack, Direction.SOUTH);
        placeFacing(level, origin.offset(-19, westY + 1, -10), serverRack, Direction.SOUTH);
        // South-West Wing Deck: Sky Observation Seating
        placeFacing(level, origin.offset(-15, westY + 1, 14), chair, Direction.NORTH);
        level.setBlock(origin.offset(-16, westY + 1, 14), table, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-17, westY + 1, 14), chair, Direction.NORTH);
        level.setBlock(origin.offset(-15, westY + 1, 16), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-17, westY + 1, 16), planter, Block.UPDATE_CLIENTS);

        // 5. Tall Central Cyan "W" Crown Tower shell (x=-10..+10, z=-10..+10, height +11) with 4 Wide 3x3 Open Sky Archways
        int crownTop = roofY + 11;
        for (int dy = roofY + 1; dy <= crownTop; dy++) {
            for (int dx = -10; dx <= 10; dx++) {
                for (int dz = -10; dz <= 10; dz++) {
                    boolean outerX = Math.abs(dx) == 10;
                    boolean outerZ = Math.abs(dz) == 10;
                    if (outerX || outerZ) {
                        boolean isCorner = outerX && outerZ;
                        boolean isArchway = (dy <= roofY + 3)
                                && ((outerZ && Math.abs(dx) <= 1) || (outerX && Math.abs(dz) <= 1));
                        boolean isArchHeader = (dy == roofY + 4)
                                && ((outerZ && Math.abs(dx) <= 1) || (outerX && Math.abs(dz) <= 1));
                        boolean isArchPillar = (dy <= roofY + 4)
                                && ((outerZ && Math.abs(dx) == 2) || (outerX && Math.abs(dz) == 2));
                        boolean isWindowBand = (dy >= roofY + 2 && dy <= roofY + 5)
                                && ((outerZ && Math.abs(dx) <= 5) || (outerX && Math.abs(dz) <= 5));
                        if (isArchway) {
                            level.setBlock(origin.offset(dx, dy, dz), air, Block.UPDATE_CLIENTS);
                        } else if (isArchHeader) {
                            level.setBlock(origin.offset(dx, dy, dz), light, Block.UPDATE_CLIENTS);
                        } else if (isCorner || isArchPillar) {
                            level.setBlock(origin.offset(dx, dy, dz), trim, Block.UPDATE_CLIENTS);
                        } else if (isWindowBand) {
                            level.setBlock(origin.offset(dx, dy, dz), glass, Block.UPDATE_CLIENTS);
                        } else {
                            level.setBlock(origin.offset(dx, dy, dz), panel, Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }

        // 6. Central Crown Tower Interior: WOOHP Sky Command Atrium (dx = -9..+9, dz = -9..+9)
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    continue; // Central elevator pad
                }
                boolean walkway = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                boolean ring = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                BlockState tile = walkway ? floor : (ring ? light : secretFloor);
                level.setBlock(origin.offset(dx, roofY, dz), tile, Block.UPDATE_CLIENTS);
            }
        }
        // Crown Tower high ceiling beams & suspended lamps (y = crownTop - 1)
        for (int i = -9; i <= 9; i++) {
            level.setBlock(origin.offset(i, crownTop - 1, -4), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(i, crownTop - 1, 4), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-4, crownTop - 1, i), trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(4, crownTop - 1, i), trim, Block.UPDATE_CLIENTS);
        }
        for (int lx : new int[]{-7, 0, 7}) {
            for (int lz : new int[]{-7, 0, 7}) {
                level.setBlock(origin.offset(lx, crownTop - 1, lz), lamp, Block.UPDATE_CLIENTS);
            }
        }
        // Pneumatic elevator top glass canopy & glowing halo
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) == 1 && Math.abs(dz) == 1) {
                    for (int dy = 1; dy <= 4; dy++) {
                        level.setBlock(origin.offset(dx, roofY + dy, dz), dy == 4 ? trim : tubeGlass, Block.UPDATE_CLIENTS);
                    }
                } else {
                    level.setBlock(origin.offset(dx, roofY + 4, dz), (dx == 0 && dz == 0) ? logo : light, Block.UPDATE_CLIENTS);
                }
            }
        }
        // Security scanners flanking all 4 interior exits
        placeFacing(level, origin.offset(-2, roofY + 1, 9), scanner, Direction.NORTH);
        placeFacing(level, origin.offset(2, roofY + 1, 9), scanner, Direction.NORTH);
        placeFacing(level, origin.offset(-2, roofY + 1, -9), scanner, Direction.SOUTH);
        placeFacing(level, origin.offset(2, roofY + 1, -9), scanner, Direction.SOUTH);

        // Crown NW Quadrant: Flight Traffic Control Desk
        for (int dx = -8; dx <= -4; dx++) {
            level.setBlock(origin.offset(dx, roofY + 1, -5), dx == -6 ? missionTerm : labTable, Block.UPDATE_CLIENTS);
        }
        placeFacing(level, origin.offset(-7, roofY + 2, -5), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(-5, roofY + 2, -5), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(-7, roofY + 1, -7), chair, Direction.SOUTH);
        placeFacing(level, origin.offset(-5, roofY + 1, -7), chair, Direction.SOUTH);
        placeFacing(level, origin.offset(-9, roofY + 1, -8), serverRack, Direction.EAST);
        placeFacing(level, origin.offset(-9, roofY + 2, -8), serverRack, Direction.EAST);
        level.setBlock(origin.offset(-9, roofY + 1, -4), planter, Block.UPDATE_CLIENTS);

        // Crown NE Quadrant: Satellite & Comms Control
        for (int dx = 4; dx <= 8; dx++) {
            if (dx == 6) {
                placeFacing(level, origin.offset(dx, roofY + 1, -5), hackTerm, Direction.NORTH);
            } else {
                level.setBlock(origin.offset(dx, roofY + 1, -5), labTable, Block.UPDATE_CLIENTS);
            }
        }
        placeFacing(level, origin.offset(5, roofY + 2, -5), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(7, roofY + 2, -5), holo, Direction.SOUTH);
        placeFacing(level, origin.offset(5, roofY + 1, -7), chair, Direction.SOUTH);
        placeFacing(level, origin.offset(7, roofY + 1, -7), chair, Direction.SOUTH);
        placeFacing(level, origin.offset(9, roofY + 1, -8), serverRack, Direction.WEST);
        placeFacing(level, origin.offset(9, roofY + 2, -8), serverRack, Direction.WEST);
        level.setBlock(origin.offset(9, roofY + 1, -4), planter, Block.UPDATE_CLIENTS);

        // Crown SW Quadrant: VIP Sky Lounge
        for (int dx = -8; dx <= -5; dx++) {
            for (int dz = 5; dz <= 8; dz++) {
                level.setBlock(origin.offset(dx, roofY + 1, dz), (dx + dz) % 2 == 0 ? Blocks.MAGENTA_CARPET.defaultBlockState() : Blocks.PURPLE_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        placeFacing(level, origin.offset(-8, roofY + 1, 6), chair, Direction.EAST);
        placeFacing(level, origin.offset(-8, roofY + 1, 8), chair, Direction.EAST);
        level.setBlock(origin.offset(-6, roofY + 1, 7), table, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(-5, roofY + 1, 8), chair, Direction.NORTH);
        level.setBlock(origin.offset(-9, roofY + 1, 9), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-4, roofY + 1, 5), planter, Block.UPDATE_CLIENTS);

        // Crown SE Quadrant: Pilot Ready Room & Flight Gear Vault
        level.setBlock(origin.offset(8, roofY + 1, 5), pedestal, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, roofY + 2, 5), displayCase, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, roofY + 1, 7), pedestal, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, roofY + 2, 7), ModBlocks.JETPACK_BACKPACK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, roofY + 3, 7), glass, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, roofY + 1, 7), labTable, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, roofY + 2, 7), ModBlocks.COMPOWDER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(6, roofY + 1, 8), displayCase, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(9, roofY + 1, 9), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(4, roofY + 1, 5), planter, Block.UPDATE_CLIENTS);

        // 7. South Sky Terrace (dx = -11..+11, dz = +11..+21, y = roofY): Promenade & Rooftop Garden Lounges
        for (int dz = 11; dz <= 20; dz++) {
            level.setBlock(origin.offset(-2, roofY, dz), dz % 2 == 0 ? light : trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(2, roofY, dz), dz % 2 == 0 ? light : trim, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(0, roofY, 20), logo, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-3, roofY + 1, 20), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, roofY + 1, 20), planter, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(0, roofY + 1, 19), holo, Direction.NORTH);
        // Symmetric West & East Rooftop Garden Pergolas
        for (int side : new int[]{-1, 1}) {
            int cx = side * 7;
            // Pergola pillars & illuminated canopy frame
            for (int dy = 1; dy <= 4; dy++) {
                level.setBlock(origin.offset(cx - 2, roofY + dy, 13), trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(cx + 2, roofY + dy, 13), trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(cx - 2, roofY + dy, 19), trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(cx + 2, roofY + dy, 19), trim, Block.UPDATE_CLIENTS);
            }
            for (int dx = cx - 2; dx <= cx + 2; dx++) {
                for (int dz = 13; dz <= 19; dz++) {
                    boolean edge = (dx == cx - 2 || dx == cx + 2 || dz == 13 || dz == 19);
                    level.setBlock(origin.offset(dx, roofY + 4, dz), edge ? trim : (dz == 16 ? light : glass), Block.UPDATE_CLIENTS);
                }
            }
            placeFacing(level, origin.offset(cx - 1, roofY + 1, 15), chair, Direction.SOUTH);
            placeFacing(level, origin.offset(cx + 1, roofY + 1, 15), chair, Direction.SOUTH);
            level.setBlock(origin.offset(cx, roofY + 1, 16), table, Block.UPDATE_CLIENTS);
            placeFacing(level, origin.offset(cx - 1, roofY + 1, 17), chair, Direction.NORTH);
            placeFacing(level, origin.offset(cx + 1, roofY + 1, 17), chair, Direction.NORTH);
            level.setBlock(origin.offset(cx, roofY + 1, 20), planter, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(cx + side * 3, roofY + 1, 16), planter, Block.UPDATE_CLIENTS);
        }

        // 8. North Sky Deck (dx = -11..+11, dz = -21..-11, y = roofY): Solar Arrays & Comms Relay Towers
        for (int dz = -20; dz <= -11; dz++) {
            level.setBlock(origin.offset(-2, roofY, dz), dz % 2 == 0 ? light : trim, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(2, roofY, dz), dz % 2 == 0 ? light : trim, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(0, roofY, -19), logo, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-3, roofY + 1, -20), planter, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, roofY + 1, -20), planter, Block.UPDATE_CLIENTS);
        for (int side : new int[]{-1, 1}) {
            int cx = side * 7;
            // Energy conduit / solar banks
            for (int dx = cx - 2; dx <= cx + 2; dx++) {
                level.setBlock(origin.offset(dx, roofY + 1, -14), trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(dx, roofY + 2, -14), dx == cx ? light : glass, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(dx, roofY + 1, -18), trim, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(dx, roofY + 2, -18), dx == cx ? light : glass, Block.UPDATE_CLIENTS);
            }
            // Comms Relay Tower
            placeFacing(level, origin.offset(cx, roofY + 1, -16), serverRack, Direction.SOUTH);
            placeFacing(level, origin.offset(cx, roofY + 2, -16), serverRack, Direction.SOUTH);
            level.setBlock(origin.offset(cx, roofY + 3, -16), light, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(cx, roofY + 4, -16), antenna, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(cx, roofY + 5, -16), antenna, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(cx, roofY + 6, -16), light, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(cx + side * 3, roofY + 1, -16), planter, Block.UPDATE_CLIENTS);
        }

        // 9. Recessed glowing vertical cyan window strip down the South exterior facade (Floors 0-2)
        for (int dy = 1; dy <= roofY; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                boolean frame = (Math.abs(dx) == 4);
                level.setBlock(origin.offset(dx, dy, HALF_SIZE), frame ? trim : glass, Block.UPDATE_CLIENTS);
            }
        }

        // 10. Iconic Giant Glowing Cyan "W" Roof Crown (flat top of central tower, visible from above like the show!)
        String[] roofW = {
                "XXXXXXXXXXXXXXX",
                "XX....XXX....XX",
                "XX...XXXXX...XX",
                "XX..XXX.XXX..XX",
                "XX.XXX...XXX.XX",
                "XXXXX.....XXXXX",
                "XXXX.......XXXX",
                "XXX.........XXX",
                "XX...........XX"
        };
        for (int row = 0; row < roofW.length; row++) {
            String line = roofW[row];
            int dz = row - (roofW.length / 2);
            for (int col = 0; col < line.length(); col++) {
                int dx = col - (line.length() / 2);
                if (line.charAt(col) == 'X') {
                    level.setBlock(origin.offset(dx, crownTop, dz), light, Block.UPDATE_CLIENTS);
                    level.setBlock(origin.offset(dx, crownTop + 1, dz), trim, Block.UPDATE_CLIENTS);
                } else {
                    level.setBlock(origin.offset(dx, crownTop, dz), trim, Block.UPDATE_CLIENTS);
                }
            }
        }
        // Roof radio antennas
        for (int h = 1; h <= 5; h++) {
            level.setBlock(origin.offset(-3, crownTop + h, -2), antenna, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(3, crownTop + h, -2), antenna, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(-3, crownTop + 6, -2), light, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, crownTop + 6, -2), light, Block.UPDATE_CLIENTS);

        // 11. Iconic Purple Oval + Lavender "W" Facade Emblem on the South face of the upper tower
        int emblemCenterY = roofY + 8;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                double oval = (dx * dx) / 36.0D + (dy * dy) / 5.5D;
                if (oval <= 1.0D) {
                    level.setBlock(origin.offset(dx, emblemCenterY + dy, 11), purpleOval, Block.UPDATE_CLIENTS);
                }
            }
        }
        int[][] wBadge = {
                {-4, 1}, {-4, 0}, {-3, -1}, {-2, 0}, {-1, 1}, {0, 1}, {1, 1}, {2, 0}, {3, -1}, {4, 0}, {4, 1}
        };
        for (int[] pt : wBadge) {
            level.setBlock(origin.offset(pt[0], emblemCenterY + pt[1], 11), lavenderW, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(0, emblemCenterY, 11), logo, Block.UPDATE_CLIENTS);
    }

    private static void applyArchitecturalUpgrades(ServerLevel level, BlockPos origin, int floorHeight, int roofY) {
        int f1 = floorHeight;
        int f2 = floorHeight * 2;

        BlockState halo = ModBlocks.WOOHP_HALO_LIGHT.get().defaultBlockState();
        BlockState dropChute = ModBlocks.WOOHP_DROP_CHUTE.get().defaultBlockState();
        BlockState holoGlobe = ModBlocks.WOOHP_HOLO_GLOBE.get().defaultBlockState();
        BlockState smartGlass = ModBlocks.WOOHP_SMART_GLASS.get().defaultBlockState();
        BlockState wallScreen = ModBlocks.WOOHP_WALL_SCREEN.get().defaultBlockState();
        BlockState wallSign = ModBlocks.WOOHP_WALL_SIGN.get().defaultBlockState();
        BlockState camera = ModBlocks.WOOHP_SECURITY_CAMERA.get().defaultBlockState();
        BlockState gladis = ModBlocks.GLADIS_TERMINAL.get().defaultBlockState();
        BlockState messageChute = ModBlocks.WOOHP_MESSAGE_CHUTE.get().defaultBlockState();

        // --- FLOOR 0: ARRIVAL LOBBY & HOLODECK ---
        // Suspended halo chandeliers over main arrival corridor & double-height atrium
        level.setBlock(origin.offset(0, 5, 10), halo, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-8, 5, 10), halo, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, 5, 10), halo, Block.UPDATE_CLIENTS);

        // Iconic WOOHP Suction Drop Chute in Lobby (launches straight to Jerry's Briefing Area!)
        level.setBlock(origin.offset(0, 1, 7), dropChute, Block.UPDATE_CLIENTS);

        // Switchable Privacy Glass along Holodeck observation wall (z = -4)
        for (int dx = -12; dx <= -5; dx++) {
            for (int dy = 2; dy <= 4; dy++) {
                level.setBlock(origin.offset(dx, dy, -4), smartGlass, Block.UPDATE_CLIENTS);
            }
        }
        for (int dx = 5; dx <= 12; dx++) {
            for (int dy = 2; dy <= 4; dy++) {
                level.setBlock(origin.offset(dx, dy, -4), smartGlass, Block.UPDATE_CLIENTS);
            }
        }

        // Backlit Wing Signs & Panning Security Cameras in Lobby
        level.setBlock(origin.offset(0, 4, -3), wallSign.setValue(WoohpWallSignBlock.FACING, Direction.SOUTH).setValue(WoohpWallSignBlock.SIGN_TYPE, 2), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-3, 3, -3), wallSign.setValue(WoohpWallSignBlock.FACING, Direction.SOUTH).setValue(WoohpWallSignBlock.SIGN_TYPE, 0), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(3, 3, -3), wallSign.setValue(WoohpWallSignBlock.FACING, Direction.SOUTH).setValue(WoohpWallSignBlock.SIGN_TYPE, 0), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-14, 5, -3), camera.setValue(WoohpWallDecorBlock.FACING, Direction.SOUTH), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(14, 5, -3), camera.setValue(WoohpWallDecorBlock.FACING, Direction.SOUTH), Block.UPDATE_CLIENTS);

        // --- FLOOR 1: GADGET LAB & SUIT LOCKER ---
        // G.L.A.D.I.S. Gadget Dispenser & Recharge Pillars positioned cleanly outside the atrium lightwells
        placeFacing(level, origin.offset(4, f1 + 1, 5), gladis, Direction.WEST);
        placeFacing(level, origin.offset(-4, f1 + 1, 5), gladis, Direction.EAST);

        // Suspended Halo Chandeliers above the 4 atrium lightwells
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                level.setBlock(origin.offset(sx * 3, f1 + 5, sz * 3), halo, Block.UPDATE_CLIENTS);
            }
        }

        // Lab Wing Signs, Pneumatic Message Chutes, Visible Wall Monitors & Security Cameras
        level.setBlock(origin.offset(-4, f1 + 4, -12), wallSign.setValue(WoohpWallSignBlock.FACING, Direction.EAST).setValue(WoohpWallSignBlock.SIGN_TYPE, 1), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-4, f1 + 4, 12), wallSign.setValue(WoohpWallSignBlock.FACING, Direction.EAST).setValue(WoohpWallSignBlock.SIGN_TYPE, 1), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-4, f1 + 5, 0), camera.setValue(WoohpWallDecorBlock.FACING, Direction.EAST), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(4, f1 + 5, 0), camera.setValue(WoohpWallDecorBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-6, f1 + 2, -1), messageChute.setValue(WoohpWallDecorBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(6, f1 + 2, -1), messageChute.setValue(WoohpWallDecorBlock.FACING, Direction.EAST), Block.UPDATE_CLIENTS);

        // Visible Panoramic Animated Monitors on Cyber Lab South Partition Wall (facing North into the lab)
        for (int mx = -16; mx <= -14; mx++) {
            level.setBlock(origin.offset(mx, f1 + 3, -5), wallScreen.setValue(WoohpWallDecorBlock.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
        }

        // --- FLOOR 2: JERRY'S OFFICE & MISSION CONTROL ---
        // Halo Chandelier over Briefing Sofa & Suction Return Chute
        level.setBlock(origin.offset(0, f2 + 5, -7), halo, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(0, f2 + 1, -3), dropChute, Block.UPDATE_CLIENTS);

        // Executive Office Wall Sign above doorway & Panoramic Intel Screens on East/West Wing Walls
        level.setBlock(origin.offset(0, f2 + 4, 4), wallSign.setValue(WoohpWallSignBlock.FACING, Direction.NORTH).setValue(WoohpWallSignBlock.SIGN_TYPE, 3), Block.UPDATE_CLIENTS);
        for (int mz = -16; mz <= -14; mz++) {
            level.setBlock(origin.offset(-12, f2 + 3, mz), wallScreen.setValue(WoohpWallDecorBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(12, f2 + 3, mz), wallScreen.setValue(WoohpWallDecorBlock.FACING, Direction.EAST), Block.UPDATE_CLIENTS);
        }

        // 3D Rotating Holographic World Globe in West War Room & East Conference Room
        level.setBlock(origin.offset(-16, f2 + 1, 0), holoGlobe, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(16, f2 + 1, 0), holoGlobe, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-10, f2 + 5, 0), camera.setValue(WoohpWallDecorBlock.FACING, Direction.EAST), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(10, f2 + 5, 0), camera.setValue(WoohpWallDecorBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);

        // --- ROOF & SKY COMMAND ATRIUM ---
        level.setBlock(origin.offset(0, roofY + 1, -6), holoGlobe, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(0, roofY + 5, 0), halo, Block.UPDATE_CLIENTS);

        // Auto-populate all WOOHP Display Cases across the entire HQ (including Sub-Level B1!) with floating spinning gadgets
        ItemStack[] showcaseGadgets = {
                new ItemStack(ModItems.COMPOWDER.get()),
                new ItemStack(ModItems.LASER_LIPSTICK.get()),
                new ItemStack(ModItems.FREEZE_SPRAY.get()),
                new ItemStack(ModItems.JETPACK.get()),
                new ItemStack(ModItems.HOVERBOARD.get()),
                new ItemStack(ModItems.X_RAY_GLASSES.get()),
                new ItemStack(ModItems.GRAPPLING_HOOK.get()),
                new ItemStack(ModItems.BINOCULARS.get())
        };
        int gadgetIdx = 0;
        for (int dy = SUB_LEVEL_Y - FLOOR_0_Y + 1; dy <= roofY + 4; dy++) {
            for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
                for (int dz = -HALF_SIZE + 1; dz <= HALF_SIZE - 1; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (level.getBlockState(p).is(ModBlocks.WOOHP_DISPLAY_CASE.get())
                            && level.getBlockEntity(p) instanceof WoohpDisplayCaseBlockEntity caseBe
                            && caseBe.getDisplayItem().isEmpty()) {
                        caseBe.setDisplayItem(showcaseGadgets[gadgetIdx % showcaseGadgets.length].copy());
                        gadgetIdx++;
                    }
                }
            }
        }
    }

    private static void buildSubLevelB1(
            ServerLevel level,
            BlockPos origin,
            int subDy,
            BlockState panel,
            BlockState trim,
            BlockState floor,
            BlockState glass,
            BlockState light,
            BlockState logo,
            BlockState tubeGlass,
            BlockState tubePad
    ) {
        BlockState darkFloor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState blackFloor = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BlockState forceField = ModBlocks.WOOHP_FORCE_FIELD.get().defaultBlockState().setValue(WoohpForceFieldBlock.ACTIVE, true);
        BlockState lamp = ModBlocks.WOOHP_CEILING_LAMP.get().defaultBlockState();
        BlockState halo = ModBlocks.WOOHP_HALO_LIGHT.get().defaultBlockState();
        BlockState hackTerm = ModBlocks.HACKING_TERMINAL.get().defaultBlockState();
        BlockState labTable = ModBlocks.WOOHP_LAB_TABLE.get().defaultBlockState();
        BlockState chair = ModBlocks.WOOHP_LOUNGE_CHAIR.get().defaultBlockState();
        BlockState displayCase = ModBlocks.WOOHP_DISPLAY_CASE.get().defaultBlockState();
        BlockState pedestal = ModBlocks.TROPHY_PEDESTAL.get().defaultBlockState();
        BlockState camera = ModBlocks.WOOHP_SECURITY_CAMERA.get().defaultBlockState();
        BlockState wallScreen = ModBlocks.WOOHP_WALL_SCREEN.get().defaultBlockState();
        BlockState woohpCraft = ModBlocks.WOOHP_CRAFTING_TABLE.get().defaultBlockState();
        BlockState pipeX = ModBlocks.WOOHP_TUBE_PIPE.get().defaultBlockState().setValue(WoohpTubePipeBlock.AXIS, Direction.Axis.X);
        BlockState pipeZ = ModBlocks.WOOHP_TUBE_PIPE.get().defaultBlockState().setValue(WoohpTubePipeBlock.AXIS, Direction.Axis.Z);
        BlockState air = Blocks.AIR.defaultBlockState();

        // 1. Sub-Level B1 Floor (dy = subDy = -8) & Clear Interior (dy = -7 .. -2, radius 16 inside lower shaft)
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                    continue; // Central elevator shaft
                }
                boolean walkway = Math.abs(dx) <= 2 || Math.abs(dz) <= 2;
                BlockState tile = walkway
                        ? ((Math.abs(dx) == 2 || Math.abs(dz) == 2) && (dx + dz) % 2 == 0 ? light : floor)
                        : (dx < 0 ? blackFloor : darkFloor);
                fastSet(level, origin.offset(dx, subDy, dz), tile);
                for (int h = 1; h <= 5; h++) {
                    fastSet(level, origin.offset(dx, subDy + h, dz), air);
                }
                // Ceiling slab at dy = subDy + 6 (-2)
                if (Math.abs(dx) % 8 == 0 || Math.abs(dz) % 8 == 0) {
                    fastSet(level, origin.offset(dx, subDy + 6, dz), trim);
                } else {
                    fastSet(level, origin.offset(dx, subDy + 6, dz), panel);
                }
            }
        }
        // Ceiling lamps & overhead pneumatic pipes
        for (int lx : new int[]{-11, -5, 5, 11}) {
            for (int lz : new int[]{-11, -5, 5, 11}) {
                level.setBlock(origin.offset(lx, subDy + 5, lz), lamp, Block.UPDATE_CLIENTS);
            }
        }
        level.setBlock(origin.offset(0, subDy + 5, -5), halo, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(0, subDy + 5, 5), halo, Block.UPDATE_CLIENTS);
        for (int i = -14; i <= 14; i++) {
            if (Math.abs(i) > 1) {
                level.setBlock(origin.offset(i, subDy + 4, 0), pipeX, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(0, subDy + 4, i), pipeZ, Block.UPDATE_CLIENTS);
            }
        }

        // 2. WEST WING (dx = -16..-5): WOOHP Villain Containment Vault (3 Force-Field Cells!)
        int[] cellZs = {-12, -5, 8};
        for (int cz : cellZs) {
            // Back/side armored containment walls (4x4 cell)
            for (int dy = 1; dy <= 4; dy++) {
                for (int dz = cz - 2; dz <= cz + 2; dz++) {
                    level.setBlock(origin.offset(-15, subDy + dy, dz), (dy == 1 || dy == 4) ? trim : panel, Block.UPDATE_CLIENTS);
                }
                for (int dx = -14; dx <= -10; dx++) {
                    level.setBlock(origin.offset(dx, subDy + dy, cz - 2), trim, Block.UPDATE_CLIENTS);
                    level.setBlock(origin.offset(dx, subDy + dy, cz + 2), trim, Block.UPDATE_CLIENTS);
                }
                // Front toggleable Force-Field energy barrier (dx = -10, dz = cz-1..cz+1, dy = 1..3)!
                if (dy <= 3) {
                    for (int dz = cz - 1; dz <= cz + 1; dz++) {
                        level.setBlock(origin.offset(-10, subDy + dy, dz), forceField, Block.UPDATE_CLIENTS);
                    }
                } else {
                    for (int dz = cz - 1; dz <= cz + 1; dz++) {
                        level.setBlock(origin.offset(-10, subDy + dy, dz), light, Block.UPDATE_CLIENTS);
                    }
                }
            }
            // Containment cell glowing floor pad & prisoner bench
            level.setBlock(origin.offset(-13, subDy, cz), light, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-14, subDy + 1, cz), trim, Block.UPDATE_CLIENTS);
        }
        // Security Warden Desk facing the Containment Cells
        for (int dz = -2; dz <= 2; dz++) {
            if (dz == 0) {
                placeFacing(level, origin.offset(-6, subDy + 1, dz), hackTerm, Direction.WEST);
            } else {
                level.setBlock(origin.offset(-6, subDy + 1, dz), labTable, Block.UPDATE_CLIENTS);
            }
        }
        placeFacing(level, origin.offset(-4, subDy + 1, 0), chair, Direction.WEST);
        level.setBlock(origin.offset(-10, subDy + 5, 0), camera.setValue(WoohpWallDecorBlock.FACING, Direction.EAST), Block.UPDATE_CLIENTS);

        // 3. EAST WING (dx = +5..+16): Underground Spy Vehicle & Submarine Maintenance Bay
        for (int dx = 6; dx <= 15; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
                boolean bayBorder = (dx == 6 || dx == 15 || Math.abs(dz) == 11);
                if (bayBorder) {
                    level.setBlock(origin.offset(dx, subDy, dz), (dx + dz) % 2 == 0 ? light : trim, Block.UPDATE_CLIENTS);
                }
            }
        }
        // Docked Spy Mini-Sub / Hover-Pod cradle in the East Bay (dx = 9..13, dz = -3..+3)
        for (int dz = -3; dz <= 3; dz++) {
            level.setBlock(origin.offset(11, subDy + 1, dz), trim, Block.UPDATE_CLIENTS);
            if (Math.abs(dz) <= 1) {
                level.setBlock(origin.offset(11, subDy + 2, dz), glass, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(10, subDy + 1, dz), Blocks.MAGENTA_CONCRETE.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(12, subDy + 1, dz), Blocks.MAGENTA_CONCRETE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        level.setBlock(origin.offset(11, subDy + 1, -4), light, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(11, subDy + 1, 4), light, Block.UPDATE_CLIENTS);
        // Vehicle Bay Repair & Crafting Station + Telemetry Wall Screens
        level.setBlock(origin.offset(14, subDy + 1, -13), woohpCraft, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(12, subDy + 1, -13), labTable, Block.UPDATE_CLIENTS);
        placeFacing(level, origin.offset(10, subDy + 1, -13), hackTerm, Direction.SOUTH);
        for (int dx = 8; dx <= 14; dx += 2) {
            level.setBlock(origin.offset(dx, subDy + 3, -15), wallScreen.setValue(WoohpWallDecorBlock.FACING, Direction.SOUTH), Block.UPDATE_CLIENTS);
        }

        // 4. SOUTH-CENTER (dz = +6..+14): WOOHP High-Security Artifact Vault & Power Core
        for (int dy = 1; dy <= 5; dy++) {
            level.setBlock(origin.offset(0, subDy + dy, 12), dy % 2 == 0 ? light : tubeGlass, Block.UPDATE_CLIENTS);
        }
        for (int dx : new int[]{-3, 3}) {
            level.setBlock(origin.offset(dx, subDy + 1, 12), pedestal, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, subDy + 2, 12), displayCase, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(dx, subDy + 3, 12), light, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(0, subDy, 10), logo, Block.UPDATE_CLIENTS);
    }

    private static void buildDistantSkyline(ServerLevel level, BlockPos origin, BlockState light) {
        BlockState towerDark = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState towerGlass = Blocks.TINTED_GLASS.defaultBlockState();
        BlockState accentPurple = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
        BlockState accentCyan = Blocks.CYAN_STAINED_GLASS.defaultBlockState();

        // 6 distant futuristic Beverly Hills skyline silhouette towers around the void horizon
        // {centerX, centerZ, halfWidth, baseYOffset, topYOffset, accentType}
        int[][] towers = {
                {-64, -46, 5, -24, 34, 0},
                {62, -52, 6, -24, 40, 1},
                {70, 28, 5, -24, 28, 0},
                {-68, 38, 6, -24, 36, 1},
                {16, -72, 5, -24, 44, 0},
                {-22, 74, 5, -24, 32, 1}
        };

        for (int[] t : towers) {
            int cx = t[0];
            int cz = t[1];
            int hw = t[2];
            int minY = t[3];
            int maxY = t[4];
            BlockState accent = (t[5] == 0) ? accentCyan : accentPurple;

            for (int dy = minY; dy <= maxY; dy++) {
                boolean isFloorBand = (dy % 5 == 0);
                boolean isRoof = (dy == maxY);
                for (int dx = -hw; dx <= hw; dx++) {
                    for (int dz = -hw; dz <= hw; dz++) {
                        boolean outer = (Math.abs(dx) == hw || Math.abs(dz) == hw);
                        if (!outer && !isRoof) {
                            continue; // Hollow silhouette for minimal block count!
                        }
                        BlockPos p = origin.offset(cx + dx, dy, cz + dz);
                        if (isRoof) {
                            fastSet(level, p, (Math.abs(dx) == hw || Math.abs(dz) == hw) ? light : towerDark);
                        } else if (Math.abs(dx) == hw && Math.abs(dz) == hw) {
                            fastSet(level, p, towerDark);
                        } else if (isFloorBand && ((dx + dz) & 1) == 0) {
                            fastSet(level, p, accent);
                        } else if ((dy % 5 == 2 || dy % 5 == 3) && ((dx + dz + dy) % 7 == 0)) {
                            fastSet(level, p, light);
                        } else {
                            fastSet(level, p, (dy % 2 == 0) ? towerDark : towerGlass);
                        }
                    }
                }
            }
            // Spire beacon on top of each skyline tower
            for (int s = 1; s <= 6; s++) {
                fastSet(level, origin.offset(cx, maxY + s, cz), s == 6 ? light : Blocks.IRON_BARS.defaultBlockState());
            }
        }
    }

    private static void fastSet(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }

    private static void placeFacing(ServerLevel level, BlockPos pos, BlockState state, Direction facing) {
        level.setBlock(pos, state.setValue(WoohpDirectionalDecorBlock.FACING, facing), Block.UPDATE_CLIENTS);
    }

    private static void placeDoor(ServerLevel level, BlockPos bottomPos, Direction facing) {
        BlockState lower = ModBlocks.WOOHP_SLIDING_DOOR.get().defaultBlockState()
                .setValue(WoohpSlidingDoorBlock.FACING, facing)
                .setValue(WoohpSlidingDoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(WoohpSlidingDoorBlock.OPEN, false);
        BlockState upper = lower.setValue(WoohpSlidingDoorBlock.HALF, DoubleBlockHalf.UPPER);
        level.setBlock(bottomPos, lower, Block.UPDATE_CLIENTS);
        level.setBlock(bottomPos.above(), upper, Block.UPDATE_CLIENTS);
    }

    private static void placeDoubleDoor(ServerLevel level, BlockPos firstBottomPos, Direction facing, Direction offsetDir) {
        placeDoor(level, firstBottomPos, facing);
        placeDoor(level, firstBottomPos.relative(offsetDir), facing);
    }

    private static void placeDressingPod(ServerLevel level, BlockPos controllerPos, Direction facing, WoohpDressingPodBlock.Suit suit) {
        BlockState base = ModBlocks.WOOHP_DRESSING_POD.get().defaultBlockState()
                .setValue(WoohpDressingPodBlock.FACING, facing)
                .setValue(WoohpDressingPodBlock.SUIT, suit);
        for (int part = 0; part < 27; part++) {
            BlockPos cell = GlamMultiblockBlock.cellPos(controllerPos, facing, part);
            level.setBlock(cell, base.setValue(WoohpDressingPodBlock.PART, part), Block.UPDATE_CLIENTS);
        }
    }

    private static void placeVanityWall(ServerLevel level, BlockPos controllerPos, Direction facing) {
        BlockState base = ModBlocks.GLAM_VANITY_WALL.get().defaultBlockState()
                .setValue(GlamVanityWallBlock.FACING, facing);
        for (int part = 0; part < 9; part++) {
            BlockPos cell = GlamMultiblockBlock.cellPos(controllerPos, facing, part);
            level.setBlock(cell, base.setValue(GlamVanityWallBlock.PART, part), Block.UPDATE_CLIENTS);
        }
    }

    public static void ensureJerrySpawned(ServerLevel level, BlockPos pos) {
        List<JerryEntity> existing = level.getEntitiesOfClass(JerryEntity.class, new AABB(pos).inflate(16.0D));
        if (!existing.isEmpty()) {
            return;
        }
        JerryEntity jerry = ModEntities.JERRY.get().spawn(level, pos, MobSpawnType.COMMAND);
        if (jerry != null) {
            jerry.setCustomNameVisible(true);
            jerry.setCustomName(Component.literal("Jerry"));
            jerry.setInvulnerable(true);
            jerry.setYRot(0.0F);
            jerry.setYHeadRot(0.0F);
        }
    }

    public static void ensureWoohpStaffSpawned(ServerLevel level, BlockPos origin) {
        int sub = SUB_LEVEL_Y - FLOOR_0_Y;
        int f1 = FLOOR_1_Y - FLOOR_0_Y;
        int f2 = FLOOR_2_Y - FLOOR_0_Y;
        int roof = ROOF_Y - FLOOR_0_Y;

        spawnStaffIfAbsent(level, origin.offset(-4, sub + 1, 2), WoohpStaffEntity.ROLE_AGENT, 2, "WOOHP Vault Warden");
        spawnStaffIfAbsent(level, origin.offset(0, 1, 13), WoohpStaffEntity.ROLE_AGENT, 3, "WOOHP Agent");
        spawnStaffIfAbsent(level, origin.offset(-6, 1, -2), WoohpStaffEntity.ROLE_AGENT, 2, "WOOHP Security");
        spawnStaffIfAbsent(level, origin.offset(-12, f1 + 1, 12), WoohpStaffEntity.ROLE_SCIENTIST, 3, "WOOHP Scientist");
        spawnStaffIfAbsent(level, origin.offset(10, f1 + 1, -10), WoohpStaffEntity.ROLE_SCIENTIST, 3, "WOOHP Lab Tech");
        spawnStaffIfAbsent(level, origin.offset(-15, f2 + 1, -2), WoohpStaffEntity.ROLE_ANALYST, 2, "WOOHP Analyst");
        spawnStaffIfAbsent(level, origin.offset(2, roof + 1, -4), WoohpStaffEntity.ROLE_ANALYST, 2, "WOOHP Flight Control");
    }

    private static void spawnStaffIfAbsent(ServerLevel level, BlockPos pos, int role, int patrolRadius, String title) {
        List<WoohpStaffEntity> existing = level.getEntitiesOfClass(WoohpStaffEntity.class, new AABB(pos).inflate(4.5D));
        if (!existing.isEmpty()) {
            return;
        }
        WoohpStaffEntity staff = ModEntities.WOOHP_STAFF.get().spawn(level, pos, MobSpawnType.COMMAND);
        if (staff != null) {
            staff.configureStation(role, pos, patrolRadius, title);
        }
    }
}
