say CFMTEST_LOAD_RAN
fill -3 -51 -3 18 -51 4 minecraft:stone
say CFMTEST_FLOOR
forceload add 0 0
setblock 0 -50 0 cfm:toaster[facing=north]
data merge block 0 -50 0 {Items:[{Slot:0b,id:"cfm:item_bread_slice",count:1}],Toasting:1b,ToastTime:0}
setblock 3 -50 0 cfm:cabinet_oak[facing=north]
data merge block 3 -50 0 {Items:[{Slot:0b,id:"minecraft:stone",count:7},{Slot:5b,id:"cfm:item_hammer",count:1}]}
say CFMTEST_PLACED
scoreboard players set #ticks cfmtest 0
scoreboard players set #phase cfmtest 0
say CFMTEST_TIMER_RESET
setblock 6 -50 0 cfm:fire_alarm_off[facing=north]
setblock 6 -51 0 minecraft:redstone_lamp
setblock 6 -49 1 minecraft:netherrack
setblock 6 -48 1 minecraft:fire
say CFMTEST_ALARM_SETUP
setblock 9 -50 0 cfm:oven[facing=north]
data merge block 9 -50 0 {Items:[{Slot:0b,id:"minecraft:beef",count:1},{Slot:3b,id:"minecraft:coal",count:1}]}
say CFMTEST_OVEN_SETUP
setblock 12 -50 0 cfm:microwave[facing=north]
data merge block 12 -50 0 {Items:[{Slot:0b,id:"minecraft:beef",count:1}]}
setblock 15 -50 0 cfm:grill[facing=north]
data merge block 15 -50 0 {Items:[{Slot:0b,id:"minecraft:porkchop",count:1},{Slot:3b,id:"minecraft:coal",count:1}]}
say CFMTEST_COOKER_SETUP
setblock 6 -50 2 cfm:light_switch_off[facing=north]
data merge block 6 -50 2 {Lights:[L;1374389546958L]}
say CFMTEST_LIGHT_SWITCH_SETUP
setblock 9 -50 3 cfm:washing_machine[facing=north]
data merge block 9 -50 3 {Items:[{Slot:0b,id:"minecraft:leather_boots",count:1},{Slot:4b,id:"cfm:item_soap_water",count:1}],Washing:1b,TimeRemaining:5000,Progress:0}
say CFMTEST_WASH_SETUP

# blender with a known smoothie recipe, blending from the first tick
setblock 12 -50 3 cfm:blender[facing=north]
data merge block 12 -50 3 {Blending:1b,Progress:0,Item0:{id:"minecraft:apple",count:1},Item1:{id:"minecraft:carrot",count:1},Item2:{id:"minecraft:melon_slice",count:1}}
say CFMTEST_BLENDER_PLACED
