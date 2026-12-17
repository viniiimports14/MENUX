package br.com.menuxdelivery.printbeta;
import android.content.Context;
import android.graphics.*;
import org.json.*;
import java.io.*;
import java.util.*;

// 203 dpi. Coordinates in hundredths of an inch, as in MENUX Print 2.6.
final class Raster {
    private final float unit=2.03f,left=2*unit,right,w;
    private final int dots;
    private final Paint normal,bold;
    private final Bitmap image;
    private final Canvas canvas;
    private final ByteArrayOutputStream out=new ByteArrayOutputStream();
    private final int[] pixels;
    Raster(Context c,int width){
        dots=width==32?384:576;
        right=dots-34*unit;w=right-left-3*unit;
        image=Bitmap.createBitmap(dots,128,Bitmap.Config.ARGB_8888);
        pixels=new int[dots*128];canvas=new Canvas(image);
        normal=font(c,"Regular");bold=font(c,"Bold");
    }
    private Paint font(Context c,String type){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(Typeface.createFromAsset(c.getAssets(),type+".ttf"));p.setColor(Color.BLACK);return p;
    }
    private void flush(int height)throws IOException{
        if(height<1||height>128||out.size()>4000000)throw new IOException("Tamanho inválido");
        image.getPixels(pixels,0,dots,0,0,dots,height);
        for(int start=0;start<height;start+=24){
            int h=Math.min(24,height-start);
            out.write(new byte[]{29,118,48,0,(byte)(dots/8),0,(byte)h,0});
            for(int i=start*dots;i<(start+h)*dots;i+=8){
                int value=0;
                for(int j=0;j<8;j++)if((pixels[i+j]&255)<160)value|=128>>j;
                out.write(value);
            }
        }
        image.eraseColor(Color.WHITE);
    }
    private String fit(String str,Paint p,float size)throws IOException{
        if(p.measureText(str)<=size)return str;
        int n=p.breakText(str,true,size,null);
        if(n<=0)throw new IOException("Fora da margem");
        int cut=str.lastIndexOf(' ',n-1);
        return str.substring(0,cut>0?cut:n).trim();
    }
    private void draw(String s,Paint p,float x){
        float y=-p.ascent();
        canvas.drawText(s,x,y,p);if(p==bold)canvas.drawText(s,x+0.35f*unit,y,p);
    }
    private void render(JSONObject b)throws Exception{
        String style=b.getString("style"),s=b.getString("text").trim();
        if(style.equals("rule")||style.equals("dotted")){
            float dash=style.equals("rule")?2.4f*unit:0.8f*unit;
            for(float x=left;x<right;x+=dash+1.6f*unit)canvas.drawRect(x,4.6f*unit,Math.min(x+dash,right),5.4f*unit,normal);
            flush(Math.round(10*unit));return;
        }
        float pt=style.equals("heading")?12.75f:style.equals("order")?17.25f:style.equals("product")?11.25f:style.equals("total")?12f:9f;
        bold.setTextSize(pt*203/72);normal.setTextSize(bold.getTextSize());
        boolean heavy=Arrays.asList("heading","order","label","product","price","total","field_label").contains(style);
        Paint p=heavy?bold:normal;
        boolean pair=b.has("right");
        int step=Math.round(p.getFontSpacing()+(pair?4f:2.5f)*unit+((style.equals("order")||style.equals("label"))?5*unit:0));
        float inset=style.equals("option")?8*unit:0;
        if(pair){
            String amount=b.getString("right");float size=bold.measureText(amount);
            if(size>w)throw new IOException("Valor fora da margem");
            if(p.measureText(s)+size+5*unit<=w)draw(s,p,left);
            else while(!s.isEmpty()){String row=fit(s,p,w);draw(row,p,left);flush(step);s=s.substring(row.length()).trim();}
            draw(amount,bold,left+w-size);flush(step);return;
        }
        if(style.equals("field")){
            String k=b.getString("label")+" ";float offset=bold.measureText(k);
            String row=w-offset>12*unit?fit(s,p,w-offset-2*unit):"";
            draw(k,bold,left);draw(row,p,left+offset);flush(step);
            s=s.substring(row.length()).trim();if(s.isEmpty())return;
        }
        do{
            String row=fit(s,p,w-inset);float x=left+inset;
            if(Arrays.asList("heading","order","label","center").contains(style))x=left+(w-p.measureText(row))/2;
            if(style.equals("price"))x=left+w-p.measureText(row);
            draw(row,p,x);flush(step);s=s.substring(row.length()).trim();
        }while(!s.isEmpty());
    }
    byte[] encode(Ticket t)throws Exception{
        out.write(27);out.write(64);image.eraseColor(Color.WHITE);flush(22);
        for(int i=0;i<t.blocks.length();i++)render(t.blocks.getJSONObject(i));
        out.write(new byte[]{10,10,10});image.recycle();return out.toByteArray();
    }
}
