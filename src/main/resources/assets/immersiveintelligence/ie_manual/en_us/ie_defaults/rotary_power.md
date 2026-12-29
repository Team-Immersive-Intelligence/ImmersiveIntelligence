# meta
Rotary Power
Things Start Turning
# torque_and_speed
|[scenario]{source:"rotary_belt",h:48}|
<br>Rotary power is a simpler and cheaper alternative to [electrical energy](wiring).
Rotary devices transmit [Speed] in degrees per tick ([D/t]) and [Torque] in Immersive Torque ([IT]).
[Speed] measures how fast a rotary shaft turns, while [Torque] measures how much turning force it supplies.
# torque_and_speed2
|[crafting]{source:"tachometer"}|
The **Tachometer** is a tool used to measure the [Speed] and [Torque] of rotary devices, analogous to a [Voltmeter](wiring#wiringVoltmeter) for electric circuits.
# limits
To operate efficiently, rotary-powered machines such as the [Sawmill](sawmill.md), Rotary Mill, [Mechanical Pump](mechanical_pump.md) and [Skycrate Stations](skycrate_system.md) require both values to be **in a specified range**.
If the [Torque] or [Speed] values surpass the limits of the machine, it starts to break, producing sparks. **After <config;i;rotary_machine_overload_ticks> consecutive ticks of overload, the machine can break or even explode.**
To prevent this, power should be adapted to the device's limits using a [Gearbox](rotary_power.md#gearboxes).
# transmissions
|[crafting]{source:"transmission"}|
Transmission Boxes connect a rotary power source such as a [windmill](generator#generator2) or [waterwheel](generator#generator1) to a rotary power network. A Transmission Box can also drive a [dynamo](generator#generator0) from the network.
<br>Connect the power source to the [input] ([blue]) face and take power from the [opposite] ([orange]) face.
# gearboxes
|[crafting]{source:"gearbox"}|
[Gearboxes] are used to distribute rotary power between multiple sources and destinations.
Each face of the gearbox can be configured as input, output or closed with an [Engineer's Hammer](introduction#introductionHammer).
To operate at full efficiency, a Gearbox requires 3 [gears](#gears) to be installed inside.
# merging1
A [Gearbox](#gearboxes) can combine several power sources into one drive. It adds the [Torque] of all the running inputs and takes its [Speed] from the slowest of them.
<br>After gearing, the **Gearbox** divides the [Torque] equally between its connected outputs. Each receives the same [Speed]. An idle machine still takes a share of the [Torque].
<br>If an output feeds back into its own input, **the gearboxes in the loop transmit no power**.
# merging2
**Let's look at an example:**
<br>One rotary power source supplies [16 IT] at [80 D/t] and another supplies [8 IT] at [40 D/t]. At 1:1 gearing and full efficiency, the **Gearbox** delivers [24 IT] at [40 D/t].
With **two** connected outputs, each receives [12 IT] at [40 D/t].
<br>A separate **Gearbox** on the faster source can convert its extra speed into torque before the two inputs meet.
# wheels
|[crafting]{source:"wheels"}| **Wheels** are pulleys that connect rotary devices by driving a [belt](#belts), they are the equivalent of [wires](wiring) for rotary connections.
Connecting two **wheels** of different size changes the output's torque to speed ratio, a smaller wheel driven by a larger wheel turns faster and supplies less torque.
# belts
|[item_display]{source:"belt"}|
<br>**Motor Belts** are used to join two aligned wheels. Each wheel can be connected with only one belt.
A longer **belt** loses more [Torque]. The **belt** rating applies at both wheels before this loss.
<br>**An overloaded belt snaps after <config;i;motor_belt_overload_ticks> consecutive ticks above its torque rating.**
# belt_materials1
|[crafting]{source:"belt_cloth"}|
<br>**Cloth belts** are inexpensive belts for short runs between iron or steel wheels. **They have the lowest torque rating.**
# belt_materials2
|[crafting]{source:"belt_steel"}|
<br>**Steel tracks** carry heavy loads between two steel wheels. **They have the highest torque rating.**
Of the three materials, steel loses the largest share of its torque when each is used at its maximum length.
# belt_materials3
|[crafting]{source:"belt_rubber"}|
<br>**Rubber belts** fit both iron and steel wheels.
They reach further and carry more torque than cloth belts, and have the lowest torque loss of the three materials.
# axles
|[crafting]{source:"axles"}| **Axles** are an alternative rotary power transmission method, especially useful for vertical connections. **Axles** have a higher torque loss in comparison to belts and wheels, but are cheaper to construct.
# gears
|[item_display]{source:"gears"}| **Gears** set the ratio between the inputs and outputs of a [Gearbox](#gearboxes). Gearing down gives more torque at the cost of a lower speed.
The Gearbox averages the torque multipliers across its three slots. Empty slots count as a zero and an empty Gearbox transmits no power.
