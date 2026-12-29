package pl.pabilo8.immersiveintelligence.common.entity.vehicle;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.DecontaminatorHandler;
import pl.pabilo8.immersiveintelligence.api.DecontaminatorHandler.Treatment;
import pl.pabilo8.immersiveintelligence.client.fx.utils.ParticleRegistry;
import pl.pabilo8.immersiveintelligence.client.util.carversound.ConditionCompoundSound;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Decontaminator;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DecontaminationFlightPath;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar.Bay;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.DroneHangar.DecontaminatorDroneState;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.decontaminator.TileEntityDecontaminator;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.component.EntityIIChemthrowerShot;
import pl.pabilo8.immersiveintelligence.common.util.DecontaminatorEffectMatrix.SprayLine;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.entity.ISyncNBTEntity;
import pl.pabilo8.immersiveintelligence.common.util.entity.SyncedDurability;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.vecmath.Vector2f;

/**
 * Flies treatment missions and returns to its assigned Decontaminator bay.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public class EntityDecontaminationDrone extends Entity implements ISyncNBTEntity<EntityDecontaminationDrone>
{
	private static final double SPEED = 0.24;
	@SyncNBT(events = SyncNBT.SyncEvents.ENTITY_DAMAGED)
	public SyncedDurability durability = new SyncedDurability(Decontaminator.droneHealth, 1);
	@SyncNBT
	public FluidTank tank = new FluidTank(Decontaminator.droneTank);
	@SyncNBT
	public int energy, slot, blockIndex, sprayTicks, sprayDose;
	@SyncNBT
	public long home;
	@SyncNBT
	public boolean returning;
	private final DecontaminationFlightPath navigation = new DecontaminationFlightPath();
	private int orphanTicks, blockedTicks, clientSteps;
	private Vec3d clientGoal;
	private float clientYaw;

	@SideOnly(Side.CLIENT)
	private ConditionCompoundSound<EntityDecontaminationDrone> engine;

	public EntityDecontaminationDrone(World world)
	{
		super(world);
		setSize(1.4f, 0.8f);
		setNoGravity(true);
	}

	public EntityDecontaminationDrone(World world, TileEntityDecontaminator station, int slot, Vec3d point)
	{
		this(world);
		this.home = station.getPos().toLong();
		this.slot = slot;
		Bay bay = station.hangar.bays[slot];
		this.energy = bay.energy;
		if(bay.tank.getFluid()!=null)
			tank.fill(bay.tank.getFluid(), true);
		durability.deserializeNBT(new NBTTagInt(bay.health));
		setLocationAndAngles(point.x, point.y, point.z, dockYaw(point), 0);
	}

	//--- Entity Data ---//

	@Override
	protected void entityInit()
	{
	}

	@Override
	public void readEntityFromNBT(@Nonnull NBTTagCompound tag)
	{
		ISyncNBTEntity.super.readEntityFromNBT(tag);
	}

	@Override
	public void writeEntityToNBT(@Nonnull NBTTagCompound tag)
	{
		ISyncNBTEntity.super.writeEntityToNBT(tag);
	}

	//--- Flight Control ---//

	public boolean canLaunch()
	{
		Vec3d point = getPositionVector();
		return DecontaminationFlightPath.clear(this, point, point, 0)
				&&world.getEntitiesWithinAABB(EntityDecontaminationDrone.class, getEntityBoundingBox().grow(0.25)).isEmpty();
	}

	@Nullable
	private TileEntityDecontaminator station(BlockPos pos)
	{
		TileEntity tile = world.getTileEntity(pos);
		if(!(tile instanceof TileEntityDecontaminator station)||!station.formed||station.isInvalid()||station.isDummy()
				||slot < 0||slot >= station.hangar.bays.length)
			return null;
		return getUniqueID().equals(station.hangar.bays[slot].aircraft)?station: null;
	}

	@Override
	public void onUpdate()
	{
		super.onUpdate();
		if(world.isRemote)
		{
			interpolateFlight();
			updateEffects();
			return;
		}

		//Verify the loaded station
		BlockPos homePos = BlockPos.fromLong(home);
		boolean loaded = world.isBlockLoaded(homePos);
		TileEntityDecontaminator station = loaded?station(homePos): null;
		if(station==null)
		{
			orphanTicks = loaded?orphanTicks+1: 0;
			if(orphanTicks >= 100)
				setDead();
			setMotion(Vec3d.ZERO);
			return;
		}
		orphanTicks = 0;
		Vec3d dock = station.getSpawnPoint(slot);
		if(dock==null)
		{
			setMotion(Vec3d.ZERO);
			return;
		}

		//Reserve return energy
		if(energy < Decontaminator.flightCost)
		{
			destroy(station);
			return;
		}
		energy -= Decontaminator.flightCost;
		Bay bay = station.hangar.bays[slot];
		int returnTicks = (int)Math.ceil(getPositionVector().distanceTo(dock)/SPEED*1.5)+50;
		if(energy <= (long)returnTicks*Decontaminator.flightCost||tank.getFluidAmount()==0
				||sprayTicks==0&&tank.getFluidAmount() < Decontaminator.dose)
			returning = true;
		if(!returning)
			work(station, bay);
		if(returning&&returnToBay(station, bay, dock))
			return;

		//Report position and supplies
		if(ticksExisted%10==0||bay.lastPosition==null||bay.lastPosition.getX()>>4!=MathHelper.floor(posX)>>4
				||bay.lastPosition.getZ()>>4!=MathHelper.floor(posZ)>>4)
			station.record(this, bay);
	}

	private boolean returnToBay(TileEntityDecontaminator station, Bay bay, Vec3d dock)
	{
		bay.line = null;
		if(!flyTo(dock)||Math.abs(turnTowards(dockYaw(dock))) > 1||bay.state!=DecontaminatorDroneState.AIRBORNE)
			return false;
		station.land(this, bay);
		return true;
	}

	private float dockYaw(Vec3d point)
	{
		Vec3d inward = new Vec3d(BlockPos.fromLong(home)).addVector(0.5, 0, 0.5).subtract(point);
		return Math.round(Math.toDegrees(Math.atan2(-inward.x, inward.z))/90)*90;
	}

	private float turnTowards(float yaw)
	{
		float turn = MathHelper.wrapDegrees(yaw-rotationYaw);
		rotationYaw += MathHelper.clamp(turn, -8, 8);
		return turn;
	}

	private void setMotion(Vec3d step)
	{
		motionX = step.x;
		motionY = step.y;
		motionZ = step.z;
	}

	@Nullable
	@Override
	public AxisAlignedBB getCollisionBoundingBox()
	{
		return getEntityBoundingBox();
	}

	//--- Client Interpolation ---//

	@Override
	@SideOnly(Side.CLIENT)
	public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport)
	{
		if(teleport)
		{
			super.setPositionAndRotationDirect(x, y, z, yaw, pitch, steps, true);
			clientSteps = 0;
			return;
		}
		clientGoal = new Vec3d(x, y, z);
		clientYaw = yaw;
		clientSteps = Math.max(1, steps);
	}

	@SideOnly(Side.CLIENT)
	private void interpolateFlight()
	{
		if(clientSteps <= 0)
		{
			setMotion(Vec3d.ZERO);
			return;
		}
		Vec3d step = clientGoal.subtract(getPositionVector()).scale(1d/clientSteps);
		setMotion(step);
		setPosition(posX+motionX, posY+motionY, posZ+motionZ);
		rotationYaw += MathHelper.wrapDegrees(clientYaw-rotationYaw)/clientSteps;
		clientSteps--;
	}

	//--- Spray Passes ---//

	private void work(TileEntityDecontaminator station, Bay bay)
	{
		//Request another line
		SprayLine line = bay.line;
		if(line==null||blockIndex >= line.length)
		{
			bay.line = null;
			blockIndex = sprayTicks = 0;
			if(!station.assignLine(slot, bay))
			{
				returning = !station.isSearching(slot, bay);
				if(!returning)
					moveTowards(getPositionVector(), SPEED);
				return;
			}
			line = bay.line;
		}

		BlockPos target = line.first.offset(line.direction, blockIndex);
		FluidStack fluid = tank.getFluid();
		if(fluid==null||!world.isBlockLoaded(target))
		{
			returning = true;
			return;
		}

		//Approach the spray line
		int duration = Decontaminator.sprayTicks;
		Vec3d direction = new Vec3d(line.direction.getDirectionVec());
		Vec3d middle = new Vec3d(target).addVector(0.5, 1+line.height, 0.5);
		Vec3d sample = middle.add(direction.scale(sprayTicks/(double)duration-0.5));
		Vec3d before = getPositionVector();
		if(before.squareDistanceTo(sample) > 0.008)
		{
			flyTo(sample);
			blockedTicks = before.squareDistanceTo(getPositionVector()) < 0.0001?blockedTicks+1: 0;
			if(blockedTicks >= 100)
				finishTarget();
			return;
		}

		//Recheck target and clearance
		Treatment treatment = DecontaminatorHandler.getTreatment(world, target, fluid.getFluid());
		if(treatment==null||(sprayTicks%8==0||sprayTicks+1==duration)
				&&!station.getMatrix().canSpray(world, target, line.height))
		{
			setMotion(Vec3d.ZERO);
			finishTarget();
			return;
		}

		double step = 1d/duration;
		if(!moveTowards(sample.add(direction.scale(step)), Math.max(0.035, step)))
			return;

		//Distribute the exact dose
		if(sprayTicks==0)
			sprayDose = treatment.getDose(tank.getFluidAmount());
		int nextTick = sprayTicks+1;
		int amount = (int)((long)nextTick*sprayDose/duration-(long)sprayTicks*sprayDose/duration);
		if(sprayDose <= 0||tank.getFluidAmount() < amount)
		{
			finishTarget();
			return;
		}
		if(amount > 0)
			tank.drain(amount, true);

		//Show the spray
		if(sprayTicks%2==0)
		{
			EntityIIChemthrowerShot shot = new EntityIIChemthrowerShot(world, posX, posY-0.05, posZ,
					0, -0.3, 0, new FluidStack(fluid, 1)).withShooters(this).withTickLimit(20);
			shot.visualOnly = true;
			world.spawnEntity(shot);
		}

		//Apply the completed dose
		sprayTicks = nextTick;
		if(sprayTicks==duration)
		{
			treatment.apply((WorldServer)world, target, world.getBlockState(target), sprayDose);
			finishTarget();
		}
	}

	private void finishTarget()
	{
		blockIndex++;
		sprayTicks = sprayDose = blockedTicks = 0;
	}

	//--- Navigation ---//

	private boolean flyTo(Vec3d goal)
	{
		Vec3d waypoint = navigation.waypoint(this, goal);
		return moveTowards(waypoint, SPEED)&&waypoint.equals(goal);
	}

	private boolean moveTowards(Vec3d goal, double speed)
	{
		Vec3d step = navigation.nextStep(this, goal, speed);
		setMotion(step);
		move(MoverType.SELF, motionX, motionY, motionZ);
		if(motionX*motionX+motionZ*motionZ > 0.00001)
			turnTowards((float)Math.toDegrees(Math.atan2(-motionX, motionZ)));
		return getPositionVector().squareDistanceTo(goal) < 0.0001;
	}

	//--- Collision and Damage ---//

	@Override
	public boolean canBeCollidedWith()
	{
		return !isDead;
	}

	@Override
	public boolean attackEntityFrom(@Nonnull DamageSource source, float amount)
	{
		if(world.isRemote||isDead||isEntityInvulnerable(source))
			return false;
		double previousHealth = durability.getDamageFactor();
		durability.attackFrom(source, amount);
		if(previousHealth==durability.getDamageFactor())
			return false;
		BlockPos homePos = BlockPos.fromLong(home);
		TileEntityDecontaminator station = world.isBlockLoaded(homePos)?station(homePos): null;
		if(durability.isDead())
			destroy(station);
		else
		{
			if(station!=null)
				station.record(this, station.hangar.bays[slot]);
			updateEntityForEvent(SyncNBT.SyncEvents.ENTITY_DAMAGED);
			world.setEntityState(this, (byte)2);
		}
		return true;
	}

	private void destroy(@Nullable TileEntityDecontaminator station)
	{
		if(station!=null)
			station.replace(station.hangar.bays[slot]);
		world.setEntityState(this, (byte)3);
		setDead();
	}

	//--- Client Effects ---//

	@SideOnly(Side.CLIENT)
	private void updateEffects()
	{
		engine = ConditionCompoundSound.updateLoopSound(engine, IISounds.electricAircraftLoop,
				getPositionVector(), this, drone -> !drone.isDead);
		if(engine!=null)
			engine.setPosition(getPositionVector());
		if(durability.canRepair()&&ticksExisted%5==0)
			damageParticles();
	}

	@SideOnly(Side.CLIENT)
	private void damageParticles()
	{
		Vec3d point = getPositionVector().addVector(0, 0.4, 0);
		ParticleRegistry.spawnParticle("decontaminator/smoke", point, new Vec3d(0, 0.04, 0), new Vector2f());
		if(durability.getDamageFactor() < 0.6)
			ParticleRegistry.spawnParticle("decontaminator/fire", point, new Vec3d(0, 0.03, 0), new Vector2f());
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void handleStatusUpdate(byte id)
	{
		if(id==2)
			damageParticles();
		else if(id==3)
		{
			Vec3d point = getPositionVector();
			ParticleRegistry.spawnParticle("explosion/small_main", point, Vec3d.ZERO, new Vector2f());
			for(int i = 0; i < 10; i++)
				ParticleRegistry.spawnParticle("decontaminator/debris", point,
						new Vec3d(rand.nextGaussian()*0.16, rand.nextDouble()*0.2, rand.nextGaussian()*0.16), new Vector2f(rotationYaw, 0));
		}
		else
			super.handleStatusUpdate(id);
	}
}
