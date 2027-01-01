package com.rottencode.mod.client;

import com.rottencode.mod.RottenCodeMod;
import com.rottencode.mod.entity.Entity0x00Blk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.model.PlayerModel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;

public class Entity0x00Renderer extends MobRenderer<Entity0x00Blk, Entity0x00Renderer.StaticBlackModel> {
    private static ResourceLocation BLACK_TEX;

    public Entity0x00Renderer(EntityRendererManager manager) {
        super(manager, new StaticBlackModel(), 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(Entity0x00Blk entity) {
        if (BLACK_TEX == null) {
            NativeImage img = new NativeImage(64, 64, false);
            for (int x = 0; x < 64; x++)
                for (int y = 0; y < 64; y++)
                    img.setPixelRGBA(x, y, 0xFF000000);
            BLACK_TEX = Minecraft.getInstance().getTextureManager()
                    .register(RottenCodeMod.MODID + "_black_0x00", new DynamicTexture(img));
        }
        return BLACK_TEX;
    }

    public static class StaticBlackModel extends PlayerModel<Entity0x00Blk> {
        public StaticBlackModel() { super(0.0F, false); }

        @Override
        public void setupAnim(Entity0x00Blk entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, 0.0F, 0.0F, 0.0F, netHeadYaw, headPitch);
            this.leftArm.xRot = 0.0F; this.leftArm.yRot = 0.0F; this.leftArm.zRot = 0.0F;
            this.rightArm.xRot = 0.0F; this.rightArm.yRot = 0.0F; this.rightArm.zRot = 0.0F;
            this.leftLeg.xRot = 0.0F; this.rightLeg.xRot = 0.0F;
        }
    }
}
