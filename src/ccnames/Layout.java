package ccnames;

import dan200.computercraft.shared.computer.core.ComputerState;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector4f;

final class Layout {
    enum Power {
        NONE(0), ON(0xFF56F58A), OFF(0xFF9DA4AF);
        final int color;
        Power(int color) { this.color = color; }
        int gap() { return this == NONE ? 0 : 12; }
        static Power computer(ComputerState state) {
            return state == ComputerState.OFF ? OFF : ON; // BLINKING is powered too.
        }
        static Power turtle(int id, CCNames.TurtlePower sample) {
            if (sample == null || sample.id() != id) return NONE;
            return sample.on() ? ON : OFF;
        }
    }
    record Point(int x, int y) {}
    record Box(int left, int top, int right, int bottom) {
        boolean touches(Box other) {
            return left < other.right+1 && right+1 > other.left && top < other.bottom+1 && bottom+1 > other.top;
        }
    }
    static Point project(Matrix4f matrix, double x, double y, double z, int width, int height) {
        var v = matrix.transform(new Vector4f((float)x,(float)y,(float)z,1));
        if (!v.isFinite() || v.w <= 0 || Math.abs(v.z) > v.w || Math.abs(v.x) > v.w || Math.abs(v.y) > v.w) return null;
        return new Point(Math.round((1+v.x/v.w)*width/2), Math.round((1-v.y/v.w)*height/2));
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
    static Box place(Point point, int width, int height, int screenW, int screenH, List<Box> busy) {
        int left = point.x - width/2;
        if (left < 1 || left+width >= screenW) return null;
        for (int dy : new int[]{-6,-20,8}) {
            int top = point.y+dy-height/2;
            if (top < 1 || top+height >= screenH) continue;
            Box box = new Box(left, top, left+width, top+height);
            boolean available = true;
            for (Box other : busy) if (box.touches(other)) { available = false; break; }
            if (available) return box;
        }
        return null;
    }
    static String numberOnly(String text) {
        int i = Math.max(text.lastIndexOf('_'), text.lastIndexOf('#'));
        if (i < 0 || i+1 == text.length()) return text;
        for (int k=i+1; k<text.length(); k++) if (!Character.isDigit(text.charAt(k))) return text;
        return "#"+text.substring(i+1);
    }
    static String shortName(String name) {
        int colon = name.indexOf(':');
        return colon < 0 || colon == name.length()-1 ? name : name.substring(colon+1);
    }
}
