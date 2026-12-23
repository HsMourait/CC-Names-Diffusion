package ccnames;

import java.util.*;
import org.joml.Matrix4f;
import net.minecraft.core.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import io.netty.buffer.Unpooled;
import dan200.computercraft.shared.peripheral.modem.wired.CableModemVariant;

public final class Checks {
    static void visibility() {
        var mode=Layout.Mode.THROUGH;
        assert mode.nearby() && mode.includes(true) && mode.includes(false);
        mode=mode.next();
        assert mode==Layout.Mode.VISIBLE && mode.nearby() && !mode.includes(true) && mode.includes(false);
        mode=mode.next();
        assert mode==Layout.Mode.FOCUS && !mode.nearby() && !mode.includes(false);
        mode=mode.next();
        assert mode==Layout.Mode.OFF && !mode.nearby() && !mode.includes(true);
        assert mode.next()==Layout.Mode.THROUGH;
        assert Layout.opacity(true,0)==204 && Layout.opacity(true,2)==204;
        assert Layout.opacity(true,11)==128 && Layout.opacity(true,20)==51 && Layout.opacity(true,30)==51;
        int previous=255;
        for (int i=0;i<=300;i++) {
            double d=i/10.0;
            assert Layout.opacity(false,d)==255;
            int alpha=Layout.opacity(true,d);
            assert alpha<=previous && alpha>=51;
            previous=alpha;
            for (int color : new int[]{0xFFFF9148,0xDD0B1420,0xAD07101C,0xFF56F58A,0xFF9DA4AF}) {
                assert Layout.fade(color,255)==color;
                int faded=Layout.fade(color,alpha);
                assert (faded & 0xffffff)==(color & 0xffffff);
                assert (faded>>>24)==Math.round((color>>>24)*alpha/255f);
            }
        }
        assert Layout.priority(false,19,true,2)<0;
        assert Layout.priority(true,2,false,19)>0;
        assert Layout.priority(true,2,true,19)<0 && Layout.priority(false,19,false,2)>0;
        System.out.println("PASS: four F8 modes, occlusion, 301 fade samples, ARGB, visible-first label order");
    }
    static void layout() {
        var projection = new Matrix4f().perspective((float)Math.toRadians(75),2,.05f,100);
        var p = Layout.project(projection,0,0,-4,640,320);
        assert p.equals(new Layout.Point(320,160));
        assert Layout.project(projection,0,0,4,640,320) == null;
        assert Layout.project(projection,100,0,-4,640,320) == null;
        assert Layout.project(projection,0,1,-4,640,320).y() < p.y();
        assert Layout.project(projection,1,0,-4,640,320).x() > p.x();
        assert Layout.project(projection,0,0,-110,640,320) == null;
        assert Layout.shortName("minecraft:chest_0").equals("chest_0");
        assert Layout.shortName("turtle_103").equals("turtle_103");
        assert Layout.numberOnly("chest_0").equals("#0");
        assert Layout.numberOnly("Computer #100").equals("#100");
        assert Layout.numberOnly("my_mod:storage_drawer_83").equals("#83");
        assert Layout.numberOnly("not_available").equals("not_available");
        var busy = new ArrayList<Layout.Box>();
        for(int i=0;i<3;i++) {
            var b = Layout.place(p,70,13,640,320,busy);
            assert b != null && busy.stream().noneMatch(b::touches);
            busy.add(b);
        }
        assert Layout.place(p,70,13,640,320,busy)==null;
        assert Layout.place(new Layout.Point(0,0),70,13,640,320,busy)==null;
        System.out.println("PASS: projection, clipping, non-overlap, short names");
    }
    static void outlines() {
        var matrix=new Matrix4f().perspective((float)Math.toRadians(90),2,.05f,100);
        var outline=new Outline();
        var box=new net.minecraft.world.phys.AABB(-.5,-.5,-.5,.5,.5,.5);
        var edges=new ArrayList<float[]>();
        Outline.Stroke sink=(x,y,u,v,color)->{
            assert color==123;
            for (float c : new float[]{x,u}) assert c>=-.01 && c<=640.01 : c;
            for (float c : new float[]{y,v}) assert c>=-.01 && c<=320.01 : c;
            edges.add(new float[]{x,y,u,v});
        };
        int top=outline.project(matrix,box,0,0,-4,640,320,123,sink);
        assert edges.size()==4 && top==137 : edges.size()+" "+top;
        var p=new Layout.Point(320,160);
        var label=Layout.placeLabel(p,top,60,13,640,320,List.of());
        assert label.bottom()==top-2 && label.right()-label.left()==60;
        var second=Layout.placeLabel(p,top,60,13,640,320,List.of(label));
        assert second!=null && !second.touches(label);
        edges.clear();
        outline.project(matrix,box,1,1,-4,640,320,123,sink);
        assert edges.size()==6 : edges.size(); // silhouette, not hidden internal edges
        edges.clear();
        outline.project(matrix,box,0,0,4,640,320,123,sink);
        outline.project(matrix,box,0,0,-110,640,320,123,sink);
        outline.project(matrix,box,50,0,-4,640,320,123,sink);
        outline.project(matrix,box,0,0,0,640,320,123,sink);
        assert edges.isEmpty();
        outline.project(matrix,box,8,0,-4,640,320,123,sink);
        assert !edges.isEmpty(); // center at viewport edge, partially visible
        edges.clear();
        outline.project(matrix,box,.55,0,-.35,640,320,123,sink);
        assert !edges.isEmpty(); // straddles the camera plane
        var random=new Random(101);
        for (int i=0;i<2000;i++) {
            edges.clear();
            var view=new Matrix4f(matrix).rotateY(random.nextFloat()*6.28f).rotateX(random.nextFloat()*3.14f);
            outline.project(view,box,random.nextDouble()*6-3,random.nextDouble()*6-3,
                    random.nextDouble()*6-3,640,320,123,sink);
            assert edges.size()<=6;
        }
        System.out.println("PASS: silhouettes, top labels, viewport/near clipping, 2000 camera transforms");
    }
    static void power() {
        for (var state : dan200.computercraft.shared.computer.core.ComputerState.values()) {
            var expected = state.name().equals("OFF") ? Layout.Power.OFF : Layout.Power.ON;
            assert Layout.Power.computer(state) == expected;
        }
        assert Layout.Power.ON.color == 0xFF56F58A && Layout.Power.OFF.color == 0xFF9DA4AF;
        assert Layout.Power.ON.gap() == 12 && Layout.Power.OFF.gap() == 12 && Layout.Power.NONE.gap() == 0;
        assert Layout.Power.turtle(7,null) == Layout.Power.NONE;
        assert Layout.Power.turtle(7,new CCNames.TurtlePower(6,true)) == Layout.Power.NONE;
        assert Layout.Power.turtle(7,new CCNames.TurtlePower(7,true)) == Layout.Power.ON;
        assert Layout.Power.turtle(7,new CCNames.TurtlePower(7,false)) == Layout.Power.OFF;
        assert Layout.Power.turtle(-1,new CCNames.TurtlePower(-1,false)) == Layout.Power.OFF;
        System.out.println("PASS: OFF, ON, BLINKING, turtle power, missing and stale data, status colors and spacing");
    }
    static void packets() {
        var dimension = ResourceLocation.fromNamespaceAndPath("minecraft","overworld");
        var pos = new BlockPos(-88,-34,1337);
        var entries = new ArrayList<CCNames.Link>();
        assert !ModemState.connected(CableModemVariant.from(null, false, false));
        for (var d : Direction.values()) {
            for (boolean open : new boolean[]{false, true}) {
                for (boolean attached : new boolean[]{false, true}) {
                    var state = CableModemVariant.from(d, open, attached);
                    assert state.getFacing() == d && ModemState.connected(state) == attached : state;
                }
            }
            var link = new CCNames.Link(pos,d,"minecraft:chest_"+d.ordinal());
            assert link.device().m_121945_(d.m_122424_()).equals(pos);
            entries.add(link);
        }
        assert entries.size()==6;
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (int n : new int[]{0,1,6,CCNames.MAX_LINKS}) {
                var data = n<=6 ? entries.subList(0,n) : Collections.nCopies(n,entries.get(0));
                var snapshot = new CCNames.Snapshot(dimension,data);
                snapshot.write(buf);
                assert CCNames.Snapshot.read(buf).equals(snapshot) && !buf.isReadable();
            }
            var turtles = new HashMap<BlockPos,CCNames.TurtlePower>();
            for (int i=0; i<CCNames.MAX_TURTLES; i++) {
                turtles.put(new BlockPos(i%16,i/16,2),new CCNames.TurtlePower(i-1,i%2==1));
            }
            var both = new CCNames.Snapshot(dimension,entries,turtles);
            both.write(buf);
            assert CCNames.Snapshot.read(buf).equals(both) && !buf.isReadable();
            // Old servers stop after the link list. New readers must not infer OFF.
            buf.m_130085_(dimension).m_130130_(0);
            assert CCNames.Snapshot.read(buf).turtles().isEmpty();
            buf.m_130085_(dimension).m_130130_(0).m_130130_(CCNames.MAX_TURTLES+1);
            try { CCNames.Snapshot.read(buf); throw new AssertionError(); } catch (IllegalArgumentException expected) {}
            buf.m_130085_(dimension).m_130130_(0).m_130130_(2);
            for (int i=0;i<2;i++) buf.m_130064_(pos).m_130130_(i).writeBoolean(true);
            try { CCNames.Snapshot.read(buf); throw new AssertionError(); } catch (IllegalArgumentException expected) {}
            System.out.println("PASS: 512 turtle states, legacy snapshots, invalid count and duplicate position");
            buf.m_130085_(dimension).m_130130_(CCNames.MAX_LINKS+1);
            try { CCNames.Snapshot.read(buf); throw new AssertionError(); } catch (IllegalArgumentException expected) {}
            buf.m_130085_(dimension).m_130130_(1).m_130064_(pos).writeByte(6);
            try { CCNames.Snapshot.read(buf); throw new AssertionError(); } catch (IllegalArgumentException expected) {}
        } finally { buf.release(); }
        System.out.println("PASS: CC six faces and active states, MC packet roundtrips 0/1/6/512, invalid count/face");
    }
    public static void main(String[] args) throws Exception {
        var range = org.apache.maven.artifact.versioning.VersionRange.createFromVersionSpec(args[0]);
        for (String v : List.of(args[2], "1.105.0", "1.109.7", "1.119.0", "1.120.0", "1.120.1",
                                "1.120.2", "1.122.0", "1.123.0")) {
            assert range.containsVersion(new org.apache.maven.artifact.versioning.DefaultArtifactVersion(v)) : v;
        }
        assert !range.containsVersion(new org.apache.maven.artifact.versioning.DefaultArtifactVersion("1.104.0"));
        var loaded = CableModemVariant.class.getProtectionDomain().getCodeSource().getLocation();
        assert java.nio.file.Files.isSameFile(java.nio.file.Path.of(loaded.toURI()), java.nio.file.Path.of(args[1]));
        System.out.println("PASS: Maven range " + range + ", CC loaded from " + loaded);
        visibility(); layout(); outlines(); power(); packets(); MemoryChecks.run();
    }
}
