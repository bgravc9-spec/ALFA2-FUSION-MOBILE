package com.hunter.mapmobile;
/** No Android dependencies: color distance, mini-map texture motion, nearest-target ranking. */
public final class VisionMath {
 private static int r(int c){return (c>>16)&255;} private static int g(int c){return (c>>8)&255;} private static int b(int c){return c&255;}
 public static double color(int a,int b){return (Math.abs(r(a)-r(b))+Math.abs(g(a)-g(b))+Math.abs(b(a)-b(b)))/765.;}
 public static double mean(int[] a,int[] b){if(a.length!=b.length||a.length==0)return 1;double d=0;for(int i=0;i<a.length;i++)d+=color(a[i],b[i]);return d/a.length;}
 // Compare background texture in central crop while ignoring center marker. Reject ambiguous or globally changing frames.
 public record Motion(int dx,int dy,double error,boolean reliable){}
 public static Motion shift(int[] a,int[] b,int n){if(a==null||b==null||a.length!=n*n||b.length!=n*n||n<12)return new Motion(0,0,1,false);double best=9,second=9,zero=9;int bx=0,by=0;
  for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=3;dx++){double sum=0;int count=0;for(int y=4;y<n-4;y++)for(int x=4;x<n-4;x++){if(Math.abs(x-n/2)<3&&Math.abs(y-n/2)<3)continue;sum+=color(a[y*n+x],b[(y+dy)*n+x+dx]);count++;}double err=count==0?1:sum/count;if(dx==0&&dy==0)zero=err;if(err<best){second=best;best=err;bx=dx;by=dy;}else if(err<second)second=err;}
  boolean ok=best<.15&&second-best>.008&&(bx==0&&by==0||zero-best>.012);return new Motion(bx,by,best,ok);
 }
 public static double rank(int x,int y,int cx,int cy,int w,int h,double error){return Math.hypot((x-cx)/(double)w,(y-cy)/(double)h)+error*.65;}
}
