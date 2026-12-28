package com.priyatham.kaagazscan;

import android.content.Context;
import android.graphics.Bitmap;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.*;

final class OcrEngine {
    static synchronized File prepare(Context c)throws IOException{
        File dir=new File(c.getFilesDir(),"ocr");File tessdata=new File(dir,"tessdata");tessdata.mkdirs();
        for(String lang:new String[]{"eng","tel"}){
            String name=lang+".traineddata";File f=new File(tessdata,name);
            if(f.length()<100000){
                File tmp=new File(tessdata,name+".tmp");
                try(InputStream i=c.getAssets().open("tessdata/"+name);OutputStream o=new FileOutputStream(tmp)){DocumentStore.copy(i,o);}
                if(!tmp.renameTo(f)){tmp.delete();throw new IOException("Could not unpack offline OCR language data");}
            }
        }
        return dir;
    }
    interface Progress {void page(int current,int total);}
    static String readPdf(Context c,File f,String lang,Progress listener)throws IOException{
        File folder=prepare(c);if(!"eng".equals(lang)&&!"tel".equals(lang)&&!"eng+tel".equals(lang))throw new IOException("Invalid language");
        TessBaseAPI api=new TessBaseAPI();StringBuilder result=new StringBuilder();
        try{
            if(!api.init(folder.getAbsolutePath(),lang))throw new IOException("Offline OCR could not initialize");
            int total=PdfEngine.count(f);
            for(int i=0;i<total;i++){
                if(listener!=null)listener.page(i+1,total);
                Bitmap bmp=PdfEngine.renderPage(f,i,2200);
                try{api.setImage(bmp);String t=api.getUTF8Text();if(total>1)result.append("Page ").append(i+1).append("\n");if(t!=null)result.append(t.trim());result.append("\n\n");api.clear();}finally{bmp.recycle();}
            }
            return result.toString().trim();
        }catch(RuntimeException e){throw new IOException("OCR failed for this document",e);}
        finally{api.recycle();}
    }
}
