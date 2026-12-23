package ccnames;

import dan200.computercraft.shared.peripheral.modem.wired.CableBlock;
import dan200.computercraft.shared.peripheral.modem.wired.WiredModemFullBlock;
import java.io.IOException;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
        var mc=Minecraft.m_91087_();
        var server=mc.m_91089_();
        if (mc.m_91091_() || server==null || server.f_105363_==null || server.f_105363_.isBlank()) return;
        var root=mc.f_91069_.toPath().resolve("ccnames").resolve("memory-v1");
        var path=NameMemory.path(root,server.f_105363_,next.m_46472_().m_135782_().toString());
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
        return BuiltInRegistries.f_256975_.m_7981_(level.m_8055_(p).m_60734_()).toString();
    }
    private static NameMemory.State read(BlockPos p) {
        if (!level.m_46749_(p)) return null;
        var state=level.m_8055_(p);
        if (state.m_60734_() instanceof CableBlock) {
            var modem=state.m_61143_(CableBlock.MODEM);
            Direction face=modem.getFacing();
            if (face==null) return ABSENT;
            BlockPos target=p.m_121945_(face);
            if (!level.m_46749_(target)) return null;
            if (level.m_46859_(target)) return ABSENT;
            return new NameMemory.State(new NameMemory.Site(p,face,block(target)),ModemState.connected(modem));
        }
        if (state.m_60734_() instanceof WiredModemFullBlock) {
            // The names in CC's message are sorted alphabetically, not in direction order.
            var blocks=new StringJoiner(",");
            for (var face : Direction.values()) {
                BlockPos adjacent=p.m_121945_(face);
                if (!level.m_46749_(adjacent)) return null;
                blocks.add(block(adjacent));
            }
            return new NameMemory.State(new NameMemory.Site(p,null,blocks.toString()),
                    state.m_61143_(WiredModemFullBlock.PERIPHERAL_ON));
        }
        return ABSENT;
    }
    static void click(BlockPos pos) {
        if (memory==null) return;
        var state=read(pos.m_7949_());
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
        return BuiltInRegistries.f_256975_.m_7981_(level.m_8055_(target).m_60734_()).m_135815_()+"_?";
    }
}
