#!/bin/bash
cd /tmp/nbt-test/w; timeout 100 ~/.local/share/PrismLauncher/java/java-runtime-epsilon/bin/java --sun-misc-unsafe-memory-access=allow -Xmx2048m -XX:+UseZGC -Xlog:gc:file=sy$1$2.gc -cp "out:$(cat cp)" Sync sy$1$2 12 $1 ${3:-32} $2 $4 2>&1 | grep '^\[free\|^times\|Error\|^carts'; grep Major sy$1$2.gc | tail -1 | cut -c1-120; rm -rf sy$1$2 sy$1$2.gc
