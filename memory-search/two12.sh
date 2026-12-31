#!/bin/bash
# two.sh A B : 2 GB runs with A and B books
cd /tmp/nbt-test/w; JB=~/.local/share/PrismLauncher/java/java-runtime-epsilon/bin/java; CP="out:$(cat cp)"
one(){ [ -d ../world-b12-$1 ] || { cp -r ../world-b12 ../world-b12-$1; $JB --sun-misc-unsafe-memory-access=allow -Xmx1300m -cp "$CP" Ballast ../world-b12-$1/dimensions/minecraft/the_nether $1 x >/dev/null 2>&1; }; (cd ..; echo "books $1: $(./trial12.sh $2 2048m 36 world-b12-$1 esc 1.0 2>/dev/null | grep -o 'saves.*')"; grep -a -A12 'IO-Worker.*ERROR' g$2/log | grep -oE 'flushBuffer|BufferedOutputStream.write|FilterOutputStream.close' | tr '\n' ' '; echo); for f in $(find ../g$2 -path '*region*' -name 'bad*'); do cp $f ../hits2/2g33-$1-$(basename $f); $JB --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow -Dg=12 -Dtb=1 -Dib=1 -Xmx500m -cp "$CP" PutBig look $f | cut -c1-330; done; }
one $1 4 & sleep .5; one $2 5 & wait
