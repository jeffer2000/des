package com.example.desmembrar.client.mixin;

import com.example.desmembrar.client.DismemberState;
import com.example.desmembrar.client.Limbs;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.command.ModelCommandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El modelo se comparte entre todos los mobs del mismo tipo: se oculta, se dibuja y se restaura. */
@Mixin(ModelCommandRenderer.class)
public class ModelCommandMixin {
    @Unique private static final String RENDER = "render(Lnet/minecraft/client/render/command/OrderedRenderCommandQueueImpl$ModelCommand;Lnet/minecraft/client/render/RenderLayer;Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/client/render/OutlineVertexConsumerProvider;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;)V";
    @Unique private final List<ModelPart> hidden = new ArrayList<>();

    @SuppressWarnings("unchecked")
    @Redirect(method = RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setAngles(Ljava/lang/Object;)V"))
    private void desmembrar$hide(Model<Object> model, Object state) {
        model.setAngles(state);
        if (!(state instanceof DismemberState d)) return;
        for (int slot = 0; slot < 5; slot++) {
            if ((d.desmembrar$getMask() & (1 << slot)) == 0) continue;
            ModelPart part = Limbs.find(model.getRootPart(), slot);
            if (part != null && part.visible) {
                part.visible = false;
                hidden.add(part);
            }
        }
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void desmembrar$restore(CallbackInfo ci) {
        hidden.forEach(p -> p.visible = true);
        hidden.clear();
    }
}
