package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IPlayerInteraction;
import blusunrize.immersiveengineering.common.util.Utils;
import blusunrize.immersiveengineering.common.util.inventory.IEInventoryHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.crafting.ChemicalReactorRecipe;

import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import pl.pabilo8.immersiveintelligence.api.utils.tools.IAdvancedTextOverlay;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.ChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.multiblock.MultiblockChemicalReactor;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIEnergyStorage;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.production.TileEntityMultiblockProductionMulti;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;

import static pl.pabilo8.immersiveintelligence.common.IIUtils.handleBucketTankInteraction;
import static pl.pabilo8.immersiveintelligence.common.IIUtils.outputFluidToTank;
import static pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.multiblock.MultiblockChemicalPainter.*;
import static pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.multiblock.MultiblockChemicalPainter.BLACK;

/**
 * @author Avalon (avalon@iiteam.net)
 * @since 17.10.2026
 */
public class TileEntityChemicalReactor extends TileEntityMultiblockProductionMulti<TileEntityChemicalReactor, ChemicalReactorRecipe> implements IPlayerInteraction, IAdvancedTextOverlay
{

	public TileEntityChemicalReactor()
	{
		super(MultiblockChemicalReactor.INSTANCE);
		this.energyStorage = new IIEnergyStorage(ChemicalReactor.energyCapacity);
	}

	@Override
	protected void dummyCleanup()
	{

	}


	@Override
	protected void onUpdate()
	{
		super.onUpdate();
	}


	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		return true;
	}


	@Override
	public IIGUI getGUI()
	{
		return IIGUI.CHEMICAL_REACTOR;
	}

	@Override
	public float getMinProductionOffset()
	{
		return 0;
	}

	@Override
	public int getMaxProductionQueue()
	{
		return 0;
	}

	@Override
	protected IIMultiblockProcess<ChemicalReactorRecipe> findNewProductionProcess()
	{

		return null;
	}


	@Override
	protected IIMultiblockProcess<ChemicalReactorRecipe> getProcessByName(String name)
	{
		ChemicalReactorRecipe recipe = IIMultiblockRecipe.getRecipe(ChemicalReactorRecipe.class, name);
		return recipe==null?null: new IIMultiblockProcess<>(recipe);
	}

	@Override
	public float getProductionStep(IIMultiblockProcess<ChemicalReactorRecipe> process, boolean simulate)
	{
		if(energyStorage.extractEnergy(process.recipe.getEnergyPerTick(), true)!=process.recipe.getEnergyPerTick())
			return 0;
		energyStorage.extractEnergy(process.recipe.getEnergyPerTick(), simulate);
		return 1f;
	}

	@Override
	protected boolean attemptProductionOutput(IIMultiblockProcess<ChemicalReactorRecipe> process)
	{
		return true;
	}

	@Override
	protected void onProductionFinish(IIMultiblockProcess<ChemicalReactorRecipe> process)
	{

	}

	@Override
	public boolean interact(EnumFacing side, EntityPlayer player, EnumHand hand, ItemStack heldItem, float hitX, float hitY, float hitZ)
	{
		return false;
	}

	@Override
	public String[] getOverlayText(EntityPlayer player, RayTraceResult mop)
	{
		return new String[0];
	}
}
