package ccnames;

import ccnames.Layout.Mode;
import ccnames.Layout.Power;
import com.mojang.blaze3d.systems.RenderSystem;
import dan200.computercraft.shared.computer.blocks.AbstractComputerBlockEntity;
import dan200.computercraft.shared.computer.blocks.ComputerBlock;
import dan200.computercraft.shared.peripheral.modem.wired.CableBlockEntity;
import dan200.computercraft.shared.peripheral.modem.wired.WiredModemFullBlockEntity;
import dan200.computercraft.shared.turtle.blocks.TurtleBlockEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class ClientLabels implements ClientModInitializer {
    private static final int COMPUTER = 0xFF89D6FF, TURTLE = 0xFF83F5BC, LINK = 0xFFFFD084, HISTORY=0xFFFF9148, UNKNOWN = 0xFFB2BDCB;
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(CCNames.ID, "category"));
    private static final KeyMapping KEY = new KeyMapping("key.ccnames.mode", 297, CATEGORY);
    private static Mode mode = Mode.THROUGH;
    private static ClientLevel world;
    private static CCNames.Snapshot snapshot;
    private static int age, tick;
    private static boolean dirty = true;
    private static final Map<BlockPos, Tag> tags = new LinkedHashMap<>();
    private static final Map<BlockPos, List<Tag>> byModem = new HashMap<>();
    private static List<Tag> visible = List.of();
    private static final Outline OUTLINE = new Outline();
    private static Matrix4f projection;
    private static Vec3 camera;

    @Override
    public void onInitializeClient() {
        KeyMappingHelper.registerKeyMapping(KEY);
        ClientTickEvents.END_CLIENT_TICK.register(ClientLabels::tick);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level instanceof ClientLevel client) {
                var mc = Minecraft.getInstance();
                if (client == mc.level && player == mc.player) {
                    if (world != client) reset(client);
                    ClientMemory.click(hit.getBlockPos());
                }
            }
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && world != null && world == Minecraft.getInstance().level
                    && ClientMemory.notice(message)) dirty = true;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset(null));
        ClientPlayNetworking.registerGlobalReceiver(CCNames.Snapshot.TYPE, (packet, context) -> {
            var client = context.client();
            var connection = client.getConnection().getConnection();
            client.execute(() -> accept(packet, connection));
        });
        LevelRenderEvents.END_EXTRACTION.register(ClientLabels::view);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
            Identifier.fromNamespaceAndPath(CCNames.ID, "labels"), ClientLabels::render);
    }

    private static void reset(ClientLevel level) {
        ClientMemory.reset(level);
        world = level;
        snapshot = null;
        projection = null;
        dirty = true;
        tags.clear();
        byModem.clear();
        visible = List.of();
    }
    private static void accept(CCNames.Snapshot packet, Connection connection) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.getConnection() == null || mc.getConnection().getConnection() != connection ||
            !mc.level.dimension().identifier().equals(packet.dimension())) return;
        if (world != mc.level) reset(mc.level);
        snapshot = packet;
        age = 0;
        dirty = true;
    }
    private static String tr(String key) { return Component.translatable("ccnames." + key).getString(); }

    private static void tick(Minecraft mc) {
        if (mc.level != world) reset(mc.level);
        if (world == null || mc.player == null) return;
        while (KEY.consumeClick()) {
            mode = mode.next();
            mc.player.sendOverlayMessage(Component.translatable("ccnames." + mode.name().toLowerCase(Locale.ROOT)));
            dirty = true;
        }
        if (mc.isPaused()) return;
        ClientMemory.tick();
        if (snapshot != null && ++age > 100) { snapshot = null; dirty = true; }
        if (mode != Mode.OFF && (++tick % 5 == 0 || dirty)) { refresh(mc); dirty = false; }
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
            if (be instanceof AbstractComputerBlockEntity computer) {
                boolean turtle = computer instanceof TurtleBlockEntity;
                int id = computer.getComputerID();
                String text = tr(turtle ? "turtle" : "computer") + " " + (id < 0 ? tr("unassigned") : "#"+id);
                Power power = turtle
                    ? Power.turtle(id, snapshot == null ? null : snapshot.turtles().get(p))
                    : computer.getBlockState().getOptionalValue(ComputerBlock.STATE).map(Power::computer).orElse(Power.NONE);
                tag(p).lines.add(0, new Line(text, text, turtle ? TURTLE : COMPUTER, power));
            } else if (be instanceof CableBlockEntity cable) {
                var face = CCNames.activeFace(cable);
                if (face == null) return;
                var target = p.relative(face);
                if (!world.hasChunkAt(target)) return;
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
                else for (var link : links) if (world.hasChunkAt(link.device())) tag(link.device()).link(p,link.name());
            }
        });
        if (mode == Mode.FOCUS) { visible = List.of(); return; }
        Vec3 eye = mc.gameRenderer.getMainCamera().position();
        var ordered = new ArrayList<Tag>();
        for (Tag t : tags.values()) {
            // One collision test per device per refresh, never per frame. A mounted modem
            // directly on the near face is part of the target, not an intervening wall.
            var hit=world.clip(new ClipContext(eye,t.center,ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,mc.player));
            BlockPos p=hit.getBlockPos();
            t.blocked=hit.getType()!=HitResult.Type.MISS && !p.equals(t.pos)
                    && !(t.modems.contains(p) && world.getBlockEntity(p) instanceof CableBlockEntity);
            if (!mode.includes(t.blocked)) continue;
            t.distance=eye.distanceTo(t.center);
            ordered.add(t);
        }
        ordered.sort((a,b)->Layout.priority(a.blocked,a.distance,b.blocked,b.distance));
        visible=ordered;
    }
    private static void view(LevelExtractionContext event) {
        if (mode == Mode.OFF) return;
        var cameraState = event.levelState().cameraRenderState;
        camera = cameraState.pos;
        projection = new Matrix4f(cameraState.projectionMatrix).mul(cameraState.viewRotationMatrix);
        if (RenderSystem.getDevice().isZZeroToOne()) Layout.normalizeDepth(projection);
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker tickDelta) {
        Minecraft mc = Minecraft.getInstance();
        if (mode == Mode.OFF || world == null || world != mc.level || mc.player == null || mc.options.hideGui || mc.screen != null || tags.isEmpty()) return;
        int w = g.guiWidth(), h = g.guiHeight();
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
                g.fill(xy.x(),Math.min(anchor,xy.y()),xy.x()+1,Math.max(anchor,xy.y()),0x99000000|(color&0xffffff));
                g.fill(xy.x()-1,xy.y()-1,xy.x()+2,xy.y()+2,color);
            }
        }
    }
    private static void outline(Tag t, int w, int h, Strokes strokes, int alpha) {
        int color=Layout.fade(t.lines.get(0).color,alpha);
        t.top=OUTLINE.project(projection,t.bounds,t.pos.getX()-camera.x,
            t.pos.getY()-camera.y,t.pos.getZ()-camera.z,w,h,color,strokes);
    }
    // Submit each projected edge in the current GUI extraction pass.
    private record Strokes(GuiGraphicsExtractor gui) implements Outline.Stroke {
        public void line(float x, float y, float u, float v, int color) {
            var pose = gui.pose();
            pose.pushMatrix();
            try {
                // Keep fractional widths with the integer-coordinate fill API.
                pose.translate(x, y).rotate((float)Math.atan2(v-y, u-x)).scale(1f/16);
                int length = Math.round((float)Math.hypot(u-x, v-y) * 16);
                gui.fill(-18, -18, length+18, 18, Layout.fade(0xAD07101C, color>>>24));
                gui.fill(-9, -9, length+9, 9, color);
            } finally {
                pose.popMatrix();
            }
        }
    }
    private static void draw(GuiGraphicsExtractor g, Layout.Box box, String text, Line line, int alpha) {
        int x=box.left(), y=box.top(), color=Layout.fade(line.color,alpha);
        g.fill(x,y,box.right(),box.bottom(),Layout.fade(0xDD0B1420,alpha));
        g.fill(x,y,x+2,box.bottom(),color);
        if (line.power != Power.NONE) {
            // 9 x 9 frame, 2 px stroke, aligned to the text regardless of font pack.
            int power=Layout.fade(line.power.color,alpha);
            g.fill(x+6,y+2,x+15,y+4,power);
            g.fill(x+6,y+9,x+15,y+11,power);
            g.fill(x+6,y+4,x+8,y+9,power);
            g.fill(x+13,y+4,x+15,y+9,power);
        }
        g.text(Minecraft.getInstance().font,text,x+6+line.power.gap(),y+2,color,false);
    }
}
