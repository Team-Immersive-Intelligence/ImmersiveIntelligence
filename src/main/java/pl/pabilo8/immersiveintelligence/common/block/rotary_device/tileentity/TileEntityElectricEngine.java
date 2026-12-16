package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IGuiTile;
import blusunrize.immersiveengineering.common.util.inventory.IIEInventory;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryManager;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.ElectricEngine;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.MechanicalDevices;
import pl.pabilo8.immersiveintelligence.common.IIGUI;
import pl.pabilo8.immersiveintelligence.common.util.IIEnergyStorage;
import pl.pabilo8.immersiveintelligence.common.util.IIMath;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Converts electrical power from the top into a rotary output on its facing.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 10.12.2026
 */
public class TileEntityElectricEngine extends TileEntityIIDirectional implements ITickable, IGuiTile, IIEInventory
{
	private static final FacingSettings FACING_SETTINGS = new FacingSettings(FacingLimitation.HORIZONTAL).withRotation(true);
	private static final double BASE_SPEED_PER_TORQUE = 8;
	private final NonNullList<ItemStack> inventory = NonNullList.create();
	private long lastReceiveTick = Long.MIN_VALUE;
	private int receivedThisTick;

	@SyncNBT(time = 0, events = SyncEvents.TILE_GUI_OPENED)
	public IIEnergyStorage energy = new IIEnergyStorage(ElectricEngine.maxInputPower*2);
	@SyncNBT(time = 0, events = SyncEvents.TILE_GUI_OPENED)
	public int inputPower = ElectricEngine.maxInputPower;
	@SyncNBT(time = 0, events = SyncEvents.TILE_GUI_OPENED)
	public float torqueSpeedRatio = 1;

	@SyncNBT(time = 0, events = {SyncEvents.TILE_GUI_OPENED, SyncEvents.TILE_ENERGY_CHANGED})
	public RotaryManager rotary = new RotaryManager(this, new RotaryStorage()
	{
		@Override
		public RotationSide getSide(@Nullable EnumFacing side)
		{
			return side==null||side==getFacing()?RotationSide.OUTPUT: RotationSide.NONE;
		}

		@Override
		public void receiveRotaryPower(@Nullable RotaryPower input, RotaryPower output)
		{
			output.applyTo(this);
			rotary.syncIfChanged();
		}
	}, () -> updateTileForEvent(SyncEvents.TILE_ENERGY_CHANGED));

	//--- Handling ---//

	@Override
	public void update()
	{
		if(!hasWorld()||world.isRemote)
			return;

		//Convert only the energy taken from the buffer
		float conversion = MechanicalDevices.rofConversionRatio;
		RotaryPower output = RotaryPower.STOPPED;
		if(Float.isFinite(conversion)&&conversion > 0)
		{
			int consumed = energy.extractEnergy(IIMath.clamp(inputPower, 0, ElectricEngine.maxInputPower), false);
			if(consumed > 0)
			{
				float ratio = IIMath.clamp(Float.isFinite(torqueSpeedRatio)?torqueSpeedRatio: 1,
						ElectricEngine.minRatio, Math.max(ElectricEngine.minRatio, ElectricEngine.maxRatio));
				double speed = Math.sqrt((double)consumed*conversion*BASE_SPEED_PER_TORQUE);
				output = RotaryPower.of(speed*ElectricEngine.efficiencyModifier, speed/BASE_SPEED_PER_TORQUE*ElectricEngine.efficiencyModifier).gear(ratio, 1);
			}
		}
		rotary.publishOutput(RotaryPower.STOPPED, output);
	}

	//--- Capabilities ---//

	private final IEnergyStorage topInput = new IEnergyStorage()
	{
		@Override
		public int receiveEnergy(int amount, boolean simulate)
		{
			if(!hasWorld()||world.isRemote||amount <= 0)
				return 0;

			//Share the input limit between all sources this tick
			long tick = world.getTotalWorldTime();
			int received = lastReceiveTick==tick?receivedThisTick: 0;
			int remaining = Math.max(0, IIMath.clamp(inputPower, 0, ElectricEngine.maxInputPower)-received);
			int accepted = energy.receiveEnergy(Math.min(amount, remaining), simulate);
			if(!simulate&&accepted > 0)
			{
				lastReceiveTick = tick;
				receivedThisTick = received+accepted;
				markDirty();
			}
			return accepted;
		}

		@Override
		public int extractEnergy(int amount, boolean simulate)
		{
			return 0;
		}

		@Override
		public int getEnergyStored()
		{
			return energy.getEnergyStored();
		}

		@Override
		public int getMaxEnergyStored()
		{
			return energy.getMaxEnergyStored();
		}

		@Override
		public boolean canExtract()
		{
			return false;
		}

		@Override
		public boolean canReceive()
		{
			return inputPower > 0&&ElectricEngine.maxInputPower > 0;
		}
	};

	@Override
	public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing side)
	{
		if(capability==CapabilityEnergy.ENERGY&&side==EnumFacing.UP)
			return true;
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY&&side==getFacing())
			return true;
		return super.hasCapability(capability, side);
	}

	@Nullable
	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing side)
	{
		if(capability==CapabilityEnergy.ENERGY)
			return side==EnumFacing.UP?CapabilityEnergy.ENERGY.cast(topInput): null;
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			return side==null||side==getFacing()?CapabilityRotaryEnergy.ROTARY_ENERGY.cast(rotary.getStorage()): null;
		return super.getCapability(capability, side);
	}

	//--- IDirectionalTile ---//

	@Nonnull
	@Override
	protected FacingSettings getFacingSettings()
	{
		return FACING_SETTINGS;
	}

	@Override
	public void afterRotation(EnumFacing oldDir, EnumFacing newDir)
	{
		if(hasWorld()&&!world.isRemote)
		{
			RotaryConnections.invalidate(world);
			markDirty();
		}
	}

	//--- IGuiTile ---//

	@Override
	public boolean canOpenGui()
	{
		return true;
	}

	@Override
	public int getGuiID()
	{
		return IIGUI.ELECTRIC_ENGINE.ordinal();
	}

	@Override
	public TileEntityElectricEngine getGuiMaster()
	{
		return this;
	}

	@Override
	public void onGuiOpened(@Nonnull EntityPlayer player, boolean clientside)
	{
		if(!clientside)
			updateTileForEvent(SyncEvents.TILE_GUI_OPENED);
	}

	//--- IIEInventory ---//

	@Override
	public NonNullList<ItemStack> getInventory()
	{
		return inventory;
	}

	@Override
	public boolean isStackValid(int slot, ItemStack stack)
	{
		return false;
	}

	@Override
	public int getSlotLimit(int slot)
	{
		return 0;
	}

	@Override
	public void doGraphicalUpdates(int slot)
	{
	}
}
