package src.labs.rttt.agents;


// SYSTEM IMPORTS
import edu.bu.labs.rttt.agents.SearchAgent;
import edu.bu.labs.rttt.game.CellType;
import edu.bu.labs.rttt.game.PlayerType;
import edu.bu.labs.rttt.game.RecursiveTicTacToeGame;
import edu.bu.labs.rttt.game.RecursiveTicTacToeGame.RecursiveTicTacToeGameView;
import edu.bu.labs.rttt.traversal.Node;
import edu.bu.labs.rttt.utils.Coordinate;
import edu.bu.labs.rttt.utils.Pair;

import java.util.List;
import java.util.Map;


// JAVA PROJECT IMPORTS
import src.labs.rttt.heuristics.Heuristics;


public class DepthThresholdedMinimaxAgent
    extends SearchAgent
{

    public static final int DEFAULT_MAX_DEPTH = 3;

    private int maxDepth;

    public DepthThresholdedMinimaxAgent(PlayerType myPlayerType)
    {
        super(myPlayerType);
        this.maxDepth = DEFAULT_MAX_DEPTH;
    }

    public final int getMaxDepth() { return this.maxDepth; }
    public void setMaxDepth(int i) { this.maxDepth = i; }

    public String getTabs(Node node)
    {
        StringBuilder b = new StringBuilder();
        for(int idx = 0; idx < node.getDepth(); ++idx)
        {
            b.append("\t");
        }
        return b.toString();
    }

    public Node minimax(Node node)
    {
        // uncomment if you want to see the tree being made
        // System.out.println(this.getTabs(node) + "Node(currentPlayer=" + node.getCurrentPlayerType() +
        //      " isTerminal=" + node.isTerminal() + " lastMove=" + node.getLastMove() + ")");

        /*
        Intuition:

        struct Package {
            float best_utility;
            struct Action last_action;
            struct State state;
            struct Player player;
        };



        function minimax(package, depth) return struct Package:
            pkg: struct Package;  
            if terminal_test(package.state):
                package.best_utility = utility_function(package.state,
                                                                    package.player);
                pkg = package;
            elif depth <= 0:
                package.best_utility = heuristic_function(package.state,
                                                                        package.player);
                pkg = package;
            else:
                best_utility: float = -inf if player is maximizing else +inf;

                children: List<struct Package> = get_children(package);

                for child in children:
                    grandchild_pkg: struct Package = minimax(child, depth-1);
                    child.best_utility = grandchild_pkg.best_utility;

                    if is_better(child.best_utility, best_utility, package.player):
                        best_utility = child.best_utility;
                        pkg = child;
            return pkg;


        def minimax(node) -> Node:
            Node result=null; #this is the Node to return later
            Boolean max_player= node.get.CurrentPlayerType()==node.getMyPlayerType() #check if the current player is the max player
            
            if node.isTerminal():
                result=node #set result to the termninal node, do not need to set utility value
            elif node.getDepth>=getMaxDepth(): #if reached the artifical terminal leaf node
                node.setUtilityValue(Heuristics.calculateHeuristicValue(node)) #update the utility value with the heuristic value
                result=node #set to artificial leaf node
            else:
                node.setUtilityValue(-double.(inf)) if max_player else double.(inf) #set best_utility value for max and min players
                List <Node> children= node.getChildren() # instantly get all the objects of the children of node with updated depth, playertype, and view

                for child in children:
                    Node grandchild_pkg= minimax(child)
                    child.setUtilityValue(grandchild_pkg.getUtilityValue()) if !child.isTerminal(); #update the current chil's utility value based on the grandchildren's utility value

                    if max_player: # if the current player is the maximizing player
                        if child.getUtilityValue() > node.getUtilityValue()): #get the maximum
                            node.setUtilityValue(child.getUtilityValue())
                            result=child
                    else:
                        if child.getUtilityValue() < node.getUtilityValue()):
                            node.setUtilityValue(child.getUtilityValue())
                            result=child
            return result
        */
        
        Node result = null; // this is the Node to return later
        Boolean max_player = node.getCurrentPlayerType() == node.getMyPlayerType(); // check if the current player is the max player

        if (node.isTerminal()){
            result = node; // set result to the termninal node, do not need to set utility value
        }
        else if (node.getDepth() >= getMaxDepth()){
            node.setUtilityValue(Heuristics.calculateHeuristicValue(node)); // update the utility value with the heuristic value
            result = node; // set to artificial leaf node
        }
        else {
            // set best_utility value for max and min players
            if (max_player){ 
                node.setUtilityValue(Double.NEGATIVE_INFINITY);
            }
            else{
                node.setUtilityValue(Double.POSITIVE_INFINITY);
            }

            List<Node> children = node.getChildren(); // instantly get all the objects of the children of node with updated depth, playertype, and view

            for (Node child : children){
                Node grandchild_pkg = minimax(child);
                if (!child.isTerminal()){
                    child.setUtilityValue(grandchild_pkg.getUtilityValue()); // update the current chil's utility value based on the grandchildren's utility value
                }

                if (max_player){
                    if (child.getUtilityValue() > node.getUtilityValue()) {
                        node.setUtilityValue(child.getUtilityValue());
                        result = child;
                    }
                }
                else{
                    if (child.getUtilityValue() < node.getUtilityValue()){
                        node.setUtilityValue(child.getUtilityValue());
                        result = child;
                    }
                }
            }
        }
        
        return result;
    }

    public Node search(Node node)
    {
        return this.minimax(node);
    }

    @Override
    public void afterGameEnds(final RecursiveTicTacToeGameView game) {}
}
