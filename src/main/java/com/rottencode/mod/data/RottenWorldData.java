package com.rottencode.mod.data;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.HashSet;
import java.util.Set;

public class RottenWorldData extends WorldSavedData {
    private static final String NAME = "rottencode_data";
    public long totalTicks = 0;
    public int corruption = 0;
    public boolean entityJoined = false;
    public final Set<String> lockedInteractables = new HashSet<>();
    public final Set<String> protectedDeathChests = new HashSet<>();

    public RottenWorldData() {
        super(NAME);
    }

    public static RottenWorldData get(ServerWorld world) {
        ServerWorld overworld = world.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(RottenWorldData::new, NAME);
    }

    public String posKey(String dim, BlockPos pos) {
        return dim + ":" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    @Override
    public void load(CompoundNBT nbt) {
        totalTicks = nbt.getLong("totalTicks");
        corruption = nbt.getInt("corruption");
        entityJoined = nbt.getBoolean("entityJoined");
        lockedInteractables.clear();
        ListNBT locks = nbt.getList("lockedInteractables", Constants.NBT.TAG_STRING);
        for (int i = 0; i < locks.size(); i++) lockedInteractables.add(locks.getString(i));
        protectedDeathChests.clear();
        ListNBT chests = nbt.getList("protectedDeathChests", Constants.NBT.TAG_STRING);
        for (int i = 0; i < chests.size(); i++) protectedDeathChests.add(chests.getString(i));
    }

    @Override
    public CompoundNBT save(CompoundNBT nbt) {
        nbt.putLong("totalTicks", totalTicks);
        nbt.putInt("corruption", corruption);
        nbt.putBoolean("entityJoined", entityJoined);
        ListNBT locks = new ListNBT();
        for (String s : lockedInteractables) locks.add(StringNBT.valueOf(s));
        nbt.put("lockedInteractables", locks);
        ListNBT chests = new ListNBT();
        for (String s : protectedDeathChests) chests.add(StringNBT.valueOf(s));
        nbt.put("protectedDeathChests", chests);
        return nbt;
    }
}
