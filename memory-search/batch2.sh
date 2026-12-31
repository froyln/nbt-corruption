#!/bin/bash
cd /tmp/nbt-test; JV=~/.local/share/PrismLauncher/java/java-runtime-epsilon/bin/java
lane(){ I=$1; shift; for h in "$@"; do r=$(./trial2.sh $I ${h}m 30 world-try esc 2>&1 | grep -o 'saves.*'); echo "[$h] $r"; for f in $(find g$I/saves/w/dimensions/minecraft/the_nether/region -name 'bad*'); do n=hits2/$h-$(basename $f); cp $f $n; (cd w; $JV --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow -Dtb=1 -Dib=1 -Xmx400m -XX:+UseSerialGC -cp "out:$(cat cp)" PutBig look ../$n | cut -c1-330); done; done; }
lane 1 353 356 359 354 357 355 352 358 & sleep 1; lane 2 354 357 360 352 355 358 353 356 & sleep 1; lane 3 355 358 352 356 353 361 357 354 & wait; echo DONE
