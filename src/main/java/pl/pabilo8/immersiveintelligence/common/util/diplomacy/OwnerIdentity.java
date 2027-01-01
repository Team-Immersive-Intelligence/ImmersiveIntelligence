package pl.pabilo8.immersiveintelligence.common.util.diplomacy;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.world.World;
import net.minecraftforge.common.util.INBTSerializable;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;
import pl.pabilo8.immersiveintelligence.common.network.messages.MessageDiplomacySync;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.agreement.term.DiplomaticAgreement;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.PermissionCategory;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.PermissionRole;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Represents the identity of an owner (single or group of owners) of a tile entity or entity.
 * <p>
 * Members are stored by UUID and assigned a {@link PermissionRole}. Ownership is determined
 * solely by the role's {@link PermissionRole#isOwner()} flag – there is no separate owner list.
 * </p>
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @ii-approved 0.3.1
 * @updated 30.12.2026
 * @since 03.09.2025
 */
public class OwnerIdentity implements INBTSerializable<NBTTagCompound>
{
	private final UUID uuid;
	private String displayName;
	private final Map<UUID, String> memberRoles = new HashMap<>();
	private final Map<String, PermissionRole> availableRoles = new LinkedHashMap<>();
	private final Map<UUID, DiplomaticStatus> relations = new HashMap<>();
	private String startingMemberRole = LawForm.DEFAULT.getStartingRole();
	private LawForm lawForm = LawForm.DEFAULT;
	private IIColor color = IIColor.ALPHA;
	private ItemStack banner = new ItemStack(Items.BANNER);
	/**
	 * Total world time at which this identity was founded; legacy identities use tick zero.
	 */
	private long foundingDate;
	private boolean invalid;

	//--- Diplomacy (agreements) ---//
	private final Map<UUID, DiplomaticAgreement> activeAgreementsAsGrantor = new HashMap<>();
	private final Map<UUID, DiplomaticAgreement> activeAgreementsAsTarget = new HashMap<>();
	private final Map<UUID, DiplomaticAgreement> pendingOutgoingProposals = new HashMap<>();
	private final Map<UUID, DiplomaticAgreement> pendingIncomingProposals = new HashMap<>();

	//--- Invitations ---//
	private final Set<UUID> invitedPlayers = new HashSet<>();

	//--- Constructors ---//
	protected OwnerIdentity(@Nonnull UUID uuid)
	{
		this(uuid, "placeholder", 0);
	}

	@Nullable
	public DiplomaticAgreement getIncomingProposal(UUID source)
	{
		return pendingIncomingProposals.get(source);
	}

	@Nullable
	public DiplomaticAgreement getProposalById(String id)
	{
		for(DiplomaticAgreement proposal : pendingIncomingProposals.values())
			if(proposal.getId().toString().equalsIgnoreCase(id))
				return proposal;
		return null;
	}

	boolean hasOutgoingProposal(DiplomaticAgreement proposal)
	{
		DiplomaticAgreement pending = pendingOutgoingProposals.get(proposal.getTargetFaction());
		return pending!=null&&pending.getId().equals(proposal.getId());
	}

	void clearProposal(DiplomaticAgreement proposal)
	{
		pendingOutgoingProposals.remove(proposal.getTargetFaction());
		pendingIncomingProposals.remove(proposal.getSourceFaction());
	}

	protected OwnerIdentity(@Nonnull UUID uuid, @Nonnull String displayName)
	{
		this(uuid, displayName, 0);
	}

	protected OwnerIdentity(@Nonnull UUID uuid, @Nonnull String displayName, long foundingDate)
	{
		this.uuid = uuid;
		this.displayName = displayName;
		this.foundingDate = Math.max(0, foundingDate);
		this.invalid = true;
		initAvailableRoles();
	}

	public OwnerIdentity(EntityLivingBase player)
	{
		this(UUID.randomUUID(), player.getName(), player.world.getTotalWorldTime());
		this.withMember(player.getUniqueID(), LawForm.DEFAULT.getOwnerRole());
		this.color = IIColor.fromHSV(player.getRNG().nextFloat(), 0.35f, 0.85f);
		this.banner = new ItemStack(Items.BANNER, 1, color.getDyeColor().getMetadata());
	}

	public OwnerIdentity(OwnerIdentity a, OwnerIdentity b)
	{
		this(a, b, Math.max(a.foundingDate, b.foundingDate));
	}

	public OwnerIdentity(OwnerIdentity a, OwnerIdentity b, long foundingDate)
	{
		this(UUID.randomUUID(), a.getDisplayName()+"-"+b.getDisplayName(), foundingDate);
		this.invalid = false;
		//Mix colors and make a banner
		this.color = a.color.mixedWith(b.color, 0.5f);
		this.banner = new ItemStack(Items.BANNER, 1, color.getDyeColor().getMetadata());
		initAvailableRoles();

		//Merge members
		for(UUID uuid : a.memberRoles.keySet())
			this.memberRoles.put(uuid, getStartingMemberRole());
		for(UUID uuid : b.memberRoles.keySet())
			this.memberRoles.put(uuid, getStartingMemberRole());
		a.invalid = true;
		b.invalid = true;
	}

	public OwnerIdentity(EasyNBT tag)
	{
		UUID loadedUUID = tag.getUUID("uuid");
		if(this.invalid = tag.getBoolean("invalid")||loadedUUID==null)
		{
			this.uuid = loadedUUID==null?UUID.randomUUID(): loadedUUID;
			this.displayName = "invalid";
			this.foundingDate = Math.max(0, tag.getLong("foundingDate"));
			initAvailableRoles();
		}
		else
		{
			this.uuid = loadedUUID;
			this.displayName = tag.getString("displayName");
			deserializeNBT(tag.unwrap());
		}
	}

	private void initAvailableRoles()
	{
		this.availableRoles.clear();
		for(PermissionRole role : lawForm.getDefaultRoles())
			this.availableRoles.put(role.getId(), new PermissionRole(role));
		this.startingMemberRole = lawForm.getStartingRole();
	}

	//--- Builder-style setters ---//

	public OwnerIdentity withDisplayName(String displayName)
	{
		this.displayName = displayName;
		return this;
	}

	public OwnerIdentity withStartingMemberRole(String startingMemberRole)
	{
		this.startingMemberRole = startingMemberRole;
		return this;
	}

	/**
	 * Adds a member with the given role. If the member is already present, updates their role.
	 *
	 * @param uuid   player UUID
	 * @param roleId id of the role (must exist in availableRoles)
	 */
	public OwnerIdentity withMember(UUID uuid, String roleId)
	{
		if(availableRoles.containsKey(roleId))
		{
			memberRoles.put(uuid, roleId);
			invalid = false;
		}
		return this;
	}

	public OwnerIdentity removeMember(UUID uuid)
	{
		return removeMember(uuid, member -> {
		});
	}

	OwnerIdentity removeMember(UUID uuid, Consumer<UUID> onPromotion)
	{
		boolean wasOwner = isOwner(uuid);
		if(memberRoles.remove(uuid)==null)
			return this;
		if(memberRoles.isEmpty())
		{
			disband();
			IIPacketHandler.sendToAllClients(MessageDiplomacySync.removeIdentityMessage(this));
		}
		else if(wasOwner&&memberRoles.keySet().stream().noneMatch(this::isOwner))
		{
			//The law form lists senior roles first. Use the UUID to resolve equal ranks.
			Map<String, Integer> ranks = new HashMap<>();
			for(String role : availableRoles.keySet())
				ranks.put(role, ranks.size());
			UUID successor = Collections.min(memberRoles.keySet(), Comparator
					.<UUID>comparingInt(member -> ranks.getOrDefault(memberRoles.get(member), Integer.MAX_VALUE))
					.thenComparing(Comparator.naturalOrder()));
			withMember(successor, lawForm.getOwnerRole());
			onPromotion.accept(successor);
		}
		return this;
	}

	void disband()
	{
		this.invalid = true;
		this.displayName = "invalid";

		this.memberRoles.clear();
		this.availableRoles.clear();
		this.relations.clear();
		this.activeAgreementsAsGrantor.clear();
		this.activeAgreementsAsTarget.clear();
		this.pendingOutgoingProposals.clear();
		this.pendingIncomingProposals.clear();
		this.invitedPlayers.clear();
	}

	boolean removeMemberForIntegrityCheck(UUID uuid)
	{
		return memberRoles.remove(uuid)!=null;
	}

	/**
	 * Changes the law form and assigns its owner or starting role to each member.
	 */
	public OwnerIdentity withLawForm(LawForm lawForm)
	{
		if(this.lawForm==lawForm)
			return this;
		Set<UUID> owners = new HashSet<>();
		for(UUID member : memberRoles.keySet())
			if(isOwner(member))
				owners.add(member);
		this.lawForm = lawForm;
		initAvailableRoles();
		memberRoles.replaceAll((member, role) -> owners.contains(member)?lawForm.getOwnerRole(): startingMemberRole);
		return this;
	}

	public OwnerIdentity withColor(IIColor color)
	{
		this.color = color;
		return this;
	}

	public OwnerIdentity withBanner(@Nonnull ItemStack banner)
	{
		if(banner.getItem() instanceof ItemBanner)
			this.banner = banner;
		return this;
	}

	//--- Getters ---//

	public String getStringUUID()
	{
		return uuid.toString();
	}

	public UUID getUUID()
	{
		return uuid;
	}

	public String getDisplayName()
	{
		return displayName;
	}

	/**
	 * Formats the faction name for chat. Resolve owners on the side that sends the message.
	 */
	public ITextComponent getNameComponent(DiplomacyHandler diplomacy)
	{
		String owners = memberRoles.keySet().stream()
				.filter(this::isOwner)
				.map(diplomacy::getPlayerInfo)
				.filter(info -> info!=DiplomacyHandler.DEFAULT_PLAYER_INFO)
				.map(DiplomacyHandler.PlayerInfo::getName)
				.sorted(String.CASE_INSENSITIVE_ORDER)
				.collect(Collectors.joining(", "));
		ITextComponent tooltip = owners.isEmpty()?
				new TextComponentTranslation(IIReference.INFO_KEY+"diplomacy.owner_unknown"):
				new TextComponentTranslation(IIReference.INFO_KEY+"diplomacy.faction_owner", owners);
		if(lawForm!=LawForm.DEFAULT)
			tooltip.appendText("\n").appendSibling(new TextComponentTranslation(
					IIReference.DESCRIPTION_KEY+"diplomacy.law_form."+lawForm.getName()));

		return new TextComponentString("["+displayName+"]").setStyle(new Style()
				.setColor(color.getTextFormatting())
				.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, tooltip)));
	}

	public long getFoundingDate()
	{
		return foundingDate;
	}

	public Map<UUID, String> getMemberRolesMap()
	{
		return Collections.unmodifiableMap(memberRoles);
	}

	public Set<UUID> getMembers()
	{
		return Collections.unmodifiableSet(memberRoles.keySet());
	}

	public boolean isMember(UUID uuid)
	{
		return memberRoles.containsKey(uuid);
	}

	public String getStartingMemberRole()
	{
		return startingMemberRole;
	}

	public ItemStack getBanner()
	{
		return banner;
	}

	public IIColor getColor()
	{
		return color;
	}

	public LawForm getLawForm()
	{
		return lawForm;
	}

	public boolean isInvalid()
	{
		return invalid;
	}

	public boolean hasAnyPlayers()
	{
		return !memberRoles.isEmpty();
	}

	//--- Role access ---//

	@Nullable
	public PermissionRole getRoleOf(UUID playerUUID)
	{
		String roleId = memberRoles.get(playerUUID);
		return roleId!=null?availableRoles.get(roleId): null;
	}

	public Map<String, PermissionRole> getAvailableRoles()
	{
		return Collections.unmodifiableMap(availableRoles);
	}

	/**
	 * Returns true if the player holds a role marked as owner.
	 */
	public boolean isOwner(UUID playerUUID)
	{
		PermissionRole role = getRoleOf(playerUUID);
		return role!=null&&role.isOwner();
	}

	//--- Permission check (role‑based) ---//

	/**
	 * Permission logic:
	 * <ol>
	 *   <li>Always allow actions done to the neutral faction and ones not requiring any permission.</li>
	 *   <li>If the entity is an owner (role.isOwner() == true) → allow everything.</li>
	 *   <li>If the entity is a member and their role explicitly allows the category → allow.</li>
	 *   <li>If this faction has granted the category to the entity's faction via an active agreement → allow.</li>
	 *   <li>Otherwise deny.</li>
	 * </ol>
	 */
	public boolean isPermitted(@Nonnull EntityLivingBase entity, @Nullable PermissionCategory category)
	{
		if(category==null||DiplomacyHandler.NEUTRAL_UUID.equals(uuid))
			return true;

		PermissionRole role = getRoleOf(entity.getUniqueID());
		if(role!=null)
			return role.isOwner()||role.isAllowed(category);
		if(activeAgreementsAsGrantor.isEmpty())
			return false;

		OwnerIdentity otherIdentity = DiplomacyHandler.getInstance(entity.world.isRemote).getOwnerIdentityForEntity(entity);
		if(otherIdentity==null)
			return false;
		DiplomaticAgreement grantorAgreement = activeAgreementsAsGrantor.get(otherIdentity.getUUID());
		return grantorAgreement!=null&&grantorAgreement.getGrantedPermissions().getOrDefault(category, false);
	}

	//--- Agreement management ---//

	public void addGrantorAgreement(DiplomaticAgreement agreement)
	{
		if(agreement.isActive())
			activeAgreementsAsGrantor.put(agreement.getTargetFaction(), agreement);
		else
			pendingOutgoingProposals.put(agreement.getTargetFaction(), agreement);
	}

	public void addTargetAgreement(DiplomaticAgreement agreement)
	{
		if(agreement.isActive())
			activeAgreementsAsTarget.put(agreement.getSourceFaction(), agreement);
		else
			pendingIncomingProposals.put(agreement.getSourceFaction(), agreement);
	}

	public void removeAgreement(DiplomaticAgreement agreement)
	{
		activeAgreementsAsGrantor.remove(agreement.getTargetFaction());
		activeAgreementsAsTarget.remove(agreement.getSourceFaction());
		pendingOutgoingProposals.remove(agreement.getTargetFaction());
		pendingIncomingProposals.remove(agreement.getSourceFaction());
	}

	//--- Invitations (for external players) ---//
	public void invitePlayer(UUID playerUUID)
	{
		invitedPlayers.add(playerUUID);
	}

	public boolean isInvited(UUID playerUUID)
	{
		return invitedPlayers.contains(playerUUID);
	}

	public void removeInvitation(UUID playerUUID)
	{
		invitedPlayers.remove(playerUUID);
	}

	public Set<UUID> getInvitedPlayers()
	{
		return Collections.unmodifiableSet(invitedPlayers);
	}

	//--- Relations ---//
	public boolean isMember(EntityLivingBase entityLivingBase)
	{
		return isMember(entityLivingBase.getUniqueID());
	}

	public boolean isHostile(@Nonnull EntityLivingBase entity)
	{
		if(entity instanceof EntityMob)
			return !getRelationTowards(entity).atLeast(DiplomaticStatus.ALLIED);
		return getRelationTowards(entity)==DiplomaticStatus.ENEMY;
	}

	public boolean isAllied(@Nonnull EntityLivingBase entity)
	{
		return getRelationTowards(entity).atLeast(DiplomaticStatus.ALLIED);
	}

	@Nonnull
	public DiplomaticStatus getRelationTowards(@Nonnull EntityLivingBase entity)
	{
		OwnerIdentity other = DiplomacyHandler.getInstance(entity.world.isRemote).getOwnerIdentityForEntity(entity);
		return getRelationTowards(other);
	}

	@Nonnull
	public DiplomaticStatus getRelationTowards(@Nonnull OwnerIdentity other)
	{
		if(other.getUUID().equals(this.uuid))
			return DiplomaticStatus.MEMBER;
		return relations.getOrDefault(other.getUUID(), DiplomaticStatus.NEUTRAL);
	}

	public void setRelation(OwnerIdentity other, DiplomaticStatus status)
	{
		relations.put(other.getUUID(), status);
	}

	@Nullable
	public EntityLivingBase getFirstResponsibleMember(World world)
	{
		//The so called "Odpowiedzialność zbiorowa"...
		for(UUID uuid : memberRoles.keySet())
		{
			EntityPlayer player = world.getPlayerEntityByUUID(uuid);
			if(player!=null) return player;
		}
		return null;
	}

	//--- NBT ---//

	@Override
	public NBTTagCompound serializeNBT()
	{
		if(invalid)
			return EasyNBT.newNBT()
					.withUUID("uuid", uuid)
					.withString("displayName", displayName)
					.withLong("foundingDate", foundingDate)
					.withBoolean("invalid", true)
					.unwrap();

		EasyNBT rolesTag = EasyNBT.newNBT();
		memberRoles.forEach((uuid, roleId) -> rolesTag.withString(uuid.toString(), roleId));

		EasyNBT availRolesTag = EasyNBT.newNBT();
		availableRoles.forEach((id, role) -> availRolesTag.withTag(id, role.toNBT()));

		EasyNBT relationsTag = EasyNBT.newNBT();
		relations.forEach((otherUuid, status) -> relationsTag.withEnum(otherUuid.toString(), status));

		EasyNBT grantorTag = saveAgreementMap(activeAgreementsAsGrantor);
		EasyNBT targetTag = saveAgreementMap(activeAgreementsAsTarget);
		EasyNBT outTag = saveAgreementMap(pendingOutgoingProposals);
		EasyNBT inTag = saveAgreementMap(pendingIncomingProposals);

		return EasyNBT.newNBT()
				.withUUID("uuid", uuid)
				.withString("displayName", displayName)
				.withLong("foundingDate", foundingDate)
				.withTag("memberRoles", rolesTag)
				.withTag("availableRoles", availRolesTag)
				.withEnum("lawForm", lawForm)
				.withColor("color", color)
				.withItemStack("banner", banner)
				.withTag("relations", relationsTag)
				.withTag("activeGrantorAgreements", grantorTag)
				.withTag("activeTargetAgreements", targetTag)
				.withTag("pendingOutgoing", outTag)
				.withTag("pendingIncoming", inTag)
				.withList("invitedPlayers", playerUUID -> new NBTTagString(playerUUID.toString()), invitedPlayers)
				.unwrap();
	}

	@Override
	public void deserializeNBT(NBTTagCompound nbt)
	{
		EasyNBT enbt = EasyNBT.wrapNBT(nbt);
		memberRoles.clear();
		availableRoles.clear();
		relations.clear();
		activeAgreementsAsGrantor.clear();
		activeAgreementsAsTarget.clear();
		pendingOutgoingProposals.clear();
		pendingIncomingProposals.clear();
		invitedPlayers.clear();
		foundingDate = Math.max(0, enbt.getLong("foundingDate"));

		if(enbt.getBoolean("invalid"))
		{
			invalid = true;
			return;
		}
		invalid = false;

		EasyNBT rolesTag = enbt.getEasyCompound("memberRoles");
		for(String key : rolesTag.asMap().keySet())
		{
			UUID uuid = UUID.fromString(key);
			String roleId = ((NBTTagString)rolesTag.asMap().get(key)).getString();
			memberRoles.put(uuid, roleId);
		}

		lawForm = enbt.getEnum("lawForm", LawForm.class);
		initAvailableRoles();
		EasyNBT availTag = enbt.getEasyCompound("availableRoles");
		for(String roleId : availTag.asMap().keySet())
		{
			PermissionRole role = PermissionRole.fromNBT(availTag.getEasyCompound(roleId));
			availableRoles.put(role.getId(), role);
		}

		color = enbt.getColor("color");
		banner = enbt.getItemStack("banner");
		displayName = enbt.getString("displayName");

		EasyNBT relationsTag = enbt.getEasyCompound("relations");
		for(String key : relationsTag.asMap().keySet())
		{
			UUID otherUuid = UUID.fromString(key);
			DiplomaticStatus status = relationsTag.getEnum(key, DiplomaticStatus.class);
			relations.put(otherUuid, status);
		}

		loadAgreementMap(enbt.getEasyCompound("activeGrantorAgreements"), activeAgreementsAsGrantor);
		loadAgreementMap(enbt.getEasyCompound("activeTargetAgreements"), activeAgreementsAsTarget);
		loadAgreementMap(enbt.getEasyCompound("pendingOutgoing"), pendingOutgoingProposals);
		loadAgreementMap(enbt.getEasyCompound("pendingIncoming"), pendingIncomingProposals);

		enbt.streamList(NBTTagString.class, "invitedPlayers")
				.map(NBTTagString::getString)
				.map(UUID::fromString)
				.forEach(invitedPlayers::add);
	}

	private EasyNBT saveAgreementMap(Map<UUID, DiplomaticAgreement> map)
	{
		EasyNBT tag = EasyNBT.newNBT();
		int i = 0;
		for(DiplomaticAgreement ag : map.values())
			tag.withTag(String.valueOf(i++), ag.toNBT());
		return tag;
	}

	private void loadAgreementMap(EasyNBT tag, Map<UUID, DiplomaticAgreement> target)
	{
		if(tag==null) return;
		for(Object obj : tag.asMap().values())
		{
			NBTTagCompound comp = (NBTTagCompound)obj;
			DiplomaticAgreement ag = new DiplomaticAgreement(EasyNBT.wrapNBT(comp));
			//Use the agreement's source/target UUID to key
			if(ag.getSourceFaction().equals(this.uuid))
				target.put(ag.getTargetFaction(), ag);
			else
				target.put(ag.getSourceFaction(), ag);
		}
	}


	//--- Equals & Hashcode ---//
	@Override
	public boolean equals(@Nullable Object o)
	{
		if(this==o)
			return true;
		if(o==null||getClass()!=o.getClass())
			return false;
		return uuid.equals(((OwnerIdentity)o).uuid);
	}

	@Override
	public int hashCode()
	{
		return uuid.hashCode();
	}

	@Override
	public String toString()
	{
		return "OwnerIdentity:"+displayName+"("+uuid+")";
	}
}
