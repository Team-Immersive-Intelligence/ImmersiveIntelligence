package pl.pabilo8.immersiveintelligence.common.compat;

import mcinterface1122.BuilderEntityExisting;
import mcinterface1122.WrapperEntity;
import mcinterface1122.WrapperPlayer;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.BoundingBoxHitResult;
import minecrafttransportsimulator.baseclasses.Damage;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.components.AEntityF_Multipart;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityBullet.HitType;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONConfigExternalDamageOverrides;
import minecrafttransportsimulator.systems.ConfigSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry;
import pl.pabilo8.immersiveintelligence.api.ammo.PenetrationRegistry.ISpecialAmmoDamageHandler;
import pl.pabilo8.immersiveintelligence.api.ammo.enums.CoreType;
import pl.pabilo8.immersiveintelligence.common.IISounds;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.emplacement.task.target.filter.TargetEntityType;
import pl.pabilo8.immersiveintelligence.common.entity.ammo.types.EntityAmmoProjectile;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;

/**
 * Routes projectile hits to the damage system of Immersive Vehicles.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 23.11.2026
 * @since 14.11.2026
 */
public class ImmersiveVehiclesHelper extends IICompatModule implements ISpecialAmmoDamageHandler
{
	private static final Field INTERNAL_ENTITY = ReflectionHelper.findField(BuilderEntityExisting.class, "entity");

	@Override
	public String getName()
	{
		return "mts";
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
		PenetrationRegistry.registerSpecialAmmoDamageHandler(BuilderEntityExisting.class, this);
		TargetEntityType.registerVehiclePredicate(entity -> entity instanceof BuilderEntityExisting
				&&getInternalEntity(entity) instanceof EntityVehicleF_Physics vehicle
				&&vehicle.isValid&&!vehicle.outOfHealth);
	}

	@Override
	public void postInit()
	{
	}

	@Override
	@Nullable
	public RayTraceResult trace(EntityAmmoProjectile projectile, Entity entity, Vec3d start, Vec3d end,
								@Nullable RayTraceResult defaultHit)
	{
		if(!(getInternalEntity(entity) instanceof AEntityF_Multipart<?> target)||!target.isValid)
			return null;

		Entity owner = projectile.getOwner();
		AEntityB_Existing mount = owner==null?null: WrapperEntity.getWrapperFor(owner).getEntityRiding();
		if(target==(mount instanceof APart part?part.masterEntity: mount))
			return null;

		Point3D from = new Point3D(start.x, start.y, start.z);
		Point3D to = new Point3D(end.x, end.y, end.z);
		Collection<BoundingBoxHitResult> hits = target.getHitBoxes(from, to, new BoundingBox(from, to), true);
		return hits==null||hits.isEmpty()?null: new VehicleHit(entity, target, hits.iterator().next());
	}

	private static Object getInternalEntity(Entity entity)
	{
		try
		{
			return INTERNAL_ENTITY.get(entity);
		} catch(IllegalAccessException exception)
		{
			throw new IllegalStateException("Cannot read the Immersive Vehicles entity", exception);
		}
	}

	@Override
	public boolean handleDamage(EntityAmmoProjectile projectile, RayTraceResult hit)
	{
		if(!(hit instanceof VehicleHit vehicleHit))
			return false;
		attack(projectile, vehicleHit.target, vehicleHit.collision);
		projectile.detonate();
		return true;
	}

	private static void attack(EntityAmmoProjectile projectile, AEntityF_Multipart<?> target, BoundingBoxHitResult hit)
	{
		if(projectile.world.isRemote||!target.isValid||!ConfigSystem.settings.damage.allowExternalDamage.value)
			return;

		double amount = projectile.getDamage();

		//Increase vehicle damage for shaped type cores
		CoreType coreType = projectile.getCoreType();
		if(coreType==CoreType.SHAPED||coreType==CoreType.SHAPED_SABOT)
			amount *= 1.5f;

		if(target instanceof EntityVehicleF_Physics)
		{
			JSONConfigExternalDamageOverrides config = ConfigSystem.externalDamageOverrides;
			if(config!=null&&config.overrides!=null)
			{
				Map<String, Double> packOverrides = config.overrides.get(target.definition.packID);
				Double multiplier = packOverrides==null?null: packOverrides.get(target.definition.systemName);
				if(multiplier!=null)
					amount *= multiplier;
			}
		}
		if(amount <= 0||!Double.isFinite(amount))
			return;

		WrapperPlayer player = projectile.getOwner() instanceof EntityPlayer owner?WrapperPlayer.getWrapperFor(owner): null;
		//Use the IV damage rules for an external projectile at this hitbox.
		HitType hitType = target.attackProjectile(new Damage(amount, hit.box, null, player, null), null, Collections.singletonList(hit));

		switch(hitType)
		{
			case ARMOR, BLOCK, BURST -> projectile.world.playSound(null, hit.position.x, hit.position.y, hit.position.z,
					IISounds.hitMetal.getRicochetSound(), SoundCategory.NEUTRAL, 1f, 1f);
			default -> projectile.world.playSound(null, hit.position.x, hit.position.y, hit.position.z,
					IISounds.hitMetal.getImpactSound(), SoundCategory.NEUTRAL, 1f, 1f);
		}
	}

	/**
	 * Stores the IV entity and hitbox for an ordered projectile collision.
	 *
	 * @author Pabilo8 (pabilo@iiteam.net)
	 * @since 23.11.2026
	 */
	private static final class VehicleHit extends RayTraceResult
	{
		private final AEntityF_Multipart<?> target;
		private final BoundingBoxHitResult collision;

		private VehicleHit(Entity entity, AEntityF_Multipart<?> target, BoundingBoxHitResult collision)
		{
			super(entity, new Vec3d(collision.position.x, collision.position.y, collision.position.z));
			this.target = target;
			this.collision = collision;
		}
	}
}
