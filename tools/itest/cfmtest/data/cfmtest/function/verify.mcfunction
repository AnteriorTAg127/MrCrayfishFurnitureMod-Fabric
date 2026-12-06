say CFMTEST_VERIFY
execute if block 0 -50 0 minecraft:air run say CFMTEST_IS_AIR
execute if block 0 -50 0 cfm:toaster run say CFMTEST_IS_TOASTER
execute positioned 0.5 -50.0 0.5 if entity @e[type=minecraft:item,distance=..12] run say CFMTEST_PASS_TOAST
execute positioned 0.5 -50.0 0.5 unless entity @e[type=minecraft:item,distance=..12] run say CFMTEST_FAIL_TOAST
execute positioned 0.5 -50.0 0.5 if entity @e[type=minecraft:item,distance=..12,nbt={Item:{id:"cfm:item_toast"}}] run say CFMTEST_PASS_TOAST_TYPE
execute if block 9 -50 0 cfm:oven run say CFMTEST_PASS_OVEN_BLOCK
execute if data block 9 -50 0 {Items:[{Slot:4b,id:"minecraft:cooked_beef"}]} run say CFMTEST_PASS_OVEN
execute unless data block 9 -50 0 {Items:[{Slot:4b,id:"minecraft:cooked_beef"}]} run say CFMTEST_FAIL_OVEN
execute if data block 3 -50 0 Items[0] run say CFMTEST_PASS_PERSIST
execute unless data block 3 -50 0 Items[0] run say CFMTEST_FAIL_PERSIST
execute if block 6 -50 0 cfm:fire_alarm_on run say CFMTEST_PASS_ALARM
execute unless block 6 -50 0 cfm:fire_alarm_on run say CFMTEST_FAIL_ALARM
execute if block 6 -51 0 minecraft:redstone_lamp[lit=true] run say CFMTEST_PASS_ALARM_POWER
execute unless block 6 -51 0 minecraft:redstone_lamp[lit=true] run say CFMTEST_FAIL_ALARM_POWER
execute if data block 12 -50 0 {Items:[{Slot:4b,id:"minecraft:cooked_beef"}]} run say CFMTEST_PASS_MICROWAVE
execute unless data block 12 -50 0 {Items:[{Slot:4b,id:"minecraft:cooked_beef"}]} run say CFMTEST_FAIL_MICROWAVE
execute if data block 15 -50 0 {Items:[{Slot:4b,id:"minecraft:cooked_porkchop"}]} run say CFMTEST_PASS_GRILL
execute unless data block 15 -50 0 {Items:[{Slot:4b,id:"minecraft:cooked_porkchop"}]} run say CFMTEST_FAIL_GRILL

execute unless data block 6 -50 2 Lights[0] run say CFMTEST_FAIL_LIGHT_SWITCH
execute if data block 6 -50 2 Lights[0] run say CFMTEST_PASS_LIGHT_SWITCH
execute if data block 9 -50 3 Washing run say CFMTEST_WASH_RUNNING
execute store result score #rem cfmtest run data get block 9 -50 3 TimeRemaining
execute if score #rem cfmtest matches 1..4999 run say CFMTEST_PASS_WASH
say CFMTEST_DONE

execute if data block 12 -50 3 {DrinkCount:6} run say CFMTEST_PASS_BLENDER
execute unless data block 12 -50 3 {DrinkCount:6} run say CFMTEST_FAIL_BLENDER
