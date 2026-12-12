package com.skyframework.cobblemoncarryon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.skyframework.cobblemoncarryon.client.HugPose;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import tschipp.carryon.client.render.CarriedObjectRender;
import tschipp.carryon.client.render.CarryRenderHelper;

/** Solo cliente: primera persona con la pose de abrazo (los dos brazos + Pokémon contra el pecho). */
@Mixin(value = CarriedObjectRender.class, remap = false)
public abstract class CarriedObjectRenderMixin {

	@Inject(method = "drawFirstPersonEntity", at = @At("HEAD"), cancellable = true)
	private static void sfcoc$hugFirstPerson(Player player, MultiBufferSource buffer, PoseStack matrix, int light, float partialTicks, CallbackInfo ci) {
		if (!HugPose.active(player)) {
			return;
		}
		Entity entity = CarryRenderHelper.getRenderEntity(player);
		if (entity == null) {
			return;
		}
		HugPose.drawFirstPerson(player, entity, buffer, matrix, light, partialTicks);
		ci.cancel();
	}
}
