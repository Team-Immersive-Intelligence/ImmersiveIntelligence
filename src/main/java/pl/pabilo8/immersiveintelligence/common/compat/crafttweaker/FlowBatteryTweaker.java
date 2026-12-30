package pl.pabilo8.immersiveintelligence.common.compat.crafttweaker;

import crafttweaker.CraftTweakerAPI;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.liquid.ILiquidStack;
import crafttweaker.api.minecraft.CraftTweakerMC;
import net.minecraftforge.fluids.Fluid;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.crafting.FlowBatteryRecipe;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import javax.annotation.Nullable;

/**
 * Changes the Flow Battery electrolyte registry from CraftTweaker scripts.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 23.12.2026
 */
@ZenClass("mods."+ImmersiveIntelligence.MODID+".FlowBattery")
@ZenRegister
public class FlowBatteryTweaker
{
	@ZenMethod
	public static void addFluid(ILiquidStack inert, ILiquidStack active, int efficiency)
	{
		if(!FlowBatteryRecipe.addFluid(getFluid(inert), getFluid(active), efficiency))
			CraftTweakerAPI.getLogger().logError("Flow Battery requires two distinct unused fluids and an efficiency of 1 to 100 percent.");
	}

	@ZenMethod
	public static void removeFluid(ILiquidStack stack)
	{
		Fluid fluid = getFluid(stack);
		if(fluid!=null)
			FlowBatteryRecipe.removeFluid(fluid);
	}

	@Nullable
	private static Fluid getFluid(@Nullable ILiquidStack stack)
	{
		Fluid fluid = stack==null?null: CraftTweakerMC.getFluid(stack.getDefinition());
		if(fluid==null)
			CraftTweakerAPI.getLogger().logError("Flow Battery fluid must be a registered liquid.");
		return fluid;
	}
}
