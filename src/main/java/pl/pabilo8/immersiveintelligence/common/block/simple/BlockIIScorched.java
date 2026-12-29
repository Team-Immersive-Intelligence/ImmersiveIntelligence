package pl.pabilo8.immersiveintelligence.common.block.simple;

import blusunrize.immersiveengineering.common.IEContent;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IColouredBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ColorizerGrass;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeColorHelper;
import pl.pabilo8.immersiveintelligence.api.protection.protection.RadiationHandler;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorched.ScorchedType;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIIBase;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockEnum;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockProperties;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.TernaryValue;
import pl.pabilo8.immersiveintelligence.common.util.block.ItemBlockIIBase;
import pl.pabilo8.immersiveintelligence.common.util.item.IICategory;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Random;

/**
 * Represents scorched blocks and silt. Exposed soil recovers in stages.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 28.12.2026
 */
@ParametersAreNonnullByDefault
public class BlockIIScorched extends BlockIIBase<ScorchedType> implements IColouredBlock
{
	public BlockIIScorched()
	{
		super("scorched", PropertyEnum.create("type", ScorchedType.class), Material.GROUND, ItemBlockIIBase::new);
		setFullCube(true);
		setLightOpacity(255);
		setHardness(0.5f);
		setTickRandomly(true);
		setSubBlockLayer(ScorchedType.SILT, BlockRenderLayer.CUTOUT_MIPPED);
		setSubBlockLayer(ScorchedType.DIRT, BlockRenderLayer.CUTOUT_MIPPED);
		setSubBlockLayer(ScorchedType.DIRT_DARK, BlockRenderLayer.CUTOUT_MIPPED);
		setSubBlockLayer(ScorchedType.GRASS, BlockRenderLayer.CUTOUT_MIPPED);
		for(ScorchedType type : enumValues)
		{
			setSubMaterial(type, type.material);
			if(type.bounds!=FULL_BLOCK_AABB||type==ScorchedType.SCAFFOLDING)
				setSubBlockLayer(type, BlockRenderLayer.CUTOUT_MIPPED);
		}
	}

	@Override
	@SuppressWarnings("deprecation")
	@Nonnull
	public Material getMaterial(IBlockState state)
	{
		return state.getValue(property).material;
	}

	@Override
	@SuppressWarnings("deprecation")
	@Nonnull
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return state.getValue(property).bounds;
	}

	@Override
	public void updateTick(World world, BlockPos pos, IBlockState state, Random rand)
	{
		if(world.isRemote||rand.nextInt(16)!=0)
			return;
		//Do not regrow irradiated blocks
		if(RadiationHandler.INSTANCE.getRadiationAt(world, pos) > 0.85f)
			return;

		IBlockState recovered = switch(state.getValue(property))
		{
			case DIRT_DARK -> state.withProperty(property, ScorchedType.DIRT);
			case DIRT -> state.withProperty(property, ScorchedType.GRASS);
			case GRASS -> Blocks.GRASS.getDefaultState();
			default -> null;
		};
		if(recovered==null||!world.isAreaLoaded(pos, 1))
			return;

		BlockPos above = pos.up();
		if(world.getLightFromNeighbors(above) >= 9&&world.getBlockState(above).getLightOpacity(world, above) <= 2)
			world.setBlockState(pos, recovered, 3);
	}

	@Override
	public boolean hasCustomBlockColours()
	{
		return true;
	}

	@Override
	public int getRenderColour(IBlockState state, @Nullable IBlockAccess world, @Nullable BlockPos pos, int tintIndex)
	{
		ScorchedType type = state.getValue(property);
		if(!(type==ScorchedType.GRASS||type==ScorchedType.DIRT)||tintIndex!=0)
			return -1;
		return world!=null&&pos!=null?BiomeColorHelper.getGrassColorAtPos(world, pos): ColorizerGrass.getGrassColor(0.5, 1);
	}

	public static ItemStack getCokeDust()
	{
		return new ItemStack(IEContent.itemMaterial, 1, 17);
	}

	@Override
	public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune)
	{
		ScorchedType type = state.getValue(property);
		drops.add(switch(type)
		{
			case DIRT, DIRT_DARK, GRASS -> new ItemStack(Blocks.DIRT);
			default -> type.isWood()?getCokeDust(): getStack(ScorchedType.SILT);
		});
	}

	public enum ScorchedType implements IIBlockEnum
	{
		@IIBlockProperties(category = IICategory.RESOURCES)
		SILT(Material.GROUND),
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		DIRT(Material.GROUND),
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		DIRT_DARK(Material.GROUND),
		@IIBlockProperties(hidden = TernaryValue.TRUE, hardness = 1.5f, harvestLevel = 0)
		STONE(Material.ROCK),
		@IIBlockProperties(hidden = TernaryValue.TRUE, hardness = 1.5f, harvestLevel = 0)
		COBBLESTONE(Material.ROCK),
		@IIBlockProperties(hidden = TernaryValue.TRUE, hardness = 1.5f, harvestLevel = 0)
		COBBLESTONE_DARK(Material.ROCK),
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		PLANKS(Material.WOOD),
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		CRATE(Material.WOOD),
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		BARREL(Material.WOOD),
		@IIBlockProperties(hidden = TernaryValue.TRUE, fullCube = TernaryValue.FALSE, opacity = 0)
		SCAFFOLDING(Material.WOOD),
		@IIBlockProperties(hidden = TernaryValue.TRUE, fullCube = TernaryValue.FALSE, opacity = 0)
		TRAPDOOR_BOTTOM(Material.WOOD, new AxisAlignedBB(0, 0, 0, 1, 0.1875, 1)),
		@IIBlockProperties(hidden = TernaryValue.TRUE, fullCube = TernaryValue.FALSE, opacity = 0)
		TRAPDOOR_TOP(Material.WOOD, new AxisAlignedBB(0, 0.8125, 0, 1, 1, 1)),
		@IIBlockProperties(hidden = TernaryValue.TRUE, fullCube = TernaryValue.FALSE, opacity = 0)
		RAIL_NS(Material.CIRCUITS, new AxisAlignedBB(0, 0, 0, 1, 0.125, 1)),
		@IIBlockProperties(hidden = TernaryValue.TRUE, fullCube = TernaryValue.FALSE, opacity = 0)
		RAIL_EW(Material.CIRCUITS, RAIL_NS.bounds),
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		GRASS(Material.GRASS),
		@IIBlockProperties(hidden = TernaryValue.TRUE, hardness = 1.5f, harvestLevel = 0)
		BRICKS(Material.ROCK);

		private final Material material;
		private final AxisAlignedBB bounds;

		ScorchedType(Material material)
		{
			this(material, FULL_BLOCK_AABB);
		}

		ScorchedType(Material material, AxisAlignedBB bounds)
		{
			this.material = material;
			this.bounds = bounds;
		}

		public boolean isWood()
		{
			return material==Material.WOOD;
		}
	}
}
