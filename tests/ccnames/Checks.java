package ccnames;

import dan200.computercraft.shared.computer.core.ComputerState;
import dan200.computercraft.shared.peripheral.modem.wired.CableModemVariant;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

public final class Checks {
    private static void visibility() {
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

    private static void outlines() {
        var matrix=new Matrix4f().perspective((float)Math.toRadians(90),2,.05f,100);
        var zeroToOne=new Matrix4f().perspective((float)Math.toRadians(90),2,.05f,100,true);
        Layout.normalizeDepth(zeroToOne);
        assert matrix.equals(zeroToOne, .00001f);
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

    private static void layout() {
        Matrix4f identity = new Matrix4f().identity();
        var center = Layout.project(identity, 0, 0, 0, 640, 320);
        assert center.equals(new Layout.Point(320, 160));
        assert Layout.project(identity, 0, 0, 2, 640, 320) == null;
        assert Layout.project(identity, 2, 0, 0, 640, 320) == null;
        assert Layout.project(identity, 0, 1, 0, 640, 320).y() < center.y();
        assert Layout.project(identity, 1, 0, 0, 640, 320).x() > center.x();
        assert Layout.shortName("minecraft:chest_0").equals("chest_0");
        assert Layout.shortName("turtle_103").equals("turtle_103");
        assert Layout.numberOnly("chest_0").equals("#0");
        assert Layout.numberOnly("Computer #100").equals("#100");
        assert Layout.numberOnly("my_mod:storage_drawer_83").equals("#83");
        assert Layout.numberOnly("not_available").equals("not_available");

        var busy = new ArrayList<Layout.Box>();
        for (int i = 0; i < 3; i++) {
            var box = Layout.place(center, 70, 13, 640, 320, busy);
            assert box != null && busy.stream().noneMatch(box::touches);
            busy.add(box);
        }
        assert Layout.place(center, 70, 13, 640, 320, busy) == null;
        assert Layout.place(new Layout.Point(0, 0), 70, 13, 640, 320, busy) == null;
        System.out.println("PASS: projection, clipping, label placement and shortened names");
    }

    private static void power() {
        for (var state : ComputerState.values()) {
            var expected = state == ComputerState.OFF ? Layout.Power.OFF : Layout.Power.ON;
            assert Layout.Power.computer(state) == expected;
        }
        assert Layout.Power.ON.color == 0xFF56F58A;
        assert Layout.Power.OFF.color == 0xFF9DA4AF;
        assert Layout.Power.ON.gap() == 12 && Layout.Power.OFF.gap() == 12;
        assert Layout.Power.NONE.gap() == 0;
        assert Layout.Power.turtle(7, null) == Layout.Power.NONE;
        assert Layout.Power.turtle(7, new CCNames.TurtlePower(6, true)) == Layout.Power.NONE;
        assert Layout.Power.turtle(7, new CCNames.TurtlePower(7, true)) == Layout.Power.ON;
        assert Layout.Power.turtle(7, new CCNames.TurtlePower(7, false)) == Layout.Power.OFF;
        assert Layout.Power.turtle(-1, new CCNames.TurtlePower(-1, false)) == Layout.Power.OFF;
        System.out.println("PASS: computer and turtle power indicators");
    }

    private static void packets() {
        var dimension = Identifier.fromNamespaceAndPath("minecraft", "overworld");
        var position = new BlockPos(-88, -34, 1337);
        var links = new ArrayList<CCNames.Link>();
        for (var face : Direction.values()) {
            var variant = CableModemVariant.from(face, false, true);
            assert variant.getFacing() == face && variant.name().endsWith("Peripheral");
            assert !CableModemVariant.from(face, true, false).name().endsWith("Peripheral");
            var link = new CCNames.Link(position, face, "minecraft:chest_" + face.ordinal());
            assert link.device().relative(face.getOpposite()).equals(position);
            links.add(link);
        }

        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (int count : new int[] {0, 1, 6, CCNames.MAX_LINKS}) {
                var entries = count <= 6 ? links.subList(0, count) : Collections.nCopies(count, links.get(0));
                var packet = new CCNames.Snapshot(dimension, entries);
                packet.write(buffer);
                assert CCNames.Snapshot.read(buffer).equals(packet) && !buffer.isReadable();
            }

            var turtles = new HashMap<BlockPos, CCNames.TurtlePower>();
            for (int i = 0; i < CCNames.MAX_TURTLES; i++) {
                turtles.put(new BlockPos(i % 16, i / 16, 2), new CCNames.TurtlePower(i - 1, i % 2 == 1));
            }
            var full = new CCNames.Snapshot(dimension, links, turtles);
            full.write(buffer);
            assert CCNames.Snapshot.read(buffer).equals(full) && !buffer.isReadable();

            buffer.writeIdentifier(dimension).writeVarInt(0);
            assert CCNames.Snapshot.read(buffer).turtles().isEmpty();

            buffer.writeIdentifier(dimension).writeVarInt(0).writeVarInt(CCNames.MAX_TURTLES + 1);
            expectInvalid(buffer);
            buffer.writeIdentifier(dimension).writeVarInt(CCNames.MAX_LINKS + 1);
            expectInvalid(buffer);

            buffer.writeIdentifier(dimension).writeVarInt(0).writeVarInt(2);
            buffer.writeBlockPos(position).writeVarInt(1).writeBoolean(true);
            buffer.writeBlockPos(position).writeVarInt(2).writeBoolean(false);
            expectInvalid(buffer);

            buffer.writeIdentifier(dimension).writeVarInt(1).writeBlockPos(position)
                .writeByte(Direction.values().length);
            expectInvalid(buffer);
        } finally {
            buffer.release();
        }
        System.out.println("PASS: six modem faces, packet round trips, old packet compatibility and bounds");
    }

    private static void expectInvalid(FriendlyByteBuf buffer) {
        try {
            CCNames.Snapshot.read(buffer);
            throw new AssertionError("accepted invalid snapshot data");
        } catch (IllegalArgumentException expected) {
            // Expected for invalid count, direction or duplicate turtle position.
        }
    }

    public static void main(String[] args) throws Exception {
        visibility();
        layout();
        outlines();
        power();
        packets();
        MemoryChecks.run();
        System.out.println("All CC Names: Diffusion checks passed.");
    }
}
