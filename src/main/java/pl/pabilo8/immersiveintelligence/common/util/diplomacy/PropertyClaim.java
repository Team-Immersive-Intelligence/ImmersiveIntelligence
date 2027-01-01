package pl.pabilo8.immersiveintelligence.common.util.diplomacy;

import lombok.Getter;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Factions;
import pl.pabilo8.immersiveintelligence.common.entity.tactile.EntityTactileLivingBase;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.IOwnableProperty;

import java.util.UUID;

/**
 * Tracks one attempt to claim a property until the attackers leave or the claim completes.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
public final class PropertyClaim
{
	@Getter
	final OwnerIdentity attackers;
	final OwnerIdentity defenders;
	@Getter
	private int progress;

	@Getter
	private int dimension;
	@Getter
	private long lastUpdate;
	@Getter
	private String propertyKey;

	PropertyClaim(OwnerIdentity attackers, OwnerIdentity defenders)
	{
		this.attackers = attackers;
		this.defenders = defenders;
	}

	/**
	 * Creates a client snapshot from a server progress update.
	 */
	public PropertyClaim(World world, BlockPos pos, UUID faction, int progress)
	{
		TileEntity tile = world.isBlockLoaded(pos)?world.getTileEntity(pos): null;
		IOwnableProperty property = tile instanceof IOwnableProperty?(IOwnableProperty)tile: null;
		this.attackers = DiplomacyHandler.getInstance(true).getIdentityByUUID(faction);
		this.defenders = property==null?DiplomacyHandler.NEUTRAL: property.getOwnerIdentity();
		this.propertyKey = property==null?IIReference.GUI_LABEL_KEY+"property": property.getPropertyNameKey();
		this.dimension = world.provider.getDimension();
		this.lastUpdate = world.getTotalWorldTime();
		this.progress = progress;
	}

	boolean isEligible()
	{
		return hasValidFactions()
				&&(DiplomacyHandler.NEUTRAL_UUID.equals(defenders.getUUID())
				||DiplomacyHandler.GLOBAL_ENEMY_UUID.equals(defenders.getUUID())
				||attackers.getRelationTowards(defenders)==DiplomaticStatus.ENEMY);
	}

	boolean hasValidFactions()
	{
		return !attackers.isInvalid()&&!defenders.isInvalid()&&!attackers.equals(defenders)
				&&!DiplomacyHandler.NEUTRAL_UUID.equals(attackers.getUUID())
				&&!DiplomacyHandler.GLOBAL_ENEMY_UUID.equals(attackers.getUUID());
	}

	boolean contributes(EntityLivingBase entity, BlockPos centre)
	{
		if(!entity.isEntityAlive()||entity instanceof FakePlayer||
				(entity instanceof EntityPlayer&&((EntityPlayer)entity).isSpectator())||
				entity.getDistanceSqToCenter(centre) > (double)Factions.claimRadius*Factions.claimRadius)
			return false;
		if(entity instanceof EntityTactileLivingBase)
			return attackers.equals(((EntityTactileLivingBase)entity).getOwnerIdentity());
		return attackers.isMember(entity);
	}

	int advance(int members, int minimum)
	{
		if(members==0)
			progress = 0;
		else if(members >= minimum)
			progress = (int)Math.min(Factions.claimDuration, (long)progress+members);
		return progress;
	}
}
