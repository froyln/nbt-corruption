# NBT corruption in Minecraft Java 26.4.1

Makes a chest swap its contents for items it never had (command blocks, bedrock, barriers) without a full disk and without a second Minecraft. The game runs with very little memory, so it fails to save one small piece of the chest.

![Swapped chest](guide/result.png)

- [guide/GUIDE.md](guide/GUIDE.md): step-by-step guide, with the ready-made world and options file. It worked in 3 of 11 tries.
- [METHOD.md](METHOD.md): how the bug works, every version tried, and the results.
- [memory-search/](memory-search/): the code, scripts and raw results from the tests. The scripts use paths from the computer they were written on.
- [Splice.java](Splice.java): test code for the first version, which uses a file size limit.

Not tested: starting it through a launcher, Windows or Mac, and survival. With a normal 2 GB memory limit there is no confirmed swap yet.

Crashes and lost chunks are expected. Only use it with worlds you can afford to lose.
