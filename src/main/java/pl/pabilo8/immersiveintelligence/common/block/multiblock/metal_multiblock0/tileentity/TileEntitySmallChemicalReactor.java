package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.Vec3d;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import pl.pabilo8.immersiveintelligence.api.crafting.SmallChemicalReactorRecipe;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import pl.pabilo8.immersiveintelligence.client.util.carversound.ConditionCompoundSound;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.SmallChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Tools;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock.MultiblockSmallChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.item.crafting.material.ItemIIMaterialCatalyst;
import pl.pabilo8.immersiveintelligence.common.util.IIEnergyStorage;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.fluid.FilteredFluidTank;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.production.TileEntityMultiblockProductionSingle;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Comparator;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 14.11.2026
 */
public class TileEntitySmallChemicalReactor extends TileEntityMultiblockProductionSingle<TileEntitySmallChemicalReactor, SmallChemicalReactorRecipe>
{
	@SideOnly(Side.CLIENT)
	private ConditionCompoundSound<TileEntitySmallChemicalReactor> heatingSound;

	@SyncNBT(name = "tank0", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED, SyncEvents.TILE_CUSTOM1})
	public FilteredFluidTank tankInput1;
	@SyncNBT(name = "tank1", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED, SyncEvents.TILE_CUSTOM1})
	public FilteredFluidTank tankInput2;
	@SyncNBT(name = "tank2", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED, SyncEvents.TILE_CUSTOM1})
	public FilteredFluidTank tankOutput1;
	private IItemHandler catalystInputHandler = getSingleInventoryHandler(MultiblockSmallChemicalReactor.SLOT_CATALYST, true, false);
	private IItemHandler itemInputHandler = getSingleInventoryHandler(MultiblockSmallChemicalReactor.SLOT_ITEM_INPUT, true, false);
	private IItemHandler itemOutputHandler = getSingleInventoryHandler(MultiblockSmallChemicalReactor.SLOT_ITEM_OUTPUT, false, true);

	public TileEntitySmallChemicalReactor()
	{
		super(MultiblockSmallChemicalReactor.INSTANCE);
		this.inventory = NonNullList.withSize(9, ItemStack.EMPTY);
		this.tankInput1 = new FilteredFluidTank(SmallChemicalReactor.fluidCapacity);
		this.tankInput2 = new FilteredFluidTank(SmallChemicalReactor.fluidCapacity);
		this.tankOutput1 = new FilteredFluidTank(SmallChemicalReactor.fluidCapacity);
		this.energyStorage = new IIEnergyStorage(SmallChemicalReactor.energyCapacity);
	}

	@Override
	protected void dummyCleanup()
	{
		super.dummyCleanup();
		tankInput1 = tankInput2 = tankOutput1 = null;
		catalystInputHandler = itemInputHandler = itemOutputHandler = null;
	}

	@Override
	protected void onUpdate()
	{
		//Actual production happens here:
		super.onUpdate();

		//Play sound and create particles on client
		if(world.isRemote)
		{
			updateClientEffects();
			return;
		}

		//Server-side update
		if(world.getTotalWorldTime()%10==0)
		{
			//Bucket slot interaction
			boolean update = IIUtils.handleBucketTankInteraction(tankInput1, inventory,
					MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_1_BUCKET_INPUT,
					MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_1_BUCKET_OUTPUT, true);
			update |= IIUtils.handleBucketTankInteraction(tankInput2, inventory,
					MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_2_BUCKET_INPUT,
					MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_2_BUCKET_OUTPUT, true);
			update |= IIUtils.handleBucketTankInteraction(tankOutput1, inventory,
					MultiblockSmallChemicalReactor.SLOT_TANK_OUTPUT_1_BUCKET_INPUT,
					MultiblockSmallChemicalReactor.SLOT_TANK_OUTPUT_1_BUCKET_OUTPUT, true);

			//Output fluids
			for(int output : getPOI("fluid_output"))
				update |= IIUtils.outputFluidToTank(tankOutput1, 100, getBlockPosForPos(output), world, facing.getOpposite());

			//Output items
			int previousOutputCount = inventory.get(MultiblockSmallChemicalReactor.SLOT_ITEM_OUTPUT).getCount();
			outputItems();
			if(inventory.get(MultiblockSmallChemicalReactor.SLOT_ITEM_OUTPUT).getCount()!=previousOutputCount)
				updateTileForEvent(SyncEvents.TILE_RECIPE_CHANGED);

			if(update)
				updateTileForEvent(SyncEvents.TILE_CUSTOM1);
		}
	}

	private void outputItems()
	{
		EnumFacing outputFacing = getDirection("item_output");
		if(outputFacing==null)
			outputFacing = facing;

		for(int output : getPOI("item_output"))
		{
			TileEntity target = world.getTileEntity(getBlockPosForPos(output).offset(outputFacing.getOpposite()));
			if(target==null||!target.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, outputFacing))
				continue;

			IItemHandler handler = target.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, outputFacing);
			if(handler==null)
				continue;

			for(int slot = 0; slot < itemOutputHandler.getSlots(); slot++)
			{
				ItemStack stack = itemOutputHandler.getStackInSlot(slot);
				if(stack.isEmpty())
					continue;

				ItemStack remainder = ItemHandlerHelper.insertItemStacked(handler, stack, false);
				int transferred = stack.getCount()-remainder.getCount();
				if(transferred > 0)
					itemOutputHandler.extractItem(slot, transferred, false);
			}
		}
	}

	@SideOnly(Side.CLIENT)
	private void updateClientEffects()
	{
		if(currentProcess!=null)
		{
			//Loop heating sound when a recipe is performed
			if(heatingSound==null||heatingSound.isDonePlaying())
				heatingSound = new ConditionCompoundSound<>(IISounds.heatingLoop, new Vec3d(getPos()).addVector(0.5, 0.5, 0.5),
						this, tile -> tile.isValid()&&tile.formed&&tile.currentProcess!=null);

			//Spawn particle effects
			long time = world.getTotalWorldTime();
			SmallChemicalReactorRecipe recipe = currentProcess.recipe;
			if(recipe.emitsSmoke&&time%8==0)
			{
				spawnParticleAt("smoke_exhaust1", "machine/chemical_reactor_smoke", Vec3d.ZERO);
				spawnParticleAt("smoke_exhaust2", "machine/chemical_reactor_smoke", Vec3d.ZERO);
			}
			//noinspection DataFlowIssue
			Vec3d fumesDir = new Vec3d(getDirection("fumes").getDirectionVec()).scale(0.025);
			if(recipe.emitsFumes&&time%20==0)
			{
				spawnParticleAt("fumes_vent1", "machine/chemical_reactor_fumes", fumesDir);
				spawnParticleAt("fumes_vent2", "machine/chemical_reactor_fumes", fumesDir);
			}
		}
		else if(heatingSound!=null)
		{
			heatingSound.forceStop();
			heatingSound = null;
		}
	}

	@Override
	protected IFluidTank[] getFluidTanks(int pos, EnumFacing side)
	{
		return new IFluidTank[]{tankInput1, tankInput2, tankOutput1};
	}

	@Override
	protected boolean isTankAvailable(int pos, int tank)
	{
		return switch(tank)
		{
			case 0 -> multiblock.isPointOfInterest(pos, "fluid_input_1");
			case 1 -> multiblock.isPointOfInterest(pos, "fluid_input_2");
			case 2 -> multiblock.isPointOfInterest(pos, "fluid_output");
			default -> false;
		};
	}

	@Nullable
	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing side)
	{
		if(capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY&&(isPOI("catalyst_input")||isPOI("item_input")||isPOI("item_output")))
		{
			TileEntitySmallChemicalReactor master = master();
			return master==null?null: CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(
					isPOI("catalyst_input")?master.catalystInputHandler:
							isPOI("item_input")?master.itemInputHandler: master.itemOutputHandler);
		}
		return super.getCapability(capability, side);
	}

	@Override
	public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side)
	{
		return capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY&&isPOI("item_output")
				||super.hasCapability(capability, side);
	}

	@Override
	public IIGUI getGUI()
	{
		return IIGUI.SMALL_CHEMICAL_REACTOR;
	}

	@Override
	protected IIMultiblockProcess<SmallChemicalReactorRecipe> findNewProductionProcess()
	{
		//Stop when redstone is applied to port
		if(getRedstoneAtPos(0))
			return null;
		//Find matching recipe
		return IIMultiblockRecipe.streamRecipes(SmallChemicalReactorRecipe.class)
				.filter(recipe -> findInputTank(recipe)!=null)
				.max(Comparator.comparingInt(recipe ->
						(recipe.fluidInput2!=null?4: 0)
								+(recipe.itemInput!=null?2: 0)
								+(recipe.catalyst!=null?1: 0)))
				.map(recipe -> {
					IIMultiblockProcess<SmallChemicalReactorRecipe> process = new IIMultiblockProcess<>(recipe);
					return reserveInputs(process, false)?process: null;
				}).orElse(null);
	}

	@Override
	protected IIMultiblockProcess<SmallChemicalReactorRecipe> getProcessByName(String name)
	{
		SmallChemicalReactorRecipe recipe = IIMultiblockRecipe.getRecipe(SmallChemicalReactorRecipe.class, name);
		return recipe==null?null: new IIMultiblockProcess<>(recipe);
	}

	@Override
	public float getProductionStep(IIMultiblockProcess<SmallChemicalReactorRecipe> process, boolean simulate)
	{
		if(getRedstoneAtPos(0)||!reserveInputs(process, simulate))
			return 0;
		return energyStorage.tryConsumeEnergy(process.recipe.getEnergyPerTick(), simulate)?1: 0;
	}

	private boolean reserveInputs(IIMultiblockProcess<SmallChemicalReactorRecipe> process, boolean simulate)
	{
		if(process.processData.getBoolean("inputReserved"))
			return true;
		SmallChemicalReactorRecipe recipe = process.recipe;
		FilteredFluidTank firstTank = findInputTank(recipe);
		if(firstTank==null)
			return false;
		if(!simulate)
		{
			firstTank.drain(recipe.fluidInput1, true);
			if(recipe.fluidInput2!=null)
				tankInput2.drain(recipe.fluidInput2, true);
			if(recipe.itemInput!=null)
				inventory.get(MultiblockSmallChemicalReactor.SLOT_ITEM_INPUT).shrink(recipe.itemInput.inputSize);
			if(recipe.catalyst!=null)
			{
				ItemStack catalyst = inventory.get(MultiblockSmallChemicalReactor.SLOT_CATALYST);
				((ItemIIMaterialCatalyst)catalyst.getItem()).damageTool(catalyst, 1);
			}
			process.processData.withBoolean("inputReserved", true);
			markDirty();
		}
		return true;
	}

	@Nullable
	private FilteredFluidTank findInputTank(SmallChemicalReactorRecipe recipe)
	{
		if(recipe.fluidInput2!=null&&!recipe.fluidInput2.isFluidStackIdentical(tankInput2.drain(recipe.fluidInput2, false)))
			return null;
		if(recipe.itemInput!=null&&!recipe.itemInput.matchesItemStack(inventory.get(MultiblockSmallChemicalReactor.SLOT_ITEM_INPUT)))
			return null;
		if(recipe.catalyst!=null)
		{
			ItemStack catalyst = inventory.get(MultiblockSmallChemicalReactor.SLOT_CATALYST);
			if(!(catalyst.getItem() instanceof ItemIIMaterialCatalyst)||!recipe.catalyst.matchesItemStack(catalyst)
					||(!Tools.infiniteCatalystDurability&&((ItemIIMaterialCatalyst)catalyst.getItem()).getToolDamage(catalyst) <= 0))
				return null;
		}
		if(recipe.fluidInput1.isFluidStackIdentical(tankInput1.drain(recipe.fluidInput1, false)))
			return tankInput1;
		if(recipe.fluidInput2==null&&recipe.fluidInput1.isFluidStackIdentical(tankInput2.drain(recipe.fluidInput1, false)))
			return tankInput2;
		return null;
	}

	@Override
	protected boolean attemptProductionOutput(IIMultiblockProcess<SmallChemicalReactorRecipe> process)
	{
		SmallChemicalReactorRecipe recipe = process.recipe;
		if(!reserveInputs(process, false))
			return false;
		if(recipe.fluidOutput!=null&&tankOutput1.fill(recipe.fluidOutput, false)!=recipe.fluidOutput.amount)
			return false;

		ItemStack output = recipe.itemOutput;
		if(output.isEmpty())
			return true;
		ItemStack existing = inventory.get(MultiblockSmallChemicalReactor.SLOT_ITEM_OUTPUT);
		int limit = getSlotLimit(MultiblockSmallChemicalReactor.SLOT_ITEM_OUTPUT);
		if(existing.isEmpty())
			return output.getCount() <= Math.min(output.getMaxStackSize(), limit);

		return ItemHandlerHelper.canItemStacksStack(existing, output)
				&&output.getCount() <= Math.min(existing.getMaxStackSize(), limit)-existing.getCount();
	}

	@Override
	protected void onProductionFinish(IIMultiblockProcess<SmallChemicalReactorRecipe> process)
	{
		SmallChemicalReactorRecipe recipe = process.recipe;
		if(recipe.fluidOutput!=null)
			tankOutput1.fill(recipe.fluidOutput, true);
		if(!recipe.itemOutput.isEmpty())
		{
			ItemStack existing = inventory.get(MultiblockSmallChemicalReactor.SLOT_ITEM_OUTPUT);
			if(existing.isEmpty())
				inventory.set(MultiblockSmallChemicalReactor.SLOT_ITEM_OUTPUT, recipe.itemOutput.copy());
			else
				existing.grow(recipe.itemOutput.getCount());
		}
		markDirty();
	}

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		return switch(slot)
		{
			case MultiblockSmallChemicalReactor.SLOT_ITEM_INPUT,
				 MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_1_BUCKET_OUTPUT,
				 MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_2_BUCKET_OUTPUT,
				 MultiblockSmallChemicalReactor.SLOT_TANK_OUTPUT_1_BUCKET_OUTPUT -> true;
			case MultiblockSmallChemicalReactor.SLOT_CATALYST -> stack.getItem() instanceof ItemIIMaterialCatalyst;
			case MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_1_BUCKET_INPUT,
				 MultiblockSmallChemicalReactor.SLOT_TANK_INPUT_2_BUCKET_INPUT,
				 MultiblockSmallChemicalReactor.SLOT_TANK_OUTPUT_1_BUCKET_INPUT -> stack.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null);
			default -> false;
		};
	}
}
