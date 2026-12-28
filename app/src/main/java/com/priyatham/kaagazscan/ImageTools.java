package com.priyatham.kaagazscan;
import android.graphics.*;
import android.media.ExifInterface;
import java.io.*;
import java.util.Arrays;

final class ImageTools {
    static Bitmap decode(File file,int max) throws IOException {
        BitmapFactory.Options b=new BitmapFactory.Options();b.inJustDecodeBounds=true;BitmapFactory.decodeFile(file.getPath(),b);
        if(b.outWidth<=0||b.outHeight<=0)throw new IOException("Unsupported or damaged image");
        b.inSampleSize=1;while(Math.max(b.outWidth,b.outHeight)/b.inSampleSize>max*2)b.inSampleSize*=2;
        b.inJustDecodeBounds=false;b.inPreferredConfig=Bitmap.Config.ARGB_8888;
        Bitmap src=BitmapFactory.decodeFile(file.getPath(),b);if(src==null)throw new IOException("Could not decode image");
        int orient=1;try{orient=new ExifInterface(file.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);}catch(Exception ignored){}
        Matrix m=new Matrix();switch(orient){case 2:m.setScale(-1,1);break;case 3:m.setRotate(180);break;case 4:m.setScale(1,-1);break;case 5:m.setRotate(90);m.postScale(-1,1);break;case 6:m.setRotate(90);break;case 7:m.setRotate(-90);m.postScale(-1,1);break;case 8:m.setRotate(-90);break;}
        if(!m.isIdentity()){Bitmap r=Bitmap.createBitmap(src,0,0,src.getWidth(),src.getHeight(),m,true);if(r!=src)src.recycle();src=r;}
        float scale=Math.min(1f,max/(float)Math.max(src.getWidth(),src.getHeight()));
        if(scale<1){Bitmap r=Bitmap.createScaledBitmap(src,Math.max(1,Math.round(src.getWidth()*scale)),Math.max(1,Math.round(src.getHeight()*scale)),true);if(r!=src)src.recycle();src=r;}
        return src;
    }
    static void jpeg(Bitmap b,File f,int quality)throws IOException{try(FileOutputStream o=new FileOutputStream(f)){if(!b.compress(Bitmap.CompressFormat.JPEG,quality,o))throw new IOException("Image write failed");}}
    static Bitmap rotate(Bitmap src){Matrix m=new Matrix();m.setRotate(90);return Bitmap.createBitmap(src,0,0,src.getWidth(),src.getHeight(),m,true);}
    static float[] full(Bitmap b){return new float[]{0,0,b.getWidth()-1,0,b.getWidth()-1,b.getHeight()-1,0,b.getHeight()-1};}
    static float[] detect(Bitmap b) {
        // Conservative bright-page bounding box; only suggest when enough bright pixels form a useful region.
        Bitmap s=Bitmap.createScaledBitmap(b,128,Math.max(1,Math.min(512,128*b.getHeight()/b.getWidth())),true);int w=s.getWidth(),h=s.getHeight();
        int[] pix=new int[w*h];s.getPixels(pix,0,w,0,0,w,h);if(s!=b)s.recycle();
        int[] rows=new int[h],cols=new int[w];int total=0;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int c=pix[y*w+x];int r=Color.red(c),g=Color.green(c),bl=Color.blue(c);int l=(r*299+g*587+bl*114)/1000;int sat=Math.max(r,Math.max(g,bl))-Math.min(r,Math.min(g,bl));if(l>155&&sat<85){rows[y]++;cols[x]++;total++;}}
        if(total<.15*w*h)return full(b);
        int x0=0,x1=w-1,y0=0,y1=h-1;while(x0<x1&&cols[x0]<h*.24)x0++;while(x1>x0&&cols[x1]<h*.24)x1--;while(y0<y1&&rows[y0]<w*.24)y0++;while(y1>y0&&rows[y1]<w*.24)y1--;
        if(x1-x0<w*.35||y1-y0<h*.35)return full(b);
        float l=Math.max(0,(x0-1)*b.getWidth()/(float)w),r=Math.min(b.getWidth()-1,(x1+1)*b.getWidth()/(float)w),t=Math.max(0,(y0-1)*b.getHeight()/(float)h),bt=Math.min(b.getHeight()-1,(y1+1)*b.getHeight()/(float)h);
        return new float[]{l,t,r,t,r,bt,l,bt};
    }
    static Bitmap crop(Bitmap src,float[] p) throws IOException {
        double a=Math.hypot(p[2]-p[0],p[3]-p[1]),b=Math.hypot(p[4]-p[6],p[5]-p[7]),c=Math.hypot(p[6]-p[0],p[7]-p[1]),d=Math.hypot(p[4]-p[2],p[5]-p[3]);
        int w=(int)Math.ceil(Math.max(a,b)),h=(int)Math.ceil(Math.max(c,d));if(w<40||h<40)throw new IOException("Crop is too small");
        float scale=Math.min(1,2400f/Math.max(w,h));w=Math.max(40,Math.round(w*scale));h=Math.max(40,Math.round(h*scale));
        float[] target={0,0,w,0,w,h,0,h};Matrix m=new Matrix();if(!m.setPolyToPoly(p,0,target,0,4))throw new IOException("Crop corners are invalid");
        Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(out);canvas.drawColor(Color.WHITE);canvas.drawBitmap(src,m,new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));return out;
    }
    // Real on-device cleanup; the adaptive threshold uses a local mean to resist uneven light.
    static Bitmap filter(Bitmap src,int mode){
        if(mode==0)return src;
        int w=src.getWidth(),h=src.getHeight(),n=w*h;int[] p=new int[n],hist=new int[256];src.getPixels(p,0,w,0,0,w,h);
        for(int i=0;i<n;i++){int v=p[i];int g=(Color.red(v)*299+Color.green(v)*587+Color.blue(v)*114)/1000;p[i]=g;hist[g]++;}
        int lo=0,hi=255,sum=0;while(lo<250&&(sum+=hist[lo])<n*.015)lo++;sum=0;while(hi>lo&&(sum+=hist[hi])<n*.015)hi--;
        for(int i=0;i<n;i++)p[i]=Math.max(0,Math.min(255,(p[i]-lo)*255/Math.max(20,hi-lo)));
        if(mode==1){for(int i=0;i<n;i++){int v=p[i];p[i]=Color.rgb(v,v,v);}}
        else {
            int[] integral=new int[(w+1)*(h+1)];int stride=w+1;for(int y=1;y<=h;y++){int run=0;for(int x=1;x<=w;x++){run+=p[(y-1)*w+x-1];integral[y*stride+x]=integral[(y-1)*stride+x]+run;}}
            int rad=Math.max(10,Math.min(w,h)/35);
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){int l=Math.max(0,x-rad),r=Math.min(w,x+rad+1),t=Math.max(0,y-rad),b=Math.min(h,y+rad+1);long area=integral[b*stride+r]-integral[t*stride+r]-integral[b*stride+l]+integral[t*stride+l];int mean=(int)(area/((r-l)*(b-t)));int z=p[y*w+x]<mean-12?0:255;p[y*w+x]=Color.rgb(z,z,z);}
        }
        Bitmap out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);out.setPixels(p,0,w,0,0,w,h);return out;
    }
}
