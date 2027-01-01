package pl.pabilo8.immersiveintelligence.common.util.diplomacy;

import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.PermissionCategory;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks faction roles, permissions and pending invitations across saves.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
class FactionRolesTest extends GameTestBasic
{
	@Test
	void editingOneFactionDoesNotChangeTheLawFormOrAnotherFaction()
	{
		UUID player = UUID.randomUUID();
		OwnerIdentity first = new OwnerIdentity(UUID.randomUUID()).withMember(player, "member");
		OwnerIdentity second = new OwnerIdentity(UUID.randomUUID()).withMember(player, "member");
		first.getRoleOf(player).withPermission(PermissionCategory.INVITE_MEMBERS, true);
		assertTrue(first.getRoleOf(player).isAllowed(PermissionCategory.INVITE_MEMBERS));
		assertFalse(second.getRoleOf(player).isAllowed(PermissionCategory.INVITE_MEMBERS));
		assertFalse(new OwnerIdentity(UUID.randomUUID()).withMember(player, "member")
				.getRoleOf(player).isAllowed(PermissionCategory.INVITE_MEMBERS));
	}

	@Test
	void lawFormMapsExistingMembersAndKeepsPendingInvitations()
	{
		UUID owner = UUID.randomUUID(), member = UUID.randomUUID(), invited = UUID.randomUUID();
		OwnerIdentity faction = new OwnerIdentity(UUID.randomUUID()).withMember(owner, "owner").withMember(member, "member");
		faction.invitePlayer(invited);
		faction.withLawForm(LawForm.COMPANY);
		OwnerIdentity restored = new OwnerIdentity(EasyNBT.wrapNBT(faction.serializeNBT()));
		assertEquals(faction.getUUID(), restored.getUUID());
		assertTrue(restored.isOwner(owner));
		assertEquals("employee", restored.getRoleOf(member).getId());
		assertTrue(restored.isInvited(invited));
		assertFalse(restored.isMember(invited));
		restored.removeInvitation(invited);
		assertFalse(restored.isInvited(invited));
	}
}
