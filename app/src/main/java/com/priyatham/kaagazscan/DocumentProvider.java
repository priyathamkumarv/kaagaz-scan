package com.priyatham.kaagazscan;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class DocumentProvider extends ContentProvider {
    private DocumentStore store;
    @Override public boolean onCreate(){store=new DocumentStore(getContext());return true;}
    static Uri uri(DocumentStore.Doc d){return Uri.parse("content://com.priyatham.kaagazscan.files/document/"+d.id);}
    private DocumentStore.Doc item(Uri u){if(u.getPathSegments().size()!=2||!"document".equals(u.getPathSegments().get(0)))return null;return store.get(u.getLastPathSegment());}
    @Override public String getType(Uri u){return "application/pdf";}
    @Override public Cursor query(Uri u,String[] projection,String selection,String[] args,String sort){
        DocumentStore.Doc d=item(u);if(d==null)return null;
        String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
        MatrixCursor c=new MatrixCursor(cols);Object[] vals=new Object[cols.length];
        for(int i=0;i<cols.length;i++)if(OpenableColumns.DISPLAY_NAME.equals(cols[i]))vals[i]=DocumentStore.safeName(d.title)+".pdf";else if(OpenableColumns.SIZE.equals(cols[i]))vals[i]=store.pdf(d).length();
        c.addRow(vals);return c;
    }
    @Override public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
        DocumentStore.Doc d=item(u);if(d==null||!"r".equals(mode))throw new FileNotFoundException();
        return ParcelFileDescriptor.open(store.pdf(d),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
