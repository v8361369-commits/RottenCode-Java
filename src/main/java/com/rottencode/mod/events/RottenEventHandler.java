package com.rottencode.mod.events;

import com.rottencode.mod.data.RottenWorldData;
import com.rottencode.mod.entity.Entity0x00Blk;
import com.rottencode.mod.registry.ModEntities;
import net.minecraft.block.*;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.play.server.STitlePacket;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.ChestTileEntity;
import net.minecraft.tileentity.SignTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.ChatType;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.ServerWorldInfo;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

public class RottenEventHandler {
    private static final Random RNG = new Random();
    private static final List<DelayedTask> TASKS = new ArrayList<>();
    private static final Map<UUID, Long> FROZEN_PLAYERS = new HashMap<>();

    private static class DelayedTask {
        int ticks; final Runnable action;
        DelayedTask(int t, Runnable a) { ticks = t; action = a; }
    }

    private static void later(int ticks, Runnable action) { TASKS.add(new DelayedTask(ticks, action)); }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Iterator<DelayedTask> it = TASKS.iterator();
        while (it.hasNext()) {
            DelayedTask t = it.next();
            t.ticks--;
            if (t.ticks == 0) { t.action.run(); it.remove(); }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity p = (ServerPlayerEntity) e.player;
        ServerWorld w = p.getLevel();

        Long freezeEnd = FROZEN_PLAYERS.get(p.getUUID());
        if (freezeEnd != null) {
            if (freezeEnd > w.getGameTime()) {
                p.setDeltaMovement(0, 0, 0);
                p.hurtMarked = true;
                return;
            } else FROZEN_PLAYERS.remove(p.getUUID());
        }

        RottenWorldData data = RottenWorldData.get(w);
        data.totalTicks++;
        if (data.totalTicks % 20 == 0) data.setDirty();
        long mins = data.totalTicks / 1200L;

        if (!data.entityJoined && mins >= 7 && RNG.nextInt(1200) == 0) forceBlkJoinAndSpawn(p);
        if (data.totalTicks % 200 == 0 && mins >= 2) {
            int chance = mins >= 12 ? 35 : (mins >= 7 ? 22 : 12);
            if (RNG.nextInt(100) < chance) {
                if (mins >= 7 && RNG.nextInt(100) < 35) triggerRandomStrong(p);
                else triggerRandomWeak(p);
            }
        }
    }
    @SubscribeEvent
    public void onPlayerDeath(LivingDeathEvent e) {
        if (!(e.getEntityLiving() instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity p = (ServerPlayerEntity) e.getEntityLiving();
        ServerWorld w = p.getLevel();
        BlockPos pos = p.blockPosition();
        w.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
        TileEntity te = w.getBlockEntity(pos);
        if (te instanceof ChestTileEntity) {
            ChestTileEntity chest = (ChestTileEntity) te;
            int slot = 0;
            for (int i = 0; i < p.inventory.getContainerSize() && slot < 27; i++) {
                ItemStack st = p.inventory.getItem(i);
                if (!st.isEmpty()) { chest.setItem(slot++, st.copy()); p.inventory.setItem(i, ItemStack.EMPTY); }
            }
            chest.setChanged();
            RottenWorldData data = RottenWorldData.get(w);
            data.protectedDeathChests.add(data.posKey(w.dimension().location().toString(), pos));
            data.setDirty();
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity p = (ServerPlayerEntity) e.getPlayer();
        ServerWorld w = p.getLevel();
        RottenWorldData data = RottenWorldData.get(w);
        String key = data.posKey(w.dimension().location().toString(), e.getPos());
        if (data.protectedDeathChests.contains(key)) {
            e.setCanceled(true);
            p.sendMessage(new StringTextComponent("SaveThread: DEATH_CONTAINER_PROTECTED [0x00]").withStyle(TextFormatting.RED), p.getUUID());
            return;
        }
        if (data.totalTicks >= 3600 && RNG.nextInt(100) < 5) {
            e.setCanceled(true);
            w.setBlock(e.getPos(), Blocks.AIR.defaultBlockState(), 3);
            ItemStack[] swap = { new ItemStack(Items.DEAD_BUSH), new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.BONE) };
            w.addFreshEntity(new ItemEntity(w, e.getPos().getX() + 0.5, e.getPos().getY() + 0.5, e.getPos().getZ() + 0.5, swap[RNG.nextInt(swap.length)]));
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getEntity() instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity p = (ServerPlayerEntity) e.getEntity();
        ServerWorld w = p.getLevel();
        RottenWorldData data = RottenWorldData.get(w);
        if (data.totalTicks >= 3600 && RNG.nextInt(100) < 8) {
            BlockPos pos = e.getPos();
            later(4, () -> { w.setBlock(pos, Blocks.AIR.defaultBlockState(), 3); p.playNotifySound(SoundEvents.FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.5F, 0.6F); });
        }
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getPlayer() instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity p = (ServerPlayerEntity) e.getPlayer();
        ServerWorld w = p.getLevel();
        RottenWorldData data = RottenWorldData.get(w);
        String key = data.posKey(w.dimension().location().toString(), e.getPos());
        if (data.lockedInteractables.contains(key)) {
            e.setCanceled(true);
            p.sendMessage(new StringTextComponent("ERR_IO_LOCKED: descriptor busy [0x00000000]").withStyle(TextFormatting.DARK_RED), p.getUUID());
            p.playNotifySound(SoundEvents.IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 0.8F, 0.5F);
        }
    }

    @SubscribeEvent
    public void onBedSleep(PlayerSleepInBedEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity p = (ServerPlayerEntity) e.getPlayer();
        RottenWorldData data = RottenWorldData.get(p.getLevel());
        if (data.totalTicks >= 4800 && RNG.nextInt(100) < 40) {
            later(20, () -> { p.stopSleepInBed(true, true); triggerNamedEvent(p, RNG.nextBoolean() ? "blackShadowStatue" : "caveScreamVoid"); });
        }
    }
    public static void forceBlkJoinAndSpawn(ServerPlayerEntity p) {
        ServerWorld w = p.getLevel();
        RottenWorldData data = RottenWorldData.get(w);
        if (!data.entityJoined) {
            data.entityJoined = true; data.setDirty();
            MinecraftServer srv = p.getServer();
            if (srv != null) srv.getPlayerList().broadcastMessage(new StringTextComponent("0x00_BLK joined the game").withStyle(TextFormatting.YELLOW), ChatType.SYSTEM, Util.NIL_UUID);
        }
        long mins = data.totalTicks / 1200L;
        spawnBlkNear(p, mins >= 12 ? 2 : 1, mins >= 12 ? 12.0 : 25.0);
    }

    private static void spawnBlkNear(ServerPlayerEntity p, int phase, double dist) {
        ServerWorld w = p.getLevel();
        double a = RNG.nextDouble() * Math.PI * 2.0;
        int sx = (int) Math.floor(p.getX() + Math.cos(a) * dist), sz = (int) Math.floor(p.getZ() + Math.sin(a) * dist);
        int sy = w.getHeight(net.minecraft.world.gen.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, sx, sz);
        Entity0x00Blk blk = ModEntities.ENTITY_0X00_BLK.get().create(w);
        if (blk != null) { blk.phase = phase; blk.moveTo(sx + 0.5, sy, sz + 0.5, 0F, 0F); w.addFreshEntity(blk); }
    }

    private static void triggerRandomStrong(ServerPlayerEntity p) {
        String[] strong = { "caveScreamVoid", "darkStalkerClone", "worldChunkScar", "blackShadowStatue",
            "distantWatcher", "voidLimboTrap", "nullPointerKick",
            "panicFreeze", "inventoryWipe7s", "chunkRevert", "phantomHouseCut" };
        triggerNamedEvent(p, strong[RNG.nextInt(strong.length)]);
    }

    private static void triggerRandomWeak(ServerPlayerEntity p) {
        String[] weak = { "creepySound", "javaLog", "smartSign", "ghostCreeperBlast", "mobFreezeStare",
            "fakeFriendHit", "torchBurnout", "selfChatHijack", "fakeFriendChat", "bloodTrailStep",
            "handItemNull", "fakeDisconnect", "screenTitleError", "blinkScreen", "nullDamage",
            "microGravityDrop", "playerRollback", "breakInteractable", "timeWeatherGlitch", "exposedOreVein" };
        triggerNamedEvent(p, weak[RNG.nextInt(weak.length)]);
    }

    public static boolean triggerNamedEvent(ServerPlayerEntity p, String name) {
        ServerWorld w = p.getLevel();
        RottenWorldData data = RottenWorldData.get(w);
        BlockPos pos = p.blockPosition();
        switch (name) {
            case "caveScreamVoid":
                p.playNotifySound(SoundEvents.ENDERMAN_SCREAM, SoundCategory.HOSTILE, 1.0F, 0.35F);
                p.playNotifySound(SoundEvents.AMBIENT_CAVE, SoundCategory.AMBIENT, 1.0F, 0.4F);
                extinguishTorches(w, pos, 14);
                return true;
            case "darkStalkerClone":
                Entity0x00Blk clone = ModEntities.ENTITY_0X00_BLK.get().create(w);
                if (clone != null) {
                    clone.phase = 1;
                    clone.setCustomName(new StringTextComponent(getFakeFriendName(p)));
                    clone.setCustomNameVisible(true);
                    clone.moveTo(p.getX() + 14, p.getY(), p.getZ() + 14, 0F, 0F);
                    w.addFreshEntity(clone);
                }
                return true;
            case "worldChunkScar":
                for (int x = 0; x < 8; x++)
                    for (int z = 0; z < 8; z++)
                        for (int y = -16; y <= 0; y++)
                            w.setBlock(pos.offset(x + 6, y, z + 6), Blocks.AIR.defaultBlockState(), 3);
                p.sendMessage(new StringTextComponent("HeapLeak: sector 8x16x8 deallocated").withStyle(TextFormatting.DARK_RED), p.getUUID());
                return true;
            case "blackShadowStatue":
                Entity0x00Blk st = ModEntities.ENTITY_0X00_BLK.get().create(w);
                if (st != null) {
                    st.phase = 2;
                    Vector3d look = p.getLookAngle().normalize();
                    double bx = p.getX() - look.x * 3.5D, bz = p.getZ() - look.z * 3.5D;
                    st.moveTo(bx, p.getY(), bz, 0F, 0F);
                    w.addFreshEntity(st);
                    float yaw = (float) (Math.atan2(bz - p.getZ(), bx - p.getX()) * (180D / Math.PI)) - 90F;
                    p.teleportTo(w, p.getX(), p.getY(), p.getZ(), yaw, 0F);
                }
                return true;
            case "distantWatcher":
                long mins = data.totalTicks / 1200L;
                spawnBlkNear(p, mins >= 12 ? 2 : 1, mins >= 12 ? 12.0 : 25.0);
                return true;
            case "voidLimboTrap":
                ServerWorld nether = p.getServer().getLevel(World.NETHER);
                double rx = p.getX(), ry = p.getY(), rz = p.getZ();
                RegistryKey<World> rdim = w.dimension();
                double lx = (RNG.nextInt(200) - 100) * 16 + 0.5, lz = (RNG.nextInt(200) - 100) * 16 + 0.5;
                p.teleportTo(nether, lx, 128.0, lz, 0F, 0F);
                p.sendMessage(new StringTextComponent("SaveThread: trapped in LIMBO [Y=128]").withStyle(TextFormatting.DARK_RED), p.getUUID());
                Entity0x00Blk limboBlk = ModEntities.ENTITY_0X00_BLK.get().create(nether);
                if (limboBlk != null) {
                    limboBlk.phase = 2;
                    limboBlk.moveTo(lx, 128.0, lz + 12.0, 0F, 0F);
                    nether.addFreshEntity(limboBlk);
                }
                later(200, () -> {
                    if (limboBlk != null && limboBlk.isAlive()) limboBlk.remove();
                    if (p.isAlive()) p.teleportTo(p.getServer().getLevel(rdim), rx, ry, rz, p.yRot, p.xRot);
                });
                return true;
                case "nullPointerKick":
                p.connection.disconnect(new StringTextComponent("java.lang.NullPointerException: SaveThread.tickWorld(0x00000000)\nBuild 0.0.14a"));
                return true;
            case "panicFreeze":
                FROZEN_PLAYERS.put(p.getUUID(), w.getGameTime() + 70);
                p.sendMessage(new StringTextComponent("[DUMP] EAX=0x00000000 EBX=0x0000DEAD EIP=0x0014A0FF\n[DUMP] FRAME_DROP: SaveThread deadlock").withStyle(TextFormatting.RED), p.getUUID());
                return true;
            case "inventoryWipe7s":
                ItemStack[] saved = new ItemStack[p.inventory.getContainerSize()];
                for (int i = 0; i < saved.length; i++) { saved[i] = p.inventory.getItem(i).copy(); p.inventory.setItem(i, ItemStack.EMPTY); }
                p.sendMessage(new StringTextComponent("ERR_INV_BUFFER: pointer lost [0x00]").withStyle(TextFormatting.DARK_RED), p.getUUID());
                later(140, () -> { if (p.isAlive()) for (int i = 0; i < saved.length; i++) p.inventory.setItem(i, saved[i]); });
                return true;
            case "chunkRevert":
                for (int dx = -4; dx <= 4; dx++)
                    for (int dy = -2; dy <= 3; dy++)
                        for (int dz = -4; dz <= 4; dz++) {
                            BlockPos bp = pos.offset(dx, dy, dz);
                            Block b = w.getBlockState(bp).getBlock();
                            if (b == Blocks.GRASS_BLOCK || b == Blocks.DIRT || b.getTags().contains(new ResourceLocation("minecraft:logs")))
                                w.setBlock(bp, Blocks.STONE.defaultBlockState(), 3);
                        }
                return true;
            case "phantomHouseCut":
                Map<BlockPos, BlockState> cut = new HashMap<>();
                for (int dx = 0; dx < 3; dx++)
                    for (int dy = 0; dy < 3; dy++)
                        for (int dz = 0; dz < 3; dz++) {
                            BlockPos bp = pos.offset(dx + 2, dy, dz + 2);
                            BlockState stB = w.getBlockState(bp);
                            if (!stB.isAir() && stB.getBlock() != Blocks.BEDROCK) { cut.put(bp, stB); w.setBlock(bp, Blocks.AIR.defaultBlockState(), 3); }
                        }
                later(120, () -> cut.forEach((bp, stB) -> w.setBlock(bp, stB, 3)));
                return true;
            case "creepySound":
                p.playNotifySound(SoundEvents.AMBIENT_CAVE, SoundCategory.AMBIENT, 1.0F, 0.5F);
                return true;
            case "javaLog":
                p.sendMessage(new StringTextComponent("[0.0.14a/WARN] HeapLeak: 4096 bytes unfreed at 0x00000000").withStyle(TextFormatting.GRAY), p.getUUID());
                return true;
            case "smartSign":
                Vector3d back = p.getLookAngle().normalize().scale(-2.0D);
                BlockPos sp = new BlockPos(p.getX() + back.x, p.getY(), p.getZ() + back.z);
                if (w.isEmptyBlock(sp)) placeSign(w, sp, (int) ((p.yRot + 180F) / 22.5F) & 15, "", "0x00_BLK", "REF_VIOLATION", "");
                return true;
            case "ghostCreeperBlast":
                p.playNotifySound(SoundEvents.CREEPER_PRIMED, SoundCategory.HOSTILE, 1.0F, 0.8F);
                later(25, () -> p.playNotifySound(SoundEvents.GENERIC_EXPLODE, SoundCategory.HOSTILE, 1.0F, 0.7F));
                return true;
            case "mobFreezeStare":
                for (MobEntity m : w.getEntitiesOfClass(MobEntity.class, new AxisAlignedBB(pos).inflate(16))) {
                    m.setNoAi(true); m.getLookControl().setLookAt(p, 180F, 180F);
                    later(100, () -> { if (m.isAlive()) m.setNoAi(false); });
                }
                return true;
            case "fakeFriendHit":
                p.hurt(DamageSource.GENERIC, 0.01F);
                return true;
            case "torchBurnout":
                extinguishTorches(w, pos, 10);
                return true;
            case "selfChatHijack":
                p.getServer().getPlayerList().broadcastMessage(new StringTextComponent("<" + p.getGameProfile().getName() + "> 0x00000000"), ChatType.CHAT, p.getUUID());
                return true;
            case "fakeFriendChat":
                p.sendMessage(new StringTextComponent("<" + getFakeFriendName(p) + "> why is your skin black?"), p.getUUID());
                return true;
            case "bloodTrailStep":
                if (w.isEmptyBlock(pos) && w.getBlockState(pos.below()).isSolidRender(w, pos.below()))
                    w.setBlock(pos, Blocks.REDSTONE_WIRE.defaultBlockState(), 3);
                return true;
            case "handItemNull":
                ItemStack held = p.getMainHandItem();
                if (!held.isEmpty()) {
                    ITextComponent old = held.hasCustomHoverName() ? held.getHoverName() : null;
                    held.setHoverName(new StringTextComponent("null").withStyle(TextFormatting.DARK_RED));
                    later(100, () -> { if (!held.isEmpty()) { if (old != null) held.setHoverName(old); else held.resetHoverName(); } });
                }
                return true;
            case "fakeDisconnect":
                String fn = getFakeFriendName(p);
                p.sendMessage(new StringTextComponent(fn + " left the game").withStyle(TextFormatting.YELLOW), p.getUUID());
                p.sendMessage(new StringTextComponent("RakNet: connection lost (0x00_TIMEOUT)").withStyle(TextFormatting.RED), p.getUUID());
                return true;
            case "screenTitleError":
                p.connection.send(new STitlePacket(0, 30, 5));
                p.connection.send(new STitlePacket(STitlePacket.Type.TITLE, new StringTextComponent("MEM_CORRUPT [0.0.14a]").withStyle(TextFormatting.DARK_RED)));
                return true;
            case "blinkScreen":
                p.addEffect(new EffectInstance(Effects.BLINDNESS, 20, 0, false, false));
                return true;
            case "nullDamage":
                p.hurt(new DamageSource("0x00_NULL").bypassArmor(), 1.0F);
                return true;
            case "microGravityDrop":
                p.teleportTo(w, p.getX(), p.getY() - 0.35D, p.getZ(), p.yRot, p.xRot);
                return true;
            case "playerRollback":
                double bx = p.getX(), by = p.getY(), bz = p.getZ();
                later(50, () -> { if (p.isAlive()) p.teleportTo(w, bx, by, bz, p.yRot, p.xRot); });
                return true;
            case "breakInteractable":
                for (int dx = -5; dx <= 5; dx++)
                    for (int dy = -2; dy <= 2; dy++)
                        for (int dz = -5; dz <= 5; dz++) {
                            BlockPos bp = pos.offset(dx, dy, dz);
                            Block b = w.getBlockState(bp).getBlock();
                            if (b instanceof ChestBlock || b instanceof DoorBlock) {
                                data.lockedInteractables.add(data.posKey(w.dimension().location().toString(), bp));
                                data.setDirty();
                                return true;
                            }
                        }
                return true;
            case "timeWeatherGlitch":
                w.setDayTime(18000L);
                if (w.getLevelData() instanceof ServerWorldInfo) ((ServerWorldInfo) w.getLevelData()).setThundering(true);
                return true;
            case "exposedOreVein":
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++)
                        w.setBlock(pos.offset(dx, -2, dz), Blocks.DIAMOND_ORE.defaultBlockState(), 3);
                return true;
        }
        return false;
    }

    private static void placeSign(ServerWorld w, BlockPos pos, int rot, String... lines) {
        w.setBlock(pos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rot), 3);
        TileEntity te = w.getBlockEntity(pos);
        if (te instanceof SignTileEntity) {
            SignTileEntity sign = (SignTileEntity) te;
            for (int i = 0; i < 4 && i < lines.length; i++) sign.setMessage(i, new StringTextComponent(lines[i]));
            sign.setChanged();
        }
    }

    private static void extinguishTorches(ServerWorld w, BlockPos c, int r) {
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos bp = c.offset(dx, dy, dz);
                    Block b = w.getBlockState(bp).getBlock();
                    if (b == Blocks.TORCH || b == Blocks.WALL_TORCH) w.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
                }
    }

    private static String getFakeFriendName(ServerPlayerEntity p) {
        for (ServerPlayerEntity other : p.getServer().getPlayerList().getPlayers())
            if (!other.getUUID().equals(p.getUUID())) return other.getGameProfile().getName();
        return "Player_0x00";
    }
}
