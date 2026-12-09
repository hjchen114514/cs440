 package src.pas.chess.rewards;


// SYSTEM IMPORTS
import edu.bu.pas.chess.Action;
import edu.bu.pas.chess.GameView;
import edu.bu.pas.chess.GenericGame;
import edu.bu.pas.chess.trees.evaluators.rewards.RewardFunction;

import java.util.Random;


// JAVA PROJECT IMPORTS


public class MyRewardFunction extends RewardFunction<Action> {

    public MyRewardFunction() {
        super();
    }

    public double getLowerBound() { return -100.0; }    // worst case terminal utility for chess, change to 0
    public double getUpperBound() { return 100.0; }    // best case terminal utility for chess, change to 1

    @Override
    public double getStateReward(final Integer winningPlayerIdx) {
        // TODO: measure a more meaningful reward. Must be within the bounds above (and you should change these)
        //       bounds if you want to return probabilities. I left them as utilities so you can see what the
        //       terminal utilities I have chosen for chess are (-100 for a loss, +100 for a win, and 0 for a tie).


        /*
        Intuition: Current utility value is -100 to 100, I don't like this as much as it has negative numbers, hence confusing. Let's do 0 to 1. 1 is win, 0 lose; 0.5 tie (I dont think this would happen or we need to set anything but anyways)
        This is the method to check checkmate for white and black. If white got checkmated, utility is 0, otherwise, 1.
        Honestly, we do not need to check if there is checkmate because the input is a playeridx, so just if 0(white)->1, other wise 0, if null, 0.5. 
        */
        if(winningPlayerIdx == null){
            return 0.0;//tie
        }
        if(winningPlayerIdx == 0){
            return 100.0;//white
        }
        return -100.0;//black
    }

}

