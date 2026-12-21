package pl.pabilo8.immersiveintelligence.common.entity.ammo.types;

import blusunrize.immersiveengineering.client.ClientUtils;
import lombok.Getter;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.Tuple;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry.ISpecialAmmoDamageHandler;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.CoreType;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.FuseType;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.HitEffect;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.PenetrationHardness;
import pl.pabilo8.immersiveintelligence.api.ammo.parts.AmmoComponent;
import pl.pabilo8.immersiveintelligence.api.ammo.parts.AmmoCore;
import pl.pabilo8.immersiveintelligence.api.ammo.parts.IAmmoType;
import pl.pabilo8.immersiveintelligence.api.ammo.penetration.IPenetrationHandler;
import pl.pabilo8.immersiveintelligence.api.ammo.utils.IIAmmoUtils;
import pl.pabilo8.immersiveintelligence.api.ammo.utils.PenetrationCache;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Graphics;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.EntityAmmoBase;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageParticleEffect;
import pl.pabilo8.immersiveintelligence.common.util.IIDamageSources;
import pl.pabilo8.immersiveintelligence.common.util.IIMath;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.SyncNBT.SyncEvents;
import pl.pabilo8.immersiveintelligence.common.util.raytracer.FactoryTracer;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import javax.annotation.ParametersAreNullableByDefault;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Applies projectile physics, collision effects, and flight state persistence.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 23.11.2026
 * @ii-approved 0.3.1
 * @since 02.02.2024
 */
public class EntityAmmoProjectile extends EntityAmmoBase<EntityAmmoProjectile>
{
	//--- Constants ---//
	/**
	 * Modifier for enemy armor effectiveness, used for calculating damage
	 */
	public static final float ARMOR_FACTOR = 0.3f;
	/**
	 * Modifier for enemy armor toughness, used for calculating penetration
	 */
	public static final float TOUGHNESS_FACTOR = 0.45f;
	/**
	 * Tick limit for the projectile, used for decay
	 */
	public static int MAX_TICKS = 600;
	/**
	 * The drag coefficient of the projectile, used for calculating the motion vector
	 */
	public static float DRAG;
	/**
	 * The gravity coefficient of the projectile, used for calculating the motion vector
	 */
	public static float GRAVITY;
	/**
	 * The slowmo multiplier for projectile motion
	 */
	public static float SLOWMO;

	static
	{
		setSlowmo(1);
	}

	//--- Properties ---//

	/**
	 * The base motion of the bullet, used for calculating the motion vector
	 */
	@SyncNBT(events = SyncEvents.ENTITY_COLLISION)
	public Vec3d baseMotion = Vec3d.ZERO;
	/**
	 * Gravity motion of the bullet, used for calculating the motion vector
	 */
	@SyncNBT(events = SyncEvents.ENTITY_COLLISION)
	public double gravityMotionY = 0;
	/**
	 * The velocity of the bullet, in blocks per tick
	 */
	@Getter
	@SyncNBT(events = SyncEvents.ENTITY_COLLISION)
	public float velocity;
	/**
	 * The penetration ability of the projectile, in blocks<br>
	 * The penetration hardness of a projectile, uses block hardness values
	 */
	@SyncNBT(events = SyncEvents.ENTITY_COLLISION)
	public float penetrationDepth;

	//--- Penetration System Properties ---//
	@SyncNBT(events = SyncEvents.ENTITY_COLLISION)
	public PenetrationHardness penetrationHardness;
	/**
	 * The mass of the bullet, used for calculating the motion vector
	 */
	protected double mass;
	/**
	 * Blocks and Entities to ignore during hit detection
	 */
	protected Set<Entity> ignoredEntities = new HashSet<>();
	protected Set<BlockPos> ignoredPositions = new HashSet<>();
	/**
	 * Raytracer used for the projectile
	 */
	@Nonnull
	protected FactoryTracer flightTracer = FactoryTracer.create(null);

	/**
	 * Once true, the bullet will detonate at the end of the tick
	 */
	protected boolean markedForDetonation = false;
	/**
	 * Used to produce sound and particle effects only once during penetration line check.
	 */
	private boolean hasImpactedBefore;
	private float velocityModifier;

	public EntityAmmoProjectile(World world)
	{
		super(world);
	}

	/**
	 * Sets the slowmo coefficient for all projectiles
	 *
	 * @param newSlowmo The new slowmo coefficient
	 */
	public static void setSlowmo(float newSlowmo)
	{
		//Apply new values
		SLOWMO = newSlowmo;
		GRAVITY = 0.1f*SLOWMO;
		DRAG = 0.01f*SLOWMO;
	}

	//--- Getters ---//

	@Override
	protected boolean shouldDecay()
	{
		return ticksExisted > MAX_TICKS||posY < 0;
	}

	@Override
	@Nonnull
	protected Vec3d getDirection()
	{
		return baseMotion;
	}

	public float getDamage()
	{
		return ammoType.getDamage()*coreType.getDamageMod()*core.getDamageModifier()*velocityModifier;
	}

	//--- Update ---//

	@Override
	public void onUpdate()
	{
		super.onUpdate();

		if(isDead||(world.isRemote&&!clientLoaded))
			return;

		//Yep, that's it, that's the entire motion code
		updatePhysics();
		updateVisibleMotion();

		//handle timed fuse
		if(fuseType==FuseType.TIMED)
			if(fuseParameter-- <= 0)
				detonate();

		//do movement specific to the projectile type
		doProjectileMotion();

		//set rotations based on motion
		doRotations();

		//spawn trail
		if(world.isRemote&&!isDead)
			spawnTrailParticles();
		//detonate if marked
		if(markedForDetonation)
			finallyDetonate();
	}

	/**
	 * Sets the rotation of the projectile based on its motion vector
	 */
	protected void doRotations()
	{
		float[] rotation = IIMath.getRotationFromVector(motionX, motionY, motionZ);
		this.rotationYaw = rotation[0];
		this.rotationPitch = -rotation[1];
	}

	/**
	 * Updates the motion of the projectile
	 */
	protected void doProjectileMotion()
	{
		hasImpactedBefore = false;
		//if velocity is fully lost, perform a raytracer based motion or a simple gravity motion with collision check
		if(velocity > 0)
		{
			//Volumetric raytrace through the projectile's flight path
			RayTraceResult traceResult = traceFlight(hit -> {
				if(hit!=null)
				{
					//Proximity fuses don't use penetration logic
					if(shouldDetonateAfterContact())
					{
						detonate();
						return true;
					}

					//But other fuses do
					switch(hit.typeOfHit)
					{
						case BLOCK:
							return handleBlockDamage(hit);
						case ENTITY:
							return handleEntityDamage(hit);
					}
				}
				return false;
			});

			//When a bullet hits something, iteration stops and the motionInterrupt becomes its final motion vector
			if(traceResult!=null)
			{
				Vec3d motionInterrupt = traceResult.hitVec.subtract(posX, posY, posZ);
				motionX = motionInterrupt.x;
				motionY = motionInterrupt.y;
				motionZ = motionInterrupt.z;
			}
		}

		//Finalize the motion
		posX += motionX;
		posY += motionY;
		posZ += motionZ;
	}

	/**
	 * Traces normal collisions and custom vehicle hits in travel order.
	 */
	@Nullable
	protected final RayTraceResult traceFlight(Predicate<RayTraceResult> onHit)
	{
		Vec3d start = getPositionVector();
		Vec3d end = getNextPositionVector();
		if(PenetrationRegistry.hasSpecialAmmoDamageHandlers())
		{
			List<RayTraceResult> customHits = PenetrationRegistry.traceSpecialAmmoHits(this, start, end, ignoredEntities,
					entity -> flightTracer.traceEntity(entity, start, end));
			return flightTracer.stepTrace(world, start, end, customHits,
					entity -> PenetrationRegistry.getSpecialAmmoDamageHandler(entity)==null, onHit);
		}
		return flightTracer.stepTrace(world, start, end, onHit);
	}

	/**
	 * @return Whether the projectile should detonate after hitting a target
	 */
	protected boolean shouldDetonateAfterContact()
	{
		return fuseType==FuseType.PROXIMITY||penetrationDepth <= 0;
	}

	/**
	 * Updates the velocity and gravity motion of the projectile
	 */
	protected void updatePhysics()
	{
		velocity -= DRAG*velocity;
		if(velocity < 0.00001)
			velocity = 0;
		gravityMotionY -= GRAVITY*this.mass*SLOWMO;
		gravityMotionY *= 1d-DRAG;
	}

	@Override
	public void detonate()
	{
		markedForDetonation = true;
	}

	protected void finallyDetonate()
	{
		if(!world.isRemote)
		{
			//Get the values
			Vec3d dir = getDirection();
			Vec3d pos = new Vec3d(posX, posY, posZ);
			float multiplier = getComponentMultiplier();

			//Get the NBT of the bullet
			NBTTagCompound tag = new NBTTagCompound();
			writeEntityToNBT(tag);

			//Call the effect method on all components
			for(Tuple<AmmoComponent, NBTTagCompound> component : components)
				component.getFirst().onEffect(world, pos, dir,
						coreType.getEffectShape(), component.getSecond(), ammoType.getComponentSize(), multiplier, owner);
			markedForDetonation = false;
			setDead();
		}
	}

	protected final void updateVisibleMotion()
	{
		this.motionX = baseMotion.x*velocity;
		this.motionY = baseMotion.y*velocity+gravityMotionY;
		this.motionZ = baseMotion.z*velocity;
//		markVelocityChanged();
	}

	@SideOnly(Side.CLIENT)
	protected void spawnTrailParticles()
	{
		if(!Graphics.renderCloseBullets&&ClientUtils.mc().player.getDistance(this) < 1)
			return;
		for(Tuple<AmmoComponent, NBTTagCompound> component : components)
			component.getFirst().spawnParticleTrail(this, component.getSecond());
	}

	/**
	 * Attemps to damage a hit block
	 *
	 * @param hit hit result
	 * @return whether movement direction should be changed
	 */
	protected boolean handleBlockDamage(RayTraceResult hit)
	{
		BlockPos pos = hit.getBlockPos();
		ignoredPositions.add(pos);

		//Only calculate on server side
		if(penetrationDepth <= 0)
			return false;

		IBlockState state = world.getBlockState(pos);
		IPenetrationHandler penHandler = PenetrationRegistry.getPenetrationHandler(state);
		PenetrationHardness blockHardness = penHandler.getPenetrationHardness();
		boolean canPenetrate = penetrationHardness.compareTo(blockHardness) > 0;

		//Explode when canister core contacts a non-fragile block
		if(coreType==CoreType.CANISTER&&blockHardness.compareTo(PenetrationHardness.FRAGILE) > 0)
		{
			detonate();
			return true;
		}

		//ricochet if the block is unbreakable or the projectile can't penetrate it
		if(blockHardness!=PenetrationHardness.BEDROCK&&penHandler.canRicochet()&&!canPenetrate)
		{
			onHitRicochet(hit, penHandler);
			return true;
		}
		else //go through and damage the block
		{
			onHitPenetrate(hit, penHandler);
			if(!canPenetrate)
			{
				detonate();
				return true;
			}

			//don't damage fluids
			if(!world.isRemote&&!state.getMaterial().isLiquid())
				PenetrationCache.dealBlockDamage(world, getDirection(), getDamage(), pos, penHandler);

		}
		if(penetrationDepth <= 0)
		{
			detonate();
			return true;
		}
		return false;
	}

	/**
	 * Attemps to damage a hit entity
	 *
	 * @param hit hit result
	 * @return whether movement direction should be changed
	 */
	protected boolean handleEntityDamage(RayTraceResult hit)
	{
		ignoredEntities.add(hit.entityHit);
		if(hit.entityHit==this) //can't touch this
			return false;
		Entity other = hit.entityHit;
		if(other.isDead)
			return false;

		ISpecialAmmoDamageHandler specialHandler = PenetrationRegistry.getSpecialAmmoDamageHandler(other);
		if(specialHandler!=null)
			return specialHandler.handleDamage(this, hit);

		//Shoot down another bullet
		if(other instanceof EntityAmmoBase)
		{
			if(((EntityAmmoBase<?>)other).getOwner()==this.owner)
				return false;
			((EntityAmmoBase<?>)other).detonate();
			this.detonate();
			return true;
		}

		//Collide with any other entity
		IPenetrationHandler penHandler = PenetrationRegistry.getPenetrationHandler(other);
		EntityLivingBase living = null;
		if(other instanceof EntityLivingBase)
			living = (EntityLivingBase)other;


		//Damage entity armor
		if(living!=null)
		{
			if(!living.isEntityAlive())
				return false;
			float armor = MathHelper.floor(living.getEntityAttribute(SharedMonsterAttributes.ARMOR).getAttributeValue())*ARMOR_FACTOR;
			//Damage the other entity armor whether penetrated or not
			if(armor > 0)
				IIAmmoUtils.breakArmor(other, (int)getDamage());
		}
		//Ricochet off the entity
		if(penHandler.getPenetrationHardness().compareTo(penetrationHardness) > 0)
			onHitRicochet(hit, penHandler);

		onHitPenetrate(hit, penHandler);
		//If entity can't be damaged, detonate the projectile

		boolean attackSuccessful = other.attackEntityFrom(IIDamageSources.causeBulletDamage(this, other), getDamage());
		other.hurtResistantTime = 0;

		if(!attackSuccessful||penetrationDepth <= 0)
		{
			detonate();
			return true;
		}
		return false;
	}

	//--- Builder ---//

	/**
	 * @return the position the projectile will be at in the next tick
	 */
	public final Vec3d getNextPositionVector()
	{
		return getPositionVector().addVector(motionX, motionY, motionZ);
	}

	/**
	 * Called when the projectile goes through a block or entity
	 *
	 * @param handler Block or entity's penetration handler
	 */
	protected void onHitPenetrate(RayTraceResult hit, IPenetrationHandler handler)
	{
		//Reduce velocity
		velocity *= 0.9f;
		penetrationDepth -= handler.getThickness();

		//Spawn first penetration particle
		if(!hasImpactedBefore&&!world.isRemote)
		{
			//Play impact sound
			SoundEvent sound = handler.getSpecialSound(HitEffect.IMPACT);
			if(sound!=null)
				playSound(sound, 0.5f, 1f);

			//Create impact particle
			String impactParticle = handler.getImpactParticle();
			if(impactParticle!=null)
			{
				Vec3d impactPos = hit.hitVec==null?new Vec3d(hit.getBlockPos()).addVector(0.5, 0.5, 0.5): hit.hitVec;
				float[] angles = IIMath.getRotationFromVector(baseMotion);
				IIPacketHandler.sendToClient(new MessageParticleEffect(impactParticle, world,
						impactPos, baseMotion.scale(0.01), angles[0], -angles[1], EasyNBT.newNBT()
						.withFloat("size", 0.0625f*(ammoType.getCaliber()+1))
				));
			}
		}
		hasImpactedBefore = true;
	}

	//--- Setters ---//

	/**
	 * Called when the projectile ricochets off a block or entity
	 *
	 * @param handler Block or entity's penetration handler
	 */
	protected void onHitRicochet(RayTraceResult hit, IPenetrationHandler handler)
	{
		//If ricochets are disabled, end the bullet's lifecycle
		if(!IIAmmoUtils.ammoRicochets)
		{
			detonate();
			return;
		}

		//Set the position to the hit position
		this.posX = hit.hitVec.x;
		this.posY = hit.hitVec.y;
		this.posZ = hit.hitVec.z;

		//Reduce velocity
		velocity *= 0.6f;
		penetrationDepth -= handler.getThickness()*2;
		gravityMotionY = 0;

		if(velocity <= 0)
			return;

		//If sideHit is missing, the hit surface should be a facing opposite to the bullet direction
//		if(hit.sideHit==null)
		hit.sideHit = EnumFacing.getFacingFromVector((float)baseMotion.x, (float)baseMotion.y, (float)baseMotion.z).getOpposite();

		//Compute the ricochet direction based on the surface normal
		Vec3d surfaceNormal = new Vec3d(hit.sideHit.getDirectionVec());
		baseMotion = baseMotion.subtract(
				surfaceNormal.scale(2*baseMotion.dotProduct(surfaceNormal))
		).normalize();

		if(!hasImpactedBefore&&!world.isRemote)
		{
			//Play impact sound
			SoundEvent sound = handler.getSpecialSound(HitEffect.RICOCHET);
			if(sound!=null)
				playSound(sound, 0.5f, 1f);

			//Create ricochet particle
			String ricochetParticle = handler.getRicochetParticle();
			if(ricochetParticle!=null)
			{
				Vec3d impactPos = hit.hitVec==null?new Vec3d(hit.getBlockPos()).addVector(0.5, 0.5, 0.5): hit.hitVec;
				float[] angles = IIMath.getRotationFromVector(baseMotion);
				IIPacketHandler.sendToClient(new MessageParticleEffect(ricochetParticle, world,
						impactPos, baseMotion.scale(0.01), angles[0], -angles[1], EasyNBT.newNBT()
						.withFloat("size", 0.0625f*(ammoType.getCaliber()+1))
				));
			}

		}
		hasImpactedBefore = true;

		//Clear the lists
		ignoredEntities.clear();
		ignoredPositions.clear();
		updateEntityForEvent(SyncEvents.ENTITY_COLLISION);
	}

	/**
	 * @param owner The owner of this bullet, used for statistics and hit detection
	 */
	@Override
	public void setOwner(@Nullable Entity owner)
	{
		super.setOwner(owner);
		this.ignoredEntities.add(owner);
	}

	/**
	 * Sets the position and velocity of the projectile
	 *
	 * @param pos              The starting position
	 * @param dir              The direction
	 * @param velocityModifier The velocity modifier
	 */
	public void setPositionAndVelocity(Vec3d pos, Vec3d dir, float velocityModifier)
	{
		this.posX = pos.x;
		this.posY = pos.y;
		this.posZ = pos.z;
		this.baseMotion = dir.normalize();
		this.velocity *= velocityModifier;
		this.velocityModifier = velocityModifier;

		float[] rotation = IIMath.getRotationFromVector(baseMotion);
		this.rotationYaw = rotation[0];
		this.rotationPitch = -rotation[1];

		markVelocityChanged();
	}

	@ParametersAreNonnullByDefault
	@Override
	public void setFromParameters(IAmmoType<?, EntityAmmoProjectile> ammoType, AmmoCore core, CoreType coreType, FuseType fuseType, int fuseParameter, List<Tuple<AmmoComponent, NBTTagCompound>> components)
	{
		super.setFromParameters(ammoType, core, coreType, fuseType, fuseParameter, components);
		this.velocity = ammoType.getVelocity()*SLOWMO;
		this.mass = ammoType.getCoreMass(core, components.stream().map(Tuple::getFirst).toArray(AmmoComponent[]::new));
		this.penetrationDepth = IIAmmoUtils.getCombinedDepth(ammoType, coreType);
		this.penetrationHardness = IIAmmoUtils.getCombinedHardness(core, coreType);
		this.flightTracer = FactoryTracer.create(aabb.grow(0.125))
				.setFilters(ignoredEntities, ignoredPositions)
				.setAllowFluidBlocks(true);
	}

	@Override
	public void readEntityFromNBT(NBTTagCompound compound)
	{
		super.readEntityFromNBT(compound);
		EasyNBT nbt = EasyNBT.wrapNBT(compound);

		this.baseMotion = nbt.getVec3d("base_motion");
		if(compound.hasKey("velocity"))
			this.velocity = nbt.getFloat("velocity");
		if(compound.hasKey("gravity_motion_y"))
			this.gravityMotionY = nbt.getDouble("gravity_motion_y");
		if(compound.hasKey("penetration_depth"))
			this.penetrationDepth = nbt.getFloat("penetration_depth");
		this.velocityModifier = compound.hasKey("velocity_modifier")?nbt.getFloat("velocity_modifier"): 1;
		if(compound.hasKey("ticks_existed"))
			this.ticksExisted = Math.max(0, nbt.getInt("ticks_existed"));
		this.rotationYaw = nbt.getFloat("yaw");
		this.rotationPitch = nbt.getFloat("pitch");
		this.ignoredEntities = nbt.streamList(NBTTagInt.class, "ignored_entities", EasyNBT.TAG_INT)
				.map(NBTTagInt::getInt)
				.map(world::getEntityByID)
				.filter(entity -> entity!=null)
				.collect(Collectors.toSet());
		this.ignoredPositions = nbt.streamList(NBTTagIntArray.class, "ignored_pos", EasyNBT.TAG_INT_ARRAY)
				.map(NBTTagIntArray::getIntArray)
				.filter(t -> t.length==3)
				.map(t -> new BlockPos(t[0], t[1], t[2]))
				.collect(Collectors.toSet());
		this.flightTracer.setFilters(ignoredEntities, ignoredPositions);
	}

	@Override
	public void writeEntityToNBT(NBTTagCompound compound)
	{
		super.writeEntityToNBT(compound);
		EasyNBT nbt = EasyNBT.wrapNBT(compound);
		nbt.withVec3d("base_motion", baseMotion);
		nbt.withFloat("velocity", velocity);
		nbt.withDouble("gravity_motion_y", gravityMotionY);
		nbt.withFloat("penetration_depth", penetrationDepth);
		nbt.withFloat("velocity_modifier", velocityModifier);
		nbt.withInt("ticks_existed", ticksExisted);
		nbt.withFloat("yaw", rotationYaw);
		nbt.withFloat("pitch", rotationPitch);
		if(ignoredEntities!=null&&!ignoredEntities.isEmpty())
			nbt.withList("ignored_entities", e -> new NBTTagInt(e.getEntityId()),
					ignoredEntities.stream().filter(entity -> entity!=null).collect(Collectors.toList()));
		if(ignoredPositions!=null&&!ignoredPositions.isEmpty())
			nbt.withList("ignored_pos", e -> new NBTTagIntArray(new int[]{e.getX(), e.getY(), e.getZ()}), ignoredPositions);
	}

	//--- Static Methods ---//

	/**
	 * @param ignoredBlocks   The blocks to ignore during hit detection
	 * @param ignoredEntities The entities to ignore during hit detection
	 */
	@ParametersAreNullableByDefault
	public void setIgnored(Collection<BlockPos> ignoredBlocks, Collection<Entity> ignoredEntities)
	{
		if(ignoredBlocks!=null)
			this.ignoredPositions.addAll(ignoredBlocks);
		if(ignoredEntities!=null)
		{
			this.ignoredEntities.addAll(ignoredEntities);
			this.ignoredEntities.add(this);
		}
	}

}
