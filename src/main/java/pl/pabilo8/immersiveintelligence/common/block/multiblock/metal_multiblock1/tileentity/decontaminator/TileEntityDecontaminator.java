package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import pl.pabilo8.immersiveintelligence.api.DecontaminatorHandler;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Decontaminator;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.multiblock.MultiblockDecontaminator;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar.Bay;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar.DecontaminatorDroneState;
import pl.pabilo8.immersiveintelligence.common.entity.vehicle.EntityDecontaminationDrone;
import pl.pabilo8.immersiveintelligence.common.util.DecontaminatorEffectMatrix;
import pl.pabilo8.immersiveintelligence.common.util.DecontaminatorEffectMatrix.SprayLine;
import pl.pabilo8.immersiveintelligence.common.util.IIEnergyStorage;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.fluid.FilteredMultiFluidTank;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.IIMultiblockInterfaces.IIIGuiMultiblockTile;
import pl.pabilo8.immersiveintelligence.common.util.multiblock.TileEntityMultiblockIIGeneric;

import javax.annotation.Nullable;

/**
 * Services four drones and assigns exclusive spray lines to their bays.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public class TileEntityDecontaminator extends TileEntityMultiblockIIGeneric<TileEntityDecontaminator> implements IIIGuiMultiblockTile
{
	@SyncNBT(events = SyncEvents.TILE_GUI_OPENED)
	public FilteredMultiFluidTank tank = new FilteredMultiFluidTank(Decontaminator.fluidCapacity)
			.withInputFilter(stack -> DecontaminatorHandler.accepts(stack.getFluid()));
	@SyncNBT(events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_CUSTOM1})
	public DroneHangar hangar = new DroneHangar();
	private DecontaminatorEffectMatrix matrix;
	private boolean changed;
	private int lastFluidAmount, lastEnergy;

	public TileEntityDecontaminator()
	{
		super(MultiblockDecontaminator.INSTANCE);
		inventory = NonNullList.withSize(2, ItemStack.EMPTY);
		energyStorage = new IIEnergyStorage(Decontaminator.energyCapacity);
	}

	@Override
	protected void dummyCleanup()
	{
		super.dummyCleanup();
		tank = null;
		hangar = null;
	}

	//--- Hangar Updates ---//

	@Override
	protected void onUpdate()
	{
		if(world.isRemote||!formed)
			return;

		//Service drone bays
		changed |= IIUtils.handleBucketTankInteraction(tank, inventory, 0, 1, true);
		long time = world.getTotalWorldTime();
		for(int i = 0; i < hangar.bays.length; i++)
			updateBay(i, hangar.bays[i], time);

		//Sync changed supplies
		if(!changed&&lastFluidAmount==tank.getFluidAmount()&&lastEnergy==energyStorage.getEnergyStored())
			return;
		if(time%20==0)
		{
			updateTileForEvent(SyncEvents.TILE_GUI_OPENED);
			lastFluidAmount = tank.getFluidAmount();
			lastEnergy = energyStorage.getEnergyStored();
			changed = false;
		}
	}

	private void updateBay(int slot, Bay bay, long time)
	{
		switch(bay.state)
		{
			case DOCKED:
				service(bay, time);
				if((time+slot)%5==0&&bay.isServiced()&&getSpawnPoint(slot)!=null&&provision(slot, bay))
					setState(bay, DecontaminatorDroneState.DEPLOY_BEGIN);
				break;
			case DEPLOY_BEGIN:
				if(time >= bay.until)
					launch(slot, bay);
				break;
			case DEPLOY_END:
				if(time >= bay.until)
					setState(bay, DecontaminatorDroneState.AIRBORNE);
				break;
			case AIRBORNE:
				checkAircraft(bay);
				break;
			case REPLACING:
				if(bay.until==0)
					setState(bay, DecontaminatorDroneState.REPLACING);
				if(time < bay.until)
					break;
				bay.health = Decontaminator.droneHealth;
				setState(bay, DecontaminatorDroneState.DOCKED);
				break;
			case LANDING:
				if(time >= bay.until)
					setState(bay, DecontaminatorDroneState.DOCKED);
				break;
		}
	}

	private void checkAircraft(Bay bay)
	{
		boolean missing = bay.lastPosition!=null&&world.isBlockLoaded(bay.lastPosition)
				&&((WorldServer)world).getEntityFromUuid(bay.aircraft)==null;
		bay.missingTicks = missing?bay.missingTicks+1: 0;
		if(bay.missingTicks >= 100)
			replace(bay);
	}

	private void service(Bay bay, long time)
	{
		int charge = energyStorage.extractEnergy(Math.min(4000, Decontaminator.droneEnergy-bay.energy), false);
		bay.energy += charge;

		if(bay.health < Decontaminator.droneHealth&&time%10==0)
		{
			bay.health++;
			changed = true;
		}
		changed |= charge > 0;
		changed |= bay.refill(tank);
	}

	//--- Target Selection ---//

	private boolean provision(int slot, Bay bay)
	{
		if(getRedstoneAtPos(0))
			return false;
		if(bay.canDepart(tank.getFluidAmount())&&assignLine(slot, bay))
			return true;

		//Exchange incompatible cargo
		FluidStack cargo = bay.tank.getFluid();
		int capacity = bay.tank.getCapacity();
		for(FluidStack supply : tank.fluids)
		{
			if(supply.amount < capacity||supply.isFluidEqual(cargo))
				continue;
			SprayLine line = getMatrix().getTarget(world, getPos(), supply.getFluid(), quadrant(slot), this::isReserved);
			if(line==null)
				continue;
			FluidStack loaded = tank.drain(new FluidStack(supply, capacity), true);
			if(loaded==null)
				return false;
			if(cargo!=null)
				tank.fill(cargo, true);
			bay.tank.setFluid(loaded);
			changed = true;
			if(!bay.canDepart(tank.getFluidAmount()))
				return false;
			bay.line = line;
			return true;
		}
		return false;
	}

	private int quadrant(int slot)
	{
		//Follow the hangar orientation
		Vec3d exit = getSpawnPoint(slot);
		if(exit==null)
			return slot;
		BlockPos base = getPos();
		return EnumFacing.getFacingFromVector((float)(exit.x-base.getX()-0.5), 0,
				(float)(exit.z-base.getZ()-0.5)).getHorizontalIndex();
	}

	public DecontaminatorEffectMatrix getMatrix()
	{
		if(matrix==null)
			matrix = new DecontaminatorEffectMatrix(Decontaminator.radius);
		return matrix;
	}

	public boolean assignLine(int slot, Bay bay)
	{
		FluidStack fluid = bay.tank.getFluid();
		if(fluid==null||fluid.amount < Decontaminator.dose||getRedstoneAtPos(0))
			return false;
		bay.line = getMatrix().getTarget(world, getPos(), fluid.getFluid(), quadrant(slot), this::isReserved);
		changed |= bay.line!=null;
		return bay.line!=null;
	}

	public boolean isSearching(int slot, Bay bay)
	{
		FluidStack fluid = bay.tank.getFluid();
		return fluid!=null&&fluid.amount >= Decontaminator.dose&&!getRedstoneAtPos(0)
				&&getMatrix().isSearching(fluid.getFluid(), quadrant(slot));
	}

	private boolean isReserved(BlockPos pos)
	{
		for(Bay bay : hangar.bays)
			if(bay.reserves(pos))
				return true;
		return false;
	}

	//--- Flight Control ---//

	@Nullable
	public Vec3d getSpawnPoint(int slot)
	{
		Vec3d localVector = multiblock.getLocalVector(this, "drone_spawn"+(slot+1));
		return localVector==null?null: localVector.add(new Vec3d(getPos()));
	}

	private void launch(int slot, Bay bay)
	{
		Vec3d point = getSpawnPoint(slot);
		changed |= bay.refill(tank);
		if(point!=null&&bay.line!=null&&bay.canDepart(tank.getFluidAmount())&&!getRedstoneAtPos(0))
		{
			EntityDecontaminationDrone drone = new EntityDecontaminationDrone(world, this, slot, point);
			bay.aircraft = drone.getUniqueID();
			if(drone.canLaunch()&&world.spawnEntity(drone))
			{
				bay.lastPosition = drone.getPosition();
				setState(bay, DecontaminatorDroneState.DEPLOY_END);
				return;
			}
		}
		//Cancel failed launch
		bay.aircraft = null;
		bay.line = null;
		setState(bay, DecontaminatorDroneState.DOCKED);
	}

	public void record(EntityDecontaminationDrone drone, Bay bay)
	{
		bay.energy = drone.energy;
		bay.health = drone.durability.serializeNBT().getInt();
		FluidStack fluid = drone.tank.getFluid();
		bay.tank.setFluid(fluid==null?null: fluid.copy());
		bay.lastPosition = drone.getPosition();
		changed = true;
		markDirty();
	}

	public void land(EntityDecontaminationDrone drone, Bay bay)
	{
		record(drone, bay);
		bay.aircraft = null;
		bay.line = null;
		setState(bay, DecontaminatorDroneState.LANDING);
		drone.setDead();
	}

	public void replace(Bay bay)
	{
		bay.aircraft = null;
		bay.line = null;
		bay.tank.setFluid(null);
		bay.energy = bay.health = bay.missingTicks = 0;
		setState(bay, DecontaminatorDroneState.REPLACING);
	}

	private void setState(Bay bay, DecontaminatorDroneState state)
	{
		bay.state = state;
		bay.until = world.getTotalWorldTime()+state.duration();
		changed = true;
		markDirty();
		updateTileForEvent(SyncEvents.TILE_CUSTOM1);
	}

	@Override
	public void disassemble()
	{
		TileEntityDecontaminator master = master();
		if(world instanceof WorldServer server&&master!=null&&master.hangar!=null)
			for(Bay bay : master.hangar.bays)
				if(bay.aircraft!=null)
				{
					Entity drone = server.getEntityFromUuid(bay.aircraft);
					if(drone instanceof EntityDecontaminationDrone)
						drone.setDead();
					bay.aircraft = null;
				}
		super.disassemble();
	}

	//--- Item and Fluid Handling ---//

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		if(slot!=0||!stack.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null))
			return false;
		FluidStack contents = FluidUtil.getFluidContained(stack);
		return contents==null||DecontaminatorHandler.accepts(contents.getFluid());
	}

	@Override
	protected IFluidTank[] getFluidTanks(int pos, EnumFacing side)
	{
		return new IFluidTank[]{tank};
	}

	//--- IIIGuiMultiblockTile ---//

	@Override
	public boolean canOpenGui()
	{
		return true;
	}

	@Override
	public IIGUI getGUI()
	{
		return IIGUI.DECONTAMINATOR;
	}

	@Override
	public void onGuiOpened(@Nullable EntityPlayer player, boolean clientside)
	{
		if(!clientside)
			updateTileForEvent(SyncEvents.TILE_GUI_OPENED);
	}
}
