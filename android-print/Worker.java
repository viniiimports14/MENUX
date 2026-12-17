package br.com.menuxdelivery.printbeta;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.io.*;
import org.json.*;

public final class Worker extends Service {
    static volatile Api api;
    static volatile String address="",store="",tested="",status="Escolha uma impressora já pareada no Android.";
    static volatile boolean running,starting,testing;
    static volatile int width=32;
    static final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
    static final UUID SPP=UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    static volatile BluetoothSocket socket;
    static String selection(){return address+"/"+width;}
    static BluetoothAdapter adapter(Context c){return c.getSystemService(BluetoothManager.class).getAdapter();}
    static void disconnect(){close(socket);}
    static void close(BluetoothSocket s){if(s!=null)try{s.close();}catch(IOException ignored){}}
    static synchronized void send(Context c,byte[] data,Runnable reserve)throws Exception{
        BluetoothDevice device=adapter(c).getRemoteDevice(address);
        BluetoothSocket link=device.createRfcommSocketToServiceRecord(SPP);
        socket=link;
        ScheduledFuture<?> timeout=timer.schedule(()->close(link),45,TimeUnit.SECONDS);
        try{
            link.connect();
            OutputStream out=link.getOutputStream();
            reserve.run();
            for(int pos=0;pos<data.length;pos+=512){
                out.write(data,pos,Math.min(512,data.length-pos));
                Thread.sleep(13);
            }
            out.flush();Thread.sleep(850);
        }finally{timeout.cancel(false);close(link);socket=null;}
    }
    static void test(Context c){
        testing=true;tested="";status="Enviando teste…";
        new Thread(()->{
            try(InputStream in=c.getAssets().open("test.json")){
                ByteArrayOutputStream buffer=new ByteArrayOutputStream();
                byte[] bytes=new byte[1024];int n;while((n=in.read(bytes))!=-1)buffer.write(bytes,0,n);
                JSONObject row=new JSONObject(buffer.toString("UTF-8"));
                row.getJSONObject("order").put("created_at",OffsetDateTime.now().toString());
                Ticket t=new Ticket();t.order(row.getJSONObject("order").getString("store_name"),row,"");
                send(c,new Raster(c,width).encode(t),()->{});tested=selection();status="Teste enviado. Confira os acentos e as margens no papel.";}
            catch(Exception e){status="Falha no teste. Confira o pareamento Bluetooth, o papel e se outro aparelho está conectado.";}
            finally{testing=false;}
        }).start();
    }
    private volatile boolean active;
    private Thread thread;
    private final Map<String,JSONObject> cache=new LinkedHashMap<>();
    private String day="",key,storeName,last="",warning="";
    private Api client;
    private long since;
    private SharedPreferences journal;
    private Notification note(String msg){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Worker.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"print").setContentTitle("MENUX Print • "+storeName)
            .setContentText(msg).setSmallIcon(android.R.drawable.ic_menu_send)
            .setStyle(new Notification.BigTextStyle().bigText(msg)).setContentIntent(open)
            .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"Parar",stop).build())
            .setOngoing(true).build();
    }
    private void report(String msg){
        if(!active)return;
        status=warning+msg;
        getSystemService(NotificationManager.class).notify(7,note(status));
    }
    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent intent,int flags,int id){
        starting=false;
        if(intent==null||"stop".equals(intent.getAction())||api==null){stopSelf();return START_NOT_STICKY;}
        if(active)return START_NOT_STICKY;
        client=api;key=store;storeName=client.stores.get(key);
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("print","Impressão automática",NotificationManager.IMPORTANCE_LOW));
        status="Conectando à loja…";
        startForeground(7,note(status));
        since=System.currentTimeMillis();
        journal=getSharedPreferences("jobs",MODE_PRIVATE);
        for(Map.Entry<String,?> e:journal.getAll().entrySet()){
            if(e.getValue() instanceof Long && since-(Long)e.getValue()>604800000L)journal.edit().remove(e.getKey()).apply();
        }
        active=running=true;
        thread=new Thread(this::loop);thread.start();return START_NOT_STICKY;
    }
    private void loop(){
        while(active){
            try{poll();}
            catch(Api.LoginError ex){warning="Sessão expirada. Entre novamente. ";stopSelf();return;}
            catch(Exception ex){report("Sem atualização. Confira internet e Bluetooth. Nova tentativa em 15 s.");}
            try{Thread.sleep(15000);}catch(InterruptedException e){return;}
        }
    }
    private void poll()throws Exception{
        if(!active)return;
        String today=LocalDate.now(Ticket.ZONE).toString();
        if(!today.equals(day)){cache.clear();day=today;}
        JSONObject known=new JSONObject();
        for(Map.Entry<String,JSONObject> e:cache.entrySet())known.put(e.getKey(),e.getValue().getString("version"));
        JSONObject delta=client.delta(key,day,known);
        JSONArray removed=delta.getJSONArray("removed"),changed=delta.getJSONArray("changed");
        for(int i=0;i<removed.length();i++)cache.remove(removed.getString(i));
        for(int i=changed.length()-1;i>=0;i--){
            JSONObject row=changed.getJSONObject(i),o=row.getJSONObject("order");
            if(key.equals(o.getString("restaurant_id")))cache.put(o.getString("id"),row);
        }
        for(JSONObject row:cache.values()){
            if(!active)return;
            JSONObject o=row.getJSONObject("order");String id=o.getString("id");
            if(!Jobs.shouldPrint(row,since,journal.contains(id)))continue;
            String label="#"+o.get("daily_number");
            Ticket t=new Ticket();t.order(storeName,row,ZonedDateTime.now(Ticket.ZONE).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy, HH:mm")));
            byte[] ticket=new Raster(this,width).encode(t);
            try{
                send(this,ticket,()->{
                    if(!active||!journal.edit().putLong(id,System.currentTimeMillis()).commit())throw new IllegalStateException();
                });
                last=" • Enviado "+label;
            }catch(Exception e){
                if(journal.contains(id))warning="Confira "+label+" no papel antes de reimprimir. ";
                report("Impressora indisponível. Confira o Bluetooth e o painel.");return;
            }
        }
        report("Ativo • Consulta "+Ticket.now()+last);
    }
    public void onDestroy(){
        active=false;
        if(thread!=null)thread.interrupt();
        disconnect();running=false;starting=false;status=warning+"Impressão parada. Confira pedidos pendentes no painel.";
        super.onDestroy();
    }
}
