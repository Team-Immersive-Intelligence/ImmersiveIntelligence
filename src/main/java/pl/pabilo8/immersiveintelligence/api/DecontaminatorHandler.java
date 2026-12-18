package pl.pabilo8.immersiveintelligence.api;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fluids.Fluid;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageBiomeSync;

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

	public interface Treatment
	{
		boolean matches(World world, BlockPos pos, IBlockState state);

		boolean apply(WorldServer world, BlockPos pos, IBlockState state);
	}

	public static void register(String fluidName, Treatment treatment)
	{
		treatments.computeIfAbsent(fluidName, key -> new ArrayList<>()).add(treatment);
	}

	public static void register(Fluid fluid, IBlockState from, IBlockState to)
	{
		register(fluid.getName(), new Treatment()
		{
			public boolean matches(World world, BlockPos pos, IBlockState state)
			{
				return state.equals(from);
			}

			public boolean apply(WorldServer world, BlockPos pos, IBlockState state)
			{
				return world.setBlockState(pos, to, 3);
			}
		});
	}

	/**
	 * Restores the generated biome unless it would immediately require another treatment.
	 */
	public static void restoreBiome(WorldServer world, BlockPos pos, Predicate<Biome> contaminated)
	{
		Biome original = world.getBiomeProvider().getBiome(pos, Biomes.PLAINS);
		int id = Biome.getIdForBiome(original);
		if(id < 0||id >= 255||contaminated.test(original))
			id = Biome.getIdForBiome(Biomes.PLAINS);
		MessageBiomeSync.setBiome(world, pos, id);
	}

	public static boolean accepts(Fluid fluid)
	{
		return treatments.containsKey(fluid.getName());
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
