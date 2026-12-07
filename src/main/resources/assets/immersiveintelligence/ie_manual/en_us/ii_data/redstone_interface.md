# meta
Redstone Interface
The Equivalent Exchange
# intro
@hammer;level_circuits
|[multiblock]{mb:"II:RedstoneDataInterface"}|
The **Redstone Interface** is a device bridging the old but still used [redstone](redstoneWires) with the [Data system](data_main.md).
|[text]{mb:"II:RedstoneDataInterface"}|
# details
The machine consists of several parts, but key parts are the [data input port], on which a [data connector](data_wiring.md#connector) has to be placed and the [redstone output connector](redstoneWires#1) to which you can attach a [wire](wiring#redstoneWires).
# interface
In the user interface there are two sections: data to redstone and the opposite.
Add a rule and use the dropdowns to choose a variable, a redstone colour and a conversion mode.
For data to redstone rules, select a constant output, a 1-tick pulse or a 10-tick pulse. A constant output holds the converted level until the next packet. Each non-zero conversion retriggers a pulse.
Use the remove button on a rule to delete it. For one variable and one colour, use the [Data-Redstone Connector](data_redstone_connector.md).