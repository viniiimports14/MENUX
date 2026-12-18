package br.com.menuxdelivery.printbeta;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class Main extends Activity {
    final Updates updates=new Updates(this);
    LinearLayout form;
    TextView message;
    Button print,start,logout,scan,pair;
    Spinner devices,stores,width;
    Handler ui=new Handler(Looper.getMainLooper());
    List<String> addresses=new ArrayList<>(),ids=new ArrayList<>();
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    <T extends View>T add(T v){
        LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.topMargin=dp(10);
        form.addView(v,l);return v;
    }
    TextView text(String s,int size,int color){
        TextView t=add(new TextView(this));t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(3),1);return t;
    }
    final int gold=0xffefc36f,white=0xfffaf7ee,muted=0xffccc5b9;
    Button button(String s,boolean primary,View.OnClickListener listener){
        Button b=add(new Button(this));b.setAllCaps(false);b.setText(s);b.setTextSize(16);b.setTextColor(primary?0xff241a09:white);
        GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(12));bg.setColor(primary?gold:0xff282622);
        bg.setStroke(dp(1),primary?gold:0xff534631);b.setBackground(bg);b.setMinHeight(dp(52));b.setOnClickListener(listener);return b;
    }
    Spinner list(String label,List<String> options,int index){
        text(label,14,gold);Spinner s=add(new Spinner(this));s.setMinimumHeight(dp(48));
        s.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,options));
        if(index>=0)s.setSelection(index);return s;
    }
    void support(){
        updates.footer();
        Button help=button("Falar pelo WhatsApp",false,v->{
            android.net.Uri chat=android.net.Uri.parse("https://wa.me/5522996228992")
                .buildUpon().appendQueryParameter("text","Olá! Tenho uma dúvida sobre o MENUX Print para Android.").build();
            try{
                startActivity(new Intent(Intent.ACTION_VIEW,chat));
            }catch(ActivityNotFoundException | SecurityException unavailable){
                new AlertDialog.Builder(this).setTitle("Suporte MENUX Print")
                    .setMessage("Abra o WhatsApp e fale com a MENUX pelo número (22) 99622-8992.")
                    .setPositiveButton("Fechar",null).show();
            }
        });
        help.setTextColor(0xff89e9b4);
        help.setContentDescription("Falar com o suporte do MENUX Print pelo WhatsApp");
    }
    void header(){
        form.removeAllViews();text("M E N U X    /    B E T A",14,gold).setTypeface(Typeface.DEFAULT_BOLD);
        text("MENUX Print",26,white).setTypeface(Typeface.DEFAULT_BOLD);
        updates.header();
    }
    public void onCreate(Bundle state){
        super.onCreate(state);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff101010);
        scroll.setOnApplyWindowInsetsListener((v,in)->{v.setPadding(0,in.getSystemWindowInsetTop(),0,in.getSystemWindowInsetBottom());return in;});
        form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(22),dp(20),dp(22),dp(36));
        scroll.addView(form);setContentView(scroll);
        if(Worker.api==null)login();else panel();
    }
    void login(){
        header();text("Use a conta de lojista da MENUX. A sessão fica na memória enquanto o aplicativo estiver aberto.",16,muted);
        EditText email=add(new EditText(this)),pass=add(new EditText(this));
        email.setHint("E-mail da loja");email.setInputType(33);pass.setHint("Senha");pass.setInputType(129);pass.setSaveEnabled(false);
        button("Entrar",true,v->{
            String name=email.getText().toString().trim(),secret=pass.getText().toString();
            if(name.isEmpty()||secret.isEmpty()){message.setText("Preencha e-mail e senha.");return;}
            v.setEnabled(false);message.setText("Consultando lojas…");pass.setText("");
            new Thread(()->{
                Api a=new Api();
                try{
                    a.login(name,secret);
                    runOnUiThread(()->{
                        if(isDestroyed())return;
                        v.setEnabled(true);
                        if(a.stores.isEmpty()){message.setText("Nenhuma loja disponível para esta conta.");return;}
                        Worker.api=a;panel();
                    });
                }catch(Exception e){runOnUiThread(()->{v.setEnabled(true);message.setText(e instanceof Api.LoginError?"Confira seu e-mail e senha.":"Não foi possível entrar. Confira a internet.");});}
            }).start();
        });
        message=text("",15,gold);
        support();
    }
    boolean permitted(){return Build.VERSION.SDK_INT<31||checkSelfPermission("android.permission.BLUETOOTH_CONNECT")==0;}
    A4 a4;
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==42&&result==RESULT_OK&&data!=null&&data.getData()!=null&&a4!=null)a4.save(data.getData());
    }
    void panel(){
        header();
        ids=new ArrayList<>(Worker.api.stores.keySet());
        stores=list("Loja",new ArrayList<>(Worker.api.stores.values()),ids.indexOf(Worker.store));
        text("A4 • Wi-Fi e PDF",18,white).setTypeface(Typeface.DEFAULT_BOLD);
        button("Imprimir A4 ou gerar PDF",true,v->{
            a4=new A4(this,ids.get(stores.getSelectedItemPosition()));a4.open();
        });
        text("Confirmação manual pelo Android ou pelo aplicativo da impressora. Não precisa de Bluetooth.",14,muted);
        text("Térmica • Bluetooth",18,white).setTypeface(Typeface.DEFAULT_BOLD);
        text("Pareie a térmica nas configurações do Android. Use Bluetooth clássico e confira se a impressora está livre.",14,muted);
        pair=button("Abrir Bluetooth",false,v->startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)));
        scan=button("Carregar impressoras pareadas",false,v->{
            ArrayList<String> p=new ArrayList<>();
            if(!permitted())p.add("android.permission.BLUETOOTH_CONNECT");
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)p.add("android.permission.POST_NOTIFICATIONS");
            if(p.isEmpty())panel();else requestPermissions(p.toArray(new String[0]),8);
        });
        addresses.clear();List<String> names=new ArrayList<>();
        try{
            BluetoothAdapter a=Worker.adapter(this);
            if(permitted()&&a!=null&&a.isEnabled())for(BluetoothDevice d:a.getBondedDevices()){
                if(d.getType()==BluetoothDevice.DEVICE_TYPE_LE)continue;
                addresses.add(d.getAddress());names.add(d.getName()+" • "+d.getAddress());
            }
        }catch(Exception ignored){}
        if(names.isEmpty())names.add("Nenhum dispositivo clássico disponível");
        devices=list("Impressora",names,addresses.indexOf(Worker.address));
        width=list("Papel",Arrays.asList("58 mm • TOMATE MTI-773","80 mm • ESC/POS"),Worker.width==32?0:1);
        print=button("Imprimir teste",false,v->{
            if(!select())return;Worker.test(getApplicationContext());update();
        });
        message=text("",16,gold);
        start=button("Ativar impressão automática",true,v->{
            if(Worker.running){stopService(new Intent(this,Worker.class));return;}
            if(!select())return;
            if(!Worker.tested.equals(Worker.selection())){Worker.status="Imprima o teste primeiro.";update();return;}
            new AlertDialog.Builder(this).setTitle("O teste saiu corretamente?")
                .setMessage("Desative a impressão automática no Windows e nos demais aparelhos desta loja para evitar duplicatas. Apenas pedidos novos serão enviados.")
                .setNegativeButton("Voltar",null).setPositiveButton("Sim, ativar",(d,w)->{
                    try{Worker.starting=true;startForegroundService(new Intent(this,Worker.class));}
                    catch(Exception ex){Worker.starting=false;Worker.status="Não foi possível iniciar o serviço.";}
                    update();
                }).show();
        });
        text("Consulta a cada 15 segundos. Se o Android interromper o serviço ou faltar conexão, confira os pedidos no painel antes de reimprimir. O envio não confirma a saída do papel.",14,muted);
        support();
        logout=button("Sair da conta",false,v->{Worker.api=null;Worker.tested="";Worker.address="";Worker.store="";Worker.status="Escolha a impressora.";login();});
        update();
    }
    boolean select(){
        if(addresses.isEmpty()||!permitted()){Worker.status="Pareie a impressora e toque em Carregar impressoras pareadas.";update();return false;}
        Worker.address=addresses.get(devices.getSelectedItemPosition());Worker.store=ids.get(stores.getSelectedItemPosition());Worker.width=width.getSelectedItemPosition()==0?32:48;return true;
    }
    void update(){
        if(Worker.api==null)return;
        boolean idle=!Worker.running&&!Worker.starting&&!Worker.testing;
        for(View v:new View[]{print,scan,pair,logout,stores,devices,width}){v.setEnabled(idle);v.setAlpha(idle?1f:0.55f);}
        start.setEnabled(!Worker.testing&&!Worker.starting);
        start.setText(Worker.running?"Parar impressão automática":"Ativar impressão automática");
        message.setText(Worker.status);
    }
    public void onRequestPermissionsResult(int n,String[] p,int[] r){super.onRequestPermissionsResult(n,p,r);if(Worker.api!=null)panel();}
    final Runnable timer=new Runnable(){public void run(){update();ui.postDelayed(this,750);}};
    protected void onResume(){super.onResume();ui.post(timer);updates.resume();}
    protected void onPause(){ui.removeCallbacks(timer);super.onPause();}
}
