package ccnames;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

/** One client-side cache per remote address and dimension. Never sends packets. */
final class NameMemory {
    private static final int LIMIT = 4096, WINDOW = 60;
    private static final String KEY = "chat.computercraft.wired_modem.peripheral_";
    private static final Pattern NAME = Pattern.compile("[a-zA-Z0-9_./:+-]+_[0-9]+");
    private static final Pattern BLOCK = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    record Site(BlockPos modem, Direction face, String blocks) {} // null face: full modem, no side information
    record State(Site site, boolean active) {}
    record Entry(Site site, List<String> names) {}
    record Notice(boolean connected, List<String> names) {}
    private record Click(State state, int time) {}
    private record Awaiting(Site site, List<String> names, int time) {}
    private final Map<BlockPos,Entry> entries = new LinkedHashMap<>();
    private final List<Click> clicks = new ArrayList<>();
    private final Map<BlockPos,Awaiting> waiting = new HashMap<>();
    private final Path file;
    private boolean changed;
    private int clock;

    static Path path(Path root, String address, String dimension) {
        String scope=address.trim().toLowerCase(Locale.ROOT)+"\u0000"+dimension;
        return root.resolve(UUID.nameUUIDFromBytes(scope.getBytes(StandardCharsets.UTF_8))+".tsv");
    }
    NameMemory(Path file) { this.file=file; }
    // CC:T 1.101.3 delivers modem notices as CHAT with the system sender UUID.
    static boolean isServerNotice(ChatType type, UUID sender) {
        return type==ChatType.SYSTEM || (type==ChatType.CHAT && net.minecraft.Util.NIL_UUID.equals(sender));
    }
    static Notice parse(Component message) {
        if (!(message instanceof TranslatableComponent tr)) return null;
        boolean connected = (KEY+"connected").equals(tr.getKey());
        if (!connected && !(KEY+"disconnected").equals(tr.getKey())) return null;
        Object[] args=tr.getArgs();
        if (args.length!=1) return null;
        String text=args[0] instanceof Component c ? c.getString() : args[0] instanceof String s ? s : "";
        var names=names(text);
        return names==null ? null : new Notice(connected,names);
    }
    private static List<String> names(String text) {
        if (text.length()>800) return null;
        var values=text.split(",",-1);
        if (values.length>6) return null;
        for (int i=0; i<values.length; i++) {
            values[i]=values[i].trim();
            if (values[i].length()>128 || !NAME.matcher(values[i]).matches()) return null;
        }
        return List.of(values);
    }
    void click(State state) {
        // The game may report both hands for a single use. Do not queue two matches.
        if (clicks.stream().anyMatch(c -> c.state.equals(state) && clock-c.time<3)) return;
        if (clicks.size()>=32) clicks.clear();
        clicks.add(new Click(state,clock));
    }
    boolean notice(Notice n) {
        if (n==null) return false;
        Click match=null;
        for (var c : clicks) {
            if (c.state.active==n.connected || (c.state.site.face!=null && n.names.size()!=1)) continue;
            if (match!=null && !c.state.site.equals(match.state.site)) {
                // CC does not include coordinates. Never guess between overlapping clicks.
                clicks.removeIf(k -> k.state.active!=n.connected);
                return false;
            }
            match=c;
        }
        if (match==null) return false;
        Site site=match.state.site;
        clicks.removeIf(c -> c.state.site.modem.equals(site.modem));
        waiting.remove(site.modem);
        remove(site.modem);
        // CC can deliver the message before the block update. Wait for the active bit.
        if (n.connected) waiting.put(site.modem,new Awaiting(site,n.names,clock));
        return true;
    }
    private void remove(BlockPos p) { if (entries.remove(p)!=null) changed=true; }
    void tick(java.util.function.Function<BlockPos,State> read) {
        ++clock;
        clicks.removeIf(c -> clock-c.time>WINDOW);
        waiting.values().removeIf(a -> {
            if (clock-a.time>WINDOW) return true;
            var state=read.apply(a.site.modem);
            if (state==null || !state.active) return false;
            if (a.site.equals(state.site)) {
                if (entries.size()>=LIMIT) remove(entries.keySet().iterator().next());
                entries.put(a.site.modem,new Entry(a.site,a.names));
                changed=true;
            }
            return true;
        });
    }
    // null state means unloaded, not broken. Loaded non-modems have a null site.
    void validate(java.util.function.Function<BlockPos,State> read) {
        entries.values().removeIf(e -> {
            State state=read.apply(e.site.modem);
            if (state==null || (state.active && e.site.equals(state.site))) return false;
            changed=true;
            return true;
        });
    }
    boolean contains(BlockPos p) { return entries.containsKey(p); }
    List<String> lookup(State state) {
        if (state==null || state.site==null || !state.active) return List.of();
        Entry e=entries.get(state.site.modem);
        return e!=null && e.site.equals(state.site) ? e.names : List.of();
    }
    void load() throws IOException {
        if (!Files.isRegularFile(file) || Files.size(file)>16L*1024*1024) return;
        try (var input=Files.newBufferedReader(file)) {
            String line;
            for (int i=0; i<LIMIT && (line=input.readLine())!=null; i++) {
                String[] f=line.split("\t",-1);
                if (f.length!=4 || f[2].length()>2048) continue;
                try {
                    var p=BlockPos.of(Long.parseLong(f[0]));
                    Direction face=f[1].equals("-") ? null : Direction.valueOf(f[1]);
                    var ids=f[2].split(",",-1);
                    if (ids.length!=(face==null?6:1) || !Arrays.stream(ids).allMatch(s->BLOCK.matcher(s).matches())) continue;
                    var values=names(f[3]);
                    if (values==null || (face!=null && values.size()!=1)) continue;
                    entries.put(p,new Entry(new Site(p,face,f[2]),values));
                } catch (IllegalArgumentException ignored) { /* skip damaged lines */ }
            }
        }
    }
    void save() throws IOException {
        if (!changed) return;
        Files.createDirectories(file.getParent());
        Path temp=Files.createTempFile(file.getParent(),"names-",".tmp");
        try {
            try (var output=Files.newBufferedWriter(temp)) {
                for (Entry e : entries.values()) {
                    Site s=e.site;
                    output.write(s.modem.asLong()+"\t"+(s.face==null?"-":s.face.name())+"\t"+s.blocks+"\t"+String.join(",",e.names));
                    output.newLine();
                }
            }
            try { Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ignored) { Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING); }
            changed=false;
        } finally { Files.deleteIfExists(temp); }
    }
}
