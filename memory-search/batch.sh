#!/bin/bash
cd /tmp/nbt-test
lane(){ I=$1; W=$2; M=$3; shift 3; for r in 1 2; do for h in "$@"; do echo "lane$I $W $M $(./trial.sh $I ${h}m 40 $W $M 2>&1 | tr '\n' ' ')"; done; done; }
lane 1 world-fill esc 355 365 375 385 395 & lane 2 world-fill reload 370 385 400 420 440 & lane 3 world-cb reload 315 322 329 336 342 & wait; echo DONE
