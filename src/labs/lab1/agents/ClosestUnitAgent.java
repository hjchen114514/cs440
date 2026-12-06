package src.labs.lab1.agents;


import edu.bu.labs.lab1.Coordinate;
// SYSTEM IMPORTS
import edu.bu.labs.lab1.Direction;
import edu.bu.labs.lab1.State.StateView;
import edu.bu.labs.lab1.Tile;
import edu.bu.labs.lab1.agents.Agent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;


// JAVA PROJECT IMPORTS


public class ClosestUnitAgent
    extends Agent
{
    private Integer[]    myUnitIds;            // id of the unit we control (used to lookop UnitView from state)
    private Integer startingIds;
    private String reachedXcoordinate;
    // put your fields here! You will probably want to remember the following information:
    //      - all friendly unit ids (there may be more than one!)
    //      - the location(s) of COIN(s) on the map


    /**
     * The constructor for this type. Each agent has a unique ID that you will need to use to request info from the
     * state about units it controls, etc.
     */
	public ClosestUnitAgent(final int agentId)
	{
		super(agentId); // make sure to call parent type (Agent)'s constructor!
        this.myUnitIds = null;
        this.startingIds = null;
        this.reachedXcoordinate = null;

        // helpful printout just to help debug
		System.out.println("Constructed ClosestUnitAgent");
	}

    public final Integer[] getMyUnitIds() { return this.myUnitIds; }
    public final Integer getStartingIds() { return this.startingIds; }
    public final String getReachedXcoordinate() { return this.reachedXcoordinate; }
    private void setReachedXcoordinate(String s) { this.reachedXcoordinate = s; }
    private void setStartingIds(Integer i) { this.startingIds = i; }
    private void setMyUnitIds(Integer[] i) { this.myUnitIds = i; }

    /**
     * This method is called by our game engine once: before any moves are made. You are provided with the state of
     * the game before any actions have been taken. This is in case you have some fields you need to set but are
     * unable to in the constructor of this class (like keeping track of units on the map, etc.).
     */
	@Override
	public void initializeFromState(final StateView stateView)
	{
        // discover friendly units
        Set<Integer> myUnitIds = new HashSet<>();
		for(Integer unitID : stateView.getUnitIds(this.getAgentId())) // for each unit on my team
        {
            myUnitIds.add(unitID);
        }
        Integer[] myUnitIdArray = myUnitIds.toArray(new Integer[0]);
        this.setMyUnitIds(myUnitIdArray);// sets the new myids

        Map<Integer, Double> distances = new HashMap<>();

        Coordinate finishPosition= null;
                for (int row=0; row<stateView.getNumRows(); row++) // use the for loop to find the finish position on the board
        {
            for(int col=0; col<stateView.getNumCols(); col++)
            {
                Coordinate currentCoordinate= new Coordinate(row, col);
                Tile.State currentTileState= stateView.getTileState(currentCoordinate);
                if(currentTileState== Tile.State.FINISH)
                {
                    finishPosition= currentCoordinate;
                    break;
                }
            }
        }

        int finishRow= finishPosition.row();
        int finishCol= finishPosition.col();

        for (Integer unitId : myUnitIdArray) {
            Coordinate unitCoordinate = stateView.getUnitView(this.getAgentId(), unitId).currentPosition();
            int diffRow = unitCoordinate.row() - finishRow;
            int diffCol = unitCoordinate.col() - finishCol;
            double distance = Math.sqrt(diffRow * diffRow + diffCol * diffCol);
            distances.put(unitId, distance);
        }

        Integer bestKey = null;
        double bestValue = Double.MAX_VALUE;

        for (Map.Entry<Integer, Double> entry : distances.entrySet()) {
            if (entry.getValue() < bestValue) {
                bestValue = entry.getValue();
                bestKey = entry.getKey();
             }
        }

        setStartingIds(bestKey);
	}

    /**
     * This method is called every turn (or "frame") of the game. Your agent is responsible for assigning
     * actions to each of the unit(s) your agent controls. The return type of this method is a mapping
     * from unit ID (that your agent controls) to the Direction you want that unit to move in.
     *
     * If you are trying to collect COIN(s), you do so by walking into the same square as a COIN. Your agent
     * will pick it up automatically (and the COIN will dissapear from the map).
     */
	@Override
	public Map<Integer, Direction> assignActions(final StateView state)
    {
        Map<Integer, Direction> actions = new HashMap<>();
        
        Coordinate currentPosition= state.getUnitView(this.getAgentId(),this.getStartingIds()).currentPosition(); // get the starting position of the unit on the board
        
        int startRow= currentPosition.row();
        int startCol= currentPosition.col();

        Coordinate finishPosition= null;

        for (int row=0; row<state.getNumRows(); row++) // use the for loop to find the finish position on the board
        {
            for(int col=0; col<state.getNumCols(); col++)
            {
                Coordinate currentCoordinate= new Coordinate(row, col);
                Tile.State currentTileState= state.getTileState(currentCoordinate);
                if(currentTileState== Tile.State.FINISH)
                {
                    finishPosition= currentCoordinate;
                    break;
                }
            }
        }

        int finishRow= finishPosition.row();
        int finishCol= finishPosition.col();
        // At each frame, this if statement will check the current position of the unit and compare with the finish line
        // hence make movements accordingly

        if (this.reachedXcoordinate==null){
            if (finishCol>startCol){
                actions.put(this.getStartingIds(), Direction.RIGHT);
            }
            else if (finishCol<startCol){
                actions.put(this.getStartingIds(), Direction.LEFT);
            }
            else if (finishCol==startCol){
                this.setReachedXcoordinate("true");
            }
        }

        if (this.reachedXcoordinate == "true"){
            if (finishRow>startRow){
                actions.put(this.getStartingIds(), Direction.DOWN);
            }
            else if (finishRow<startRow){
                actions.put(this.getStartingIds(), Direction.UP);
            }
        }

        return actions;
	}

}

