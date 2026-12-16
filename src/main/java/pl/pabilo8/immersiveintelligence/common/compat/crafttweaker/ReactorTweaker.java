package pl.pabilo8.immersiveintelligence.common.compat.crafttweaker;

import blusunrize.immersiveengineering.api.ApiUtils;
import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import blusunrize.immersiveengineering.common.util.compat.crafttweaker.CraftTweakerHelper;
import crafttweaker.CraftTweakerAPI;
import crafttweaker.IAction;
import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.item.IIngredient;
import crafttweaker.api.item.IItemStack;
import crafttweaker.api.liquid.ILiquidStack;
import lombok.RequiredArgsConstructor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.api.crafting.SmallChemicalReactorRecipe;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import stanhebben.zenscript.annotations.Optional;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

import javax.annotation.Nullable;

/**
 * Adds and removes Chemical Reactor recipes from CraftTweaker scripts.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 11.12.2026
 */
@ZenClass("mods."+ImmersiveIntelligence.MODID+".ChemicalReactor")
@ZenRegister
public class ReactorTweaker
{
	/**
	 * Adds a recipe with a primary fluid input and at least one output.
	 */
	@ZenMethod
	public static void addRecipe(ILiquidStack fluidInput, int energy, int time, @Optional ILiquidStack fluidOutput,
								 @Optional IItemStack itemOutput, @Optional ILiquidStack secondFluidInput,
								 @Optional IIngredient itemInput, @Optional IIngredient catalyst)
	{
		FluidStack input = CraftTweakerHelper.toFluidStack(fluidInput);
		FluidStack secondInput = CraftTweakerHelper.toFluidStack(secondFluidInput);
		FluidStack output = CraftTweakerHelper.toFluidStack(fluidOutput);
		ItemStack outputItem = CraftTweakerHelper.toStack(itemOutput);
		if(input==null||input.amount <= 0||secondInput!=null&&secondInput.amount <= 0
				||output!=null&&output.amount <= 0||output==null&&outputItem.isEmpty()||energy < 0||time <= 0)
		{
			CraftTweakerAPI.getLogger().logError("Chemical Reactor recipes require positive fluid amounts, at least one output, non-negative energy and a positive time.");
			return;
		}

		IngredientStack inputItem = toIngredient(itemInput);
		IngredientStack catalystItem = toIngredient(catalyst);
		if(itemInput!=null&&inputItem==null||catalyst!=null&&catalystItem==null)
		{
			CraftTweakerAPI.getLogger().logError("Chemical Reactor item inputs and catalysts require an item stack or ore dictionary entry with a positive amount.");
			return;
		}
		CraftTweakerAPI.apply(new Add(input, secondInput, inputItem, catalystItem, output, outputItem, energy, time));
	}

	@Nullable
	private static IngredientStack toIngredient(@Nullable IIngredient ingredient)
	{
		if(ingredient==null||ingredient.getAmount() <= 0)
			return null;
		IngredientStack stack = ApiUtils.createIngredientStack(CraftTweakerHelper.toObject(ingredient));
		if(stack!=null)
			stack.inputSize = ingredient.getAmount();
		return stack;
	}

	/**
	 * Removes all recipes that match the primary input fluid.
	 */
	@ZenMethod
	public static void removeRecipe(ILiquidStack fluidInput)
	{
		FluidStack input = CraftTweakerHelper.toFluidStack(fluidInput);
		if(input==null)
		{
			CraftTweakerAPI.getLogger().logError("Specify the primary input fluid to remove Chemical Reactor recipes.");
			return;
		}
		CraftTweakerAPI.apply(new Remove(input));
	}

	@RequiredArgsConstructor
	private static class Add implements IAction
	{
		private final FluidStack input, secondInput;
		private final IngredientStack itemInput, catalyst;
		private final FluidStack fluidOutput;
		private final ItemStack itemOutput;
		private final int energy, time;

		@Override
		public void apply()
		{
			new SmallChemicalReactorRecipe(input, secondInput, itemInput, catalyst, fluidOutput, itemOutput, energy, time);
		}

		@Override
		public String describe()
		{
			return "Adding Chemical Reactor recipe for "+input.getLocalizedName();
		}
	}

	@RequiredArgsConstructor
	private static class Remove implements IAction
	{
		private final FluidStack input;

		@Override
		public void apply()
		{
			IIMultiblockRecipe.removeRecipesByFilter(SmallChemicalReactorRecipe.class, recipe -> recipe.fluidInput1.isFluidEqual(input));
		}

		@Override
		public String describe()
		{
			return "Removing Chemical Reactor recipes for "+input.getLocalizedName();
		}
	}
}
