package br.com.menuxdelivery.printbeta;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

final class Api {
    static final String ROOT="https://ttxousdckocxqniyndmn.supabase.co";
    static final String KEY="sb_publishable_gYrA4mpC5qX-dQOIWsoGDQ_clusnJhf";
    private String token="",refresh="";
    private long expires;
    final LinkedHashMap<String,String> stores=new LinkedHashMap<>();
    static class LoginError extends IOException {}
    private String call(String path,JSONObject body) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(ROOT+path).openConnection();
        try {
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(8000); c.setReadTimeout(12000);
            c.setRequestProperty("apikey",KEY);
            if(!token.isEmpty()&&!path.startsWith("/auth"))c.setRequestProperty("Authorization","Bearer "+token);
            if(body!=null){
                c.setDoOutput(true); c.setRequestMethod("POST");
                c.setRequestProperty("Content-Type","application/json");
                try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
            }
            int code=c.getResponseCode();
            if(code==401||code==403||(code==400&&path.startsWith("/auth")))throw new LoginError();
            if(code/100!=2)throw new IOException("HTTP "+code);
            StringBuilder result=new StringBuilder();
            try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){
                String line;while((line=in.readLine())!=null)result.append(line);
            }
            return result.toString();
        }finally{c.disconnect();}
    }
    private String auth(String type,JSONObject body)throws Exception{
        JSONObject r=new JSONObject(call("/auth/v1/token?grant_type="+type,body));
        token=r.getString("access_token");refresh=r.getString("refresh_token");
        expires=System.currentTimeMillis()+1000L*(r.getInt("expires_in")-90);
        return r.getJSONObject("user").getString("id");
    }
    void login(String email,String password)throws Exception{
        String uid=auth("password",new JSONObject().put("email",email).put("password",password));
        JSONArray links=new JSONArray(call("/rest/v1/restaurant_members?select=restaurant_id&user_id=eq."+uid,null));
        for(int i=0;i<links.length();i++){
            String id=links.getJSONObject(i).getString("restaurant_id");
            JSONArray rows=new JSONArray(call("/rest/v1/restaurants?select=name&id=eq."+id,null));
            if(rows.length()>0)stores.put(id,rows.getJSONObject(0).getString("name"));
        }
    }
    synchronized JSONObject delta(String store,String day,JSONObject known)throws Exception{
        if(System.currentTimeMillis()>=expires)auth("refresh_token",new JSONObject().put("refresh_token",refresh));
        return new JSONObject(call("/rest/v1/rpc/menux_order_delta",new JSONObject()
            .put("p_store",store).put("p_day",day).put("p_known",known)));
    }
}
