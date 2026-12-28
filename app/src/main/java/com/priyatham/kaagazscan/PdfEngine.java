package com.priyatham.kaagazscan;

import android.content.Context;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.io.MemoryUsageSetting;
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory;
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject;
import java.io.*;
import java.util.*;

final class PdfEngine {
    static void init(Context c){PDFBoxResourceLoader.init(c.getApplicationContext());}
    static int count(File f) throws IOException {
        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer render=new PdfRenderer(fd)){return render.getPageCount();}
        catch(SecurityException e){throw new IOException("Password-protected PDFs are not supported.",e);}
    }
    static Bitmap renderPage(File f,int index,int max)throws IOException{
        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer renderer=new PdfRenderer(fd);PdfRenderer.Page p=renderer.openPage(index)){
            return render(p,max);
        }
    }
    private static Bitmap render(PdfRenderer.Page p,int max){
        float s=Math.min(4f,max/(float)Math.max(p.getWidth(),p.getHeight()));
        int w=Math.max(1,Math.round(p.getWidth()*s)),h=Math.max(1,Math.round(p.getHeight()*s));
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);
        p.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);return b;
    }
    static void writeScans(List<File> pages,File output,float quality)throws IOException{
        if(pages.isEmpty())throw new IOException("No pages to save");
        try(PDDocument doc=new PDDocument(MemoryUsageSetting.setupTempFileOnly())){
            for(File f:pages){Bitmap b=ImageTools.decode(f,2400);try{
                float w=595,h=w*b.getHeight()/b.getWidth();if(h>842){w=842*b.getWidth()/b.getHeight();h=842;}
                addPage(doc,b,w,h,quality);
            }finally{b.recycle();}}
            doc.save(output);
        }
    }
    static void addPage(PDDocument doc,Bitmap bitmap,float width,float height,float quality)throws IOException{
        PDPage page=new PDPage(new PDRectangle(width,height));doc.addPage(page);
        PDImageXObject image=JPEGFactory.createFromImage(doc,bitmap,quality,150);
        try(PDPageContentStream stream=new PDPageContentStream(doc,page)){stream.drawImage(image,0,0,width,height);}
    }
    static void merge(List<File> sources,File out)throws IOException {
        if(sources.size()<2)throw new IOException("Select at least two PDFs");
        PDFMergerUtility m=new PDFMergerUtility();for(File f:sources)m.addSource(f);m.setDestinationFileName(out.getAbsolutePath());m.mergeDocuments(MemoryUsageSetting.setupTempFileOnly());
    }
    static void compress(File source,File out,int max,float quality)throws IOException{
        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(source,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer renderer=new PdfRenderer(fd);PDDocument doc=new PDDocument(MemoryUsageSetting.setupTempFileOnly())){
            for(int i=0;i<renderer.getPageCount();i++){
                try(PdfRenderer.Page p=renderer.openPage(i)){
                    Bitmap b=render(p,max);try{addPage(doc,b,p.getWidth(),p.getHeight(),quality);}finally{b.recycle();}
                }
            }
            doc.save(out);
        }
    }
}
