#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
python method.py net.minecraft.world.level.block.entity.BlockEntity:m_5995_ net.minecraftforge.common.extensions.IForgeBlockEntity:getUpdateTag net.minecraftforge.network.simple.SimpleChannel:consumerMainThread net.minecraft.world.level.chunk.ChunkSource:m_62227_
