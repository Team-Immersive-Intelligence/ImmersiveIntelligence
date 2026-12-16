package pl.pabilo8.immersiveintelligence.common.compat.crafttweaker;

import crafttweaker.CraftTweakerAPI;
import crafttweaker.IAction;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.liquid.ILiquidStack;
import crafttweaker.api.minecraft.CraftTweakerMC;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.crafting.AtmosphericCondenserRecipe;
import pl.pabilo8.immersiveintelligence.common.util.ResLoc;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/**
 * Adds and removes atmospheric condenser recipes by dimension type name.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
@ZenRegister
@ZenClass("mods."+ImmersiveIntelligence.MODID+".AtmosphericCondenser")
public class AtmosphericCondenserTweaker
{
	@ZenMethod
	public static void addRecipe(String dimension, ILiquidStack first, ILiquidStack second, ILiquidStack third,
								 int energyPerTick, int ticks, @Optional String image)
	{
		CraftTweakerAPI.apply(new IAction()
		{
			@Override
			public void apply()
			{
				new AtmosphericCondenserRecipe(dimension, CraftTweakerMC.getLiquidStack(first),
						CraftTweakerMC.getLiquidStack(second), CraftTweakerMC.getLiquidStack(third),
						energyPerTick, ticks, image==null||image.isEmpty()?null: ResLoc.of(image));
			}

			@Override
			public String describe()
			{
				return "Setting atmospheric condenser recipe for "+dimension;
			}
		});
	}

	@ZenMethod
	public static void removeRecipe(String dimension)
	{
		CraftTweakerAPI.apply(new IAction()
		{
			@Override
			public void apply()
			{
				AtmosphericCondenserRecipe.removeRecipesByFilter(AtmosphericCondenserRecipe.class,
						recipe -> recipe.getName().equals(dimension));
			}

			@Override
			public String describe()
			{
				return "Removing atmospheric condenser recipe for "+dimension;
			}
		});
	}
}
