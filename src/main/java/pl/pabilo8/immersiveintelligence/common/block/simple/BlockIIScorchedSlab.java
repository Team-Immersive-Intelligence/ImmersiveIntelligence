package pl.pabilo8.immersiveintelligence.common.block.simple;

import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockSlab.EnumBlockHalf;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorched.ScorchedType;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorchedSlab.SlabType;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIIBase;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockEnum;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockProperties;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.TernaryValue;
import pl.pabilo8.immersiveintelligence.common.util.block.ItemBlockIIBase;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Stores the material and occupied half of a scorched slab or stair.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 29.12.2026
 */
@ParametersAreNonnullByDefault
public class BlockIIScorchedSlab extends BlockIIBase<SlabType>
{
	private static final AxisAlignedBB BOTTOM = new AxisAlignedBB(0, 0, 0, 1, 0.5, 1);
	private static final AxisAlignedBB TOP = new AxisAlignedBB(0, 0.5, 0, 1, 1, 1);

	public BlockIIScorchedSlab()
	{
		super("scorched_slab", PropertyEnum.create("type", SlabType.class), Material.ROCK, ItemBlockIIBase::new, BlockSlab.HALF);
		setSubMaterial(SlabType.PLANKS, Material.WOOD);
		setHardness(0.5f);
		setLightOpacity(0);
	}

	@Override
	@Nonnull
	public IBlockState getStateFromMeta(int meta)
	{
		return super.getStateFromMeta(meta&7).withProperty(BlockSlab.HALF, (meta&8)==0?EnumBlockHalf.BOTTOM: EnumBlockHalf.TOP);
	}

	@Override
	@Nonnull
	public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ,
											int meta, EntityLivingBase placer, EnumHand hand)
	{
		boolean top = facing==EnumFacing.DOWN||(facing!=EnumFacing.UP&&hitY > 0.5f);
		return getStateFromMeta(meta).withProperty(BlockSlab.HALF, top?EnumBlockHalf.TOP: EnumBlockHalf.BOTTOM);
	}

	@Override
	public int getMetaFromState(@Nullable IBlockState state)
	{
		if(state==null||state.getBlock()!=this)
			return 0;
		return damageDropped(state)|(state.getValue(BlockSlab.HALF)==EnumBlockHalf.TOP?8: 0);
	}

	@Override
	@Nonnull
	@SuppressWarnings("deprecation")
	public Material getMaterial(IBlockState state)
	{
		return state.getValue(property)==SlabType.PLANKS?Material.WOOD: Material.ROCK;
	}

	@Override
	@Nonnull
	@SuppressWarnings("deprecation")
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return state.getValue(BlockSlab.HALF)==EnumBlockHalf.TOP?TOP: BOTTOM;
	}

	@Override
	@Nonnull
	@SuppressWarnings("deprecation")
	public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side)
	{
		return isSideSolid(state, world, pos, side)?BlockFaceShape.SOLID: BlockFaceShape.UNDEFINED;
	}

	@Override
	public boolean isSideSolid(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side)
	{
		return side==(isTopSolid(state)?EnumFacing.UP: EnumFacing.DOWN);
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isTopSolid(IBlockState state)
	{
		return state.getValue(BlockSlab.HALF)==EnumBlockHalf.TOP;
	}

	@Override
	public int damageDropped(IBlockState state)
	{
		return state.getValue(property).getMeta();
	}

	@Override
	public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player)
	{
		return true;
	}

	@Override
	@Nonnull
	protected ItemStack getSilkTouchDrop(IBlockState state)
	{
		return getStack(state.getValue(property));
	}

	@Override
	public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune)
	{
		drops.add(state.getValue(property)==SlabType.PLANKS?BlockIIScorched.getCokeDust(): IIContent.blockScorched.getStack(ScorchedType.SILT));
	}

	public enum SlabType implements IIBlockEnum
	{
		@IIBlockProperties(hidden = TernaryValue.TRUE, hardness = 1.5f, harvestLevel = 0)
		COBBLESTONE(ScorchedType.COBBLESTONE),
		@IIBlockProperties(hidden = TernaryValue.TRUE, hardness = 1.5f, harvestLevel = 0)
		STONE(ScorchedType.STONE),
		@IIBlockProperties(hidden = TernaryValue.TRUE, hardness = 1.5f, harvestLevel = 0)
		BRICKS(ScorchedType.BRICKS),
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		PLANKS(ScorchedType.PLANKS);

		public final ScorchedType fullBlock;

		SlabType(ScorchedType fullBlock)
		{
			this.fullBlock = fullBlock;
		}
	}
}
