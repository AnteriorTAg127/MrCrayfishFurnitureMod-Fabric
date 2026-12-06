say CFMTEST_VERIFY
execute if block 0 -50 0 minecraft:air run say CFMTEST_IS_AIR
execute if block 0 -50 0 cfm:toaster run say CFMTEST_IS_TOASTER
execute positioned 0.5 -50.0 0.5 if entity @e[type=minecraft:item,distance=..3] run say CFMTEST_PASS_TOAST
execute positioned 0.5 -50.0 0.5 unless entity @e[type=minecraft:item,distance=..3] run say CFMTEST_FAIL_TOAST
execute positioned 0.5 -50.0 0.5 if entity @e[type=minecraft:item,distance=..3,nbt={Item:{id:"cfm:item_toast"}}] run say CFMTEST_PASS_TOAST_TYPE
execute if data block 3 -50 0 Items[0] run say CFMTEST_PASS_PERSIST
execute unless data block 3 -50 0 Items[0] run say CFMTEST_FAIL_PERSIST
