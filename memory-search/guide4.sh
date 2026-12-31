#!/bin/bash
# guide.sh LANE HEAP : start like Prism would, press Escape until the game is dead or 60 s passed, then look at the saved file
S=/tmp/nbt-test; cd $S; I=$1; D=:9$I; G=$S/u$I; JV=~/.local/share/PrismLauncher/java/java-runtime-epsilon/bin/java
rm -rf $G; mkdir -p $G/saves; cp game/options.txt $G/options.txt; cp -r Bait-pack "$G/saves/Bait"; export DISPLAY=$D
Xvfb $D -screen 0 1000x640x24 >/dev/null 2>&1 & X=$!; disown $X; sleep 1
env -u WAYLAND_DISPLAY SDL_VIDEODRIVER=x11 LIBGL_ALWAYS_SOFTWARE=1 $JV -XX:+UseZGC -XX:+UseCompactObjectHeaders -XX:+UseStringDeduplication -XX:StackShadowPages=32 -XX:+UnlockDiagnosticVMOptions -XX:-UseBASE64Intrinsics -Xms128m -Xmx$2m --sun-misc-unsafe-memory-access=allow --enable-native-access=ALL-UNNAMED -cp "$(cat w/clientcp)" net.minecraft.client.main.Main --username Someone --version 26.4.1 --gameDir $G --assetsDir $S/assets --assetIndex 36 --uuid 5f3c1b2a7d6e4f8091a2b3c4d5e6f708 --accessToken 0 --versionType release --width 1000 --height 640 --quickPlaySingleplayer Bait > $G/log 2>&1 & P=$!; disown $P
for i in $(seq 60); do grep -q 'joined the game' $G/log && break; kill -0 $P 2>/dev/null || break; sleep 1; done; grep -q 'joined the game' $G/log && J=yes || J=no
for w in $(xdotool search --class '.*'); do xdotool windowmove $w 0 0 2>/dev/null; xdotool windowfocus $w 2>/dev/null; done
T=$SECONDS; W="nothing happened"; Z(){ grep -a -o "oversized chunk \[100, 50\] ([0-9]* bytes) to external file [^ ]*region" $G/log | grep -o "([0-9]*" | tr -d "("; }
small(){ Z | awk '$1<8296700 && $1>8290000{f=1} END{exit !f}'; }
(while sleep 2.5; do xdotool key Escape; done) & K=$!; disown $K
while [ $((SECONDS-T)) -lt 40 ]; do small && { W="small number, stopped"; break; }; grep -a -q "Game crashed" $G/log && { W=crashed; break; }; kill -0 $P 2>/dev/null || { W=closed; break; }; sleep .1; done; e=$((SECONDS-T)); sleep .3; kill -9 $P $K $X 2>/dev/null; sleep .5
W="$W [$(Z | sort | uniq -c | awk '{print $2"x"$1}' | tr "\n" " ")]"
F=$G/saves/Bait/dimensions/minecraft/the_nether/region/c.100.50.mcc; R=$(cd w; $JV --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow -Dtb=1 -Dib=1 -Xmx400m -XX:+UseSerialGC -cp "out:$(cat cp)" PutBig look $F 2>&1 | grep mcc)
case "$R" in *repeating_command_block*barrier*) R="SWAPPED"; cp -r $G/saves/Bait $S/guide-hit-$2-$I;; *unreadable*) R="chunk lost";; *green_glazed*) R="unchanged";; esac
echo "$2 MB: joined $J, $W after ${e}s, final file: $R"
