#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
python map.py Connection Font KeyMapping Options Minecraft ChunkStatus GuiGraphics Vec3i Vec3 HitResult Level BlockGetter ResourceKey 'PoseStack$Pose' ClientChunkCache Gui Camera Entity ChunkSource BlockEntity ClientPacketListener FriendlyByteBuf ClipContext 'ClipContext$Block' 'ClipContext$Fluid' 'HitResult$Type' Player ServerPlayer BlockPos LevelChunk Direction Component 'Font$DisplayMode' > names.txt
python api.py 'f:client.event.RenderLevelStageEvent$Stage' 'f:network.NetworkEvent$Context' 'f:event.TickEvent$PlayerTickEvent' 'f:network.simple.SimpleChannel$MessageBuilder' 'f:client.event.RenderGuiEvent$Post' f:fml.loading.FMLEnvironment m:world.level.ClipContext m:core.Vec3i
