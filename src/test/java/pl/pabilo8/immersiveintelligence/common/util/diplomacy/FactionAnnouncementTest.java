package pl.pabilo8.immersiveintelligence.common.util.diplomacy;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.event.HoverEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.agreement.term.DiplomaticAgreement;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.agreement.term.RelationTerm;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.DiplomaticAction;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.property.IOwnableProperty;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import java.lang.reflect.Constructor;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Checks the recipients and causes of faction announcements.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
class FactionAnnouncementTest extends GameTestBasic
{
	private final UUID attacker = UUID.randomUUID(), defender = UUID.randomUUID();
	private DiplomacyHandler diplomacy;
	private OwnerIdentity bastonia, pabulograd;

	@BeforeEach
	void setUp() throws ReflectiveOperationException
	{
		Constructor<DiplomacyHandler> constructor = DiplomacyHandler.class.getDeclaredConstructor(boolean.class);
		constructor.setAccessible(true);
		diplomacy = spy(constructor.newInstance(false));
		doNothing().when(diplomacy).saveAndSyncIdentity(any());
		doNothing().when(diplomacy).notifyMember(any(), anyString(), any());
		bastonia = diplomacy.getIdentityByUUID(UUID.randomUUID()).withDisplayName("Bastonia").withMember(attacker, "owner");
		pabulograd = diplomacy.getIdentityByUUID(UUID.randomUUID()).withDisplayName("Pabulograd").withMember(defender, "owner");
	}

	@Test
	void factionNameShowsOwnerAndOnlyNonDefaultLawForms()
	{
		diplomacy.updatePlayerInfo(new DiplomacyHandler.PlayerInfo(EasyNBT.newNBT()
				.withUUID("uuid", attacker).withString("name", "Ada").unwrap()));
		ITextComponent name = bastonia.withColor(IIColor.MC_RED).getNameComponent(diplomacy);
		assertEquals("[Bastonia]", name.getUnformattedText());
		assertEquals(IIColor.MC_RED.getTextFormatting(), name.getStyle().getColor());
		HoverEvent hover = name.getStyle().getHoverEvent();
		assertNotNull(hover);
		assertEquals(HoverEvent.Action.SHOW_TEXT, hover.getAction());
		TextComponentTranslation tooltip = (TextComponentTranslation)hover.getValue();
		assertEquals("info.immersiveintelligence.diplomacy.faction_owner", tooltip.getKey());
		assertArrayEquals(new Object[]{"Ada"}, tooltip.getFormatArgs());
		assertTrue(tooltip.getSiblings().isEmpty());

		name = bastonia.withLawForm(LawForm.COMMUNE).getNameComponent(diplomacy);
		ITextComponent details = name.getStyle().getHoverEvent().getValue();
		assertEquals("\n", details.getSiblings().get(0).getUnformattedText());
		assertEquals(new TextComponentTranslation("desc.immersiveintelligence.diplomacy.law_form.commune"),
				details.getSiblings().get(1));
	}

	@Test
	void captureUsesRecipientLawAndTranslatedPropertyName()
	{
		bastonia.withLawForm(LawForm.COMMISARIAT);
		pabulograd.withLawForm(LawForm.COMMUNE);
		String key = "tile.immersiveintelligence.metal_multiblock1.emplacement.name";
		IOwnableProperty property = mock(IOwnableProperty.class);
		when(property.master()).thenReturn(property);
		when(property.isValid()).thenReturn(true);
		when(property.getOwnerIdentity()).thenReturn(pabulograd, bastonia);
		when(property.getPropertyNameKey()).thenReturn(key);
		diplomacy.claimProperty(bastonia, property);
		diplomacy.claimProperty(bastonia, property);
		verify(property).setOwnerIdentity(bastonia);
		ITextComponent attackerName = bastonia.getNameComponent(diplomacy);
		ITextComponent defenderName = pabulograd.getNameComponent(diplomacy);
		verify(diplomacy).notifyMember(defender, "lost.commune.commisariat", defenderName, attackerName, new TextComponentTranslation(key));
		verify(diplomacy).notifyMember(attacker, "conquered.commisariat.commune", attackerName, defenderName, new TextComponentTranslation(key));
	}

	@Test
	void reportsEachRelationChangeOnceToBothSides()
	{
		bastonia.withLawForm(LawForm.DYNASTY);
		pabulograd.withLawForm(LawForm.REPUBLIC);
		assertTrue(diplomacy.changeRelation(bastonia, pabulograd, DiplomaticStatus.ENEMY, true));
		assertFalse(diplomacy.changeRelation(bastonia, pabulograd, DiplomaticStatus.ENEMY, true));
		ITextComponent attackerName = bastonia.getNameComponent(diplomacy);
		ITextComponent defenderName = pabulograd.getNameComponent(diplomacy);
		verify(diplomacy).notifyMember(attacker, "enemy.dynasty.republic", attackerName, defenderName);
		verify(diplomacy).notifyMember(defender, "enemy.republic.dynasty", defenderName, attackerName);
		assertTrue(diplomacy.changeRelation(bastonia, pabulograd, DiplomaticStatus.NEUTRAL, true));
		verify(diplomacy).notifyMember(defender, "neutral.republic", attackerName, defenderName);
	}

	private DiplomaticAgreement propose(DiplomaticAction action)
	{
		DiplomaticAgreement proposal = new DiplomaticAgreement(bastonia.getUUID(), pabulograd.getUUID(), action, 0, -1);
		proposal.addTerm(new RelationTerm(DiplomaticStatus.ALLIED));
		diplomacy.proposeAgreement(bastonia, pabulograd, proposal);
		return proposal;
	}

	@Test
	void acceptingAnOfferAppliesTheRelationOnce()
	{
		DiplomaticAgreement offer = propose(DiplomaticAction.SEND_OFFER);
		diplomacy.acceptAgreement(pabulograd, offer);
		diplomacy.acceptAgreement(pabulograd, offer);
		assertTrue(offer.isActive());
		assertNull(pabulograd.getIncomingProposal(bastonia.getUUID()));
		assertEquals(DiplomaticStatus.ALLIED, bastonia.getRelationTowards(pabulograd));
		assertEquals(DiplomaticStatus.ALLIED, pabulograd.getRelationTowards(bastonia));
		ITextComponent attackerName = bastonia.getNameComponent(diplomacy);
		ITextComponent defenderName = pabulograd.getNameComponent(diplomacy);
		verify(diplomacy).notifyMember(defender, "accepted", defenderName, attackerName);
		verify(diplomacy).notifyMember(attacker, "allied", defenderName, attackerName);
	}

	@Test
	void rejectsOnlyTheCurrentProposalWithoutStartingWarOverAnOffer()
	{
		DiplomaticAgreement stale = propose(DiplomaticAction.SEND_ULTIMATUM);
		DiplomaticAgreement offer = propose(DiplomaticAction.SEND_OFFER);
		diplomacy.rejectAgreement(pabulograd, stale);
		diplomacy.rejectAgreement(bastonia, offer);
		assertTrue(stale.isPending());
		assertSame(offer, pabulograd.getProposalById(offer.getId().toString()));
		diplomacy.rejectAgreement(pabulograd, offer);
		assertEquals(DiplomaticStatus.NEUTRAL, pabulograd.getRelationTowards(bastonia));
		ITextComponent attackerName = bastonia.getNameComponent(diplomacy);
		ITextComponent defenderName = pabulograd.getNameComponent(diplomacy);
		verify(diplomacy).notifyMember(attacker, "rejected", defenderName, attackerName);
	}

	@Test
	void ultimatumDistinguishesConcessionWarAndContinuedHostilities()
	{
		diplomacy.acceptAgreement(pabulograd, propose(DiplomaticAction.SEND_ULTIMATUM));
		ITextComponent attackerName = bastonia.getNameComponent(diplomacy);
		ITextComponent defenderName = pabulograd.getNameComponent(diplomacy);
		verify(diplomacy).notifyMember(attacker, "conceded", defenderName, attackerName);
		diplomacy.rejectAgreement(pabulograd, propose(DiplomaticAction.SEND_ULTIMATUM));
		assertEquals(DiplomaticStatus.ENEMY, bastonia.getRelationTowards(pabulograd));
		assertEquals(DiplomaticStatus.ENEMY, pabulograd.getRelationTowards(bastonia));
		diplomacy.rejectAgreement(pabulograd, propose(DiplomaticAction.SEND_ULTIMATUM));
		verify(diplomacy).notifyMember(attacker, "ultimatum_war", defenderName, attackerName);
		verify(diplomacy).notifyMember(defender, "defied", defenderName, attackerName);
	}
}
