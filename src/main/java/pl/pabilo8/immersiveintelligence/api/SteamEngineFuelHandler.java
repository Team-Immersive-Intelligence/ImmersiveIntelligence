package pl.pabilo8.immersiveintelligence.api;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import javax.annotation.Nullable;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registers fluids that can drive the Steam Engine.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 08.12.2026
 */
public final class SteamEngineFuelHandler
{
	private static final Set<Fluid> FLUIDS = ConcurrentHashMap.newKeySet();

	static
	{
		addFluid(FluidRegistry.WATER);
	}

	private SteamEngineFuelHandler()
	{
	}

	public static void addFluid(Fluid fluid)
	{
		FLUIDS.add(Objects.requireNonNull(fluid));
	}

	public static void removeFluid(Fluid fluid)
	{
		FLUIDS.remove(Objects.requireNonNull(fluid));
	}

	public static boolean isValidFluid(@Nullable FluidStack stack)
	{
		return stack!=null&&FLUIDS.contains(stack.getFluid());
	}
}
