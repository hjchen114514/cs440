package src.pas.npuzzle.agents;


// SYSTEM IMPORTS
import edu.bu.pas.npuzzle.Action;
import edu.bu.pas.npuzzle.Board;
import edu.bu.pas.npuzzle.BoardView;
import edu.bu.pas.npuzzle.Game;
import edu.bu.pas.npuzzle.GameView;
import edu.bu.pas.npuzzle.agents.Agent;
import edu.bu.pas.npuzzle.enums.Direction;
import edu.bu.pas.npuzzle.graph.Edge;
import edu.bu.pas.npuzzle.graph.Path;
import edu.bu.pas.npuzzle.graph.Vertex;
import edu.bu.pas.npuzzle.planners.Heuristic;
import edu.bu.pas.npuzzle.planners.Planner;
import edu.bu.pas.npuzzle.utils.Coordinate;

import java.util.Collection;
import java.util.HashSet;
import java.util.Queue;
import java.util.LinkedList;
import java.util.Random;
import java.util.Set;


// JAVA PROJECT IMPORTS
import src.pas.npuzzle.planners.AStarPlanner;  // responsible for solving the game


/**
 * Represents an {@link Agent} that solves the N-puzzle game via the A* algorithm.
 *
 * <p>This agent contains an instance of a {@link AStarPlanner} which is what actually calculates a shortest path
 * of vertices that take the original state of the game to one of the goal states (there may be more than one).
 * This agent is responsible for using the {@link AStarPlanner} to construct the plan, converting that path of vertices
 * into an actionable plan of {@link Action} objects and then executing that plan by returning the specific
 * {@link Action} per turn of the game.
 *
 * <p>The (really, ungodly) slow way for your agent to function would be to invoke the A* algorithm *every time* the
 * 'getAction' method is called. This way is so slow that you will time out any autograder I will make. The faster way
 * (which requires more logic) is for you to create the plan *once* and then cache it. Every time 'getAction' is called
 * by the game loop, you can do some sanity checking that your plan is still valid to follow, and then if it is, carve
 * off the next action from it and return it to the game.
 *
 * <p>I will (probably) call your 'makePlan' method myself in my infrastructure but do not rely on me doing so. When
 * your 'getAction' method is called by the game loop (which it will be), if you do *not* have a plan then make one
 * and cache it! If you already do, then do some sanity checking, chop off the next action to do from your plan,
 * and return it!
 *
 */
public class NPuzzleAgent implements Agent {

    /**
     * Represents a {@link Heuristic} function specifically tailored to the N-puzzle.
     */
    public static class NPuzzleHeuristic implements Heuristic {

        /**
         * Returns an admissible and consistent guess of the shortest path cost from v to dst.
         *
         * @param v     The {@link Vertex} to get the shortest path cost guess of
         * @param dst   The destination of the shortest path this {@link Heuristic} is guessing the cost of.
         * @return An admissible and consistent guess.
         */
        @Override
        public double getValue(final Vertex v, final Vertex dst) {
            // TODO: come up with a heuristic value! Right now this is just Dijkstra!
            /*
            Intuition:
            1. Admissble: d[parent]+edge_cost+h(current_node to dst)<=actual cost from src to dst
            2. Consistent: h(current_node to dst)+edge_cost to parent= h(parent_node to dst)
            Using the coordinate system to estimate the manhatten distances、

            get the coordinates of the dst and the agent, then estimate the heuristic cost/ or the actual cost based on the manhatten distance?
        
            */
            
            /*
            Collection<Edge> src_edges= v.getOutgoingEdges();//outgoing edges, so the edges turned into action will give the cooridnates of the current vertex, hopefully lmao
            Edge src_edge= src_edges.iterator().next();

            Collection<Edge> dst_edges= dst.getOutgoingEdges();
            Edge dst_edge= dst_edges.iterator().next();

            Action src_action= (Action)src_edge;
            Action dst_action= (Action)dst_edge;

            Coordinate src_coord= src_action.coordinate();
            Coordinate dst_coord= dst_action.coordinate();

            double x_diff= Math.abs(src_coord.x()-dst_coord.x());
            double y_diff= Math.abs(src_coord.y()-dst_coord.y());

            double manhatten= x_diff+y_diff;
            
            Nah, this doe snto work.

            go through all tiles in the board, 
            see which number is it, 
            and then based on the length of the board, compute which coordinate that number should be
            then calculate manhatten
            then sum all manhatten
            */
            BoardView currentBoard=((GameView)v).getBoard();
            BoardView goalBoard=((GameView)dst).getBoard();

            double result=0;//sum up all manhatten into this result
            
            int n = currentBoard.getMapDim();//get the length of the board
            for (int x = 0; x < n; x++) {//iterate through the curr board
                for (int y = 0; y < n; y++) {
                    Coordinate c = new Coordinate(x, y);
                    int value = currentBoard.getValueAt(c);//get the value of the tile on that coord
                    if (value==BoardView.emptyTileValue()){continue;}// if value is the empty tile, then skip

                    Coordinate goal=goalBoard.getCoordOf(value);
                    double x_diff= Math.abs(c.x()-goal.x());
                    double y_diff= Math.abs(c.y()-goal.y());
                    double manhatten=x_diff+y_diff;
                    result+=manhatten;
                }
            }

            return result;
        }
    }

    private final Random    random;
    private final Planner   planner;
    private Queue<Action>   plan;

    public NPuzzleAgent() {
        this.random = new Random();
        this.planner = new AStarPlanner(new NPuzzleHeuristic());
        this.plan = new LinkedList<>();
    }

    public final Random getRandom() { return this.random; }
    public final Planner getPlanner() { return this.planner; }

    // don't *ever* let this be <code>null</code>
    public final Queue<Action> getPlan() { return this.plan; }


    // the argument to this should *never* be <code>null</code>
    protected void setPlan(Queue<Action> q) { this.plan = q;}

    // requires that 'getPlan' never returns <code>null</code>
    @Override
    public boolean hasCachedPlan() {
        return this.getPlan().size() > 0;
    }
    

    // don't *ever* let this return <code>null</code>
    @Override
    public Queue<Action> makePlan(final GameView game) {
        // Build all of the destination vertices
        Set<Vertex> dsts = new HashSet<>();
        for(BoardView board : game.getDesiredConfigs()) {
            Game mutableGame = new Game(this.getRandom(), new Board(board), this, game.getDesiredConfigs());
            dsts.add(new GameView(mutableGame)); // don't need to mutate so make immutable
        }

        Path<Vertex> vertexPlan = this.getPlanner().plan(game, dsts);
        Queue<Action> actionPlan = new LinkedList<>();
        for(Edge e : this.getPlanner().toEdges(vertexPlan)) {
            actionPlan.add((Action)e); // the returned Edge should be an Action!
        }
        this.setPlan(actionPlan); // cache it so we can use it when getAction() gets called!

        return actionPlan;
    }

    @Override
    public Action getAction(final GameView game) {
        /**
         * TODO: if you already have a plan cached, the action at the beginning of the plan should be
         *       a sane action to make in that game (e.g., if we look at the coordinate + direction in the action
         *       there should be a non-empty tile at that coord and the empty tile should be at the coordinate
         *       we would get if we went in the specified direction from the non-empty coordinate).
         *
         *       If this is a sane move to do then do it! If not something likely went wrong and you should replan??
         */

        /*
        Intuition:
        If do not have a plan cached, cache it
        Else: if has a cached plan, do some sanity check if it is valid, if is, then return the next action 
        */

        if (!this.hasCachedPlan()){
            this.makePlan(game);
        } //has an extra plansetbefore checker to make sure we do not create the plan again if it was created and cached before. this could happen when the queue is poped out and return null for has cachedplan.

        Queue<Action> plan= this.getPlan();
        Action nextAction = plan.poll(); // pop the next action off the queue and return it to the game loop

        if (nextAction==null){return null;}

        Coordinate currentCoordinate = nextAction.coordinate();//get the curr coord
        Coordinate nextCoordinate = currentCoordinate.apply(nextAction.direction());//get the next coord
        BoardView board = game.getBoard();//get game board

        Boolean inbound= board.isInBounds(nextCoordinate);//check if in bound
        int emptyValue= BoardView.emptyTileValue();
        boolean isEmpty = inbound && (board.getValueAt(nextCoordinate) == emptyValue);

        if (inbound && isEmpty){
            return nextAction;
        }  else{
            this.makePlan(game);
            return this.getPlan().poll();
        }
    }
}
