package pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Decontaminator;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.util.DecontaminatorEffectMatrix.SprayLine;
import pl.pabilo8.immersiveintelligence.common.util.fluid.FilteredMultiFluidTank;

import java.util.UUID;

/**
 * Stores drone ownership, supplies and the reserved spray line for each bay.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public class DroneHangar implements INBTSerializable<NBTTagList>
{
	//--- Bay States ---//

	public enum DecontaminatorDroneState
	{
		DOCKED(0),
		DEPLOY_BEGIN(91),
		DEPLOY_END(48),
		AIRBORNE(0),
		LANDING(75),
		REPLACING(0);

		public final int ticks;

		DecontaminatorDroneState(int ticks)
		{
			this.ticks = ticks;
		}

		int duration()
		{
			return this==REPLACING?Decontaminator.replacementTicks: ticks;
		}
	}

	//--- Drone Service ---//

	public static final class Bay
	{
		public DecontaminatorDroneState state = DecontaminatorDroneState.REPLACING;
		public long until;
		public int health, energy;
		public final FluidTank tank = new FluidTank(Decontaminator.droneTank);
		public UUID aircraft;
		public BlockPos lastPosition;
		public SprayLine line;
		int missingTicks;

		public boolean refill(FilteredMultiFluidTank station)
		{
			int space = tank.getCapacity()-tank.getFluidAmount();
			if(space <= 0)
				return false;
			FluidStack cargo = tank.getFluid();
			for(FluidStack supply : station.fluids)
			{
				if(cargo!=null&&!cargo.isFluidEqual(supply))
					continue;
				//Avoid mixing partial loads
				if(cargo==null&&supply.amount < space&&station.fluids.size() > 1)
					continue;
				FluidStack loaded = station.drain(new FluidStack(supply, space), true);
				return loaded!=null&&tank.fill(loaded, true) > 0;
			}
			return false;
		}

		public boolean isServiced()
		{
			return health==Decontaminator.droneHealth&&energy==Decontaminator.droneEnergy;
		}

		public boolean canDepart(int stationFluid)
		{
			int amount = tank.getFluidAmount();
			return isServiced()&&amount >= Decontaminator.dose&&(amount==tank.getCapacity()||stationFluid==0);
		}

		public boolean reserves(BlockPos target)
		{
			if(line==null)
				return false;
			//Reserve neighbouring columns
			int dx = target.getX()-line.first.getX(), dz = target.getZ()-line.first.getZ();
			for(int i = 0; i < line.length; i++)
			{
				if(Math.abs(dx) <= 1&&Math.abs(dz) <= 1)
					return true;
				dx -= line.direction.getFrontOffsetX();
				dz -= line.direction.getFrontOffsetZ();
			}
			return false;
		}

		public float progress(long time, float partialTicks)
		{
			int ticks = state.duration();
			return ticks==0||until==0?0: MathHelper.clamp(1-(until-time-partialTicks)/ticks, 0, 1);
		}
	}

	public final Bay[] bays = {new Bay(), new Bay(), new Bay(), new Bay()};

	//--- NBT Serialisation ---//

	@Override
	public NBTTagList serializeNBT()
	{
		NBTTagList list = new NBTTagList();
		for(Bay bay : bays)
		{
			NBTTagCompound tag = new NBTTagCompound();
			tag.setString("state", bay.state.name());
			tag.setLong("until", bay.until);
			tag.setInteger("health", bay.health);
			tag.setInteger("energy", bay.energy);
			tag.setTag("tank", bay.tank.writeToNBT(new NBTTagCompound()));
			if(bay.aircraft!=null)
				tag.setUniqueId("aircraft", bay.aircraft);
			if(bay.lastPosition!=null)
				tag.setLong("last", bay.lastPosition.toLong());
			if(bay.line!=null)
			{
				tag.setLong("first", bay.line.first.toLong());
				tag.setInteger("direction", bay.line.direction.getHorizontalIndex());
				tag.setInteger("length", bay.line.length);
				tag.setInteger("height", bay.line.height);
			}
			list.appendTag(tag);
		}
		return list;
	}

	@Override
	public void deserializeNBT(NBTTagList list)
	{
		for(int i = 0; i < Math.min(list.tagCount(), bays.length); i++)
		{
			NBTTagCompound tag = list.getCompoundTagAt(i);
			Bay bay = bays[i];
			bay.state = IIUtils.enumValue(DecontaminatorDroneState.class, tag.getString("state"));
			bay.until = tag.getLong("until");
			bay.health = MathHelper.clamp(tag.getInteger("health"), 0, Decontaminator.droneHealth);
			bay.energy = MathHelper.clamp(tag.getInteger("energy"), 0, Decontaminator.droneEnergy);
			bay.tank.readFromNBT(tag.getCompoundTag("tank"));
			bay.aircraft = tag.hasUniqueId("aircraft")?tag.getUniqueId("aircraft"): null;
			bay.lastPosition = tag.hasKey("last")?BlockPos.fromLong(tag.getLong("last")): null;
			bay.line = tag.hasKey("first")?new SprayLine(BlockPos.fromLong(tag.getLong("first")),
					EnumFacing.getHorizontal(tag.getInteger("direction")), MathHelper.clamp(tag.getInteger("length"), 1, 4),
					MathHelper.clamp(tag.getInteger("height"), 2, 5)): null;
		}
	}
}
