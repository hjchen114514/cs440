package src.labs.routing.agents;



// SYSTEM IMPORTS
import edu.bu.labs.routing.utils.Coordinate;
import edu.bu.labs.routing.enums.Direction;
import edu.bu.labs.routing.graph.Path;
import edu.bu.labs.routing.State.StateView;
import edu.bu.labs.routing.maze.Tile;
import edu.bu.labs.routing.agents.MazeAgent;
import edu.bu.labs.routing.maze.Maze;

// will need for bfs
// will need for bfs
// will need for bfs
import java.util.*;


// JAVA PROJECT IMPORTS


public class BFSMazeAgent extends MazeAgent {

    public BFSMazeAgent(final int agentId) {
        super(agentId);
    }

    @Override
    public void initializeFromState(final StateView stateView) {
        // find the FINISH tile
        Coordinate finishCoord = null;
        for(int rowIdx = 0; rowIdx < stateView.getNumRows(); ++rowIdx) {
            for(int colIdx = 0; colIdx < stateView.getNumCols(); ++colIdx) {
                if(stateView.getTileState(new Coordinate(rowIdx, colIdx)) == Tile.State.FINISH) {
                    finishCoord = new Coordinate(rowIdx, colIdx);
                }
            }
        }
        this.setFinishCoordinate(finishCoord);

        // make sure to call the super-class' version!
        super.initializeFromState(stateView);
    }

    @Override
    public boolean shouldReplacePlan(final StateView stateView) {
        return false;
    }

    @Override
    public Path<Coordinate> search(final Coordinate src, final Coordinate goal, final StateView stateView) {
        Set <Coordinate> visited = new HashSet<>();
        HashMap <Coordinate, Coordinate> parents= new HashMap<>();
        Queue <Coordinate> queue = new LinkedList<>();
        queue.offer(src);
        parents.put(src, null);

        while (!queue.isEmpty()) {
            Coordinate current = queue.poll();
            if (current.equals(goal)) {
                // Reconstruct the path backward from goal to src when reached goal
                Coordinate trav = current;
                List<Coordinate> list = new ArrayList<>();

                while (trav != null) {
                    list.add(0,trav);//add to the left of the list
                    trav = parents.get(trav);
                }
                
                Path<Coordinate> path = new Path<Coordinate>(src); // initiate the path with the goal

                for (Coordinate c : list.subList(1, list.size())) {
                    path= new Path<Coordinate>(path,c,1);
                }
                return path;
            }

            if (!visited.contains(current)) {
                visited.add(current);
                for (Direction direction : Direction.values()) { //for all eight directions
                    Coordinate neighbor = current.getNeighbor(direction); // get the neighbor coordinate in that direction
                    if (stateView.isInBounds(neighbor)&& stateView.getTileState(neighbor).canPassThrough() && !visited.contains(neighbor) && !parents.containsKey(neighbor)) { // see if the neighbor is in bound, not a wall and not in the set
                        queue.offer(neighbor);
                        if (!parents.containsKey(neighbor)) {
                            parents.put(neighbor, current);
                        }
                    }
                }
            }
        }
        
        return null;
    }

}
