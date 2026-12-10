package pl.pabilo8.immersiveintelligence.api.rotary;

import blusunrize.immersiveengineering.ImmersiveEngineering;
import blusunrize.immersiveengineering.api.ApiUtils;
import blusunrize.immersiveengineering.api.TargetingInfo;
import blusunrize.immersiveengineering.api.energy.wires.IImmersiveConnectable;
import blusunrize.immersiveengineering.api.energy.wires.IWireCoil;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import blusunrize.immersiveengineering.api.energy.wires.WireType;
import blusunrize.immersiveengineering.common.Config.IEConfig.Machines;
import blusunrize.immersiveengineering.common.IESaveData;
import blusunrize.immersiveengineering.common.util.Utils;
import blusunrize.immersiveengineering.common.util.network.MessageObstructedConnection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.Axis;
import net.minecraft.util.EnumFacing.AxisDirection;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.rotary.belt.MotorBeltType;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.IRotaryEnergy;
import pl.pabilo8.immersiveintelligence.api.rotary.capability.RotaryStorage;
import pl.pabilo8.immersiveintelligence.api.rotary.value.RotaryPower;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.MechanicalDevices;
import pl.pabilo8.immersiveintelligence.common.IIUtils;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityMechanicalConnectable;
import pl.pabilo8.immersiveintelligence.common.block.rotary_device.tileentity.TileEntityTransmissionBox;
import pl.pabilo8.immersiveintelligence.common.util.IIMath;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;

import java.util.*;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.MechanicalDevices.rofConversionRatio;

/**
 * Utility for Immersive Intelligence's Mechanical Power System.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @author GabrielV (gabriel@iiteam.net)
 * @updated 8.12.2026
 * @ii-approved 0.3.1
 * @since 26.12.2019
 */
public class IIRotaryUtils
{
	/**
	 * General {@link WireType} category for all motor belts
	 */
	public static final String BELT_GENERAL_CATEGORY = "MOTOR_BELT";
	/**
	 * Cloth or rubber belts link rotary connectors
	 */
	public static final String BELT_CATEGORY = "MOTOR_BELT";
	/**
	 * Motor tracks are a series of connected metal links that allow higher torque than belts
	 */
	public static final String TRACK_CATEGORY = "TRACK";
	/**
	 * Torque adapters for IE rotation sources
	 */
	public static final Map<Predicate<TileEntity>, Function<Float, Float>> TORQUE_BLOCKS = new LinkedHashMap<>();
	public static final Map<Predicate<TileEntity>, BiConsumer<TileEntityTransmissionBox, TileEntity>> TORQUE_TILES = new LinkedHashMap<>();
	private static final String ADVANCEMENT_DUMB_BELT_TRYING = "main/secret_connect_wire";
	private static final String NBT_LINKPOS = "linkingPos", NBT_TARGETTING_INFO = "targettingInfo", NBT_TRIES = "tries";

	//--- Motor Belts ---//

	/**
	 * @param wire a wire coil
	 * @return whether the wire coil is a motor belt
	 */
	public static boolean isMotorBelt(WireType wire)
	{
		return wire instanceof MotorBeltType;
	}

	public static Collection<MotorBeltType> getAllMotorBelts()
	{
		return WireType.getValues().stream()
				.filter(wire -> wire instanceof MotorBeltType)
				.map(wire -> (MotorBeltType)wire)
				.collect(Collectors.toSet());
	}

	/**
	 * @param start start of the connection
	 * @param end   end of the connection
	 * @param wire  the wire type
	 * @return whether two rotary endpoints can be connected
	 */
	public static boolean canConnect(TileEntity start, TileEntity end, WireType wire)
	{
		return start instanceof IRotaryConnector&&end instanceof IRotaryConnector
				&&canConnectBelt((IRotaryConnector)start, (IRotaryConnector)end, wire);
	}

	public static boolean canConnectBelt(IRotaryConnector start, IRotaryConnector end, WireType wire)
	{
		if(start.getIIWorld()!=end.getIIWorld()||!(wire instanceof MotorBeltType))
			return false;

		Axis axis = start.getConnectionAxis();
		if(axis!=end.getConnectionAxis())
			return false;
		if(axis==Axis.X)
			return start.getIIPos().getZ()==end.getIIPos().getZ();
		return axis==Axis.Z&&start.getIIPos().getX()==end.getIIPos().getX();
	}

	/**
	 * Handles belt connection with a coil.
	 *
	 * @param coil   the belt
	 * @param player the player
	 * @param world  the world
	 * @param pos    the position of the device
	 * @param hand   the hand holding the belt
	 * @param side   the side of the device trying to connect to
	 * @param hitX   the x position of interaction
	 * @param hitY   the y position of interaction
	 * @param hitZ   the z position of interaction
	 * @return {@link EnumActionResult#SUCCESS} if the connection was successful, {@link EnumActionResult#FAIL} if the connection failed, {@link EnumActionResult#PASS} if the connection was not attempted
	 */
	public static EnumActionResult useCoil(IWireCoil coil, EntityPlayer player, World world, BlockPos pos,
										   EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ)
	{
		if(!world.isBlockLoaded(pos))
			return EnumActionResult.PASS;
		TileEntity tileEntity = world.getTileEntity(pos);
		//Check the connector
		if(!(tileEntity instanceof IImmersiveConnectable)||!((IImmersiveConnectable)tileEntity).canConnect())
			return EnumActionResult.PASS;

		ItemStack stack = player.getHeldItem(hand);
		EasyNBT nbt = EasyNBT.wrapNBT(stack);

		TargetingInfo target = new TargetingInfo(side, hitX, hitY, hitZ);
		WireType wire = coil.getWireType(stack);
		BlockPos masterPos = ((IImmersiveConnectable)tileEntity).getConnectionMaster(wire, target);
		if(masterPos==null||!world.isBlockLoaded(masterPos))
			return EnumActionResult.PASS;
		Vec3i offset = pos.subtract(masterPos);
		tileEntity = world.getTileEntity(masterPos);

		//Check the connection point
		if(!(tileEntity instanceof IImmersiveConnectable)||!((IImmersiveConnectable)tileEntity).canConnect())
			return EnumActionResult.PASS;

		//Attempt connection
		if(!((IImmersiveConnectable)tileEntity).canConnectCable(wire, target, offset)||!coil.canConnectCable(stack
				, tileEntity))
		{
			if(world.isRemote)
				return EnumActionResult.FAIL;
			if(tileEntity instanceof TileEntityMechanicalConnectable)
				IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.wrongBelt");
			else if(nbt.hasKey(NBT_LINKPOS))
				if(nbt.hasKey(NBT_TRIES)&&!IIUtils.hasUnlockedIIAdvancement(player, ADVANCEMENT_DUMB_BELT_TRYING))
				{
					int tries = nbt.getInt(NBT_TRIES);
					if(tries < 5)
						nbt.withInt(NBT_TRIES, tries+1);
					else
					{
						IIUtils.unlockIIAdvancement(player, ADVANCEMENT_DUMB_BELT_TRYING);
						nbt.without(NBT_TRIES);
					}
					IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.wrongCable"+tries);
				}
				else if(IIUtils.hasUnlockedIIAdvancement(player, ADVANCEMENT_DUMB_BELT_TRYING))
					IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.itsBoringGetALife");
				else
				{
					IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.wrongCable");
					nbt.without(NBT_TRIES);
				}
			return EnumActionResult.FAIL;
		}

		//Link endpoints on the server
		if(world.isRemote)
			return EnumActionResult.SUCCESS;

		if(!nbt.hasKey(NBT_LINKPOS))
			nbt.withIntArray(NBT_LINKPOS, world.provider.getDimension(), masterPos.getX(), masterPos.getY(),
							masterPos.getZ(), offset.getX(), offset.getY(), offset.getZ())
					.withTag(NBT_TARGETTING_INFO, target::writeToNBT);
		else
		{
			int[] array = nbt.getIntArray(NBT_LINKPOS);
			if((array.length!=4&&array.length!=7)||!nbt.hasKey(NBT_TARGETTING_INFO))
			{
				nbt.without(NBT_LINKPOS, NBT_TARGETTING_INFO);
				IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.invalidPoint");
				return EnumActionResult.FAIL;
			}
			BlockPos linkPos = new BlockPos(array[1], array[2], array[3]);
			Vec3i offsetLink = BlockPos.NULL_VECTOR;
			if(array.length==7)
				offsetLink = new Vec3i(array[4], array[5], array[6]);

			TileEntity tileEntityLinkingPos = array[0]==world.provider.getDimension()&&world.isBlockLoaded(linkPos)?world.getTileEntity(linkPos): null;
			int distanceSq = (int)Math.ceil(linkPos.distanceSq(masterPos));
			int maxLengthSq = IIMath.pow2(coil.getMaxLength(stack));

			if(array[0]!=world.provider.getDimension())
				IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.wrongDimension");
			else if(linkPos.equals(masterPos))
				IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.sameConnection");
			else if(distanceSq > maxLengthSq)
				IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.tooFar");
			else
			{
				TargetingInfo targetLink = TargetingInfo.readFromNBT(nbt.getCompound(NBT_TARGETTING_INFO));
				if(!(tileEntityLinkingPos instanceof IImmersiveConnectable)||
						!((IImmersiveConnectable)tileEntityLinkingPos).canConnectCable(wire, targetLink,
								offsetLink)||
						!linkPos.equals(((IImmersiveConnectable)tileEntityLinkingPos).getConnectionMaster(wire, targetLink))||
						!coil.canConnectCable(stack, tileEntityLinkingPos))
					IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.invalidPoint");
				else
				{
					IImmersiveConnectable nodeHere = (IImmersiveConnectable)tileEntity;
					IImmersiveConnectable nodeLink = (IImmersiveConnectable)tileEntityLinkingPos;
					boolean connectionExists = false;
					Set<Connection> outputs = ImmersiveNetHandler.INSTANCE.getConnections(world,
							Utils.toCC(nodeHere));
					if(outputs!=null)
						for(Connection con : outputs)
							if(con.end.equals(Utils.toCC(nodeLink)))
								connectionExists = true;
					if(connectionExists)
						IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.connectionExists");
					else if(canConnect(tileEntity, tileEntityLinkingPos, wire))
					{
						Set<BlockPos> ignore = new HashSet<>();
						ignore.addAll(nodeHere.getIgnored(nodeLink));
						ignore.addAll(nodeLink.getIgnored(nodeHere));

						//Check the belt path
						Connection tmpConn = new Connection(Utils.toCC(nodeHere), Utils.toCC(nodeLink), wire, (int)Math.sqrt(distanceSq));
						BlockPos.MutableBlockPos failedReason = new BlockPos.MutableBlockPos();
						Vec3d start = nodeHere.getConnectionOffset(tmpConn, target, pos.subtract(masterPos));
						Vec3d end =
								nodeLink.getConnectionOffset(tmpConn, targetLink, offsetLink).addVector(linkPos.getX()-masterPos.getX(),
										linkPos.getY()-masterPos.getY(),
										linkPos.getZ()-masterPos.getZ());
						boolean canSee = ApiUtils.raytraceAlongCatenaryRelative(tmpConn, (p) ->
								{
									if(ignore.contains(p.getLeft()))
										return false;
									IBlockState state = world.getBlockState(p.getLeft());
									if(ApiUtils.preventsConnection(world, p.getLeft(), state, p.getMiddle(),
											p.getRight()))
									{
										failedReason.setPos(p.getLeft());
										return true;
									}
									return false;
								},
								(p) -> {
								}, start, end);

						//Connect the belt
						if(canSee)
						{
							Connection conn = ImmersiveNetHandler.INSTANCE.addAndGetConnection(world,
									Utils.toCC(nodeHere), Utils.toCC(nodeLink), (int)Math.sqrt(distanceSq), wire);

							nodeHere.connectCable(wire, target, nodeLink, offset);
							nodeLink.connectCable(wire, targetLink, nodeHere, offsetLink);
							ImmersiveNetHandler.INSTANCE.addBlockData(world, conn);
							IESaveData.setDirty(world.provider.getDimension());
							IIUtils.unlockIIAdvancement(player, "main/connect_belt");

							//Consume the belt
							if(!player.capabilities.isCreativeMode)
								coil.consumeWire(stack, (int)Math.sqrt(distanceSq));


							((TileEntity)nodeHere).markDirty();
							world.addBlockEvent(masterPos, ((TileEntity)nodeHere).getBlockType(), -1, 0);
							IBlockState state = world.getBlockState(masterPos);
							world.notifyBlockUpdate(masterPos, state, state, 3);
							((TileEntity)nodeLink).markDirty();
							world.addBlockEvent(linkPos, ((TileEntity)nodeLink).getBlockType(), -1, 0);
							state = world.getBlockState(linkPos);
							world.notifyBlockUpdate(linkPos, state, state, 3);
						}
						else
						{
							//Mark the obstruction
							IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.cantSee");
							ImmersiveEngineering.packetHandler.sendToAllAround(new MessageObstructedConnection(tmpConn, failedReason, player.world),
									new NetworkRegistry.TargetPoint(player.world.provider.getDimension(),
											player.posX, player.posY, player.posZ,
											64));
						}
					}
					else
						IIUtils.sendToolbarMessage(player, IIReference.ROTARY_KEY+"belt_system.differentAxis");
				}
			}
			nbt.without(NBT_LINKPOS, NBT_TARGETTING_INFO);
		}

		return EnumActionResult.SUCCESS;
	}

	//--- Machine Efficiency ---//

	public static float getEffectiveEnergy(RotaryStorage rotation, float speedMin, float speedEfficient, float torqueMin, float torqueEfficient)
	{
		return getEffectiveEnergy((IRotaryEnergy)rotation, speedMin, speedEfficient, torqueMin, torqueEfficient);
	}

	public static float getEffectiveEnergy(IRotaryEnergy rotation, float speedMin, float speedEfficient, float torqueMin, float torqueEfficient)
	{
		RotaryPower power = RotaryPower.input(rotation);
		if(power==RotaryPower.STOPPED||power.speed < speedMin||power.torque < torqueMin
				||!Float.isFinite(speedEfficient)||!Float.isFinite(torqueEfficient)||speedEfficient <= 0||torqueEfficient <= 0)
			return 0;
		return Math.min(power.speed/speedEfficient, 1)*Math.min(power.torque/torqueEfficient, 1);
	}

	//--- Gear Ratios ---//

	public static float getGearEfficiency(NonNullList<ItemStack> inventory)
	{
		return getGearEfficiency(inventory, 0, inventory.size());
	}

	/**
	 * Calculates gear efficiency within an inventory range, without copying slots.
	 *
	 * @param from first gear slot, inclusive
	 * @param to   last gear slot, exclusive
	 */
	public static float getGearEfficiency(NonNullList<ItemStack> inventory, int from, int to)
	{
		checkGearRange(inventory, from, to);
		if(from==to)
			return 0;
		float fraction = 1f/(to-from);
		float efficiency = 0;
		for(int slot = from; slot < to; slot++)
			if(inventory.get(slot).getItem() instanceof IMotorGear)
				efficiency += fraction;
		return IIMath.clamp(efficiency+fraction, 0, 1);
	}

	/**
	 * Calculates the torque ratio, including the presence modifier of the gears.
	 */
	public static float getGearTorqueRatio(NonNullList<ItemStack> inventory)
	{
		return getGearTorqueRatio(inventory, 0, inventory.size());
	}

	/**
	 * Calculates the torque ratio within an inventory range.
	 *
	 * @param from first gear slot, inclusive
	 * @param to   last gear slot, exclusive
	 */
	public static float getGearTorqueRatio(NonNullList<ItemStack> inventory, int from, int to)
	{
		checkGearRange(inventory, from, to);
		if(from==to)
			return 0;
		float torque = 0;
		for(int slot = from; slot < to; slot++)
		{
			ItemStack stack = inventory.get(slot);
			if(stack.getItem() instanceof IMotorGear)
			{
				float modifier = ((IMotorGear)stack.getItem()).getGearTorqueModifier(stack);
				if(Float.isFinite(modifier)&&modifier > 0)
					torque += modifier;
			}
		}
		return IIMath.clamp(torque/(to-from), 0, 8);
	}

	private static void checkGearRange(NonNullList<ItemStack> inventory, int from, int to)
	{
		if(from < 0||to < from||to > inventory.size())
			throw new IndexOutOfBoundsException("Invalid gear slot range: "+from+".."+to);
	}

	//--- IE Conversion ---//

	/**
	 * Converts II rotary energy to the rotation value accepted by an IE dynamo.
	 *
	 * @param energy rotary energy in RoF
	 * @return the IE rotation value, or {@code 0} when conversion is disabled
	 */
	public static double IIToIE(float energy)
	{
		double conversion = Machines.dynamo_output*rofConversionRatio;
		return Double.isFinite(conversion)&&conversion > 0&&Float.isFinite(energy)&&energy > 0?energy/conversion: 0;
	}

	public static RotaryPower readIERotation(double rotation, TileEntity device)
	{
		if(!Double.isFinite(rotation)||rotation <= 0||rofConversionRatio <= 0)
			return RotaryPower.STOPPED;
		float torque = getTorqueForIEDevice(device, rotation);
		double power = Machines.dynamo_output*rotation*rofConversionRatio;
		return RotaryPower.of(power/torque, torque);
	}

	/**
	 * Calculates the torque for a rotary device based on its rotation speed.
	 *
	 * @param t        the tile entity of the rotary device
	 * @param rotation the native rotation value of the IE device
	 * @return the torque for the rotary device, based on its rotation speed and the torque modifiers defined in {@link MechanicalDevices#dynamoDefaultTorque}
	 */
	public static float getTorqueForIEDevice(TileEntity t, double rotation)
	{
		if(t!=null)
			for(Entry<Predicate<TileEntity>, Function<Float, Float>> entry : TORQUE_BLOCKS.entrySet())
				if(entry.getKey().test(t))
					return entry.getValue().apply((float)rotation);
		return MechanicalDevices.dynamoDefaultTorque;
	}

	//--- Client Methods ---//

	/**
	 * @param te            rendered tile entity
	 * @param rotaryStorage displayed rotary energy
	 * @param partialTicks  partial ticks
	 * @return an approximate rotation value from 0.0 to 1.0
	 * @implNote it's based on the world time, but it's good enough for most rendering purposes
	 * @implNote rotary connectors use their belt network for animation
	 */
	@SideOnly(Side.CLIENT)
	public static float getDisplayRotation(TileEntity te, RotaryStorage rotaryStorage, float partialTicks)
	{
		double worldTime = te.getWorld().getTotalWorldTime()+partialTicks;
		return (float)((worldTime*rotaryStorage.getRotationSpeed()/360d)%1d);
	}

	/**
	 * @param facing the facing of the rotary connector
	 * @return whether the rotary connector should rotate clockwise ({@link AxisDirection#POSITIVE}) or counter-clockwise ({@link AxisDirection#NEGATIVE})
	 */
	@SideOnly(Side.CLIENT)
	public static boolean shouldRotateClockwise(EnumFacing facing)
	{
		return facing.getAxisDirection()==AxisDirection.POSITIVE;
	}
}
