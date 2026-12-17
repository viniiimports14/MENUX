package br.com.menuxdelivery.printbeta;
import org.json.*;
import java.util.*;
import java.time.*;
import java.time.format.*;
import java.math.*;

final class Ticket {
    static final ZoneId ZONE=ZoneId.of("America/Sao_Paulo");
    final JSONArray blocks=new JSONArray();
    static String field(JSONObject o,String key){return o.isNull(key)?"":String.valueOf(o.opt(key));}
    static String money(Object n){return String.format(new Locale("pt","BR"),"R$ %,.2f",new BigDecimal(n.toString()));}
    static String now(){return ZonedDateTime.now(ZONE).format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));}
    static String clean(String s){return s.replaceAll("[\\x00-\\x1f\\x7f]"," ");}
    void add(String style,String value)throws Exception{blocks.put(new JSONObject().put("text",clean(value)).put("style",style));}
    void rule()throws Exception{add("rule","");}
    void label(String k,String v)throws Exception{blocks.put(new JSONObject().put("text",clean(v)).put("label",k).put("style","field"));}
    void pair(String k,String v)throws Exception{blocks.put(new JSONObject().put("text",k).put("right",v).put("style",k.equals("TOTAL")?"total":"pair"));}
    void order(String name,JSONObject row,String stamp)throws Exception{
        JSONObject o=row.getJSONObject("order");JSONArray items=row.getJSONArray("items");
        String mode=field(o,"fulfillment"),notes=field(o,"notes");
        boolean delivery=mode.equals("delivery");
        JSONObject b=o.optJSONObject("mx_bill");
        Object total=o.get("total");
        if(b!=null){
            notes=(notes.isEmpty()?"":notes+" | ")+"Este pedido: "+money(total)+" | Total da mesa: "+money(b.get("total"))+" | Já recebido: "+money(b.get("paid"))+" | SALDO A RECEBER: "+money(b.get("due"))+" em "+stamp+". Confira no painel antes de cobrar.";
            total=b.get("due");
        }else if(!o.isNull("table_tab_id"))throw new IllegalStateException("Saldo indisponível");
        add("heading",name);
        add("order","PEDIDO #"+(o.isNull("daily_number")?field(o,"id").substring(0,8).toUpperCase(Locale.ROOT):String.format(Locale.ROOT,"%03d",o.getInt("daily_number"))));
        add("center",delivery?"ENTREGA":mode.equals("table")?"MESA "+field(o,"table_number"):"RETIRADA");
        add("center",OffsetDateTime.parse(o.getString("created_at")).atZoneSameInstant(ZONE).format(DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm:ss")));rule();
        label("Cliente:",field(o,"customer_name"));
        label("Telefone:",field(o,"customer_phone").isEmpty()?"—":field(o,"customer_phone"));
        if(delivery){
            label("Região:",field(o,"delivery_area_name").isEmpty()?"—":field(o,"delivery_area_name"));
            label("Endereço:",field(o,"delivery_address").isEmpty()?"—":field(o,"delivery_address"));
        }
        rule();add("label","ITENS PARA PREPARAR");
        for(int i=0;i<items.length();i++){
            JSONObject item=items.getJSONObject(i);
            add("product",item.getInt("quantity")+"x "+field(item,"product_name"));
            JSONArray options=item.optJSONArray("options");
            for(int j=0;options!=null&&j<options.length();j++){
                JSONObject opt=options.optJSONObject(j);if(opt==null)continue;
                add("option","+ "+field(opt,"name")+(opt.optDouble("price",0)>0?" ("+money(opt.get("price"))+")":""));
            }
            if(!field(item,"item_notes").isEmpty())add("option","+ Obs.: "+field(item,"item_notes"));
            add("price",money(new BigDecimal(item.get("unit_price").toString()).multiply(BigDecimal.valueOf(item.getInt("quantity")))));
            add("dotted","");
        }
        rule();add("field_label","Observações:");add("normal",notes.isEmpty()?"Nenhuma":notes);rule();
        pair("Produtos:",money(o.get("subtotal")));
        if(delivery)pair("Entrega:",money(o.isNull("delivery_fee")?0:o.opt("delivery_fee")));
        if(o.optDouble("discount_amount",0)>0)pair("Desconto:","− "+money(o.get("discount_amount")));
        pair("TOTAL",money(total));
        String p=field(o,"payment_method");
        label("Pagamento:",p.equals("credit_card")?"Cartão de crédito":p.equals("debit_card")?"Cartão de débito":p.equals("cash")?"Dinheiro":p.equals("pix")?"PIX":"Não informado");
        if(!o.isNull("change_for"))label("Troco para:",money(o.get("change_for")));
        String state=field(o,"status");
        String[] keys={"pending","accepted","preparing","ready","out_for_delivery","completed","cancelled"};
        String[] names={"Recebido","Aceito","Preparando","Pronto","Saiu para entrega","Concluído","Cancelado"};
        int index=Arrays.asList(keys).indexOf(state);
        label("Status:",index<0?state:names[index]);rule();add("center","MENUX • COMANDA");
    }
}
