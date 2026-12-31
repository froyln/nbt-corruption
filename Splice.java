import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

/**
 * Planner for the short-write splice (Minecraft Java 26.x). It only reads the world, never writes to it.
 *
 *   java Splice.java text                            print the text of the two books
 *   java Splice.java plan  r.X.Z.mca chunkX chunkZ   read the saved chest, print the swap pages and the byte limit
 *   java Splice.java limit r.X.Z.mca chunkX chunkZ plan.txt   new byte limit for text planned earlier, after another save
 *   java Splice.java check r.X.Z.mca chunkX chunkZ   list which prizes and baits the saved chunk now holds
 *
 * Run it with the Java that runs the game: it has to reproduce the game's zlib output byte for byte.
 */
public class Splice {
    /** bait (obtainable), prize (not). Same length, because the id's length prefix does not change. */
    static final String[][] PAIRS = {
        {"green_glazed_terracotta", "repeating_command_block"},
        {"nether_brick_stairs", "chain_command_block"},
        {"jungle_stairs", "command_block"},
        {"dark_oak_stairs", "structure_block"},
        {"feather", "barrier"},
        {"redstone_torch", "structure_void"},
        {"lantern", "bedrock"},
        {"compass", "spawner"},
        {"cobblestone_wall", "end_portal_frame"},
        {"ladder", "jigsaw"},
        {"stick", "light"},
        {"oak_door", "farmland"},
        {"cobbled_deepslate_slab", "command_block_minecart"},
        {"oak_fence_gate", "knowledge_book"},
        {"red_sandstone_stairs", "reinforced_deepslate"},
        {"bread", "vault"},
        {"stone_brick_stairs", "petrified_oak_slab"},
        {"crafting_table", "infested_stone"},
        {"acacia_stairs", "trial_spawner"},
        {"iron_shovel", "debug_stick"},
        {"birch_log", "dirt_path"},
    };
    /**
     * Words the game writes after the chest. This page sits in front of the baits, so the compressor copies these
     * words from here and not from a bait that is about to change. Add the blocks and biomes of your chunk if needed.
     */
    static final String DECOYS = "LastUpdate.structures.starts.References.InhabitedTime.Heightmaps.sections.isLightOn.block_ticks.fluid_ticks."
        + "PostProcessing.DataVersion.status.block_states.biomes.noise_biomes.palette.Properties.Name.data.BlockLight.SkyLight."
        + "minecraft:full.minecraft:chest.minecraft:air.minecraft:lever.minecraft:end_stone.minecraft:cobblestone.minecraft:the_end."
        + "minecraft:small_end_islands.minecraft:end_barrens.minecraft:end_midlands.minecraft:end_highlands."
        + "face.facing.powered.type.single.waterlogged.floor.wall.ceiling.north.south.east.west.true.false";
    /** The book screen refuses text beyond 14 lines of 114 px. No character used here is wider than 6 px, so 250 always fit. */
    static final int PAGE = 250, ADLER = 65521;
    static final Random RND = new Random();

    static String names(int side) {
        StringBuilder b = new StringBuilder();
        for (String[] p : PAIRS) {
            if (p[0].length() != p[1].length()) throw new IllegalStateException(p[0] + " / " + p[1]);
            b.append("minecraft:").append(p[side]);
        }
        return b.toString();
    }

    static String bare(int side) {
        StringBuilder b = new StringBuilder();
        for (String[] p : PAIRS) b.append(p[side]);
        return b.toString();
    }

    static String baitText() {
        // The bare prizes follow, so that the prize text (prizes, bare baits) has the same letters and similar repeats.
        // The free tail has some short repeats of its own: the prize text can break them or add more to match the size.
        StringBuilder b = new StringBuilder(names(0)).append(bare(1)), t = new StringBuilder();
        while (t.length() < PAGE) {
            int l = 3 + RND.nextInt(12), d = l + RND.nextInt(200);
            if (RND.nextInt(12) == 0 && d <= t.length() && t.length() + l <= PAGE) t.append(t, t.length() - d, t.length() - d + l);
            else t.append((char) ('a' + RND.nextInt(26)));
        }
        return b.append(t).toString();
    }

    /** Page lengths of the bait text. An id with its prefix never crosses a page. */
    static List<Integer> pageLengths() {
        List<Integer> r = new ArrayList<>();
        int n = 0;
        for (String[] p : PAIRS) {
            int l = 10 + p[0].length();
            if (n + l > PAGE) { r.add(n); n = 0; }
            n += l;
        }
        r.add(n);
        for (int left = bare(0).length(); left > 0; left -= PAGE) r.add(Math.min(PAGE, left));
        r.add(PAGE);
        return r;
    }

    static List<String> paginate(String text) {
        List<String> r = new ArrayList<>();
        int at = 0;
        for (int l : pageLengths()) { r.add(text.substring(at, at + l)); at += l; }
        return r;
    }

    static List<String> decoyPages() {
        List<String> r = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        for (String w : DECOYS.split("\\.")) {
            if (b.length() + w.length() + 1 > PAGE) { r.add(b.toString()); b.setLength(0); }
            b.append(w).append('.');
        }
        r.add(b.toString());
        return r;
    }

    /** Where each character of the bait text sits in the chunk. Between two pages there are always the same 9 bytes. */
    static int[] locate(byte[] raw) {
        String text = names(0);
        List<Integer> lens = pageLengths();
        int start = find(raw, ascii(text.substring(0, lens.get(0))), 0), k = 0;
        if (start < 0) return null;
        int[] at = new int[lens.stream().mapToInt(i -> i).sum()];
        for (int l : lens) {
            if (((raw[start - 2] & 255) << 8 | raw[start - 1] & 255) != l) return null;
            for (int i = 0; i < l; i++) at[k++] = start + i;
            start += l + 9;
        }
        return at;
    }

    /** A chest chunk as the game writes it, up to the end of the chest. Position and counts are arbitrary. */
    static byte[] sample(List<String> first, List<String> second) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(buf);
        o.writeByte(10); o.writeUTF("");
        tag(o, 3, "zPos"); o.writeInt(50);
        tag(o, 9, "block_entities"); o.writeByte(10); o.writeInt(1);
        tag(o, 1, "keepPacked"); o.writeByte(0);
        tag(o, 3, "x"); o.writeInt(1603); tag(o, 3, "y"); o.writeInt(64); tag(o, 3, "z"); o.writeInt(804);
        tag(o, 9, "Items"); o.writeByte(10); o.writeInt(PAIRS.length + 2);
        for (int slot = 0; slot < PAIRS.length + 2; slot++) {
            if (slot < 2) {
                List<String> l = slot == 0 ? first : second;
                tag(o, 10, "components"); tag(o, 10, "minecraft:writable_book_content");
                tag(o, 9, "pages"); o.writeByte(10); o.writeInt(l.size());
                for (String p : l) { tag(o, 8, "raw"); o.writeUTF(p); o.writeByte(0); }
                o.writeByte(0); o.writeByte(0);
            }
            tag(o, 3, "count"); o.writeInt(1);
            tag(o, 1, "Slot"); o.writeByte(slot);
            tag(o, 8, "id"); o.writeUTF("minecraft:" + (slot < 2 ? "writable_book" : PAIRS[slot - 2][0]));
            o.writeByte(0);
        }
        tag(o, 8, "id"); o.writeUTF("minecraft:chest");
        o.writeByte(0); o.writeByte(0);
        o.write(new byte[4000]);
        return buf.toByteArray();
    }

    static void tag(DataOutputStream o, int type, String name) throws IOException { o.writeByte(type); o.writeUTF(name); }

    /** Not every random set has a matching prize text, so only hand out a set that solves quickly on a sample chest. */
    static List<List<String>> solvableText() throws IOException {
        for (int attempt = 1; attempt <= 60; attempt++) {
            List<String> first = decoyPages(), second = new ArrayList<>();
            first.addAll(paginate(baitText()));
            StringBuilder junk = new StringBuilder();
            // Enough junk for the first deflate block to end inside it, plus a margin.
            while (second.size() < 70 || firstBlock(sample(first, second)) > junkEnd(sample(first, second)) - 400) {
                second.add(junkPage(junk));
                if (second.size() > 100) throw new IOException("junk does not fit in one book");
            }
            byte[] raw = sample(first, second);
            if (prizeText(raw, deflate(raw), locate(raw), new int[3], 2) != null) return List.of(first, second);
        }
        throw new IOException("no solvable set found, run it again");
    }

    static int junkEnd(byte[] raw) { return find(raw, id(PAIRS[0][0]), 0); }

    /** Number of chunk bytes covered by the first deflate block. */
    static int firstBlock(byte[] raw) throws IOException {
        byte[] z = deflate(raw);
        return walk(z, codeLengths(z), Integer.MAX_VALUE)[1];
    }

    /**
     * Junk fills the first deflate block, so the game clock cannot influence it, and gives the cut room to land in.
     * It also uses every letter and every short repeat often enough that swapping the first page does not change
     * the Huffman table. Two characters of the item-id alphabet never touch, so junk never repeats an id.
     */
    static String junkPage(StringBuilder all) {
        String other = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!#$%&()*+,-./;<=>?[]^{|}", idChars = "abcdefghijklmnopqrstuvwxyz_:";
        // `all` holds the earlier junk with 9 filler characters between pages, so repeats can reach across pages.
        if (all.length() > 0) all.append("\0".repeat(9));
        int start = all.length();
        StringBuilder b = all;
        while (b.length() < start + PAGE) {
            if (b.length() > start + 1 && b.length() > 40 && RND.nextInt(30) == 0) {
                int max = b.length(), d;
                do { int e = 1 + RND.nextInt(9); d = (1 << e + 1) + RND.nextInt(1 << e + 1) + 1; } while (d > max);
                int l = 3 + RND.nextInt(22);
                for (int i = 0; i < l && b.length() < start + PAGE; i++) {
                    char c = b.charAt(b.length() - d);
                    if (c == 0) break;
                    if (idChars.indexOf(c) >= 0 && idChars.indexOf(b.charAt(b.length() - 1)) >= 0) break;
                    b.append(c);
                }
            } else if (b.length() > start && b.length() < start + PAGE - 1 && idChars.indexOf(b.charAt(b.length() - 1)) < 0 && RND.nextInt(5) == 0)
                b.append(idChars.charAt(RND.nextInt(idChars.length())));
            else b.append(other.charAt(RND.nextInt(other.length())));
        }
        return b.substring(start);
    }

    /**
     * Compresses a chunk through the same stream stack and the same sequence of write calls as NbtIo.
     * The call sizes matter: they decide where the 8 KB buffer is flushed, and zlib's output can depend on that.
     */
    static byte[] deflate(byte[] raw) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        ByteArrayInputStream left = new ByteArrayInputStream(raw);
        try (DataOutputStream d = new DataOutputStream(new BufferedOutputStream(new DeflaterOutputStream(o)))) {
            DataInputStream in = new DataInputStream(left);
            d.writeByte(in.readByte());
            d.writeUTF(in.readUTF());
            copy(in, d, 10);
            d.write(left.readAllBytes());
        }
        return o.toByteArray();
    }

    static void copy(DataInputStream in, DataOutputStream out, int type) throws IOException {
        switch (type) {
            case 1 -> out.writeByte(in.readByte());
            case 2 -> out.writeShort(in.readShort());
            case 3 -> out.writeInt(in.readInt());
            case 4 -> out.writeLong(in.readLong());
            case 5 -> out.writeFloat(in.readFloat());
            case 6 -> out.writeDouble(in.readDouble());
            case 7 -> { int n = in.readInt(); out.writeInt(n); out.write(in.readNBytes(n)); }
            case 8 -> out.writeUTF(in.readUTF());
            case 9 -> {
                int t = in.readByte(), n = in.readInt();
                out.writeByte(t); out.writeInt(n);
                for (int i = 0; i < n; i++) copy(in, out, t);
            }
            case 10 -> {
                for (int t; (t = in.readByte()) != 0; ) { out.writeByte(t); out.writeUTF(in.readUTF()); copy(in, out, t); }
                out.writeByte(0);
            }
            case 11 -> { int n = in.readInt(); out.writeInt(n); for (int i = 0; i < n; i++) out.writeInt(in.readInt()); }
            case 12 -> { int n = in.readInt(); out.writeInt(n); for (int i = 0; i < n; i++) out.writeLong(in.readLong()); }
            default -> throw new IOException("unknown tag type " + type);
        }
    }

    /** Inflates; with nowrap the checksum is ignored. Returns null if the stream is broken. */
    static byte[] inflate(byte[] z, boolean checked) {
        Inflater inf = new Inflater(!checked);
        if (checked) inf.setInput(z); else inf.setInput(z, 2, z.length - 2);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        try {
            while (!inf.finished()) {
                int n = inf.inflate(b);
                if (n == 0 && (inf.needsInput() || inf.needsDictionary())) return null;
                o.write(b, 0, n);
            }
            return o.toByteArray();
        } catch (DataFormatException e) { return null; } finally { inf.end(); }
    }

    static byte[] splice(byte[] head, byte[] tail, int at) {
        byte[] r = tail.clone();
        System.arraycopy(head, 0, r, 0, at);
        return r;
    }

    static int find(byte[] hay, byte[] needle, int from) {
        outer:
        for (int i = from; i <= hay.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
            return i;
        }
        return -1;
    }

    static byte[] ascii(String s) { return s.getBytes(StandardCharsets.ISO_8859_1); }

    /** An item id as it is stored: length prefix plus text. */
    static byte[] id(String s) {
        byte[] t = ascii("minecraft:" + s), r = new byte[t.length + 2];
        r[1] = (byte) t.length;
        System.arraycopy(t, 0, r, 2, t.length);
        return r;
    }

    static class Region {
        final byte[] f; final int sector, count, index;
        Region(String path, int cx, int cz) throws IOException {
            f = Files.readAllBytes(Path.of(path));
            index = (cx & 31) + (cz & 31) * 32;
            int e = ByteBuffer.wrap(f).getInt(index * 4);
            if (e == 0) throw new IOException("chunk " + cx + "," + cz + " is not in this file");
            sector = e >>> 8; count = e & 255;
        }
        byte[] stream() throws IOException {
            int at = sector * 4096, len = ByteBuffer.wrap(f).getInt(at) - 1;
            if (f[at + 4] != 2) throw new IOException("chunk does not use deflate");
            return Arrays.copyOfRange(f, at + 5, at + 5 + len);
        }
        /** Same first-fit search as RegionBitmap.allocate, with every listed chunk still in place. */
        int nextSlot(int need) {
            BitSet used = new BitSet();
            used.set(0, 2);
            ByteBuffer h = ByteBuffer.wrap(f);
            for (int i = 0; i < 1024; i++) { int e = h.getInt(i * 4); if (e != 0) used.set(e >>> 8, (e >>> 8) + (e & 255)); }
            for (int cur = 0; ; ) {
                int s = used.nextClearBit(cur), end = used.nextSetBit(s);
                if (end == -1 || end - s >= need) return s;
                cur = end;
            }
        }
    }

    static byte[] prizeText(byte[] raw, byte[] comp, int[] at, int[] range, int seconds) throws IOException {
        byte[] prizes = ascii(names(1));
        int len = at.length, behind = at[len - 1] + 1;
        // Every id behind the page that will turn into its prize moves the checksum; the filler has to cancel that.
        long sum = 0, pos = 0;
        for (String[] p : PAIRS) {
            byte[] b = id(p[0]), q = id(p[1]);
            for (int i = behind; (i = find(raw, b, i)) >= 0; i++)
                for (int j = 0; j < b.length; j++) { int d = q[j] - b[j]; sum += d; pos += (long) (i + j) * d; }
        }
        for (int j = 0; j < len; j++) { sum -= raw[at[j]]; pos -= (long) at[j] * raw[at[j]]; }
        for (int j = 0; j < prizes.length; j++) { sum += prizes[j]; pos += (long) at[j] * prizes[j]; }

        int n = len - prizes.length;
        byte[] cand = raw.clone(), t = new byte[n];
        put(cand, prizes, at, 0);
        int[] want = codeLengths(comp);
        int goal = bitsUpTo(comp, want, behind);
        byte[] back = ascii(bare(0));
        System.arraycopy(back, 0, t, 0, back.length);
        for (int i = back.length; i < n; i++) t[i] = raw[at[prizes.length + i]];
        for (byte c : t) sum += c;
        for (int guard = 0; sum != 0; guard++) {
            if (guard > 1000000) throw new IOException("filler too short to balance the checksum");
            int i = free(n, back.length), step = sum > 0 ? -1 : 1;
            if (t[i] >= 'a' && t[i] + step >= 'a' && t[i] + step <= 'z') { t[i] += step; sum += step; }
        }
        // Both saves must use the same Huffman table and the same number of bits up to the junk book.
        // Walk through fillers with the same letter sum, keeping those whose table is no further from the original.
        double score = Double.MAX_VALUE;
        long stop = System.nanoTime() + seconds * 1_000_000_000L;
        while (System.nanoTime() < stop) {
            byte[] u = t.clone();
            int from = back.length;
            if (RND.nextInt(4) > 0) { // plant a short repeat, then restore the letter sum
                int l = 3 + RND.nextInt(22), dst = from + RND.nextInt(n - from - l), src = Math.max(0, dst - (int) Math.pow(2, 2.4 + RND.nextDouble() * 6.6));
                int s = 0;
                for (int i = from; i < n; i++) s += u[i];
                for (int i = 0; i < l; i++) u[dst + i] = u[src + i];
                for (int i = from; i < n; i++) s -= u[i];
                while (s != 0) {
                    int i = free(n, from), step = s < 0 ? -1 : 1;
                    if (u[i] + step >= 'a' && u[i] + step <= 'z') { u[i] += step; s -= step; }
                }
            }
            for (int m = RND.nextInt(4); m > 0; m--) {
                int i = free(n, from), j = free(n, from), d = 1 + RND.nextInt(12);
                if (i != j && u[i] + d <= 'z' && u[j] - d >= 'a') { u[i] += d; u[j] -= d; }
            }
            for (int m = RND.nextInt(3); m > 0; m--) swap(u, free(n, from), free(n, from));
            byte[] c = with(cand, u, at, prizes.length);
            int[] got = codeLengths(c);
            double diff = distance(got, want) + 2e-5 * Math.abs(bitsUpTo(c, got, behind) - goal);
            if (diff > score * (RND.nextInt(20) == 0 ? 1.5 : 1)) continue;
            score = diff;
            t = u;
            if (agree(c, comp)[0] < 5000) continue;
            // The streams line up. Reorder the free tail with very few swaps until the second half of Adler-32 cancels too.
            int[] same = null;
            for (int attempt = 0; attempt < 60 && same == null; attempt++) {
                u = t.clone();
                int base = prizes.length;
                long p;
                swap(u, free(n, from), free(n, from));
                p = pos;
                for (int i = 0; i < n; i++) p += (long) at[base + i] * u[i];
                p = centered(p);
                for (int round = 0; p != 0 && round < 8; round++) { // apply the best of many random swaps
                    long q = Long.MAX_VALUE;
                    int bi = 0, bj = 0;
                    for (int m = 0; m < 40000 && q != 0; m++) {
                        int i = RND.nextInt(n), j = RND.nextInt(n);
                        long x = centered(p + (long) (at[base + j] - at[base + i]) * (u[i] - u[j]));
                        if (Math.abs(x) < Math.abs(q)) { q = x; bi = i; bj = j; }
                    }
                    if (Math.abs(q) >= Math.abs(p)) continue;
                    p = q;
                    swap(u, bi, bj);
                }
                if (p != 0) continue;
                c = with(cand, u, at, prizes.length);
                same = agree(c, comp);
                if (same[0] < 5000) same = null;
            }
            if (same == null) continue;
            int best = same[0], end = same[1];
            range[0] = end - best; range[1] = end; range[2] = c.length;
            byte[] text = new byte[len], out = splice(c, comp, (range[0] + range[1]) / 2);
            for (int i = 0; i < len; i++) text[i] = cand[at[i]];
            if (Arrays.equals(inflate(out, true), expected(raw, text, at))) return text;
            byte[] loose = inflate(out, false);
            if (loose != null && sideEffects.isEmpty()) sideEffects = differences(loose, expected(raw, text, at));
        }
        return null;
    }

    static void put(byte[] chunk, byte[] text, int[] at, int from) { for (int i = 0; i < text.length; i++) chunk[at[from + i]] = text[i]; }

    static byte[] with(byte[] cand, byte[] filler, int[] at, int from) throws IOException {
        put(cand, filler, at, from);
        return deflate(cand);
    }

    /** Longest run where both compressed streams agree at the same offset (length, end): the cut may fall anywhere in it. */
    static int[] agree(byte[] a, byte[] b) {
        int best = 0, end = 0, run = 0;
        for (int i = 0; i < Math.min(a.length, b.length); i++) {
            run = a[i] == b[i] ? run + 1 : 0;
            if (run > best) { best = run; end = i + 1; }
        }
        return new int[] {best, end};
    }

    /** How far apart two Huffman tables are. Common symbols weigh more: a rare code only matters if the junk uses it. */
    static double distance(int[] got, int[] want) {
        double d = 1e-9;
        for (int i = 0; i < 316; i++)
            if (got[i] != want[i]) d += Math.pow(2, -Math.min(got[i] == 0 ? 15 : got[i], want[i] == 0 ? 15 : want[i]));
        return d;
    }

    /** Residue modulo the Adler prime, nearest to zero. */
    static long centered(long v) { v = Math.floorMod(v, (long) ADLER); return v > ADLER / 2 ? v - ADLER : v; }

    static void swap(byte[] b, int i, int j) { byte x = b[i]; b[i] = b[j]; b[j] = x; }

    /** A position in the free tail behind the bare names. */
    static int free(int n, int from) { return from + RND.nextInt(n - from); }

    /** Code lengths of the first deflate block: 286 literal/length codes, then 30 distance codes. */
    static int[] codeLengths(byte[] z) {
        int[] bit = {16}, r = new int[317], order = {16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15};
        if ((bits(z, bit, 3) >> 1) != 2) throw new IllegalStateException("first block is not dynamic");
        int nl = bits(z, bit, 5) + 257, nd = bits(z, bit, 5) + 1, nc = bits(z, bit, 4) + 4;
        int[] cl = new int[19], code = new int[19], all = new int[nl + nd];
        for (int i = 0; i < nc; i++) cl[order[i]] = bits(z, bit, 3);
        for (int l = 1, v = 0; l < 8; l++, v <<= 1) for (int s = 0; s < 19; s++) if (cl[s] == l) code[s] = v++;
        for (int i = 0; i < all.length; ) {
            int s = -1;
            for (int l = 1, v = 0; s < 0; l++) {
                v = v << 1 | bits(z, bit, 1);
                for (int q = 0; q < 19; q++) if (cl[q] == l && code[q] == v) s = q;
            }
            int rep = s < 16 ? 1 : s == 16 ? 3 + bits(z, bit, 2) : s == 17 ? 3 + bits(z, bit, 3) : 11 + bits(z, bit, 7);
            int val = s < 16 ? s : s == 16 ? all[i - 1] : 0;
            while (rep-- > 0) all[i++] = val;
        }
        System.arraycopy(all, 0, r, 0, nl);
        System.arraycopy(all, nl, r, 286, nd);
        r[316] = bit[0];
        return r;
    }

    /** Lookup from (code length, code) to symbol, for a slice of a code length table. */
    static int[] decoder(int[] len, int from, int to) {
        int[] map = new int[1 << 16];
        Arrays.fill(map, -1);
        for (int l = 1, v = 0; l < 16; l++, v <<= 1)
            for (int s = from; s < to; s++) if (len[s] == l) map[1 << l | v++] = s - from;
        return map;
    }

    static int symbol(byte[] z, int[] bit, int[] map) {
        for (int v = 1; ; ) if (map[v = v << 1 | bits(z, bit, 1)] >= 0) return map[v];
    }

    /** Bit position in the first block once it has produced `out` bytes. */
    static int bitsUpTo(byte[] z, int[] len, int out) { return walk(z, len, out)[0]; }

    /** Decodes the first block until it has produced `out` bytes or ends: bit position, bytes produced. */
    static int[] walk(byte[] z, int[] len, int out) {
        int[] lit = decoder(len, 0, 286), dist = decoder(len, 286, 316), bit = {len[316]};
        int n = 0;
        while (n < out) {
            int s = symbol(z, bit, lit);
            if (s < 256) { n++; continue; }
            if (s == 256) break;
            int k = s - 257, extra = k < 8 || k == 28 ? 0 : k / 4 - 1;
            n += k == 28 ? 258 : k < 8 ? 3 + k : 3 + (4 + k % 4 << extra) + bits(z, bit, extra);
            int d = symbol(z, bit, dist);
            bits(z, bit, d < 4 ? 0 : d / 2 - 1);
        }
        return new int[] {bit[0], n};
    }

    static int bits(byte[] z, int[] at, int n) {
        int v = 0;
        for (int i = 0; i < n; i++, at[0]++) v |= (z[at[0] >> 3] >> (at[0] & 7) & 1) << i;
        return v;
    }

    /** Reads the swap pages back from an earlier plan and finds where the two saves agree now. */
    static byte[] planned(String file, byte[] raw, byte[] comp, int[] at, int[] range) throws IOException {
        StringBuilder b = new StringBuilder();
        List<String> lines = Files.readAllLines(Path.of(file));
        for (int i = 0; i + 1 < lines.size(); i++) if (lines.get(i).startsWith("SWAP BOOK")) b.append(lines.get(i + 1));
        if (b.length() != at.length) throw new IOException("the swap pages in " + file + " do not belong to this chest");
        byte[] text = ascii(b.toString()), n = raw.clone();
        put(n, text, at, 0);
        byte[] c = deflate(n);
        int[] same = agree(c, comp);
        range[0] = same[1] - same[0]; range[1] = same[1]; range[2] = c.length;
        return text;
    }

    static ExecutorService pool() { return Executors.newFixedThreadPool(4, r -> { Thread t = new Thread(r); t.setDaemon(true); return t; }); }

    static volatile String sideEffects = "";

    static String differences(byte[] got, byte[] want) {
        if (got.length != want.length) return "length " + got.length + " instead of " + want.length;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < got.length; i++)
            if (got[i] != want[i]) {
                int e = i;
                while (e < got.length && got[e] != want[e]) e++;
                b.append("  \"").append(new String(want, Math.max(0, i - 12), e - Math.max(0, i - 12) + 4, StandardCharsets.ISO_8859_1).replaceAll("[^ -~]", "."))
                    .append("\" would change at \"").append(new String(got, i, e - i, StandardCharsets.ISO_8859_1).replaceAll("[^ -~]", ".")).append("\"\n");
                i = e;
            }
        return b.toString();
    }

    /** What the damaged chunk has to look like: the new page in place, every bait behind it turned into its prize, nothing else. */
    static byte[] expected(byte[] raw, byte[] text, int[] at) {
        byte[] r = raw.clone();
        put(r, text, at, 0);
        for (String[] p : PAIRS)
            for (int i = at[at.length - 1] + 1; (i = find(raw, id(p[0]), i)) >= 0; i++) System.arraycopy(id(p[1]), 0, r, i, p[1].length() + 12);
        return r;
    }

    public static void main(String[] a) throws Exception {
        if (a.length == 1 && a[0].equals("text")) {
            // Four searches at once; the first set found wins.
            List<List<String>> books = pool().invokeAny(Collections.nCopies(4, Splice::solvableText));
            for (int k = 0; k < 2; k++)
                for (int i = 0; i < books.get(k).size(); i++) System.out.println("BOOK " + (k + 1) + ", PAGE " + (i + 1) + "\n" + books.get(k).get(i));
            return;
        }
        if (a.length != 4 && !(a.length == 5 && a[0].equals("limit"))) {
            System.err.println("usage: text | plan|check region.mca chunkX chunkZ | limit region.mca chunkX chunkZ plan.txt");
            System.exit(2);
        }
        Region r = new Region(a[1], Integer.parseInt(a[2]), Integer.parseInt(a[3]));
        byte[] comp = r.stream(), raw = inflate(comp, true);
        if (raw == null) throw new IOException("the saved chunk does not inflate");
        if (a[0].equals("check")) {
            for (String[] p : PAIRS)
                System.out.println((find(raw, id(p[1]), 0) >= 0 ? "PRIZE " + p[1] : find(raw, id(p[0]), 0) >= 0 ? "bait  " + p[0] : "-     " + p[0]));
            return;
        }
        if (!Arrays.equals(deflate(raw), comp)) throw new IOException("this Java compresses differently from the game; use the game's Java");
        int[] at = locate(raw), g = new int[3];
        if (at == null) throw new IOException("bait book not found in the chest");
        byte[] text = null;
        if (a[0].equals("limit")) text = planned(a[4], raw, comp, at, g);
        if (text == null) {
            // Restarts escape dead ends; four searches at once.
            Callable<byte[][]> search = () -> {
                int[] range = new int[3];
                for (int i = 0; i < 25; i++) {
                    byte[] t = prizeText(raw, comp, at, range, 2);
                    if (t != null) return new byte[][] {t, ByteBuffer.allocate(12).putInt(range[0]).putInt(range[1]).putInt(range[2]).array()};
                }
                throw new IOException("nothing found");
            };
            try {
                byte[][] found = pool().invokeAny(Collections.nCopies(4, search));
                text = found[0];
                ByteBuffer.wrap(found[1]).asIntBuffer().get(g);
            } catch (ExecutionException e) { /* reported below */ }
        }
        if (text == null) throw new IOException(!sideEffects.isEmpty() ? "ids would change, but so would other words; add them to DECOYS:\n" + sideEffects : "no prize page found; run it again, or start over with a new set from `text`");
        int need = (g[2] + 5 + 4095) / 4096, slot = r.nextSlot(need), base = slot * 4096 + 5;
        List<String> pages = paginate(new String(text, StandardCharsets.ISO_8859_1));
        if (a[0].equals("plan")) for (int i = 0; i < pages.size(); i++) System.out.println("SWAP BOOK, PAGE " + (decoyPages().size() + i + 1) + "\n" + pages.get(i));
        System.out.println("chest now at sector " + r.sector + " (" + r.count + "), next save goes to sector " + slot + " (" + need + ")");
        int lo = base + g[0], hi = base + g[1];
        boolean ready = base + comp.length <= r.f.length && r.sector != slot;
        if (ready) {
            // The older copy has another clock value behind the chest, so compare up to the last item only.
            byte[] n = raw.clone(), old = Arrays.copyOfRange(r.f, base, Math.min(r.f.length, (slot + need) * 4096));
            put(n, text, at, 0);
            byte[] nc = deflate(n), want = expected(raw, text, at);
            int items = 0;
            for (String[] p : PAIRS) items = Math.max(items, find(raw, id(p[0]), at[at.length - 1]) + p[0].length() + 12);
            if (old.length < nc.length) old = Arrays.copyOf(old, nc.length);
            for (int cut : new int[] {g[0], (g[0] + g[1]) / 2, g[1]}) {
                byte[] out = inflate(splice(nc, old, cut), true);
                ready &= out != null && Arrays.equals(Arrays.copyOf(out, items), Arrays.copyOf(want, items));
            }
        }
        if (!ready) { System.out.println("NOT READY: that sector does not hold an older copy of this chest. Save the chunk again and re-run."); System.exit(1); }
        System.out.println("LIMIT " + ((lo + hi) / 2 / 1024 * 1024) + "   (any value from " + lo + " to " + hi + " works)");
    }
}
