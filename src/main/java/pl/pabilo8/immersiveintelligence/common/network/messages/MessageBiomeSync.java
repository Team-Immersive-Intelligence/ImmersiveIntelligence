package pl.pabilo8.immersiveintelligence.common.network.messages;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import pl.pabilo8.immersiveintelligence.common.network.IIMessage;
import pl.pabilo8.immersiveintelligence.common.network.IIPacketHandler;

/**
 * Updates one biome column without replacing the client chunk and its entity lists.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
public class MessageBiomeSync extends IIMessage
{
	private int dimension;
	private BlockPos pos;
	private byte biome;

	public MessageBiomeSync()
	{
	}

	public static void setBiome(WorldServer world, BlockPos pos, int biome)
	{
		MessageBiomeSync message = new MessageBiomeSync();
		message.dimension = world.provider.getDimension();
		message.pos = pos;
		message.biome = (byte)biome;
		Chunk chunk = world.getChunkFromBlockCoords(pos);
		message.apply(chunk);
		chunk.markDirty();
		PlayerChunkMapEntry entry = world.getPlayerChunkMap().getEntry(chunk.x, chunk.z);
		if(entry!=null)
			entry.getWatchingPlayers().forEach(player -> IIPacketHandler.sendToClient(player, message));
	}

	private void apply(Chunk chunk)
	{
		chunk.getBiomeArray()[((pos.getZ()&15)<<4)|(pos.getX()&15)] = biome;
	}

	@Override
	protected void onServerReceive(WorldServer world, NetHandlerPlayServer handler)
	{
	}

	@Override
	@SideOnly(Side.CLIENT)
	protected void onClientReceive(WorldClient world, NetHandlerPlayClient handler)
	{
		if(world==null||world.provider.getDimension()!=dimension||!world.isBlockLoaded(pos))
			return;
		apply(world.getChunkFromBlockCoords(pos));
		int x = pos.getX(), z = pos.getZ();
		world.markBlockRangeForRenderUpdate(x-1, 0, z-1, x+1, world.getHeight()-1, z+1);
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeInt(dimension).writeLong(pos.toLong()).writeByte(biome);
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		dimension = buf.readInt();
		pos = BlockPos.fromLong(buf.readLong());
		biome = buf.readByte();
	}
}
