package br.com.menuxdelivery.printbeta;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.*;
import android.print.*;
import android.widget.Toast;
import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import org.json.*;

final class A4 {
    final Main main;
    final Api api;
    final String store;
    File file;
    int pages;
    A4(Main main,String store){this.main=main;this.api=Worker.api;this.store=store;}
    void say(String s){Toast.makeText(main,s,Toast.LENGTH_LONG).show();}
    void open(){
        new AlertDialog.Builder(main).setTitle("A4 • "+api.stores.get(store))
          .setMessage("Para Wi-Fi, conecte o celular e a impressora à mesma rede. Confirme a impressão no Android ou compartilhe o PDF com o aplicativo da impressora.")
          .setPositiveButton("Pedidos de hoje",(d,w)->load(null,false))
          .setNeutralButton("Teste A4",(d,w)->load(null,true)).setNegativeButton("Voltar",null).show();
    }
    void load(String selected,boolean test){
        say(test?"Gerando teste A4…":"Consultando pedidos…");
        new Thread(()->{
            try{
                JSONObject item=null;
                if(test){
                    try(InputStream in=main.getAssets().open("test.json")){
                        ByteArrayOutputStream buf=new ByteArrayOutputStream();copy(in,buf);
                        item=new JSONObject(buf.toString("UTF-8"));
                        item.getJSONObject("order").put("created_at",OffsetDateTime.now().toString());
                    }
                }else{
                    JSONArray data=api.delta(store,LocalDate.now(Ticket.ZONE).toString(),new JSONObject()).getJSONArray("changed");
                    List<String> labels=new ArrayList<>(),ids=new ArrayList<>();
                    for(int i=0;i<data.length();i++){
                        JSONObject row=data.getJSONObject(i),o=row.getJSONObject("order");
                        if(!store.equals(o.getString("restaurant_id"))||"cancelled".equals(o.getString("status")))continue;
                        String id=o.getString("id");
                        if(id.equals(selected)){item=row;break;}
                        ids.add(id);
                        labels.add("#"+o.get("daily_number")+" • "+Ticket.field(o,"customer_name")+(o.isNull("table_number")?"":" • Mesa "+o.get("table_number")));
                    }
                    if(selected==null){
                        main.runOnUiThread(()->{
                            if(!valid())return;
                            if(ids.isEmpty()){say("Nenhum pedido disponível hoje.");return;}
                            new AlertDialog.Builder(main).setTitle("Pedidos de hoje • últimos 100")
                              .setItems(labels.toArray(new String[0]),(d,i)->load(ids.get(i),false)).setNegativeButton("Voltar",null).show();
                        });return;
                    }
                }
                if(item==null)throw new IOException();
                Ticket ticket=new Ticket();
                ticket.order(test?"MENUX • TESTE A4":api.stores.get(store),item,ZonedDateTime.now(Ticket.ZONE).format(DateTimeFormatter.ofPattern("dd/MM/yy, HH:mm")));
                file=PdfShare.create(main);
                try(FileOutputStream out=new FileOutputStream(file)){pages=new Layout(main).render(ticket,out);}
                main.runOnUiThread(()->{if(valid())choose();});
            }catch(Exception ex){main.runOnUiThread(()->{if(valid())say("Não foi possível gerar a comanda. Confira a conexão e o pedido.");});}
        }).start();
    }
    boolean valid(){return !main.isDestroyed()&&!main.isFinishing()&&Worker.api==api&&main.a4==this;}
    void choose(){
        new AlertDialog.Builder(main).setTitle("Comanda A4")
          .setItems(new String[]{"Imprimir pelo Android","Compartilhar PDF • Epson iPrint e outros","Salvar PDF"},(d,i)->{
            try{
                if(i==0){
                    main.getSystemService(PrintManager.class).print("Comanda MENUX",new Adapter(file,pages),
                        new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME).build());
                }else if(i==1){
                    Uri uri=Uri.parse("content://"+PdfShare.AUTH+"/"+file.getName());
                    Intent send=new Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM,uri);
                    send.setClipData(ClipData.newRawUri("Comanda",uri));send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    main.startActivity(Intent.createChooser(send,"Enviar comanda para"));
                }else{
                    main.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                      .setType("application/pdf").putExtra(Intent.EXTRA_TITLE,"Comanda-MENUX.pdf"),42);
                }
            }catch(Exception e){say("Opção indisponível. Tente salvar o PDF.");}
          }).setNegativeButton("Voltar",null).show();
    }
    static void copy(InputStream in,OutputStream out)throws IOException{
        byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
    }
    void save(Uri uri){
        new Thread(()->{
            try(InputStream in=new FileInputStream(file);OutputStream out=main.getContentResolver().openOutputStream(uri)){
                copy(in,out);main.runOnUiThread(()->say("PDF salvo."));
            }catch(Exception e){main.runOnUiThread(()->say("Não foi possível salvar o PDF."));}
        }).start();
    }
    static final class Adapter extends PrintDocumentAdapter {
        final File file;final int pages;
        Adapter(File f,int n){file=f;pages=n;}
        public void onLayout(PrintAttributes old,PrintAttributes next,CancellationSignal signal,LayoutResultCallback cb,Bundle extras){
            if(signal.isCanceled()){cb.onLayoutCancelled();return;}
            cb.onLayoutFinished(new PrintDocumentInfo.Builder("Comanda-MENUX.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(pages).build(),false);
        }
        public void onWrite(PageRange[] ranges,ParcelFileDescriptor dest,CancellationSignal signal,WriteResultCallback cb){
            new Thread(()->{
                if(signal.isCanceled()){cb.onWriteCancelled();return;}
                try(InputStream in=new FileInputStream(file);OutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(dest)){copy(in,out);}
                catch(Exception ex){cb.onWriteFailed("Falha ao enviar PDF.");return;}
                if(signal.isCanceled())cb.onWriteCancelled();else cb.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
            }).start();
        }
    }
    static final class Layout {
        final PdfDocument pdf=new PdfDocument();
        PdfDocument.Page page;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Typeface bold,normal;
        int number;
        float y;
        final float left=32,right=550;
        Layout(Context c){
            normal=Typeface.createFromAsset(c.getAssets(),"Regular.ttf");
            bold=Typeface.createFromAsset(c.getAssets(),"Bold.ttf");
        }
        Canvas space(float h){
            if(page==null||y+h>810){
                if(page!=null)pdf.finishPage(page);
                page=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,++number).create());y=32;
            }
            return page.getCanvas();
        }
        int render(Ticket ticket,OutputStream out)throws Exception{
            try{
                for(int i=0;i<ticket.blocks.length();i++){
                    JSONObject b=ticket.blocks.getJSONObject(i);
                    String style=b.getString("style"),str=b.getString("text").trim();
                    if(style.equals("rule")||style.equals("dotted")){
                        Canvas c=space(9);float dash=style.equals("rule")?3:1;
                        for(float x=left;x<right;x+=dash+2)c.drawLine(x,y+4,x+dash,y+4,p);
                        y+=9;continue;
                    }
                    float size=style.equals("order")?17.25f:style.equals("heading")?12.75f:style.equals("product")?11.25f:style.equals("total")?12:10.5f;
                    boolean strong=Arrays.asList("heading","order","label","product","price","total","field_label").contains(style);
                    boolean center=Arrays.asList("heading","order","label","center").contains(style);
                    float step=size*1.25f+(style.equals("order")||style.equals("label")?5:2);
                    p.setTextSize(size);
                    String prefix=b.has("label")?b.getString("label")+" ":"";
                    do{
                        Canvas c=space(step);
                        float x=left+(style.equals("option")?6:0);
                        if(!prefix.isEmpty()){
                            p.setTypeface(bold);c.drawText(prefix,x,y+size,p);x+=p.measureText(prefix);prefix="";
                        }
                        p.setTypeface(strong?bold:normal);
                        int len=p.breakText(str,true,right-x,null);
                        if(len<str.length()){
                            int split=str.lastIndexOf(' ',len-1);if(split>0)len=split;
                            if(len<1)throw new IOException();
                        }
                        String line=str.substring(0,len).trim();
                        if(center)x=(left+right-p.measureText(line))/2;
                        if(style.equals("price"))x=right-p.measureText(line);
                        c.drawText(line,x,y+size,p);
                        if(b.has("right")){
                            String value=b.getString("right");p.setTypeface(bold);
                            c.drawText(value,right-p.measureText(value),y+size,p);
                        }
                        y+=step;str=str.substring(len).trim();
                    }while(!str.isEmpty());
                }
                pdf.finishPage(page);page=null;pdf.writeTo(out);
                return number;
            }finally{if(page!=null)pdf.finishPage(page);pdf.close();}
        }
    }
}
