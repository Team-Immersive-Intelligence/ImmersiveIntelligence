package pl.pabilo8.immersiveintelligence.api.crafting;

import blusunrize.immersiveengineering.api.crafting.IngredientStack;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIRecipeLayout;

import javax.annotation.Nullable;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 17.10.2026
 */
public class ChemicalReactorRecipe extends IIMultiblockRecipe
{
	public ChemicalReactorRecipe(Object nameSource, Object... nameSources)
	{
		super(nameSource, nameSources);
	}

	@Nullable
	@Override
	protected IIRecipeLayout initRecipeLayout()
	{
		return null;
	}
}
