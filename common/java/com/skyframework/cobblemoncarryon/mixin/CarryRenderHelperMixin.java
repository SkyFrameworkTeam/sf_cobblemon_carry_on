package com.skyframework.cobblemoncarryon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.skyframework.cobblemoncarryon.client.CarriedPokemonRender;
import com.skyframework.cobblemoncarryon.client.HugPose;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import tschipp.carryon.client.render.CarryRenderHelper;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.utils.SizeHelper;

/**
 * Solo cliente: la entidad que Carry On dibuja en brazos, para Pokémon (ver {@link CarriedPokemonRender}), y su
 * colocación en tercera persona con la pose de abrazo ({@link HugPose}).
 */
@Mixin(value = CarryRenderHelper.class, remap = false)
public abstract class CarryRenderHelperMixin {

	@Inject(method = "getRenderEntity", at = @At("HEAD"), cancellable = true)
	private static void sfcoc$renderCarriedPokemon(Player player, CallbackInfoReturnable<Entity> cir) {
		CarryOnData data = CarryOnDataManager.getCarryData(player);
		// Un script de Carry On con su propio render manda sobre el nuestro.
		if (!data.isCarrying(CarryOnData.CarryType.ENTITY) || data.getActiveScript().isPresent()) {
			return;
		}
		CompoundTag entityTag = data.getNbt().getCompound("entity");
		if (!CarriedPokemonRender.isPokemon(entityTag)) {
			return;
		}
		Entity entity = CarriedPokemonRender.get(player, entityTag);
		if (entity != null) {
			cir.setReturnValue(entity);
		}
	}

	/**
	 * Tercera persona (también otros jugadores): misma preparación que Carry On hasta el marco del cuerpo del jugador
	 * (incluye agacharse, escala del jugador y cámara frontal) y, desde ahí, la colocación de abrazo. Deja la PoseStack
	 * con los mismos dos pushPose que espera drawThirdPerson.
	 */
	@Inject(method = "applyEntityTransformations", at = @At("HEAD"), cancellable = true)
	private static void sfcoc$hugPlacement(Player player, float partialTicks, PoseStack matrix, Entity entity, CallbackInfo ci) {
		if (!HugPose.active(player)) {
			return;
		}
		int perspective = CarryRenderHelper.getPerspective();
		float playerScaleFactor = SizeHelper.getPlayerScaleFactor(player);
		CarryRenderHelper.applyGeneralTransformations(player, partialTicks, matrix);
		matrix.translate(0.0F, -1.6F / playerScaleFactor, (perspective == 2 ? 0.65F : -0.65F) / playerScaleFactor);
		matrix.scale(1.666F, 1.666F, 1.666F);
		if (perspective == 2) {
			matrix.mulPose(Axis.YP.rotationDegrees(180.0F));
		}
		HugPose.placeThirdPerson(matrix, player, entity, partialTicks);
		ci.cancel();
	}
}
