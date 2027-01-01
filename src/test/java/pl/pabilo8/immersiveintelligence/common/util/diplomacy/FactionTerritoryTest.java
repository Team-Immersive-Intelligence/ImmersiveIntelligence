package pl.pabilo8.immersiveintelligence.common.util.diplomacy;

import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.common.util.FakePlayer;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.client.gui.overlay.GuiOverlayClaimProgress;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Factions;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Emplacement;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Machines.Flagpole;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.emplacement.TileEntityEmplacement;
import pl.pabilo8.immersiveintelligence.common.block.multiblock.metal_multiblock1.tileentity.emplacement.weapon.EmplacementWeapon;
import pl.pabilo8.immersiveintelligence.common.item.tools.ItemIIBattleStandard;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.PermissionCategory;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.PermissionRole;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.IOwnableProperty;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.chunk.chunk.ChunkClaimData;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.chunk.chunk.ChunkOwnership;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;
import pl.pabilo8.immersiveintelligence.test.GameTestWorld;

import java.lang.reflect.Constructor;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Checks property capture and ownership transfers in a vanilla test world.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
class FactionTerritoryTest extends GameTestWorld
{
	private static OwnerIdentity faction()
	{
		return new OwnerIdentity(UUID.randomUUID()).withMember(UUID.randomUUID(), "owner");
	}

	@Test
	void automatedStandardsUseTheCraftingPropertyAndFallBackToNeutral()
	{
		World world = spy(testManager.getWorld(0));
		ChunkProviderServer provider = mock(ChunkProviderServer.class);
		doReturn(provider).when(world).getChunkProvider();
		BlockPos pos = new BlockPos(-3, 64, 18);
		Chunk chunk = new Chunk(world, -1, 1);
		when(provider.getLoadedChunk(-1, 1)).thenReturn(chunk);
		FakePlayer machine = mock(FakePlayer.class);
		when(machine.getPosition()).thenReturn(pos);
		OwnerIdentity owner = faction();
		TileEntity tile = mock(TileEntity.class, withSettings().extraInterfaces(IOwnableProperty.class));
		IOwnableProperty master = mock(IOwnableProperty.class);
		when(((IOwnableProperty)tile).master()).thenReturn(master);
		when(master.isValid()).thenReturn(true);
		when(master.getOwnerIdentity()).thenReturn(owner);
		chunk.getTileEntityMap().put(pos, tile);

		//Use a vanilla stack because the test world does not register II items.
		ItemIIBattleStandard standard = mock(ItemIIBattleStandard.class, CALLS_REAL_METHODS);
		ItemStack stack = new ItemStack(Items.BANNER).setStackDisplayName("Regimental Colours");
		standard.onCreated(stack, world, machine);
		assertNotNull(stack.getTagCompound());
		assertEquals(owner.getStringUUID(), stack.getTagCompound().getString("faction"));
		assertEquals("Regimental Colours", stack.getDisplayName());
		chunk.getTileEntityMap().clear();
		standard.onCreated(stack, world, machine);
		assertEquals(DiplomacyHandler.NEUTRAL_UUID.toString(), stack.getTagCompound().getString("faction"));
		verify(machine, never()).getUniqueID();
	}

	@Test
	void onlyAnEligibleAuthorisedAttemptStartsATerritorialWar() throws ReflectiveOperationException
	{
		Constructor<DiplomacyHandler> constructor = DiplomacyHandler.class.getDeclaredConstructor(boolean.class);
		constructor.setAccessible(true);
		DiplomacyHandler diplomacy = spy(constructor.newInstance(false));
		doNothing().when(diplomacy).saveAndSyncIdentity(any());
		doNothing().when(diplomacy).notifyMember(any(), anyString(), any());
		EntityPlayer player = mock(EntityPlayer.class);
		player.world = testManager.getWorld(0);
		UUID member = UUID.randomUUID(), defender = UUID.randomUUID();
		when(player.getUniqueID()).thenReturn(member);
		when(player.isEntityAlive()).thenReturn(true);
		OwnerIdentity attackers = faction().withDisplayName("Bastonia").withMember(member, "member");
		OwnerIdentity defenders = faction().withDisplayName("Pabulograd").withMember(defender, "owner");
		doReturn(attackers).when(diplomacy).getOwnerIdentityForEntity(player);
		IOwnableProperty property = mock(IOwnableProperty.class);
		when(property.master()).thenReturn(property);
		when(property.getIIWorld()).thenReturn(player.world);
		when(property.getIIPos()).thenReturn(BlockPos.ORIGIN);
		when(property.getOwnerIdentity()).thenReturn(defenders);
		when(property.isValid()).thenReturn(true);
		when(property.canBeCaptured()).thenReturn(true, false, true);

		diplomacy.startPropertyClaim(player, property);
		assertEquals(DiplomaticStatus.NEUTRAL, attackers.getRelationTowards(defenders));
		attackers.withMember(member, "owner");
		diplomacy.startPropertyClaim(player, property);
		assertEquals(DiplomaticStatus.NEUTRAL, attackers.getRelationTowards(defenders));
		diplomacy.startPropertyClaim(player, property);
		diplomacy.startPropertyClaim(player, property);
		assertEquals(DiplomaticStatus.ENEMY, attackers.getRelationTowards(defenders));
		assertEquals(DiplomaticStatus.ENEMY, defenders.getRelationTowards(attackers));
		ITextComponent attackerName = attackers.getNameComponent(diplomacy);
		ITextComponent defenderName = defenders.getNameComponent(diplomacy);
		verify(diplomacy).notifyMember(member, "dispute", attackerName, defenderName);
		verify(diplomacy).notifyMember(defender, "dispute", attackerName, defenderName);
	}

	@Test
	void onlyFormedUnarmedEmplacementsCanBeCaptured()
	{
		TileEntityEmplacement emplacement = mock(TileEntityEmplacement.class, CALLS_REAL_METHODS);
		assertFalse(emplacement.canBeCaptured());
		emplacement.formed = true;
		assertTrue(emplacement.canBeCaptured());
		assertEquals(3, emplacement.getMinimumCapturers());
		PropertyClaim claim = new PropertyClaim(faction(), faction());
		assertEquals(0, claim.advance(2, emplacement.getMinimumCapturers()));
		assertEquals(3, claim.advance(3, emplacement.getMinimumCapturers()));
		emplacement.currentWeapon = mock(EmplacementWeapon.class);
		assertFalse(emplacement.canBeCaptured());
		assertFalse(mock(IOwnableProperty.class, CALLS_REAL_METHODS).canBeCaptured());
	}

	@Test
	void acceptsOnlyUnclaimedAndEnemyTargets()
	{
		OwnerIdentity attackers = faction(), defenders = faction();
		PropertyClaim claim = new PropertyClaim(attackers, defenders);
		assertFalse(claim.isEligible());
		attackers.setRelation(defenders, DiplomaticStatus.ALLIED);
		assertFalse(claim.isEligible());
		attackers.setRelation(defenders, DiplomaticStatus.ENEMY);
		assertTrue(claim.isEligible());
		assertFalse(new PropertyClaim(attackers, attackers).isEligible());
		OwnerIdentity neutral = new OwnerIdentity(DiplomacyHandler.NEUTRAL_UUID).withMember(UUID.randomUUID(), "owner");
		assertTrue(new PropertyClaim(attackers, neutral).isEligible());
		defenders.disband();
		assertFalse(claim.isEligible());
	}

	@Test
	void countsOnlyLivingMembersInTheSphere()
	{
		EntitySheep entity = new EntitySheep(testManager.getWorld(0));
		BlockPos centre = new BlockPos(-16, 64, 16);
		entity.setPosition(-7.5, 64.5, 16.5);
		OwnerIdentity attackers = faction();
		PropertyClaim claim = new PropertyClaim(attackers, faction());
		assertFalse(claim.contributes(entity, centre));
		attackers.withMember(entity.getUniqueID(), "member");
		assertTrue(claim.contributes(entity, centre));
		entity.setPosition(-7.5, 64.5, 17.5);
		assertFalse(claim.contributes(entity, centre));
		entity.setPosition(-15.5, 64.5, 16.5);
		entity.setDead();
		assertFalse(claim.contributes(entity, centre));
	}

	@Test
	void captureScalesWithParticipantsAndResetsWhenEmpty()
	{
		PropertyClaim claim = new PropertyClaim(faction(), faction());
		assertEquals(1, claim.advance(1, 1));
		assertEquals(4, claim.advance(3, 1));
		assertEquals(4, claim.advance(2, 3));
		assertEquals(7, claim.advance(3, 3));
		assertEquals(0, claim.advance(0, 1));
		assertEquals(6000, Factions.claimDuration);
		for(int tick = 1; tick < 3000; tick++)
			assertEquals(tick*2, claim.advance(2, 1));
		assertEquals(6000, claim.advance(4, 1));
	}

	@Test
	void customCaptureSettingsApplyToParticipantsAndProgress()
	{
		int radius = Factions.claimRadius, duration = Factions.claimDuration;
		try
		{
			Factions.claimRadius = 3;
			Factions.claimDuration = 7;
			EntitySheep entity = new EntitySheep(testManager.getWorld(0));
			PropertyClaim claim = new PropertyClaim(faction().withMember(entity.getUniqueID(), "member"), faction());
			entity.setPosition(3.5, 0.5, 0.5);
			assertTrue(claim.contributes(entity, BlockPos.ORIGIN));
			entity.setPosition(3.51, 0.5, 0.5);
			assertFalse(claim.contributes(entity, BlockPos.ORIGIN));
			assertEquals(5, claim.advance(5, 1));
			assertEquals(7, claim.advance(3, 1));
		} finally
		{
			Factions.claimRadius = radius;
			Factions.claimDuration = duration;
		}
	}

	@Test
	void clientReadsServerCaptureSettingsWithoutChangingLocalConfig() throws ReflectiveOperationException
	{
		Constructor<DiplomacyHandler> constructor = DiplomacyHandler.class.getDeclaredConstructor(boolean.class);
		constructor.setAccessible(true);
		DiplomacyHandler client = constructor.newInstance(true);
		client.loadAllFromNBT(EasyNBT.newNBT().withInt("claimRadius", 9).withInt("claimDuration", 400));
		assertEquals(9, client.getClientClaimRadius());
		assertEquals(400, client.getClientClaimDuration());
		assertEquals(8, Factions.claimRadius);
		assertEquals(6000, Factions.claimDuration);
		client.loadAllFromNBT(EasyNBT.newNBT());
		assertEquals(8, client.getClientClaimRadius());
		assertEquals(6000, client.getClientClaimDuration());
	}

	@Test
	void progressOverlayHonoursDistanceDimensionExpiryAndRemoval()
	{
		World world = spy(testManager.getWorld(0));
		doReturn(100L).when(world).getTotalWorldTime();
		EntityPlayer player = mock(EntityPlayer.class);
		player.world = world;
		player.dimension = world.provider.getDimension();
		BlockPos pos = new BlockPos(5, 65, 5);
		UUID faction = UUID.randomUUID();
		GuiOverlayClaimProgress overlay = new GuiOverlayClaimProgress();
		try
		{
			GuiOverlayClaimProgress.update(world, pos, faction, 100);
			when(player.getDistanceSqToCenter(pos)).thenReturn(64d, 65d, 0d);
			assertTrue(overlay.shouldDraw(player, null));
			assertFalse(overlay.shouldDraw(player, null));
			player.dimension++;
			assertFalse(overlay.shouldDraw(player, null));
			player.dimension--;
			assertFalse(overlay.shouldDraw(player, null));

			GuiOverlayClaimProgress.update(world, pos, faction, 200);
			doReturn(116L).when(world).getTotalWorldTime();
			assertFalse(overlay.shouldDraw(player, null));
			GuiOverlayClaimProgress.update(world, pos, faction, 300);
			assertTrue(overlay.shouldDraw(player, null));
			GuiOverlayClaimProgress.update(world, pos, faction, -1);
			assertFalse(overlay.shouldDraw(player, null));
		} finally
		{
			GuiOverlayClaimProgress.update(world, pos, faction, -1);
		}
	}

	@Test
	void transfersOnlyChunksOfTheCapturedProperty()
	{
		World world = testManager.getWorld(0);
		ChunkOwnership ownership = new ChunkOwnership(new Chunk(world, -1, 1));
		OwnerIdentity original = faction(), successor = faction();
		BlockPos pole = new BlockPos(-1, 64, 20);
		IOwnableProperty property = mock(IOwnableProperty.class);
		when(property.getIIPos()).thenReturn(pole);
		when(property.getOwnerIdentity()).thenReturn(original);
		when(property.getTicksExisted()).thenReturn(123L);
		assertTrue(DiplomacyHandler.updateChunkClaim(property, ownership));
		assertFalse(DiplomacyHandler.updateChunkClaim(property, ownership));
		ChunkClaimData claim = ownership.getClaimData();
		assertNotNull(claim);
		ChunkClaimData restored = ChunkClaimData.fromNBT(claim.toNBT());
		assertEquals(pole, restored.getClaimBlockPos());
		assertEquals(123L, restored.getClaimTime());
		when(property.getOwnerIdentity()).thenReturn(successor);
		when(property.getIIPos()).thenReturn(pole.east());
		assertFalse(DiplomacyHandler.updateChunkClaim(property, ownership));
		assertSame(original, ownership.getOwner());
		when(property.getIIPos()).thenReturn(pole);
		assertTrue(DiplomacyHandler.updateChunkClaim(property, ownership));
		assertSame(successor, ownership.getOwner());
		assertEquals(0, Emplacement.chunkClaimRadius);
		assertEquals(2, Flagpole.chunkClaimRadius);
	}

	@Test
	void ownerOverridesMemberPermissions()
	{
		EntitySheep member = new EntitySheep(testManager.getWorld(0));
		OwnerIdentity identity = faction().withMember(member.getUniqueID(), "member");
		assertTrue(identity.isPermitted(member, PermissionCategory.TRANSIT));
		assertFalse(identity.isPermitted(member, PermissionCategory.DISBAND));
		identity.withMember(member.getUniqueID(), "owner");
		PermissionRole role = identity.getRoleOf(member.getUniqueID());
		assertNotNull(role);
		role.withPermission(PermissionCategory.DISBAND, false);
		assertTrue(identity.isPermitted(member, PermissionCategory.DISBAND));
	}
}
