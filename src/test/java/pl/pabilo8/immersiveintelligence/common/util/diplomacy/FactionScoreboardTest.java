package pl.pabilo8.immersiveintelligence.common.util.diplomacy;

import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.common.IIConfigHandler.IIConfig.Factions;
import pl.pabilo8.immersiveintelligence.common.entity.tactile.EntityTactileLivingBase;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.easynbt.EasyNBT;
import pl.pabilo8.immersiveintelligence.test.GameTestWorld;

import java.lang.reflect.Constructor;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

/**
 * Checks the server mapping from faction membership to vanilla scoreboard teams.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 01.01.2027
 */
class FactionScoreboardTest extends GameTestWorld
{
	private final UUID player = UUID.randomUUID();
	private final Scoreboard scoreboard = new Scoreboard();
	private final boolean previousSetting = Factions.syncScoreboardTeams;
	private final boolean previousColorSetting = Factions.syncScoreboardTeamColors;
	private DiplomacyHandler diplomacy;
	private OwnerIdentity faction;
	private World world;

	@BeforeEach
	void prepareFaction() throws ReflectiveOperationException
	{
		world = spy(testManager.getWorld(0));
		doReturn(scoreboard).when(world).getScoreboard();
		Constructor<DiplomacyHandler> constructor = DiplomacyHandler.class.getDeclaredConstructor(boolean.class);
		constructor.setAccessible(true);
		diplomacy = constructor.newInstance(false);
		diplomacy.updatePlayerInfo(new DiplomacyHandler.PlayerInfo(EasyNBT.newNBT()
				.withUUID("uuid", player).withString("name", "Ada").unwrap()));
		faction = diplomacy.getIdentityByUUID(UUID.randomUUID()).withDisplayName("Bastonia").withMember(player, "owner");
		Factions.syncScoreboardTeams = true;
		Factions.syncScoreboardTeamColors = false;
	}

	@AfterEach
	void restoreSetting()
	{
		Factions.syncScoreboardTeams = previousSetting;
		Factions.syncScoreboardTeamColors = previousColorSetting;
	}

	@Test
	void disabledSyncPreservesExistingAssignments()
	{
		Factions.syncScoreboardTeams = false;
		Factions.syncScoreboardTeamColors = true;
		ScorePlayerTeam original = scoreboard.createTeam("builders");
		scoreboard.addPlayerToTeam("Ada", original.getName());
		diplomacy.onWorldLoad(new WorldEvent.Load(world));
		diplomacy.syncScoreboardTeam(faction);
		assertSame(original, scoreboard.getPlayersTeam("Ada"));
		assertEquals(1, scoreboard.getTeams().size());
	}

	@Test
	void colorSyncDoesNotReassignMembersOnColorChanges()
	{
		Factions.syncScoreboardTeamColors = true;
		diplomacy.onWorldLoad(new WorldEvent.Load(world));
		faction.withColor(IIColor.MC_RED);
		diplomacy.syncScoreboardTeam(faction);
		ScorePlayerTeam team = scoreboard.getPlayersTeam("Ada");
		assertNotNull(team);
		assertEquals(IIColor.MC_RED.getTextFormatting(), team.getColor());
		assertEquals(team.getColor().toString(), team.getPrefix());
		assertEquals(TextFormatting.RESET.toString(), team.getSuffix());

		ScorePlayerTeam external = scoreboard.createTeam("builders");
		scoreboard.addPlayerToTeam("Ada", external.getName());
		faction.withColor(IIColor.MC_BLUE);
		diplomacy.syncScoreboardTeam(faction);
		assertEquals(IIColor.MC_BLUE.getTextFormatting(), team.getColor());
		assertEquals(team.getColor().toString(), team.getPrefix());
		assertSame(external, scoreboard.getPlayersTeam("Ada"));
	}

	@Test
	void preservesCustomTeamTextAndRespectsDisabledColorSync()
	{
		diplomacy.onWorldLoad(new WorldEvent.Load(world));
		diplomacy.syncScoreboardTeam(faction);
		ScorePlayerTeam team = scoreboard.getPlayersTeam("Ada");
		assertNotNull(team);
		assertEquals(TextFormatting.RESET, team.getColor());
		team.setColor(TextFormatting.GREEN);
		team.setPrefix("[Scout] ");
		team.setSuffix("!");
		faction.withColor(IIColor.MC_BLUE).withMember(UUID.randomUUID(), "member");
		diplomacy.syncScoreboardTeam(faction);
		assertEquals(TextFormatting.GREEN, team.getColor());

		Factions.syncScoreboardTeamColors = true;
		diplomacy.syncScoreboardMember(faction, "Ada", null);
		assertEquals(IIColor.MC_BLUE.getTextFormatting(), team.getColor());
		assertEquals("[Scout] ", team.getPrefix());
		assertEquals("!", team.getSuffix());
	}

	@Test
	void assignsPlayerNamesAndLivingEntityIdsAndRestoresJoins()
	{
		diplomacy.onWorldLoad(new WorldEvent.Load(world));
		EntitySheep sheep = new EntitySheep(world);
		faction.withMember(sheep.getUniqueID(), "member");
		diplomacy.syncScoreboardTeam(faction);
		ScorePlayerTeam team = scoreboard.getPlayersTeam("Ada");
		assertNotNull(team);
		assertEquals("Bastonia", team.getDisplayName());
		assertNull(scoreboard.getPlayersTeam(player.toString()));
		assertSame(team, sheep.getTeam());
		scoreboard.removePlayerFromTeams(sheep.getCachedUniqueIdString());
		diplomacy.onEntityJoinWorld(new EntityJoinWorldEvent(sheep, world));
		assertSame(team, sheep.getTeam());

		EntityTactileLivingBase root = new EntityTactileLivingBase(world);
		root.setOwnerIdentity(faction);
		diplomacy.onEntityJoinWorld(new EntityJoinWorldEvent(root, world));
		assertSame(team, root.getTeam());
		diplomacy.syncScoreboardMember(faction, "AdaNew", "Ada");
		assertNull(scoreboard.getPlayersTeam("Ada"));
		assertSame(team, scoreboard.getPlayersTeam("AdaNew"));
	}

	@Test
	void loadingReusesTheFactionTeamAndClearsObsoleteAssignments()
	{
		diplomacy.diplomacyInitialized = true;
		diplomacy.onWorldLoad(new WorldEvent.Load(world));
		ScorePlayerTeam team = scoreboard.getPlayersTeam("Ada");
		assertNotNull(team);
		scoreboard.addPlayerToTeam("Former", team.getName());
		ScorePlayerTeam unrelated = scoreboard.createTeam("builders");
		scoreboard.addPlayerToTeam("Other", unrelated.getName());
		scoreboard.addPlayerToTeam("Ada", unrelated.getName());

		diplomacy.onWorldLoad(new WorldEvent.Load(world));
		assertSame(team, scoreboard.getPlayersTeam("Ada"));
		assertNull(scoreboard.getPlayersTeam("Former"));
		assertSame(unrelated, scoreboard.getPlayersTeam("Other"));
		assertEquals(2, scoreboard.getTeams().size());
	}

	@Test
	void ignoresUnchangedRostersAndOnlyRemovesMembersFromTheirFactionTeam()
	{
		diplomacy.onWorldLoad(new WorldEvent.Load(world));
		UUID member = UUID.randomUUID();
		faction.withMember(member, "member");
		diplomacy.syncScoreboardTeam(faction);
		ScorePlayerTeam original = scoreboard.getPlayersTeam("Ada");
		assertNotNull(original);
		ScorePlayerTeam external = scoreboard.createTeam("builders");
		scoreboard.addPlayerToTeam(member.toString(), external.getName());
		faction.withMember(member, "owner");
		faction.invitePlayer(UUID.randomUUID());
		diplomacy.syncScoreboardTeam(faction);
		assertSame(external, scoreboard.getPlayersTeam(member.toString()));
		faction.removeMember(member);
		diplomacy.syncScoreboardTeam(faction);
		assertSame(external, scoreboard.getPlayersTeam(member.toString()));
		faction.disband();
		diplomacy.syncScoreboardTeam(faction);
		assertFalse(scoreboard.getTeams().contains(original));
		assertNull(scoreboard.getPlayersTeam("Ada"));
		assertSame(external, scoreboard.getPlayersTeam(member.toString()));
	}

	@Test
	void removingALivingMemberAlsoStopsReassignmentOnJoin()
	{
		diplomacy.onWorldLoad(new WorldEvent.Load(world));
		EntitySheep sheep = new EntitySheep(world);
		faction.withMember(sheep.getUniqueID(), "member");
		diplomacy.syncScoreboardTeam(faction);
		assertNotNull(sheep.getTeam());
		faction.removeMember(sheep.getUniqueID());
		diplomacy.syncScoreboardTeam(faction);
		assertNull(sheep.getTeam());
		diplomacy.onEntityJoinWorld(new EntityJoinWorldEvent(sheep, world));
		assertNull(sheep.getTeam());
		assertNotNull(scoreboard.getPlayersTeam("Ada"));
	}

	@Test
	void transfersMembersBetweenDistinctTeamsWithTheSameLongName()
	{
		diplomacy.onWorldLoad(new WorldEvent.Load(world));
		String name = "The United Communes of Greater Pabulograd";
		faction.withDisplayName(name);
		OwnerIdentity target = new OwnerIdentity(UUID.randomUUID(), name).withMember(UUID.randomUUID(), "owner");
		diplomacy.syncScoreboardTeam(faction);
		diplomacy.syncScoreboardTeam(target);
		ScorePlayerTeam first = scoreboard.getPlayersTeam("Ada");
		assertNotNull(first);
		assertTrue(first.getName().length() <= 16);
		assertEquals(name.substring(0, 32), first.getDisplayName());
		assertEquals(2, scoreboard.getTeams().size());
		target.withMember(player, "member");
		diplomacy.syncScoreboardTeam(target);
		faction.disband();
		diplomacy.syncScoreboardTeam(faction);
		assertEquals(1, scoreboard.getTeams().size());
		assertNotNull(scoreboard.getPlayersTeam("Ada"));
		assertNotSame(first, scoreboard.getPlayersTeam("Ada"));
	}
}
