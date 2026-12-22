package ccnames;

import dan200.computercraft.shared.computer.core.ComputerState;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector4f;

final class Layout {
    enum Mode {
        THROUGH, VISIBLE, FOCUS, OFF;
        Mode next() { return values()[(ordinal()+1)%values().length]; }
        boolean nearby() { return this==THROUGH || this==VISIBLE; }
        boolean includes(boolean blocked) { return this==THROUGH || (this==VISIBLE && !blocked); }
    }
    // Alpha is in 0..255. Keep through-wall text above the font shader's cutoff.
    static int opacity(boolean blocked, double distance) {
        if (!blocked) return 255;
        double t=Math.max(0,Math.min(1,(distance-2)/(CCNames.RANGE-2)));
        return (int)Math.round(204-153*t); // 80% at two blocks, 20% at the scan limit
    }
    static int fade(int argb, int alpha) {
        return ((((argb>>>24)*alpha+127)/255)<<24) | (argb&0xffffff);
    }
    static int priority(boolean blockedA,double distanceA,boolean blockedB,double distanceB) {
        return blockedA==blockedB ? Double.compare(distanceA,distanceB) : Boolean.compare(blockedA,blockedB);
    }
    enum Power {
        NONE(0), ON(0xFF56F58A), OFF(0xFF9DA4AF);
        final int color;
        Power(int color) { this.color=color; }
        int gap() { return this==NONE?0:12; }
        static Power computer(ComputerState state) { return state==ComputerState.OFF?OFF:ON; }
        static Power turtle(int id,CCNames.TurtlePower sample) {
            if(sample==null || sample.id()!=id) return NONE;
            return sample.on()?ON:OFF;
        }
    }
    record Point(int x,int y) {}
    record Box(int left,int top,int right,int bottom) {
        boolean touches(Box o) { return left<o.right+1 && right+1>o.left && top<o.bottom+1 && bottom+1>o.top; }
    }
    // Clip in the same [-w,w] space on both depth conventions.
    static void normalizeDepth(Matrix4f matrix) {
        matrix.setRow(2, matrix.getRow(2, new Vector4f()).mul(2f).sub(matrix.getRow(3, new Vector4f())));
    }
    static Point project(Matrix4f matrix,double x,double y,double z,int width,int height) {
        Vector4f v=new Vector4f((float)x,(float)y,(float)z,1).mul(matrix);
        float vx=v.x(),vy=v.y(),vz=v.z(),vw=v.w();
        if(!Float.isFinite(vx)||!Float.isFinite(vy)||!Float.isFinite(vz)||!Float.isFinite(vw)||vw<=0||Math.abs(vz)>vw||Math.abs(vx)>vw||Math.abs(vy)>vw) return null;
        return new Point(Math.round((1+vx/vw)*width/2),Math.round((1-vy/vw)*height/2));
    }
    static Box placeLabel(Point p, int top, int width, int height, int w, int h, List<Box> busy) {
        // Keep small, distant devices visible instead of covering them with their own label.
        int x=p.x-width/2;
        if (top<=p.y && top>height+2 && x>=1 && x+width<w) {
            Box above=new Box(x,top-2-height,x+width,top-2);
            boolean free=true;
            for (Box b : busy) if (above.touches(b)) { free=false; break; }
            if (free) return above;
        }
        return place(p,width,height,w,h,busy);
    }
    static Box place(Point p,int width,int height,int sw,int sh,List<Box> busy) {
        int left=p.x-width/2;
        if(left<1||left+width>=sw) return null;
        for(int dy:new int[]{-6,-20,8}) {
            int top=p.y+dy-height/2;
            if(top<1||top+height>=sh) continue;
            Box box=new Box(left,top,left+width,top+height);
            boolean available=true;
            for(Box other:busy) if(box.touches(other)){available=false;break;}
            if(available)return box;
        }
        return null;
    }
    static String numberOnly(String text) {
        int i=Math.max(text.lastIndexOf('_'),text.lastIndexOf('#'));
        if(i<0||i+1==text.length())return text;
        for(int k=i+1;k<text.length();k++)if(!Character.isDigit(text.charAt(k)))return text;
        return "#"+text.substring(i+1);
    }
    static String shortName(String name) {
        int colon=name.indexOf(':');
        return colon<0||colon==name.length()-1?name:name.substring(colon+1);
    }
}
