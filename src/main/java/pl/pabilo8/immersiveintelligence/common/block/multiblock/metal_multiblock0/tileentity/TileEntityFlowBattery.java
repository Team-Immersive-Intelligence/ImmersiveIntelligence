package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.tileentity;

import blusunrize.immersiveengineering.api.IEEnums.SideConfig;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IPlayerInteraction;
import blusunrize.immersiveengineering.common.util.EnergyHelper;
import blusunrize.immersiveengineering.common.util.EnergyHelper.IEForgeEnergyWrapper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import pl.pabilo8.immersiveintelligence.api.crafting.FlowBatteryRecipe;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.api.data.IIDataHandlingUtils;
import pl.pabilo8.immersiveintelligence.api.data.types.DataTypeFloat;
import pl.pabilo8.immersiveintelligence.api.data.types.DataTypeInteger;
import pl.pabilo8.immersiveintelligence.api.data.types.DataTypeString;
import pl.pabilo8.immersiveintelligence.api.data.types.generic.DataType;
import pl.pabilo8.immersiveintelligence.api.utils.IBooleanAnimatedPartsBlock;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.FlowBattery;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock.MultiblockFlowBattery;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageBooleanAnimatedPartsSync;
import pl.pabilo8.immersiveintelligence.common.util.IIEnergyStorage;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.fluid.FilteredFluidTank;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IIIGuiMultiblockTile;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.TileEntityMultiblockIIGeneric;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.util.MultiblockInteractablePart;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Locale;

import static pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock0.multiblock.MultiblockFlowBattery.PORTS;

/**
 * Stores energy in a pair of reversible electrolyte tanks.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 23.12.2026
 */
public class TileEntityFlowBattery extends TileEntityMultiblockIIGeneric<TileEntityFlowBattery>
		implements IIIGuiMultiblockTile, IPlayerInteraction, IBooleanAnimatedPartsBlock
{
	private static final int INPUT = 1, OUTPUT = -1, NONE = 0;

	@SyncNBT(name = "inert", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED})
	public FilteredFluidTank tankInert;
	@SyncNBT(name = "active", events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_RECIPE_CHANGED})
	public FilteredFluidTank tankActive;
	@SyncNBT(events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_CUSTOM1})
	public int[] ports = {INPUT, INPUT, INPUT, INPUT};

	public MultiblockInteractablePart drawer1 = new MultiblockInteractablePart(8);
	public MultiblockInteractablePart drawer2 = new MultiblockInteractablePart(8);
	private IEForgeEnergyWrapper portWrapper;

	public TileEntityFlowBattery()
	{
		super(MultiblockFlowBattery.INSTANCE);
		this.energyStorage = new IIEnergyStorage(FlowBattery.energyCapacity);
		this.tankInert = new FilteredFluidTank(FlowBattery.fluidCapacity)
				.withInputFilter(stack -> FlowBatteryRecipe.canFill(stack, tankActive.getFluid(), true))
				.withOnContentsChanged(() -> updateTileForEvent(SyncEvents.TILE_RECIPE_CHANGED));
		this.tankActive = new FilteredFluidTank(FlowBattery.fluidCapacity)
				.withInputFilter(stack -> FlowBatteryRecipe.canFill(stack, tankInert.getFluid(), false))
				.withOnContentsChanged(() -> updateTileForEvent(SyncEvents.TILE_RECIPE_CHANGED));
	}

	@Override
	protected void dummyCleanup()
	{
		super.dummyCleanup();
		tankInert = tankActive = null;
		drawer1 = drawer2 = null;
		ports = null;
	}

	@Nullable
	public FlowBatteryRecipe getElectrolyte()
	{
		return FlowBatteryRecipe.findRecipe(tankInert.getFluid()!=null?tankInert.getFluid(): tankActive.getFluid());
	}

	@Override
	protected void onUpdate()
	{
		if(!formed)
			return;
		if(world.isRemote)
		{
			drawer1.setState(tankInert.getFluidAmount() > 0);
			drawer2.setState(tankActive.getFluidAmount() > 0);
			drawer1.update();
			drawer2.update();
			return;
		}

		if(isEnabled())
		{
			boolean input = false, output = false;
			for(int i = 0; i < PORTS.length; i++)
				if(ports[i]==INPUT)
					input = true;
				else if(ports[i]==OUTPUT)
				{
					output = true;
					if(energyStorage.getEnergyStored() > 0)
						outputEnergy(getPOIPos(PORTS[i]).up());
				}

			// Mixed ports use the buffer midpoint to prevent repeated conversion at idle.
			int target = output?(input?energyStorage.getMaxEnergyStored()/2: energyStorage.getMaxEnergyStored()): 0;
			int surplus = energyStorage.getEnergyStored()-target;
			if(input&&surplus >= FlowBattery.chargeCost)
				convert(tankInert, tankActive, surplus);
			else if(output&&surplus < 0)
				convert(tankActive, tankInert, -surplus);
		}
	}

	private void convert(FilteredFluidTank source, FilteredFluidTank destination, int availableEnergy)
	{
		FlowBatteryRecipe recipe = FlowBatteryRecipe.findRecipe(source.getFluid());
		if(recipe==null||recipe.charge!=(source==tankInert))
			return;
		int energy = recipe.getEnergyPerMillibucket();
		int amount = Math.min(availableEnergy/energy, Math.min(FlowBattery.conversionRate, source.getFluidAmount()));
		if(amount <= 0)
			return;

		FluidStack result = new FluidStack(recipe.output, amount);
		amount = destination.fill(result, false);
		if(amount <= 0)
			return;

		result.amount = amount;
		source.drain(amount, true);
		destination.fill(result, true);
		if(recipe.charge)
			energyStorage.extractEnergy(amount*energy, false);
		else
			energyStorage.receiveEnergy(amount*energy, false);
		markDirty();
	}

	private void outputEnergy(BlockPos target)
	{
		if(!world.isBlockLoaded(target))
			return;
		int sent = EnergyHelper.insertFlux(world.getTileEntity(target), EnumFacing.DOWN, energyStorage.getEnergyStored(), false);
		if(sent > 0)
		{
			energyStorage.extractEnergy(sent, false);
		}
	}

	private boolean isEnabled()
	{
		BlockPos control = getPOIPos("redstone");
		return world.isBlockLoaded(control)&&world.isBlockPowered(control)==redstoneControlInverted;
	}

	//--- Connections ---//

	@Override
	protected IFluidTank[] getFluidTanks(int pos, EnumFacing side)
	{
		if(formed&&!isInvalid())
		{
			if(multiblock.isPointOfInterest(pos, "input_charged")&&side==getDirection("input_charged")
					||multiblock.isPointOfInterest(pos, "output_charged")&&side==getDirection("output_charged"))
				return new IFluidTank[]{tankActive};
			if(multiblock.isPointOfInterest(pos, "input_uncharged")&&side==getDirection("input_uncharged")
					||multiblock.isPointOfInterest(pos, "output_uncharged")&&side==getDirection("output_uncharged"))
				return new IFluidTank[]{tankInert};
		}
		return super.getFluidTanks(pos, side);
	}

	@Nonnull
	@Override
	public SideConfig getEnergySideConfig(@Nullable EnumFacing side)
	{
		if(formed&&(side==null||side==EnumFacing.UP))
			for(int i = 0; i < PORTS.length; i++)
				if(isPOI(PORTS[i]))
				{
					TileEntityFlowBattery master = master();
					if(master!=null&&master.formed&&!master.isInvalid()&&master.isEnabled())
						return master.getPort(i);
					break;
				}
		return SideConfig.NONE;
	}

	@Override
	public IEForgeEnergyWrapper getCapabilityWrapper(EnumFacing side)
	{
		if(getEnergySideConfig(side)==SideConfig.NONE)
			return null;
		if(portWrapper==null)
			portWrapper = new IEForgeEnergyWrapper(this, EnumFacing.UP)
			{
				@Override
				public boolean canReceive()
				{
					return getEnergySideConfig(EnumFacing.UP)==SideConfig.INPUT;
				}

				@Override
				public boolean canExtract()
				{
					return getEnergySideConfig(EnumFacing.UP)==SideConfig.OUTPUT;
				}
			};
		return portWrapper;
	}

	public SideConfig getPort(int index)
	{
		return ports[index]==INPUT?SideConfig.INPUT: ports[index]==OUTPUT?SideConfig.OUTPUT: SideConfig.NONE;
	}

	public void cyclePort(int index)
	{
		if(index >= 0&&index < PORTS.length)
			setPorts(index, ports[index]==INPUT?OUTPUT: ports[index]==OUTPUT?NONE: INPUT);
	}

	private void setPorts(int index, int mode)
	{
		if(index==-1)
			Arrays.fill(ports, mode);
		else
			ports[index] = mode;
		markDirty();
		updateTileForEvent(SyncEvents.TILE_CUSTOM1);
	}

	//--- Data ---//

	@Override
	public void receiveMessageFromClient(NBTTagCompound message)
	{
		// The container validates port buttons. Clients cannot write tile data.
	}

	@Nullable
	private DataType getCallback(String name)
	{
		return switch(name)
		{
			case "get_energy" -> new DataTypeInteger(energyStorage.getEnergyStored());
			case "get_fluid_inert" -> new DataTypeInteger(tankInert.getFluidAmount());
			case "get_fluid_active" -> new DataTypeInteger(tankActive.getFluidAmount());
			case "get_ratio" ->
			{
				FlowBatteryRecipe pair = getElectrolyte();
				yield new DataTypeFloat(pair==null?0: pair.efficiency/100f);
			}
			default ->
			{
				for(int i = 0; i < PORTS.length; i++)
					if(name.equals("get_port_config"+(i+1)))
						yield new DataTypeString(getPort(i).name().toLowerCase(Locale.ROOT));
				yield null;
			}
		};
	}

	@Override
	public void receiveData(DataPacket packet, int pos)
	{
		if(world.isRemote||!formed)
			return;
		String command = IIDataHandlingUtils.asString('c', packet);
		DataPacket reply;
		if(IIDataHandlingUtils.isCallbackPacket(packet))
			reply = IIDataHandlingUtils.handleCallback(packet, this::getCallback);
		else if(command.startsWith("get_"))
		{
			DataType value = getCallback(command);
			if(value==null)
				return;
			reply = new DataPacket();
			reply.set('c', value);
		}
		else
		{
			int mode;
			switch(command)
			{
				case "set_input", "set_all_input" -> mode = INPUT;
				case "set_output", "set_all_output" -> mode = OUTPUT;
				case "set_none", "set_all_none" -> mode = NONE;
				default -> {return;}
			}
			if(command.startsWith("set_all_"))
				setPorts(-1, mode);
			else if(packet.get('p') instanceof DataTypeInteger port&&port.value >= 1&&port.value <= PORTS.length)
				setPorts(port.value-1, mode);
			return;
		}
		if(reply!=null)
			sendData(reply, getDirection("data"), pos);
	}

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		return false;
	}

	@Override
	public boolean interact(@Nonnull EnumFacing side, @Nonnull EntityPlayer player, @Nonnull EnumHand hand,
							@Nonnull ItemStack heldItem, float hitX, float hitY, float hitZ)
	{
		if(FluidUtil.getFluidHandler(heldItem)==null)
			return false;
		IFluidHandler handler = getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side);
		return handler!=null&&FluidUtil.interactWithFluidHandler(player, hand, handler);
	}

	@Override
	public boolean canOpenGui()
	{
		return formed;
	}

	@Override
	public IIGUI getGUI()
	{
		return IIGUI.FLOW_BATTERY;
	}

	@Override
	public void onGuiOpened(@Nonnull EntityPlayer player, boolean clientside)
	{
		if(!clientside)
			updateTileForEvent(SyncEvents.TILE_GUI_OPENED);
	}

	//--- IBooleanAnimatedPartsBlock ---//

	@Override
	public void onAnimationChangeClient(boolean state, int part)
	{
		MultiblockInteractablePart.setStates(state, part, drawer1, drawer2);
	}

	@Override
	public void onAnimationChangeServer(boolean state, int part)
	{
		if(MultiblockInteractablePart.setStates(state, part, drawer1, drawer2)!=null)
			IIPacketHandler.sendToClient(new MessageBooleanAnimatedPartsSync(part, state, this));
	}
}
