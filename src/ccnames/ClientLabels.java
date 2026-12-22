package ccnames;

import dan200.computercraft.shared.computer.blocks.AbstractComputerBlockEntity;
import dan200.computercraft.shared.computer.blocks.ComputerBlock;
import ccnames.Layout.Power;
import ccnames.Layout.Mode;
import net.minecraft.world.level.ClipContext;
import dan200.computercraft.shared.peripheral.modem.wired.CableBlockEntity;
import dan200.computercraft.shared.peripheral.modem.wired.WiredModemFullBlockEntity;
import dan200.computercraft.shared.turtle.blocks.TurtleBlockEntity;
import java.util.*;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid=CCNames.ID, value=Dist.CLIENT)
public final class ClientLabels {
    private static final int COMPUTER=0xFF89D6FF, TURTLE=0xFF83F5BC, LINK=0xFFFFD084, HISTORY=0xFFFF9148, UNKNOWN=0xFFB2BDCB;
    private static final KeyMapping KEY = new KeyMapping("key.ccnames.mode", 297, "category.ccnames"); // F8
    private static Mode mode = Mode.THROUGH;
    private static ClientLevel world;
    private static CCNames.Snapshot snapshot;
    private static int age, tick;
    private static boolean dirty = true;
    private static final Map<BlockPos,Tag> tags = new LinkedHashMap<>();
    private static final Map<BlockPos,List<Tag>> byModem = new HashMap<>();
    private static List<Tag> visible = List.of();
    private static final Outline OUTLINE = new Outline();
    private static Matrix4f projection;
    private static Vec3 camera;

    @Mod.EventBusSubscriber(modid=CCNames.ID, value=Dist.CLIENT, bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) {
            event.register(KEY);
            CCNames.receive = ClientLabels::accept;
        }
    }
    private static void reset(ClientLevel level) {
        ClientMemory.reset(level);
        world = level; snapshot = null; projection = null; dirty = true;
        tags.clear(); byModem.clear(); visible = List.of();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ClientLevel client) || event.getUseBlock()==Event.Result.DENY) return;
        var mc=Minecraft.m_91087_();
        if (client!=mc.f_91073_ || event.getEntity()!=mc.f_91074_) return;
        if (world!=client) reset(client);
        ClientMemory.click(event.getPos());
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void system(ClientChatReceivedEvent.System event) {
        if (world!=null && world==Minecraft.m_91087_().f_91073_ && !event.isOverlay()
                && ClientMemory.notice(event.getMessage())) dirty=true;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { reset(null); }
    private static void accept(CCNames.Snapshot packet, Connection connection) {
        var mc = Minecraft.m_91087_();
        if (mc.f_91073_ == null || mc.m_91403_() == null || mc.m_91403_().m_104910_() != connection ||
                !mc.f_91073_.m_46472_().m_135782_().equals(packet.dimension())) return;
        if (world != mc.f_91073_) reset(mc.f_91073_);
        snapshot = packet; age = 0; dirty = true;
    }
    private static String tr(String key) { return Component.m_237115_("ccnames."+key).getString(); }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.m_91087_();
        if (mc.f_91073_ != world) reset(mc.f_91073_);
        if (world == null || mc.f_91074_ == null) return;
        while (KEY.m_90859_()) {
            mode = mode.next();
            mc.f_91074_.m_5661_(Component.m_237113_(tr(mode.name().toLowerCase(Locale.ROOT))), true);
            dirty = true;
        }
        if (mc.m_91104_()) return;
        ClientMemory.tick();
        if (snapshot != null && ++age > 100) { snapshot = null; dirty = true; }
        if (mode != Mode.OFF && (++tick%5 == 0 || dirty)) {
            refresh(mc); dirty = false;
        }
    }
    private record Line(String brief, String full, int color, Power power) {
        Line(String brief, String full, int color) { this(brief,full,color,Power.NONE); }
        int width(String text) { return Minecraft.m_91087_().f_91062_.m_92895_(text)+12+power.gap(); }
    }
    private static final class Tag {
        final BlockPos pos;
        final List<Line> lines = new ArrayList<>();
        final List<BlockPos> modems = new ArrayList<>();
        final AABB bounds;
        final Vec3 center;
        boolean blocked;
        double distance;
        int top, alpha=255;
        Tag(BlockPos pos) {
            this.pos = pos;
            var shape = world.m_8055_(pos).m_60808_(world,pos);
            bounds = shape.m_83281_() ? new AABB(0,0,0,1,1,1) : shape.m_83215_();
            center = bounds.m_82399_().m_82520_(pos.m_123341_(),pos.m_123342_(),pos.m_123343_());
        }
        void link(BlockPos modem, String name) { link(modem,name,false); }
        void link(BlockPos modem, String name, boolean history) {
            if (!modems.contains(modem)) {
                modems.add(modem);
                byModem.computeIfAbsent(modem, k -> new ArrayList<>()).add(this);
            }
            if (name == null) lines.add(new Line(pos.equals(modem) ? tr("connected") : ClientMemory.unknown(pos),tr("unavailable"),UNKNOWN));
            else if (history) lines.add(new Line(Layout.shortName(name),tr("history")+" · "+name,HISTORY));
            else lines.add(new Line(Layout.shortName(name), name, LINK));
        }
    }
    private static Tag tag(BlockPos p) { return tags.computeIfAbsent(p, Tag::new); }
    private static void refresh(Minecraft mc) {
        tags.clear(); byModem.clear();
        Map<BlockPos,List<CCNames.Link>> names = new HashMap<>();
        if (snapshot != null) for (var link : snapshot.links())
            names.computeIfAbsent(link.modem(), k -> new ArrayList<>()).add(link);
        CCNames.nearby(world.m_7726_(), mc.f_91074_.m_20183_(), be -> {
            BlockPos p = be.m_58899_();
            if (be instanceof AbstractComputerBlockEntity computer) {
                boolean turtle = computer instanceof TurtleBlockEntity;
                int id = computer.getComputerID();
                String text = tr(turtle ? "turtle" : "computer") + " " + (id < 0 ? tr("unassigned") : "#"+id);
                Power power = turtle
                    ? Power.turtle(id, snapshot == null ? null : snapshot.turtles().get(p))
                    : computer.m_58900_().m_61145_(ComputerBlock.STATE).map(Power::computer).orElse(Power.NONE);
                tag(p).lines.add(0, new Line(text, text, turtle ? TURTLE : COMPUTER, power));
            } else if (be instanceof CableBlockEntity cable) {
                var face = CCNames.activeFace(cable);
                if (face == null) return;
                var target = p.m_121945_(face);
                if (!world.m_46749_(target)) return;
                String name = null;
                for (var link : names.getOrDefault(p, List.of())) if (link.side() == face) name = link.name();
                var cached = snapshot==null ? ClientMemory.cached(p) : List.<String>of();
                if (name==null && cached.size()==1) tag(target).link(p,cached.get(0),true);
                else tag(target).link(p,name);
            } else if (be instanceof WiredModemFullBlockEntity full && CCNames.active(full)) {
                var links = names.get(p);
                if (links == null) {
                    var cached = snapshot==null ? ClientMemory.cached(p) : List.<String>of();
                    if (cached.isEmpty()) tag(p).link(p,null);
                    else for (String name : cached) tag(p).link(p,name,true);
                }
                else for (var link : links) if (world.m_46749_(link.device())) tag(link.device()).link(p,link.name());
            }
        });
        if (mode == Mode.FOCUS) { visible = List.of(); return; }
        Vec3 eye = mc.f_91063_.m_109153_().m_90583_();
        var ordered = new ArrayList<Tag>();
        for (Tag t : tags.values()) {
            // One collision test per device per refresh, never per frame. A mounted modem
            // directly on the near face is part of the target, not an intervening wall.
            var hit=world.m_45547_(new ClipContext(eye,t.center,ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,mc.f_91074_));
            BlockPos p=hit.m_82425_();
            t.blocked=hit.m_6662_()!=HitResult.Type.MISS && !p.equals(t.pos)
                    && !(t.modems.contains(p) && world.m_7702_(p) instanceof CableBlockEntity);
            if (!mode.includes(t.blocked)) continue;
            t.distance=eye.m_82554_(t.center);
            ordered.add(t);
        }
        ordered.sort((a,b)->Layout.priority(a.blocked,a.distance,b.blocked,b.distance));
        visible=ordered;
    }
    // This stage has the world view pose. Forge 47's AFTER_LEVEL supplies a different stack.
    @SubscribeEvent public static void view(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || mode == Mode.OFF) return;
        camera = e.getCamera().m_90583_();
        projection = new Matrix4f(e.getProjectionMatrix()).mul(e.getPoseStack().m_85850_().m_252922_());
    }
    @SubscribeEvent public static void render(RenderGuiEvent.Post event) {
        var mc = Minecraft.m_91087_();
        if (mode == Mode.OFF || world == null || world != mc.f_91073_ || mc.f_91074_ == null ||
                mc.f_91066_.f_92062_ || mc.f_91080_ != null || tags.isEmpty()) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = g.m_280182_(), h = g.m_280206_();
        var focus = new LinkedHashSet<Tag>();
        if (mc.f_91077_ instanceof BlockHitResult hit && hit.m_6662_() == HitResult.Type.BLOCK) {
            var p = hit.m_82425_();
            Tag direct=tags.get(p);
            if (direct!=null && (mode!=Mode.VISIBLE || !direct.blocked)) focus.add(direct);
            for (Tag t : byModem.getOrDefault(p,List.of())) {
                if (mode!=Mode.VISIBLE || !t.blocked) focus.add(t);
            }
        }
        // Draw before the text, including focused blocks and labels dropped by collision handling.
        if (projection != null && (mode.nearby() || !focus.isEmpty())) {
            var strokes = new Strokes(g);
            // Paint far hidden outlines first; reserve label space in the opposite order.
            for (int i=visible.size()-1; i>=0; --i) {
                Tag t=visible.get(i);
                if (focus.contains(t)) continue;
                t.alpha=Layout.opacity(t.blocked,camera.m_82554_(t.center));
                outline(t,w,h,strokes,t.alpha);
            }
            for (Tag t : focus) outline(t,w,h,strokes,255);
            g.m_280262_();
        }
        List<Layout.Box> busy = new ArrayList<>();
        busy.add(new Layout.Box(w/2-6,h/2-6,w/2+6,h/2+6));
        if (!focus.isEmpty()) {
            List<Line> lines = new ArrayList<>();
            for (var tag : focus) lines.addAll(tag.lines);
            int y = h/2+14;
            for (var line : lines) {
                if (y+13 > h-30) break;
                int width = line.width(line.full);
                var box = new Layout.Box((w-width)/2,y,(w-width)/2+width,y+13);
                draw(g, box, line.full, line,255); busy.add(box); y+=14;
            }
        }
        if (!mode.nearby() || projection == null) return;
        for (var t : visible) {
            if (focus.contains(t)) continue;
            Vec3 p = t.center.m_82546_(camera);
            var xy = Layout.project(projection,p.f_82479_,p.f_82480_,p.f_82481_,w,h);
            if (xy == null) continue;
            int width = 0;
            for (var l : t.lines) width = Math.max(width,l.width(l.brief));
            int height = t.lines.size()*13;
            var box = Layout.placeLabel(xy,t.top,width,height,w,h,busy);
            boolean compact = box == null;
            if (compact) {
                width = 0;
                for (var l : t.lines) width = Math.max(width,l.width(Layout.numberOnly(l.brief)));
                box = Layout.placeLabel(xy,t.top,width,height,w,h,busy);
                if (box == null) continue;
            }
            busy.add(box);
            int y = box.top();
            for (var l : t.lines) {
                draw(g,new Layout.Box(box.left(),y,box.right(),y+13),compact ? Layout.numberOnly(l.brief) : l.brief,l,t.alpha);
                y+=13;
            }
            // Anchor a shifted label back to its device, without drawing across the crosshair.
            int anchor = Math.max(box.top(), Math.min(box.bottom(),xy.y()));
            if (anchor == t.top-2 || t.blocked) continue;
            if (Math.abs(anchor-xy.y()) >= 3 && (Math.abs(xy.x()-w/2)>6 || Math.abs(xy.y()-h/2)>24)) {
                int color = t.lines.get(0).color;
                g.m_280509_(xy.x(),Math.min(anchor,xy.y()),xy.x()+1,Math.max(anchor,xy.y()),0x99000000|(color&0xffffff));
                g.m_280509_(xy.x()-1,xy.y()-1,xy.x()+2,xy.y()+2,color);
            }
        }
    }
    private static void outline(Tag t, int w, int h, Strokes strokes, int alpha) {
        int color=Layout.fade(t.lines.get(0).color,alpha);
        t.top=OUTLINE.project(projection,t.bounds,t.pos.m_123341_()-camera.f_82479_,
            t.pos.m_123342_()-camera.f_82480_,t.pos.m_123343_()-camera.f_82481_,w,h,color,strokes);
    }
    // Same GUI buffer as fill(), but batch all sloped edges in one pass.
    private static final class Strokes implements Outline.Stroke {
        private final Matrix4f pose;
        private final VertexConsumer buffer;
        Strokes(GuiGraphics g) {
            pose = g.m_280168_().m_85850_().m_252922_();
            buffer = g.m_280091_().m_6299_(RenderType.m_285907_());
        }
        public void line(float x, float y, float u, float v, int color) {
            float len=(float)Math.hypot(u-x,v-y);
            float nx=(y-v)/len, ny=(u-x)/len;
            // Narrow dark keyline preserves contrast on snow and other bright surfaces.
            quad(x,y,u,v,nx,ny,1.12f,Layout.fade(0xAD07101C,color>>>24));
            quad(x,y,u,v,nx,ny,.56f,color);
        }
        private void quad(float x,float y,float u,float v,float nx,float ny,float r,int color) {
            float a=nx*r, b=ny*r;
            vertex(x+a-b,y+b+a,color); vertex(u+a+b,v+b-a,color);
            vertex(u-a+b,v-b-a,color); vertex(x-a-b,y-b+a,color);
        }
        private void vertex(float x,float y,int c) {
            buffer.m_252986_(pose,x,y,0).m_6122_((c>>16)&255,(c>>8)&255,c&255,c>>>24).m_5752_();
        }
    }
    private static void draw(GuiGraphics g, Layout.Box box, String text, Line line, int alpha) {
        int x=box.left(), y=box.top(), color=Layout.fade(line.color,alpha);
        g.m_280509_(x,y,box.right(),box.bottom(),Layout.fade(0xDD0B1420,alpha));
        g.m_280509_(x,y,x+2,box.bottom(),color);
        if (line.power != Power.NONE) {
            // 9 x 9 frame, 2 px stroke, aligned to the text regardless of font pack.
            int power=Layout.fade(line.power.color,alpha);
            g.m_280509_(x+6,y+2,x+15,y+4,power);
            g.m_280509_(x+6,y+9,x+15,y+11,power);
            g.m_280509_(x+6,y+4,x+8,y+9,power);
            g.m_280509_(x+13,y+4,x+15,y+9,power);
        }
        g.m_280056_(Minecraft.m_91087_().f_91062_,text,x+6+line.power.gap(),y+2,color,false);
    }
}
