package pl.pabilo8.immersiveintelligence.common.compat;

import com.flansmod.common.FlansMod;
import com.flansmod.common.driveables.DriveableType;
import com.flansmod.common.driveables.EntityDriveable;
import com.flansmod.common.driveables.EntitySeat;
import com.flansmod.common.driveables.EntityWheel;
import com.flansmod.common.guns.raytracing.FlansModRaytracer.BulletHit;
import com.flansmod.common.guns.raytracing.FlansModRaytracer.DriveableHit;
import com.flansmod.common.network.PacketDriveableDamage;
import com.flansmod.common.vector.Vector3f;
import net.minecraft.entity.Entity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry.ISpecialAmmoDamageHandler;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.CoreType;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.emplacement.task.target.filter.TargetEntityType;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.types.EntityAmmoProjectile;
import pl.pabilo8.immersiveintelligence.common.util.IIDamageSources;

import javax.annotation.Nullable;

/**
 * Routes projectile hits to the vehicle parts of Flan's Mod.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 21.12.2026
 * @since 27.07.2021
 */
public class FlansModHelper extends IICompatModule implements ISpecialAmmoDamageHandler
{
	// TODO: 27.07.2021 Add vehicle detection to radar and infrared observers.
	private double detectionRadius;

	@Override
	public String getName()
	{
		return FlansMod.MODID;
	}

	@Override
	public void preInit()
	{
	}

	@Override
	public void registerRecipes()
	{
	}

	@Override
	public void init()
	{
		PenetrationRegistry.registerSpecialAmmoDamageHandler(EntityDriveable.class, this);
		PenetrationRegistry.registerSpecialAmmoDamageHandler(EntitySeat.class, this);
		PenetrationRegistry.registerSpecialAmmoDamageHandler(EntityWheel.class, this);
		TargetEntityType.registerVehiclePredicate(EntityDriveable.class::isInstance);
	}

	@Override
	public void postInit()
	{
		for(DriveableType type : DriveableType.types)
			detectionRadius = Math.max(detectionRadius, type.bulletDetectionRadius);
	}

	@Override
	public double getTraceExpansion(Class<? extends Entity> entityClass)
	{
		return entityClass==EntityDriveable.class?detectionRadius: 0;
	}

	@Override
	@Nullable
	public RayTraceResult trace(EntityAmmoProjectile projectile, Entity entity, Vec3d start, Vec3d end,
								@Nullable RayTraceResult defaultHit)
	{
		if(!(entity instanceof EntityDriveable vehicle)||vehicle.getDriveableData()==null)
			return null;
		DriveableType type = vehicle.getDriveableType();
		Entity owner = projectile.getOwner();
		if(type==null||(owner!=null&&vehicle.isPartOfThis(owner)))
			return null;

		Vec3d direction = end.subtract(start);
		double range = type.bulletDetectionRadius+direction.lengthVector();
		if(vehicle.getDistanceSq(start.x, start.y, start.z) > range*range)
			return null;

		Vector3f origin = new Vector3f((float)start.x, (float)start.y, (float)start.z);
		Vector3f motion = new Vector3f((float)direction.x, (float)direction.y, (float)direction.z);
		DriveableHit closest = null;
		for(BulletHit hit : vehicle.attackFromBullet(origin, motion))
			if(hit instanceof DriveableHit partHit&&hit.intersectTime >= 0&&hit.intersectTime <= 1
					&&(closest==null||hit.intersectTime < closest.intersectTime))
				closest = partHit;
		return closest==null?null: new VehicleHit(closest, start.add(direction.scale(closest.intersectTime)));
	}

	@Override
	public boolean handleDamage(EntityAmmoProjectile projectile, RayTraceResult hit)
	{
		if(!(hit instanceof VehicleHit vehicleHit))
			return false;

		EntityDriveable vehicle = vehicleHit.partHit.driveable;
		float damage = projectile.getDamage();

		//Increase vehicle damage for shaped type cores
		CoreType coreType = projectile.getCoreType();
		if(coreType==CoreType.SHAPED||coreType==CoreType.SHAPED_SABOT)
			damage *= 1.5f;

		if(!projectile.world.isRemote&&!vehicle.isDead&&damage > 0&&Float.isFinite(damage))
		{
			vehicle.attackPart(vehicleHit.partHit.part, IIDamageSources.causeBulletDamage(projectile, vehicle), damage);
			vehicle.checkParts();
			FlansMod.getPacketHandler().sendToAllAround(new PacketDriveableDamage(vehicle),
					vehicle.posX, vehicle.posY, vehicle.posZ, 100, vehicle.dimension);
			projectile.world.playSound(null, hit.hitVec.x, hit.hitVec.y, hit.hitVec.z,
					IISounds.hitMetal.getImpactSound(), SoundCategory.NEUTRAL, 1f, 1f);
		}
		projectile.detonate();
		return true;
	}

	/**
	 * Stores the Flan's Mod part at the projectile impact position.
	 *
	 * @author Pabilo8 (pabilo@iiteam.net)
	 * @since 21.12.2026
	 */
	private static final class VehicleHit extends RayTraceResult
	{
		private final DriveableHit partHit;

		private VehicleHit(DriveableHit partHit, Vec3d position)
		{
			super(partHit.driveable, position);
			this.partHit = partHit;
		}
	}
}
