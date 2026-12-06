say CFMTEST_LOAD_RAN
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
