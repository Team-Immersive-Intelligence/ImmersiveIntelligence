package pl.pabilo8.immersiveintelligence.api;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.Fluid;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Decontaminator;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Registers surface treatments and applies them to loaded terrain.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public final class DecontaminatorHandler
{
	private static final Map<String, List<Treatment>> treatments = new HashMap<>();

	private DecontaminatorHandler()
	{
	}

	//--- Surface Treatments ---//

	public interface Treatment
	{
		default BlockPos getSurface(World world, BlockPos column)
		{
			BlockPos surface = world.getHeight(column);
			return world.isAirBlock(surface)?surface.down(): surface;
		}

		boolean matches(World world, BlockPos pos, IBlockState state);

		/**
		 * Returns the volume in mB for one pass, before spraying starts.
		 */
		default int getDose(int available)
		{
			return Decontaminator.dose;
		}

		/**
		 * Applies a completed pass using the volume dispensed in mB.
		 */
		boolean apply(WorldServer world, BlockPos pos, IBlockState state, int dose);
	}

	//--- Treatment Registration ---//

	public static void register(String fluidName, Treatment treatment)
	{
		treatments.computeIfAbsent(fluidName, key -> new ArrayList<>()).add(treatment);
	}

	public static void register(Fluid fluid, IBlockState from, IBlockState to)
	{
		register(fluid.getName(), new Treatment()
		{
			@Override
			public boolean matches(World world, BlockPos pos, IBlockState state)
			{
				return state.equals(from);
			}

			@Override
			public boolean apply(WorldServer world, BlockPos pos, IBlockState state, int dose)
			{
				return world.setBlockState(pos, to, 3);
			}
		});
	}

	//--- Target Selection ---//

	public static boolean accepts(Fluid fluid)
	{
		return treatments.containsKey(fluid.getName());
	}

	@Nullable
	public static BlockPos findTarget(World world, BlockPos column, Fluid fluid, Predicate<BlockPos> reserved)
	{
		List<Treatment> candidates = treatments.get(fluid.getName());
		if(candidates==null||!world.isBlockLoaded(column))
			return null;
		for(Treatment treatment : candidates)
		{
			//Check the treatment surface
			BlockPos pos = treatment.getSurface(world, column);
			if(pos.getY() >= 0&&!reserved.test(pos)&&world.isBlockLoaded(pos)&&!world.isAirBlock(pos)
					&&treatment.matches(world, pos, world.getBlockState(pos)))
				return pos;
		}
		return null;
	}

	@Nullable
	public static Treatment getTreatment(World world, BlockPos pos, Fluid fluid)
	{
		List<Treatment> candidates = treatments.get(fluid.getName());
		if(candidates==null||!world.isBlockLoaded(pos))
			return null;
		IBlockState state = world.getBlockState(pos);
		for(Treatment treatment : candidates)
			if(treatment.matches(world, pos, state))
				return treatment;
		return null;
	}
}
