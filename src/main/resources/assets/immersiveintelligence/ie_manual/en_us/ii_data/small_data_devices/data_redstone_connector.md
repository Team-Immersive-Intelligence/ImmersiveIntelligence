# meta
Data-Redstone Connector
Both. Both is good.
# intro
|[crafting]{source:"device"}|
The **Data-Redstone Connector** is a compact, simpler alternative to the [Redstone Interface](redstone_interface.md) that allows bridging a [Data Network](data_main.md) to [bundled redstone wiring](wiring#redstoneWires).
Due to the limits of the circuitry used to make it, it can convert only one data variable and redstone color according to its settings.
# connector
Place the **Connector** on the face of the block that should receive its output. Attach a [Data Cable](data_wiring.md#data_cable) to the data terminal for [Data to redstone], or a bundled redstone wire to the redstone terminal for [Redstone to data].
<br>
Open the connector's interface and use the switch to choose a direction. Select a redstone color, a variable letter and a conversion mode.
# conversion
In [Redstone to data] mode, a change on the selected wire color sends a packet containing the chosen variable to the attached block. In [Data to redstone] mode, a packet containing that variable powers the attached block. For example, in [Boolean] mode, a value of [true] produces a signal of strength [15].
In [Data to redstone] mode, choose [Constant] to hold the converted level, or select a pulse of [1 tick] or [10 ticks]. Each non-zero conversion restarts the pulse timer.
