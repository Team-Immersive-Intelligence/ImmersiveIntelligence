package pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.common.capabilities.Capability;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.CapabilityRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryManager;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.util.RotaryConnections;
import pl.pabilo8.immersiveintelligence.common.util.block.IIBlockInterfaces.ICustomBlockBounds;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.raytracer.AxisAlignedFacingBB;
import pl.pabilo8.immersiveintelligence.common.util.tile.TileEntityIIDirectional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Transfers rotary power along one axis in the direction set by the connected machines.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 21.12.2026
 */
public abstract class TileEntityAxleBase extends TileEntityIIDirectional implements ITickable, ICustomBlockBounds
{
	private static final FacingSettings FACING_SETTINGS = new FacingSettings(FacingLimitation.SIDE_CLICKED).withMirroringOnPlacement(true).withRotation(true);
	private static final AxisAlignedFacingBB BOUNDS = new AxisAlignedFacingBB(.3125, .3125, 0, .6875, .6875, 1);
	private double rotation, rotationStep;
	private long directionRevision = Long.MIN_VALUE;
	private EnumFacing inputSide;

	//--- Rotary Power ---//

	@SyncNBT(time = 0, events = SyncEvents.TILE_ENERGY_CHANGED)
	public RotaryManager rotary = new RotaryManager(this, new RotaryStorage()
	{
		@Override
		public RotationSide getSide(@Nullable EnumFacing side)
		{
			if(side==null||side.getAxis()!=facing.getAxis())
				return RotationSide.NONE;
			return side==getInputSide()?RotationSide.INPUT: RotationSide.OUTPUT;
		}

		@Override
		public RotaryPower transmitRotaryPower(RotaryPower input)
		{
			return input.attenuate(1-getTorqueLoss());
		}

		@Override
		public void receiveRotaryPower(@Nullable RotaryPower input, RotaryPower output)
		{
			rotary.setPower(output);
		}
	}, () -> updateTileForEvent(SyncEvents.TILE_ENERGY_CHANGED));

	protected abstract float getTorqueLoss();

	//--- Flow Direction ---//

	private EnumFacing getInputSide()
	{
		if(!hasWorld())
			return facing;
		long revision = RotaryConnections.getRevision(world);
		if(directionRevision!=revision)
		{
			//Check both ends
			List<TileEntityAxleBase> axles = new ArrayList<>();
			axles.add(this);
			EnumFacing first = findInputDirection(facing, axles);
			EnumFacing second = findInputDirection(facing.getOpposite(), axles);
			EnumFacing input = first==null?second: first;
			if(second!=null&&second!=input)
				input = null;

			//Cache the direction
			for(TileEntityAxleBase axle : axles)
			{
				axle.directionRevision = revision;
				axle.inputSide = input==null?axle.facing: input;
			}
		}
		return inputSide;
	}

	@Nullable
	private EnumFacing findInputDirection(EnumFacing direction, List<TileEntityAxleBase> axles)
	{
		//Follow aligned axles
		TileEntity tile = RotaryConnections.getLoadedTile(world, pos.offset(direction));
		while(tile instanceof TileEntityAxleBase)
		{
			TileEntityAxleBase axle = (TileEntityAxleBase)tile;
			if(axle.facing.getAxis()!=direction.getAxis())
				return null;
			axles.add(axle);
			tile = RotaryConnections.getLoadedTile(world, axle.pos.offset(direction));
		}

		//Check machine port
		EnumFacing side = direction.getOpposite();
		IRotaryEnergy port = RotaryConnections.getRotaryCapability(tile, side);
		if(port==null)
			return null;
		return switch(port.getSide(side))
		{
			case OUTPUT -> direction;
			case INPUT -> side;
			default -> null;
		};
	}

	//--- Handling ---//

	@Override
	public void update()
	{
		if(!hasWorld())
			return;

		if(world.isRemote)
			updateRotation();
		else
		{
			//Transfer power
			RotaryPower input = rotary.readInputs();
			rotary.publishOutput(input, rotary.getStorage().transmitRotaryPower(input));
		}
	}

	@Override
	public void receiveMessageFromClient(@Nonnull NBTTagCompound message)
	{
		//Ignore client edits
	}

	//--- Capabilities ---//

	@Override
	public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing side)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			return side==null||side.getAxis()==facing.getAxis();
		return super.hasCapability(capability, side);
	}

	@Override
	public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing side)
	{
		if(capability==CapabilityRotaryEnergy.ROTARY_ENERGY)
			if(hasCapability(capability, side))
				return CapabilityRotaryEnergy.ROTARY_ENERGY.cast(rotary.getStorage());
		return super.getCapability(capability, side);
	}

	//--- Animation ---//

	private void updateRotation()
	{
		//Start at the lowest coordinate on the axle axis.
		EnumFacing positive = facing.getAxisDirection()==EnumFacing.AxisDirection.POSITIVE?facing: facing.getOpposite();
		if(getAlignedAxle(positive.getOpposite())!=null)
			return;

		//Advance rotation
		rotation = (rotation+rotationStep)%1;
		rotationStep = rotary.getStorage().getRotationSpeed()/360d;

		//Share the angle and interpolation step along the shaft.
		for(TileEntityAxleBase axle = getAlignedAxle(positive); axle!=null; axle = axle.getAlignedAxle(positive))
		{
			axle.rotation = rotation;
			axle.rotationStep = rotationStep;
		}
	}

	@Nullable
	private TileEntityAxleBase getAlignedAxle(EnumFacing side)
	{
		TileEntity tile = RotaryConnections.getLoadedTile(world, pos.offset(side));
		return tile instanceof TileEntityAxleBase axle&&axle.facing.getAxis()==side.getAxis()?axle: null;
	}

	public float getDisplayedRotationProgress(float partialTicks)
	{
		return (float)((rotation+rotationStep*partialTicks)%1);
	}

	//--- Placement ---//

	@Nonnull
	@Override
	public FacingSettings getFacingSettings()
	{
		return FACING_SETTINGS;
	}

	@Override
	public void afterRotation(@Nonnull EnumFacing oldDir, @Nonnull EnumFacing newDir)
	{
		//Refresh connections
		RotaryConnections.invalidate(world);
	}

	@Nonnull
	@Override
	public AxisAlignedBB getBoundingBox()
	{
		return BOUNDS.getFacing(facing, false);
	}
}
