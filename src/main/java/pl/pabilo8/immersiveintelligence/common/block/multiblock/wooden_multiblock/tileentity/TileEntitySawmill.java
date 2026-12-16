package pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import pl.pabilo8.immersiveintelligence.api.crafting.SawmillRecipe;
import pl.pabilo8.immersiveintelligence.api.crafting.recipe.IIMultiblockRecipe;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryLimits;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryManager;
import pl.pabilo8.immersiveintelligence.api.upgrade.IManagedUpgradableDevice;
import pl.pabilo8.immersiveintelligence.api.upgrade.UpgradeManager;
import pl.pabilo8.immersiveintelligence.api.utils.IBooleanAnimatedPartsBlock;
import pl.pabilo8.immersiveintelligence.api.utils.tools.ISawblade;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Sawmill;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock.MultiblockSawmill;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageBooleanAnimatedPartsSync;
import pl.pabilo8.immersiveintelligence.common.util.IIDamageSources;
import pl.pabilo8.immersiveintelligence.common.util.IIEnergyStorage;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.production.TileEntityMultiblockProductionSingle;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockInteractablePart;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;
import pl.pabilo8.immersiveintelligence.common.util.sound.SoundHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Collectors;

import static pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock.MultiblockSawmill.*;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 08.12.2026
 * @since 13.04.2020
 */
public class TileEntitySawmill extends TileEntityMultiblockProductionSingle<TileEntitySawmill, SawmillRecipe> implements IBooleanAnimatedPartsBlock, IManagedUpgradableDevice<TileEntitySawmill>
{
	@SyncNBT
	public MultiblockInteractablePart vise;
	@SyncNBT(name = "rotation", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED, SyncEvents.TILE_ENERGY_CHANGED})
	public RotaryManager rotary = new RotaryManager(this, () -> getPOIPos(MultiblockPOI.ROTARY_INPUT), () -> {
		EnumFacing inward = getDirection("rotary_input");
		return inward==null?null: inward.getOpposite();
	}, this::getConfiguredRotaryLimits,
			() -> updateTileForEvent(SyncEvents.TILE_ENERGY_CHANGED));
	@SyncNBT(name = "upgrades", events = SyncEvents.TILE_UPGRADES_MODIFIED)
	public UpgradeManager<TileEntitySawmill> upgradeManager;

	//Inventory Handlers
	private IItemHandler insertionHandler = getSingleInventoryHandler(SLOT_INPUT, true, false);
	//Recipe Output Handlers
	private IItemHandler outputHandler = getSingleInventoryHandler(SLOT_OUTPUT), sawdustOutputHandler = getSingleInventoryHandler(SLOT_SAWDUST);
	private SoundHandler sounds;

	public TileEntitySawmill()
	{
		super(MultiblockSawmill.INSTANCE);

		this.energyStorage = new IIEnergyStorage(0);
		this.inventory = NonNullList.withSize(4, ItemStack.EMPTY);
		this.vise = new MultiblockInteractablePart(22);
		this.upgradeManager = new UpgradeManager<>(this);
	}

	//--- Handling ---//

	@Override
	public void onBeforeFirstTick()
	{
		super.onBeforeFirstTick();
		if(world.isRemote)
			sounds = new SoundHandler(this);
	}

	@Override
	protected void dummyCleanup()
	{
		super.dummyCleanup();
		this.outputHandler = this.sawdustOutputHandler = null;
		this.insertionHandler = null;
		this.upgradeManager = null;
		this.rotary = null;
		this.vise = null;

	}

	@Override
	protected void onUpdate()
	{
		this.vise.update();
		this.upgradeManager.update();

		if(!world.isRemote&&rotary.update())
			return;

		if(!world.isRemote&&rotary.hasInput()&&rotary.getStorage().getRotationSpeed() > 0)
		{
			//Hurt entities stepping on sawblade
			ItemStack sawStack = inventory.get(SLOT_SAWBLADE);

			if(sawStack.getItem() instanceof ISawblade)
				if(world.getTotalWorldTime()%Math.ceil(3-MathHelper.clamp(rotary.getStorage().getRotationSpeed()/360f, 0, 2))==0)
				{
					int hardness = ((ISawblade)sawStack.getItem()).getHardness(sawStack)*2;
					Vec3i v = facing.getDirectionVec();
					List<EntityLivingBase> entities = world.getEntitiesWithinAABB(EntityLivingBase.class,
							new AxisAlignedBB(getBlockPosForPos(2).offset(EnumFacing.UP)).offset(v.getX()*0.5, v.getY()*0.5, v.getZ()*0.5));
					for(EntityLivingBase l : entities)
						l.attackEntityFrom(IIDamageSources.SAWMILL_DAMAGE, hardness);
				}
		}
		super.onUpdate();

		if(world.isRemote)
		{
			if(currentProcess!=null)
				currentProcess.recipe.getSoundAnimation().handleSounds(sounds, (int)currentProcess.ticks, 1f);
		}
		else //Output items
		{
			attemptStackOutput(outputHandler, 1, getDirection("output"), getPOI("item_output"));
			attemptStackOutput(sawdustOutputHandler, 1, EnumFacing.UP, getPOI("sawdust"));
		}
	}

	//--- Capabilities ---//

	@Override
	public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			return getCapability(capability, facing)!=null;
		if(capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			return isPOI("item_input")||(isPOI("item_output")&&getDirection("output")==facing)
					||(isPOI("sawdust")&&facing==EnumFacing.DOWN);
		return super.hasCapability(capability, facing);
	}

	@Nonnull
	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
		{
			if(!formed||!isPOI(MultiblockPOI.ROTARY_INPUT)||(facing!=null&&facing.getOpposite()!=getDirection("rotary_input")))
				return null;
			TileEntitySawmill master = master();
			return master!=null&&master.formed&&!master.isInvalid()?CapabilityRotaryEnergy.ROTARY_ENERGY.cast(master.rotary.getStorage()): null;
		}
		if(capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
		{
			TileEntitySawmill master = master();
			if(master==null)
				return super.getCapability(capability, facing);
			if(isPOI("item_input")) //all directions are allowed
				return (T)master.insertionHandler;
			else if(isPOI("item_output")&&getDirection("output")==facing)
				return (T)master.outputHandler;
			else if(isPOI("sawdust")&&facing==EnumFacing.DOWN)
				return (T)master.sawdustOutputHandler;
		}
		return super.getCapability(capability, facing);
	}

	//--- Rotary Limits ---//

	private RotaryLimits getConfiguredRotaryLimits()
	{
		boolean upgraded = upgradeManager.has(IIContent.UPGRADE_IMPROVED_GEARBOX);
		return new RotaryLimits(upgraded?Sawmill.speedEfficient: Sawmill.speedMin,
				upgraded?Sawmill.speedGearboxUpgrade: Sawmill.speedEfficient, Sawmill.speedBreaking,
				Sawmill.torqueMin, Sawmill.torqueEfficient, Sawmill.torqueBreaking);
	}

	//--- NBT ---//

	@Override
	public void receiveMessageFromClient(NBTTagCompound message)
	{
		//Keep rotary readings server-side
		if(message.hasKey("rotation"))
		{
			message = message.copy();
			message.removeTag("rotation");
		}
		super.receiveMessageFromClient(message);
	}

	//--- IGuiTile ---//

	@Override
	public IIGUI getGUI()
	{
		return IIGUI.SAWMILL;
	}

	//--- TileEntityMultiblockProduction ---//

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		if(slot==SLOT_INPUT)
			return SawmillRecipe.streamRecipes(SawmillRecipe.class)
					.anyMatch(recipe -> recipe.itemInput.matchesItemStackIgnoringSize(stack));
		return true;
	}

	@Override
	protected IIMultiblockProcess<SawmillRecipe> findNewProductionProcess()
	{

		ItemStack stackSawblade = inventory.get(SLOT_SAWBLADE);

		if(stackSawblade.isEmpty()||!(stackSawblade.getItem() instanceof ISawblade))
			return null;
		ISawblade saw = (ISawblade)stackSawblade.getItem();

		final int sawHardness = saw.getHardness(stackSawblade);
		List<SawmillRecipe> recipes = SawmillRecipe.streamRecipes(SawmillRecipe.class)
				.filter(recipe -> recipe.itemInput.matchesItemStack(inventory.get(SLOT_INPUT)))
				.filter(recipe -> recipe.getHardness() <= sawHardness)
				.collect(Collectors.toList());
		if(recipes.isEmpty())
			return null;

		//Compare the input item to the recipe input, and sort recipes with matching input first, so that the correct output is used for the specific log type
		recipes.sort((recipe1, recipe2) -> {
			int left = recipe1.itemInput.stack.isItemEqual(inventory.get(SLOT_INPUT))?0: 1;
			int right = recipe2.itemInput.stack.isItemEqual(inventory.get(SLOT_INPUT))?0: 1;
			return Integer.compare(left, right);
		});
		SawmillRecipe found = recipes.get(0);

		//Store actual input item for display before consuming
		ItemStack displayInput = inventory.get(SLOT_INPUT).copy();
		displayInput.setCount(found.itemInput.inputSize);

		//Consume input
		inventory.get(SLOT_INPUT).shrink(found.itemInput.inputSize);
		return new IIMultiblockProcess<>(found).withNBT(nbt -> nbt.withItemStack("displayInput", displayInput));
	}

	@Override
	protected IIMultiblockProcess<SawmillRecipe> getProcessByName(String name)
	{
		SawmillRecipe recipe = IIMultiblockRecipe.getRecipe(SawmillRecipe.class, name);
		return recipe==null?null: new IIMultiblockProcess<>(recipe);
	}

	@Override
	public float getProductionStep(IIMultiblockProcess<SawmillRecipe> process, boolean simulate)
	{
		float efficiency = rotary.getWorkRate();
		if(upgradeManager.has(IIContent.UPGRADE_IMPROVED_GEARBOX))
			efficiency *= Sawmill.gearboxUpgradeEfficiency;

		if(inventory.get(SLOT_SAWBLADE).getItem() instanceof ISawblade&&efficiency > 0&&
				inventory.get(SLOT_OUTPUT).getCount()+process.recipe.itemOutput.getCount() <= getSlotLimit(SLOT_OUTPUT))
			return efficiency;
		return 0;
	}

	@Override
	protected boolean attemptProductionOutput(IIMultiblockProcess<SawmillRecipe> process)
	{
		//Use correct output based on actual input wood type
		ItemStack output = process.recipe.itemOutput.copy();
		if(output.isEmpty())
			output = process.recipe.itemOutput.copy();
		ItemStack sawdust = process.recipe.itemSecondaryOutput.copy();

		if(upgradeManager.has(IIContent.UPGRADE_SAW_UNREGULATOR))
			if(!sawdust.isEmpty()&&output.getCount() > 1)
			{
				output.shrink(1);
				sawdust.grow(1);
			}

		outputOrDrop(output, outputHandler, facing, getPOI("item_output"));
		outputOrDrop(sawdust, sawdustOutputHandler, EnumFacing.DOWN, getPOI("sawdust"));
		return true;
	}

	@Override
	protected void onProductionFinish(IIMultiblockProcess<SawmillRecipe> process)
	{
		ItemStack sawblade = inventory.get(SLOT_SAWBLADE);
		if(sawblade.getItem() instanceof ISawblade)
			((ISawblade)sawblade.getItem()).damageTool(sawblade, process.recipe.getHardness());
	}

	//--- IBooleanAnimatedPartsBlock ---//

	@Override
	public void onAnimationChangeClient(boolean state, int part)
	{
		vise.setState(state);
	}

	@Override
	public void onAnimationChangeServer(boolean state, int part)
	{
		if(vise.setState(state))
			world.playSound(null, getPos(), state?IISounds.viseOpen: IISounds.viseClose, SoundCategory.BLOCKS, 1f, 1f);
		IIPacketHandler.sendToClient(new MessageBooleanAnimatedPartsSync(part, state, this));
	}

	//--- IManagedUpgradableDevice ---//

	@Nonnull
	@Override
	public UpgradeManager<TileEntitySawmill> getUpgradeManager()
	{
		return upgradeManager;
	}
}
