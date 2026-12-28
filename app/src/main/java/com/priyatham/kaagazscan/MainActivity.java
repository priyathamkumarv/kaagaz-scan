package com.priyatham.kaagazscan;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public final class MainActivity extends Activity {
    private static final int BG=0xFFF5F7F1, INK=0xFF142D26, MUTED=0xFF587167, GREEN=0xFF176B50, DEEP=0xFF143E33, LIME=0xFFC7F783, WHITE=0xFFFFFFFF, EDGE=0xFFDDE6DC;
    private static final int CAMERA=10, IMPORT_IMAGES=11, IMPORT_PDFS=12, MERGE_FILES=13, COMPRESS_FILE=14, EXPORT_PDF=15, EXPORT_TEXT=16, CAMERA_PERMISSION=17;
    private LinearLayout shell,body,nav;private String screen="home";private DocumentStore store;private final ArrayList<File> pages=new ArrayList<>();
    private final ExecutorService worker=Executors.newSingleThreadExecutor();private ProgressDialog progress;
    private DocumentStore.Doc current;private int viewerPage=0;private Bitmap viewerBitmap;private File exportFile;private String exportText;
    private Bitmap editingBitmap;private boolean busy=false;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));
        store=new DocumentStore(this);PdfEngine.init(this);restoreDraft();showHome("");
    }
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable bg(int color,int r,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    private TextView label(String s,float size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(2),1);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private TextView action(String text,boolean primary,Runnable click){TextView b=label(text,14,primary?WHITE:GREEN,true);b.setGravity(Gravity.CENTER);b.setPadding(dp(12),dp(12),dp(12),dp(12));b.setBackground(bg(primary?GREEN:WHITE,14,primary?0:EDGE));b.setMinHeight(dp(46));b.setClickable(true);b.setFocusable(true);b.setOnClickListener(v->click.run());return b;}
    private TextView iconButton(String s,Runnable click){TextView b=action(s,false,click);b.setTextSize(13);return b;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void gap(LinearLayout l,int d){View x=new View(this);l.addView(x,new LinearLayout.LayoutParams(-1,dp(d)));}
    private void marginAdd(LinearLayout parent,View child,int h,int gap){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,h<0?h:dp(h));p.bottomMargin=dp(gap);parent.addView(child,p);}
    private void equal(LinearLayout parent,View child,int margin){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);if(parent.getChildCount()>0)p.leftMargin=dp(margin);parent.addView(child,p);}
    private LinearLayout card(){LinearLayout c=col();c.setPadding(dp(16),dp(16),dp(16),dp(16));c.setBackground(bg(WHITE,19,EDGE));return c;}
    private void clearEditing(){if(editingBitmap!=null&&!editingBitmap.isRecycled()){editingBitmap.recycle();editingBitmap=null;}}
    private void clearViewer(){if(viewerBitmap!=null&&!viewerBitmap.isRecycled()){viewerBitmap.recycle();viewerBitmap=null;}}
    private void page(String which,String title,String subtitle,boolean back,boolean bottom){
        if(!"edit".equals(which))clearEditing();if(!"viewer".equals(which))clearViewer();screen=which;
        shell=col();shell.setBackgroundColor(BG);shell.setPadding(dp(16),0,dp(16),0);
        LinearLayout head=row();head.setPadding(0,dp(16),0,dp(12));
        if(back){TextView b=iconButton("‹",this::back);b.setTextSize(26);head.addView(b,new LinearLayout.LayoutParams(dp(48),dp(48)));View sp=new View(this);head.addView(sp,new LinearLayout.LayoutParams(dp(10),1));}
        LinearLayout titlebox=col();titlebox.addView(label(title,back?22:26,INK,true));if(subtitle!=null&&!subtitle.isEmpty())titlebox.addView(label(subtitle,12,MUTED,false));head.addView(titlebox,new LinearLayout.LayoutParams(0,-2,1));
        if(!back){TextView privateBadge=label("OFFLINE",10,GREEN,true);privateBadge.setGravity(Gravity.CENTER);privateBadge.setBackground(bg(0xFFE4F1E4,20,0));privateBadge.setPadding(dp(9),dp(7),dp(9),dp(7));head.addView(privateBadge);}
        shell.addView(head);
        body=col();shell.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        if(bottom){
            nav=row();nav.setPadding(0,dp(9),0,dp(11));nav.setBackgroundColor(BG);
            equal(nav,action("Library","home".equals(which),()->showHome("")),6);
            equal(nav,action("Scan","draft".equals(which),this::showDraft),6);
            equal(nav,action("Tools","tools".equals(which),this::showTools),6);
            equal(nav,action("About","about".equals(which),this::showAbout),6);
            shell.addView(nav);
        }
        setContentView(shell);
    }
    private LinearLayout scroller(){ScrollView s=new ScrollView(this);s.setFillViewport(false);s.setClipToPadding(false);LinearLayout l=col();l.setPadding(0,0,0,dp(12));s.addView(l);body.addView(s,new LinearLayout.LayoutParams(-1,0,1));return l;}
    private void showHome(String filter){
        page("home","Kaagaz Scan","కాగజ్ స్కాన్  •  Private document tools",false,true);
        LinearLayout hero=col();hero.setPadding(dp(19),dp(18),dp(19),dp(18));hero.setBackground(bg(DEEP,24,0));
        hero.addView(label("YOUR SCANNER.\nYOUR DATA.",24,LIME,true));gap(hero,5);hero.addView(label("Capture, clean, combine and search documents. No account or internet needed.",14,0xFFE5F1E7,false));gap(hero,14);
        LinearLayout heroActions=row();TextView capture=action("📷  Scan now",true,this::openCamera);capture.setTextColor(DEEP);capture.setBackground(bg(LIME,14,0));equal(heroActions,capture,8);
        TextView importBtn=action("＋ Import photo",false,this::pickImages);equal(heroActions,importBtn,8);hero.addView(heroActions);marginAdd(body,hero,-2,12);
        if(!pages.isEmpty()){TextView resume=action("Resume draft • "+pages.size()+" page"+(pages.size()==1?"":"s"),false,this::showDraft);marginAdd(body,resume,-2,10);}
        LinearLayout controls=row();controls.addView(label("My documents",19,INK,true),new LinearLayout.LayoutParams(0,-2,1));controls.addView(iconButton("＋ PDF",this::pickPdfs));marginAdd(body,controls,-2,8);
        EditText search=new EditText(this);search.setSingleLine(true);search.setTextSize(14);search.setHint("Search title or extracted text");search.setText(filter);search.setPadding(dp(14),dp(11),dp(14),dp(11));search.setBackground(bg(WHITE,14,EDGE));marginAdd(body,search,-2,8);
        ScrollView sv=new ScrollView(this);LinearLayout list=col();sv.addView(list);body.addView(sv,new LinearLayout.LayoutParams(-1,0,1));fillDocs(list,filter);
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int st,int before,int count){fillDocs(list,s.toString());}public void afterTextChanged(Editable e){}});
    }
    private void fillDocs(LinearLayout l,String q){
        l.removeAllViews();ArrayList<DocumentStore.Doc> documents=store.list(q);
        if(documents.isEmpty()){LinearLayout c=card();c.setGravity(Gravity.CENTER);c.addView(label(q.isEmpty()?"No documents yet":"No matching documents",17,INK,true));gap(c,7);TextView t=label(q.isEmpty()?"Scan a page or import a PDF to start your private library.":"Try a different title or OCR keyword.",13,MUTED,false);t.setGravity(Gravity.CENTER);c.addView(t);marginAdd(l,c,-2,8);return;}
        for(DocumentStore.Doc d:documents){LinearLayout c=card();LinearLayout rr=row();TextView symbol=label("PDF",13,GREEN,true);symbol.setGravity(Gravity.CENTER);symbol.setBackground(bg(0xFFE7F1E4,12,0));rr.addView(symbol,new LinearLayout.LayoutParams(dp(51),dp(51)));
            LinearLayout info=col();info.setPadding(dp(12),0,dp(8),0);TextView title=label(d.title,15,INK,true);title.setMaxLines(2);info.addView(title);String meta=d.pages+" page"+(d.pages==1?"":"s")+"  •  "+DocumentStore.size(store.pdf(d).length())+(d.text.isEmpty()?"":"  •  OCR");info.addView(label(meta,12,MUTED,false));rr.addView(info,new LinearLayout.LayoutParams(0,-2,1));rr.addView(label("›",24,GREEN,true));c.addView(rr);c.setOnClickListener(v->showViewer(d,0));marginAdd(l,c,-2,8);}
    }
    private void restoreDraft(){
        HashMap<String,File> fs=new HashMap<>();for(File f:store.draftFiles())fs.put(f.getName(),f);
        String order=getPreferences(MODE_PRIVATE).getString("draft_order","");for(String n:order.split("\\n"))if(fs.containsKey(n))pages.add(fs.remove(n));ArrayList<File> rest=new ArrayList<>(fs.values());rest.sort(Comparator.comparing(File::getName));pages.addAll(rest);
    }
    private void persistDraft(){StringBuilder s=new StringBuilder();for(File f:pages)s.append(f.getName()).append("\n");getPreferences(MODE_PRIVATE).edit().putString("draft_order",s.toString()).apply();}
    private void showDraft(){
        page("draft","Scan workspace","Capture pages, crop and combine into one PDF",false,true);
        LinearLayout l=scroller();LinearLayout a=row();equal(a,action("📷  Add photo",true,this::openCamera),8);equal(a,action("＋ Import",false,this::pickImages),8);marginAdd(l,a,-2,10);
        if(pages.isEmpty()){LinearLayout e=card();e.addView(label("Your document starts here",19,INK,true));gap(e,6);e.addView(label("Capture a receipt, certificate or set of notes. Add more pages, adjust the corners, and save one PDF.",14,MUTED,false));marginAdd(l,e,-2,10);}
        for(int i=0;i<pages.size();i++){final int idx=i;File f=pages.get(i);LinearLayout c=card();LinearLayout rr=row();ImageView pic=new ImageView(this);pic.setScaleType(ImageView.ScaleType.FIT_CENTER);pic.setBackground(bg(BG,9,0));try{pic.setImageBitmap(ImageTools.decode(f,150));}catch(Exception ignored){}rr.addView(pic,new LinearLayout.LayoutParams(dp(70),dp(94)));
            LinearLayout info=col();info.setPadding(dp(12),0,0,0);info.addView(label("Page "+(i+1),17,INK,true));gap(info,5);info.addView(label("Tap Edit to crop, rotate or clean",12,MUTED,false));gap(info,8);info.addView(action("Edit page",false,()->showEditor(f)));rr.addView(info,new LinearLayout.LayoutParams(0,-2,1));c.addView(rr);gap(c,8);LinearLayout b=row();equal(b,iconButton("↑ Move",()->move(idx,-1)),6);equal(b,iconButton("↓ Move",()->move(idx,1)),6);equal(b,iconButton("Remove",()->{pages.remove(idx).delete();persistDraft();showDraft();}),6);c.addView(b);marginAdd(l,c,-2,9);
        }
        if(!pages.isEmpty()){marginAdd(body,action("Save PDF  ·  "+pages.size()+" pages",true,this::saveDraft),-2,8);marginAdd(body,action("Discard draft",false,()->confirm("Discard draft?","All draft pages will be removed. Saved PDFs are not affected.",()->{store.clearDraft();pages.clear();persistDraft();showDraft();})),-2,4);}
    }
    private void move(int pos,int dir){int to=pos+dir;if(to<0||to>=pages.size())return;Collections.swap(pages,pos,to);persistDraft();showDraft();}
    private void showEditor(File f){
        try{clearEditing();editingBitmap=ImageTools.decode(f,2400);}catch(Exception e){toast("Unable to open image");return;}
        page("edit","Edit page","Drag all four corners to straighten the document",true,false);
        CropView crop=new CropView(this,editingBitmap);body.addView(crop,new LinearLayout.LayoutParams(-1,0,1));gap(body,8);
        LinearLayout rr=row();equal(rr,iconButton("Auto crop",crop::auto),5);equal(rr,iconButton("Reset",crop::reset),5);equal(rr,iconButton("Rotate ↻",()->{Bitmap old=editingBitmap;editingBitmap=ImageTools.rotate(old);crop.setBitmap(editingBitmap);if(old!=editingBitmap)old.recycle();}),5);marginAdd(body,rr,-2,10);
        RadioGroup filters=new RadioGroup(this);filters.setOrientation(RadioGroup.HORIZONTAL);filters.setGravity(Gravity.CENTER);String[] names={"Color","Gray","B&W"};
        for(int i=0;i<3;i++){RadioButton r=new RadioButton(this);r.setId(100+i);r.setText(names[i]);r.setTextColor(INK);filters.addView(r,new RadioGroup.LayoutParams(0,dp(44),1));}filters.check(100);marginAdd(body,filters,-2,8);
        marginAdd(body,action("Apply crop and filter",true,()->{float[] points=crop.points();int mode=filters.getCheckedRadioButtonId()-100;Bitmap source=editingBitmap;task("Cleaning page…",()->{
                Bitmap warped=ImageTools.crop(source,points);Bitmap result=ImageTools.filter(warped,mode);File tmp=File.createTempFile("edit-",".tmp",store.draft);try{ImageTools.jpeg(result,tmp,94);if(!tmp.renameTo(f))throw new IOException("Could not replace page");}finally{tmp.delete();if(result!=warped)result.recycle();warped.recycle();}return true;
            },ok->{showDraft();toast("Page updated");});}),-2,8);
    }
    private void saveDraft(){
        askTitle("Save scanned PDF",DocumentStore.defaultTitle(),name->{ArrayList<File> copy=new ArrayList<>(pages);task("Creating PDF offline…",()->{
            File tmp=temp("scan",".pdf");try{PdfEngine.writeScans(copy,tmp,.88f);return store.create(name,copy.size(),tmp,"");}finally{tmp.delete();}
        },d->{store.clearDraft();pages.clear();persistDraft();showViewer(d,0);toast("PDF saved on this device");});});
    }
    private void openCamera(){if(pages.size()>=80){toast("Save this 80-page draft before adding more");return;}if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA},CAMERA_PERMISSION);return;}startActivityForResult(new Intent(this,ScanCameraActivity.class),CAMERA);}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==CAMERA_PERMISSION){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)openCamera();else toast("Camera permission is optional. You can import photos.");}}
    private void picker(String kind,int req,boolean multi){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(kind);i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,multi);try{startActivityForResult(i,req);}catch(ActivityNotFoundException e){toast("No system file picker is available");}}
    private void pickImages(){picker("image/*",IMPORT_IMAGES,true);}
    private void pickPdfs(){picker("application/pdf",IMPORT_PDFS,true);}
    private File temp(String prefix,String postfix)throws IOException{return File.createTempFile(prefix,postfix,getCacheDir());}
    private File copyUri(Uri u,String suffix)throws IOException{
        File f=temp("import-",suffix);try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(f)){if(in==null)throw new IOException("Cannot read selected file");DocumentStore.copy(in,out);return f;}catch(Exception e){f.delete();throw new IOException(e);}
    }
    private String fileName(Uri u){try(android.database.Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst()){String s=c.getString(0);return s==null?"Imported PDF":s.replaceFirst("(?i)\\.pdf$","");}}catch(Exception ignored){}return "Imported PDF";}
    private List<Uri> uris(Intent i){ArrayList<Uri> list=new ArrayList<>();ClipData d=i.getClipData();if(d!=null){for(int x=0;x<d.getItemCount();x++){Uri u=d.getItemAt(x).getUri();if(u!=null)list.add(u);}}else if(i.getData()!=null)list.add(i.getData());return list;}
    private File makePage(File src)throws IOException{File out=store.newPage();Bitmap b=ImageTools.decode(src,2400);try{ImageTools.jpeg(b,out,94);return out;}finally{b.recycle();}}
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null)return;
        if(req==CAMERA){String path=data.getStringExtra("path");if(path==null)return;File src=new File(path);task("Preparing photo…",()->{try{return makePage(src);}finally{src.delete();}},f->{pages.add(f);persistDraft();showEditor(f);});}
        else if(req==IMPORT_IMAGES){List<Uri> items=uris(data);int allowance=80-pages.size();if(allowance<=0){toast("Draft is full");return;}if(items.size()>allowance)items=items.subList(0,allowance);List<Uri> selected=new ArrayList<>(items);task("Importing photos…",()->{
                ArrayList<File> files=new ArrayList<>();try{for(Uri u:selected){File f=copyUri(u,".img");try{files.add(makePage(f));}finally{f.delete();}}return files;}catch(Exception e){for(File f:files)f.delete();throw e;}
            },files->{pages.addAll(files);persistDraft();if(files.size()==1)showEditor(files.get(0));else showDraft();});}
        else if(req==IMPORT_PDFS){List<Uri> items=uris(data);task("Importing PDFs…",()->{ArrayList<DocumentStore.Doc> resultDocs=new ArrayList<>();for(Uri u:items){File f=copyUri(u,".pdf");try{int n=PdfEngine.count(f);resultDocs.add(store.create(fileName(u),n,f,""));}finally{f.delete();}}return resultDocs;},ds->{if(ds.size()==1)showViewer(ds.get(0),0);else showHome("");toast(ds.size()+" PDFs saved");});}
        else if(req==MERGE_FILES){List<Uri> items=uris(data);if(items.size()<2){toast("Choose at least two PDFs");return;}askTitle("Merge PDFs","Merged document",name->task("Merging PDFs…",()->{ArrayList<File> fs=new ArrayList<>();File out=temp("merge",".pdf");try{for(Uri u:items){File f=copyUri(u,".pdf");fs.add(f);PdfEngine.count(f);}PdfEngine.merge(fs,out);return store.create(name,PdfEngine.count(out),out,"");}finally{for(File f:fs)f.delete();out.delete();}},d->showViewer(d,0)));}
        else if(req==COMPRESS_FILE){Uri u=data.getData();if(u==null)return;task("Importing PDF…",()->{File f=copyUri(u,".pdf");try{return store.create(fileName(u),PdfEngine.count(f),f,"");}finally{f.delete();}},this::compressDialog);}
        else if(req==EXPORT_PDF&&data.getData()!=null&&exportFile!=null){File source=exportFile;Uri u=data.getData();task("Exporting PDF…",()->{try(OutputStream o=getContentResolver().openOutputStream(u,"w");InputStream in=new FileInputStream(source)){if(o==null)throw new IOException("Cannot write destination");DocumentStore.copy(in,o);}return true;},x->toast("PDF exported"));}
        else if(req==EXPORT_TEXT&&data.getData()!=null&&exportText!=null){String copy=exportText;Uri u=data.getData();task("Exporting text…",()->{try(OutputStream o=getContentResolver().openOutputStream(u,"w")){if(o==null)throw new IOException("Cannot write destination");o.write(copy.getBytes("UTF-8"));}return true;},x->toast("Text exported"));}
    }
    private void showViewer(DocumentStore.Doc d,int p){
        clearViewer();current=d;viewerPage=Math.max(0,Math.min(d.pages-1,p));page("viewer",d.title,DocumentStore.size(store.pdf(d).length())+"  •  "+d.pages+" pages",true,false);
        ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setBackground(bg(0xFFE7EBE4,16,EDGE));body.addView(image,new LinearLayout.LayoutParams(-1,0,1));gap(body,7);
        LinearLayout controls=row();equal(controls,iconButton("‹ Prev",()->{if(viewerPage>0)showViewer(d,viewerPage-1);}),7);TextView pg=label((viewerPage+1)+" / "+d.pages,14,INK,true);pg.setGravity(Gravity.CENTER);equal(controls,pg,7);equal(controls,iconButton("Next ›",()->{if(viewerPage+1<d.pages)showViewer(d,viewerPage+1);}),7);marginAdd(body,controls,-2,8);
        LinearLayout actions=row();equal(actions,action("OCR text",true,()->ocrDialog(d)),6);equal(actions,action("Export",false,()->exportPdf(d)),6);equal(actions,action("Share",false,()->share(d)),6);marginAdd(body,actions,-2,8);
        LinearLayout tools=row();equal(tools,iconButton("Compress",()->compressDialog(d)),6);equal(tools,iconButton("Rename",()->askTitle("Rename document",d.title,name->{d.title=name;try{store.save(d);showViewer(d,viewerPage);}catch(IOException e){toast("Could not rename document");}})),6);equal(tools,iconButton("Delete",()->confirm("Delete PDF?","This will permanently remove the local PDF and OCR text.",()->{store.delete(d);showHome("");})),6);marginAdd(body,tools,-2,8);
        final int index=viewerPage;task("Opening page…",()->PdfEngine.renderPage(store.pdf(d),index,1500),b->{viewerBitmap=b;image.setImageBitmap(b);});
    }
    private void ocrDialog(DocumentStore.Doc d){
        if(!d.text.isEmpty()){
            new AlertDialog.Builder(this).setTitle("Extracted text").setItems(new String[]{"View / copy saved text","Run OCR again"},(dlg,i)->{if(i==0)showText(d);else chooseLanguage(d);}).show();
        }else chooseLanguage(d);
    }
    private void chooseLanguage(DocumentStore.Doc d){
        String[] langs={"English","తెలుగు (Telugu)","English + తెలుగు"};String[] codes={"eng","tel","eng+tel"};
        new AlertDialog.Builder(this).setTitle("Offline OCR • all pages").setSingleChoiceItems(langs,2,(dlg,idx)->{}).setPositiveButton("Recognize",(dialog,which)->{
            ListView list=((AlertDialog)dialog).getListView();int idx=list.getCheckedItemPosition();if(idx<0)idx=2;final String lang=codes[idx];
            task("Recognizing text on device…",()->{String s=OcrEngine.readPdf(this,store.pdf(d),lang,(pg,total)->runOnUiThread(()->{if(progress!=null)progress.setMessage("Reading page "+pg+" of "+total+"…");}));d.text=s;store.save(d);return d;},this::showText);
        }).setNegativeButton("Cancel",null).show();
    }
    private void showText(DocumentStore.Doc d){
        LinearLayout l=col();l.setPadding(dp(18),dp(6),dp(18),dp(6));ScrollView s=new ScrollView(this);TextView text=label(d.text.isEmpty()?"No readable text was detected. Try a sharper scan or another language.":d.text,15,INK,false);text.setTextIsSelectable(true);s.addView(text);l.addView(s,new LinearLayout.LayoutParams(-1,dp(320)));
        AlertDialog dia=new AlertDialog.Builder(this).setTitle("OCR result • local only").setView(l).setPositiveButton("Copy",(dialog,w)->{if(!d.text.isEmpty()){((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Kaagaz Scan",d.text));toast("Text copied");}}).setNeutralButton("Export TXT",(dialog,w)->{if(!d.text.isEmpty())exportTxt(d);}).setNegativeButton("Close",null).create();dia.show();
    }
    private void exportPdf(DocumentStore.Doc d){exportFile=store.pdf(d);createDocument("application/pdf",DocumentStore.safeName(d.title)+".pdf",EXPORT_PDF);}
    private void exportTxt(DocumentStore.Doc d){exportText=d.text;createDocument("text/plain",DocumentStore.safeName(d.title)+".txt",EXPORT_TEXT);}
    private void createDocument(String mime,String name,int req){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,name);try{startActivityForResult(i,req);}catch(ActivityNotFoundException e){toast("No system export picker available");}}
    private void share(DocumentStore.Doc d){Uri u=DocumentProvider.uri(d);Intent i=new Intent(Intent.ACTION_SEND);i.setType("application/pdf");i.putExtra(Intent.EXTRA_STREAM,u);i.setClipData(ClipData.newUri(getContentResolver(),"PDF",u));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(Intent.createChooser(i,"Share PDF"));}catch(ActivityNotFoundException e){toast("No share app is installed");}}
    private void showTools(){
        page("tools","PDF toolbox","Local processing. Your originals stay safe.",false,true);LinearLayout l=scroller();
        tool(l,"01","Merge PDFs","Combine multiple PDFs without rasterizing them. Choose stored documents or files.","Merge from library",this::mergeLibrary,"Choose PDF files",()->picker("application/pdf",MERGE_FILES,true));
        tool(l,"02","Compress PDF","Create a smaller image-based copy by selecting a resolution and JPEG quality.","Choose from library",()->selectDoc("Choose a PDF",this::compressDialog),"Choose PDF file",()->picker("application/pdf",COMPRESS_FILE,false));
        tool(l,"03","Extract text","Read Telugu, English or both with the bundled offline OCR engine. Copy, search or export text.","Choose a stored PDF",()->selectDoc("Choose a PDF",this::ocrDialog),null,null);
        tool(l,"04","Image to PDF","Capture or import images, adjust page corners and create a multipage PDF.","Start scanning",this::showDraft,null,null);
        TextView note=label("Compression makes an image-based copy. It may remove selectable text, forms or annotations; your original stays unchanged.",12,MUTED,false);marginAdd(l,note,-2,0);
    }
    private void tool(LinearLayout parent,String number,String title,String detail,String first,Runnable f,String second,Runnable sec){
        LinearLayout c=card();LinearLayout r=row();TextView n=label(number,14,GREEN,true);n.setGravity(Gravity.CENTER);n.setBackground(bg(0xFFE5F1E3,10,0));r.addView(n,new LinearLayout.LayoutParams(dp(42),dp(42)));LinearLayout h=col();h.setPadding(dp(12),0,0,0);h.addView(label(title,20,INK,true));r.addView(h);c.addView(r);gap(c,9);c.addView(label(detail,14,MUTED,false));gap(c,13);c.addView(action(first,true,f));if(second!=null){gap(c,8);c.addView(action(second,false,sec));}marginAdd(parent,c,-2,11);
    }
    private void mergeLibrary(){
        ArrayList<DocumentStore.Doc> docs=store.list("");if(docs.size()<2){toast("Save or import at least two PDFs first");return;}String[] names=new String[docs.size()];boolean[] checked=new boolean[docs.size()];for(int i=0;i<docs.size();i++)names[i]=docs.get(i).title+" ("+docs.get(i).pages+" p)";
        new AlertDialog.Builder(this).setTitle("Select PDFs in displayed order").setMultiChoiceItems(names,checked,(d,i,on)->checked[i]=on).setPositiveButton("Continue",(dia,w)->{
            ArrayList<File> fs=new ArrayList<>();for(int i=0;i<checked.length;i++)if(checked[i])fs.add(store.pdf(docs.get(i)));if(fs.size()<2){toast("Select at least two documents");return;}
            askTitle("Merge PDFs","Merged document",name->task("Combining PDFs offline…",()->{File out=temp("merge",".pdf");try{PdfEngine.merge(fs,out);return store.create(name,PdfEngine.count(out),out,"");}finally{out.delete();}},d->showViewer(d,0)));
        }).setNegativeButton("Cancel",null).show();
    }
    private void compressDialog(DocumentStore.Doc d){
        String[] labels={"Balanced • sharper (1600 px)","Small • 1100 px","Very small • 850 px"};
        int[] sizes={1600,1100,850};float[] quality={.72f,.55f,.42f};
        new AlertDialog.Builder(this).setTitle("Compress a copy • image-based").setSingleChoiceItems(labels,0,(dlg,i)->{}).setPositiveButton("Compress",(dialog,wh)->{
            int idx=((AlertDialog)dialog).getListView().getCheckedItemPosition();if(idx<0)idx=0;final int n=idx;
            task("Compressing PDF offline…",()->{File out=temp("compressed",".pdf");try{PdfEngine.compress(store.pdf(d),out,sizes[n],quality[n]);if(out.length()>=store.pdf(d).length())return null;return store.create(d.title+" (compressed)",PdfEngine.count(out),out,"");}finally{out.delete();}},result->{if(result==null)toast("Original is already smaller. No duplicate saved.");else{long before=store.pdf(d).length(),after=store.pdf(result).length();showViewer(result,0);toast("Reduced "+Math.round(100*(before-after)/(double)before)+"% · original kept");}});
        }).setNegativeButton("Cancel",null).show();
    }
    private void selectDoc(String title,Consumer<DocumentStore.Doc> next){ArrayList<DocumentStore.Doc> docs=store.list("");if(docs.isEmpty()){toast("Import or scan a PDF first");return;}String[] a=new String[docs.size()];for(int i=0;i<a.length;i++)a[i]=docs.get(i).title;new AlertDialog.Builder(this).setTitle(title).setItems(a,(d,i)->next.accept(docs.get(i))).setNegativeButton("Cancel",null).show();}
    private void showAbout(){
        page("about","About Kaagaz Scan","Version 1.0 · open-source Android",false,true);LinearLayout l=scroller();
        LinearLayout c=card();c.addView(label("Private scans, offline.",23,INK,true));gap(c,10);c.addView(label("No ads. No registration. No external AI APIs. This app has no internet permission; Telugu and English OCR language data are included in the APK.",14,MUTED,false));gap(c,8);c.addView(label("Documents and extracted text are stored in app-private storage. Share or export explicitly using Android's file picker. Uninstalling removes private document data, so export files you want to keep.",14,MUTED,false));marginAdd(l,c,-2,12);
        LinearLayout license=card();license.addView(label("Open-source components",18,INK,true));gap(license,8);license.addView(label("Kaagaz Scan — MIT\nPDFBox-Android — Apache-2.0\nTesseract4Android + Tesseract language data — Apache-2.0\nBouncy Castle — MIT-style license",14,MUTED,false));gap(license,8);license.addView(label("Independent project; not affiliated with any other scanning service.",12,MUTED,false));marginAdd(l,license,-2,12);
        LinearLayout draft=card();draft.addView(label("Storage",18,INK,true));gap(draft,6);draft.addView(label("Manage saved PDFs in Library. To keep a backup, use Export. Draft pages are retained locally until saved or discarded.",14,MUTED,false));marginAdd(l,draft,-2,12);
    }
    private void askTitle(String title,String init,Consumer<String> next){EditText name=new EditText(this);name.setSingleLine(true);name.setText(init);name.selectAll();name.setPadding(dp(18),dp(12),dp(18),dp(12));AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(name).setPositiveButton("Save",null).setNegativeButton("Cancel",null).create();d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{String s=name.getText().toString().trim();if(s.isEmpty()){name.setError("Enter a name");return;}d.dismiss();next.accept(s);}));d.show();}
    private void confirm(String title,String message,Runnable yes){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("Confirm",(d,w)->yes.run()).setNegativeButton("Cancel",null).show();}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private <T> void task(String message,Callable<T> callable,Consumer<T> done){
        if(busy)return;busy=true;progress=new ProgressDialog(this);progress.setMessage(message);progress.setIndeterminate(true);progress.setCancelable(false);progress.show();
        worker.submit(()->{try{T result=callable.call();runOnUiThread(()->{if(isFinishing())return;busy=false;if(progress!=null){progress.dismiss();progress=null;}done.accept(result);});}
            catch(Exception|LinkageError e){runOnUiThread(()->{if(isFinishing())return;busy=false;if(progress!=null){progress.dismiss();progress=null;}String msg=e.getMessage();new AlertDialog.Builder(this).setTitle("Could not finish").setMessage(msg==null?"Please try again with another file.":msg).setPositiveButton("OK",null).show();});}});
    }
    private void back(){if(busy)return;if("edit".equals(screen))showDraft();else if("viewer".equals(screen)||!"home".equals(screen))showHome("");else finish();}
    @Override public void onBackPressed(){back();}
    @Override protected void onDestroy(){super.onDestroy();worker.shutdown();if(progress!=null)progress.dismiss();clearEditing();clearViewer();}
}
