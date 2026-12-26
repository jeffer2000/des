package com.example.desmembrar.client.mixin;

import com.example.desmembrar.client.DismemberState;
import com.example.desmembrar.client.Limbs;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class RendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void desmembrar$mask(LivingEntity entity, LivingEntityRenderState state, float delta, CallbackInfo ci) {
        ((DismemberState) state).desmembrar$setMask(Limbs.REMOVED.getOrDefault(entity.getId(), 0));
    }
}
