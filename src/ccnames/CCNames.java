package ccnames;

import dan200.computercraft.shared.peripheral.modem.wired.CableBlock;
import dan200.computercraft.shared.peripheral.modem.wired.CableBlockEntity;
import dan200.computercraft.shared.peripheral.modem.wired.WiredModemFullBlock;
import dan200.computercraft.shared.peripheral.modem.wired.WiredModemFullBlockEntity;
import dan200.computercraft.shared.peripheral.modem.wired.WiredModemPeripheral;
import dan200.computercraft.shared.turtle.blocks.TurtleBlockEntity;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(CCNames.ID)
public final class CCNames {
    static final String ID = "ccnames";
    static final int RANGE = 20, MAX_LINKS = 512, MAX_TURTLES = 512, MAX_NAME = 128;
    private static final String PROTOCOL = "1";
    static BiConsumer<Snapshot, Connection> receive = (packet, connection) -> {};
    private final Map<ServerPlayer, Snapshot> previous = new WeakHashMap<>();

    public CCNames() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(this::onPlayerTick);
    }

    @EventBusSubscriber(modid = ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Network {
        @SubscribeEvent
        public static void register(RegisterPayloadHandlersEvent event) {
            event.registrar(PROTOCOL).optional().playToClient(Snapshot.TYPE, Snapshot.STREAM_CODEC,
                (packet, context) -> receive.accept(packet, context.connection()));
        }
    }

    record Link(BlockPos modem, Direction side, String name) {
        BlockPos device() { return modem.relative(side); }
    }
    record TurtlePower(int id, boolean on) {}
    record Snapshot(ResourceLocation dimension, List<Link> links, Map<BlockPos,TurtlePower> turtles)
        implements CustomPacketPayload {
        static final Type<Snapshot> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "nearby"));
        static final StreamCodec<FriendlyByteBuf, Snapshot> STREAM_CODEC = new StreamCodec<>() {
            @Override public Snapshot decode(FriendlyByteBuf buffer) { return read(buffer); }
            @Override public void encode(FriendlyByteBuf buffer, Snapshot value) { value.write(buffer); }
        };
        Snapshot(ResourceLocation dimension, List<Link> links) { this(dimension,links,Map.of()); }
        @Override public Type<Snapshot> type() { return TYPE; }
        void write(FriendlyByteBuf buf) {
            buf.writeResourceLocation(dimension).writeVarInt(links.size());
            for (Link link : links) {
                buf.writeBlockPos(link.modem).writeByte(link.side.ordinal());
                buf.writeUtf(link.name, MAX_NAME);
            }
            if (turtles.isEmpty()) return;
            buf.writeVarInt(turtles.size());
            turtles.forEach((pos, power) -> buf.writeBlockPos(pos).writeVarInt(power.id).writeBoolean(power.on));
        }
        static Snapshot read(FriendlyByteBuf buf) {
            var dimension = buf.readResourceLocation();
            int size = buf.readVarInt();
            if (size < 0 || size > MAX_LINKS) throw new IllegalArgumentException("Invalid CC link count");
            var result = new ArrayList<Link>(size);
            var directions = Direction.values();
            for (int i = 0; i < size; i++) {
                BlockPos modem = buf.readBlockPos();
                int face = buf.readUnsignedByte();
                if (face >= directions.length) throw new IllegalArgumentException("Invalid CC modem face");
                result.add(new Link(modem, directions[face], buf.readUtf(MAX_NAME)));
            }
            int count = buf.isReadable() ? buf.readVarInt() : 0;
            if (count < 0 || count > MAX_TURTLES) throw new IllegalArgumentException("Invalid turtle count");
            Map<BlockPos,TurtlePower> turtles = new HashMap<>();
            for (int i = 0; i < count; i++) {
                var pos = buf.readBlockPos();
                var power = new TurtlePower(buf.readVarInt(), buf.readBoolean());
                if (turtles.put(pos,power) != null) throw new IllegalArgumentException("Duplicate turtle position");
            }
            return new Snapshot(dimension,List.copyOf(result),Map.copyOf(turtles));
        }
    }

    static void nearby(ChunkSource chunks, BlockPos center, java.util.function.Consumer<BlockEntity> visit) {
        int x=center.getX(), y=center.getY(), z=center.getZ();
        for (int i=(x-RANGE)>>4; i<=(x+RANGE)>>4; i++) {
            for (int j=(z-RANGE)>>4; j<=(z+RANGE)>>4; j++) {
                LevelChunk chunk=chunks.getChunkNow(i,j);
                if(chunk==null) continue;
                for(var be:chunk.getBlockEntities().values()) {
                    if(be.isRemoved()) continue;
                    BlockPos p=be.getBlockPos();
                    int dy=p.getY()-y;
                    if(Math.abs(dy)>RANGE) continue;
                    int dx=p.getX()-x, dz=p.getZ()-z;
                    if(dx*dx+dy*dy+dz*dz<=RANGE*RANGE) visit.accept(be);
                }
            }
        }
    }

    static Direction activeFace(CableBlockEntity cable) {
        var variant=cable.getBlockState().getValue(CableBlock.MODEM);
        return variant.isPeripheralOn() ? variant.getFacing() : null;
    }
    static boolean active(WiredModemFullBlockEntity modem) {
        return modem.getBlockState().getValue(WiredModemFullBlock.PERIPHERAL_ON);
    }
    private static void add(List<Link> links, BlockPos pos, Direction face, WiredModemPeripheral modem) {
        if(modem==null || links.size()>=MAX_LINKS) return;
        Object[] value=modem.getNameLocal();
        if(value!=null && value.length>0 && value[0] instanceof String name && !name.isBlank() && name.length()<=MAX_NAME)
            links.add(new Link(pos,face,name));
    }
    static void collect(BlockEntity be,List<Link> links) {
        if(be instanceof CableBlockEntity cable) {
            var face=activeFace(cable);
            if(face!=null && cable.getPeripheral(face) instanceof WiredModemPeripheral modem)
                add(links,be.getBlockPos(),face,modem);
        } else if(be instanceof WiredModemFullBlockEntity full && active(full)) {
            for(Direction face:Direction.values())
                if(full.getPeripheral(face) instanceof WiredModemPeripheral modem)
                    add(links,be.getBlockPos(),face,modem);
        }
    }
    private void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount%10!=0) return;
        if (!player.connection.getConnection().isMemoryConnection() && !player.connection.hasChannel(Snapshot.TYPE)) return;
        var level=player.serverLevel();
        var links=new ArrayList<Link>();
        var turtles=new HashMap<BlockPos,TurtlePower>();
        nearby(level.getChunkSource(),player.blockPosition(),be -> {
            if(be instanceof TurtleBlockEntity turtle) {
                if(turtles.size()>=MAX_TURTLES) return;
                var live=turtle.getServerComputer();
                turtles.put(turtle.getBlockPos(),new TurtlePower(turtle.getComputerID(),live!=null && live.isOn()));
            } else collect(be,links);
        });
        var packet=new Snapshot(level.dimension().location(),List.copyOf(links),Map.copyOf(turtles));
        if(!packet.equals(previous.put(player,packet)) || player.tickCount%60==0)
            PacketDistributor.sendToPlayer(player, packet);
    }
}
