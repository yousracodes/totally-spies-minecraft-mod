package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import com.totallyspies.entity.JerryEntity;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Optional;

public final class WoohpHeadquartersBuilder {
    public static final BlockPos HQ_ORIGIN = new BlockPos(0, 64, 0);
    public static final int FLOOR_0_Y = 64;
    public static final int FLOOR_1_Y = 71;
    public static final int FLOOR_2_Y = 78;
    public static final int ROOF_Y = 85;
    public static final BlockPos ARRIVAL_POS = new BlockPos(0, FLOOR_0_Y + 1, 10);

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

        // Clear building volume and build structural shell for 3 floors
        for (int dy = 0; dy <= totalHeight + 14; dy++) {
            for (int dx = -HALF_SIZE; dx <= HALF_SIZE; dx++) {
                for (int dz = -HALF_SIZE; dz <= HALF_SIZE; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (dy > totalHeight) {
                        level.setBlock(p, air, Block.UPDATE_CLIENTS);
                        continue;
                    }

                    boolean isOuterX = Math.abs(dx) == HALF_SIZE;
                    boolean isOuterZ = Math.abs(dz) == HALF_SIZE;
                    boolean isFloorSlab = (dy == 0 || dy == floorHeight || dy == floorHeight * 2 || dy == totalHeight);

                    if (isFloorSlab) {
                        if (isOuterX || isOuterZ) {
                            level.setBlock(p, trim, Block.UPDATE_CLIENTS);
                        } else if (dy == totalHeight) {
                            // Roof plaza with light grid
                            boolean grid = (Math.abs(dx) % 6 == 0 || Math.abs(dz) % 6 == 0);
                            level.setBlock(p, grid ? panel : floor, Block.UPDATE_CLIENTS);
                        } else {
                            // Interior floors with sleek light strips along corridors
                            boolean strip = (Math.abs(dx) == 6 || Math.abs(dz) == 6) && (Math.abs(dx) <= 18 && Math.abs(dz) <= 18);
                            level.setBlock(p, strip ? light : floor, Block.UPDATE_CLIENTS);
                        }
                    } else if (isOuterX || isOuterZ) {
                        int localY = dy % floorHeight;
                        boolean isCornerPillar = (Math.abs(dx) >= HALF_SIZE - 1 && Math.abs(dz) >= HALF_SIZE - 1)
                                || (isOuterX && Math.abs(dz) % 8 == 0)
                                || (isOuterZ && Math.abs(dx) % 8 == 0);
                        if (isCornerPillar) {
                            level.setBlock(p, trim, Block.UPDATE_CLIENTS);
                        } else if (localY >= 2 && localY <= 5) {
                            level.setBlock(p, glass, Block.UPDATE_CLIENTS);
                        } else if (localY == 6) {
                            level.setBlock(p, trim, Block.UPDATE_CLIENTS);
                        } else {
                            level.setBlock(p, panel, Block.UPDATE_CLIENTS);
                        }
                    } else {
                        level.setBlock(p, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // Build central glowing Pneumatic Elevator Tube (3x3 ring around x=0, z=0)
        for (int dy = 0; dy <= totalHeight; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    boolean isCenter = (dx == 0 && dz == 0);
                    boolean isCorner = (Math.abs(dx) == 1 && Math.abs(dz) == 1);
                    boolean isFloorLevel = (dy == 0 || dy == floorHeight || dy == floorHeight * 2 || dy == totalHeight);
                    int localY = dy % floorHeight;

                    if (isCenter) {
                        level.setBlock(p, isFloorLevel ? tubePad : air, Block.UPDATE_CLIENTS);
                    } else if (isCorner) {
                        level.setBlock(p, isFloorLevel ? trim : tubeGlass, Block.UPDATE_CLIENTS);
                    } else if (!isFloorLevel && localY >= 3) {
                        level.setBlock(p, tubeGlass, Block.UPDATE_CLIENTS);
                    } else if (isFloorLevel) {
                        level.setBlock(p, trim, Block.UPDATE_CLIENTS);
                    } else {
                        level.setBlock(p, air, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // ==================== FLOOR 0: ARRIVAL LOBBY & TRAINING HOLODECK ====================
        // Partition wall separating Lobby (south) from Training Holodeck (north) at z = -4
        for (int dx = -HALF_SIZE + 1; dx <= HALF_SIZE - 1; dx++) {
            for (int dy = 1; dy < floorHeight; dy++) {
                if (Math.abs(dx) <= 1 && dy <= 2) {
                    continue; // doorway into holodeck
                }
                BlockState wallState = (dy == 1 || dy == floorHeight - 1) ? trim : (Math.abs(dx) > 4 && dy >= 2 && dy <= 4 ? glass : panel);
                level.setBlock(origin.offset(dx, dy, -4), wallState, Block.UPDATE_CLIENTS);
            }
        }
        placeDoor(level, origin.offset(0, 1, -4), Direction.NORTH);

        // Arrival landing pad (south of tube)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 8; dz <= 12; dz++) {
                boolean centerLogo = (dx == 0 && dz == 10);
                boolean ring = (Math.abs(dx) == 2 || dz == 8 || dz == 12);
                level.setBlock(origin.offset(dx, 0, dz), centerLogo ? logo : (ring ? trim : light), Block.UPDATE_CLIENTS);
            }
        }

        // Return Tube Pad on West Lobby
        level.setBlock(origin.offset(-10, 0, 10), tubePad, Block.UPDATE_CLIENTS);
        for (int dy = 1; dy <= 5; dy++) {
            level.setBlock(origin.offset(-11, dy, 9), tubeGlass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-9, dy, 9), tubeGlass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-11, dy, 11), tubeGlass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-9, dy, 11), tubeGlass, Block.UPDATE_CLIENTS);
        }

        // Trophy Pedestals on East Lobby
        for (int dz = 6; dz <= 14; dz += 4) {
            level.setBlock(origin.offset(12, 1, dz), ModBlocks.TROPHY_PEDESTAL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(16, 1, dz), ModBlocks.TROPHY_PEDESTAL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        // Training Holodeck (North of z = -4): Console + cover pillars for combat & parkour
        level.setBlock(origin.offset(0, 1, -7), ModBlocks.TRAINING_CONSOLE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        int[][] holoPillars = {{-8, -11}, {8, -11}, {-12, -16}, {12, -16}, {0, -16}};
        for (int[] p : holoPillars) {
            for (int dy = 1; dy <= 3; dy++) {
                level.setBlock(origin.offset(p[0], dy, p[1]), dy == 3 ? light : trim, Block.UPDATE_CLIENTS);
            }
        }

        // ==================== FLOOR 1: GADGET LAB & SUIT LOCKER ====================
        int f1 = floorHeight;
        // West Wing: Gadget Lab workbenches & hacking practice stations
        for (int dz = -8; dz <= 8; dz += 4) {
            level.setBlock(origin.offset(-14, f1 + 1, dz), ModBlocks.GADGET_WORKBENCH.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(-10, f1 + 1, -12), ModBlocks.HACKING_TERMINAL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-6, f1 + 1, -12), ModBlocks.HACKING_TERMINAL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-10, f1 + 1, 12), ModBlocks.MISSION_TERMINAL.get().defaultBlockState(), Block.UPDATE_CLIENTS);

        // East Wing: Suit Locker & Mobility Bay
        level.setBlock(origin.offset(12, f1 + 1, -10), ModBlocks.SUIT_WARDROBE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(14, f1 + 1, -10), ModBlocks.SUIT_WARDROBE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(16, f1 + 1, -10), ModBlocks.SUIT_WARDROBE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        // Smooth metal Suction Boots practice wall
        for (int dz = 4; dz <= 14; dz++) {
            for (int dy = 1; dy <= 5; dy++) {
                level.setBlock(origin.offset(16, f1 + dy, dz), dy == 5 ? light : Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        // ==================== FLOOR 2: JERRY'S OFFICE & MISSION CONTROL ====================
        int f2 = floorHeight * 2;
        // Jerry's curved executive desk (z = -11, x = -4..+4)
        for (int dx = -4; dx <= 4; dx++) {
            level.setBlock(origin.offset(dx, f2 + 1, -11), Math.abs(dx) == 4 ? trim : panel, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(0, f2 + 1, -11), logo, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-5, f2 + 1, -12), trim, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(5, f2 + 1, -12), trim, Block.UPDATE_CLIENTS);

        // Mission Control Terminals flanking Jerry's desk
        level.setBlock(origin.offset(-8, f2 + 1, -9), ModBlocks.MISSION_TERMINAL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, f2 + 1, -9), ModBlocks.MISSION_TERMINAL.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(-8, f2 + 2, -9), light, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(8, f2 + 2, -9), light, Block.UPDATE_CLIENTS);

        // Briefing Sofa facing Jerry's desk (z = -5, x = -4..+4)
        BlockState sofa = Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        for (int dx = -4; dx <= 4; dx++) {
            level.setBlock(origin.offset(dx, f2 + 1, -5), sofa, Block.UPDATE_CLIENTS);
        }

        // Floor emblem in front of Jerry
        level.setBlock(origin.offset(0, f2, -8), logo, Block.UPDATE_CLIENTS);

        // ==================== FLOOR 3 / ROOF: ICONIC SHOW SKYSCRAPER CROWN ====================
        int roofY = totalHeight;
        BlockState purpleOval = Blocks.PURPLE_CONCRETE.defaultBlockState();
        BlockState lavenderW = Blocks.MAGENTA_TERRACOTTA.defaultBlockState();
        BlockState antenna = Blocks.IRON_BARS.defaultBlockState();

        // Safety glass railing around main roof perimeter
        for (int i = -HALF_SIZE; i <= HALF_SIZE; i++) {
            level.setBlock(origin.offset(i, roofY + 1, -HALF_SIZE), glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(i, roofY + 1, HALF_SIZE), glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(-HALF_SIZE, roofY + 1, i), glass, Block.UPDATE_CLIENTS);
            level.setBlock(origin.offset(HALF_SIZE, roofY + 1, i), glass, Block.UPDATE_CLIENTS);
        }

        // 1. Curved Deep-Indigo Side Wings (West: x=-22..-13, East: x=+13..+22) rising slightly with rounded corners
        for (int dy = 1; dy <= 3; dy++) {
            for (int dz = -18; dz <= 18; dz++) {
                // Rounded outer edge taper near north/south ends
                int maxWingW = Math.abs(dz) > 14 ? 5 : (Math.abs(dz) > 10 ? 7 : 9);
                for (int w = 0; w < maxWingW; w++) {
                    int wxWest = -13 - w;
                    int wxEast = 13 + w;
                    boolean edge = (w == maxWingW - 1 || Math.abs(dz) == 18 || dy == 3);
                    if (edge) {
                        level.setBlock(origin.offset(wxWest, roofY + dy, dz), trim, Block.UPDATE_CLIENTS);
                        level.setBlock(origin.offset(wxEast, roofY + dy, dz), trim, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 2. Glowing Cyan Helipad ("H") on the East curved wing roof (centered at x=+17, z=+4, y=roofY+3)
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

        // 3. Tall Central Cyan "W" Crown Tower rising above the roof (x=-10..+10, z=-10..+10, height +12)
        int crownTop = roofY + 11;
        for (int dy = roofY + 1; dy <= crownTop; dy++) {
            for (int dx = -10; dx <= 10; dx++) {
                for (int dz = -10; dz <= 10; dz++) {
                    boolean outerX = Math.abs(dx) == 10;
                    boolean outerZ = Math.abs(dz) == 10;
                    if (outerX || outerZ) {
                        boolean isCorner = outerX && outerZ;
                        boolean isFrontAtrium = (dz == 10 && Math.abs(dx) <= 3 && dy <= roofY + 5);
                        if (isCorner) {
                            level.setBlock(origin.offset(dx, dy, dz), trim, Block.UPDATE_CLIENTS);
                        } else if (isFrontAtrium) {
                            level.setBlock(origin.offset(dx, dy, dz), glass, Block.UPDATE_CLIENTS);
                        } else {
                            level.setBlock(origin.offset(dx, dy, dz), panel, Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }

        // Recessed glowing vertical cyan window strip down the South exterior facade (Floors 0-2)
        for (int dy = 1; dy <= roofY; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                boolean frame = (Math.abs(dx) == 4);
                level.setBlock(origin.offset(dx, dy, HALF_SIZE), frame ? trim : glass, Block.UPDATE_CLIENTS);
            }
        }

        // 4. Iconic Giant Glowing Cyan "W" Roof Crown (flat top of central tower, visible from above like the show!)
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

        // 5. Iconic Purple Oval + Lavender "W" Facade Emblem on the South face of the upper tower
        int emblemCenterY = roofY + 8;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                double oval = (dx * dx) / 36.0D + (dy * dy) / 5.5D;
                if (oval <= 1.0D) {
                    level.setBlock(origin.offset(dx, emblemCenterY + dy, 11), purpleOval, Block.UPDATE_CLIENTS);
                }
            }
        }
        // Lavender 'W' relief on the purple oval
        int[][] wBadge = {
                {-4, 1}, {-4, 0}, {-3, -1}, {-2, 0}, {-1, 1}, {0, 1}, {1, 1}, {2, 0}, {3, -1}, {4, 0}, {4, 1}
        };
        for (int[] pt : wBadge) {
            level.setBlock(origin.offset(pt[0], emblemCenterY + pt[1], 11), lavenderW, Block.UPDATE_CLIENTS);
        }
        level.setBlock(origin.offset(0, emblemCenterY, 11), logo, Block.UPDATE_CLIENTS);

        // Spawn Jerry behind his desk on Floor 2
        ensureJerrySpawned(level, origin.offset(0, f2 + 1, -13));
        TotallySpies.LOGGER.info("Built starter multi-floor WOOHP Headquarters at {}", origin);
    }

    private static void placeDoor(ServerLevel level, BlockPos bottomPos, Direction facing) {
        BlockState lower = ModBlocks.WOOHP_BLAST_DOOR.get().defaultBlockState()
                .setValue(DoorBlock.FACING, facing)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        level.setBlock(bottomPos, lower, Block.UPDATE_CLIENTS);
        level.setBlock(bottomPos.above(), upper, Block.UPDATE_CLIENTS);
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
}
