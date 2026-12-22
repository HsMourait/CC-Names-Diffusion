package ccnames;

import dan200.computercraft.shared.command.text.ChatHelpers;
import java.nio.file.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

final class MemoryChecks {
    static void run() throws Exception {
        String prefix="chat.computercraft.wired_modem.peripheral_";
        String chest="minecraft:chest_123";
        Component arg=ChatHelpers.copy(chest);
        var connected=NameMemory.parse(Component.m_237110_(prefix+"connected",arg));
        var disconnected=NameMemory.parse(Component.m_237110_(prefix+"disconnected",arg));
        assert connected.connected() && connected.names().equals(List.of(chest));
        assert !disconnected.connected() && disconnected.names().equals(List.of(chest));
        assert NameMemory.parse(Component.m_237113_(chest))==null;
        assert NameMemory.parse(Component.m_237110_("chat.type.text",arg))==null;
        assert NameMemory.parse(Component.m_237110_(prefix+"connected","fake\nname_8"))==null;
        assert NameMemory.parse(Component.m_237110_(prefix+"connected","chest_?"))==null;
        var list=Component.m_237113_("").m_7220_(arg).m_130946_(", ").m_7220_(ChatHelpers.copy("monitor_8"));
        var multi=NameMemory.parse(Component.m_237110_(prefix+"connected",list));
        assert multi.names().equals(List.of(chest,"monitor_8"));
        var root=Path.of("cache"); // build.py runs in a fresh per-version temp directory.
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
}
