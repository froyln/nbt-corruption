# NBT corruption in Minecraft Java 26.4.1: one game, disk not full

Status: the out-of-memory version was triggered in the running game (section 10). The file size limit version was tested on the save code only (section 6).

## 1. The bug

`RegionFile.write` saves a chunk like this (26.4.1, decompiled and shortened):

```
slot = usedSectors.allocate(sectorsNeeded)     // first free gap; the old copy stays in place
file.write(data, slot * 4096)                  // the return value is ignored
offsets[chunk] = slot; writeHeader()           // the table now points to the new slot
usedSectors.free(oldSlot)
```

`FileChannel.write` may write fewer bytes than asked and only report it through its return value. The game never looks. It then points the table at a chunk whose end was never written. Whatever was in those sectors before is now the end of the chunk.

What was there before is usually **an older copy of the same chunk**. Each save goes to the first free gap and frees the previous one, so a chunk that keeps its size alternates between two slots.

    start of the new save + end of the save before last = one chunk

## 2. Why a full disk triggers it

When only part of a write fits, the system writes that part and returns a short count. Only the next write fails with "No space left on device". The game sees no error for the first one.

Tested with the real 26.4.1 classes on a full 400 KB RAM disk: the save logged no error and left 8187 of 15971 bytes.

The file system decides what the missing end looks like (reasoned, not tested):

- **Copy-on-write (btrfs, ZFS):** overwriting needs new space too, so old data stays behind the cut. This gives the useful mix.
- **ext4 and similar:** overwriting existing sectors needs no space. Only writes that grow the file are cut, there is no old data behind them, and the chunk is simply lost.

A full disk is a poor tool: the cut lands wherever space ran out, and every other file fails too.

## 3. The replacement: a file size limit

Linux can limit how large a file one process may write (`RLIMIT_FSIZE`). A write that crosses the limit is cut **exactly at that byte** and returns a short count, the same thing a full disk does. `prlimit` changes it on a running game, without root, and can undo it.

- Writes that end below the limit work normally.
- A write that crosses it is cut silently. This is the one we want.
- A write that starts above it fails with "File too large". The game logs it and carries on.

The second game window is not needed because the old data comes from the chunk's own earlier save. In 26.4.1 it would not work anyway: `session.lock` is now a real operating system lock.

## 4. From a cut to different items

Chunks are compressed. A repeated word is stored as "copy N bytes from D bytes back".

1. Book 1 holds the names of 21 ordinary items (baits). The items sit behind it, so their ids are stored as copies from the book.
2. Book 1 is swapped for a book with 21 unobtainable ids (prizes) at the same positions.
3. That save is cut inside book 2, which is only junk text. The new book is in the part that was written. The items come from the old save, and their "copy from D back" now reads the new book.

Unlike the 1.12.2 method, nothing shifts and nothing is random. The planner picks the free letters of the new book so that:

- both saves compress to the same Huffman table and the same number of bits before the junk, so the old end fits the new start;
- the Adler-32 checksum of the result is correct. There is no 512-byte window to hit.

The game clock does not matter either. `block_entities` is written before `LastUpdate` and `InhabitedTime`, and the junk fills the first compressed block, so the clock cannot affect it.

| Goes in | Comes out | Goes in | Comes out |
|---|---|---|---|
| Green Glazed Terracotta | Repeating Command Block | Oak Door | Farmland |
| Nether Brick Stairs | Chain Command Block | Cobbled Deepslate Slab | Command Block Minecart |
| Jungle Stairs | Command Block | Oak Fence Gate | Knowledge Book |
| Dark Oak Stairs | Structure Block | Red Sandstone Stairs | Reinforced Deepslate |
| Feather | Barrier | Bread | Vault |
| Redstone Torch | Structure Void | Stone Brick Stairs | Petrified Oak Slab |
| Lantern | Bedrock | Crafting Table | Infested Stone |
| Compass | Spawner | Acacia Stairs | Trial Spawner |
| Cobblestone Wall | End Portal Frame | Iron Shovel | Debug Stick |
| Ladder | Jigsaw Block | Birch Log | Dirt Path |
| Stick | Light | | |

Counts are kept. To change the list, edit `PAIRS` in `Splice.java`; both ids need the same length.

## 5. Procedure (Linux)

> **Work on a copy of the world.** While the limit is on, any file the game writes across that byte is cut as silently as the chest.

You need 3 books and quills, one single chest, one lever and the 21 items.

Run the planner with the Java that runs the game, because it must reproduce the game's compression exactly. With Prism that is `~/.local/share/PrismLauncher/java/java-runtime-epsilon/bin/java`, written as `java` below. `REGION` is the End's `r.X.Z.mca`, and `CX CZ` are the chunk coordinates from F3.

1. **Place.** Pick an End chunk that is almost void. Put the chest and the lever in it, with no other block entities. Quitting and rejoining once avoids a half-generated neighbourhood.
2. **Text.** `java Splice.java text > books.txt` gives about 93 pages of 250 characters. That is the most that always fits on a page.
3. **Write.** Copy the pages into book 1 and book 2. Do not sign them. This loop puts one page at a time on the clipboard (Wayland), Enter for the next:

   ```bash
   grep -v '^BOOK' books.txt | while read -r p; do printf %s "$p" | wl-copy; read -r _ </dev/tty; done
   ```

4. **Fill the chest.** Book 1 in the first slot, book 2 in the second, then the items in the order of `PAIRS`.
5. **Save twice.** Flick the lever, press ESC (pausing saves), go back, and do both once more. Now both slots hold the same chest.
6. **Plan.** Stay paused and run `java Splice.java plan REGION CX CZ > plan.txt`. If it says NOT READY, repeat step 5.
7. **Swap book.** Write book 3: the first pages as in book 1, the pages listed in `plan.txt` replaced. Keep it in hotbar slot 1. Do not touch the chest or the lever.
8. **Limit.** Press ESC and run `java Splice.java limit REGION CX CZ plan.txt`. It checks again and prints the number for this moment. Find the game with `pgrep -af java`, then:

   ```bash
   prlimit --pid PID --fsize=LIMIT:
   ```

   The colon at the end matters: it keeps the hard limit, so you can undo this.
9. **Swap.** Unpause, open the chest, point at book 1 and press `1`. Close the chest, press ESC, then Save and Quit to Title. Do nothing else in between: a second save would write a complete chest over the result.
10. **Undo the limit:**

    ```bash
    prlimit --pid PID --fsize=unlimited:
    ```

11. **Check.** `java Splice.java check REGION CX CZ` lists PRIZE or bait for each item. Then join and take the items out.

If the check still shows baits, the save was not cut: swap the books back and start again at step 5. If it cannot read the chunk, restore the copy.

## 6. What was tested

Tested by running the unmodified 26.4.1 classes (`RegionFileStorage`, `RegionFile`, `NbtIo`) outside the game, with the real `prlimit`:

- Every run that reached the swap gave 21 of 21 prizes, on several independent book sets. The write reported no error and the game's reader accepted the chunk.
- All 21 results are registered items in 26.4.1.
- A second save after the swap brings the baits back.
- Writes beyond the limit throw an exception and Java keeps running.
- The planner refuses when the old copy is missing.

Not tested:

- **The procedure in the running game.** The chunk was built by hand from the game's save code, so a real chunk may contain other words. The planner stops and names them if they would be damaged; add them to `DECOYS`.
- **Loading the items through the full item decoder.** Only the ids and counts were checked.
- **The full-disk variant with old data behind the cut.** That needs a full btrfs volume.
- **Windows and macOS.** `prlimit` is Linux only.

## 7. Is there a version with no outside command?

I did not find one. What I looked at in the code:

| Idea | Result |
|---|---|
| Overlapping sectors, as in 1.12.2 | The allocator reads the table when the file opens and frees old sectors only after the new table is written. One game never overlaps itself. |
| Two games | Blocked by the lock on `session.lock`. |
| Region file beyond 2 GB (`sectorNumber * 4096` overflows) | The bug is there, but 1024 chunks of at most 255 sectors cannot make the file that large. |
| Out of memory during a save | **Works on the real save code.** Turns items into unobtainable ones. **Works in the running game** with a chunk of about 8 MB: 8 of 24 launches. See section 10. |
| Power cut | Can leave old data the same way, but at random. |

So the method above still needs one outside command. Section 8 describes one that needs none, but it has not been triggered in the running game.

## 8. Out of memory during a save

**What happens.** The compressed chunk is collected in a buffer that doubles when it is full. If that doubling fails for lack of memory, the 512 bytes being added are lost. The error then closes the stream, closing it writes out the rest, and the damaged chunk is saved to the region file.

**Forced failures** (buffer refuses to grow, real stream classes), chest chunk of 15,759 compressed bytes:

| Failures in a row | Saved chunk |
|---|---|
| 1 | bytes 7682 to 8193 missing, the rest of that block intact (see "The rewind" below) |
| 2 | 1024 bytes missing from the same place |
| 3 | everything after byte 7682 gone |

**Genuine shortage** (real 26.4.1 `RegionFileStorage`, a second thread filling a small heap, 55 seconds per run):

| Memory manager, heap | Saves | Saved with damage | Clean hole at byte 7682 |
|---|---|---|---|
| ZGC, 300 MB | 2405 | 22 | 22 |
| ZGC, 300 MB, shorter rests | 1893 | 21 | 19 |
| ZGC, 400 MB | 3951 | 14 | 14 |
| G1, 200 MB | 1222 | 1 | 1 |

The launcher file for 26.4.1 lists ZGC as the default on Linux, macOS and current Windows.

This is the same kind of damage as in 1.12.2, bytes missing from the middle, but always the same bytes.

### The layout that survives

Six containers in one chunk, saved in this order:

| # | Block | Content | Purpose |
|---|---|---|---|
| 1 | Chest | One long book | Ends with prize text, bait text and a "hole" page |
| 2 | Named chest | Empty | Swallowed by the hole page; its name sets the distance |
| 3 | Campfire | Empty | Its cooking times are zeros, which close chest 1 correctly |
| 4 | Chest | Nine bait items and a book | **The items that change** |
| 5, 6 | Chests | One book each | Absorb the rewind |

- **Hole page.** 160 characters, chosen so each one takes exactly 32 bits when compressed. The hole is 4096 bits, so it removes exactly 128 characters, or 384 bytes.
- **Landing.** The page then reads 384 bytes too far and ends inside the campfire's zeros. Five zeros close page, book, item and chest, and the chunk continues normally.
- **Swap.** The bait items are stored as "copy the text N bytes back". With 384 bytes gone, that points at the prize text, which sits exactly 384 bytes before the bait text.
- **The rewind.** After the error the game drops its input past byte 65,536 and sends its last buffer again. Chest 6 therefore continues inside chest 5. Both have the same page structure, so this still reads correctly.
- **Checksum.** It is wrong, but the game finishes reading before it gets there. This needs the damaged length to be just past a multiple of 512.

Items: repeating, chain and normal command block, structure block, structure void, bedrock, jigsaw, barrier, farmland.

### Results

- About 60% of random hole pages work, and the rest of the chunk is identical afterwards.
- The chosen texts were picked to tolerate changing save times (39 of 40 for the first one).
- Genuine shortage, real `RegionFileStorage`, new save time on every save, 32 seconds per run:

| ZGC heap | Failed saves | All nine items swapped | Unreadable | Older save still intact |
|---|---|---|---|---|
| 300 MB | 22 | 10 | 3 | 9 |
| 400 MB | 15 | 6 | 3 | 6 |
| 300 MB, shorter rests | 24 | 10 | 2 | 12 |

Chests 1 to 3 lose their content in a swapped save. An unreadable result loses the whole chunk, so this needs a backup.

The search code, the chunk before the save and one swapped region file are in `memory-search/`. It is test code and needs the game's classes and `Splice.java`.

## 9. Test in the running game

Real 26.4.1 client, vanilla, in a separate folder with a new creative world.

| Question | Result |
|---|---|
| Does the game save the containers in the predicted order? | Yes. |
| Does it write the bytes the layout was calculated for? | Yes, 71,481 bytes, identical apart from the save times. |
| Would that save swap if it lost the piece? | Yes, eight items. Checked on the bytes the game wrote. |
| Does the game load a swapped chunk? | Yes. The chest opens and shows all eight items (`memory-search/chest-in-game.png`). The damage was applied by hand here. |
| Does running the game out of memory cause the damage? | **Not seen.** 30 launches in the final batch, roughly 250 saves, no swapped and no damaged chunk. |

**The chunk.** At most about 8 KB may follow the text in chest 5. An End chunk with blocks in it stores about 18 KB of skylight, so it does not fit. A Nether chunk fits if it is completely empty apart from the containers, bedrock and lava included, with no light reaching it and the campfire unlit. That left room for eight bait items (no farmland).

**The trigger.** The runs used heaps of 315 to 440 MB. Memory was filled by a command block adding to command storage, by `/reload`, or both, while pausing to force saves. When memory runs out, the server or render thread usually fails first and the game crashes. It saves on the way out, so a run gives only a few chances. The threads that write chunks did run out of memory in some runs, so the damage is possible in principle, but its chance per run is unknown.

**Shortcuts in this test.** The world used commands. The books were written into the world file by a tool, not typed. The launch used a small memory limit, which is a launcher setting. Nothing here was done in survival or with the default memory.

**Texts are for one chunk only.** They depend on the biome, positions and contents, and about half of all save times work with the texts used here.

## 10. The version that works in the running game

The runs in section 9 needed a 16 KB request to fail, which mostly happens when the whole game is failing. OOM machines (the WaveTech and Infernal setups for update suppression) hold memory steadily just below full, so that one large request fails while small ones still succeed. The same idea works for a chunk save.

**The change.** The save buffer doubles when it is full: 8 KB, 16 KB, ... 8 MB, 16 MB. A chunk that compresses to slightly more than 8,290,304 bytes (8096 x 1024) makes the last doubling a 16 MB request. If about 18 to 27 MB are free, a second large save at the same moment is enough to make it fail. When that second save ends, memory is free again and the rest of the chunk is written. Exactly one piece of 512 bytes is missing.

**The second save** is in the same chunk. Entities are saved by a separate thread, so two chest minecarts with the same amount of books are saved at the same time as the blocks.

**The bait chunk** (Nether, emptied as in section 9), in saved order:

| Position | Container | Contents |
|---|---|---|
| 1608 64 803 | chest | 36 books of 100 pages in 2 shulker boxes, and 1 book of 73 pages. Only there for size. |
| 1610 64 800 | chest | long book, 96 pages, with the hole page last |
| 1606 64 802 | named chest | empty |
| 1610 64 804 | unlit campfire | empty |
| 1606 64 806 | chest | the 8 bait items and a book of 28 pages |
| 1610 64 808 and 1606 64 810 | chests | one book of 5 pages each |

### Results

| Test | Result |
|---|---|
| Bytes saved by the running game against the calculated ones | identical, 10,917,915 bytes before compression, apart from the save times |
| Save times that work with this text | 35 of 40 |
| Running game, 352 to 361 MB, saves forced by pausing | **8 of 24 launches wrote a chest with all eight items** (`memory-search/batch2-results.txt`) |
| One of those files opened in the game | the chest shows all eight items (`memory-search/chest-natural.png`, file `natural-hit-355MB.mcc`) |
| Running game with 2 GB, memory filled by chests of books in the two neighbouring chunks | **no swapped chest yet**, see below |

### With 2 GB

The first 24 runs used a memory limit of about 355 MB. With 2 GB, about 6,200 to 7,000 books in shulker boxes in the neighbouring chunks (each page different) filled the memory from inside the world, and the threads that save chunks ran out of memory there too.

- The 8 MB chunk fails too early in the save. The likely reason is that Java hands out medium-size memory from 32 MB blocks at this limit, so a smaller request fails before the 16 MB one.
- A chunk four times bigger (33 MB, 146 size books, last request 64 MB) fits better. On the save code alone, 5 of 17 saves lost exactly one piece, against 1 of 19 for the 8 MB chunk. Its text works for 37 of 40 save times.
- In the running game, 19 recorded launches with it (`memory-search/batch-2gb-results.txt`): the minecart save was damaged and written in 7 of them, the chest chunk was never swapped, and it was cut off (unreadable) in 1.
- The minecart save usually asks for the large piece second and is the one that fails. The two saves ran up to 8 seconds apart. They would have to be timed so that the chest chunk asks second.

**Why the minecarts lose, and a better load.** With 2 GB full of book pages, one memory cleanup takes about 1.2 seconds. A request only fails if the other save still holds its memory after a cleanup, and the retry only works if that memory is free after the next one. The minecart load used so far also asks for 64 MB, and it usually fails first, which closes the game.

A load that stays under 33 MB never asks for the large piece. Books using only 16 different letters do this (560 books, 30.6 MB saved). In the save code test with 112 MB free, 9 of 12 saves lost exactly the one piece in the chest chunk and the minecart save never failed. With 128 MB free it was 0 of 17, so the free memory has to be right within roughly 15 MB.

In the running game this load had four finished launches and no confirmed swap (`memory-search/batch-2gb-timing-results.txt`). In one, the game logged a chest chunk 500 bytes shorter than normal, which fits the loss of one piece, but the file was not kept, so this is not confirmed.

Every loaded chunk is saved once after loading. For the chunks full of books this needs a lot of extra memory, so the last books should be loaded after that first save, by moving closer to another small chunk of chests.

15 of the 24 games had crashed or closed by the end of the run. A later normal save replaces the damaged one, so the damaged save has to be the last one before the chunk is loaded again.

### Limits

- All swapped chests so far came from runs with a low memory limit, which is a launcher setting.
- The world was built with commands, and a tool wrote the books into the world file. Nothing was done in survival.
- The size books have pages of 985 random characters. The book screen does not accept that many. They need a client mod that writes books, or many more books with shorter pages.
- The books are unsigned, and unsigned books cannot be copied by crafting. Signed books can, but they are stored differently, so the text would have to be calculated again.
- Java used this computer's own compression library (zlib-ng 2.3.3). With another library, for example on Windows, the text has to be calculated again there.
- A failed attempt can lose the chunk: some runs left it unreadable. Use a copy of the world.

Code: `Find7.java` with `Dz.java` and `dz.c` (search), `PutBig.java` (store and compare), `Watch2.java`, `trial2.sh`, `batch2.sh` (runs), `Ballast.java` (books that fill memory), `Carts.java` (minecart load for the 33 MB chunk).

## 11. Guide and how to tell that it worked

Step-by-step version: `guide/GUIDE.md`, with the world and options file. A swap is visible in the game log: the chest chunk is saved as `82964..` bytes instead of `82969..`. The game must be stopped at that moment, because a later save can write the chunk correctly again. With the packaged world and options, 3 of 11 tries ended with a swapped chest (`memory-search/guide-test-results.txt`), and one was opened in the game (`guide/result.png`). With default options, 0 of 4 tries worked.
