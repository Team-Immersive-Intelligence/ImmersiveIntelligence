package pl.pabilo8.immersiveintelligence.common.commands.faction;

import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.server.command.CommandTreeBase;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.DiplomacyHandler;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.DiplomaticStatus;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.OwnerIdentity;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.agreement.term.DiplomaticAgreement;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.agreement.term.RelationTerm;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.DiplomaticAction;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.permission.PermissionCategory;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * Sends and answers offers and ultimatums about faction relations.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
public class CommandFactionAgreement extends CommandFactionBase
{
	public CommandFactionAgreement(CommandTreeBase parent)
	{
		super(parent, "agreement", PermissionCategory.FOREIGN_AFFAIRS);
	}

	@Override
	public String getSyntax()
	{
		return "<offer|ultimatum> <allied|neutral> <faction_name|id> or <accept|reject> <proposal_id>";
	}

	@Override
	public String getDescription(ICommandSender sender)
	{
		return "Propose an alliance or neutrality, or answer a proposal";
	}

	@Override
	public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos)
	{
		if(args.length==1)
			return getListOfStringsMatchingLastWord(args, "offer", "ultimatum", "accept", "reject");
		if(args.length==2&&(args[0].equals("offer")||args[0].equals("ultimatum")))
			return getListOfStringsMatchingLastWord(args, "allied", "neutral");
		return getFactionCompletions(args, 2, DiplomacyHandler.getInstance(false).getActivePlayerIdentities());
	}

	@Override
	public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException
	{
		if(args.length < 2)
			throw new WrongUsageException(getUsage(sender));
		OwnerIdentity faction = getFaction(sender);
		DiplomacyHandler diplomacy = DiplomacyHandler.getInstance(false);
		long now = server.getEntityWorld().getTotalWorldTime();
		String action = args[0].toLowerCase(Locale.ROOT);
		if(action.equals("accept")||action.equals("reject"))
		{
			requireArgumentCount(sender, args, 2);
			DiplomaticAgreement proposal = faction.getProposalById(args[1]);
			if(proposal==null||proposal.isExpired(now)||proposal.getTerms().size()!=1||!(proposal.getTerms().get(0) instanceof RelationTerm))
				throw new CommandException(IIReference.INFO_KEY+"diplomacy.no_proposal");
			if(action.equals("accept"))
				diplomacy.acceptAgreement(faction, proposal);
			else
				diplomacy.rejectAgreement(faction, proposal);
			return;
		}

		if(args.length < 3||(!action.equals("offer")&&!action.equals("ultimatum"))
				||(!args[1].equalsIgnoreCase("allied")&&!args[1].equalsIgnoreCase("neutral")))
			throw new WrongUsageException(getUsage(sender));
		OwnerIdentity other = findFaction(args, 2);
		if(faction.equals(other))
			throw new CommandException("You cannot negotiate with your own faction.");
		DiplomaticStatus relation = DiplomaticStatus.valueOf(args[1].toUpperCase(Locale.ROOT));
		DiplomaticAction type = action.equals("offer")?DiplomaticAction.SEND_OFFER: DiplomaticAction.SEND_ULTIMATUM;
		DiplomaticAgreement proposal = new DiplomaticAgreement(faction.getUUID(), other.getUUID(), type, now, -1);
		proposal.addTerm(new RelationTerm(relation));
		diplomacy.proposeAgreement(faction, other, proposal);
		sender.sendMessage(new TextComponentTranslation(IIReference.INFO_KEY+"diplomacy.proposal_sent", other.getNameComponent(diplomacy)));
	}
}
