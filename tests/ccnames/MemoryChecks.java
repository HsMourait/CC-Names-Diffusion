package ccnames;

import dan200.computercraft.shared.command.text.ChatHelpers;
import java.nio.file.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

final class MemoryChecks {
    static void run() throws Exception {
        var system=new java.util.UUID(0,0);
        assert NameMemory.isServerNotice(ChatType.SYSTEM,system);
        assert NameMemory.isServerNotice(ChatType.CHAT,system);
        assert !NameMemory.isServerNotice(ChatType.CHAT,new java.util.UUID(1,2));
        assert !NameMemory.isServerNotice(ChatType.GAME_INFO,system);
        String prefix="chat.computercraft.wired_modem.peripheral_";
        String chest="minecraft:chest_123";
        Component arg=ChatHelpers.copy(chest);
        var connected=NameMemory.parse(new TranslatableComponent(prefix+"connected",arg));
        var disconnected=NameMemory.parse(new TranslatableComponent(prefix+"disconnected",arg));
        assert connected.connected() && connected.names().equals(List.of(chest));
        assert !disconnected.connected() && disconnected.names().equals(List.of(chest));
        assert NameMemory.parse(new TextComponent(chest))==null;
        assert NameMemory.parse(new TranslatableComponent("chat.type.text",arg))==null;
        assert NameMemory.parse(new TranslatableComponent(prefix+"connected","fake\nname_8"))==null;
        assert NameMemory.parse(new TranslatableComponent(prefix+"connected","chest_?"))==null;
        var list=new TextComponent("").append(arg).append(", ").append(ChatHelpers.copy("monitor_8"));
        var multi=NameMemory.parse(new TranslatableComponent(prefix+"connected",list));
        assert multi.names().equals(List.of(chest,"monitor_8"));
        var root=Files.createTempDirectory("ccnames-test-");
        try {
            checkCache(root, chest, connected, disconnected, multi);
            checkLimits(NameMemory.path(root,"example.org:25565","minecraft:overworld"), connected);
        } finally {
            Files.deleteIfExists(NameMemory.path(root,"example.org:25565","minecraft:overworld"));
            Files.deleteIfExists(root);
        }
    }
    private static void checkCache(Path root, String chest, NameMemory.Notice connected,
                                   NameMemory.Notice disconnected, NameMemory.Notice multi) throws Exception {
        var path=NameMemory.path(root,"Example.org:25565","minecraft:overworld");
        assert path.equals(NameMemory.path(root,"example.org:25565","minecraft:overworld"));
        assert !path.equals(NameMemory.path(root,"other.org:25565","minecraft:overworld"));
        assert !path.equals(NameMemory.path(root,"Example.org:25565","minecraft:the_nether"));
        var m=new NameMemory(path);
        var p=new BlockPos(-100,70,300);
        var site=new NameMemory.Site(p,Direction.DOWN,"minecraft:chest");
        var off=new NameMemory.State(site,false);
        var on=new NameMemory.State(site,true);
        assert !m.notice(connected);
        m.click(off); m.click(off);
        assert !m.notice(disconnected) && !m.notice(multi) && m.notice(connected);
        m.tick(pos->off);
        assert m.lookup(on).isEmpty();
        m.tick(pos->on);
        assert m.lookup(on).equals(List.of(chest)) && m.lookup(off).isEmpty();
        m.save();
        Files.writeString(path,"garbage\n123\tBAD\tinvalid\tmonitor_1\n",StandardOpenOption.APPEND);
        var loaded=new NameMemory(path);
        loaded.load();
        loaded.validate(pos->null);
        assert loaded.lookup(on).equals(List.of(chest));
        loaded.click(on); assert loaded.notice(disconnected);
        assert loaded.lookup(on).isEmpty();
        loaded.save();
        var reopened=new NameMemory(path); reopened.load();
        assert reopened.lookup(on).isEmpty();
        var changed=new NameMemory.State(new NameMemory.Site(p,Direction.DOWN,"minecraft:barrel"),true);
        assert m.lookup(changed).isEmpty();
        m.validate(pos->changed); assert !m.contains(p);
        m.click(off);
        for(int i=0;i<61;i++) m.tick(pos->on);
        assert !m.notice(connected);
        var other=new BlockPos(1,2,3);
        m.click(off); m.click(new NameMemory.State(new NameMemory.Site(other,Direction.NORTH,"minecraft:chest"),false));
        assert !m.notice(connected) && !m.notice(connected);
        var full=new NameMemory.Site(other,null,"minecraft:chest,minecraft:air,minecraft:air,minecraft:air,minecraft:air,computercraft:monitor_normal");
        m.click(new NameMemory.State(full,false));
        assert m.notice(multi);
        var active=new NameMemory.State(full,true);
        m.tick(pos->active); m.save();
        var fullLoad=new NameMemory(path); fullLoad.load();
        assert fullLoad.lookup(active).equals(multi.names());
        fullLoad.validate(pos->new NameMemory.State(null,false));
        assert fullLoad.lookup(active).isEmpty();
        System.out.println("PASS: CC messages, full modem list, timeout/ambiguity, late state, persistence, scope, removal");
    }

    private static void checkLimits(Path path, NameMemory.Notice connected) throws Exception {
        String key="chat.computercraft.wired_modem.peripheral_connected";
        assert NameMemory.parse(new TranslatableComponent(key,"a".repeat(126)+"_0"))!=null;
        assert NameMemory.parse(new TranslatableComponent(key,"a".repeat(127)+"_0"))==null;
        assert NameMemory.parse(new TranslatableComponent(key,"a_0,b_0,c_0,d_0,e_0,f_0")).names().size()==6;
        assert NameMemory.parse(new TranslatableComponent(key,"a_0,b_0,c_0,d_0,e_0,f_0,g_0"))==null;

        var m=new NameMemory(path);
        var first=new NameMemory.Site(BlockPos.ZERO,Direction.DOWN,"minecraft:chest");
        m.click(new NameMemory.State(first,false));
        for (int i=0;i<60;i++) m.tick(pos->null);
        assert m.notice(connected);
        for (int i=0;i<59;i++) m.tick(pos->null);
        m.tick(pos->new NameMemory.State(first,true));
        assert m.contains(BlockPos.ZERO);
        for (int i=1;i<=4096;i++) {
            var site=new NameMemory.Site(new BlockPos(i,0,0),Direction.DOWN,"minecraft:chest");
            m.click(new NameMemory.State(site,false));
            assert m.notice(connected);
            m.tick(pos->new NameMemory.State(site,true));
        }
        assert !m.contains(BlockPos.ZERO) && m.contains(new BlockPos(1,0,0));
        m.save();
        assert Files.readAllLines(path).size()==4096;
        var loaded=new NameMemory(path);
        loaded.load();
        assert !loaded.contains(BlockPos.ZERO) && loaded.contains(new BlockPos(4096,0,0));
        System.out.println("PASS: modem name limits, 60-tick boundary and 4096-entry cache eviction");
    }
}
