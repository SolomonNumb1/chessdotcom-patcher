package local.botpatcher;

import android.graphics.*;
import android.os.Build;
import java.io.*;
import java.util.Arrays;

final class CoachAvatarMotion {
    private CoachAvatarMotion(){}
    static byte[] entrance(byte[] png) throws IOException {
        if(Build.VERSION.SDK_INT<30)return null;
        final int side=176, count=15;
        Bitmap image=BitmapFactory.decodeByteArray(png,0,png.length);
        if(image==null)return null;
        Bitmap frame=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
        try {
            Canvas draw=new Canvas(frame);
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            RectF area=new RectF(0,0,side,side);
            byte[][] frames=new byte[count][];
            for(int i=0;i<count;i++){
                double time=(double)i/(count-1);
                float hello=(float)Math.sin(time*Math.PI);
                float tilt=(float)Math.sin(2*time*Math.PI)*hello*8;
                frame.eraseColor(Color.TRANSPARENT);
                int depth=draw.save();
                draw.rotate(tilt,side/2f,side/2f);
                draw.scale(1-0.12f*hello,1-0.12f*hello,side/2f,side/2f);
                p.setStyle(Paint.Style.FILL); p.setAlpha(255);
                draw.drawBitmap(image,null,area,p);
                draw.restoreToCount(depth);
                if(hello>0.05f){
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.2f);
                    p.setColor(Color.rgb(98,255,225));p.setAlpha((int)(210*hello));
                    draw.drawArc(6,6,side-6,side-6,-90+300*(float)time,85,false,p);
                }
                ByteArrayOutputStream still=new ByteArrayOutputStream();
                if(!frame.compress(Bitmap.CompressFormat.WEBP_LOSSLESS,50,still))return null;
                frames[i]=still.toByteArray();
            }
            return CoachWebp.build(side,frames);
        } finally {frame.recycle();image.recycle();}
    }
}
