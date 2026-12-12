package com.skyframework.cobblemoncarryon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.skyframework.cobblemoncarryon.CocConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

import tschipp.carryon.client.render.CarryRenderHelper;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.utils.SizeHelper;

/**
 * Solo cliente, común a Fabric y NeoForge: pose de "abrazo" cuando se lleva un Pokémon con Carry On.
 * <ul>
 * <li>Brazos: los dos adelantados, flexionados hacia dentro, rodeando al Pokémon (tercera persona y otros jugadores,
 * vía PlayerModel; primera persona, dibujando los dos brazos).</li>
 * <li>Pokémon: centrado contra el pecho, un poco elevado, mirando hacia fuera, con escala automática según su tamaño
 * (limitada para que los grandes no atraviesen al jugador ni tapen la cámara ni choquen con el Pokémon de hombro).</li>
 * </ul>
 * Todas las medidas en bloques en el marco del cuerpo del jugador: origen en los pies, +Z hacia delante, +X a la
 * izquierda del jugador (por eso el offset X de la config se invierte). Solo visual: no toca datos ni el servidor.
 */
public final class HugPose {
	/** Altura máxima del Pokémon en brazos (bloques). Con Pokémon de hombro, menos para no llegar a los hombros. */
	static final float MAX_HEIGHT = 0.5F;
	static final float MAX_HEIGHT_WITH_SHOULDER = 0.42F;
	/** Anchura máxima: dentro del hueco entre los brazos (los hombros están a ±0.375). */
	static final float MAX_WIDTH = 0.55F;
	/** Base del Pokémon (donde se juntan las manos) y frente del pecho. */
	static final float BOTTOM_Y = 0.92F;
	static final float CHEST_FRONT_Z = 0.14F;
	/** Techo para la parte de arriba del Pokémon: por debajo de la barbilla (los modelos sobresalen de su caja). */
	static final float TOP_LIMIT = 1.4F;

	/** Brazos (radianes, convenio de HumanoidModel: xRot negativo = hacia delante; yRot del brazo derecho negativo = hacia dentro). */
	static final float ARM_X = -0.95F;
	static final float ARM_Y = 0.72F;
	static final float ARM_Z = -0.05F;

	/** Mientras se dibujan los brazos en primera persona: el modelo no debe llevar la rotación de abrazo (la pone la pose). */
	private static boolean drawingFirstPersonArms;

	private HugPose() {
	}

	/** ¿Se dibuja con la pose de abrazo? Pokémon en brazos, sin script de Carry On, de pie (no nadando ni planeando). */
	public static boolean active(Player player) {
		if (!CocConfig.get().hugPose || player.isVisuallySwimming() || player.isFallFlying() || player.getPose() == Pose.SLEEPING) {
			return false;
		}
		CarryOnData data = CarryOnDataManager.getCarryData(player);
		return data.isCarrying(CarryOnData.CarryType.ENTITY) && data.getActiveScript().isEmpty()
				&& CarriedPokemonRender.isPokemon(data.getNbt().getCompound("entity"));
	}

	// --- brazos ------------------------------------------------------------------------------------------

	/** Llamado al final de PlayerModel.setupAnim. Devuelve true si ha cambiado los brazos (hay que copiarlos a las mangas). */
	public static boolean applyArms(ModelPart rightArm, ModelPart leftArm, Player player, float limbSwing, float limbSwingAmount, boolean crouching) {
		if (drawingFirstPersonArms) {
			// Primera persona: la orientación la da la PoseStack; vanilla pone xRot = 0 después.
			rightArm.yRot = 0;
			rightArm.zRot = 0;
			leftArm.yRot = 0;
			leftArm.zRot = 0;
			return true;
		}
		if (!active(player)) {
			return false;
		}
		float x = ARM_X - (crouching ? 0.2F : 0.0F);
		float sway = CocConfig.get().hugWalkSway ? Mth.cos(limbSwing * 0.6662F) * 0.06F * Math.min(limbSwingAmount, 1.0F) : 0.0F;
		rightArm.xRot = x + sway;
		rightArm.yRot = -ARM_Y;
		rightArm.zRot = ARM_Z;
		leftArm.xRot = x - sway;
		leftArm.yRot = ARM_Y;
		leftArm.zRot = -ARM_Z;
		return true;
	}

	// --- Pokémon -----------------------------------------------------------------------------------------

	/** Escala del Pokémon: su tamaño real, reducido para caber entre los brazos y por debajo de los ojos. */
	public static float scaleFor(Entity entity, Player player) {
		float h = Math.max(SizeHelper.getEntityHeight(entity), 0.05F);
		float w = Math.max(SizeHelper.getEntityWidth(entity), 0.05F);
		boolean shoulder = !player.getShoulderEntityLeft().isEmpty() || !player.getShoulderEntityRight().isEmpty();
		return scaleFor(h, w, shoulder, (float) CocConfig.get().hugMaxScale);
	}

	/** Lógica pura (probada en la autoprueba): escala que encaja un Pokémon de alto h y ancho w. */
	public static float scaleFor(float h, float w, boolean shoulderPokemon, float maxScale) {
		float maxH = shoulderPokemon ? MAX_HEIGHT_WITH_SHOULDER : MAX_HEIGHT;
		return Math.min(maxScale, Math.min(maxH / h, MAX_WIDTH / w));
	}

	/** Altura de la base del Pokémon para que su parte de arriba no pase del techo. */
	public static float bottomFor(float scaledHeight) {
		return Math.max(0.6F, Math.min(BOTTOM_Y, TOP_LIMIT - scaledHeight));
	}

	/**
	 * Tercera persona. La PoseStack llega en el marco del cuerpo del jugador (pies, +Z delante, escala 1) y queda lista
	 * para dibujar la entidad en (0,0,0).
	 */
	public static void placeThirdPerson(PoseStack matrix, Player player, Entity entity, float partialTicks) {
		CocConfig config = CocConfig.get();
		float playerScale = 1.0F / SizeHelper.getPlayerScaleFactor(player);
		float k = scaleFor(entity, player);
		float height = SizeHelper.getEntityHeight(entity) * k;
		float width = SizeHelper.getEntityWidth(entity) * k;
		float y = bottomFor(height) + (float) config.hugOffsetY;
		float z = CHEST_FRONT_Z + width / 2.0F + (float) config.hugOffsetZ;
		float x = -(float) config.hugOffsetX;
		matrix.translate(x * playerScale, y * playerScale, z * playerScale);
		animate(matrix, player, partialTicks, height);
		matrix.scale(k * playerScale, k * playerScale, k * playerScale);
		resetRotation(entity);
	}

	/** Balanceo al caminar y respiración (ambos desactivables). */
	private static void animate(PoseStack matrix, Player player, float partialTicks, float height) {
		CocConfig config = CocConfig.get();
		if (config.hugWalkSway) {
			float pos = player.walkAnimation.position(partialTicks);
			float speed = Math.min(player.walkAnimation.speed(partialTicks), 1.0F);
			matrix.translate(0.0F, Math.abs(Mth.cos(pos * 0.6662F)) * 0.035F * speed, 0.0F);
			matrix.mulPose(Axis.ZP.rotationDegrees(Mth.sin(pos * 0.6662F) * 4.0F * speed));
		}
		if (config.hugBreathing) {
			float t = player.tickCount + partialTicks;
			float breath = 1.0F + Mth.sin(t * 0.09F) * 0.025F;
			matrix.scale(1.0F + (breath - 1.0F) * 0.5F, breath, 1.0F + (breath - 1.0F) * 0.5F);
		}
	}

	private static void resetRotation(Entity entity) {
		entity.setYRot(0.0F);
		entity.yRotO = 0.0F;
		entity.setXRot(0.0F);
		entity.xRotO = 0.0F;
		entity.setYHeadRot(0.0F);
		if (entity instanceof LivingEntity living) {
			living.yBodyRot = 0.0F;
			living.yBodyRotO = 0.0F;
			living.yHeadRotO = 0.0F;
			living.hurtTime = 0;
		}
	}

	// --- primera persona ---------------------------------------------------------------------------------

	/**
	 * Primera persona (PoseStack de la mano: cámara en el origen, -Z delante). Dibuja los dos brazos rodeando al Pokémon
	 * y el Pokémon delante del pecho, en la parte baja de la pantalla.
	 */
	public static void drawFirstPerson(Player player, Entity entity, MultiBufferSource buffer, PoseStack matrix, int light, float partialTicks) {
		Minecraft mc = Minecraft.getInstance();
		EntityRenderDispatcher manager = mc.getEntityRenderDispatcher();
		CocConfig config = CocConfig.get();
		var exact = CarryRenderHelper.getExactPos(player, partialTicks);
		entity.setPos(exact.x, exact.y, exact.z);

		if (player instanceof AbstractClientPlayer clientPlayer && manager.getRenderer(clientPlayer) instanceof PlayerRenderer renderer) {
			drawFirstPersonArm(matrix, buffer, light, clientPlayer, renderer, true);
			drawFirstPersonArm(matrix, buffer, light, clientPlayer, renderer, false);
		}

		float k = scaleFor(entity, player) * 0.85F;
		float height = SizeHelper.getEntityHeight(entity) * k;
		float width = SizeHelper.getEntityWidth(entity) * k;
		matrix.pushPose();
		// Pokémon en la parte baja de la pantalla, delante de la cámara, sin tapar la mira (altura máxima limitada por scaleFor).
		float bottom = -0.6F + (float) config.hugOffsetY;
		matrix.translate((float) config.hugOffsetX, bottom, -0.6F - width / 2.0F - (float) config.hugOffsetZ);
		matrix.mulPose(Axis.YP.rotationDegrees(180.0F)); // mirando hacia fuera (de espaldas a la cámara)
		animate(matrix, player, partialTicks, height);
		matrix.scale(k, k, k);
		resetRotation(entity);
		manager.setRenderShadow(false);
		try {
			manager.render(entity, 0.0, 0.0, 0.0, 0.0F, 0.0F, matrix, buffer, light);
		} catch (RuntimeException ignored) {
			// Igual que Carry On: un fallo de render de un modelo no debe tirar el juego.
		}
		manager.setRenderShadow(true);
		matrix.popPose();
	}

	/** Brazo en primera persona: como el de vanilla (ItemInHandRenderer.renderPlayerArm) pero más bajo y girado hacia dentro. */
	private static void drawFirstPersonArm(PoseStack matrix, MultiBufferSource buffer, int light, AbstractClientPlayer player,
			PlayerRenderer renderer, boolean right) {
		float side = right ? 1.0F : -1.0F;
		matrix.pushPose();
		matrix.translate(side * 0.47F, -0.6F, -0.66F);
		matrix.mulPose(Axis.YP.rotationDegrees(side * 58.0F));
		matrix.translate(side * -1.0F, 3.6F, 3.5F);
		matrix.mulPose(Axis.ZP.rotationDegrees(side * 120.0F));
		matrix.mulPose(Axis.XP.rotationDegrees(200.0F));
		matrix.mulPose(Axis.YP.rotationDegrees(side * -135.0F));
		matrix.translate(side * 5.6F, 0.0F, 0.0F);
		drawingFirstPersonArms = true;
		try {
			if (right) {
				renderer.renderRightHand(matrix, buffer, light, player);
			} else {
				renderer.renderLeftHand(matrix, buffer, light, player);
			}
		} finally {
			drawingFirstPersonArms = false;
		}
		matrix.popPose();
	}
}
