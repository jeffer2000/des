package com.example.desmembrar.client.mixin;

import com.example.desmembrar.client.DismemberState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class StateMixin implements DismemberState {
    @Unique private int mask;
    public int desmembrar$getMask() { return mask; }
    public void desmembrar$setMask(int value) { mask = value; }
}
