package br.com.menuxdelivery.printbeta;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.*;
import org.json.*;

final class Updates {
    private static final String BASE="https://menuxdelivery.com.br/";
    private final Main owner;
    private Button banner;
    private boolean checking,downloading,waiting;
    private long last;
    private JSONObject release;
    Updates(Main owner){this.owner=owner;}
    void header(){
        banner=owner.button("Atualizar agora",true,v->confirm());
        display();
    }
    private void display(){
        banner.setVisibility(release==null?View.GONE:View.VISIBLE);
        banner.setEnabled(!downloading);
        if(release!=null)banner.setText(downloading?"Baixando atualização…":"Versão "+release.optString("version")+" • Atualizar agora");
    }
    void footer(){
        try{
            String version=owner.getPackageManager().getPackageInfo(owner.getPackageName(),0).versionName;
            owner.button("Versão "+version+" • Verificar atualizações",false,v->{
                if(release!=null)confirm();else check(true);
            });
        }catch(Exception ignored){}
    }
    void resume(){
        if(waiting){
            waiting=false;
            if(owner.getPackageManager().canRequestPackageInstalls())download();
            else info("Instalação não autorizada. A versão atual continua disponível.");
        }else if(System.currentTimeMillis()-last>900000)check(false);
    }
    void info(String text){Toast.makeText(owner,text,Toast.LENGTH_LONG).show();}
    static byte[] read(String path,int limit)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(BASE+path).openConnection();
        c.setConnectTimeout(10000);c.setReadTimeout(20000);c.setUseCaches(false);c.setInstanceFollowRedirects(false);
        try{
            if(c.getResponseCode()!=200)throw new IOException();
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[8192];int n;
                while((n=in.read(buf))!=-1){
                    if(out.size()+n>limit)throw new IOException();
                    out.write(buf,0,n);
                }
                return out.toByteArray();
            }
        }finally{c.disconnect();}
    }
    void check(boolean manual){
        if(checking||downloading)return;
        checking=true;last=System.currentTimeMillis();
        if(manual)info("Verificando versão…");
        new Thread(()->{
            try{
                JSONObject data=new JSONObject(new String(read("menux-print-android.json?t="+last/900000,4096),"UTF-8"));
                int current=owner.getPackageManager().getPackageInfo(owner.getPackageName(),0).versionCode;
                boolean newer=data.getInt("code")>current;
                if(!data.getString("sha256").matches("[0-9a-f]{64}")||!data.getString("version").matches("[0-9.]{1,20}"))throw new IOException();
                owner.runOnUiThread(()->{
                    checking=false;if(owner.isDestroyed())return;
                    release=newer?data:null;display();
                    if(manual){if(newer)confirm();else info("Você já está na versão mais recente.");}
                });
            }catch(Exception ex){owner.runOnUiThread(()->{checking=false;if(manual)info("Não foi possível verificar. Tente novamente.");});}
        }).start();
    }
    boolean ready(){
        if(Worker.running||Worker.starting||Worker.testing){
            info("Pare a impressão automática e aguarde o fim do envio antes de atualizar.");return false;
        }
        return true;
    }
    void confirm(){
        if(release==null||downloading||!ready())return;
        new AlertDialog.Builder(owner).setTitle("Atualizar MENUX Print?")
          .setMessage("O Android vai pedir confirmação. Depois, abra o app, entre novamente e reative a impressão. Confira os pedidos recebidos durante a pausa.")
          .setNegativeButton("Agora não",null).setPositiveButton("Atualizar",(d,w)->{
            if(owner.getPackageManager().canRequestPackageInstalls())download();
            else try{
                waiting=true;
                owner.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+owner.getPackageName())));
            }catch(Exception e){waiting=false;info("Autorize a instalação pelo MENUX Print nas configurações do Android.");}
          }).show();
    }
    void download(){
        if(downloading||release==null||!ready())return;
        JSONObject target=release;downloading=true;display();
        new Thread(()->{
            try{
                byte[] bytes=read("MENUX-Print-Android-beta.apk?build="+target.getInt("code"),16000000);
                StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hash.append(String.format(Locale.ROOT,"%02x",b&255));
                if(!hash.toString().equals(target.getString("sha256")))throw new IOException();
                File f=new File(owner.getCacheDir(),"upgrade.apk");
                try(FileOutputStream out=new FileOutputStream(f)){out.write(bytes);}
                PackageManager pm=owner.getPackageManager();
                PackageInfo old=pm.getPackageInfo(owner.getPackageName(),PackageManager.GET_SIGNATURES);
                PackageInfo next=pm.getPackageArchiveInfo(f.getPath(),PackageManager.GET_SIGNATURES);
                if(next==null||!old.packageName.equals(next.packageName)||old.signatures==null||old.signatures.length==0||
                    !Arrays.equals(old.signatures,next.signatures)||next.versionCode<=old.versionCode||next.versionCode!=target.getInt("code"))throw new IOException();
                owner.runOnUiThread(()->{
                    downloading=false;display();
                    if(owner.isDestroyed()||owner.isFinishing()||!ready())return;
                    try{
                        Uri uri=Uri.parse("content://"+PdfShare.AUTH+"/upgrade.apk");
                        owner.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                    }catch(Exception e){info("Abra a aba Impressão no painel para baixar a atualização.");}
                });
            }catch(Exception e){owner.runOnUiThread(()->{
                downloading=false;display();info("Não foi possível validar a atualização. Tente novamente mais tarde.");
            });}
        }).start();
    }
}
