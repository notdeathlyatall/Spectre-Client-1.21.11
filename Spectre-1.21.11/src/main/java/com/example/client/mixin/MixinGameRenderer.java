package com.example.client.mixin;

import net.minecraft.client.Minecraft;
import net.spectre.client.imgui.ImGuiManager;
import net.spectre.client.module.impl.misc.noinvleak.StreamOverlay;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Minecraft.class)
public abstract class MixinGameRenderer {
   // 1.21.11 has no Minecraft.renderFrame/GpuSurface.present().
   // The frame is drawn by runTick(), which copies the main render target to
   // Minecraft copies the frame to the window with RenderTarget.blitToScreen().
   // Draw ImGui after that copy so the vanilla frame cannot cover the menu.
   @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V", shift = At.Shift.AFTER))
   private void spectre$beforeSwap(CallbackInfo ci) {
      ImGuiManager.getInstance().renderIfActive();
      StreamOverlay.endFrame();
   }
}
