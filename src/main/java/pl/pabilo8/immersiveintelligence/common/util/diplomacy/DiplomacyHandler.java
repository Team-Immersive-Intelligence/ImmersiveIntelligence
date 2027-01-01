package pl.pabilo8.immersiveintelligence.common.util.diplomacy;

import blusunrize.immersiveengineering.client.ClientUtils;
import blusunrize.immersiveengineering.common.blocks.IEBlockInterfaces.IGuiTile;
import lombok.Getter;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemBanner;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.world.WorldEvent.Load;
import net.minecraftforge.event.world.WorldEvent.Unload;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.Event.Result;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.ClientTickEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.Phase;
import net.minecraftforge.fml.common.gameevent.TickEvent.WorldTickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.ImmersiveIntelligence;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Factions;
import pl.pabilo8.immersiveintelligence.common.IILogger;
import pl.pabilo8.immersiveintelligence.common.IIPotions;
import pl.pabilo8.immersiveintelligence.common.IISaveData;
import pl.pabilo8.immersiveintelligence.common.entity.tactile.EntityTactileLivingBase;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageDiplomacySync;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageFactionClaim;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageIIChunkClaimData;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.agreement.term.DiplomaticAgreement;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.agreement.term.RelationTerm;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.DiplomaticAction;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.PermissionCategory;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.PermissionRole;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.IOwnableProperty;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.chunk.chunk.CapabilityChunkOwnership;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.chunk.chunk.ChunkClaimData;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.chunk.chunk.IChunkOwnership;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;
import pl.pabilo8.immersiveintelligence.common.util.item.IIItemUtils;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Handles operations on Owner Identities and Properties. Use the
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.1
 * @updated 30.12.2026
 * @since 03.09.2025
 */
public class DiplomacyHandler
{
	public static final UUID NEUTRAL_UUID = UUID.fromString("00000000-0000-0000-0000-000000000000");
	public static final UUID GLOBAL_ENEMY_UUID = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");
	public static OwnerIdentity NEUTRAL, GLOBAL_ENEMY;
	public static PlayerInfo DEFAULT_PLAYER_INFO = new PlayerInfo(UUID.fromString("00000000-0000-0000-0000-000000000000"), "Unknown");

	private static final String KEY_IDENTITIES = "identities", KEY_PLAYERS = "players";

	private static final DiplomacyHandler INSTANCE_SERVER = new DiplomacyHandler(false);
	private static final DiplomacyHandler INSTANCE_CLIENT = new DiplomacyHandler(true);
	private static final Comparator<OwnerIdentity> IDENTITY_AGE_COMPARATOR = Comparator
			.comparingLong(OwnerIdentity::getFoundingDate)
			.thenComparing(identity -> identity.getUUID().toString());

	private final HashMap<UUID, OwnerIdentity> ownerIdentities = new HashMap<>();
	private final HashMap<UUID, IOwnableProperty> properties = new HashMap<>();
	private final HashMap<UUID, PlayerInfo> playerInfos = new HashMap<>();
	private final Map<UUID, Ticket> propertyTickets = new HashMap<>();
	private final Map<UUID, Ticket> pendingTickets = new HashMap<>();
	private final Map<IOwnableProperty, PropertyClaim> propertyClaims = new HashMap<>();

	//Track membership and color separately so that changes to the color do not reassign members.
	private Scoreboard scoreboard;
	private final Map<UUID, Set<UUID>> teamRosters = new HashMap<>();
	private final Map<UUID, IIColor> teamColors = new HashMap<>();
	private final Map<UUID, OwnerIdentity> entityFactions = new HashMap<>();

	@Getter
	private int clientClaimRadius = Factions.claimRadius;
	@Getter
	private int clientClaimDuration = Factions.claimDuration;

	private int pendingTicketCheckTimer = 0;
	public boolean diplomacyInitialized = false;
	public final boolean isRemote;

	private DiplomacyHandler(boolean isRemote)
	{
		this.isRemote = isRemote;
	}

	public static DiplomacyHandler getInstance(boolean isRemote)
	{
		return isRemote?INSTANCE_CLIENT: INSTANCE_SERVER;
	}

	public static OwnerIdentity getIdentityByUUIDStatic(String string)
	{
		boolean client = FMLCommonHandler.instance().getEffectiveSide().isClient();
		return getInstance(client).getIdentityByUUID(string);
	}

	//--- NBT ---//

	public void init()
	{
		IILogger.info("Loading Diplomacy Handler on side: "+(isRemote?"Client": "Server"));
		UUID ieFakePlayerID = UUID.fromString("99562b85-bd1a-4ded-bb1a-c307bf0c0133");

		//Create the neutral faction
		NEUTRAL = new OwnerIdentity(NEUTRAL_UUID, "Neutral")
				.withMember(ieFakePlayerID, LawForm.DEFAULT.getOwnerRole())
				.withBanner(ItemBanner.makeBanner(EnumDyeColor.WHITE, null))
				.withLawForm(LawForm.COMMUNE)
				.withColor(IIColor.MC_GRAY);
		//Create the global enemy faction
		GLOBAL_ENEMY = new OwnerIdentity(GLOBAL_ENEMY_UUID, "GlobalEnemy")
				.withMember(ieFakePlayerID, LawForm.DEFAULT.getOwnerRole())
				.withBanner(ItemBanner.makeBanner(EnumDyeColor.BLACK, null))
				.withColor(IIColor.MC_BLACK)
				.withLawForm(LawForm.COMMISARIAT);

		//Add the default factions to the map
		ownerIdentities.put(NEUTRAL.getUUID(), NEUTRAL);
		ownerIdentities.put(GLOBAL_ENEMY.getUUID(), GLOBAL_ENEMY);

		//Initialization is on after the factions are first loaded from NBT
		diplomacyInitialized = false;
	}

	public void loadAllFromNBT(EasyNBT nbt)
	{
		diplomacyInitialized = true;
		if(isRemote)
		{
			clientClaimRadius = nbt.hasKey("claimRadius")?Math.max(1, nbt.getInt("claimRadius")): Factions.claimRadius;
			clientClaimDuration = nbt.hasKey("claimDuration")?Math.max(1, nbt.getInt("claimDuration")): Factions.claimDuration;
		}
		//Load factions from NBT
		nbt.streamList(NBTTagCompound.class, KEY_IDENTITIES)
				.map(EasyNBT::wrapNBT)
				.map(OwnerIdentity::new)
				.distinct()
				.forEach(loaded -> ownerIdentities.compute(loaded.getUUID(),
						//Merge with existing placeholder identity if present
						(oid, identity) -> {
							if(identity==null)
								return loaded;
							identity.deserializeNBT(loaded.serializeNBT());
							return identity;
						}));

		//Remove placeholder identities
		ownerIdentities.values().removeIf(OwnerIdentity::isInvalid);

		//Load player infos before reporting integrity repairs.
		playerInfos.clear();
		nbt.streamList(NBTTagCompound.class, KEY_PLAYERS)
				.map(PlayerInfo::new)
				.forEach(playerInfo -> playerInfos.put(playerInfo.uuid, playerInfo));


		//Ensure that player belongs to only one identity, move them and invalidate identities without players left
		boolean repaired = validateIdentityIntegrity();
		ownerIdentities.entrySet().removeIf(entry -> {
			OwnerIdentity identity = entry.getValue();
			return identity.isInvalid()&&identity.getUUID()!=NEUTRAL_UUID&&identity.getUUID()!=GLOBAL_ENEMY_UUID;
		});

		//Fix loaded properties and canonicalize their identity references.
		properties.values().stream()
				.map(IOwnableProperty::master)
				.forEach(property -> {
					OwnerIdentity identity = property.getOwnerIdentity();
					OwnerIdentity canonical = identity==null?null: ownerIdentities.get(identity.getUUID());
					property.setOwnerIdentity(canonical==null||canonical.isInvalid()?NEUTRAL: canonical);
				});

		diplomacyInitialized = true;

		if(!isRemote)
		{
			syncAllScoreboardTeams();
			for(MessageDiplomacySync message : MessageDiplomacySync.updateAllMessage())
				IIPacketHandler.sendToAllClients(message);
			if(repaired)
				IISaveData.setDirty();
		}
	}

	private boolean validateIdentityIntegrity()
	{
		Map<UUID, OwnerIdentity> memberships = new HashMap<>();
		List<OwnerIdentity> identities = ownerIdentities.values().stream()
				.filter(identity -> identity.getUUID()!=NEUTRAL_UUID)
				.filter(identity -> identity.getUUID()!=GLOBAL_ENEMY_UUID)
				.filter(identity -> !identity.isInvalid())
				.sorted(IDENTITY_AGE_COMPARATOR)
				.collect(Collectors.toList());
		boolean repaired = false;

		for(OwnerIdentity identity : identities)
			for(UUID member : new ArrayList<>(identity.getMembers()))
			{
				OwnerIdentity oldestIdentity = memberships.putIfAbsent(member, identity);
				if(oldestIdentity!=null&&identity.removeMemberForIntegrityCheck(member))
				{
					repaired = true;
					IILogger.warn("Removed duplicate member "+member+" from identity "+identity.getUUID()
							+"; keeping oldest identity "+oldestIdentity.getUUID()+".");
				}
			}

		for(OwnerIdentity identity : identities)
			if(!identity.hasAnyPlayers())
			{
				identity.disband();
				repaired = true;
				IILogger.warn("Invalidated empty owner identity "+identity.getUUID()+".");
			}

		return repaired;
	}

	public EasyNBT saveAllToNBT()
	{
		EasyNBT enbt = EasyNBT.newNBT();
		//Save factions
		enbt.withList(KEY_IDENTITIES, OwnerIdentity::serializeNBT, ownerIdentities.values());
		//Save player infos
		enbt.withList(KEY_PLAYERS, PlayerInfo::serializeNBT, playerInfos.values());
		return enbt;
	}

	public void cleanup()
	{
		IILogger.info("Unloading Diplomacy Handler on side: "+(isRemote?"Client": "Server"));
		diplomacyInitialized = false;
		ownerIdentities.clear();
		playerInfos.clear();
		scoreboard = null;
		teamRosters.clear();
		teamColors.clear();
		entityFactions.clear();
		properties.clear();
		propertyClaims.clear();
		clientClaimRadius = Factions.claimRadius;
		clientClaimDuration = Factions.claimDuration;
		propertyTickets.clear();
		pendingTickets.clear();
		pendingTicketCheckTimer = 0;
	}

	//--- Update Loop ---//

	public void update(World world)
	{
		if(isRemote)
		{
			//Request update from server until diplomacy is initialized, fixes some rare cases
			if(!diplomacyInitialized)
			{
				if(pendingTicketCheckTimer%240==0)
					IIPacketHandler.sendToServer(MessageDiplomacySync.requestUpdateMessage());
				else
					pendingTicketCheckTimer++;
			}
			return;
		}
		if(!diplomacyInitialized)
			return;

		//Load chunks
		pendingTicketCheckTimer++;
		if(pendingTicketCheckTimer >= Factions.chunkloaderTickDelay)
		{
			//Remove invalid properties
			if(properties.entrySet().removeIf(entry -> !entry.getValue().isValid()))
				IILogger.info("Invalid property removed.");

			//Release pending tickets whose property never appeared
			Iterator<Map.Entry<UUID, Ticket>> iter = pendingTickets.entrySet().iterator();
			while(iter.hasNext())
			{
				Map.Entry<UUID, Ticket> entry = iter.next();
				UUID uuid = entry.getKey();
				//If the property still doesn't exist or is invalid, release
				if(!properties.containsKey(uuid)||getIdentityByUUID(uuid).isInvalid())
				{
					ForgeChunkManager.releaseTicket(entry.getValue());
					iter.remove();
				}
			}

			//Reset timer
			pendingTicketCheckTimer = 0;
		}

		//Check chunk claims validity
		if(world.getTotalWorldTime()%Factions.claimTickDelay==0)
		{
			IILogger.debug("Updating chunk claims for world "+world.provider.getDimension());
			properties.values().stream()
					.filter(property -> property.getIIWorld()==world)
					.forEach(this::claimChunks);
		}
	}

	//--- Properties ---//

	public void startPropertyClaim(EntityPlayer player, IOwnableProperty part)
	{
		if(isRemote||!Factions.enableFactions||player.isSpectator()||part.getIIWorld()!=player.world)
			return;
		IOwnableProperty property = part.master();
		if(property==null||!property.isValid()||property.getOwnerIdentity()==null)
			return;
		OwnerIdentity faction = getOwnerIdentityForEntity(player);
		PropertyClaim claim = new PropertyClaim(faction, property.getOwnerIdentity());
		if(!property.canBeCaptured()||!claim.hasValidFactions()||!claim.contributes(player, property.getIIPos())
				||(!claim.isEligible()&&!faction.isPermitted(player, PermissionCategory.FOREIGN_AFFAIRS)))
		{
			player.sendStatusMessage(new TextComponentTranslation(IIReference.INFO_KEY+"diplomacy.claim_denied"), true);
			return;
		}
		PropertyClaim existing = propertyClaims.putIfAbsent(property, claim);
		if(existing!=null)
		{
			if(!existing.attackers.equals(faction))
				player.sendStatusMessage(new TextComponentTranslation(IIReference.INFO_KEY+"diplomacy.claim_busy"), true);
			return;
		}
		if(!claim.isEligible())
		{
			changeRelation(faction, claim.defenders, DiplomaticStatus.ENEMY, true);
			announceBoth(FactionAnnouncement.DISPUTE, faction, claim.defenders);
		}
	}

	private void updatePropertyClaims(World world)
	{
		if(propertyClaims.isEmpty())
			return;
		Iterator<Map.Entry<IOwnableProperty, PropertyClaim>> iterator = propertyClaims.entrySet().iterator();
		while(iterator.hasNext())
		{
			Map.Entry<IOwnableProperty, PropertyClaim> entry = iterator.next();
			IOwnableProperty property = entry.getKey();
			if(property.getIIWorld()!=world)
				continue;
			PropertyClaim claim = entry.getValue();
			BlockPos pos = property.getIIPos();
			int members = 0;
			if(Factions.enableFactions&&property.isValid()&&world.isBlockLoaded(pos)&&world.getTileEntity(pos)==property
					&&property.canBeCaptured()&&claim.defenders.equals(property.getOwnerIdentity())&&claim.isEligible())
				members = world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(pos).grow(Factions.claimRadius),
						entity -> claim.contributes(entity, pos)).size();

			int progress = claim.advance(members, members==0?0: property.getMinimumCapturers());
			boolean finished = members==0||progress==Factions.claimDuration;
			if(finished)
			{
				iterator.remove();
				if(progress==Factions.claimDuration)
					claimProperty(claim.attackers, property);
			}
			if(finished||world.getTotalWorldTime()%5==0)
				IIPacketHandler.sendToClient(pos, world, new MessageFactionClaim(world.provider.getDimension(), pos,
						claim.attackers.getUUID(), finished?-1: progress));
		}
	}

	public void validateProperty(IOwnableProperty property)
	{
		UUID uuid = property.getUUID();
		IILogger.debug("Validating IOwnableProperty: "+uuid);
		properties.put(uuid, property);
		claimChunks(property);
		setupChunkLoading(property);
	}

	private void claimChunks(IOwnableProperty property)
	{
		if(!diplomacyInitialized||property==null||!property.isValid()||property.getOwnerIdentity()==null)
			return;
		World world = property.getIIWorld();
		BlockPos pos = property.getIIPos();
		int radius = property.getChunkOwnershipRadius();
		int centreX = pos.getX()>>4, centreZ = pos.getZ()>>4;
		for(int cx = centreX-radius; cx <= centreX+radius; cx++)
			for(int cz = centreZ-radius; cz <= centreZ+radius; cz++)
			{
				Chunk chunk = world.getChunkProvider().getLoadedChunk(cx, cz);
				if(chunk==null)
					continue;
				IChunkOwnership ownership = getChunkOwnership(chunk);
				if(ownership!=null&&updateChunkClaim(property, ownership)&&!world.isRemote)
				{
					BlockPos chunkPos = chunk.getPos().getBlock(8, pos.getY(), 8);
					IIPacketHandler.sendToClient(chunkPos, world, new MessageIIChunkClaimData(world, chunkPos,
							ownership.getOwner(), ownership.getClaimData()));
				}
			}
	}

	static boolean updateChunkClaim(IOwnableProperty property, IChunkOwnership ownership)
	{
		OwnerIdentity owner = property.getOwnerIdentity();
		if(owner==null||owner.isInvalid())
			return false;
		ChunkClaimData existing = ownership.getClaimData();
		OwnerIdentity previous = ownership.getOwner();
		if(existing!=null&&previous!=null&&!previous.isInvalid())
		{
			//Only the property that claimed this chunk can transfer it to a new owner.
			if(existing.getClaimBlockPos().equals(property.getIIPos()))
			{
				if(owner.equals(previous))
					return false;
			}
			else if(!NEUTRAL_UUID.equals(previous.getUUID()))
				return false;
		}
		ownership.setOwner(owner);
		ownership.setClaimData(new ChunkClaimData(property));
		return true;
	}

	//--- Chunkloading ---//

	/**
	 * Called by Forge loading callback when saved tickets are reloaded.
	 */
	public void onTicketsLoaded(List<Ticket> tickets, World world)
	{
		if(isRemote)
			return;
		for(Ticket ticket : tickets)
		{
			String uuidString = ticket.getModData().getString("propertyUUID");
			if(uuidString.isEmpty())
			{
				//This ticket doesn't belong to us – release it (safety)
				ForgeChunkManager.releaseTicket(ticket);
				continue;
			}
			UUID propUuid;
			try
			{
				propUuid = UUID.fromString(uuidString);
			} catch(IllegalArgumentException e)
			{
				ForgeChunkManager.releaseTicket(ticket);
				continue;
			}

			//Check if the property is already known and valid
			OwnerIdentity owner = getIdentityByUUID(propUuid);
			boolean propertyExists = properties.containsKey(propUuid);
			//Not yet validated – keep in pending list
			if(propertyExists&&owner!=NEUTRAL&&!owner.isInvalid())
			{
				//Property already loaded – take over the ticket
				propertyTickets.put(propUuid, ticket);
				//Re-apply correct chunk forces (just to be safe)
				IOwnableProperty prop = properties.get(propUuid);
				int radius = prop.getChunkLoadingRange();
				int cx = prop.getIIPos().getX()>>4;
				int cz = prop.getIIPos().getZ()>>4;
				//Unforce old saved positions
				for(int x = cx-radius; x <= cx+radius; x++)
					for(int z = cz-radius; z <= cz+radius; z++)
						ForgeChunkManager.forceChunk(ticket, new net.minecraft.util.math.ChunkPos(x, z));
			}
			else
				pendingTickets.put(propUuid, ticket);
		}
	}

	private void setupChunkLoading(IOwnableProperty property)
	{
		if(!diplomacyInitialized||isRemote)
			return;
		int radius = property.getChunkLoadingRange();
		if(radius <= 0)
			return;

		World world = property.getIIWorld();
		UUID propUuid = property.getUUID();

		//If we already have an active ticket for this property, skip
		if(propertyTickets.containsKey(propUuid))
			return;

		Ticket ticket = pendingTickets.remove(propUuid); //pick up a pending ticket first
		if(ticket==null)
		{
			//Request a new ticket
			ticket = ForgeChunkManager.requestTicket(ImmersiveIntelligence.INSTANCE, world, ForgeChunkManager.Type.NORMAL);
			if(ticket==null)
			{
				IILogger.warn("Could not get chunkloading ticket for property "+propUuid);
				return;
			}
			//Store the property UUID in the ticket's mod data for persistence
			ticket.getModData().setString("propertyUUID", propUuid.toString());
		}

		//Force chunks inside the loading radius
		int cx = property.getIIPos().getX()>>4;
		int cz = property.getIIPos().getZ()>>4;
		for(int x = cx-radius; x <= cx+radius; x++)
			for(int z = cz-radius; z <= cz+radius; z++)
				ForgeChunkManager.forceChunk(ticket, new net.minecraft.util.math.ChunkPos(x, z));

		propertyTickets.put(propUuid, ticket);
	}

	private void releaseChunkLoading(IOwnableProperty property)
	{
		if(isRemote) return;
		UUID propUuid = property.getUUID();
		Ticket ticket = propertyTickets.remove(propUuid);
		if(ticket==null) return;

		//Release all forced chunks from this ticket
		ForgeChunkManager.releaseTicket(ticket);
	}

	//--- Getters ---//

	@Nonnull
	@SideOnly(Side.CLIENT)
	public static OwnerIdentity getLocalPlayerIdentity()
	{
		return getInstance(true).getOwnerIdentityForEntity(ClientUtils.mc().player);
	}

	public OwnerIdentity getIdentityByUUID(String uuid)
	{
		try
		{
			UUID parsed = UUID.fromString(uuid);
			return getIdentityByUUID(parsed);
		} catch(IllegalArgumentException e)
		{
			return NEUTRAL;
		}
	}

	public OwnerIdentity getIdentityByUUID(@Nonnull UUID uuid)
	{
		//Return a placeholder identity
		if(!diplomacyInitialized)
			return ownerIdentities.computeIfAbsent(uuid, OwnerIdentity::new);
		return ownerIdentities.getOrDefault(uuid, NEUTRAL);
	}

	/**
	 * Returns the valid player factions in display name order.
	 */
	public List<OwnerIdentity> getActivePlayerIdentities()
	{
		return ownerIdentities.values().stream()
				.filter(identity -> !identity.isInvalid())
				.filter(identity -> !NEUTRAL_UUID.equals(identity.getUUID())&&!GLOBAL_ENEMY_UUID.equals(identity.getUUID()))
				.sorted(Comparator.comparing(OwnerIdentity::getDisplayName, String.CASE_INSENSITIVE_ORDER)
						.thenComparing(OwnerIdentity::getStringUUID))
				.collect(Collectors.toList());
	}

	@Nullable
	public OwnerIdentity getIdentityByName(@Nonnull String name)
	{
		if(name.equals("neutral"))
			return NEUTRAL;
		if(name.equals("global_enemy"))
			return GLOBAL_ENEMY;
		for(OwnerIdentity value : ownerIdentities.values())
			if(value.getDisplayName().equals(name))
				return value;
		return null;
	}

	@Nullable
	private OwnerIdentity findPlayerIdentity(UUID playerUUID)
	{
		//Use the same order as the integrity check when duplicate memberships exist.
		return ownerIdentities.values().stream()
				.filter(identity -> !identity.isInvalid()&&identity.isMember(playerUUID))
				.filter(identity -> !NEUTRAL_UUID.equals(identity.getUUID())&&!GLOBAL_ENEMY_UUID.equals(identity.getUUID()))
				.min(IDENTITY_AGE_COMPARATOR).orElse(null);
	}

	@Nonnull
	public OwnerIdentity getOwnerIdentityForEntity(EntityLivingBase player)
	{
		if(player instanceof EntityTactileLivingBase)
			return ((EntityTactileLivingBase)player).getOwnerIdentity();

		if(!isRemote&&player instanceof EntityPlayer&&!playerInfos.containsKey(player.getUniqueID()))
			updatePlayerInfo(new PlayerInfo(player));

		OwnerIdentity existing = findPlayerIdentity(player.getUniqueID());
		if(existing!=null)
			return existing;

		//Only players should be able to create a new ideentity
		if(!player.world.isRemote&&player instanceof EntityPlayer)
		{
			//Create new identity
			OwnerIdentity identity = new OwnerIdentity(player);
			ownerIdentities.put(identity.getUUID(), identity);

			//Save and update clients
			saveAndSyncIdentity(identity);

			return identity;
		}
		return NEUTRAL;
	}

	public IOwnableProperty getPropertyByUUID(UUID uuid)
	{
		return properties.get(uuid);
	}

	@Nullable
	public IChunkOwnership getChunkOwnership(Chunk chunk)
	{
		if(chunk.hasCapability(CapabilityChunkOwnership.CHUNK_OWNERSHIP_CAP, null))
			return chunk.getCapability(CapabilityChunkOwnership.CHUNK_OWNERSHIP_CAP, null);
		return null;
	}

	public void setChunkOwnership(Chunk chunk, IChunkOwnership ownership)
	{
		if(chunk.hasCapability(CapabilityChunkOwnership.CHUNK_OWNERSHIP_CAP, null))
		{
			IChunkOwnership cap = chunk.getCapability(CapabilityChunkOwnership.CHUNK_OWNERSHIP_CAP, null);
			if(cap!=null)
			{
				cap.setOwner(ownership.getOwner());
				return;
			}
		}
		IILogger.error("Could not set chunk ownership for chunk at "+chunk.getPos().x+", "+chunk.getPos().z+"; missing or invalid IChunkOwnership capability!");
	}

	public IChunkOwnership getPositionOwnership(World world, BlockPos pos)
	{
		Chunk chunk = world.getChunkFromBlockCoords(pos);
		return getChunkOwnership(chunk);
	}

	//--- Utilities ---//

	public void claimProperty(OwnerIdentity identity, IOwnableProperty property)
	{
		IOwnableProperty master = property.master();
		if(isRemote||master==null||!master.isValid()||identity.isInvalid())
			return;
		OwnerIdentity previous = master.getOwnerIdentity();
		if(previous==null||identity.equals(previous))
			return;
		TextComponentTranslation name = new TextComponentTranslation(master.getPropertyNameKey());
		transferProperty(master, identity);
		ITextComponent newOwner = identity.getNameComponent(this);
		if(NEUTRAL_UUID.equals(previous.getUUID()))
			announce(FactionAnnouncement.CLAIMED, identity, previous, newOwner, name);
		else
		{
			ITextComponent oldOwner = previous.getNameComponent(this);
			announce(FactionAnnouncement.LOST, previous, identity, oldOwner, newOwner, name);
			announce(FactionAnnouncement.CONQUERED, identity, previous, newOwner, oldOwner, name);
		}
	}

	private void transferProperty(IOwnableProperty property, OwnerIdentity identity)
	{
		property.setOwnerIdentity(identity);
		if(property instanceof TileEntity)
			((TileEntity)property).markDirty();
		claimChunks(property);
	}

	private void announce(FactionAnnouncement event, OwnerIdentity audience, OwnerIdentity other, Object... args)
	{
		String key = event.key(audience.getLawForm(), other.getLawForm());
		for(UUID member : audience.getMembers())
			notifyMember(member, key, args);
	}

	private void announceBoth(FactionAnnouncement event, OwnerIdentity actor, OwnerIdentity other)
	{
		ITextComponent actorName = actor.getNameComponent(this);
		ITextComponent otherName = other.getNameComponent(this);
		announce(event, actor, other, actorName, otherName);
		if(event==FactionAnnouncement.ENEMY)
			announce(event, other, actor, otherName, actorName);
		else
			announce(event, other, actor, actorName, otherName);
	}

	/**
	 * Commands set a directed relation. Treaties and territorial wars affect both parties.
	 */
	public boolean changeRelation(OwnerIdentity actor, OwnerIdentity other, DiplomaticStatus status, boolean mutual)
	{
		if(isRemote||!setRelation(actor, other, status, mutual))
			return false;
		saveAndSyncIdentity(actor);
		if(mutual)
			saveAndSyncIdentity(other);
		announceBoth(FactionAnnouncement.valueOf(status.name()), actor, other);
		return true;
	}

	private boolean setRelation(OwnerIdentity actor, OwnerIdentity other, DiplomaticStatus status, boolean mutual)
	{
		if(status==null||status==DiplomaticStatus.MEMBER||actor.isInvalid()||other.isInvalid()||actor.equals(other)
				||(actor.getRelationTowards(other)==status&&(!mutual||other.getRelationTowards(actor)==status)))
			return false;
		actor.setRelation(other, status);
		if(mutual)
			other.setRelation(actor, status);
		return true;
	}

	public void proposeAgreement(OwnerIdentity from, OwnerIdentity to, DiplomaticAgreement proposal)
	{
		if(isRemote||from.isInvalid()||to.isInvalid()||from.equals(to)||!proposal.isPending()
				||!from.getUUID().equals(proposal.getSourceFaction())||!to.getUUID().equals(proposal.getTargetFaction())
				||(proposal.getType()!=DiplomaticAction.SEND_OFFER&&proposal.getType()!=DiplomaticAction.SEND_ULTIMATUM))
			return;
		for(DiplomaticAgreement.ITerm term : proposal.getTerms())
			if(term instanceof RelationTerm)
			{
				DiplomaticStatus relation = ((RelationTerm)term).getRelation();
				if(relation!=DiplomaticStatus.ALLIED&&relation!=DiplomaticStatus.NEUTRAL)
					return;
			}
		from.addGrantorAgreement(proposal);
		to.addTargetAgreement(proposal);
		saveAndSyncIdentity(from);
		saveAndSyncIdentity(to);
		if(proposal.getTerms().size()==1&&proposal.getTerms().get(0) instanceof RelationTerm)
		{
			DiplomaticStatus relation = ((RelationTerm)proposal.getTerms().get(0)).getRelation();
			String key = proposal.getType()==DiplomaticAction.SEND_ULTIMATUM?"ultimatum": "offer";
			ITextComponent sender = from.getNameComponent(this);
			for(UUID member : to.getMembers())
				notifyMember(member, key+"."+relation.getName(), sender, proposal.getId().toString());
		}
	}

	public void acceptAgreement(OwnerIdentity target, DiplomaticAgreement proposal)
	{
		decideAgreement(target, proposal, true);
	}

	public void rejectAgreement(OwnerIdentity target, DiplomaticAgreement proposal)
	{
		decideAgreement(target, proposal, false);
	}

	private void decideAgreement(OwnerIdentity target, DiplomaticAgreement proposal, boolean accept)
	{
		if(isRemote||target.isInvalid()||!proposal.isPending()||!target.getUUID().equals(proposal.getTargetFaction())
				||target.getIncomingProposal(proposal.getSourceFaction())!=proposal)
			return;
		OwnerIdentity source = ownerIdentities.get(proposal.getSourceFaction());
		if(source==null||source.isInvalid()||!source.hasOutgoingProposal(proposal))
			return;
		if(proposal.getExpirationTime()!=-1)
		{
			MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
			if(server==null||proposal.isExpired(server.getEntityWorld().getTotalWorldTime()))
				return;
		}

		source.clearProposal(proposal);
		target.clearProposal(proposal);
		boolean ultimatum = proposal.getType()==DiplomaticAction.SEND_ULTIMATUM;
		if(accept)
		{
			proposal.accept();
			source.addGrantorAgreement(proposal);
			target.addTargetAgreement(proposal);
			for(UUID propId : proposal.getTransferredProperties())
			{
				IOwnableProperty property = getPropertyByUUID(propId);
				IOwnableProperty master = property==null?null: property.master();
				if(master!=null&&master.isValid()&&target.equals(master.getOwnerIdentity()))
					transferProperty(master, source);
			}
			announceBoth(ultimatum?FactionAnnouncement.CONCEDED: FactionAnnouncement.ACCEPTED, target, source);
			DiplomaticStatus relation = proposal.getActiveRelationChange();
			if(setRelation(target, source, relation, true))
				announceBoth(FactionAnnouncement.valueOf(relation.name()), target, source);
		}
		else
		{
			proposal.reject();
			if(!ultimatum)
				announceBoth(FactionAnnouncement.REJECTED, target, source);
			else if(setRelation(target, source, DiplomaticStatus.ENEMY, true))
				announceBoth(FactionAnnouncement.ULTIMATUM_WAR, target, source);
			else
				announceBoth(FactionAnnouncement.DEFIED, target, source);
		}
		saveAndSyncIdentity(source);
		saveAndSyncIdentity(target);
	}

	public OwnerIdentity merge(OwnerIdentity a, OwnerIdentity b)
	{
		//Merge two identities
		MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
		long foundingDate = server==null?Math.max(a.getFoundingDate(), b.getFoundingDate()): server.getEntityWorld().getTotalWorldTime();
		OwnerIdentity merged = new OwnerIdentity(a, b, foundingDate);
		ownerIdentities.remove(a.getUUID());
		ownerIdentities.remove(b.getUUID());
		ownerIdentities.put(merged.getUUID(), merged);
		removeScoreboardTeam(a);
		removeScoreboardTeam(b);
		syncScoreboardTeam(merged);

		//Save and update clients
		IISaveData.setDirty();
		IIPacketHandler.sendToAllClients(MessageDiplomacySync.removeIdentityMessage(a));
		IIPacketHandler.sendToAllClients(MessageDiplomacySync.removeIdentityMessage(b));
		IIPacketHandler.sendToAllClients(MessageDiplomacySync.updateIdentityMessage(merged));
		return merged;
	}

	public OwnerIdentity[] split(OwnerIdentity identity, EntityLivingBase... between)
	{
		//Save and update clients
		saveAndSyncIdentity(identity);
		return new OwnerIdentity[]{identity};
	}

	//--- Player Invitation ---//

	public void notifyMember(UUID member, String message, Object... args)
	{
		MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
		if(isRemote||server==null)
			return;
		EntityPlayer player = server.getPlayerList().getPlayerByUUID(member);
		if(player!=null)
			player.sendMessage(new TextComponentTranslation(IIReference.INFO_KEY+"diplomacy."+message, args));
	}

	public void notifyRoleChange(OwnerIdentity faction, UUID member)
	{
		PermissionRole role = faction.getRoleOf(member);
		if(role!=null)
			notifyMember(member, "role_changed", faction.getNameComponent(this), new TextComponentTranslation(role.getFullLocaleKey()));
	}

	public void changeLawForm(OwnerIdentity faction, LawForm form)
	{
		if(isRemote||form==faction.getLawForm())
			return;
		Map<UUID, String> previous = new HashMap<>(faction.getMemberRolesMap());
		faction.withLawForm(form);
		faction.getMemberRolesMap().forEach((member, role) -> {
			if(!role.equals(previous.get(member)))
				notifyRoleChange(faction, member);
		});
		saveAndSyncIdentity(faction);
	}

	public void invitePlayer(OwnerIdentity faction, UUID member)
	{
		if(isRemote||faction.isMember(member)||faction.isInvited(member))
			return;
		faction.invitePlayer(member);
		saveAndSyncIdentity(faction);
		notifyMember(member, "invited", faction.getNameComponent(this), faction.getStringUUID());
	}

	public List<OwnerIdentity> getPendingInvitationIdentitiesForPlayer(UUID playerUUID)
	{
		return getActivePlayerIdentities().stream()
				.filter(identity -> identity.isInvited(playerUUID))
				.collect(Collectors.toList());
	}

	public Set<UUID> getPendingInvitationsForFaction(UUID factionUUID)
	{
		OwnerIdentity faction = getIdentityByUUID(factionUUID);
		return faction!=NEUTRAL?faction.getInvitedPlayers(): Collections.emptySet();
	}

	/**
	 * Moves an invited player to the target faction and transfers a closed faction's properties.
	 */
	public boolean acceptInvitation(OwnerIdentity identity, UUID playerUUID)
	{
		if(isRemote||identity.isInvalid()||NEUTRAL_UUID.equals(identity.getUUID())
				||GLOBAL_ENEMY_UUID.equals(identity.getUUID())||!identity.isInvited(playerUUID))
			return false;

		if(identity.isMember(playerUUID))
		{
			identity.removeInvitation(playerUUID);
			saveAndSyncIdentity(identity);
			return true;
		}
		if(!identity.getAvailableRoles().containsKey(identity.getStartingMemberRole()))
			return false;

		OwnerIdentity previous = findPlayerIdentity(playerUUID);

		//Add the new membership before removing the old membership.
		identity.withMember(playerUUID, identity.getStartingMemberRole());
		if(!identity.isMember(playerUUID))
			return false;
		if(previous!=null&&previous.getMembers().size()==1)
		{
			Set<IOwnableProperty> transferred = new HashSet<>();
			for(IOwnableProperty property : new ArrayList<>(properties.values()))
			{
				IOwnableProperty master = property.master();
				if(master!=null&&previous.equals(master.getOwnerIdentity()))
					transferred.add(master);
			}
			for(IOwnableProperty master : transferred)
				try
				{
					master.setOwnerIdentity(identity);
				} catch(RuntimeException exception)
				{
					IILogger.error("Failed to transfer property %s from faction %s to faction %s.",
							master.getUUID(), previous.getUUID(), identity.getUUID());
				}
			previous.disband();
			removeIdentity(previous.getUUID());
			//Refresh claims after the empty identity is invalidated.
			for(IOwnableProperty master : transferred)
				if(identity.equals(master.getOwnerIdentity()))
					try
					{
						claimChunks(master);
					} catch(RuntimeException exception)
					{
						IILogger.error("Failed to refresh claims for transferred property %s.", master.getUUID());
					}
		}
		else if(previous!=null)
		{
			previous.removeMember(playerUUID, successor -> notifyRoleChange(previous, successor));
			saveAndSyncIdentity(previous);
		}

		identity.removeInvitation(playerUUID);
		saveAndSyncIdentity(identity);
		return true;
	}

	public boolean denyInvitation(OwnerIdentity identity, UUID playerUUID)
	{
		if(isRemote||NEUTRAL_UUID.equals(identity.getUUID())||GLOBAL_ENEMY_UUID.equals(identity.getUUID())
				||identity.isInvalid()||!identity.isInvited(playerUUID))
			return false;
		identity.removeInvitation(playerUUID);
		saveAndSyncIdentity(identity);
		return true;
	}

	//--- Vanilla Scoreboard ---//

	private static String scoreboardTeamId(UUID id)
	{
		//A base 36 unsigned long needs at most 13 of the 16 characters available.
		long value = 31*id.getMostSignificantBits()+id.getLeastSignificantBits();
		return "ii_"+Long.toUnsignedString(value, 36);
	}

	private ScorePlayerTeam getScoreboardTeam(OwnerIdentity faction)
	{
		String key = scoreboardTeamId(faction.getUUID());
		ScorePlayerTeam team = scoreboard.getTeamNames().contains(key)?scoreboard.getTeam(key): scoreboard.createTeam(key);
		String name = faction.getDisplayName();
		if(name.length() > 32)
			name = name.substring(0, 32);
		if(!name.equals(team.getDisplayName()))
			team.setDisplayName(name);
		if(Factions.syncScoreboardTeamColors)
		{
			IIColor color = faction.getColor();
			teamColors.put(faction.getUUID(), color);
			TextFormatting formatting = color.getTextFormatting();
			TextFormatting previous = team.getColor();
			if(previous!=formatting)
			{
				team.setColor(formatting);
				//Vanilla uses the prefix for name colors. Preserve custom team text.
				if(team.getPrefix().isEmpty()||team.getPrefix().equals(previous.toString()))
				{
					team.setPrefix(formatting.toString());
					if(team.getSuffix().isEmpty())
						team.setSuffix(TextFormatting.RESET.toString());
				}
				else
					//setColor alone does not publish the change or mark the scoreboard dirty.
					scoreboard.broadcastTeamInfoUpdate(team);
			}
		}
		return team;
	}

	private void syncAllScoreboardTeams()
	{
		if(scoreboard==null)
			return;
		teamRosters.clear();
		teamColors.clear();
		entityFactions.clear();
		for(OwnerIdentity faction : ownerIdentities.values())
			syncScoreboardTeam(faction);
	}

	void syncScoreboardTeam(OwnerIdentity faction)
	{
		UUID id = faction.getUUID();
		if(scoreboard==null||NEUTRAL_UUID.equals(id)||GLOBAL_ENEMY_UUID.equals(id))
			return;
		if(faction.isInvalid()||!faction.hasAnyPlayers())
		{
			removeScoreboardTeam(faction);
			return;
		}

		Set<UUID> members = faction.getMembers();
		Set<UUID> previous = teamRosters.get(id);
		boolean rosterChanged = !members.equals(previous);
		if(!rosterChanged&&(!Factions.syncScoreboardTeamColors||faction.getColor().equals(teamColors.get(id))))
			return;

		ScorePlayerTeam team = getScoreboardTeam(faction);
		if(!rosterChanged)
			return;
		Set<String> stale = new HashSet<>();
		if(previous==null)
			stale.addAll(team.getMembershipCollection());
		else
			for(UUID member : previous)
				if(!members.contains(member))
				{
					entityFactions.remove(member, faction);
					PlayerInfo info = playerInfos.get(member);
					stale.add(info==null?member.toString(): info.name);
				}

		for(UUID member : members)
		{
			PlayerInfo info = playerInfos.get(member);
			if(info==null)
				entityFactions.put(member, faction);
			String entry = info==null?member.toString(): info.name;
			stale.remove(entry);
			if(scoreboard.getPlayersTeam(entry)!=team)
				scoreboard.addPlayerToTeam(entry, team.getName());
		}
		for(String entry : stale)
			if(scoreboard.getPlayersTeam(entry)==team)
				scoreboard.removePlayerFromTeam(entry, team);
		teamRosters.put(id, new HashSet<>(members));
	}

	private void removeScoreboardTeam(OwnerIdentity faction)
	{
		Set<UUID> members = teamRosters.remove(faction.getUUID());
		teamColors.remove(faction.getUUID());
		if(members==null)
			return;
		for(UUID member : members)
			entityFactions.remove(member, faction);
		String key = scoreboardTeamId(faction.getUUID());
		if(scoreboard.getTeamNames().contains(key))
			scoreboard.removeTeam(scoreboard.getTeam(key));
	}

	void syncScoreboardMember(OwnerIdentity faction, String entry, @Nullable String previous)
	{
		if(scoreboard==null||!teamRosters.containsKey(faction.getUUID()))
			return;
		ScorePlayerTeam team = getScoreboardTeam(faction);
		if(previous!=null&&!previous.equals(entry)&&scoreboard.getPlayersTeam(previous)==team)
			scoreboard.removePlayerFromTeam(previous, team);
		if(scoreboard.getPlayersTeam(entry)!=team)
			scoreboard.addPlayerToTeam(entry, team.getName());
	}

	//--- Server Sync Methods ---//

	public void saveAndSyncIdentity(OwnerIdentity identity)
	{
		if(isRemote)
			return;
		syncScoreboardTeam(identity);
		IISaveData.setDirty();
		IIPacketHandler.sendToAllClients(MessageDiplomacySync.updateIdentityMessage(identity));
	}

	//--- Client Sync Methods ---//

	public void removeIdentity(UUID uuid)
	{
		if(uuid==NEUTRAL_UUID||uuid==GLOBAL_ENEMY_UUID)
			return;
		OwnerIdentity removed = ownerIdentities.remove(uuid);
		if(removed!=null)
		{
			removeScoreboardTeam(removed);
			//Release all tickets of properties owned by this identity
			for(IOwnableProperty prop : properties.values())
				if(removed.equals(prop.getOwnerIdentity()))
					releaseChunkLoading(prop);
			//Also release any pending ticket linked to this identity? Not needed, pending will be cleaned later.
			if(!isRemote)
				IIPacketHandler.sendToAllClients(MessageDiplomacySync.removeIdentityMessage(removed));
		}
	}

	public void updateIdentity(UUID uuid, EasyNBT tagCompound)
	{
		if(!isRemote)
			return;
		OwnerIdentity identity = getIdentityByUUID(uuid);
		if(identity!=NEUTRAL)
			identity.deserializeNBT(tagCompound.unwrap());
		else
		{
			OwnerIdentity updated = new OwnerIdentity(tagCompound);
			ownerIdentities.put(uuid, updated);
		}
	}

	//--- Player Utils ---//

	public PlayerInfo getPlayerInfo(@Nonnull EntityPlayer player)
	{
		return getPlayerInfo(player.getUniqueID());
	}

	public PlayerInfo getPlayerInfo(@Nonnull UUID uuid)
	{
		return playerInfos.getOrDefault(uuid, DEFAULT_PLAYER_INFO);
	}

	public void updatePlayerInfo(PlayerInfo playerInfo)
	{
		playerInfos.put(playerInfo.uuid, playerInfo);
	}

	/**
	 * Holds resolved player information.
	 */
	public static class PlayerInfo implements INBTSerializable<NBTTagCompound>
	{
		private UUID uuid;
		private String name;
		private ResourceLocation skinLocation = null;

		private PlayerInfo(UUID uuid, String name)
		{
			this.uuid = uuid;
			this.name = name;
		}

		public PlayerInfo(EntityLivingBase player)
		{
			this(player.getUniqueID(), player.getName());
		}

		public PlayerInfo(NBTTagCompound tagCompound)
		{
			deserializeNBT(tagCompound);
		}

		public String getName()
		{
			return name;
		}

		@SideOnly(Side.CLIENT)
		public ResourceLocation getSkin()
		{
			if(skinLocation!=null)
				return skinLocation;

			NetHandlerPlayClient connection = ClientUtils.mc().getConnection();
			if(connection!=null)
			{
				NetworkPlayerInfo networkplayerinfo = connection.getPlayerInfo(uuid);
				//noinspection ConstantValue
				if(networkplayerinfo!=null)
					return skinLocation = networkplayerinfo.getLocationSkin();
			}

			return skinLocation = DefaultPlayerSkin.getDefaultSkinLegacy();
		}

		@Override
		public NBTTagCompound serializeNBT()
		{
			return EasyNBT.newNBT()
					.withUUID("uuid", uuid)
					.withString("name", name)
					.unwrap();
		}

		@Override
		public void deserializeNBT(NBTTagCompound nbt)
		{
			EasyNBT enbt = EasyNBT.wrapNBT(nbt);
			uuid = enbt.getUUID("uuid");
			name = enbt.getString("name");
		}
	}

	//--- Event Subscriber ---//

	@SubscribeEvent
	public void onWorldLoad(Load event)
	{
		if(isRemote&&event.getWorld().isRemote)
			init();
		else if(!isRemote&&!event.getWorld().isRemote&&event.getWorld().provider.getDimension()==0
				&&Factions.enableFactions&&Factions.syncScoreboardTeams)
		{
			scoreboard = event.getWorld().getScoreboard();
			if(diplomacyInitialized)
				syncAllScoreboardTeams();
		}
	}

	@SubscribeEvent
	public void onEntityJoinWorld(EntityJoinWorldEvent event)
	{
		if(scoreboard==null||event.getWorld().isRemote||!(event.getEntity() instanceof EntityLivingBase entity)
				||entity instanceof EntityPlayer)
			return;
		OwnerIdentity faction = entity instanceof EntityTactileLivingBase tactile?
				tactile.getOwnerIdentity(): entityFactions.get(entity.getUniqueID());
		if(faction!=null)
			syncScoreboardMember(faction, entity.getCachedUniqueIdString(), null);
	}

	@SubscribeEvent
	public void onWorldUnload(Unload event)
	{
		if(!isRemote)
			propertyClaims.keySet().removeIf(property -> property.getIIWorld()==event.getWorld());
		if(isRemote&&event.getWorld().isRemote)
			cleanup();
	}

	@SubscribeEvent
	public void onWorldTick(WorldTickEvent event)
	{
		if(!isRemote&&!event.world.isRemote&&event.phase==Phase.END)
		{
			updatePropertyClaims(event.world);
			update(event.world);
		}
	}

	@SubscribeEvent
	@SideOnly(Side.CLIENT)
	public void onTickClientTick(ClientTickEvent event)
	{
		if(isRemote&&ClientUtils.mc().world!=null)
			update(ClientUtils.mc().world);
	}


	@SubscribeEvent
	public void onPlayerLoggedIn(PlayerLoggedInEvent event)
	{
		if(isRemote)
			return;

		PlayerInfo playerInfo = new PlayerInfo(event.player);
		PlayerInfo previous = playerInfos.put(playerInfo.uuid, playerInfo);
		IIPacketHandler.sendToAllClients(MessageDiplomacySync.syncPlayerInfo(playerInfo));

		OwnerIdentity faction = getOwnerIdentityForEntity(event.player);
		if(scoreboard!=null)
		{
			if(previous==null||!previous.name.equals(playerInfo.name))
				IISaveData.setDirty();
			entityFactions.remove(playerInfo.uuid);
			syncScoreboardMember(faction, playerInfo.name, previous==null?playerInfo.uuid.toString(): previous.name);
		}
	}

	@SubscribeEvent
	public void onLivingUpdate(LivingUpdateEvent event)
	{
		EntityLivingBase living = event.getEntityLiving();
		if(isRemote||living.world.isRemote||!diplomacyInitialized)
			return;
		if(!(living instanceof EntityPlayer))
			return;

		//Apply faction chunk status effects
		Chunk chunk = living.world.getChunkFromBlockCoords(living.getPosition());
		if(chunk.hasCapability(CapabilityChunkOwnership.CHUNK_OWNERSHIP_CAP, null))
		{
			IChunkOwnership cap = chunk.getCapability(CapabilityChunkOwnership.CHUNK_OWNERSHIP_CAP, null);
			assert cap!=null;
			switch(cap.getOwner().getRelationTowards(living))
			{
				case ENEMY:
					living.addPotionEffect(new PotionEffect(IIPotions.enemySoil, 40, 0, false, false));
					break;
				case MEMBER:
				case ALLIED:
					living.addPotionEffect(new PotionEffect(IIPotions.homeland, 40, 0, false, false));
					break;
				default:
					break;
			}
		}
	}


	@SubscribeEvent(priority = EventPriority.HIGH)
	public void onItemUse(RightClickBlock event)
	{
		if(event.getWorld().isRemote!=isRemote)
			return;
		TileEntity tile = event.getWorld().getTileEntity(event.getPos());
		if(tile instanceof IOwnableProperty&&IIItemUtils.isBattleStandard(event.getItemStack())&&Factions.enableFactions)
		{
			event.setUseBlock(Result.DENY);
			return;
		}
		EntityLivingBase living = event.getEntityLiving();
		//Prevent accessing GUI
		if(Factions.preventContainerAccess&&tile instanceof IGuiTile)
		{
			TileEntity master = ((IGuiTile)tile).getGuiMaster();
			if(master!=null)
			{
				//The property itself has an owner, check it
				OwnerIdentity owner = null;
				if(master instanceof IOwnableProperty)
					owner = ((IOwnableProperty)master).getOwnerIdentity();
				else
				{
					//Check for the chunk the property is on
					IChunkOwnership ownership = getPositionOwnership(master.getWorld(), master.getPos());
					if(ownership!=null)
						owner = ownership.getOwner();
				}
				if(owner==null)
					owner = NEUTRAL;

				//Deny container access when on an enemy chunk
				if(!owner.isPermitted(living, PermissionCategory.CONTAINER_ACCESS))
				{
					TextComponentTranslation text = new TextComponentTranslation(IIReference.INFO_KEY+"diplomacy.ownership.container_cannot_open");
					text.getStyle().setColor(TextFormatting.RED);

					event.getEntityPlayer().sendStatusMessage(text, true);
					event.setResult(Result.DENY);
					event.setCanceled(true);
				}
			}
		}
	}

}
