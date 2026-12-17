package br.com.menuxdelivery.printbeta;
import org.json.*;
import java.nio.file.*;
public class Check {
 public static void main(String[] args)throws Exception{
    JSONObject row=new JSONObject(new String(Files.readAllBytes(Paths.get("assets/test.json")),"UTF-8"));
    JSONObject o=row.getJSONObject("order");
    assert Jobs.shouldPrint(row,0,false);
    assert !Jobs.shouldPrint(row,0,true);
    assert !Jobs.shouldPrint(row,Long.MAX_VALUE,false);
    for(String state:new String[]{"cancelled","completed"}){o.put("status",state);assert !Jobs.shouldPrint(row,0,false);}
    o.put("status","accepted").put("source","manual");assert Jobs.shouldPrint(row,0,false);
    o.put("status","pending");
    for(String mode:new String[]{"delivery","pickup","table"}){
        o.put("fulfillment",mode);
        if(mode.equals("pickup")){
            o.put("payment_method","cash").put("change_for",50).put("discount_amount",2).put("total",13);
            row.getJSONArray("items").getJSONObject(0).put("item_notes","Sem açúcar");
        }
        if(mode.equals("table")){
            o.put("table_number","5").put("payment_method",JSONObject.NULL).put("change_for",JSONObject.NULL).put("discount_amount",0).put("total",15)
             .put("mx_bill",new JSONObject().put("total",79).put("paid",50).put("due",29));
        }
        Ticket t=new Ticket();t.order(o.getString("store_name"),row,"16/12/26, 21:35");
        System.out.println(new JSONObject().put("row",row).put("blocks",t.blocks));
    }
 }
}
