package com.priyatham.kaagazscan;
import android.content.Context;
import android.graphics.*;
import android.view.*;

final class CropView extends View {
    private Bitmap bmp;private float[] corners;private RectF imageRect=new RectF();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private int active=-1; private float scale; 
    CropView(Context c,Bitmap b){super(c);setBitmap(b);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
    void setBitmap(Bitmap b){bmp=b;corners=ImageTools.full(b);invalidate();}
    Bitmap bitmap(){return bmp;}
    float[] points(){return corners.clone();}
    void auto(){corners=ImageTools.detect(bmp);invalidate();}
    void reset(){corners=ImageTools.full(bmp);invalidate();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);c.drawColor(Color.rgb(20,38,33));if(bmp==null)return;
        scale=Math.min((getWidth()-20f)/bmp.getWidth(),(getHeight()-20f)/bmp.getHeight());float w=bmp.getWidth()*scale,h=bmp.getHeight()*scale;
        imageRect.set((getWidth()-w)/2,(getHeight()-h)/2,(getWidth()+w)/2,(getHeight()+h)/2);
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);c.drawBitmap(bmp,null,imageRect,paint);
        Path poly=new Path();float[][] xy=new float[4][2];for(int i=0;i<4;i++){xy[i][0]=imageRect.left+corners[i*2]*scale;xy[i][1]=imageRect.top+corners[i*2+1]*scale;if(i==0)poly.moveTo(xy[i][0],xy[i][1]);else poly.lineTo(xy[i][0],xy[i][1]);}poly.close();
        Path mask=new Path();mask.setFillType(Path.FillType.EVEN_ODD);mask.addRect(imageRect,Path.Direction.CW);mask.addPath(poly);paint.setColor(0x99000000);c.drawPath(mask,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3*getResources().getDisplayMetrics().density);paint.setColor(0xFFC7F783);c.drawPath(poly,paint);
        paint.setStyle(Paint.Style.FILL);for(int i=0;i<4;i++){paint.setColor(0xFFC7F783);c.drawCircle(xy[i][0],xy[i][1],9*getResources().getDisplayMetrics().density,paint);paint.setColor(0xFF183E30);c.drawCircle(xy[i][0],xy[i][1],4*getResources().getDisplayMetrics().density,paint);}
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent e){
        if(bmp==null||scale<=0)return false;
        float x=(e.getX()-imageRect.left)/scale,y=(e.getY()-imageRect.top)/scale;
        if(e.getAction()==MotionEvent.ACTION_DOWN){float best=Float.MAX_VALUE;active=-1;for(int i=0;i<4;i++){float d=(float)Math.hypot(x-corners[2*i],y-corners[2*i+1]);if(d<best){best=d;active=i;}}getParent().requestDisallowInterceptTouchEvent(true);return true;}
        if(e.getAction()==MotionEvent.ACTION_MOVE&&active>=0){float oldX=corners[2*active],oldY=corners[2*active+1];corners[2*active]=Math.max(0,Math.min(bmp.getWidth()-1,x));corners[2*active+1]=Math.max(0,Math.min(bmp.getHeight()-1,y));if(!valid(corners)){corners[2*active]=oldX;corners[2*active+1]=oldY;}invalidate();return true;}
        if(e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL){active=-1;getParent().requestDisallowInterceptTouchEvent(false);return true;}return true;
    }
    private static boolean valid(float[] p){float sign=0;for(int i=0;i<4;i++){int a=i*2,b=((i+1)%4)*2,c=((i+2)%4)*2;float v=(p[b]-p[a])*(p[c+1]-p[b+1])-(p[b+1]-p[a+1])*(p[c]-p[b]);if(Math.abs(v)<100)return false;if(i==0)sign=v;else if(v*sign<0)return false;}return true;}
}
