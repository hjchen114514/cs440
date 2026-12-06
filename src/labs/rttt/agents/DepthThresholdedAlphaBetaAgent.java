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
import src.labs.rttt.ordering.MoveOrderer;


public class DepthThresholdedAlphaBetaAgent
    extends SearchAgent
{

    public static final int DEFAULT_MAX_DEPTH = 3;

    private int maxDepth;

    public DepthThresholdedAlphaBetaAgent(PlayerType myPlayerType)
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

    public Node alphaBeta(Node node,
                          double alpha,
                          double beta){
        // uncomment if you want to see the tree being made
        // System.out.println(this.getTabs(node) + "Node(currentPlayer=" + node.getCurrentPlayerType() +
        //      " isTerminal=" + node.isTerminal() + " lastMove=" + node.getLastMove() + ")");

        /*        
            if 𝑖𝑠−𝑚𝑎𝑥𝑖𝑚𝑖𝑧𝑖𝑛𝑔−𝑝𝑙𝑎𝑦𝑒𝑟(𝑝):
        𝑣=−∞
        for each child state 𝑠′ of 𝑠 do:
            𝑣=max⁡(𝑣, alphabeta(𝑠^′, 𝛼, 𝛽, 𝑜𝑡ℎ𝑒𝑟−𝑝𝑙𝑎𝑦𝑒𝑟(𝑝)))
            if 𝑣>𝛽 then:
                return 𝑣
            𝛼=max⁡(𝛼,𝑣)
        return 𝑣
    else:                                  // minimizing player
        𝑣=+∞
        for each child state 𝑠′ of 𝑠 do:
            𝑣=m𝑖𝑛⁡(𝑣, alphabeta(𝑠^′, 𝛼, 𝛽, 𝑜𝑡ℎ𝑒𝑟−𝑝𝑙𝑎𝑦𝑒𝑟(𝑝)))
            if 𝑣<𝛼 then:
                return 𝑣
            𝛽=m𝑖𝑛⁡(𝛽,𝑣)
        return 𝑣
        
        def alphabeta(node, alpha, beta) -> Node:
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
                List <Node> sorted_children= MoveOrderer.orderChidlren(children); #get the chidlren sorted


                if max_player:
                    for child in children:
                        Node grandchild_pkg= alphabeta(child, alpha, beta)
                        child.setUtilityValue(grandchild_pkg.getUtilityValue()) if !child.isTerminal()

                        if child.getUtilityValue() > node.getUtilityValue():
                            node.setUtilityValue(child.getUtilityValue())
                            result = child
                        if node.getUtilityValue()>=beta:
                            return result
                        alpha= max(alpha, node. getUtilityValue())
                    return result
                
                else:
                    for child in children:
                        Node grandchild_pkg= alphabeta(child, alpha, beta)
                        child.setUtilityValue(grandchild_pkg.getUtilityValue()) if !child.isTerminal()

                        if child.getUtilityValue() < node.getUtilityValue():
                            node.setUtilityValue(child.getUtilityValue())
                            result = child
                        if node.getUtilityValue()<=alpha:
                            return result
                        beta= min(beta, node. getUtilityValue())
                    return result
            return result

        */


        Node result = null; // this is the Node to return later
        Boolean max_player = node.getCurrentPlayerType() == node.getMyPlayerType(); // check if the current player is the max player

        if (node.isTerminal()){
            result = node; // set result to the termninal node, do not need to set utility value
        } else if (node.getDepth() >= getMaxDepth()){
            node.setUtilityValue(Heuristics.calculateHeuristicValue(node)); // update the utility value with the heuristic value
            result = node; // set to artificial leaf node
        }else{
            // set best_utility value for max and min players
            if (max_player){
                node.setUtilityValue(Double.NEGATIVE_INFINITY);
            }else{
                node.setUtilityValue(Double.POSITIVE_INFINITY);
            }

            List<Node> children = node.getChildren(); // instantly get all the objects of the children of node with updated depth, playertype, and view
            List<Node> sorted_children = MoveOrderer.orderChildren(children); // get the chidlren sorted

            if (max_player){
                for (Node child: sorted_children){
                    Node grandchild_pkg = alphaBeta(child, alpha, beta);
                    if (!child.isTerminal()){
                        child.setUtilityValue(grandchild_pkg.getUtilityValue());
                    }
                    if (child.getUtilityValue() > node.getUtilityValue()){
                        node.setUtilityValue(child.getUtilityValue());
                        result = child;
                    }
                    if (node.getUtilityValue() >= beta){
                        return result;
                    }
                    alpha = Math.max(alpha, node.getUtilityValue());
                }
                return result;

            }else{

                for (Node child : sorted_children){
                    Node grandchild_pkg = alphaBeta(child, alpha, beta);
                    if (!child.isTerminal()){
                        child.setUtilityValue(grandchild_pkg.getUtilityValue());
                    }

                    if (child.getUtilityValue() < node.getUtilityValue()){
                        node.setUtilityValue(child.getUtilityValue());
                        result = child;
                    }
                    if (node.getUtilityValue() <= alpha){
                        return result;
                    }
                    beta = Math.min(beta, node.getUtilityValue());
                }
                return result;
            }
        }
        return result;
    }

    public Node search(Node node)
    {
        return this.alphaBeta(node, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
    }

    @Override
    public void afterGameEnds(final RecursiveTicTacToeGameView game) {}
}
