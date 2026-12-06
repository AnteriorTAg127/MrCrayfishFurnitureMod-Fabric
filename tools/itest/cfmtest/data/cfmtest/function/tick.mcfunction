scoreboard objectives add cfmtest dummy
scoreboard players add #ticks cfmtest 1
execute if score #ticks cfmtest matches 100 run function cfmtest:diag
execute if score #ticks cfmtest matches 480 run function cfmtest:verify
