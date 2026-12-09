package src.pas.chess;


// SYSTEM IMPORTS
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import java.util.function.BiFunction;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.io.BufferedReader;//https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/io/BufferedReader.html, reconmmended by google to read csv files
import java.io.FileReader;//https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/io/FileReader.html

import edu.bu.pas.chess.*;
import edu.bu.pas.chess.agents.*;
import edu.bu.pas.chess.enums.*;
import edu.bu.pas.chess.training.Config;
import edu.bu.pas.chess.training.data.*;
import edu.bu.pas.chess.training.trainers.Trainer;
import edu.bu.pas.chess.utils.*;

import static edu.bu.pas.chess.training.execution.ParallelTrain.*; // lots of helpful functions

import edu.bu.jnn.LossFunction;
import edu.bu.jnn.Optimizer;
import edu.bu.jnn.optimizers.*;

import net.sourceforge.argparse4j.ArgumentParsers;
import net.sourceforge.argparse4j.impl.Arguments;
import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.Namespace;


// JAVA PROJECT IMPORTS
import src.pas.chess.CurriculumTrainer;
import src.pas.chess.agents.ChessAgent;


public class ParallelTrain extends Object {

    public static ArgumentParser makeParser() {
        ArgumentParser parser = ArgumentParsers.newFor("Chess").build()
            .defaultHelp(true)
            .description("Train your agent to play Chess!");

        parser.addArgument("-x", "--numCycles")
            .type(long.class)
            .setDefault(1L)
            .help("the number of times the training/testing cycle is repeated");
        parser.addArgument("-t", "--numTrainingGames") //num of games
            .type(long.class)
            .setDefault(10L)
            .help("the number of training games to collect training data from before an evaluation phase");
        parser.addArgument("-v", "--numEvalGames")
            .type(long.class)
            .setDefault(5L)
            .help("the number of evaluation games to play while fixing the agent " +
                  "(the agent can't learn from these games)");

        // replay buffer config
        parser.addArgument("-mX", "--maxBufferSize")
            .type(int.class)
            .setDefault(1280)
            .help("The max number of (s,a,o) triples the replay buffer can cache before eviction begins");
        parser.addArgument("-r", "--replacementType")
            .type(ReplacementType.class)
            .setDefault(ReplacementType.RANDOM)
            .help("replay buffer replacement type for when a new sample is added to a full buffer");

        // neural network training hyperparams
        parser.addArgument("-b", "--numBatchesPerUpdate")
            .type(int.class)
            .setDefault(1)
            .help("the number of batches to perform an update with");//bro wtf, this is 100% just how many epochs to train the same batch with
        parser.addArgument("-bs", "--batchSize")
            .type(int.class)
            .setDefault(128)
            .help("the number of samples per batch the neural network is trained with");

        parser.addArgument("-n", "--lr")
            .type(double.class)
            .setDefault(1e-6)
            .help("the learning rate to use");
        parser.addArgument("-c", "--clip")
            .type(double.class)
            .setDefault(100.0)
            .help("gradient clip value to use (symmetric)");
        parser.addArgument("-d", "--optimizerType")
            .type(String.class)
            .setDefault("sgd")
            .choices("sgd", "adam")
            .help("type of optimizer to use");
        parser.addArgument("-b1", "--beta1")
            .type(double.class)
            .setDefault(0.9)
            .help("beta1 value for adam optimizer (only matters if adam is selected)");
        parser.addArgument("-b2", "--beta2")
            .type(double.class)
            .setDefault(0.999)
            .help("beta2 value for adam optimizer (only matters if adam is selected)");

        parser.addArgument("-mT", "--maxThinkingTimeInMs")
            .type(long.class)
            .setDefault(1000L)
            .help("number of milliseconds each agent has to select an action");
        parser.addArgument("-p", "--selfPlayProb")
            .type(double.class)
            .setDefault(0.5)
            .help("probability you will play a self-play game during training/eval");
        parser.addArgument("-j", "--numThreads") // parallel games
            .type(int.class)
            .setDefault(1)
            .help("the number of threads to play games with. This many games will be played in parallel");

        // model saving/loading config
        parser.addArgument("-i", "--inFile")
            .type(String.class)
            .setDefault("")
            .help("params file to load");
        parser.addArgument("-o", "--outFile")
            .type(String.class)
            .setDefault("./params/qFunction")
            .help("where to save the model to (will append XX.model where XX is the number of training/eval " +
                  "cycles performed");
        parser.addArgument("--outOffset")
            .type(long.class)
            .setDefault(1L)//this is the first ever training point/checking point for a cycle
            .help("offset to XX value appended to end of --outFile arg. Useful if you want to resume training from " +
                  "a previous training point and don't want to overwrite any subsequent files. (XX + offset) will " +
                  "be used instead of (XX) when appending to the --outFile arg");

        parser.addArgument("--seed")
                .type(long.class)
                .setDefault(-1L)
                .help("Random seed (-1 for random)");
        parser.addArgument("--pretrain")
                .type(String.class)
                .setDefault("")
                .help("supervised train with the dataset provided, if empty then means skip, but i am not");
        return parser;
    }

    public static Color determineWinner(final Agent whiteAgent, final Agent blackAgent) {
        // figure out who won this game
        Color colorOfChessAgent = null;
        if(whiteAgent instanceof ChessAgent && blackAgent instanceof ChessAgent) {
            throw new RuntimeException("Only one agent can be your ChessAgent in an eval game");
        } else if(whiteAgent instanceof ChessAgent) {
            colorOfChessAgent = Color.WHITE;
        } else if(blackAgent instanceof ChessAgent) {
            colorOfChessAgent = Color.BLACK;
        } else {
            throw new RuntimeException("Your ChessAgent must be participating in each eval game");
        }
        return colorOfChessAgent;
    }

    public static void pretrain(String inPath, CurriculumTrainer trainer, ChessAgent.MyChessModel model, String outPath) throws Exception {
        /*
        Intuition:
        1. turn this file into a df, and then read it row by row, then addsample to replaybuffer with a training and a validation set.
        2. turn the RB into datasets and fit them, after each epoch, we then validate them
        3. if validation does not imporve in 5 epoch, thats it.
        
        */

        final int valRows = 100000;//validation sets hopefully never run out
        final int trainRows = 100000;//training sets
        final int hyperparameter = 5;//stop after this many chunks in a row without improvement on validation score

        ReplayBuffer valRB = new ReplayBuffer(ReplacementType.RANDOM, valRows);//random and 
        ReplayBuffer trainRB = new ReplayBuffer(ReplacementType.RANDOM, trainRows);

        double bestDevError = Double.MAX_VALUE;
        int chunksWithoutImprovement = 0;
        long rowsRead = 0;

        BufferedReader re = new BufferedReader(new FileReader(inPath));//read the file 
        String line = re.readLine();//skip the first row; header
        while(chunksWithoutImprovement < hyperparameter && (line = re.readLine()) != null){//while training still make improvements on the last 5 round, and if there is still some lines unread
            String[] cols = line.split(",");//get all rows: whiteelo, blackelo, outcome, gamestate
            if(cols.length < 4){
                continue;//just in case
            }

            String outcome = cols[2];
            Integer winningPlayerIdx = null;
            GameView state = null;

            
            winningPlayerIdx = outcome.equals("null") ? null : (Color.valueOf(outcome) == Color.WHITE ? 0 : 1);//white:0; black:1; tie:null
            state = GameView.fromFen(cols[3]);//thank you andrew
            rowsRead++;

            if(valRB.size() < valRows){//save some for validation rows
                valRB.addSample(state, null, winningPlayerIdx);//idk what to put for action
                continue;//lets go to next
            }

            trainRB.addSample(state, null, winningPlayerIdx);
            if(trainRB.size() == trainRows){//train once RB is full
                trainer.fit(trainRB.toDataset()); //thank you andrew again
                double valError = trainer.validation(valRB.toDataset());
                System.out.println("Trained row # =" + rowsRead + " valError=" + valError);//message for my future self

                if(valError < bestDevError){
                    bestDevError = valError;
                    model.getModel().save(outPath);//save the best one so far
                    chunksWithoutImprovement = 0;
                } else {
                    chunksWithoutImprovement++; //if did not improve, increment
                }
                trainRB = new ReplayBuffer(ReplacementType.RANDOM, trainRows);//empty it for the next training set
            }
        }
        re.close();
        if(bestDevError < Double.MAX_VALUE){
            model.loadModel(outPath);//load the model
        }
    }

    public static void main(String[] args) throws Exception
    {
        ArgumentParser parser = makeParser();
        Namespace ns = parser.parseArgsOrFail(args);//get the flags and args

        // when we want to checkpoint our model we need to know where and what to call the file
        String checkpointFileBase = ns.get("outFile");//where to save the model
        long offset = ns.get("outOffset");


        // convert to training Config
        Config config = Config.fromNamespace(ns);


        // make your replay buffer
        ReplacementType replacementType = ns.get("replacementType");
        int maxBufferSize = ns.get("maxBufferSize");
        ReplayBuffer buffer = new ReplayBuffer(replacementType, maxBufferSize);


        // allocate your ChessModel...this will be instance you train
        ChessAgent.MyChessModel model = new ChessAgent.MyChessModel();//i think this is the NN
        String inFile = ns.get("inFile");
        if(!inFile.equals("")) {
            // someone has passed an argument in....try and load that model
            model.loadModel(inFile);
        }


        // allocate your CurriculumTrainer
        double selfPlayProb = ns.get("selfPlayProb");//probability to play with ourselves

        List<BiFunction<Integer, Long, Agent> > agentCreationFunctions = Arrays.asList(
        /*
        Intuition:
        Needs to add the agents here based on difficulties
        now also need to save the checkpoint file path
        
        */
            (pIdx, thinkTime) -> new DumbAgent(pIdx, thinkTime),//67 agent
            (pIdx, thinkTime) -> new ProgszachAgent(pIdx, thinkTime),
            (pIdx, thinkTime) -> new RaulAgent(pIdx, thinkTime),
            (pIdx, thinkTime) -> {
                try{
                    return new StockfishAgent(pIdx, thinkTime, "/projectnb/cs440/materials/chess/Stockfish-sf_19/src/stockfish", 1350);//piazza path
                } catch(Exception e){
                    throw new RuntimeException(e);
                }
            }
        );


        CurriculumTrainer trainer = new CurriculumTrainer(config, selfPlayProb, model, agentCreationFunctions);//create curriculum trainer with the three opponents
        trainer.setCheckpointInfo(checkpointFileBase, offset);// we need to save the file path info

        String pretrainFile = ns.get("pretrain");//get it from the argument
        if(!pretrainFile.equals("")){
            pretrain(pretrainFile, trainer, model, checkpointFileBase + "Pretrain.model");
        }


        // now do the thing
        for(long cycleIdx = 0L; cycleIdx < config.numCycles(); ++cycleIdx) {//not the thing, but the cycle of games
            final long finalCycleIdx = cycleIdx;
            // train
            System.out.println("[INFO] starting cycle=" + cycleIdx + "/" + config.numCycles() + "...playing games");
            Dataset dataset = playTrainingGames(config, trainer, buffer, cycleIdx);//some training method not given, 

            // fit
            System.out.println("[INFO] starting cycle=" + cycleIdx + "/" + config.numCycles() + "...fitting"
                + " (" + dataset.size() + " samples in dataset)");
            trainer.fit(dataset);//fit() from CT, nudges the NN//mychessmodel to be closer to ground truth, so this is our model

            // checkpoint model
            model.getModel().save(checkpointFileBase + (cycleIdx + offset) + ".model");

            if(config.numEvalGamesPerCycle() > 0L) {
                // eval
                System.out.println("[INFO] starting cycle=" + cycleIdx + "/" + config.numCycles() + "...evaluating");
                List<Triple<Agent, Agent, Color> > outcomes = playEvalGames(config, trainer, cycleIdx);

                // log...how to measure performance? Let's just check winrate
                // for now but you can change this to something else if you want
                int numGamesWon = 0;
                for(Triple<Agent, Agent, Color> trip : outcomes) {
                    Agent whiteAgent = trip.first();
                    Agent blackAgent = trip.second();
                    Color winningColor = trip.third(); // will be 'null' if tie (or error?)

                    // figure out who won this game
                    Color colorOfChessAgent = determineWinner(whiteAgent, blackAgent);

                    // increment total only if the ChessAgent won!
                    numGamesWon += (colorOfChessAgent == winningColor ? 1 : 0);
                }

                // if you change this you might have to change 'learning_curve.py'
                double winRate = outcomes.size() > 0 ? ((double)numGamesWon) / outcomes.size() : 0.0;
                System.out.println("[INFO] after cycle=" + cycleIdx + "/" + config.numCycles() + " avg(wins)=" + winRate);
            }
        }
    }
    
}

