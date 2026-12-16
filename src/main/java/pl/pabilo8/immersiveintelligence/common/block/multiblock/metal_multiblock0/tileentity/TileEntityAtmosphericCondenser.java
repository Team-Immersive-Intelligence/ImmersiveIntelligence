package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import pl.pabilo8.immersiveintelligence.api.crafting.AtmosphericCondenserRecipe;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.AtmosphericCondenser;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock.MultiblockAtmosphericCondenser;
import pl.pabilo8.immersiveintelligence.common.util.IIEnergyStorage;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.fluid.FilteredFluidTank;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.production.TileEntityMultiblockProductionSingle;

import static pl.pabilo8.immersiveintelligence.common.IIUtils.handleBucketTankInteraction;
import static pl.pabilo8.immersiveintelligence.common.IIUtils.outputFluidToTank;

/**
 * @author Avalon (avalon@iiteam.net)
 * @updated 16.12.2026
 * @since 04.11.2026
 */

public class TileEntityAtmosphericCondenser extends TileEntityMultiblockProductionSingle<TileEntityAtmosphericCondenser, AtmosphericCondenserRecipe>
{
	@SyncNBT(name = "argon_tank", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED, SyncEvents.TILE_CUSTOM1})
	public FilteredFluidTank argonTank;
	@SyncNBT(name = "nitrogen_tank", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED, SyncEvents.TILE_CUSTOM1})
	public FilteredFluidTank nitrogenTank;
	@SyncNBT(name = "oxygen_tank", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED, SyncEvents.TILE_CUSTOM1})
	public FilteredFluidTank oxygenTank;

	private static final String[] OUTPUT_PORTS = {"output_argon", "output_nitrogen", "output_oxygen"};
	private FilteredFluidTank[] outputTanks;

	public TileEntityAtmosphericCondenser()
	{
		super(MultiblockAtmosphericCondenser.INSTANCE);
		inventory = NonNullList.withSize(6, ItemStack.EMPTY);
		energyStorage = new IIEnergyStorage(AtmosphericCondenser.energyCapacity);
		argonTank = new FilteredFluidTank(AtmosphericCondenser.fluidCapacity);
		nitrogenTank = new FilteredFluidTank(AtmosphericCondenser.fluidCapacity);
		oxygenTank = new FilteredFluidTank(AtmosphericCondenser.fluidCapacity);
		outputTanks = new FilteredFluidTank[]{argonTank, nitrogenTank, oxygenTank};
	}

	@Override
	protected void dummyCleanup()
	{
		super.dummyCleanup();
		argonTank = nitrogenTank = oxygenTank = null;
		outputTanks = null;
	}

	@Override
	protected void onUpdate()
	{
		super.onUpdate();

		//Output fluids
		if(!world.isRemote&&world.getTotalWorldTime()%10==0)
		{
			boolean changed = false;
			for(int i = 0; i < outputTanks.length; i++)
			{
				String port = OUTPUT_PORTS[i];
				changed |= handleBucketTankInteraction(outputTanks[i], inventory, 2*i, 2*i+1, true);
				changed |= outputFluidToTank(outputTanks[i], 100, getPOIPos(port), world, getDirection(port));
			}

			if(changed)
				updateTileForEvent(SyncEvents.TILE_CUSTOM1);
		}

	}

	@Override
	protected IIMultiblockProcess<AtmosphericCondenserRecipe> findNewProductionProcess()
	{
		if(getRedstoneAtPos(0))
			return null;
		AtmosphericCondenserRecipe recipe = AtmosphericCondenserRecipe.getRecipe(AtmosphericCondenserRecipe.class, world.provider.getDimensionType().getName());
		return recipe!=null&&canStoreOutputs(recipe)?new IIMultiblockProcess<>(recipe): null;
	}

	@Override
	protected IIMultiblockProcess<AtmosphericCondenserRecipe> getProcessByName(String name)
	{
		AtmosphericCondenserRecipe recipe = IIMultiblockRecipe.getRecipe(AtmosphericCondenserRecipe.class, name);
		return recipe==null?null: new IIMultiblockProcess<>(recipe);
	}

	@Override
	public float getProductionStep(IIMultiblockProcess<AtmosphericCondenserRecipe> process, boolean simulate)
	{
		if(!canStoreOutputs(process.recipe)||!energyStorage.tryConsumeEnergy(process.recipe.getEnergyPerTick(), simulate))
			return 0;
		return 1;
	}

	private boolean canStoreOutputs(AtmosphericCondenserRecipe recipe)
	{
		for(int i = 0; i < outputTanks.length; i++)
		{
			FluidStack output = recipe.fluidOutputs[i];
			if(outputTanks[i].fill(output, false)!=output.amount)
				return false;
		}
		return true;
	}

	@Override
	protected boolean attemptProductionOutput(IIMultiblockProcess<AtmosphericCondenserRecipe> process)
	{
		return canStoreOutputs(process.recipe);
	}

	@Override
	protected void onProductionFinish(IIMultiblockProcess<AtmosphericCondenserRecipe> process)
	{
		for(int i = 0; i < outputTanks.length; i++)
			if(process.recipe.fluidOutputs[i].amount > 0)
				outputTanks[i].fill(process.recipe.fluidOutputs[i], true);
		markDirty();
	}

	public FilteredFluidTank getOutputTank(int index)
	{
		return outputTanks[index];
	}

	@Override
	protected IFluidTank[] getFluidTanks(int pos, EnumFacing side)
	{
		return outputTanks;
	}

	@Override
	protected boolean isTankAvailable(int pos, int tank)
	{
		return tank >= 0&&tank < OUTPUT_PORTS.length&&multiblock.isPointOfInterest(pos, OUTPUT_PORTS[tank]);
	}

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		switch(slot)
		{
			case MultiblockAtmosphericCondenser.BUCKET_ARGON_IN:
			case MultiblockAtmosphericCondenser.BUCKET_NITROGEN_IN:
			case MultiblockAtmosphericCondenser.BUCKET_OXYGEN_IN:
				if(!stack.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null))
					return false;
				IFluidHandlerItem fluidHandler = stack.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null);
				return fluidHandler!=null&&fluidHandler.getTankProperties().length > 0
						&&fluidHandler.getTankProperties()[0].getContents()==null;
			case MultiblockAtmosphericCondenser.BUCKET_ARGON_OUT:
			case MultiblockAtmosphericCondenser.BUCKET_NITROGEN_OUT:
			case MultiblockAtmosphericCondenser.BUCKET_OXYGEN_OUT:
				return true;
			default:
				return false;
		}
	}

	@Override
	public IIGUI getGUI()
	{
		return IIGUI.ATMOSPHERIC_CONDENSER;
	}
}
