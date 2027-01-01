package pl.pabilo8.immersiveintelligence.common.util.diplomacy.agreement.term;

import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.DiplomaticStatus;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.DiplomaticAction;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.PermissionCategory;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks proposal decisions and the persistence of agreement terms.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
class DiplomaticAgreementTest extends GameTestBasic
{
	@Test
	void acceptsAndRestoresTerms()
	{
		UUID property = UUID.randomUUID();
		DiplomaticAgreement offer = new DiplomaticAgreement(UUID.randomUUID(), UUID.randomUUID(), DiplomaticAction.SEND_OFFER, 10, 100);
		offer.addTerm(new RelationTerm(DiplomaticStatus.ALLIED));
		offer.addTerm(new PermissionGrantTerm(PermissionCategory.TRANSIT, true));
		offer.addTerm(new PropertyTransferTerm(property));
		DiplomaticAgreement pending = new DiplomaticAgreement(offer.toNBT());
		assertTrue(pending.isPending());
		assertTrue(pending.getGrantedPermissions().isEmpty());
		pending.accept();
		DiplomaticAgreement active = new DiplomaticAgreement(pending.toNBT());
		assertTrue(active.isActive());
		assertEquals(offer.getId(), active.getId());
		assertEquals(offer.getSourceFaction(), active.getSourceFaction());
		assertEquals(offer.getTargetFaction(), active.getTargetFaction());
		assertEquals(DiplomaticStatus.ALLIED, active.getActiveRelationChange());
		assertEquals(Boolean.TRUE, active.getGrantedPermissions().get(PermissionCategory.TRANSIT));
		assertEquals(property, active.getTransferredProperties().get(0));
		assertFalse(active.isExpired(99));
		assertTrue(active.isExpired(101));
	}

	@Test
	void rejectsWithoutGrantingPermissions()
	{
		DiplomaticAgreement offer = new DiplomaticAgreement(UUID.randomUUID(), UUID.randomUUID(), DiplomaticAction.SEND_ULTIMATUM, 0, -1);
		offer.addTerm(new PermissionGrantTerm(PermissionCategory.TRADE, true));
		offer.reject();
		assertFalse(offer.isPending());
		assertFalse(offer.isActive());
		assertFalse(offer.isExpired(Long.MAX_VALUE));
		assertTrue(offer.getGrantedPermissions().isEmpty());
	}
}
