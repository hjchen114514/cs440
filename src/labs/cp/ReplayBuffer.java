package labs.cp;


// SYSTEM IMPORTS
import edu.bu.jmat.Matrix;
import edu.bu.jmat.Pair;
import edu.bu.jnn.Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;


// JAVA PROJECT IMPORTS


public class ReplayBuffer
    extends Object
{

    public static enum ReplacementType
    {
        RANDOM,
        OLDEST;
    }

    private ReplacementType     type;
    private int                 size;
    private int                 newestSampleIdx;

    private Matrix              prevStates;
    private Matrix              rewards;
    private Matrix              nextStates;
    private boolean             isStateTerminalMask[];

    private Random              rng;//what is this?

    public ReplayBuffer(ReplacementType type,
                        int numSamples,
                        int dim,
                        Random rng)
    {
        this.type = type;
        this.size = 0;
        this.newestSampleIdx = -1;

        this.prevStates = Matrix.zeros(numSamples, dim);
        this.rewards = Matrix.zeros(numSamples, 1);
        this.nextStates = Matrix.zeros(numSamples, dim);
        this.isStateTerminalMask = new boolean[numSamples];

        this.rng = rng;

    }

    public int size() { return this.size; }
    public final ReplacementType getReplacementType() { return this.type; }
    private int getNewestSampleIdx() { return this.newestSampleIdx; }
    private Matrix getPrevStates() { return this.prevStates; }
    private Matrix getNextStates() { return this.nextStates; }
    private Matrix getRewards() { return this.rewards; }
    private boolean[] getIsStateTerminalMask() { return this.isStateTerminalMask; }

    private Random getRandom() { return this.rng; }

    private void setSize(int i) { this.size = i; }
    private void setNewestSampleIdx(int i) { this.newestSampleIdx = i; }

    private int chooseSampleToEvict()  //this is the overwrite method,thanks andrew
    {
        int idxToEvict = -1;

        switch(this.getReplacementType())
        {
            case RANDOM:
                idxToEvict = this.getRandom().nextInt(this.getNextStates().getShape().numRows());//find a random number
                break;
            case OLDEST:
                idxToEvict = (this.getNewestSampleIdx() + 1) % this.getNextStates().getShape().numRows();//find the oldest idx
                break;
            default:
                System.err.println("[ERROR] ReplayBuffer.chooseSampleToEvict: unknown replacement type "
                    + this.getReplacementType());
                System.exit(-1);
        }

        return idxToEvict;
    }

    public void addSample(Matrix prevState,
                          double reward,
                          Matrix nextState)
    {
        // TODO: complete me!

        // This method should add a new transition (prevState, reward, nextState) to the replayBuffer
        // However, we cannot just add this transition right away, we first have to check that there is space!
        //
        // A replay buffer can be configured to act like a circular buffer (i.e. overwrite the OLDEST transitions
        // first when we run out of space) OR it can be configured to overwrite RANDOM transitions.
        // This value is already provided for you when the ReplayBuffer object is created,
        // and can be accessed with the this.getReplacementType() method.

        // your method should work for both types of replacement!

        // After we determine the row index to insert this new transition into
        // there are several fields that need to be updated.
        //      - We want to put the prevState in the Matrix returned by this.getPrevStates()
        //      - We want to put the reward in the Matrix returned by this.getRewards()

        //      - We want to put nextState in the Matrix returned by this.getNextStates() but ONLY if it isnt Null!
        //          Since we need to store terminal transitions (i.e. transitions that end the game)
        //          its possible for nextState to be null. If it is, we don't want to add it

        //      - We want to update the array returned by this.getIsStateTerminalMask() with whether nextState
        //          is null or not. Put a true value if nextState is null, and false otherwise

        //      - We want to update any indexing information that we would need to keep the replacementType going
        //          - if there is space left, we need to increment this.getSize()
        //          - if there isn't space left and we have OLDEST replacement, we need to increment this.getNewestSampleIdx

        /*
        Intuition:
        1. check if there is space; there is space if length of this.prevState>size
        2. if not, overwrite oldest or randomly by checking replacemenType; 
        - if oldest-> run chooseSampleToEvict
        - if random, generate a random number from 0 to size-1, and update the idx to that, run chooseSampletoEvict
        3. determine the row index to insert by adding 1 to the newestSampleIdx -> then insert int those matrices at that idx, or update or whatever in that idx
        - insert prevState and reward
        - for nextState, needs to check whether it is Null-> if Null, do not add it
        - update array returned by this.getIsStateTerminalMask() on the state of nextState is Null or not, T if null, F otherwise
        - if space left, increment this.getSize()
        - if no space left and Oldest replacement, increment this.getNewestSampleIdx


        */

        int capacity = this.getPrevStates().getShape().numRows();//this is the capacity of the matrix
        int dim = this.getPrevStates().getShape().numCols();//dim of the matrix
        int idx = -1;//initiates

        boolean hasSpace = capacity > this.size();//is there space left
        if(!hasSpace){
            idx = this.chooseSampleToEvict();//run to get new idx
        } else {
            idx = this.getNewestSampleIdx() + 1;//add one to the idx
        }

        this.getPrevStates().copySlice(idx, idx + 1, 0, dim, prevState);// change row of idx, accross all cols, copy in the prevState of the param
        this.getRewards().set(idx, 0, reward);//col matrix
        if(nextState != null){
            this.getNextStates().copySlice(idx, idx + 1, 0, dim, nextState);
        }

        this.getIsStateTerminalMask()[idx] = (nextState == null);//T if nextState is null, F otherwise

        if(hasSpace){
            this.setSize(this.size() + 1);//incrementby one
        }
        this.setNewestSampleIdx(idx);//this works for all possible case, 
    }

    public static double max(Matrix qValues) throws IndexOutOfBoundsException//niubi wocao
    {
        double maxVal = 0;
        boolean initialized = false;

        for(int colIdx = 0; colIdx < qValues.getShape().numCols(); ++colIdx)
        {
            double qVal = qValues.get(0, colIdx);
            if(!initialized || qVal > maxVal)
            {
                maxVal = qVal;
                initialized = true;
            }
        }
        return maxVal;
    }


    public Matrix getGroundTruth(Model qFunction,
                                 double discountFactor)
    {
        // TODO: complete me!

        // This method should calculate the bellman update for temporal difference learning so that
        // we can use it as ground truth for updating our neural network
        //
        // Remember, the bellman ground truth we want for a Q function looks like this:
        //      R(s) + \gamma * max_{a'} Q(s', a'),
        
        //wtf

        // Since the number of actions is fixed in the CartPole (cp) world, we don't need to include
        // action information directly in the input vector to the q function. Instead, we'll make the neural
        // network always produce (in this case since there are 2 actions) 2 q values: one per action.
        // So whenever we need to max_{a'} Q(s', a'), we're literally going to feed s' into our network,
        // which will produce two scores, one for a_1' and one for a_2'. We can choose max_{a'} Q(s', a')
        // by choosing whichever value is largest!

        // Now note that this bellman update reduces to just R(s) whenever we're processing a terminal transition
        // (so s' doesn't exist).

        // This method should calculate a column vector. The number of rows in this column vector is equal to the
        // number of transitions currently stored in the ReplayBuffer. Each row corresponds to a transition
        // which could either be (s, r, s') or (s, r, null), so when calculating the bellman update for that row,
        // you need to check the mask to see which version you're calculating! 
        
        /*
        Intuition:
        Input:
        - qFunction: the neural network, the model type, uses forward to return the prediciton
        - discountFactor: the gamma

        formula:R(s) + \gamma * max_{a'} Q(s', a'),

        Intialize a col matrix: result with this.size()
        1. for each row in range(this.size()):
            reward=getRewards().get(row,0);
            if (this.terminalMaskmethod()[row])-> result.set(row,0,reward) continue;
            sPrime= this.nextState.getRow(row); also needs a try and catch with a basic exception
            Matrix qValue= qFunction.forward(sPrime);
            double bestQ= max(qValue);
            update= reward + discountFactor * bestQ
            update the result with update like before

        returning a column vector with each row is the bellman update for TDL corresponding to the transition in the replayBuffer
        
        */

        Matrix result = Matrix.zeros(this.size(), 1);//create a col matrix

        for(int row = 0; row < this.size(); ++row){
            double reward = this.getRewards().get(row, 0);
            if(this.getIsStateTerminalMask()[row]){
                result.set(row, 0, reward);
                continue;
            }
            try{
                Matrix sPrime = this.getNextStates().getRow(row);
                Matrix qValue = qFunction.forward(sPrime);
                double bestQ = max(qValue);
                double update = reward + discountFactor * bestQ;
                result.set(row, 0, update);
            } catch(Exception e){//i copied yours
                e.printStackTrace();
                System.exit(-1);
            }
        }

        return result;
    }

    public Pair<Matrix, Matrix> getTrainingData(Model qFunction,
                                                double discountFactor)
    {
        Matrix X = Matrix.zeros(this.size(), this.getPrevStates().getShape().numCols());
        try
        {
            for(int rIdx = 0; rIdx < this.size(); ++rIdx)
            {
                X.copySlice(rIdx, rIdx+1, 0, X.getShape().numCols(),
                            this.getPrevStates().getRow(rIdx));
            }
        } catch(Exception e)
        {
            e.printStackTrace();
            System.exit(-1);
        }
        Matrix YGt = this.getGroundTruth(qFunction, discountFactor);

        return new Pair<Matrix, Matrix>(X, YGt);
    }

}

