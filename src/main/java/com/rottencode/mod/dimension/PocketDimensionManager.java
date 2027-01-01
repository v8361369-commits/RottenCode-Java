package com.rottencode.mod.dimension;

import com.rottencode.mod.data.RottenWorldData;
import com.rottencode.mod.entity.Entity0x00Blk;
import com.rottencode.mod.registry.ModBlocks;
import com.rottencode.mod.registry.ModEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StandingSignBlock;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.SignTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import java.util.*;

public class PocketDimensionManager {
    public enum PocketType { VOID_CROWD, BEDROCK_HALL, INFINITE_STAIRS, ABYSS_OCEAN }

    public static class ActiveSession {
        public final PocketType type;
        public final RegistryKey<World> returnDim;
        public final double retX, retY, retZ;
        public final float retYaw, retPitch;
        public int ticks = 0, originX, originY, originZ, lastCenterX, lastCenterZ;
        public int lowestStairY, highestClearedY, stairFloor = 1, cascadeStep = 0;
        public boolean cascadeStarted = false, cascadeInNether = true;
        public final List<BlockPos> cascadeTargets = new ArrayList<>();
        public final List<Entity0x00Blk> crowdEntities = new ArrayList<>();

        public ActiveSession(PocketType type, ServerPlayerEntity p) {
            this.type = type;
            this.returnDim = p.getLevel().dimension();
            this.retX = p.getX(); this.retY = p.getY(); this.retZ = p.getZ();
            this.retYaw = p.yRot; this.retPitch = p.xRot;
        }
    }

    private static final Map<UUID, ActiveSession> SESSIONS = new HashMap<>();
    private static final Set<PocketType> LOCKED = EnumSet.noneOf(PocketType.class);
    private static final Random RNG = new Random();

    public static boolean isInPocket(UUID id) { return SESSIONS.containsKey(id); }

    public static void cleanupPlayer(UUID id) {
        ActiveSession s = SESSIONS.remove(id);
        if (s != null) {
            for (Entity0x00Blk e : s.crowdEntities) if (e != null && e.isAlive()) e.remove();
            LOCKED.remove(s.type);
        }
    }

    public static boolean enterRandomPocket(ServerPlayerEntity player) {
        if (isInPocket(player.getUUID())) return false;
        RottenWorldData data = RottenWorldData.get(player.getLevel());
        List<PocketType> avail = new ArrayList<>();
        for (PocketType t : PocketType.values()) {
            if (LOCKED.contains(t)) continue;
            if (t == PocketType.VOID_CROWD && !data.entityJoined) continue;
            avail.add(t);
        }
        return !avail.isEmpty() && enterPocket(player, avail.get(RNG.nextInt(avail.size())));
    }

    public static boolean enterPocket(ServerPlayerEntity player, PocketType type) {
        if (isInPocket(player.getUUID()) || LOCKED.contains(type)) return false;
        RottenWorldData data = RottenWorldData.get(player.getLevel());
        if (type == PocketType.VOID_CROWD && !data.entityJoined) return false;
        MinecraftServer srv = player.getServer();
        if (srv == null) return false;
        LOCKED.add(type);
        ActiveSession s = new ActiveSession(type, player);
        SESSIONS.put(player.getUUID(), s);

        if (type == PocketType.VOID_CROWD) {
            ServerWorld end = srv.getLevel(World.END);
            int ox = 6000 + RNG.nextInt(2000), oy = 90, oz = 6000 + RNG.nextInt(2000);
            s.originX = ox; s.originY = oy; s.originZ = oz;
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -4; dz <= 4; dz++)
                    end.setBlock(new BlockPos(ox + dx, oy - 1, oz + dz), Blocks.BARRIER.defaultBlockState(), 3);
            for (int i = 0; i < 12; i++) {
                double a = (Math.PI * 2.0 * i) / 12.0, d = 6.5D + RNG.nextDouble() * 6.5D;
                Entity0x00Blk blk = ModEntities.ENTITY_0X00_BLK.get().create(end);
                if (blk != null) {
                    blk.phase = 1;
                    blk.moveTo(ox + 0.5 + Math.cos(a) * d, oy, oz + 0.5 + Math.sin(a) * d, 0, 0);
                    end.addFreshEntity(blk);
                    s.crowdEntities.add(blk);
                }
            }
            player.teleportTo(end, ox + 0.5, oy, oz + 0.5, 0F, 0F);
        } else if (type == PocketType.BEDROCK_HALL) {
            ServerWorld n = srv.getLevel(World.NETHER);
            int ox = 5000 + RNG.nextInt(2000), oy = 140, oz = 5000 + RNG.nextInt(2000);
            s.originX = ox; s.originY = oy; s.originZ = oz;
            for (int z = -2; z <= 82; z++)
                for (int x = -2; x <= 2; x++)
                    for (int y = -1; y <= 4; y++) {
                        boolean w = (x == -2 || x == 2 || y == -1 || y == 4 || z == -2 || z == 82);
                        n.setBlock(new BlockPos(ox + x, oy + y, oz + z), w ? Blocks.BEDROCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
                    }
            placeSign(n, new BlockPos(ox, oy, oz + 15), 8, "", "sector_0x00", "", "");
            placeSign(n, new BlockPos(ox, oy, oz + 30), 8, "SaveThread", "0x00_BLK", "", "");
            placeSign(n, new BlockPos(ox, oy, oz + 45), 8, "", "0x00 0x00 0x00", "", "");
            player.teleportTo(n, ox + 0.5, oy, oz + 0.5, 0F, 0F);
        } else if (type == PocketType.INFINITE_STAIRS) {
            ServerWorld n = srv.getLevel(World.NETHER);
            int ox = 7000 + RNG.nextInt(2000), oy = 115, oz = 7000 + RNG.nextInt(2000);
            s.originX = ox; s.originY = oy; s.originZ = oz;
            s.lowestStairY = oy; s.highestClearedY = oy + 4;
            buildStairSlice(n, ox, oy, oz, 1, false);
            player.teleportTo(n, ox + 0.5, oy, oz + 0.5, 0F, 25F);
        } else if (type == PocketType.ABYSS_OCEAN) {
            ServerWorld over = srv.overworld();
            int ox = ((int) player.getX()) + 1500, oz = ((int) player.getZ()) + 1500;
            s.originX = ox; s.originY = 275; s.originZ = oz;
            s.lastCenterX = ox; s.lastCenterZ = oz;
            updateOceanWindow(over, ox, oz, Integer.MAX_VALUE, Integer.MAX_VALUE);
            player.teleportTo(over, ox + 0.5, 275.0, oz + 0.5, player.yRot, player.xRot);
        }
        return true;
    }
  public static void tickPlayer(ServerPlayerEntity player) {
        ActiveSession s = SESSIONS.get(player.getUUID());
        if (s == null) return;
        s.ticks++;

        if (s.ticks % 25 == 0) player.playNotifySound(SoundEvents.AMBIENT_CAVE, SoundCategory.AMBIENT, 1.0F, 0.5F + RNG.nextFloat() * 0.3F);
        if (s.ticks % 45 == 0) player.playNotifySound(SoundEvents.PORTAL_AMBIENT, SoundCategory.AMBIENT, 0.8F, 0.4F);
        if (s.ticks % 35 == 0) {
            String[] errs = { "[SaveThread] WARN: chunk pointer 0x00000000 out of bounds", "HeapLeak: unfreed sector at 0x004F2A [0.0.14a]", "IO_TIMEOUT: world stream desync", "REF_VIOLATION: invalid handle" };
            player.sendMessage(new StringTextComponent(errs[RNG.nextInt(errs.length)]).withStyle(TextFormatting.DARK_RED), player.getUUID());
        }

        if (s.type == PocketType.VOID_CROWD) {
            if (player.getY() < 35.0D) {
                cleanupPlayer(player.getUUID());
                player.connection.disconnect(new StringTextComponent("ERR_VOID_BOUNDS: OutOfMemoryError at 0x00000000\nSaveThread: null sector underflow [0.0.14a]"));
                return;
            }
            Iterator<Entity0x00Blk> it = s.crowdEntities.iterator();
            while (it.hasNext()) {
                Entity0x00Blk b = it.next();
                if (!b.isAlive()) { it.remove(); continue; }
                if (b.distanceTo(player) < 4.5D) {
                    player.playNotifySound(SoundEvents.FIRE_EXTINGUISH, SoundCategory.HOSTILE, 0.8F, 0.6F);
                    b.remove(); it.remove();
                }
            }
            if (s.ticks >= 420 || s.crowdEntities.isEmpty()) exitToSaved(player, false);
        } else if (s.type == PocketType.BEDROCK_HALL) {
            player.addEffect(new EffectInstance(Effects.BLINDNESS, 50, 0, false, false));
            if (!s.cascadeStarted) {
                if (player.getZ() >= s.originZ + 50.0D || s.ticks >= 500) {
                    s.cascadeStarted = true;
                    s.cascadeInNether = RNG.nextBoolean();
                    ServerWorld tw = player.getServer().getLevel(s.cascadeInNether ? World.NETHER : World.END);
                    for (int i = 0; i < 6; i++) {
                        int tx = (RNG.nextInt(400) - 200) * 16, tz = (RNG.nextInt(400) - 200) * 16, ty = s.cascadeInNether ? 70 : 65;
                        tw.getChunk(tx >> 4, tz >> 4);
                        for (int dx = -1; dx <= 1; dx++)
                            for (int dz = -1; dz <= 1; dz++) {
                                tw.setBlock(new BlockPos(tx + dx, ty - 1, tz + dz), Blocks.OBSIDIAN.defaultBlockState(), 3);
                                tw.setBlock(new BlockPos(tx + dx, ty, tz + dz), Blocks.AIR.defaultBlockState(), 3);
                                tw.setBlock(new BlockPos(tx + dx, ty + 1, tz + dz), Blocks.AIR.defaultBlockState(), 3);
                            }
                        s.cascadeTargets.add(new BlockPos(tx, ty, tz));
                    }
                }
            } else if (s.ticks % 10 == 0) {
                if (s.cascadeStep < s.cascadeTargets.size()) {
                    ServerWorld tw = player.getServer().getLevel(s.cascadeInNether ? World.NETHER : World.END);
                    BlockPos tp = s.cascadeTargets.get(s.cascadeStep++);
                    player.teleportTo(tw, tp.getX() + 0.5, tp.getY(), tp.getZ() + 0.5, RNG.nextFloat() * 360F, 0F);
                    player.playNotifySound(SoundEvents.ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 1.0F, 0.5F);
                } else {
                    cleanupPlayer(player.getUUID());
                    if (!enterRandomPocket(player)) {
                        ServerWorld n = player.getServer().getLevel(World.NETHER);
                        player.teleportTo(n, (RNG.nextInt(300) - 150) * 16 + 0.5, 128.0, (RNG.nextInt(300) - 150) * 16 + 0.5, 0F, 0F);
                    }
                }
            }
        } else if (s.type == PocketType.INFINITE_STAIRS) {
            ServerWorld n = player.getLevel();
            int py = (int) Math.floor(player.getY());
            while (s.lowestStairY > py - 8 && s.stairFloor <= 14) {
                s.lowestStairY--; s.stairFloor++;
                buildStairSlice(n, s.originX, s.lowestStairY, s.originZ + (s.originY - s.lowestStairY), s.stairFloor, s.stairFloor >= 14);
            }
            while (s.highestClearedY > py + 5) {
                clearStairSlice(n, s.originX, s.highestClearedY, s.originZ + (s.originY - s.highestClearedY));
                s.highestClearedY--;
            }
            if (s.stairFloor >= 14 && py <= s.lowestStairY + 1) exitToSaved(player, true);
        } else if (s.type == PocketType.ABYSS_OCEAN) {
            ServerWorld over = player.getLevel();
            int cx = (int) Math.floor(player.getX()), cz = (int) Math.floor(player.getZ());
            if (Math.abs(cx - s.lastCenterX) >= 2 || Math.abs(cz - s.lastCenterZ) >= 2) {
                updateOceanWindow(over, cx, cz, s.lastCenterX, s.lastCenterZ);
                s.lastCenterX = cx; s.lastCenterZ = cz;
            }
            if (s.ticks >= 480) exitToSaved(player, false);
        }
    }

    private static void exitToSaved(ServerPlayerEntity player, boolean spawnBlk) {
        ActiveSession s = SESSIONS.get(player.getUUID());
        if (s == null) return;
        MinecraftServer srv = player.getServer();
        cleanupPlayer(player.getUUID());
        ServerWorld rw = srv.getLevel(s.returnDim);
        if (rw == null) rw = srv.overworld();
        player.teleportTo(rw, s.retX, s.retY, s.retZ, s.retYaw, s.retPitch);
        if (spawnBlk) {
            Entity0x00Blk blk = ModEntities.ENTITY_0X00_BLK.get().create(rw);
            if (blk != null) {
                blk.phase = 2;
                double a = Math.toRadians(s.retYaw);
                blk.moveTo(s.retX - Math.sin(a) * 11.0D, s.retY, s.retZ + Math.cos(a) * 11.0D, s.retYaw + 180F, 0F);
                rw.addFreshEntity(blk);
            }
        }
    }

    private static void buildStairSlice(ServerWorld w, int x, int y, int z, int floor, boolean isNull) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = 0; dy <= 4; dy++)
                w.setBlock(new BlockPos(x + dx, y + dy, z), (dx == -2 || dx == 2 || dy == 4) ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
        for (int dx = -1; dx <= 1; dx++) w.setBlock(new BlockPos(x + dx, y - 1, z), Blocks.BLACKSTONE.defaultBlockState(), 3);
        if (floor % 3 == 0) {
            w.setBlock(new BlockPos(x, y + 3, z), RNG.nextBoolean() ? ModBlocks.DEAD_GLOWSTONE.get().defaultBlockState() : ModBlocks.DEAD_SHROOMLIGHT.get().defaultBlockState(), 3);
            placeSign(w, new BlockPos(x - 1, y, z), 8, "", isNull ? "Floor -NULL" : ("Floor -" + floor), "", "");
        }
    }

    private static void clearStairSlice(ServerWorld w, int x, int y, int z) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = -1; dy <= 4; dy++) w.setBlock(new BlockPos(x + dx, y + dy, z), Blocks.AIR.defaultBlockState(), 3);
    }

    private static void updateOceanWindow(ServerWorld w, int cx, int cz, int ox, int oz) {
        int r = 10;
        if (ox != Integer.MAX_VALUE) {
            for (int x = ox - r; x <= ox + r; x++)
                for (int z = oz - r; z <= oz + r; z++)
                    if (Math.abs(x - cx) > r || Math.abs(z - cz) > r)
                        for (int y = 245; y <= 305; y++) w.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        for (int x = cx - r; x <= cx + r; x++)
            for (int z = cz - r; z <= cz + r; z++)
                if (ox == Integer.MAX_VALUE || Math.abs(x - ox) > r || Math.abs(z - oz) > r) {
                    w.setBlock(new BlockPos(x, 245, z), Blocks.BEDROCK.defaultBlockState(), 2);
                    w.setBlock(new BlockPos(x, 246, z), Blocks.SAND.defaultBlockState(), 2);
                    for (int y = 247; y <= 305; y++) w.setBlock(new BlockPos(x, y, z), Blocks.WATER.defaultBlockState(), 2);
                }
    }

    public static void placeSign(ServerWorld w, BlockPos pos, int rot, String l1, String l2, String l3, String l4) {
        w.setBlock(pos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot), 3);
        TileEntity te = w.getBlockEntity(pos);
        if (te instanceof SignTileEntity) {
            SignTileEntity s = (SignTileEntity) te;
            s.setMessage(0, new StringTextComponent(l1)); s.setMessage(1, new StringTextComponent(l2));
            s.setMessage(2, new StringTextComponent(l3)); s.setMessage(3, new StringTextComponent(l4));
            s.setChanged();
        }
    }
}
