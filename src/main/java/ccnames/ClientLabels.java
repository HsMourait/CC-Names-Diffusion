package ccnames;

import ccnames.Layout.Mode;
import ccnames.Layout.Power;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Matrix4f;
import dan200.computercraft.shared.computer.blocks.BlockComputer;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.peripheral.modem.wired.BlockCable;
import dan200.computercraft.shared.peripheral.modem.wired.BlockWiredModemFull;
import dan200.computercraft.shared.peripheral.modem.wired.TileCable;
import dan200.computercraft.shared.peripheral.modem.wired.TileWiredModemFull;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import java.util.*;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelLastEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid=CCNames.ID,value=Dist.CLIENT)
public final class ClientLabels {
    private static final int COMPUTER=0xFF89D6FF,TURTLE=0xFF83F5BC,LINK=0xFFFFD084, HISTORY=0xFFFF9148, UNKNOWN=0xFFB2BDCB;
    private static final KeyMapping KEY=new KeyMapping("key.ccnames.mode",297,"category.ccnames");
    private static Mode mode=Mode.THROUGH;
    private static ClientLevel world;
    private static CCNames.Snapshot snapshot;
    private static int age,tick;
    private static boolean dirty=true;
    private static final Map<BlockPos,Tag> tags=new LinkedHashMap<>();
    private static final Map<BlockPos,List<Tag>> byModem=new HashMap<>();
    private static List<Tag> visible=List.of();
    private static final Outline OUTLINE = new Outline();
    private static Matrix4f projection;
    private static Vec3 camera;

    @Mod.EventBusSubscriber(modid=CCNames.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> CCNames.receive=ClientLabels::accept);
        }
        @SubscribeEvent public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(KEY);
        }
        @SubscribeEvent public static void registerOverlay(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.PLAYER_LIST.id(), "labels", (gui, pose, partialTick, width, height) ->
                render(pose, width, height));
        }
    }
    private static void reset(ClientLevel level) {
        ClientMemory.reset(level);
        world=level;snapshot=null;projection=null;dirty=true;tags.clear();byModem.clear();visible=List.of();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ClientLevel client) || event.getUseBlock()==Event.Result.DENY) return;
        var mc=Minecraft.getInstance();
        if (client!=mc.level || event.getEntity()!=mc.player) return;
        if (world!=client) reset(client);
        ClientMemory.click(event.getPos());
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void system(ClientChatReceivedEvent.System event) {
        if (world!=null && world==Minecraft.getInstance().level && !event.isOverlay()
                && ClientMemory.notice(event.getMessage())) dirty=true;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { reset(null); }
    private static void accept(CCNames.Snapshot packet,Connection connection) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null||mc.getConnection()==null||mc.getConnection().getConnection()!=connection||
            !mc.level.dimension().location().equals(packet.dimension()))return;
        if(world!=mc.level)reset(mc.level);
        snapshot=packet;age=0;dirty=true;
    }
    private static String tr(String key){return Component.translatable("ccnames."+key).getString();}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.level!=world)reset(mc.level);
        if(world==null||mc.player==null)return;
        while(KEY.consumeClick()) {
            mode = mode.next();
            mc.player.displayClientMessage(Component.translatable("ccnames."+mode.name().toLowerCase(Locale.ROOT)),true);dirty=true;
        }
        if(mc.isPaused())return;
        ClientMemory.tick();
        if(snapshot!=null&&++age>100){snapshot=null;dirty=true;}
        if(mode!=Mode.OFF&&(++tick%5==0||dirty)){refresh(mc);dirty=false;}
    }
    private record Line(String brief, String full, int color, Power power) {
        Line(String brief, String full, int color) { this(brief,full,color,Power.NONE); }
        int width(String text) { return Minecraft.getInstance().font.width(text)+12+power.gap(); }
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
            var shape = world.getBlockState(pos).getShape(world,pos);
            bounds = shape.isEmpty() ? new AABB(0,0,0,1,1,1) : shape.bounds();
            center = bounds.getCenter().add(pos.getX(),pos.getY(),pos.getZ());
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
        CCNames.nearby(world.getChunkSource(), mc.player.blockPosition(), be -> {
            BlockPos p = be.getBlockPos();
            if (be instanceof TileComputerBase computer) {
                boolean turtle = computer instanceof TileTurtle;
                int id = computer.getComputerID();
                String text = tr(turtle ? "turtle" : "computer") + " " + (id < 0 ? tr("unassigned") : "#"+id);
                Power power = turtle
                    ? Power.turtle(id, snapshot == null ? null : snapshot.turtles().get(p))
                    : computer.getBlockState().getOptionalValue(BlockComputer.STATE).map(Power::computer).orElse(Power.NONE);
                tag(p).lines.add(0, new Line(text, text, turtle ? TURTLE : COMPUTER, power));
            } else if (be instanceof TileCable cable) {
                var face = CCNames.activeFace(cable);
                if (face == null) return;
                var target = p.relative(face);
                if (!world.hasChunkAt(target)) return;
                String name = null;
                for (var link : names.getOrDefault(p, List.of())) if (link.side() == face) name = link.name();
                var cached = snapshot==null ? ClientMemory.cached(p) : List.<String>of();
                if (name==null && cached.size()==1) tag(target).link(p,cached.get(0),true);
                else tag(target).link(p,name);
            } else if (be instanceof TileWiredModemFull full && CCNames.active(full)) {
                var links = names.get(p);
                if (links == null) {
                    var cached = snapshot==null ? ClientMemory.cached(p) : List.<String>of();
                    if (cached.isEmpty()) tag(p).link(p,null);
                    else for (String name : cached) tag(p).link(p,name,true);
                }
                else for (var link : links) if (world.hasChunkAt(link.device())) tag(link.device()).link(p,link.name());
            }
        });
        if (mode == Mode.FOCUS) { visible = List.of(); return; }
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        var ordered = new ArrayList<Tag>();
        for (Tag t : tags.values()) {
            // One collision test per device per refresh, never per frame. A mounted modem
            // directly on the near face is part of the target, not an intervening wall.
            var hit=world.clip(new ClipContext(eye,t.center,ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,mc.player));
            BlockPos p=hit.getBlockPos();
            t.blocked=hit.getType()!=HitResult.Type.MISS && !p.equals(t.pos)
                    && !(t.modems.contains(p) && world.getBlockEntity(p) instanceof TileCable);
            if (!mode.includes(t.blocked)) continue;
            t.distance=eye.distanceTo(t.center);
            ordered.add(t);
        }
        ordered.sort((a,b)->Layout.priority(a.blocked,a.distance,b.blocked,b.distance));
        visible=ordered;
    }
    @SubscribeEvent public static void view(RenderLevelLastEvent event) {
        if(mode == Mode.OFF)return;
        Minecraft mc=Minecraft.getInstance();camera=mc.gameRenderer.getMainCamera().getPosition();
        projection=new Matrix4f(event.getProjectionMatrix());projection.multiply(event.getPoseStack().last().pose());
    }
    private static void render(PoseStack g,int w,int h) {
        Minecraft mc=Minecraft.getInstance();
        if(mode==Mode.OFF||world==null||world!=mc.level||mc.player==null||
            mc.options.hideGui||mc.screen!=null||tags.isEmpty())return;
        var focus = new LinkedHashSet<Tag>();
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var p = hit.getBlockPos();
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
                t.alpha=Layout.opacity(t.blocked,camera.distanceTo(t.center));
                outline(t,w,h,strokes,t.alpha);
            }
            for (Tag t : focus) outline(t,w,h,strokes,255);
            strokes.finish();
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
            Vec3 p = t.center.subtract(camera);
            var xy = Layout.project(projection,p.x,p.y,p.z,w,h);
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
                GuiComponent.fill(g,xy.x(),Math.min(anchor,xy.y()),xy.x()+1,Math.max(anchor,xy.y()),0x99000000|(color&0xffffff));
                GuiComponent.fill(g,xy.x()-1,xy.y()-1,xy.x()+2,xy.y()+2,color);
            }
        }
    }
    private static void outline(Tag t, int w, int h, Strokes strokes, int alpha) {
        int color=Layout.fade(t.lines.get(0).color,alpha);
        t.top=OUTLINE.project(projection,t.bounds,t.pos.getX()-camera.x,
            t.pos.getY()-camera.y,t.pos.getZ()-camera.z,w,h,color,strokes);
    }
    // Batch the silhouette edges in one position/color draw before GUI text.
    private static final class Strokes implements Outline.Stroke {
        private final Matrix4f pose;
        private final BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        Strokes(PoseStack g) {
            pose = g.last().pose();
            RenderSystem.enableBlend();
            RenderSystem.disableTexture();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        }
        void finish() {
            Tesselator.getInstance().end();
            RenderSystem.enableTexture();
            RenderSystem.disableBlend();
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
            buffer.vertex(pose,x,y,0).color((c>>16)&255,(c>>8)&255,c&255,c>>>24).endVertex();
        }
    }
    private static void draw(PoseStack g, Layout.Box box, String text, Line line, int alpha) {
        int x=box.left(), y=box.top(), color=Layout.fade(line.color,alpha);
        GuiComponent.fill(g,x,y,box.right(),box.bottom(),Layout.fade(0xDD0B1420,alpha));
        GuiComponent.fill(g,x,y,x+2,box.bottom(),color);
        if (line.power != Power.NONE) {
            // 9 x 9 frame, 2 px stroke, aligned to the text regardless of font pack.
            int power=Layout.fade(line.power.color,alpha);
            GuiComponent.fill(g,x+6,y+2,x+15,y+4,power);
            GuiComponent.fill(g,x+6,y+9,x+15,y+11,power);
            GuiComponent.fill(g,x+6,y+4,x+8,y+9,power);
            GuiComponent.fill(g,x+13,y+4,x+15,y+9,power);
        }
        Minecraft.getInstance().font.draw(g,text,x+6+line.power.gap(),y+2,color);
    }
}
