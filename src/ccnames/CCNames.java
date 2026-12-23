package ccnames;

import dan200.computercraft.shared.turtle.blocks.TurtleBlockEntity;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import dan200.computercraft.shared.peripheral.modem.wired.*;

@Mod(CCNames.ID)
public final class CCNames {
    static final String ID = "ccnames";
    static final int RANGE = 20, MAX_LINKS = 512, MAX_TURTLES = 512, MAX_NAME = 128;
    private static final String PROTOCOL = "1";
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath(ID, "nearby"), () -> PROTOCOL,
        NetworkRegistry.acceptMissingOr(PROTOCOL), NetworkRegistry.acceptMissingOr(PROTOCOL));
    // Installed by the physical client. Common classes never reference client-only classes.
    static BiConsumer<Snapshot, Connection> receive = (packet, connection) -> {};
    private final Map<ServerPlayer, Snapshot> previous = new WeakHashMap<>();

    public CCNames() {
        CHANNEL.messageBuilder(Snapshot.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(Snapshot::write).decoder(Snapshot::read)
            .consumerMainThread((packet, context) -> receive.accept(packet, context.get().getNetworkManager()))
            .add();
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerTick);
    }

    record Link(BlockPos modem, Direction side, String name) {
        BlockPos device() { return modem.m_121945_(side); }
    }
    record TurtlePower(int id, boolean on) {}
    record Snapshot(ResourceLocation dimension, List<Link> links, Map<BlockPos,TurtlePower> turtles) {
        Snapshot(ResourceLocation dimension, List<Link> links) { this(dimension,links,Map.of()); }
        void write(FriendlyByteBuf buf) {
            buf.m_130085_(dimension).m_130130_(links.size());
            for (Link link : links) {
                buf.m_130064_(link.modem).writeByte(link.side.ordinal());
                buf.m_130072_(link.name, MAX_NAME);
            }
            // Optional trailing section: 1.0.0/1.0.1 only send the link prefix.
            if (turtles.isEmpty()) return;
            buf.m_130130_(turtles.size());
            turtles.forEach((pos, power) -> {
                buf.m_130064_(pos).m_130130_(power.id).writeBoolean(power.on);
            });
        }
        static Snapshot read(FriendlyByteBuf buf) {
            var dimension = buf.m_130281_();
            int size = buf.m_130242_();
            if (size < 0 || size > MAX_LINKS) throw new IllegalArgumentException("Invalid CC link count");
            var result = new ArrayList<Link>(size);
            var directions = Direction.values();
            for (int i = 0; i < size; i++) {
                BlockPos modem = buf.m_130135_();
                int face = buf.readUnsignedByte();
                if (face >= directions.length) throw new IllegalArgumentException("Invalid CC modem face");
                result.add(new Link(modem, directions[face], buf.m_130136_(MAX_NAME)));
            }
            int count = buf.isReadable() ? buf.m_130242_() : 0;
            if (count < 0 || count > MAX_TURTLES) throw new IllegalArgumentException("Invalid turtle count");
            Map<BlockPos,TurtlePower> turtles = new HashMap<>();
            for (int i = 0; i < count; i++) {
                var pos = buf.m_130135_();
                var power = new TurtlePower(buf.m_130242_(),buf.readBoolean());
                if (turtles.put(pos,power) != null) throw new IllegalArgumentException("Duplicate turtle position");
            }
            return new Snapshot(dimension,List.copyOf(result),Map.copyOf(turtles));
        }
    }

    // m_7131_ = getChunkNow. Never load new chunks or scan blocks individually.
    static void nearby(ChunkSource chunks, BlockPos center, java.util.function.Consumer<BlockEntity> visit) {
        int x = center.m_123341_(), y = center.m_123342_(), z = center.m_123343_();
        for (int i = (x-RANGE)>>4; i <= (x+RANGE)>>4; i++) {
            for (int j = (z-RANGE)>>4; j <= (z+RANGE)>>4; j++) {
                LevelChunk chunk = chunks.m_7131_(i,j);
                if (chunk == null) continue;
                for (var be : chunk.m_62954_().values()) {
                    if (be.m_58901_()) continue;
                    BlockPos p = be.m_58899_();
                    int dy = p.m_123342_()-y;
                    if (Math.abs(dy) > RANGE) continue;
                    int dx = p.m_123341_()-x, dz = p.m_123343_()-z;
                    if (dx*dx+dy*dy+dz*dz <= RANGE*RANGE) visit.accept(be);
                }
            }
        }
    }

    static Direction activeFace(CableBlockEntity cable) {
        var state = cable.m_58900_().m_61143_(CableBlock.MODEM);
        return ModemState.connected(state) ? state.getFacing() : null;
    }
    static boolean active(WiredModemFullBlockEntity modem) {
        return modem.m_58900_().m_61143_(WiredModemFullBlock.PERIPHERAL_ON);
    }
    private static void add(List<Link> links, BlockPos pos, Direction face, WiredModemPeripheral modem) {
        if (modem == null || links.size() >= MAX_LINKS) return;
        Object[] value = modem.getNameLocal(); // Live attachment, not a stale saved ID.
        if (value != null && value.length > 0 && value[0] instanceof String name &&
            !name.isBlank() && name.length() <= MAX_NAME) links.add(new Link(pos, face, name));
    }
    static void collect(BlockEntity be, List<Link> links) {
        if (be instanceof CableBlockEntity cable) {
            var face = activeFace(cable);
            if (face != null && cable.getPeripheral(face) instanceof WiredModemPeripheral modem)
                add(links, be.m_58899_(), face, modem);
        } else if (be instanceof WiredModemFullBlockEntity full && active(full)) {
            for (Direction face : Direction.values()) add(links, be.m_58899_(), face, full.getPeripheral(face));
        }
    }
    private void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.f_19797_ % 10 != 0 || player.f_8906_ == null) return;
        var connection = player.f_8906_.f_9742_;
        if (!connection.m_129531_() && !CHANNEL.isRemotePresent(connection)) return;
        var level = player.m_284548_();
        var links = new ArrayList<Link>();
        var turtles = new HashMap<BlockPos,TurtlePower>();
        nearby(level.m_7726_(), player.m_20183_(), be -> {
            if (be instanceof TurtleBlockEntity turtle) {
                if (turtles.size() >= MAX_TURTLES) return;
                // Read the live registry only. Creating a computer could assign an ID.
                var live = turtle.getServerComputer();
                turtles.put(turtle.m_58899_(), new TurtlePower(turtle.getComputerID(),live != null && live.isOn()));
            } else collect(be, links);
        });
        var packet = new Snapshot(level.m_46472_().m_135782_(),List.copyOf(links),Map.copyOf(turtles));
        if (!packet.equals(previous.put(player, packet)) || player.f_19797_ % 60 == 0)
            CHANNEL.sendTo(packet, connection, NetworkDirection.PLAY_TO_CLIENT);
    }
}
