package pl.pabilo8.immersiveintelligence.common.block.simple;

import blusunrize.immersiveengineering.api.IEProperties;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.common.util.block.BlockIIBase;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.IIBlockEnum;
import pl.pabilo8.immersiveintelligence.common.util.block.ItemBlockIIBase;
import pl.pabilo8.immersiveintelligence.common.util.item.IICategory;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;

/**
 * Supplies the finishes and collision shapes for catwalks and stairs.
 *
 * @param <E> The finishes available for this block ID.
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.2
 * @since 28.12.2026
 */
@ParametersAreNonnullByDefault
public abstract class BlockIICatwalkBase<E extends Enum<E> & IIBlockEnum> extends BlockIIBase<E>
{
	private final String blockstateName;

	protected BlockIICatwalkBase(String name, Class<E> types, Material material, IProperty<?>... properties)
	{
		super(material==Material.WOOD?"wooden_"+name: name, PropertyEnum.create("type", types), material, ItemBlockIIBase::new,
				IEProperties.FACING_HORIZONTAL, properties);
		this.blockstateName = name;
		setHardness(3.0F);
		setResistance(15.0F);
		setCategory(IICategory.RESOURCES);
		setFullCube(false);
		setLightOpacity(0);
		setBlockLayer(BlockRenderLayer.CUTOUT_MIPPED);
		if(material==Material.WOOD)
			setHarvestLevel("axe", 0);
		else
			setHarvestLevel("pickaxe", 1);
	}

	@Override
	public String getMappingsName()
	{
		return blockstateName;
	}

	protected abstract AxisAlignedBB[] getBoxes(IBlockState state, IBlockAccess world, BlockPos pos);

	@Override
	public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox, List<AxisAlignedBB> boxes, @Nullable Entity entity, boolean isActualState)
	{
		for(AxisAlignedBB box : getBoxes(state, world, pos))
			addCollisionBoxToList(pos, entityBox, boxes, box);
	}

	@Nullable
	@Override
	public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start, Vec3d end)
	{
		RayTraceResult closest = null;
		for(AxisAlignedBB box : getBoxes(state, world, pos))
		{
			RayTraceResult hit = rayTrace(pos, start, end, box);
			if(hit!=null&&(closest==null||hit.hitVec.squareDistanceTo(start) < closest.hitVec.squareDistanceTo(start)))
				closest = hit;
		}
		return closest;
	}

	@Nonnull
	@Override
	public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing side)
	{
		return BlockFaceShape.UNDEFINED;
	}

	public enum CatwalkType implements IIBlockEnum
	{
		STEEL, STEEL_CHAIN,
		ALUMINIUM, ALUMINIUM_CHAIN
	}
}
