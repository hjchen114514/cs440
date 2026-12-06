package src.pas.npuzzle.planners;


// SYSTEM IMPORTS
import edu.bu.pas.npuzzle.graph.Edge;
import edu.bu.pas.npuzzle.graph.Path;
import edu.bu.pas.npuzzle.graph.Vertex;
import edu.bu.pas.npuzzle.planners.Heuristic;
import edu.bu.pas.npuzzle.planners.Planner;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;


// JAVA PROJECT IMPORTS


public class AStarPlanner implements Planner {

    // object that represents the heuristic function used by this AStarPlanner
    private final Heuristic heuristic;

    public AStarPlanner(final Heuristic heuristic) {
        this.heuristic = heuristic;
    }

    public Heuristic getHeuristic() { return this.heuristic; }

    public Path<Vertex> plan(final Vertex src, final Collection<Vertex> dsts) {
        // TODO: use the A* algorithm to find the shortest path from 'src' to the closest vertex in 'dsts'.
        //       Specifically (see the documentation for Planner::plan for more details), if there are n vertices
        //       in 'dsts' then the path your return from this method should be the smallest of the n shortest paths
        //       (one shortest path from 'src' per vertex in 'dsts').

        /*

        Intuition:
        Based on the Dijkstra set up, add the heurstic estimation while pushing paths with true cost(t_cost) + heuristic cost (h_cost) into a minheap
        
        1. Initiate
        - pi = {} ; store the current best estimate of dist(cost, vertice) -> initiate with pi[src]=0
        - d= {} ; store the actual best estimate of dist(cost, vertice)
        - Q= minheap on storing cost: pi[vertice] + heuristic[vertice] -> (cost, vertex); initiated with src node with 0, src 
        - parents={child vertex: parent vertex}; initiate with src:null
        - pending=set(dst)
        
        if dsts is empty: return null

        initiate pi, d, Q, parents, pending
        Path <Vertex> p; initiate it first
        Vertex p_node;

        while Q not empty:
            dist, v= Q.extract_min(); extract/pop the vertex with minimum dist from minheap
            if v in d: continue; if we met a vertice that is alreayd been finalized, continue, due to cannot remove the longer paths in the minheap for a vertice.
            d[v]= pi[v]; update d for final shortest dist to v

            if pending.contains(v):
                p = new Path<>(new Vertex(v)); start from the dst
                p_node= v
                break

            Collection <Vertex> neighbors= v.getOutgoingNeighbors(); get the neighbors in collection <Vertex> data type
            for (Vertex neighbor : neighbors):; iterate them neighbors
                if neighbor in d:continue
                new_dist = d[v] + v.getEdgeTo(neighbor).getWeight(); 
                if pi.getorDefault(neighbor,infinity) > new_dist: / if pi's dist value high than v's dist + edge cost, then update the heap
                    double h= min(getValue(neighbor, dst)) for all dst in dsts; this will get the shortest heuristic path out of all dsts; 1method from the Heuristic interface to get the heuristic cost
                    Q.add(new_dist+ h, neighbor); add the shorter path into Q
                    pi[neighbor]= new_dist; update pi as well
                    parents[neighbor]=v; update the parents table, for the new shortest path to this vertex 
        
        if p==null: return null; if did not reach the dst
    
        vertex trav=p_node; start from dst to src

        while parents[trav]!=null:; when this==null, means we are at the src node
            new vertex next=parents[trav];
            p=new Path<>(new vertex(next), trav.getEdgeTo(next), p); param: next dst vertex, path cost, reference/parent vertex, build the path with this reverse linked list
            trav=parents[trav]; trav to next!
        
        return p
                  
        */
        
        if (dsts == null || dsts.isEmpty()) { return null; }

        // initiate pi, d, Q, parents, pending
        Map<Vertex, Double> pi = new HashMap<>();
        Map<Vertex, Double> d = new HashMap<>();
        PriorityQueue<Map.Entry<Double, Vertex>> Q = new PriorityQueue<>(Map.Entry.<Double, Vertex>comparingByKey());
        Map<Vertex, Vertex> parents = new HashMap<>();
        Set<Vertex> pending = new HashSet<>(dsts);

        pi.put(src, 0.0); //initiate the pi
        Q.add(Map.entry(0.0, src)); // initiate the heap
        parents.put(src, null); // initiate the parents

        Path<Vertex> p = null; // this is the path head first initiated
        Vertex p_node = null;

        while (!Q.isEmpty()) {
            Vertex v = Q.poll().getValue(); //extract_min
            if (d.containsKey(v)) { continue; }// already finalized, skip stale entry
            d.put(v, pi.get(v));//finalized in d

            if (pending.contains(v)) {//if found the shortest of all shortest path
                p = new Path<>(v);// start from the dst
                p_node = v;
                break;
            }

            Collection<Vertex> neighbors = v.getOutgoingNeighbors();//get all neighbors
            for (Vertex neighbor : neighbors) {
                if (d.containsKey(neighbor)) { continue; }// if neighbor alreayd been finalized, skip
                double new_dist = d.get(v) + v.getEdgeTo(neighbor).getWeight();
                if (pi.getOrDefault(neighbor, Double.POSITIVE_INFINITY) > new_dist) {//if neigbor not in pi yet, create it and set it to infinity
                    double h = Double.POSITIVE_INFINITY;
                    for (Vertex dst : pending) { // for all dst in dsts, find the shortets heuristic value for each neighbor, so the first dst in dsts we found will be the shortest of all shortest path 
                        h = Math.min(h, this.heuristic.getValue(neighbor, dst));
                    }
                    Q.add(Map.entry(new_dist + h*1.00001, neighbor));//add the neighbor's valeu into heap; 4 zeros for 50 max dist in a 25 times 25 board, so 50*25*25*1.00001 wont supass a dif of one, but enough to compare i think
                    pi.put(neighbor, new_dist);//UPDATE PI
                    parents.put(neighbor, v);//update parents
                }
            }
        }

        if (p == null) { return null; } // did not reach any dst

        LinkedList<Vertex> stack = new LinkedList<>();//go from dst to src with a stack
        Vertex trav = p_node;//set the trav!
        while (trav != null) { // src's parent is null
            stack.push(trav);// pushing in to a stack
            trav = parents.get(trav);
        }

        Vertex prev = stack.pop();//now src to dst
        p = new Path<>(prev);
        while (!stack.isEmpty()) {
            Vertex next = stack.pop();
            p = new Path<>(next, (float) prev.getEdgeTo(next).getWeight(), p);//turn double from getedgeto to float
            prev = next;
        }

        return p;
    }

    public Queue<Edge> toEdges(final Path<Vertex> path) {
        // TODO: convert the Path of vertices into an executable queue of actions.
        //       Specifically (see the documentation for Planner::toEdges and the Path datatype), the queue of actions
        //       you return should, if executed in the order defined by the queue (e.g. iterating over the queue)
        //       take one from the source of the path to the destination of that path.

        /*
        Intuition:
        1. start from the head of the path(src), then keep iterating its parentpath until parentpath is null-> reaches the dst
        2. use path's method ot get vertex, use vertex to get edge 
        3. push to queue
        
        Queue q=[]; initiate the queue
        Path<vertex> trav=path; get the trav to help us traverseeee
        while trav.getParentPath()!=null:; until we reach the dst
            Path<vertex> next_path= trav.getParentPath(); get the next path
            Vertex next_vertex= next_path.getDestination(); get the next vertex
            Vertex this_vertex= trav.getDestination(); get the current vertex
            Edge next_edge= next_vertex.getEdgeFrom(this_vertex); get the actual edge to go from trav to next_path
            q.push(next_edge); push that edge onto the queue as an action for the agent!
            
        return q
        */
        
        LinkedList<Edge> q = new LinkedList<>();//create the fico queue, but fill it in stack style.
        if (path == null) { return q; }//return if null

        Path<Vertex> trav = path;// head = src

        while (trav.getParentPath() != null) {// until we reach src from dst
            Path<Vertex> next_path = trav.getParentPath();
            Vertex next_vertex = next_path.getDestination();
            Vertex this_vertex = trav.getDestination();
            Edge next_edge = next_vertex.getEdgeTo(this_vertex); 
            q.addFirst(next_edge); //add to the front of the list
            trav = next_path;//keep traving
        }

        return q;

    
    }

}

