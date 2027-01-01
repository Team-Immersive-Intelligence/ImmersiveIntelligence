package pl.pabilo8.immersiveintelligence.common.network.messages;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.client.gui.overlay.GuiOverlayClaimProgress;
import pl.pabilo8.immersiveintelligence.common.network.IIMessage;

import java.util.UUID;

/**
 * Updates the progress of a nearby property claim.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 30.12.2026
 */
public class MessageFactionClaim extends IIMessage
{
	private int dimension;
	private BlockPos pos;
	private UUID faction;
	private int progress;

	public MessageFactionClaim()
	{
	}

	public MessageFactionClaim(int dimension, BlockPos pos, UUID faction, int progress)
	{
		this.dimension = dimension;
		this.pos = pos;
		this.faction = faction;
		this.progress = progress;
	}

	@Override
	protected void onServerReceive(WorldServer world, NetHandlerPlayServer handler)
	{
	}

	@Override
	@SideOnly(Side.CLIENT)
	protected void onClientReceive(WorldClient world, NetHandlerPlayClient handler)
	{
		if(world!=null&&world.provider.getDimension()==dimension)
			GuiOverlayClaimProgress.update(world, pos, faction, progress);
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		dimension = buf.readInt();
		pos = readPos(buf);
		faction = readUUID(buf);
		progress = buf.readInt();
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeInt(dimension);
		writePos(buf, pos);
		writeUUID(buf, faction);
		buf.writeInt(progress);
	}
}
