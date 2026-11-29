package com.hunter.mapmobile;
import java.util.*;
/** 4-connected A*, blocked cells are never traversed. Coordinates are grid cells, not screen pixels. */
public final class Grid {
 public record Cell(int x,int y) {}
 private final boolean[][] blocked; public final int w,h;
 public Grid(boolean[][] input){h=input.length;if(h==0)throw new IllegalArgumentException();w=input[0].length;if(w==0)throw new IllegalArgumentException();blocked=new boolean[h][w];for(int y=0;y<h;y++){if(input[y].length!=w)throw new IllegalArgumentException();blocked[y]=input[y].clone();}}
 public boolean open(Cell c){return c.x>=0&&c.y>=0&&c.x<w&&c.y<h&&!blocked[c.y][c.x];}
 public void block(Cell c){if(open(c))blocked[c.y][c.x]=true;}
 private int heuristic(Cell a,Cell b){return Math.abs(a.x-b.x)+Math.abs(a.y-b.y);}
 private record Node(Cell c,int g,int f){}
 public List<Cell> path(Cell start,Cell goal){
  if(!open(start)||!open(goal))return List.of();
  PriorityQueue<Node> q=new PriorityQueue<>(Comparator.comparingInt(Node::f));Map<Cell,Integer> cost=new HashMap<>();Map<Cell,Cell> prev=new HashMap<>();q.add(new Node(start,0,heuristic(start,goal)));cost.put(start,0);
  int[][] d={{1,0},{0,1},{-1,0},{0,-1}};
  while(!q.isEmpty()){Node n=q.poll();if(n.g!=cost.get(n.c))continue;if(n.c.equals(goal)){LinkedList<Cell> r=new LinkedList<>();for(Cell p=goal;p!=null;p=prev.get(p))r.addFirst(p);return r;}
   for(int[] v:d){Cell c=new Cell(n.c.x+v[0],n.c.y+v[1]);int g=n.g+1;if(open(c)&&g<cost.getOrDefault(c,Integer.MAX_VALUE)){cost.put(c,g);prev.put(c,n.c);q.add(new Node(c,g,g+heuristic(c,goal)));}}
  }return List.of();
 }
}
