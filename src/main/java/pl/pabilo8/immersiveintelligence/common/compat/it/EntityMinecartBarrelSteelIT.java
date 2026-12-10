package pl.pabilo8.immersiveintelligence.common.compat.it;

import net.minecraft.block.Block;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.utils.minecart.EntityMinecartFluidContainer;
import pl.pabilo8.immersiveintelligence.api.utils.minecart.IMinecartBlockPickable;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 01.06.2019
 */
public class EntityMinecartBarrelSteelIT extends EntityMinecartFluidContainer implements IMinecartBlockPickable
{
	public EntityMinecartBarrelSteelIT(World worldIn)
	{
		super(worldIn);
	}

	public EntityMinecartBarrelSteelIT(World worldIn, Vec3d vv)
	{
		super(worldIn, vv);
	}

	@Override
	protected Block getCarriedBlock()
	{
		return ImmersiveTechnologyHelper.getBarrelBlock();
	}

	@Override
	protected int getBlockMetaID()
	{
		return ImmersiveTechnologyHelper.BARREL_STEEL_META;
	}

	@Override
	public boolean isGasAllowed()
	{
		return true;
	}

	@Override
	public int getMaxTemperature()
	{
		return Integer.MAX_VALUE;
	}

	@Override
	public int getTankCapacity()
	{
		return ImmersiveTechnologyHelper.getBarrelCapacity(world, ImmersiveTechnologyHelper.BARREL_STEEL_META, 24000);
	}


}
