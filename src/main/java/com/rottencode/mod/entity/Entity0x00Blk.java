package com.rottencode.mod.entity;

import net.minecraft.entity.CreatureEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.play.server.STitlePacket;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;

public class Entity0x00Blk extends CreatureEntity {
    public int phase = 1;
    public int lifeTicks = 0;
    public int stareTicks = 0;
    private int kickDelayTicks = -1;

    public Entity0x00Blk(EntityType<? extends CreatureEntity> type, World world) {
        super(type, world);
        this.setNoAi(true);
        this.setInvulnerable(true);
        this.setSilent(true);
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return CreatureEntity.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D);
    }

    @Override
    protected void registerGoals() {}

    @Override
    public boolean hurt(DamageSource source, float amount) { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (this.level.isClientSide) return;

        if (kickDelayTicks > 0) {
            kickDelayTicks--;
            return;
        } else if (kickDelayTicks == 0) {
            PlayerEntity p = this.level.getNearestPlayer(this, 48.0D);
            if (p instanceof ServerPlayerEntity) {
                kickFatal((ServerPlayerEntity) p);
            } else {
                this.remove();
            }
            return;
        }

        lifeTicks++;
        if (lifeTicks > (phase == 1 ? 600 : 400)) {
            this.remove();
            return;
        }

        PlayerEntity target = this.level.getNearestPlayer(this, 48.0D);
        if (!(target instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) target;

        double dx = player.getX() - this.getX();
        double dz = player.getZ() - this.getZ();
        float yaw = (float) (Math.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
        this.yRot = yaw;
        this.yHeadRot = yaw;
        this.yBodyRot = yaw;

        Vector3d look = player.getLookAngle().normalize();
        Vector3d toEntity = new Vector3d(this.getX() - player.getX(),
                (this.getY() + 1.5D) - (player.getY() + player.getEyeHeight()),
                this.getZ() - player.getZ()).normalize();
        boolean isLooking = look.dot(toEntity) > 0.94D && player.canSee(this);

        if (phase == 1) {
            if (isLooking) {
                this.level.playSound(null, this.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundCategory.HOSTILE, 0.9F, 0.7F);
                this.remove();
            }
        } else {
            if (isLooking) {
                stareTicks++;
                if (stareTicks >= 100) {
                    player.connection.send(new STitlePacket(0, 45, 0));
                    player.connection.send(new STitlePacket(STitlePacket.Type.TITLE,
                            new StringTextComponent("0x00_BLK // REF_VIOLATION").withStyle(TextFormatting.DARK_RED, TextFormatting.BOLD)));
                    player.connection.send(new STitlePacket(STitlePacket.Type.SUBTITLE,
                            new StringTextComponent("SaveThread: dereferencing locked pointer").withStyle(TextFormatting.GRAY)));
                    kickDelayTicks = 40;
                }
            }
        }
    }

    private void kickFatal(ServerPlayerEntity player) {
        this.remove();
        player.connection.disconnect(new StringTextComponent(
                "FATAL_ERR_0x00_BLK: Access violation at 0x00000000\nSaveThread: dereferencing locked pointer [0.0.14a]"));
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putInt("Phase", phase);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT nbt) {
        super.readAdditionalSaveData(nbt);
        if (nbt.contains("Phase")) phase = nbt.getInt("Phase");
    }

    @Override
    public IPacket<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
