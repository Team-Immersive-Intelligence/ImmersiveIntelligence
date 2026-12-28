package pl.pabilo8.immersiveintelligence.common.block.simple;

import blusunrize.immersiveengineering.api.IEProperties;
import lombok.AllArgsConstructor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.common.util.ISerializableEnum;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockEnum;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Connects grated decks and fits guard rails to their exposed edges.
 *
 * @param <E> Block enum
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.2
 * @since 28.12.2026
 */
@ParametersAreNonnullByDefault
public class BlockIICatwalk<E extends Enum<E> & IIBlockEnum> extends BlockIICatwalkBase<E>
{
	private static final PropertyEnum<CatwalkLayout> LAYOUT = PropertyEnum.create("layout", CatwalkLayout.class);
	private static final AxisAlignedBB DECK = new AxisAlignedBB(0, 0, 0, 1, .5, 1);
	private static final AxisAlignedBB[][] BOXES = new AxisAlignedBB[256][];
	private static final CatwalkLayout[] LAYOUTS = new CatwalkLayout[256];
	private static final EnumFacing[] ROTATIONS = new EnumFacing[256];

	static
	{
		AxisAlignedBB[] parts = {
				new AxisAlignedBB(0, .5, 0, 1, 1.5, .125),
				new AxisAlignedBB(.875, .5, 0, 1, 1.5, 1),
				new AxisAlignedBB(0, .5, .875, 1, 1.5, 1),
				new AxisAlignedBB(0, .5, 0, .125, 1.5, 1),
				new AxisAlignedBB(0, .5, 0, .125, 1.5, .125),
				new AxisAlignedBB(.875, .5, 0, 1, 1.5, .125),
				new AxisAlignedBB(.875, .5, .875, 1, 1.5, 1),
				new AxisAlignedBB(0, .5, .875, .125, 1.5, 1)
		};

		for(CatwalkLayout layout : CatwalkLayout.values())
		{
			int railsMask = layout.rails;
			int corners = layout.corners;
			EnumFacing facing = EnumFacing.NORTH;
			for(int i = 0; i < 4; i++)
			{
				int key = railsMask|(corners<<4);
				if(LAYOUTS[key]!=null)
					break;
				int posts = corners&~(railsMask|rotateMask(railsMask));
				BOXES[key] = makeBoxes(railsMask|(posts<<4), parts);
				LAYOUTS[key] = layout;
				ROTATIONS[key] = facing;
				railsMask = rotateMask(railsMask);
				corners = rotateMask(corners);
				facing = facing.rotateY();
			}
		}
	}

	public BlockIICatwalk(Class<E> types, Material material)
	{
		super("catwalk", types, material, LAYOUT);
	}

	private static AxisAlignedBB[] makeBoxes(int mask, AxisAlignedBB[] parts)
	{
		AxisAlignedBB[] boxes = new AxisAlignedBB[1+Integer.bitCount(mask)];
		boxes[0] = DECK;
		int index = 1;
		for(int i = 0; i < parts.length; i++)
			if((mask&(1<<i))!=0)
				boxes[index++] = parts[i];
		return boxes;
	}

	private static int rotateMask(int mask)
	{
		return ((mask<<1)&15)|(mask>>3);
	}

	private static int getConnections(IBlockAccess world, BlockPos pos)
	{
		int rails = 0;
		int joins = 0;
		int stairs = 0;
		BlockPos.MutableBlockPos adjacent = new BlockPos.MutableBlockPos();
		for(EnumFacing side : EnumFacing.HORIZONTALS)
		{
			adjacent.setPos(pos).move(side);
			IBlockState neighbour = world.getBlockState(adjacent);
			int bit = 1<<side.getOpposite().getHorizontalIndex();
			if(neighbour.getBlock() instanceof BlockIICatwalk<?>)
			{
				joins |= bit;
				continue;
			}
			if(neighbour.isSideSolid(world, adjacent, side.getOpposite()))
				continue;
			if(isStairOpening(neighbour, world.getBlockState(adjacent.move(EnumFacing.DOWN)), side))
				stairs |= bit;
			else
				rails |= bit;
		}

		int corners = getInnerCorners(world, pos, joins, adjacent);
		if(rails==0)
			corners |= stairs|rotateMask(stairs);
		else
			corners |= (rails|rotateMask(rails))&(joins|rotateMask(joins));
		return rails|(corners<<4);
	}

	private static boolean isStairOpening(IBlockState state, IBlockState below, EnumFacing side)
	{
		return BlockIICatwalkStairs.isLanding(state, side)
				||BlockIICatwalkStairs.isLanding(below, side.getOpposite());
	}

	private static int getInnerCorners(IBlockAccess world, BlockPos pos, int joins, BlockPos.MutableBlockPos diagonal)
	{
		int corners = joins&rotateMask(joins);
		if(corners==0)
			return 0;

		//Add a post only where the two neighbouring rails face the same gap.
		for(EnumFacing side : EnumFacing.HORIZONTALS)
		{
			int bit = 1<<side.getOpposite().getHorizontalIndex();
			if((corners&bit)==0)
				continue;
			EnumFacing left = side.rotateYCCW();
			diagonal.setPos(pos).move(side).move(left);
			IBlockState state = world.getBlockState(diagonal);
			if(state.getBlock() instanceof BlockIICatwalk<?>||state.isSideSolid(world, diagonal, side.getOpposite())
					||state.isSideSolid(world, diagonal, left.getOpposite()))
			{
				corners &= ~bit;
				continue;
			}
			IBlockState below = world.getBlockState(diagonal.move(EnumFacing.DOWN));
			if(isStairOpening(state, below, side)||isStairOpening(state, below, left))
				corners &= ~bit;
		}
		return corners;
	}

	@Nonnull
	@Override
	public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		int key = getConnections(world, pos);
		return state.withProperty(LAYOUT, LAYOUTS[key]).withProperty(IEProperties.FACING_HORIZONTAL, ROTATIONS[key]);
	}

	@Override
	protected AxisAlignedBB[] getBoxes(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return BOXES[getConnections(world, pos)];
	}

	@Nonnull
	@Override
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos)
	{
		return DECK;
	}

	@Nonnull
	@Override
	public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side)
	{
		return side==EnumFacing.DOWN?BlockFaceShape.SOLID: BlockFaceShape.UNDEFINED;
	}

	@SideOnly(Side.CLIENT)
	@Override
	public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side)
	{
		if(side.getAxis().isHorizontal()&&world.getBlockState(pos.offset(side)).getBlock() instanceof BlockIICatwalk<?>)
			return false;
		return super.shouldSideBeRendered(state, world, pos, side);
	}

	@AllArgsConstructor
	private enum CatwalkLayout implements ISerializableEnum
	{
		//Abandon all hope, all ye who enter here
		OPEN(0b0000, 0b0000),
		INNER_POST(0b0000, 0b0001),
		INNER_OPPOSITE(0b0000, 0b0101),
		LANDING(0b0000, 0b0011),
		LANDING_CORNER(0b0000, 0b0111),
		LANDING_ALL(0b0000, 0b1111),
		SINGLE(0b0001, 0b0000),
		SINGLE_LEFT(0b0001, 0b0001),
		SINGLE_LEFT_INNER(0b0001, 0b1001),
		SINGLE_RIGHT(0b0001, 0b0010),
		SINGLE_RIGHT_INNER(0b0001, 0b0110),
		SINGLE_BOTH(0b0001, 0b0011),
		SINGLE_BOTH_INNER_LEFT(0b0001, 0b1011),
		SINGLE_BOTH_INNER_RIGHT(0b0001, 0b0111),
		SINGLE_BOTH_INNER_PAIR(0b0001, 0b1111),
		CORNER(0b0011, 0b0000),
		CORNER_LEFT(0b0011, 0b0001),
		CORNER_RIGHT(0b0011, 0b0100),
		CORNER_BOTH(0b0011, 0b0101),
		CORNER_BOTH_INNER(0b0011, 0b1101),
		STRAIGHT(0b0101, 0b0000),
		STRAIGHT_END(0b0101, 0b0110),
		STRAIGHT_BOTH(0b0101, 0b1111),
		END(0b0111, 0b0000),
		END_JOIN(0b0111, 0b1001),
		CLOSED(0b1111, 0b0000);

		//Numbers below are mutex flags formed from bits for each side, "1" for when a part is present and "0" if it's not
		private final int rails, corners;
	}
}
