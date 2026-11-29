package com.hunter.mapmobile;
import org.json.*;
public final class MapData {
 public static Grid parse(String json)throws JSONException{JSONObject j=new JSONObject(json);JSONArray rows=j.getJSONArray("rows");if(rows.length()<1||rows.length()>512)throw new JSONException("height");int w=rows.getString(0).length();if(w<1||w>512)throw new JSONException("width");boolean[][] b=new boolean[rows.length()][w];for(int y=0;y<b.length;y++){String r=rows.getString(y);if(r.length()!=w)throw new JSONException("row width");for(int x=0;x<w;x++){char c=r.charAt(x);if(c!='#'&&c!='.')throw new JSONException("cell");b[y][x]=c=='#';}}return new Grid(b);}
}
