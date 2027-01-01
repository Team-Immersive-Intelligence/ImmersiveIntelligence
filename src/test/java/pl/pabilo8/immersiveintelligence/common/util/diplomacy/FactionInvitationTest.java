package pl.pabilo8.immersiveintelligence.common.util.diplomacy;

import net.minecraft.util.text.ITextComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import java.lang.reflect.Constructor;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Checks the server membership changes when a player accepts a faction invitation.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
class FactionInvitationTest extends GameTestBasic
{
	private final UUID player = UUID.randomUUID();
	private DiplomacyHandler diplomacy;
	private OwnerIdentity previous, target;

	@BeforeEach
	void setUp() throws ReflectiveOperationException
	{
		Constructor<DiplomacyHandler> constructor = DiplomacyHandler.class.getDeclaredConstructor(boolean.class);
		constructor.setAccessible(true);
		diplomacy = spy(constructor.newInstance(false));
		doNothing().when(diplomacy).saveAndSyncIdentity(any());
		doNothing().when(diplomacy).removeIdentity(any());
		doNothing().when(diplomacy).notifyMember(any(), anyString(), any());

		previous = diplomacy.getIdentityByUUID(UUID.randomUUID()).withMember(player, LawForm.DEFAULT.getOwnerRole());
		target = diplomacy.getIdentityByUUID(UUID.randomUUID()).withLawForm(LawForm.COMPANY)
				.withMember(UUID.randomUUID(), LawForm.COMPANY.getOwnerRole());
		target.invitePlayer(player);
		diplomacy.diplomacyInitialized = true;
	}

	@Test
	void sendsOnlyOneInvitationForRepeatedRequests()
	{
		UUID guest = UUID.randomUUID();
		diplomacy.invitePlayer(target, guest);
		diplomacy.invitePlayer(target, guest);
		assertTrue(target.isInvited(guest));
		ITextComponent name = target.getNameComponent(diplomacy);
		verify(diplomacy).notifyMember(guest, "invited", name, target.getStringUUID());
		verify(diplomacy).saveAndSyncIdentity(target);
	}

	@Test
	void disbandsPersonalIdentityAndAssignsStartingRole()
	{
		assertTrue(diplomacy.acceptInvitation(target, player));
		assertTrue(previous.isInvalid());
		assertTrue(previous.getMembers().isEmpty());
		verify(diplomacy).removeIdentity(previous.getUUID());
		assertEquals(2, target.getMembers().size());
		assertEquals(LawForm.COMPANY.getStartingRole(), target.getMemberRolesMap().get(player));
		assertFalse(target.isOwner(player));
		assertFalse(target.isInvited(player));
		verify(diplomacy).saveAndSyncIdentity(target);
		assertFalse(diplomacy.acceptInvitation(target, player));
	}

	@Test
	void keepsPersonalIdentityWhenStartingRoleIsMissing()
	{
		target.withStartingMemberRole("missing");
		assertFalse(diplomacy.acceptInvitation(target, player));
		assertTrue(previous.isOwner(player));
		assertFalse(target.isMember(player));
		assertTrue(target.isInvited(player));
	}

	@Test
	void promotesHighestRankedMemberWhenTheOnlyOwnerLeaves()
	{
		UUID commoner = new UUID(0, 1);
		UUID firstHeir = new UUID(0, 2);
		UUID secondHeir = new UUID(0, 3);
		previous.withLawForm(LawForm.DYNASTY)
				.withMember(commoner, LawForm.DYNASTY.getStartingRole())
				.withMember(secondHeir, "heir")
				.withMember(firstHeir, "heir");

		assertTrue(diplomacy.acceptInvitation(target, player));
		assertFalse(previous.isMember(player));
		assertTrue(previous.isOwner(firstHeir));
		verify(diplomacy).notifyRoleChange(previous, firstHeir);
		assertEquals("heir", previous.getMemberRolesMap().get(secondHeir));
		assertFalse(previous.isOwner(commoner));
		assertEquals(LawForm.COMPANY.getStartingRole(), target.getMemberRolesMap().get(player));
		assertFalse(target.isInvited(player));
		verify(diplomacy).saveAndSyncIdentity(previous);
		verify(diplomacy).saveAndSyncIdentity(target);
		verify(diplomacy, never()).removeIdentity(any());
	}

	@Test
	void keepsSharedFactionWhenAnotherOwnerRemains()
	{
		UUID coOwner = UUID.randomUUID();
		UUID member = UUID.randomUUID();
		previous.withMember(member, LawForm.DEFAULT.getStartingRole());
		previous.withMember(coOwner, LawForm.DEFAULT.getOwnerRole());
		assertTrue(diplomacy.acceptInvitation(target, player));
		assertTrue(previous.isOwner(coOwner));
		assertFalse(previous.isOwner(member));
		assertFalse(previous.isMember(player));
		assertTrue(target.isMember(player));
		verify(diplomacy).saveAndSyncIdentity(previous);
		verify(diplomacy, never()).removeIdentity(any());
	}
}
