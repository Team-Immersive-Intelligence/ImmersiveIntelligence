package pl.pabilo8.immersiveintelligence.client.render.entity;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.MathHelper;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTLoader;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.animation.IIAnimationCompiledMap;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.parts.AMT;
import pl.pabilo8.immersiveintelligence.client.util.amt.parts.AMTLocator;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IIEntityRenderer;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IIEntityRenderer.RegisteredEntityRenderer;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Decontaminator;
import pl.pabilo8.immersiveintelligence.common.entity.vehicle.EntityDecontaminationDrone;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

/**
 * Animates the twin rotors and banks the aircraft through turns.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
@RegisteredEntityRenderer(clazz = EntityDecontaminationDrone.class, name = "decontamination_drone")
public class DecontaminationDroneRenderer extends IIEntityRenderer<EntityDecontaminationDrone>
{
	private static final ResLoc MODEL = IIReference.RES_ENTITY_MODEL.with("decontaminator_drone/decontaminator_drone");

	private AMTModel model;
	private IIAnimationCompiledMap rotors, forward, ascend, descend, left, right, sprinkler;

	public DecontaminationDroneRenderer(RenderManager render)
	{
		super(render);
	}

	@Override
	public void draw(EntityDecontaminationDrone drone, BufferBuilder buf, float partialTicks, Tessellator tes)
	{
		//Apply rotation
		model.defaultize();
		float turn = MathHelper.wrapDegrees(drone.rotationYaw-drone.prevRotationYaw);
		float yaw = drone.prevRotationYaw+partialTicks*turn;
		GlStateManager.rotate(-yaw-90, 0, 1, 0);

		//Animate rotors and sprinkler
		rotors.apply(((drone.ticksExisted%4)+partialTicks)/4f);
		sprinkler.apply(AMTUtils.getAnimationProgress(drone.sprayTicks, Decontaminator.sprayTicks, false, partialTicks));

		//Apply ascend/descend or forward flying animation
		if(Math.abs(drone.motionY) > 0.02)
			(drone.motionY > 0?ascend: descend).apply(Math.min(1, (float)Math.abs(drone.motionY)*4));
		else
			forward.apply(Math.min(1, MathHelper.sqrt(drone.motionX*drone.motionX+drone.motionZ*drone.motionZ)*4));

		//Turning animation
		(turn < 0?left: right).apply(Math.min(1, Math.abs(turn)/8));

		//Finally, render
		model.render(tes, buf);
	}

	@Override
	public void compileModels()
	{
		//Load drone model
		this.model = new AMTModel(DefaultVertexFormats.BLOCK, MODEL.withExtension(ResLoc.EXT_OBJ), header -> new AMT[]{
				new AMTLocator("bank", header)
		});

		//Bind flight animations
		rotors = animation("rotors");
		forward = animation("forward");
		ascend = animation("ascend");
		descend = animation("descend");
		left = animation("turn_left");
		right = animation("turn_right");
		sprinkler = animation("sprinkler");
	}

	private IIAnimationCompiledMap animation(String name)
	{
		return IIAnimationCompiledMap.create(model, IIReference.RES_II.with("decontaminator_drone/", name));
	}

	@Override
	public void registerSprites(TextureMap map)
	{
		super.registerSprites(map);
		AMTLoader.preloadTexturesFromMTL(MODEL.withExtension(ResLoc.EXT_MTL), map);
	}

	@Override
	protected void nullifyModels()
	{
		this.model = AMTUtils.disposeOf(this.model);
	}
}
