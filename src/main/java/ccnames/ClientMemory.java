package ccnames;

import dan200.computercraft.shared.peripheral.modem.wired.BlockCable;
import dan200.computercraft.shared.peripheral.modem.wired.BlockWiredModemFull;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;

final class ClientMemory {
    private static final System.Logger LOG=System.getLogger("ccnames");
    private static final NameMemory.State ABSENT=new NameMemory.State(null,false);
    private static ClientLevel level;
    private static NameMemory memory;
    private static int ticks;
    private static boolean warned;

    static void reset(ClientLevel next) {
        flush();
        memory=null; level=next; ticks=0; warned=false;
        if (next==null) return;
        var mc=Minecraft.getInstance();
        if (mc.hasSingleplayerServer()) return;
        var server=mc.getCurrentServer();
        String address=server==null ? null : server.ip;
        // Legacy --server launches can connect without creating a ServerData entry.
        if (address==null || address.isBlank()) {
            var listener=mc.getConnection();
            if (listener==null || !(listener.getConnection().getRemoteAddress() instanceof InetSocketAddress remote)) return;
            String host=remote.getHostString();
            address=(host.contains(":") ? "["+host+"]" : host)+":"+remote.getPort();
        }
        var root=mc.gameDirectory.toPath().resolve("ccnames").resolve("memory-v1");
        var path=NameMemory.path(root,address,next.dimension().location().toString());
        try {
            var loaded=new NameMemory(path);
            loaded.load();
            memory=loaded;
        } catch (IOException | SecurityException e) {
            LOG.log(System.Logger.Level.WARNING,"Cannot load CC name memory; disabled for this session",e);
        }
    }
    private static void flush() {
        if (memory==null) return;
        try { memory.save(); }
        catch (IOException | SecurityException e) {
            if (!warned) LOG.log(System.Logger.Level.WARNING,"Cannot save CC name memory",e);
            warned=true;
        }
    }
    private static String block(BlockPos p) {
        return Registry.BLOCK.getKey(level.getBlockState(p).getBlock()).toString();
    }
    private static NameMemory.State read(BlockPos p) {
        if (!level.hasChunkAt(p)) return null;
        var state=level.getBlockState(p);
        if (state.getBlock() instanceof BlockCable) {
            var modem=state.getValue(BlockCable.MODEM);
            Direction face=modem.getFacing();
            if (face==null) return ABSENT;
            BlockPos target=p.relative(face);
            if (!level.hasChunkAt(target)) return null;
            if (level.isEmptyBlock(target)) return ABSENT;
            return new NameMemory.State(new NameMemory.Site(p,face,block(target)),modem.name().endsWith("Peripheral"));
        }
        if (state.getBlock() instanceof BlockWiredModemFull) {
            // The names in CC's message are sorted alphabetically, not in direction order.
            var blocks=new StringJoiner(",");
            for (var face : Direction.values()) {
                BlockPos adjacent=p.relative(face);
                if (!level.hasChunkAt(adjacent)) return null;
                blocks.add(block(adjacent));
            }
            return new NameMemory.State(new NameMemory.Site(p,null,blocks.toString()),
                    state.getValue(BlockWiredModemFull.PERIPHERAL_ON));
        }
        return ABSENT;
    }
    static void click(BlockPos pos) {
        if (memory==null) return;
        var state=read(pos.immutable());
        if (state!=null && state.site()!=null) memory.click(state);
    }
    static boolean notice(Component message) {
        return memory!=null && memory.notice(NameMemory.parse(message));
    }
    static void tick() {
        if (memory==null) return;
        memory.tick(ClientMemory::read);
        if (++ticks%20==0) {
            memory.validate(ClientMemory::read);
            flush();
        }
    }
    static List<String> cached(BlockPos pos) {
        return memory==null || !memory.contains(pos) ? List.of() : memory.lookup(read(pos));
    }
    static String unknown(BlockPos target) {
        return Registry.BLOCK.getKey(level.getBlockState(target).getBlock()).getPath()+"_?";
    }
}
