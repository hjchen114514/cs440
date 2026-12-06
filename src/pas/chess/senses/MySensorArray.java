package src.pas.chess.senses;


// SYSTEM IMPORTS
import edu.bu.jmat.Matrix;

import edu.bu.pas.chess.Action;
import edu.bu.pas.chess.BoardView;
import edu.bu.pas.chess.GameView;
import edu.bu.pas.chess.GenericGame;
import edu.bu.pas.chess.enums.Color;
import edu.bu.pas.chess.enums.Piece;
import edu.bu.pas.chess.trees.evaluators.senses.SensorArray;
import edu.bu.pas.chess.utils.Coordinate;
import java.util.List;


// JAVA PROJECT IMPORTS


/**
 * A suite of sensors to convert a {@link GameView} into a feature vector (must be a row-vector). You get to pick ./shit must be a row vector
 * how your <code>getSensorValues</code> measure!
 */ 
public class MySensorArray extends SensorArray
{
    public static final int NUM_FEATURES = 17;//17 in total

    public MySensorArray() {}

    /**
     * This method will depend on what you want your evaluator to predict. If you want your evaluator to predict
     * a utility value then you should measure from t(s,a) (i.e. the next state s'), and if you want your evaluator
     * to predict a q-value then you should measure from (s,a) directly.
     */
    public Matrix getSensorValues(final GenericGame state, final Action action) throws Exception {

        // this is how you can get the next state s' by running t(s,a)
        // if you want your evaluator to predict utilities. This is only possible because chess
        // is a deterministic game.
        final GenericGame nextState = state.getImmutableInstance().apply(action); //this gives the next state

        // TODO: measure from the state and build a meaningful row-vector.
        
        /*
        Intuition: the features! should each features values be ranged from 0 to 1? since our utility will be ranged from 0 to 1? 1 being won, 0 is loss, 0.5 is tie
        

        1. weighted count of each piece for each color, so 10 features in total; using the getPieces(color, piece).size() given
        - pawn
        - knight
        - bishop
        - rook
        - queen
        - king: has no values because it determines the end of the game
        For each feature, count/count in the start.
        
        2. whose turn is this, 1 if White, 0 if Black

        3. Check, whether the player's king is under attack, two in total:
        1st feature: 1 being no risk now, 0 being under attack
        - check each if there are opponent pieces on their attacking positions

        2nd feature, whether the opponent king is under attack, 1 being yes, 0 being no.

        4. number of legal moves?
        - two features, one for white, one for black

        5. Pawn movement: close to one being pawn is close to the opponent edge, calculated as 1- sum of all distances of each pawn now/ sum of starting distances of the number of pawn. 
        2 features, one for white, one for black.

        so 17 in total

        Maybe:
        1. Game phase based on how many pieces left: i feel like this is somewhat linear dependent with the 1st feature as that already how many pieces of each kind left.



        */

        GameView view = (GameView) nextState;//the gameview
        BoardView board = view.getBoard();//now the actual board
        Matrix features = Matrix.zeros(1, NUM_FEATURES);//1 x 17 row vector
        int idx = 0;

        Piece[] types = {Piece.PAWN, Piece.KNIGHT, Piece.BISHOP, Piece.ROOK, Piece.QUEEN}; //enums
        double[] startCounts = {8.0, 2.0, 2.0, 2.0, 1.0};//how many of each piece a side starts with
        Color[] colors = {Color.WHITE, Color.BLACK};
        for(Color c : colors){//for each color
            for(int i = 0; i < types.length; ++i){//for each type
                features.set(0, idx, board.getPieces(c, types[i]).size() / startCounts[i]);//features 0 to 9: count/startcount; using getPieces from boardview; row index, col index, val
                idx++;//next type
            }
        }

        features.set(0, idx, (view.getCurrentColor() == Color.WHITE) ? 1.0 : 0.0);//feature 10: 1 if white is moving
        idx++;

        features.set(0, idx, isKingChecked(board, Color.WHITE) ? 0.0 : 1.0);//feature 11: 1 if white is not being checked
        idx++;
        features.set(0, idx, isKingChecked(board, Color.BLACK) ? 1.0 : 0.0);//feature 12: 1 if black is being checked
        idx++;

        features.set(0, idx, board.getLegalActions(Color.WHITE).size() / 35.0);//feature 13: white legal moves / 35; thank you google, branching factor; wait getlegalmoves?????
        idx++;
        features.set(0, idx, board.getLegalActions(Color.BLACK).size() / 35.0);//feature 14: black legal moves / 35; thank you google, branching factor
        idx++;

        features.set(0, idx, pawnGogogo(board, Color.WHITE));//feature 15
        idx++;
        features.set(0, idx, pawnGogogo(board, Color.BLACK));//feature 16

        return features;
    }

    private static boolean isKingChecked(BoardView board, Color kingColor){//my last dance, is this player being checked? i hope it is a great feature
        List<Coordinate> kings = board.getPieces(kingColor, Piece.KING);//I AM THE KING! 

        if(kings.isEmpty()){
            return false;
        }

        Coordinate king = kings.get(0);//get the first element
        Color attacker = (kingColor == Color.WHITE) ? Color.BLACK : Color.WHITE;//attacker color

        for(Coordinate c : board.getPieces(attacker, Piece.KNIGHT)){ //knight attacks L shape
            int dr = Math.abs(c.rank() - king.rank());//row or y
            int df = Math.abs(c.file() - king.file());//col or x
            if((dr == 1 && df == 2) || (dr == 2 && df == 1)){
                return true;
            }
        }

        int pawnRank = (attacker == Color.WHITE) ? king.rank() - 1 : king.rank() + 1;//white pawns attack upward, black pawns downward, this is the row number
        for(Coordinate c : board.getPieces(attacker, Piece.PAWN)){
            if(c.rank() == pawnRank && Math.abs(c.file() - king.file()) == 1){//diagonal attack 
                return true;
            }
        }

        for(Coordinate c : board.getPieces(attacker, Piece.ROOK)){
            boolean straight = c.rank() == king.rank() || c.file() == king.file(); //on the same row or col
            if(straight && isPathClear(board, c, king)){ //man this is actually annoying, but we have to check whether there are other chess piece in the middle
                return true;
            }
        }

        for(Coordinate c : board.getPieces(attacker, Piece.BISHOP)){
            boolean diagonal = Math.abs(c.rank() - king.rank()) == Math.abs(c.file() - king.file());//diagonal
            if(diagonal && isPathClear(board, c, king)){//check path
                return true;
            }
        }

        for(Coordinate c : board.getPieces(attacker, Piece.QUEEN)){
            boolean straight = c.rank() == king.rank() || c.file() == king.file();//same row or col
            boolean diagonal = Math.abs(c.rank() - king.rank()) == Math.abs(c.file() - king.file());//diagonal
            if((straight || diagonal) && isPathClear(board, c, king)){//check path
                return true;
            }
        }

        return false;//otherwise
    }

    private static boolean isPathClear(BoardView board, Coordinate from, Coordinate to){
        int stepR = Integer.signum(to.rank() - from.rank());//up or down, -1 or 1
        int stepF = Integer.signum(to.file() - from.file());//left or right, -1 or 1
        int r = from.rank() + stepR;//go to next stop
        int f = from.file() + stepF;
        while(r != to.rank() || f != to.file()){//walk the squares strictly between from and to
            if(board.getPiece(new Coordinate(r, f)) != null){
                return false;//there is smth in between
            }
            r += stepR;
            f += stepF;
        }
        return true;
    }

    private static double pawnGogogo(BoardView board, Color color){
        List<Coordinate> pawns = board.getPieces(color, Piece.PAWN);
        if(pawns.isEmpty()){
            return 0.0;//no pawns lmao
        }
        double distSum = 0.0;
        for(Coordinate p : pawns){//for all pawns coord
            distSum += (color == Color.WHITE) ? (7 - p.rank()) : p.rank();//if white, then the distance is from 7 - current rank as we are going up, other wise just rank
        }
        return 1.0 - distSum / (6.0 * pawns.size());//so closer the pawns are to the other side, the larger this number.
    }

}

