package com.skyframework.cobblemoncarryon.mixin;

import com.skyframework.cobblemoncarryon.client.HugPose;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Solo cliente: brazos de abrazo. Se inyecta al FINAL de PlayerModel.setupAnim (después de Carry On, Cobblemon y
 * del copiado vanilla a las mangas), así manda nuestra pose; luego se vuelven a copiar los brazos a las mangas. Vale para el jugador propio en tercera persona y para los demás jugadores.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
	private void sfcoc$hugArms(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
		if (entity instanceof Player player) {
			PlayerModel<?> model = (PlayerModel<?>) (Object) this;
			if (HugPose.applyArms(model.rightArm, model.leftArm, player, limbSwing, limbSwingAmount, model.crouching)) {
				model.rightSleeve.copyFrom(model.rightArm);
				model.leftSleeve.copyFrom(model.leftArm);
			}
		}
	}
}
