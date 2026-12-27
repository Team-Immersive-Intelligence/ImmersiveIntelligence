package pl.pabilo8.immersiveintelligence.api.crafting;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIRecipeLayout;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIRecipeLayoutBuilder;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.FlowBattery;

import javax.annotation.Nullable;

/**
 * Registers both directions of electrolyte conversion for the Flow Battery.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 23.12.2026
 */
public final class FlowBatteryRecipe extends IIMultiblockRecipe
{
	public final Fluid input, output;
	public final int efficiency;
	public final boolean charge;

	private FlowBatteryRecipe(Fluid input, Fluid output, int efficiency, boolean charge)
	{
		super(input.getName());
		this.input = input;
		this.output = output;
		this.efficiency = efficiency;
		this.charge = charge;
	}

	/**
	 * Each fluid can belong to only one pair. Efficiency is a percentage.
	 */
	public static boolean addFluid(Fluid inert, Fluid active, int efficiency)
	{
		if(inert==null||active==null||inert.getName().equals(active.getName())||efficiency < 1||efficiency > 100
				||getRecipe(FlowBatteryRecipe.class, inert.getName())!=null||getRecipe(FlowBatteryRecipe.class, active.getName())!=null)
			return false;
		new FlowBatteryRecipe(inert, active, efficiency, true);
		new FlowBatteryRecipe(active, inert, efficiency, false);
		return true;
	}

	public static void removeFluid(Fluid fluid)
	{
		removeRecipesByFilter(FlowBatteryRecipe.class, recipe -> recipe.input==fluid||recipe.output==fluid);
	}

	@Nullable
	public static FlowBatteryRecipe findRecipe(@Nullable FluidStack stack)
	{
		return stack==null?null: getRecipe(FlowBatteryRecipe.class, stack.getFluid().getName());
	}

	public static boolean canFill(FluidStack stack, @Nullable FluidStack other, boolean charge)
	{
		FlowBatteryRecipe recipe = findRecipe(stack);
		return recipe!=null&&recipe.charge==charge&&(other==null||other.getFluid()==recipe.output);
	}

	public int getEnergyPerMillibucket()
	{
		return charge?FlowBattery.chargeCost: (int)((long)FlowBattery.chargeCost*efficiency/100);
	}

	@Override
	protected IIRecipeLayout initRecipeLayout()
	{
		String key = "desc.immersiveintelligence.flow_battery.";
		return new IIRecipeLayoutBuilder(152, 64)
				.withInputFluidTank(4, 3, new FluidStack(input, 1))
				.withOutputFluidTank(130, 3, new FluidStack(output, 1))
				.withInfo(32, 6, 94, key+(charge?"charge": "discharge"))
				.withProgressArrow(32, 22)
				.withInfo(62, 26, 64, (charge?"-": "+")+getEnergyPerMillibucket()+" IF")
				.withInfo(32, 46, 94, key+"ratio|"+efficiency)
				.build();
	}
}
