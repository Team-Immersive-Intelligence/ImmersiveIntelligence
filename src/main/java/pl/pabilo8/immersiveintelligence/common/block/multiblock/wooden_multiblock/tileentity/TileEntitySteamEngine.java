package pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.tileentity;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IPlayerInteraction;
import blusunrize.immersiveengineering.common.util.inventory.IEInventoryHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import pl.pabilo8.immersiveintelligence.api.SteamEngineFuelHandler;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.DieselEngine;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.SteamEngine;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock.MultiblockSteamEngine;
import pl.pabilo8.immersiveintelligence.common.entity.tactile.EntityAMTTactile;
import pl.pabilo8.immersiveintelligence.common.entity.tactile.TactileManager;
import pl.pabilo8.immersiveintelligence.common.entity.tactile.TactileManager.ITactileListener;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageParticleEffect;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.fluid.FilteredFluidTank;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IIIGuiMultiblockTile;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.TileEntityMultiblockIIGeneric;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockPOI;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import static pl.pabilo8.immersiveintelligence.common.block.multiblock.wooden_multiblock.multiblock.MultiblockSteamEngine.*;

/**
 * Heats a compatible fluid to produce rotary power.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 08.12.2026
 * @since 07.12.2026
 */
public class TileEntitySteamEngine extends TileEntityMultiblockIIGeneric<TileEntitySteamEngine>
		implements IIIGuiMultiblockTile, ITactileListener, IPlayerInteraction
{
	@SyncNBT(name = "water_tank", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_CUSTOM1, SyncEvents.TILE_RECIPE_CHANGED})
	public FilteredFluidTank fluidTank = new FilteredFluidTank(SteamEngine.waterCapacity)
	{
		@Override
		protected void onContentsChanged()
		{
			if(hasWorld()&&!world.isRemote)
			{
				if(getFluidAmount()==0)
					heat = 0;
				tankChanged = true;
			}
		}
	}.withInputFilter(SteamEngineFuelHandler::isValidFluid);
	private IEInventoryHandler fuelInput = getSingleInventoryHandler(SLOT_FUEL, true, false);

	@SyncNBT(events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_CUSTOM1})
	public int burnTicks, maxBurnTicks;
	/**
	 * Additional temperature above the fluid temperature, in kelvin.
	 */
	@SyncNBT(events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_CUSTOM1})
	public int heat;
	@SyncNBT(events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_CUSTOM1})
	public boolean working;
	@SyncNBT(events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_CUSTOM1})
	public float phase;
	private boolean tankChanged;
	private RotaryPower generated = RotaryPower.STOPPED, lastSyncedOutput;
	@SyncNBT(name = "shaft_output", time = 0, events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_CUSTOM1})
	public RotaryStorage rotaryOutput = new RotaryStorage();

	private TactileManager tactileManager;
	public RotaryStorage rotation = new RotaryStorage()
	{
		@Override
		public float getTorque()
		{
			return DieselEngine.producedTorque*getOutputFraction();
		}

		@Override
		public float getRotationSpeed()
		{
			return DieselEngine.producedSpeed*getOutputFraction();
		}

		@Override
		public float getOutputTorque()
		{
			return rotaryOutput.getTorque();
		}

		@Override
		public float getOutputRotationSpeed()
		{
			return rotaryOutput.getRotationSpeed();
		}

		@Override
		public RotationSide getSide(@Nullable EnumFacing side)
		{
			return side==null||side==getDirection(ROTARY_OUTPUT)?RotationSide.OUTPUT: RotationSide.NONE;
		}

		@Override
		public RotaryPower transmitRotaryPower(RotaryPower input)
		{
			return generated;
		}

		@Override
		public void receiveRotaryPower(@Nullable RotaryPower input, RotaryPower output)
		{
			output.applyTo(rotaryOutput);
			boolean runningChanged = lastSyncedOutput==null||(output==RotaryPower.STOPPED)!=(lastSyncedOutput==RotaryPower.STOPPED);
			if(runningChanged||world.getTotalWorldTime()%10==0&&(working||heat > 0||burnTicks > 0||tankChanged))
			{
				lastSyncedOutput = output;
				tankChanged = false;
				updateTileForEvent(SyncEvents.TILE_CUSTOM1);
			}
		}
	};

	public TileEntitySteamEngine()
	{
		super(MultiblockSteamEngine.INSTANCE);
		this.inventory = NonNullList.withSize(3, ItemStack.EMPTY);
	}

	//--- Handling ---//

	@Override
	public void onBeforeFirstTick()
	{
		super.onBeforeFirstTick();
		if(!world.isRemote)
			this.tactileManager = new TactileManager(multiblock, this, true);
	}

	@Override
	protected void dummyCleanup()
	{
		super.dummyCleanup();
		this.fluidTank = null;
		this.fuelInput = null;
		this.rotation = this.rotaryOutput = null;
	}

	@Override
	protected void onUpdate()
	{
		if(!formed)
			return;
		if(world.isRemote)
		{
			phase = getAnimationProgress(1);
			return;
		}

		boolean bucketChanged = IIUtils.handleBucketTankInteraction(fluidTank, inventory, SLOT_BUCKET_IN, SLOT_BUCKET_OUT, false,
				SteamEngineFuelHandler::isValidFluid);

		int previousHeat = heat, previousBurnTicks = burnTicks;
		boolean wasWorking = working;
		int fluidUse = Math.min(SteamEngine.waterPerTick, fluidTank.getCapacity());
		FluidStack fluid = fluidTank.getFluid();
		boolean hasFluid = SteamEngineFuelHandler.isValidFluid(fluid)&&fluidTank.getFluidAmount() >= fluidUse;
		int baseTemperature = getBaseTemperature();
		int maximumAddedHeat = Math.max(0, getFullOutputTemperature()-baseTemperature);
		boolean needsFuel = burnTicks <= 0;
		boolean burning = hasFluid&&maximumAddedHeat > 0&&burnFuel();
		if(bucketChanged||(needsFuel&&burning))
			updateTileForEvent(SyncEvents.TILE_RECIPE_CHANGED);
		heat = (int)MathHelper.clamp(heat+(burning?1d: -2d), 0, maximumAddedHeat);
		working = hasFluid&&getTemperature() >= SteamEngine.minimumTemperature;
		//Sample output before draining fluid
		generated = RotaryPower.input(rotation);

		phase = getAnimationProgress(1);
		tactileManager.update(WORK_ANIMATION, phase);
		if(working&&world.getTotalWorldTime()%2==0)
		{
			if(phase >= 0.325f&&phase <= 0.5f)
				emitSteam("steam_spawn1");
			if(phase >= 0.225f&&phase <= 0.425f)
				emitSteam("steam_spawn2");
		}


		if(working)
			fluidTank.drain(fluidUse, true);
		if(bucketChanged||tankChanged||heat!=previousHeat||burnTicks!=previousBurnTicks)
			updateTileForEvent(SyncEvents.TILE_CUSTOM1);
		if(wasWorking!=working||previousHeat!=heat&&heat==0||previousBurnTicks!=burnTicks&&burnTicks==0)
			tankChanged = true;

		RotaryPower share = rotation.publishOutput(world, getPOIPos(MultiblockPOI.ROTARY_OUTPUT), generated);
		rotation.receiveRotaryPower(null, share);
	}

	private boolean burnFuel()
	{
		if(burnTicks <= 0)
		{
			ItemStack fuel = inventory.get(SLOT_FUEL);
			int furnaceTicks = TileEntityFurnace.getItemBurnTime(fuel);
			if(furnaceTicks <= 0)
				return false;
			this.burnTicks = Math.max(1, (int)Math.ceil(furnaceTicks/SteamEngine.fuelBurnRate));
			this.maxBurnTicks = burnTicks;
			ItemStack remainder = fuel.getItem().getContainerItem(fuel);
			fuel.shrink(1);
			if(fuel.isEmpty())
				inventory.set(SLOT_FUEL, remainder);
			else if(!remainder.isEmpty())
			{
				EnumFacing inputDirection = getDirection(COAL_INPUT);
				BlockPos output = getPos();
				if(inputDirection!=null)
				{
					BlockPos outside = getPOIPos(COAL_INPUT).offset(inputDirection);
					if(world.isBlockLoaded(outside))
						output = outside;
				}
				InventoryHelper.spawnItemStack(world, output.getX(), output.getY(), output.getZ(), remainder);
			}
		}
		burnTicks--;
		return true;
	}

	//--- Temperature ---//

	public int getTemperature()
	{
		return fluidTank.getFluidAmount()==0?0: (int)Math.min(Integer.MAX_VALUE, (long)getBaseTemperature()+heat);
	}

	private int getBaseTemperature()
	{
		FluidStack fluid = fluidTank.getFluid();
		return fluid==null?0: Math.max(0, fluid.getFluid().getTemperature());
	}

	public static int getFullOutputTemperature()
	{
		return Math.max(SteamEngine.minimumTemperature, SteamEngine.maximumTemperature);
	}

	private float getOutputFraction()
	{
		if(!working)
			return 0;
		int minimumTemperature = SteamEngine.minimumTemperature;
		return MathHelper.clamp((getTemperature()-(float)minimumTemperature+1)
				/(getFullOutputTemperature()-(float)minimumTemperature+1), 0, 1);
	}

	//--- Animation ---//

	public float getAnimationProgress(float partialTicks)
	{
		return (phase+partialTicks*getOutputFraction()/16)%1;
	}

	private void emitSteam(String partName)
	{
		EntityAMTTactile piston = tactileManager.getPart(partName);
		EnumFacing smokeFacing = getDirection("smoke_exhaust_dir");
		if(piston!=null&&smokeFacing!=null)
		{
			Vec3d origin = piston.getPositionVector();
			IIPacketHandler.sendToClient(new MessageParticleEffect("smoke/exhaust/steam_engine",
					world, origin, new Vec3d(smokeFacing.getFrontOffsetX()*-0.25, 0.045, smokeFacing.getFrontOffsetZ()*-0.25), 0, 0, null));
		}
	}

	@Nullable
	@Override
	public TactileManager getTactileHandler()
	{
		return tactileManager;
	}

	//--- Capabilities ---//

	@Override
	public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY||capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
			return getCapability(capability, side)!=null;
		return super.hasCapability(capability, side);
	}

	@Nullable
	@SuppressWarnings("NullableProblems")
	@Override
	public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
		{
			if(!formed||!isPOI(MultiblockPOI.ROTARY_OUTPUT)||(side!=null&&side!=getDirection(ROTARY_OUTPUT)))
				return null;
			TileEntitySteamEngine master = master();
			return master!=null&&master.formed&&!master.isInvalid()?CapabilityRotaryEnergy.ROTARY_ENERGY.cast(master.rotation): null;
		}
		if(capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
		{
			if(!formed||!isPOI(MultiblockPOI.ITEM_INPUT)||(side!=null&&side!=getDirection(COAL_INPUT)))
				return null;
			TileEntitySteamEngine master = master();
			return master!=null&&master.formed&&!master.isInvalid()?CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(master.fuelInput): null;
		}
		return super.getCapability(capability, side);
	}

	@Override
	protected IFluidTank[] getFluidTanks(int pos, EnumFacing side)
	{
		if(formed&&!isInvalid()&&(
				(multiblock.isPointOfInterest(pos, MultiblockPOI.FLUID_INPUT)&&side==getDirection(FLUID_INPUT))
						||(multiblock.isPointOfInterest(pos, MultiblockPOI.FLUID_OUTPUT)&&side==getDirection(FLUID_OUTPUT))))
			return new FilteredFluidTank[]{fluidTank};
		return super.getFluidTanks(pos, side);
	}

	//--- Inventory ---//

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		if(slot==SLOT_FUEL)
			return TileEntityFurnace.isItemFuel(stack);
		if(slot==SLOT_BUCKET_IN)
			return SteamEngineFuelHandler.isValidFluid(FluidUtil.getFluidContained(stack));
		return false;
	}

	//--- IPlayerInteraction ---//

	@Override
	public boolean interact(@Nonnull EnumFacing side, @Nonnull EntityPlayer player, @Nonnull EnumHand hand,
							@Nonnull ItemStack heldItem, float hitX, float hitY, float hitZ)
	{
		if(!isPOI(MultiblockPOI.FLUID)||FluidUtil.getFluidHandler(heldItem)==null)
			return false;
		IFluidHandler handler = getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side);
		return handler!=null&&FluidUtil.interactWithFluidHandler(player, hand, handler);
	}

	//--- IGuiTile ---//

	@Override
	public boolean canOpenGui()
	{
		return formed;
	}

	@Override
	public IIGUI getGUI()
	{
		return IIGUI.STEAM_ENGINE;
	}

	@Override
	public void onGuiOpened(@Nonnull EntityPlayer player, boolean clientside)
	{
		if(!clientside)
			updateTileForEvent(SyncEvents.TILE_GUI_OPENED);
	}
}
