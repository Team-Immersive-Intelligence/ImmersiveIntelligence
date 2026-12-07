package pl.pabilo8.immersiveintelligence.api.data.device;

import blusunrize.immersiveengineering.api.energy.wires.IImmersiveConnectable;
import blusunrize.immersiveengineering.api.energy.wires.ImmersiveNetHandler.Connection;
import net.minecraft.world.World;
import pl.pabilo8.immersiveintelligence.api.data.DataPacket;
import pl.pabilo8.immersiveintelligence.common.util.IWorldPosProvider;

/**
 * @author Pabilo8 (pabilo@iiteam.net)
 * @since 31.05.2019
 */
public interface IDataConnector extends IImmersiveConnectable, IWorldPosProvider
{
	/**
	 * Checks if a wire belongs to the network represented by this connector.
	 */
	default boolean usesDataConnection(Connection connection)
	{
		return true;
	}

	/**
	 * @return the DataWireNetwork this connector is connected to.
	 */
	DataWireNetwork getDataNetwork();

	/**
	 * Sets the DataWireNetwork this connector is connected to.
	 *
	 * @param net the new network for this connector.
	 */
	void setDataNetwork(DataWireNetwork net);

	/**
	 * Called whenever the DataWireNetwork is changed in some way (both adding/removing connectors and changes in RS values).
	 */
	void onDataChange();

	/**
	 * Called when received a packet (this does not apply to the connector which send the packet).
	 *
	 * @param packet the data packet.
	 */
	void onPacketReceive(DataPacket packet);

	/**
	 * Used to send a packet to a network
	 *
	 * @param packet the data packet.
	 */
	void sendPacket(DataPacket packet);

	/**
	 * @return whether this connector is capable of query-reply type communications
	 */
	default boolean isCallbackCapable()
	{
		return false;
	}
}
