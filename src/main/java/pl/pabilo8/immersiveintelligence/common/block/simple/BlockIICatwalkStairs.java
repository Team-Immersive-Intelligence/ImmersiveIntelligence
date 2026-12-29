package pl.pabilo8.immersiveintelligence.common.block.simple;

import blusunrize.immersiveengineering.api.IEProperties;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockEnum;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Connects decks one block apart in height with two grated steps.
 *
 * @param <E> The finishes available for this block ID.
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.2
 * @since 28.12.2026
 */
@ParametersAreNonnullByDefault
public class BlockIICatwalkStairs<E extends Enum<E> & IIBlockEnum> extends BlockIICatwalkBase<E>
{
	private static final AxisAlignedBB[][] BOXES = new AxisAlignedBB[4][];

	static
	{
		for(EnumFacing facing : EnumFacing.HORIZONTALS)
		{
			boolean positive = facing.getAxisDirection()==EnumFacing.AxisDirection.POSITIVE;
			double low = positive?0: .5;
			double high = positive?.5: 0;
			boolean alongX = facing.getAxis()==EnumFacing.Axis.X;
			BOXES[facing.getHorizontalIndex()] = new AxisAlignedBB[]{
					box(alongX, .125, .25, low, .875, .5),
					box(alongX, .125, .75, high, .875, 1),
					box(alongX, 0, 0, low, .125, 2),
					box(alongX, .875, 0, low, 1, 2),
					box(alongX, 0, .5, high, .125, 2.5),
					box(alongX, .875, .5, high, 1, 2.5)
			};
		}
	}

	public BlockIICatwalkStairs(Class<E> types, Material material)
	{
		super("catwalk_stairs", types, material);
	}

	private static AxisAlignedBB box(boolean alongX, double left, double bottom, double start, double right, double top)
	{
		return alongX?new AxisAlignedBB(start, bottom, left, start+.5, top, right):
				new AxisAlignedBB(left, bottom, start, right, top, start+.5);
	}

	static boolean isLanding(IBlockState state, EnumFacing ascent)
	{
		return state.getBlock() instanceof BlockIICatwalkStairs<?>&&state.getValue(IEProperties.FACING_HORIZONTAL)==ascent;
	}

	@Override
	protected AxisAlignedBB[] getBoxes(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return BOXES[state.getValue(IEProperties.FACING_HORIZONTAL).getHorizontalIndex()];
	}

	@Nonnull
	@Override
	public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer, EnumHand hand)
	{
		return super.getStateFromMeta(meta).withProperty(IEProperties.FACING_HORIZONTAL, placer.getHorizontalFacing());
	}

	@Nonnull
	@Override
	public IBlockState getStateFromMeta(int meta)
	{
		// Keep the original chain bit and facing bits. Bit 3 selects aluminium.
		int type = (meta&1)|((meta&8)>>2);
		return super.getStateFromMeta(type).withProperty(IEProperties.FACING_HORIZONTAL, EnumFacing.getHorizontal((meta>>1)&3));
	}

	@Override
	public int getMetaFromState(@Nullable IBlockState state)
	{
		if(state==null||state.getBlock()!=this)
			return 0;
		int type = super.getMetaFromState(state);
		return (type&1)|((type&2)<<2)|(state.getValue(IEProperties.FACING_HORIZONTAL).getHorizontalIndex()<<1);
	}

	@Override
	public int damageDropped(IBlockState state)
	{
		return state.getValue(property).getMeta();
	}

	@Nonnull
	@Override
	public IBlockState withRotation(IBlockState state, Rotation rotation)
	{
		return state.withProperty(IEProperties.FACING_HORIZONTAL, rotation.rotate(state.getValue(IEProperties.FACING_HORIZONTAL)));
	}

	@Nonnull
	@Override
	public IBlockState withMirror(IBlockState state, Mirror mirror)
	{
		return withRotation(state, mirror.toRotation(state.getValue(IEProperties.FACING_HORIZONTAL)));
	}
}
