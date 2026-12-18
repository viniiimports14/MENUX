package br.com.menuxdelivery.printbeta;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.*;

public final class PdfShare extends ContentProvider {
    static final String AUTH="br.com.menuxdelivery.printbeta.pdf";
    static File create(Context context)throws IOException{
        File dir=new File(context.getCacheDir(),"receipts");
        if(!dir.exists()&&!dir.mkdirs())throw new IOException();
        File[] old=dir.listFiles();
        if(old!=null)for(File f:old)if(System.currentTimeMillis()-f.lastModified()>3600000L)f.delete();
        return new File(dir,UUID.randomUUID()+".pdf");
    }
    public boolean onCreate(){return true;}
    private File file(Uri u){
        String s=u.getLastPathSegment();
        if(AUTH.equals(u.getAuthority())&&"/upgrade.apk".equals(u.getPath()))return new File(getContext().getCacheDir(),"upgrade.apk");
        if(!AUTH.equals(u.getAuthority())||s==null||!s.matches("[0-9a-f-]{36}[.]pdf"))throw new SecurityException();
        return new File(new File(getContext().getCacheDir(),"receipts"),s);
    }
    public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
        File f=file(u);
        if(!"r".equals(mode)||System.currentTimeMillis()-f.lastModified()>3600000L)throw new FileNotFoundException();
        return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri u,String[] cols,String a,String[] b,String c){
        File f=file(u);
        if(cols==null)cols=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor cur=new MatrixCursor(cols);
        MatrixCursor.RowBuilder row=cur.newRow();
        for(String col:cols){
            if(OpenableColumns.DISPLAY_NAME.equals(col))row.add(f.getName().equals("upgrade.apk")?"MENUX-Print.apk":"Comanda-MENUX.pdf");
            else if(OpenableColumns.SIZE.equals(col))row.add(f.length());
            else row.add(null);
        }
        return cur;
    }
    public String getType(Uri u){return file(u).getName().equals("upgrade.apk")?"application/vnd.android.package-archive":"application/pdf";}
    public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    public int delete(Uri u,String a,String[] b){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues v,String a,String[] b){throw new UnsupportedOperationException();}
}
