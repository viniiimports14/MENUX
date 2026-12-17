package br.com.menuxdelivery.printbeta;

import org.json.*;
import java.time.OffsetDateTime;
final class Jobs {
    static boolean shouldPrint(JSONObject row,long since,boolean reserved)throws Exception{
        if(reserved||row.getJSONArray("items").length()==0)return false;
        JSONObject order=row.getJSONObject("order");
        long created=OffsetDateTime.parse(order.getString("created_at")).toInstant().toEpochMilli();
        String state=order.getString("status");
        return created>=since&&!state.equals("cancelled")&&!state.equals("completed");
    }
}
