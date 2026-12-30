# meta
Flow Battery
Power by the bucket
# intro
@hammer;level_advanced_industrial
|[multiblock]{mb:"II:FlowBattery"}|
The **Flow Battery** stores electricity in a liquid electrolyte. To store more energy, connect a larger tank.
|[text]{mb:"II:FlowBattery"}|
# details
Prepare discharged electrolyte in a [Mixer]. Feed it into the front inlet and supply power from above. Each mB takes <config;i;flow_battery_charge_cost> IF to charge. Draw charged fluid from the other front port.

To recover power, set the top ports to output. The rear inlet takes charged fluid and the rear outlet returns discharged fluid. Empty both tanks before changing electrolytes.
# interface
Chromium and iron return <config;i;flow_battery_chromium_iron_efficiency>% of the energy, iron chloride <config;i;flow_battery_iron_chloride_efficiency>%, lead acid <config;i;flow_battery_lead_acid_efficiency>% and zinc chloride <config;i;flow_battery_zinc_chloride_efficiency>%.

Use the numbered buttons to switch each power port between input, output and off. From the front, ports 1 to 4 run from the left side across the back to the right side. A mirrored battery reverses this order.

With both inputs and outputs, the battery charges above half buffer capacity and discharges below it. A redstone signal stops power transfer and conversion.
# data_input
**Data input**<br>
|[data_variable]{type:"string", direction:"in", letter:"c", name:"Command", description:"Use set_input, set_output or set_none for one port. Use set_all_input, set_all_output or set_all_none for all four."}|
|[data_variable]{type:"integer", direction:"in", letter:"p", name:"Power Port", description:"Port number from 1 to 4 for a single port command."}|

Send a query in **c** to receive the answer in **c**. To ask several questions, set **c** to **callback** and put each query in a separate variable.
# data_callback
Callback Variables
|[data_callback]{type:"integer", name:"get_energy", label:"Energy Stored", returns:"Energy in the buffer (IF)"}|
|[data_callback]{type:"integer", name:"get_fluid_inert", label:"Discharged Fluid", returns:"Discharged electrolyte (mB)"}|
|[data_callback]{type:"integer", name:"get_fluid_active", label:"Charged Fluid", returns:"Charged electrolyte (mB)"}|
|[data_callback]{type:"float", name:"get_ratio", label:"Efficiency", returns:"Fraction of energy recovered, or zero when empty"}|
|[data_callback]{type:"string", name:"get_port_config1", label:"Power Port", returns:"input, output or none. Replace 1 with 2, 3 or 4 for the other ports."}|
