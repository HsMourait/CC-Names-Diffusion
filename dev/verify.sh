#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
python method.py net.minecraftforge.fml.ModContainer:displayTest net.minecraftforge.fml.javafmlmod.FMLModContainer:DisplayTest net.minecraft.client.renderer.GameRenderer:m_109153_ net.minecraft.network.FriendlyByteBuf:m_130072_ net.minecraft.world.level.Level:m_46749_
