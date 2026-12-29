package pl.pabilo8.immersiveintelligence.common.network.messages;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.chunk.Chunk;
import org.junit.jupiter.api.Test;
import pl.pabilo8.immersiveintelligence.test.GameTestBasic;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.Mockito.*;

/**
 * Checks that biome updates retain the client chunk and its tracked entities.
 *
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 16.12.2026
 */
class MessageBiomeSyncTest extends GameTestBasic
{
	@Test
	void updatesOnlyTheLoadedColumnInTheCorrectDimension() throws ReflectiveOperationException
	{
		WorldClient world = mock(WorldClient.class);
		WorldProvider provider = mock(WorldProvider.class);
		Field field = World.class.getField("provider");
		field.setAccessible(true);
		field.set(world, provider);
		BlockPos pos = new BlockPos(-17, 72, 34);
		Chunk chunk = mock(Chunk.class);
		byte[] biomes = new byte[256];
		when(chunk.getBiomeArray()).thenReturn(biomes);
		when(world.getChunkFromBlockCoords(pos)).thenReturn(chunk);
		when(world.getHeight()).thenReturn(256);

		ByteBuf data = Unpooled.buffer();
		MessageBiomeSync message = new MessageBiomeSync();
		try
		{
			message.fromBytes(data.writeInt(7).writeLong(pos.toLong()).writeByte(200));
		} finally
		{
			data.release();
		}
		message.onClientReceive(world, null);
		verify(world, never()).isBlockLoaded(pos);
		when(provider.getDimension()).thenReturn(7);
		message.onClientReceive(world, null);
		verify(world, never()).getChunkFromBlockCoords(pos);

		when(world.isBlockLoaded(pos)).thenReturn(true);
		message.onClientReceive(world, null);
		byte[] expected = new byte[256];
		expected[2*16+15] = (byte)200;
		assertArrayEquals(expected, biomes);
		verify(world).markBlockRangeForRenderUpdate(-18, 0, 33, -16, 255, 35);
		verify(world, never()).doPreChunk(anyInt(), anyInt(), anyBoolean());
	}
}
