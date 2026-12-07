# meta
Circuit Mount
Streamlined
# intro
|[crafting]{source:"device"}|
The **Circuit Mount** runs a single [Functional Circuit](_functional_circuits.md) on packets passing through a [Data Network](data_wiring.md). It can be used to modify a packet on its way from one device to another.
Place the **Circuit Mount** on a wall. Looking at its front, connect the incoming [Data Cable](data_wiring.md#data_cable) to the [left port] and the outgoing cable to the [right port]. Only one wire can be connected to a port.
# circuits
Right-click the mount with a programmed **Functional Circuit** to insert it. Sneak and right-click with an empty hand to remove it.
When a packet arrives, the mount runs the stored expressions in the same variable order as the [Arithmetic Logic Machine](arithmetic_logic_machine.md). Each expression can use values written by earlier expressions. The result leaves through the output port with its original color and address.
An [empty mount] stops packets. An [unprogrammed circuit] forwards them unchanged.
