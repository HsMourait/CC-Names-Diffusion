from pathlib import Path
import sys,subprocess
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import build
for cl,patterns in [('net.minecraft.client.gui.GuiGraphics',['void m_285795_(', 'void m_280046_(', 'MultiBufferSource$BufferSource m_', 'PoseStack m_','void m_280262_(']),('net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase',['VoxelShape m_60808_(']),('net.minecraft.world.phys.shapes.VoxelShape',['boolean m_83281_', 'AABB m_83215_']),('net.minecraft.world.phys.AABB',['public final double f_']),('com.mojang.blaze3d.vertex.VertexConsumer',['Matrix4f','int, int, int, int','void m_5752_'])]:
 text=subprocess.check_output(['javap','-c','-p','-classpath',build.cp,cl],encoding='utf8',errors='replace')
 print(cl)
 for m in text.split('\n\n'):
  if any(x in m.strip().split('\n')[0] for x in patterns):print(m[:3200] if 'GuiGraphics' in cl else m.strip().split('\n')[0])
