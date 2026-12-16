package pl.pabilo8.immersiveintelligence.common.compat.crafttweaker;

import crafttweaker.CraftTweakerAPI;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.liquid.ILiquidStack;
import crafttweaker.api.minecraft.CraftTweakerMC;
import net.minecraftforge.fluids.Fluid;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.SteamEngineFuelHandler;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import javax.annotation.Nullable;

/**
 * Changes the Steam Engine fluid registry from CraftTweaker scripts.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 08.12.2026
 */
@ZenClass("mods."+ImmersiveIntelligence.MODID+".SteamEngine")
@ZenRegister
public class SteamEngineTweaker
{
	@ZenMethod
	public static void addFluid(ILiquidStack stack)
	{
		Fluid fluid = getFluid(stack);
		if(fluid!=null)
			SteamEngineFuelHandler.addFluid(fluid);
	}

	@ZenMethod
	public static void removeFluid(ILiquidStack stack)
	{
		Fluid fluid = getFluid(stack);
		if(fluid!=null)
			SteamEngineFuelHandler.removeFluid(fluid);
	}

	@Nullable
	private static Fluid getFluid(@Nullable ILiquidStack stack)
	{
		Fluid fluid = stack==null?null: CraftTweakerMC.getFluid(stack.getDefinition());
		if(fluid==null)
			CraftTweakerAPI.getLogger().logError("Steam Engine fluid must be a registered liquid.");
		return fluid;
	}
}
