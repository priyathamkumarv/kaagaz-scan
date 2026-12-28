package com.priyatham.kaagazscan;
import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.hardware.Camera;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

@SuppressWarnings("deprecation")
public final class ScanCameraActivity extends Activity implements SurfaceHolder.Callback {
    Camera camera; SurfaceView surface; TextView hint; Button shutter,flash; boolean taking=false; boolean lit=false;
    private int id=-1;
    private int d(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){fail("Camera permission not granted");return;}
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(0xFF0A221B);
        surface=new SurfaceView(this);root.addView(surface,new FrameLayout.LayoutParams(-1,-1));surface.getHolder().addCallback(this);
        View guide=new View(this){Paint p=new Paint(3);@Override protected void onDraw(Canvas c){
            float l=getWidth()*.10f,r=getWidth()*.90f,t=getHeight()*.16f,b=getHeight()*.77f;float z=d(23);
            p.setColor(0xFFC7F783);p.setStrokeWidth(d(3));p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(l,t,l+z,t,p);c.drawLine(l,t,l,t+z,p);c.drawLine(r,t,r-z,t,p);c.drawLine(r,t,r,t+z,p);c.drawLine(l,b,l+z,b,p);c.drawLine(l,b,l,b-z,p);c.drawLine(r,b,r-z,b,p);c.drawLine(r,b,r,b-z,p);
        }};root.addView(guide,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(d(14),d(12),d(14),d(12));top.setBackgroundColor(0xA9001A14);
        Button back=button("×");back.setOnClickListener(v->finish());top.addView(back,new LinearLayout.LayoutParams(d(54),d(48)));
        TextView title=new TextView(this);title.setText("SCAN DOCUMENT");title.setTextColor(Color.WHITE);title.setTextSize(15);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);top.addView(title,new LinearLayout.LayoutParams(0,d(48),1));
        flash=button("Flash");flash.setEnabled(false);flash.setOnClickListener(v->toggleFlash());top.addView(flash,new LinearLayout.LayoutParams(d(78),d(48)));
        root.addView(top,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(LinearLayout.VERTICAL);bottom.setGravity(Gravity.CENTER);bottom.setPadding(d(18),d(12),d(18),d(20));bottom.setBackgroundColor(0xB0001A14);
        hint=new TextView(this);hint.setText("Keep the document inside the guide • tap to focus");hint.setTextColor(Color.WHITE);hint.setTextSize(13);hint.setGravity(Gravity.CENTER);bottom.addView(hint);
        shutter=button("●  Capture");shutter.setTextSize(17);shutter.setBackgroundColor(0xFFC7F783);shutter.setTextColor(0xFF123E33);shutter.setEnabled(false);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(d(170),d(56));lp.topMargin=d(12);bottom.addView(shutter,lp);shutter.setOnClickListener(v->capture());
        root.addView(bottom,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        guide.setOnClickListener(v->{try{if(camera!=null&&!taking){camera.autoFocus((success,c)->{});hint.setText("Focus adjusted");}}catch(Exception ignored){}});
        setContentView(root);
    }
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackgroundColor(0x9927473D);return b;}
    @Override public void surfaceCreated(SurfaceHolder holder){
        if(camera!=null)return;
        try{
            Camera.CameraInfo info=new Camera.CameraInfo();int count=Camera.getNumberOfCameras();for(int i=0;i<count;i++){Camera.getCameraInfo(i,info);if(info.facing==Camera.CameraInfo.CAMERA_FACING_BACK){id=i;break;}}
            if(id<0){fail("No rear camera available. Import a photo instead.");return;}
            Camera.getCameraInfo(id,info);camera=Camera.open(id);Camera.Parameters params=camera.getParameters();
            List<Camera.Size> photos=params.getSupportedPictureSizes();if(photos!=null&&!photos.isEmpty()){
                Camera.Size chosen=photos.get(0);long best=-1;for(Camera.Size s:photos){long area=(long)s.width*s.height;if(area<=9_000_000&&area>best){chosen=s;best=area;}}
                params.setPictureSize(chosen.width,chosen.height);
            }
            List<String> focus=params.getSupportedFocusModes();if(focus!=null){if(focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))params.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);else if(focus.contains(Camera.Parameters.FOCUS_MODE_AUTO))params.setFocusMode(Camera.Parameters.FOCUS_MODE_AUTO);}
            params.setJpegQuality(94);params.setRotation(info.orientation);camera.setParameters(params);
            camera.setDisplayOrientation(info.orientation);camera.setPreviewDisplay(holder);camera.startPreview();
            shutter.setEnabled(true);List<String> modes=params.getSupportedFlashModes();flash.setEnabled(modes!=null&&modes.contains(Camera.Parameters.FLASH_MODE_TORCH));
        }catch(Exception e){fail("Camera could not open. You can import a photo instead.");}
    }
    @Override public void surfaceChanged(SurfaceHolder holder,int format,int w,int h){}
    @Override public void surfaceDestroyed(SurfaceHolder holder){release();}
    private void toggleFlash(){if(camera==null||taking)return;try{Camera.Parameters p=camera.getParameters();lit=!lit;p.setFlashMode(lit?Camera.Parameters.FLASH_MODE_TORCH:Camera.Parameters.FLASH_MODE_OFF);camera.setParameters(p);flash.setText(lit?"Flash on":"Flash");}catch(Exception ignored){}}
    private void capture(){if(camera==null||taking)return;taking=true;shutter.setEnabled(false);hint.setText("Capturing…");
        try{camera.takePicture(null,null,(data,c)->{
            try{File f=File.createTempFile("camera-",".jpg",getCacheDir());try(FileOutputStream o=new FileOutputStream(f)){o.write(data);}Intent out=new Intent();out.putExtra("path",f.getAbsolutePath());setResult(RESULT_OK,out);finish();}
            catch(IOException e){fail("Could not save photo");}
        });}catch(Exception e){taking=false;shutter.setEnabled(true);hint.setText("Capture failed • try again");}
    }
    private void release(){if(camera!=null){try{camera.stopPreview();}catch(Exception ignored){}camera.release();camera=null;}}
    @Override protected void onResume(){super.onResume();if(surface!=null&&surface.getHolder().getSurface()!=null&&surface.getHolder().getSurface().isValid()&&camera==null&&!taking)surfaceCreated(surface.getHolder());}
    @Override protected void onPause(){super.onPause();release();}
    private void fail(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();setResult(RESULT_CANCELED);finish();}
}
