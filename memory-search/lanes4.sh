#!/bin/bash
cd /tmp/nbt-test
(for h in 352 354 351 353 352 355; do ./guide4.sh 1 $h; done) & (sleep 3; for h in 353 352 350 352 354 351; do ./guide4.sh 2 $h; done) & wait
