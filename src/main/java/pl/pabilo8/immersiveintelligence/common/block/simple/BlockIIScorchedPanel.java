package pl.pabilo8.immersiveintelligence.common.block.simple;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.common.block.simple.BlockIIScorchedPanel.PanelType;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIIBase;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockEnum;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockProperties;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.TernaryValue;
import pl.pabilo8.immersiveintelligence.common.util.block.ItemBlockIIBase;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Represents the vertical remains of doors, ladders and open trapdoors.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 28.12.2026
 */
@ParametersAreNonnullByDefault
public class BlockIIScorchedPanel extends BlockIIBase<PanelType>
{
	// Horizontal indices are south, west, north and east.
	private static final AxisAlignedBB[] BOUNDS = {
			new AxisAlignedBB(0, 0, 0, 1, 1, 0.1875),
			new AxisAlignedBB(0.8125, 0, 0, 1, 1, 1),
			new AxisAlignedBB(0, 0, 0.8125, 1, 1, 1),
			new AxisAlignedBB(0, 0, 0, 0.1875, 1, 1)
	};

	public BlockIIScorchedPanel()
	{
		super("scorched_panel", PropertyEnum.create("type", PanelType.class), Material.WOOD, ItemBlockIIBase::new, BlockHorizontal.FACING);
		setHardness(1f);
		setLightOpacity(0);
		setBlockLayer(BlockRenderLayer.CUTOUT_MIPPED);
	}

	@Override
	@Nonnull
	public IBlockState getStateFromMeta(int meta)
	{
		// The low two bits select the panel. The high two bits store its facing.
		return super.getStateFromMeta(meta&3).withProperty(BlockHorizontal.FACING, EnumFacing.getHorizontal(meta>>2));
	}

	@Override
	public int getMetaFromState(@Nullable IBlockState state)
	{
		if(state==null||state.getBlock()!=this)
			return 0;
		return damageDropped(state)|(state.getValue(BlockHorizontal.FACING).getHorizontalIndex()<<2);
	}

	@Override
	@Nonnull
	@SuppressWarnings("deprecation")
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return BOUNDS[state.getValue(BlockHorizontal.FACING).getHorizontalIndex()];
	}

	@Override
	public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player)
	{
		return true;
	}

	@Override
	public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune)
	{
		drops.add(BlockIIScorched.getCokeDust());
	}

	@Override
	public int damageDropped(IBlockState state)
	{
		return state.getValue(property).getMeta();
	}

	@Override
	@Nonnull
	protected ItemStack getSilkTouchDrop(IBlockState state)
	{
		return getStack(state.getValue(property));
	}

	public enum PanelType implements IIBlockEnum
	{
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		DOOR_BOTTOM,
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		DOOR_TOP,
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		LADDER,
		@IIBlockProperties(hidden = TernaryValue.TRUE)
		TRAPDOOR
	}
}
