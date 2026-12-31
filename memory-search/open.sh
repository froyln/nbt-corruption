#!/bin/bash
S=/tmp/nbt-test; cd $S; H=$1; rm -rf op; mkdir -p op/saves; cp game/options.txt op/; cp -r $H op/saves/Bait; rm -f op/saves/Bait/session.lock
export DISPLAY=:95; Xvfb :95 -screen 0 1000x640x24 >/dev/null 2>&1 & X=$!; sleep 1
env -u WAYLAND_DISPLAY SDL_VIDEODRIVER=x11 LIBGL_ALWAYS_SOFTWARE=1 ~/.local/share/PrismLauncher/java/java-runtime-epsilon/bin/java -Xms512m -Xmx2048m --sun-misc-unsafe-memory-access=allow --enable-native-access=ALL-UNNAMED -cp "$(cat w/clientcp)" net.minecraft.client.main.Main --username Someone --version 26.4.1 --gameDir $S/op --assetsDir $S/assets --assetIndex 36 --uuid 5f3c1b2a7d6e4f8091a2b3c4d5e6f708 --accessToken 0 --versionType release --width 1000 --height 640 --quickPlaySingleplayer Bait > op/log 2>&1 & P=$!
for i in $(seq 50); do grep -q 'joined the game' op/log && break; sleep 1; done; sleep 5
for w in $(xdotool search --class '.*'); do xdotool windowmove $w 0 0 2>/dev/null; xdotool windowfocus $w 2>/dev/null; done
say(){ xdotool key slash; sleep .8; xdotool type --delay 30 "$1"; sleep .2; xdotool key Return; sleep 1.2; }
say 'setblock 1606 64 809 stone'; say 'tp @e[type=minecraft:chest_minecart] 1625.5 70 790.5'; say 'gamemode creative'; say 'tp @s 1606.5 65 809.5 180 34'; sleep 1; xdotool click 3; sleep 2; import -window root chest-guide.png
grep -a CHAT op/log | tail -4 | cut -c1-140; kill -9 $P $X
