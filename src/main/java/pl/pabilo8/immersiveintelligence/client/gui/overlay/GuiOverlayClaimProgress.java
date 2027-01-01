package pl.pabilo8.immersiveintelligence.client.gui.overlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.client.util.IIDrawUtils;
import pl.pabilo8.immersiveintelligence.common.util.IIColor;
import pl.pabilo8.immersiveintelligence.common.util.IIReference;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.DiplomacyHandler;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.OwnerIdentity;
import pl.pabilo8.immersiveintelligence.common.util.diplomacy.PropertyClaim;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Displays the nearest active property claim above the player view.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
public class GuiOverlayClaimProgress extends GuiOverlayBase
{
	private static final Map<BlockPos, PropertyClaim> claims = new HashMap<>();
	private PropertyClaim nearest;

	public static void update(World world, BlockPos pos, UUID faction, int progress)
	{
		if(progress < 0)
			claims.remove(pos);
		else
			claims.put(pos, new PropertyClaim(world, pos, faction, progress));
	}

	@Override
	public boolean shouldDraw(@Nonnull EntityPlayer player, @Nullable RayTraceResult mouseOver)
	{
		nearest = null;
		if(claims.isEmpty())
			return false;
		double radius = DiplomacyHandler.getInstance(true).getClientClaimRadius();
		double distance = radius*radius;
		Iterator<Map.Entry<BlockPos, PropertyClaim>> iterator = claims.entrySet().iterator();
		while(iterator.hasNext())
		{
			Map.Entry<BlockPos, PropertyClaim> entry = iterator.next();
			PropertyClaim claim = entry.getValue();
			if(claim.getDimension()!=player.dimension||Math.abs(player.world.getTotalWorldTime()-claim.getLastUpdate()) > 15)
			{
				iterator.remove();
				continue;
			}
			double candidate = player.getDistanceSqToCenter(entry.getKey());
			if(candidate <= distance)
			{
				nearest = claim;
				distance = candidate;
			}
		}
		return nearest!=null;
	}

	@Override
	public void draw(@Nonnull EntityPlayer player, @Nullable RayTraceResult mouseOver, int width, int height)
	{
		OwnerIdentity faction = nearest.getAttackers();
		int duration = DiplomacyHandler.getInstance(true).getClientClaimDuration();
		int progress = Math.min(nearest.getProgress(), duration);
		int x = width/2-91;
		GlStateManager.disableTexture2D();
		IIDrawUtils.startColored()
				.drawColorRect(x, 15, 182, 7, IIColor.BLACK)
				.drawColorRect(x+1, 16, 180, 5, IIColor.MC_DARK_GRAY)
				.drawColorRect(x+1, 16, 180f*progress/duration, 5, faction.getColor())
				.finish();
		GlStateManager.enableTexture2D();
		drawCenteredString(Minecraft.getMinecraft().fontRenderer, I18n.format(IIReference.GUI_LABEL_KEY+"faction_claiming",
				faction.getDisplayName(), I18n.format(nearest.getPropertyKey()), progress*100L/duration), width/2, 5, 0xffffff);
	}
}
