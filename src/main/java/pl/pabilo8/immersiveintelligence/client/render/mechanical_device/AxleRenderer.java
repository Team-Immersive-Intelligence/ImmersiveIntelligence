package pl.pabilo8.immersiveintelligence.client.render.mechanical_device;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.model.obj.OBJModel;
import pl.pabilo8.immersiveintelligence.api.rotary.IIRotaryUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.AMTUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.animation.IIAnimationCompiledMap;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.parts.AMT;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IITileRenderer;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IITileRenderer.RegisteredTileRenderer;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityAxleAluminium;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityAxleBase;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityAxleSteel;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityAxleWooden;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;

/**
 * Rotates the axle model about its placement axis.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 21.12.2026
 */
@RegisteredTileRenderer(name = "mechanical/wooden_axle", clazz = TileEntityAxleWooden.class)
@RegisteredTileRenderer(name = "mechanical/steel_axle", clazz = TileEntityAxleSteel.class)
@RegisteredTileRenderer(name = "mechanical/aluminium_axle", clazz = TileEntityAxleAluminium.class)
public class AxleRenderer extends IITileRenderer<TileEntityAxleBase>
{
	private AMTModel model;
	private IIAnimationCompiledMap rotation;
	private AMT endPositive, endNegative;
	private final BlockPos.MutableBlockPos neighbour = new BlockPos.MutableBlockPos();

	//--- Rendering ---//

	@Override
	public void draw(TileEntityAxleBase te, BufferBuilder buf, float partialTicks, Tessellator tes)
	{
		//Apply facing
		applyStandardRotation(te.facing);

		//Apply shaft rotation
		float progress = te.getDisplayedRotationProgress(partialTicks);
		rotation.apply(IIRotaryUtils.shouldRotateClockwise(te.facing)?progress: 1-progress);

		//Hide or show the ports at the ends
		if(endNegative!=null)
			endNegative.setVisible(shouldShowEnd(te, te.facing));
		if(endPositive!=null)
			endPositive.setVisible(shouldShowEnd(te, te.facing.getOpposite()));

		//Finally, render
		model.render(tes, buf);
	}

	@Override
	protected void applyStandardRotation(EnumFacing facing)
	{
		if(facing.getAxis().isHorizontal())
			super.applyStandardRotation(facing);
		else
		{
			GlStateManager.translate(.5, .5, .5);
			GlStateManager.rotate(facing==EnumFacing.UP?-90: 90, 1, 0, 0);
			GlStateManager.translate(-.5, -.5, -.5);
		}
	}

	private boolean shouldShowEnd(TileEntityAxleBase te, EnumFacing side)
	{
		World world = te.getWorld();
		neighbour.setPos(te.getPos()).move(side);
		if(!world.isBlockLoaded(neighbour))
			return false;

		IBlockState state = world.getBlockState(neighbour);
		if(state.getBlock()==te.getBlockType())
			return state.getBlock().getMetaFromState(state)!=te.getBlockMetadata();
		return !state.getBlock().isAir(state, world, neighbour);
	}

	//--- Models ---//

	@Override
	public void compileModels(IBlockState state, OBJModel model)
	{
		this.model = new AMTModel(DefaultVertexFormats.BLOCK, model);

		//Parts
		this.endPositive = this.model.getPartRecursive("end_positive");
		this.endNegative = this.model.getPartRecursive("end_negative");

		//Animations
		this.rotation = IIAnimationCompiledMap.create(this.model, IIReference.RES_II.with("axle/rotate"));
	}

	@Override
	protected void nullifyModels()
	{
		AMTUtils.disposeOf(model);
	}
}
