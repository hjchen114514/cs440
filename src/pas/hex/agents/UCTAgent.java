package src.pas.hex.agents;


// SYSTEM IMPORTS
import edu.bu.pas.hex.*;
import edu.bu.pas.hex.agents.Agent;
import edu.bu.pas.hex.agents.ATPZSMCTSAgent;
import edu.bu.pas.hex.agents.RandomAgent;
import edu.bu.pas.hex.enums.*;
import edu.bu.pas.hex.exceptions.*;
import edu.bu.pas.hex.tree.*;
import edu.bu.pas.hex.utils.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.LinkedList;
import java.util.Random;
import java.util.Set;


// JAVA PROJECT IMPORTS


/**
 * Represents an {@link Agent} that solves the Hex game (an Alternating Two-Player Zero-Sum) game using a particular
 * flavor of the Monte-Carlo Tree-Search (MCTS) algorithm called Upper-Confidence Tree (UCT) algorithm.
 *
 * <p>Rather than have you develop a generic UCT solver and then adapt it specifically for the game of Hex, I have
 * decided for you to focus on the game of Hex to begin with. Even though I have provided enough abstraction
 * through datatypes like the {@link GenericGame} interface, tailoring the UCT algorithm to perform well on Hex
 * will be challenging enough.
 *
 * <p>Your agent is implementing a flavor of MCTS called UCT. The way any MCTS algorithm functions can be found in
 * the documentation for the {@link ATPZSMCTSAgent}, so I would really consider taking a look at it!
 *
 * <p>The way this agnet is designed is that the four methods <code>selectArtificialLeaf</code>,
 * <code>chooseChild</code>, <code>getRolloutOutcome</code>, and <code>backupStatistics</code> implement the four
 * parts of a single MCTS iteration, while your <code>treeSearch</code> method is where the main logic of othe MCTS
 * algorithm willake place.
 *
 */
public class UCTAgent extends ATPZSMCTSAgent<ATPZSQNode> {

    private static final double C = 67;// this is the C value we can tune later, 67676767

    private final Agent agentA;//rollout proxy agentA
    private final Agent agentB;//rollout proxy agentB
    private Action firstRolloutAction;//first rollout move

    public UCTAgent(final int playerIdx, final long maxThinkingTimeInMs) {
        super(playerIdx, maxThinkingTimeInMs); // fixed by adding the playerIdx
        this.agentA = new RandomAgent(0, maxThinkingTimeInMs);
        this.agentB = new RandomAgent(1, maxThinkingTimeInMs);
        this.firstRolloutAction = null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ATPZSQNode toNode(final GameView game) {
        // you shouldn't need to change this
        return new ATPZSQNode(game, ATPZSNode.PlayerType.MAXIMIZING_PLAYER);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ATPZSQNode selectArtificialLeaf(final ATPZSQNode rootNode) {
        /*
        Intuition:
        1. if terminal, then return
        2. if childlist is less than number of action avauilable, means smth is off
        3. 
        */
        ATPZSQNode node = rootNode;
        while (true) {
            if (node.isTerminal()) {
                return node;
            }

            if (node.getChildList().size() < node.getState().getNumActions()) {//generic game
                return node;
            }

            boolean isMax = node.getPlayerType() == ATPZSNode.PlayerType.MAXIMIZING_PLAYER;//see if it is our max player
            double lnN = Math.log(node.getNumSamples()); // ln N(s)
            ATPZSQNode bestChild = null;
            double bestScore = Double.NEGATIVE_INFINITY;

            for (Node n : node.getChildList()) { //if reached here, means the root node has explored all of its children lmao.
                ATPZSQNode child = (ATPZSQNode) n;
                Action a = child.getLastAction();
                double q = node.getAverageQValue(a);//Q(s,a)
                int nsa = node.getNumSamples(a);//N(s,a)

                double score = (isMax ? q : -q) + C * Math.sqrt(lnN / nsa); //ternary, if is max, then use q, else -q, then use the formula and c
                if (score > bestScore) {
                    bestScore = score;
                    bestChild = child;
                }
            }
            node = bestChild;//go to next node
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ATPZSQNode chooseChild(final ATPZSQNode artificialLeafNode) {
        /*
        Intutition:
        1. build a set of cache children
        2. if the aritifical leaf's children are not in the set
        3. append it to a list and then pick one at random
        */

        Set<Action> expandedActions = new HashSet<>();
        for (Node child : artificialLeafNode.getChildList()) {
            expandedActions.add(child.getLastAction());
        }
        
        List<Action> unexpandedActions = new ArrayList<>();
        for (Action a : artificialLeafNode.getState().getActions()) {
            if (!expandedActions.contains(a)) {
                unexpandedActions.add(a);
            }
        }

        Action chosen = unexpandedActions.get(this.getRandom().nextInt(unexpandedActions.size()));// pick a child randomly with a int based on size
        try {
            ATPZSQNode child = (ATPZSQNode) artificialLeafNode.getChild(chosen);
            artificialLeafNode.addChild(child);//create the child
            return child;
        } catch (Exception e) {
            throw new RuntimeException(e);//i hate this
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getRolloutOutcome(final ATPZSQNode leafNode) {
        /*
        Intuition:
        1. if we are terminal, get just get utility
        2. if not, do roll out.
        */

        if (leafNode.isTerminal()) { //if terminall, then bye bye
            this.firstRolloutAction = null; // no move leaves a terminal node
            double utility = leafNode.getState().getTerminalUtility(this.getPlayerIdx());
            leafNode.setTerminalUtility(utility); //set the value so to pass the autograder lmao
            return utility;
        }

        try {
            GenericGame mutableGame = leafNode.getState().getMutableInstance(this.agentA, this.agentB);
            this.firstRolloutAction = mutableGame.getCurrentAgentAction();//save the first rollout action
            this.firstRolloutAction.apply((Game)mutableGame);
            GenericGame completedGame = mutableGame.playUntilCompletion();
            return completedGame.getTerminalUtility(this.getPlayerIdx());

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void backupStatistics(final ATPZSQNode leafNode, double rolloutOutcomeUtility) {
        /*
        Intuition:
        1. get parent, update the leaf parent node's qvalue using the rollout outcome. by addSample(leafnode.getLastAction, rolloutOutcomeUtility)
        - update n(s) and n(s,a), but i dk how
        2. travel back through get last Parent, then keep add Sample and update n(s), n(s,a) until getParent is null means we at the root using a while loop
        */

        if (this.firstRolloutAction != null) { //add sample for the leaf node
            leafNode.addSample(this.firstRolloutAction, rolloutOutcomeUtility);
            this.firstRolloutAction = null;
        }

        Node trav = leafNode; //use to traverse
        while (trav.getParent() != null) { //if not at root yet
            ATPZSQNode parent = (ATPZSQNode) trav.getParent();
            parent.addSample(trav.getLastAction(), rolloutOutcomeUtility); //just keep updating qvaues
            trav = parent;
        }
    }


    @Override
    public ATPZSQNode treeSearch(final ATPZSQNode rootNode) {
        /*
        Intuition:
        1. keep a timer, and keep a time budget with 85%
        2. run selectArtificalNode(rootNode) to return ATPZSQNode artificialLeaf
        3. run chooseChild(artificialLeaf) to return ATPSZQNode artificialLeaf_child
        4. run getRolloutOutcome(artificialLeaf_child) to return double terminalUtility
        5. run backupStatistics(artificialLeaf_child, terminalUtility) to update qvalues
        6. update result= artificialLeaf_child

        when resources run out, return result with highest q value
        */

        long startTime = System.currentTimeMillis();
        long timeBudgetMs = (long) (this.getMaxThiningTimeInMs() * 0.85);

        do {
            ATPZSQNode artificialLeaf = selectArtificialLeaf(rootNode); //selection

            ATPZSQNode artificialLeafChild = artificialLeaf.isTerminal() ? artificialLeaf : chooseChild(artificialLeaf);// if terminal then just the same leaf, if not then expansion

            double terminalUtility = getRolloutOutcome(artificialLeafChild);//roll-out
            backupStatistics(artificialLeafChild, terminalUtility);//back up
        } while (System.currentTimeMillis() - startTime < timeBudgetMs); //while still time left

        ATPZSQNode result = null;
        double bestQ = Double.NEGATIVE_INFINITY;
        for (Node n : rootNode.getChildList()) {//for every visited child
            ATPZSQNode child = (ATPZSQNode) n;//cast
            double q = rootNode.getAverageQValue(child.getLastAction());
            if (q > bestQ) {
                bestQ = q;
                result = child;
            }
        }
        return result;
    }
}
