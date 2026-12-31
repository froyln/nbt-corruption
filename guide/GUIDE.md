# Swapped chest in Minecraft 26.4.1: low-memory guide

No full disk, no second Minecraft. Minecraft runs with very little memory, so it fails to save one small piece of a chest. After reloading, that chest holds command blocks, bedrock, barriers and other items it never had.

It does not work every time. In my tests with exactly these files, **3 of 11 tries** worked. Expect several tries of about a minute each. Many tries end in a crash. That is normal.

## What is in this folder

- `saves/Bait`: the ready-made world (it shows as "New World" in the game)
- `options.txt`: the game settings I tested with. Other settings use a different amount of memory.

## Set up (once)

1. In Prism, click **Add Instance**, choose **26.4.1** with no mod loader, and name it `Bait`. Do not use an instance with worlds you care about.
2. Start it once, close it at the title screen.
3. Select the instance, click **Folder**, and open the `minecraft` (or `.minecraft`) folder inside.
4. Copy `options.txt` into it and let it replace the old one.
5. Copy `Bait` from this folder's `saves` into that folder's `saves`.
6. In Prism, select the instance, then **Edit > Settings > Java**:
   - Turn on **Memory**. Minimum: `128`. Maximum: `352`.
   - Turn on **Java arguments** and paste:

```
-XX:+UseZGC -XX:+UseCompactObjectHeaders -XX:+UseStringDeduplication
```

## Do it

1. Start the instance and open its log: **Edit > Minecraft Log**. Keep the log visible next to the game.
2. Open the world. You are floating in the Nether. Do not move.
3. Press **Escape** about every 2.5 seconds, for up to 40 seconds. Every pause saves the chunk.
4. Watch the log for lines like this one, with `region` in the path:

```
Saving oversized chunk [100, 50] (8296953 bytes) to external file ...
```

| Number in the line | Meaning |
|---|---|
| `82969..` | Normal save. Keep pressing Escape. |
| **`82964..`** | **It worked. Stop pressing Escape and click Kill in Prism right away.** |
| Anything else | Not a swap. Keep going. |

Do **not** use "Save and Quit" after seeing `82964`. Another save can write the chest correctly again and undo the swap.

If the game crashes or 40 seconds pass without `82964`, close the game, delete `Bait` from the instance's `saves`, copy it in again from this folder, and retry.

## Open the chest

1. In the Java settings, change the maximum memory to `2048`.
2. Start the game, open the world, and run these commands one at a time:

```
/setblock 1606 64 809 stone
/tp @e[type=minecraft:chest_minecart] 1625.5 70 790.5
/gamemode creative
/tp @s 1606.5 65 809.5 180 34
```

3. Right-click. You are looking at the chest. It should look like `result.png`.

If the chest only has books, the swap did not happen or was undone. Start again with a fresh copy of the world.

## If it never works

- **Crash before any `82969` line:** raise the maximum memory by 2, for example to `354`.
- **40 seconds pass and nothing fails, several times in a row:** lower it by 2, for example to `350`.
- Successful tries were at 350, 352 and 353.

## What I did not test

- Starting it through Prism. I ran the same game version and Java directly, on this computer, without a real screen or graphics card. The right memory number may be a little different in Prism.
- Windows, Mac or another Linux. The books are measured for the compression library on this computer. Elsewhere the text may need to be recalculated.
- Survival. The world was made with commands and the books were written by a tool.
