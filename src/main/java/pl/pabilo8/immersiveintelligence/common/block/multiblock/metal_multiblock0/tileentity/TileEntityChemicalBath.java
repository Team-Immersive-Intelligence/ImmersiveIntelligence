package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity;

import blusunrize.immersiveengineering.api.tool.ChemthrowerHandler;
import blusunrize.immersiveengineering.api.tool.ChemthrowerHandler.ChemthrowerEffect;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IPlayerInteraction;
import blusunrize.immersiveengineering.common.util.Utils;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import pl.pabilo8.immersiveintelligence.api.crafting.ChemicalBathRecipe;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import pl.pabilo8.immersiveintelligence.api.utils.tools.IAdvancedTextOverlay;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.ChemicalBath;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock.MultiblockChemicalBath;
import pl.pabilo8.immersiveintelligence.common.util.IIEnergyStorage;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.fluid.FilteredFluidTank;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.production.TileEntityMultiblockProductionSingle;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Processes items in a fluid bath.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 07.10.2026
 * @ii-approved 0.3.1
 * @since 28.06.2019
 */
public class TileEntityChemicalBath extends TileEntityMultiblockProductionSingle<TileEntityChemicalBath, ChemicalBathRecipe>
		implements IPlayerInteraction, IAdvancedTextOverlay
{
	@SyncNBT(events = {SyncEvents.TILE_CUSTOM1, SyncEvents.TILE_RECIPE_CHANGED})
	public FilteredFluidTank tank;
	private IItemHandler inputHandler = getSingleInventoryHandler(MultiblockChemicalBath.ITEM_IN, true, true);
	private IItemHandler outputHandler = getSingleInventoryHandler(MultiblockChemicalBath.ITEM_OUT, true, true);

	public TileEntityChemicalBath()
	{
		super(MultiblockChemicalBath.INSTANCE);
		this.inventory = NonNullList.withSize(4, ItemStack.EMPTY);
		this.tank = new FilteredFluidTank(ChemicalBath.fluidCapacity);
		this.energyStorage = new IIEnergyStorage(ChemicalBath.energyCapacity);
	}

	@Override
	protected void dummyCleanup()
	{
		super.dummyCleanup();
		this.tank = null;
		this.inputHandler = null;
		this.outputHandler = null;
	}

	@Override
	protected void onUpdate()
	{
		super.onUpdate();

		//Output items
		if(!world.isRemote)
		{
			//Handle buckets
			boolean updateTank = IIUtils.handleBucketTankInteraction(tank, inventory,
					MultiblockChemicalBath.BUCKET_IN, MultiblockChemicalBath.BUCKET_OUT, true,
					ChemicalBathRecipe::isValidFluid
			);

			attemptStackOutput(outputHandler, getDirection("item_output"), getPOI(MultiblockPOI.ITEM_OUTPUT));
			if(updateTank||world.getTotalWorldTime()%20==0)
				updateTileForEvent(SyncEvents.TILE_RECIPE_CHANGED);
		}

		//Handle entities inside the bath
		if(world.getTotalWorldTime()%4==0&&tank.getFluid()!=null)
		{
			final ChemthrowerEffect effect = ChemthrowerHandler.getEffect(tank.getFluid().getFluid());
			if(effect!=null)
			{
				AxisAlignedBB aabb = new AxisAlignedBB(getPOIPos("bath_center")).grow(1, 0, 1)
						.contract(0, 1-(tank.getFluidAmount()/(float)tank.getCapacity()), 0);
				world.getEntitiesWithinAABB(EntityLivingBase.class, aabb).forEach(
						entityLivingBase -> effect.applyToEntity(entityLivingBase, null, ItemStack.EMPTY, tank.getFluid()));
			}
		}
	}

	@Override
	protected IIMultiblockProcess<ChemicalBathRecipe> findNewProductionProcess()
	{
		if(getRedstoneAtPos(0))
			return null;
		if(this.tank.getFluidAmount()==0||this.inventory.get(MultiblockChemicalBath.ITEM_IN).isEmpty())
			return null;

		//Find recipe
		ChemicalBathRecipe found = IIMultiblockRecipe.streamRecipes(ChemicalBathRecipe.class)
				.filter(r -> r.itemInput.matchesItemStack(this.inventory.get(MultiblockChemicalBath.ITEM_IN)))
				.filter(r -> r.fluidInput.equals(this.tank.drain(r.fluidInput, false)))
				.findFirst()
				.orElse(null);
		if(found==null)
			return null;

		//Drain inputs
		this.tank.drain(found.fluidInput, true);
		ItemStack displayInput = this.inputHandler.extractItem(0, found.itemInput.inputSize, false);

		//Store the consumed stack for the production animation.
		return new IIMultiblockProcess<>(found).withNBT(nbt -> nbt.withItemStack("displayInput", displayInput));
	}

	@Override
	protected IIMultiblockProcess<ChemicalBathRecipe> getProcessByName(String name)
	{
		ChemicalBathRecipe recipe = IIMultiblockRecipe.getRecipe(ChemicalBathRecipe.class, name);
		return recipe==null?null: new IIMultiblockProcess<>(recipe);
	}

	@Override
	public float getProductionStep(IIMultiblockProcess<ChemicalBathRecipe> process, boolean simulate)
	{
		return energyStorage.tryConsumeEnergy(process.recipe.getEnergyPerTick(), simulate)?1: 0;
	}

	@Override
	protected boolean attemptProductionOutput(IIMultiblockProcess<ChemicalBathRecipe> process)
	{
		return this.outputHandler.insertItem(0, process.recipe.itemOutput, true).isEmpty();
	}

	@Override
	protected void onProductionFinish(IIMultiblockProcess<ChemicalBathRecipe> process)
	{
		this.outputHandler.insertItem(0, process.recipe.itemOutput, false);
	}

	@Override
	public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY&&isPOI("item_in"))
			return true;
		return super.hasCapability(capability, facing);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY&&isPOI("item_in"))
		{
			TileEntityChemicalBath master = master();
			if(master==null)
				return super.getCapability(capability, facing);
			return (T)master.inputHandler;
		}
		return super.getCapability(capability, facing);
	}

	@Override
	protected IFluidTank[] getFluidTanks(int pos, EnumFacing side)
	{
		return new IFluidTank[]{tank};
	}

	@Nullable
	@Override
	public IIGUI getGUI()
	{
		return IIGUI.CHEMICAL_BATH;
	}

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		return switch(slot)
		{
			case MultiblockChemicalBath.ITEM_IN -> IIMultiblockRecipe.streamRecipes(ChemicalBathRecipe.class)
					.anyMatch(r -> r.itemInput.matchesItemStackIgnoringSize(stack));
			case MultiblockChemicalBath.BUCKET_IN -> stack.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null);
			case MultiblockChemicalBath.ITEM_OUT, MultiblockChemicalBath.BUCKET_OUT -> true;
			default -> false;
		};
	}

	@Override
	public boolean interact(@Nonnull EnumFacing side, @Nonnull EntityPlayer player, @Nonnull EnumHand hand,
							@Nonnull ItemStack heldItem, float hitX, float hitY, float hitZ)
	{
		if(this.isPOI("tank_bucket"))
		{
			TileEntityChemicalBath master = master();
			if(master==null)
				return false;

			return !master.tank.interactWithItem(player, hand, heldItem, () -> {
				master.markDirty();
				master.updateTileForEvent(SyncEvents.TILE_CUSTOM1);
			});
		}

		return false;
	}


	//--- IAdvancedTextOverlay ---//

	@SideOnly(Side.CLIENT)
	@Override
	public String[] getOverlayText(EntityPlayer player, RayTraceResult mop)
	{
		if(!Utils.isFluidRelatedItemStack(player.getHeldItem(EnumHand.MAIN_HAND)))
			return new String[0];

		TileEntityChemicalBath master = master();
		if(master!=null&&isPOI("tank_bucket"))
			return new String[]{IIUtils.getFluidNameOverlayText(master.tank.getFluid())};

		return new String[0];
	}
}
