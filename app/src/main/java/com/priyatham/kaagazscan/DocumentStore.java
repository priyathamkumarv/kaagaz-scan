package com.priyatham.kaagazscan;

import android.content.Context;
import org.json.JSONObject;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

final class DocumentStore {
    final File root, draft;
    DocumentStore(Context c) {
        root = new File(c.getFilesDir(), "documents"); root.mkdirs();
        draft = new File(c.getFilesDir(), "draft"); draft.mkdirs();
    }
    static final class Doc {
        final String id; String title; long created; int pages; String text;
        Doc(String id,String title,long created,int pages,String text) {
            this.id=id;this.title=title;this.created=created;this.pages=pages;this.text=text==null?"":text;
        }
    }
    File pdf(Doc d){return new File(root,d.id+".pdf");}
    File meta(String id){return new File(root,id+".json");}
    File newPage(){return new File(draft, System.currentTimeMillis()+"-"+UUID.randomUUID()+".jpg");}
    static String defaultTitle(){return "Scan "+new SimpleDateFormat("dd MMM yyyy, HH:mm",Locale.getDefault()).format(new Date());}
    static String safeName(String name){String t=name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]","_").trim();return t.isEmpty()?"Document":t;}
    Doc create(String title,int pages,File source,String text) throws IOException {
        String id=UUID.randomUUID().toString();Doc d=new Doc(id,title,System.currentTimeMillis(),pages,text);
        File out=pdf(d);
        try { copy(source,out); save(d); } catch(Exception e){out.delete();meta(id).delete();throw new IOException(e);}
        return d;
    }
    void save(Doc d) throws IOException {
        File tmp=new File(root,d.id+".tmp");
        try {
            JSONObject j=new JSONObject();j.put("id",d.id);j.put("title",d.title);j.put("created",d.created);j.put("pages",d.pages);j.put("text",d.text);
            try(FileOutputStream o=new FileOutputStream(tmp)){o.write(j.toString().getBytes("UTF-8"));}
            if(!tmp.renameTo(meta(d.id)))throw new IOException("Cannot save metadata");
        }catch(Exception e){tmp.delete();throw new IOException(e);}
    }
    Doc get(String id) {
        if(id==null||!id.matches("[a-fA-F0-9-]{36}"))return null;
        try {
            JSONObject j=new JSONObject(read(meta(id)));
            Doc d=new Doc(id,j.getString("title"),j.getLong("created"),j.optInt("pages",0),j.optString("text",""));
            return pdf(d).isFile()?d:null;
        }catch(Exception e){return null;}
    }
    ArrayList<Doc> list(String query) {
        ArrayList<Doc> list=new ArrayList<>();String q=query==null?"":query.trim().toLowerCase(Locale.ROOT);
        File[] files=root.listFiles();if(files!=null)for(File f:files)if(f.getName().endsWith(".json")){
            Doc d=get(f.getName().substring(0,f.getName().length()-5));
            if(d!=null&&(q.isEmpty()||d.title.toLowerCase(Locale.ROOT).contains(q)||d.text.toLowerCase(Locale.ROOT).contains(q)))list.add(d);
        }
        list.sort((a,b)->Long.compare(b.created,a.created));return list;
    }
    void delete(Doc d){pdf(d).delete();meta(d.id).delete();}
    File[] draftFiles(){File[] fs=draft.listFiles((f,n)->n.endsWith(".jpg"));if(fs==null)return new File[0];Arrays.sort(fs,Comparator.comparing(File::getName));return fs;}
    void clearDraft(){File[] fs=draft.listFiles();if(fs!=null)for(File f:fs)f.delete();}
    static void copy(File a,File b)throws IOException{try(InputStream i=new FileInputStream(a);OutputStream o=new FileOutputStream(b)){copy(i,o);}}
    static void copy(InputStream i,OutputStream o)throws IOException {byte[] buf=new byte[65536];int n;while((n=i.read(buf))!=-1)o.write(buf,0,n);}
    static String read(File f)throws IOException {ByteArrayOutputStream b=new ByteArrayOutputStream();try(InputStream i=new FileInputStream(f)){copy(i,b);}return b.toString("UTF-8");}
    static String size(long n){if(n>=1048576)return String.format(Locale.US,"%.1f MB",n/1048576.0);return String.format(Locale.US,"%.0f KB",n/1024.0);}
}
