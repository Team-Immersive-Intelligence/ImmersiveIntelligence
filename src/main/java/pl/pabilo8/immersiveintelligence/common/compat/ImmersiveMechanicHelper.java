package pl.pabilo8.immersiveintelligence.common.compat;

import com.comd.im.entity.EntityCannonAmmo;
import com.comd.im.entity.EntityMotocarette;
import com.comd.im.entity.EntityRifleBullet;
import com.comd.im.entity.EntityTank;
import com.comd.im.reference.Reference;
import net.minecraft.entity.Entity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry.ISpecialAmmoDamageHandler;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.CoreType;
import pl.pabilo8.immersiveintelligence.common.IIContent;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.emplacement.task.target.filter.TargetEntityType;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.types.EntityAmmoProjectile;

import javax.annotation.Nullable;

/**
 * Registers Immersive Mechanic vehicles for targeting and projectile damage.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 21.12.2026
 */
public class ImmersiveMechanicHelper extends IICompatModule implements ISpecialAmmoDamageHandler
{
	@Override
	public String getName()
	{
		return Reference.MODID;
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
		PenetrationRegistry.registerSpecialAmmoDamageHandler(EntityTank.class, this);
		PenetrationRegistry.registerSpecialAmmoDamageHandler(EntityMotocarette.class, this);
		TargetEntityType.registerVehiclePredicate(ImmersiveMechanicHelper::isVehicle);
	}

	@Override
	public void postInit()
	{
	}

	private static boolean isVehicle(Entity entity)
	{
		return (entity instanceof EntityTank||entity instanceof EntityMotocarette)
				&&entity.isEntityAlive()&&entity.canBeCollidedWith();
	}

	@Override
	@Nullable
	public RayTraceResult trace(EntityAmmoProjectile projectile, Entity entity, Vec3d start, Vec3d end,
								@Nullable RayTraceResult defaultHit)
	{
		if(defaultHit==null||!isVehicle(entity))
			return null;
		Entity owner = projectile.getOwner();
		return owner==entity||(owner!=null&&owner.getRidingEntity()==entity)?null: defaultHit;
	}

	@Override
	public boolean handleDamage(EntityAmmoProjectile projectile, RayTraceResult hit)
	{
		Entity vehicle = hit.entityHit;
		if(!isVehicle(vehicle))
			return false;

		if(!projectile.world.isRemote)
		{
			float damage = projectile.getDamage();
			if(damage > 0&&Float.isFinite(damage))
				attack(projectile, vehicle, hit.hitVec, damage);
		}
		projectile.detonate();
		return true;
	}

	private static void attack(EntityAmmoProjectile projectile, Entity vehicle, Vec3d impact, float damage)
	{
		boolean cannon = projectile.getAmmoType().getCaliber() >= IIContent.itemAmmoAutocannon.getCaliber();
		Entity source = cannon?new EntityCannonAmmo(projectile.world): new EntityRifleBullet(projectile.world);
		source.setPosition(impact.x, impact.y, impact.z);

		//Increase vehicle damage for shaped type cores
		CoreType coreType = projectile.getCoreType();
		if(coreType==CoreType.SHAPED||coreType==CoreType.SHAPED_SABOT)
			damage *= 1.5f;

		boolean damaged = vehicle.attackEntityFrom(DamageSource.causeThrownDamage(source, projectile.getOwner()), damage);
		if(damaged)
			vehicle.hurtResistantTime = 0;
		projectile.world.playSound(null, impact.x, impact.y, impact.z,
				damaged?IISounds.hitMetal.getImpactSound(): IISounds.hitMetal.getRicochetSound(),
				SoundCategory.NEUTRAL, 1f, 1f);
	}
}
