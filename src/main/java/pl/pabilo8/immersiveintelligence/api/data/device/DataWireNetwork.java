package pl.pabilo8.immersiveintelligence.api.data.device;

import blusunrize.immersiveengineering.api.ApiUtils;
import blusunrize.immersiveengineering.api.energy.wires.IImmersiveConnectable;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import blusunrize.immersiveengineering.common.util.Utils;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.api.data.IIDataHandlingUtils;
import pl.pabilo8.immersiveintelligence.api.data.IIDataHandlingUtils.PacketOperation;
import pl.pabilo8.immersiveintelligence.common.wire.IIDataWireType;

import java.lang.ref.WeakReference;
import java.util.*;

import static blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.INSTANCE;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @updated 24.09.2026
 * @since 31.05.2019
 */
public class DataWireNetwork
{
	public List<WeakReference<IDataConnector>> connectors = new ArrayList<>();

	public static void updateConnectors(BlockPos start, World world, DataWireNetwork network)
	{
		int dimension = world.provider.getDimension();
		Set<BlockPos> open = new HashSet<>();
		open.add(start);
		Set<BlockPos> closed = new HashSet<>();
		network.connectors.clear();
		while(!open.isEmpty())
		{
			Iterator<BlockPos> it = open.iterator();
			BlockPos next = it.next();
			it.remove();
			//An unloaded connector cannot identify which wires belong to its data network.
			IImmersiveConnectable iic = ApiUtils.toIIC(next, world, false);
			closed.add(next);
			Set<Connection> connsAtBlock = INSTANCE.getConnections(dimension, next);

			if(iic instanceof IDataConnector)
			{
				((IDataConnector)iic).setDataNetwork(network);
				network.connectors.add(new WeakReference<>((IDataConnector)iic));
			}
			if(connsAtBlock!=null&&iic!=null)
				for(Connection c : connsAtBlock)
					if(Objects.equals(c.cableType.getCategory(), IIDataWireType.DATA_CATEGORY)&&
							!closed.contains(c.end)&&usesDataConnection(iic, c)&&
							usesDataConnection(ApiUtils.toIIC(c.end, world, false), c))
						open.add(c.end);
		}
	}

	private static boolean usesDataConnection(IImmersiveConnectable connectable, Connection connection)
	{
		return !(connectable instanceof IDataConnector)||((IDataConnector)connectable).usesDataConnection(connection);
	}

	public DataWireNetwork add(IDataConnector connector)
	{
		connectors.add(new WeakReference<>(connector));
		return this;
	}

	public void removeFromNetwork(IDataConnector removedConnector)
	{
		Iterator<WeakReference<IDataConnector>> iterator = connectors.iterator();
		Set<DataWireNetwork> knownNets = new HashSet<>();
		while(iterator.hasNext())
		{
			WeakReference<IDataConnector> conn = iterator.next();
			IDataConnector start = conn.get();
			if(start!=null&&!knownNets.contains(start.getDataNetwork()))
			{
				DataWireNetwork newNet = new DataWireNetwork();
				updateConnectors(Utils.toCC(start), start.getConnectorWorld(), newNet);
				knownNets.add(newNet);
			}
		}

	}

	//Ethernet-like data packet sending
	public void sendPacket(DataPacket packet, IDataConnector sender)
	{
		for(WeakReference<IDataConnector> connectorRef : connectors)
		{
			IDataConnector connector = connectorRef.get();
			if(connector!=null&&!connector.equals(sender))
				IIDataHandlingUtils.dispatchPacket(connector, PacketOperation.CONNECTOR_RECEIVE,
						() -> connector.onPacketReceive(packet));
		}
	}
}
