package pl.pabilo8.immersiveintelligence.client.render.metal_device;

import blusunrize.immersiveengineering.client.ClientUtils;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Tuple;
import net.minecraftforge.client.model.obj.OBJModel;
import pl.pabilo8.immersiveintelligence.client.IIClientUtils;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTCachedModel;
import pl.pabilo8.immersiveintelligence.client.util.amt.models.AMTCachedModelBuilder;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IITileRenderer;
import pl.pabilo8.immersiveintelligence.client.util.amt.renderer.IITileRenderer.RegisteredTileRenderer;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.block.data_device.tileentity.TileEntityCircuitMount;
import pl.pabilo8.immersiveintelligence.common.item.data.ItemIIFunctionalCircuit.CircuitTypes;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;

/**
 * Renders the circuit installed in a Circuit Mount.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 02.12.2026
 */
@RegisteredTileRenderer(name = "connector/circuit_mount", clazz = TileEntityCircuitMount.class)
public class CircuitMountRenderer extends IITileRenderer<TileEntityCircuitMount>
{
	private static final ResLoc CIRCUIT_TEXTURE = IIReference.RES_II.with("blocks/multiblock/circuits/circuit_");
	private AMTCachedModel<TileEntityCircuitMount> circuitModel;

	@Override
	protected boolean shouldNotRender(TileEntityCircuitMount tile)
	{
		return tile==null||tile.circuit.getItem()!=IIContent.itemCircuit;
	}

	@Override
	protected Tuple<IBlockState, IBakedModel> getModelFromBlockState(TileEntityCircuitMount tile)
	{
		return ACCEPTABLE;
	}

	@Override
	public void draw(TileEntityCircuitMount tile, BufferBuilder buffer, float partialTicks, Tessellator tessellator)
	{
		//Get cached model for circuit type
		circuitModel.getVariant(tile, IIContent.itemCircuit.stackToSub(tile.circuit).tier);

		//Apply transforms and draw model
		applyStandardRotation(tile.facing);
		IIClientUtils.bindAtlas();
		circuitModel.render(tessellator, buffer);
	}

	@Override
	protected void applyStandardRotation(EnumFacing facing)
	{
		GlStateManager.translate(.5, .5, .5);
		GlStateManager.rotate(180-facing.getHorizontalAngle(), 0, 1, 0);
		GlStateManager.rotate(90, 1, 0, 0);
		GlStateManager.translate(0, -.5, 0);
	}

	@Override
	public void compileModels(IBlockState state, OBJModel model)
	{
		ResLoc resModel = IIReference.RES_BLOCK_MODEL.with("connector/mounted_circuit_dynamic.obj");
		this.circuitModel = AMTCachedModelBuilder.startTileEntityModel(TileEntityCircuitMount.class)
				.withModel(resModel)
				.withHeader(resModel.withExtension(ResLoc.EXT_OBJAMT))
				.withTextureProvider((texture, tile) -> {
					if(tile!=null&&texture.equals(CIRCUIT_TEXTURE.with("basic")))
						return ClientUtils.getSprite(CIRCUIT_TEXTURE.with(IIContent.itemCircuit.stackToSub(tile.circuit).tier.getName()));
					return ClientUtils.getSprite(texture);
				})
				.build();
	}

	@Override
	public void registerSprites(TextureMap map)
	{
		super.registerSprites(map);
		for(CircuitTypes tier : CircuitTypes.values())
			map.registerSprite(CIRCUIT_TEXTURE.with(tier.getName()));
	}

	@Override
	protected void nullifyModels()
	{
		if(circuitModel!=null)
		{
			circuitModel.clear();
			circuitModel = null;
		}
	}
}
