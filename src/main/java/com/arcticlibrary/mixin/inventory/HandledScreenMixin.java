//Human Made, AI Edited (0 created, 1 deleted, 6 modified)
package com.arcticlibrary.mixin.inventory;

import com.arcticlibrary.inventory.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;


@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {

    @Shadow
    protected int x;

    @Shadow
    protected int backgroundWidth;

    @Shadow
    protected Slot focusedSlot;

    @ModifyArgs(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;isPointOverSlot(Lnet/minecraft/screen/slot/Slot;DD)Z"
            )
    )
    private void adjustSlotHover(Args args) {
        if (!((Object) this instanceof ScrollableInventoryScreenAccess screen)) {
            return;
        }

        if (!(args.get(0) instanceof ScrollSlot)) {
            return;
        }

        double mouseY = args.get(2);
        args.set(2, mouseY + screen.arctic$getScrollOffset());
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;drawSlotHighlight(Lnet/minecraft/client/gui/DrawContext;III)V"
            )
    )
    private void redirectSlotHighlight(
            DrawContext context,
            int slotX,
            int slotY,
            int z
    ) {
        if (!((Object) this instanceof ScrollableInventoryScreenAccess screen)
                || !(focusedSlot instanceof ScrollSlot)) {

            HandledScreen.drawSlotHighlight(context, slotX, slotY, z);
            return;
        }

        int offset = (int) Math.round(screen.arctic$getScrollOffset());

        context.enableScissor(
                x,
                screen.arctic$getScrollTop(),
                x + backgroundWidth,
                screen.arctic$getScrollBottom() + 1
        );

        context.getMatrices().push();

        try {
            context.getMatrices().translate(0.0, -offset, 0.0);

            HandledScreen.drawSlotHighlight(
                    context,
                    slotX,
                    slotY,
                    z
            );
        } finally {
            context.getMatrices().pop();
            context.disableScissor();
        }
    }
}

