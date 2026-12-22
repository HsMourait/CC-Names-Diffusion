package ccnames;

import net.minecraft.world.phys.AABB;
import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;

/** Project only the silhouette of a selection box. All coordinates are camera-relative. */
final class Outline {
    interface Stroke { void line(float x1, float y1, float x2, float y2, int color); }
    private final Vector4f[] corners = new Vector4f[8];
    private final Vector4f start = new Vector4f(), end = new Vector4f();
    Outline() {
        for (int i=0; i<8; i++) corners[i] = new Vector4f();
    }
    private static float component(Vector4f v,int index) {
        return index==0 ? v.x() : index==1 ? v.y() : v.z();
    }
    // Each bit selects the positive side of X, Y or Z. An edge is on the
    // silhouette exactly when one of its two adjoining faces faces the eye.
    int project(Matrix4f view, AABB box, double dx, double dy, double dz,
                int width, int height, int color, Stroke stroke) {
        float x0=(float)(box.minX+dx), x1=(float)(box.maxX+dx);
        float y0=(float)(box.minY+dy), y1=(float)(box.maxY+dy);
        float z0=(float)(box.minZ+dz), z1=(float)(box.maxZ+dz);
        int low=(x0>0?1:0)|(y0>0?2:0)|(z0>0?4:0);
        int high=(x1<0?1:0)|(y1<0?2:0)|(z1<0?4:0);
        if ((low|high)==0) return height;
        int outside=63;
        for (int i=0; i<8; i++) {
            Vector4f p = corners[i];
            p.set((i&1)==0?x0:x1,(i&2)==0?y0:y1,(i&4)==0?z0:z1,1);
            p.transform(view);
            if (!Float.isFinite(p.x()) || !Float.isFinite(p.y()) || !Float.isFinite(p.z()) || !Float.isFinite(p.w())) return height;
            outside &= (p.x() < -p.w()?1:0)|(p.x()>p.w()?2:0)|(p.y() < -p.w()?4:0)|
                       (p.y()>p.w()?8:0)|(p.z() < -p.w()?16:0)|(p.z()>p.w()?32:0);
        }
        if (outside!=0) return height;
        int top=height;
        for (int i=0; i<8; i++) {
            int facing=(low & ~i)|(high & i);
            for (int axis=1; axis<=4; axis<<=1) {
                if ((i&axis)!=0 || Integer.bitCount(facing & ~axis)!=1) continue;
                Vector4f a=corners[i], b=corners[i|axis];
                // Clip in homogeneous coordinates before division, including the near plane.
                float from=0, to=1;
                for (int plane=0; plane<6; plane++) {
                    int component=plane>>1, sign=(plane&1)==0 ? 1 : -1;
                    float u=a.w()+sign*component(a,component), v=b.w()+sign*component(b,component);
                    if (u<0 && v<0) { to=-1; break; }
                    if (u<0) from=Math.max(from,u/(u-v));
                    if (v<0) to=Math.min(to,u/(u-v));
                }
                if (from>=to) continue;
                start.set(a.x(),a.y(),a.z(),a.w()); start.lerp(b,from);
                end.set(a.x(),a.y(),a.z(),a.w()); end.lerp(b,to);
                if (start.w()<=0 || end.w()<=0) continue;
                float ax=(1+start.x()/start.w())*width/2, ay=(1-start.y()/start.w())*height/2;
                float bx=(1+end.x()/end.w())*width/2, by=(1-end.y()/end.w())*height/2;
                if (Math.abs(ax-bx)+Math.abs(ay-by)<.01f) continue;
                stroke.line(ax,ay,bx,by,color);
                top=Math.min(top,(int)Math.min(ay,by));
            }
        }
        return top;
    }
}
