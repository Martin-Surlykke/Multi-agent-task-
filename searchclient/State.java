package searchclient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

public class State
{
    private static final Random RNG = new Random(1);

    /*
        The agent rows, columns, and colors are indexed by the agent number.
        For example, this.agentRows[0] is the row location of agent '0'.
    */
    public int[] agentRows;
    public int[] agentCols;
    public static Color[] agentColors;

    /*
        The walls, boxes, and goals arrays are indexed from the top-left of the level, row-major order (row, col).
               Col 0  Col 1  Col 2  Col 3
        Row 0: (0,0)  (0,1)  (0,2)  (0,3)  ...
        Row 1: (1,0)  (1,1)  (1,2)  (1,3)  ...
        Row 2: (2,0)  (2,1)  (2,2)  (2,3)  ...
        ...

        For example, this.walls[2] is an array of booleans for the third row.
        this.walls[row][col] is true if there's a wall at (row, col).

        this.boxes and this.char are two-dimensional arrays of chars.
        this.boxes[1][2]='A' means there is an A box at (1,2).
        If there is no box at (1,2), we have this.boxes[1][2]=0 (null character).
        Simiarly for goals.

    */
    public static boolean[][] walls;
    public char[][] boxes;
    public static char[][] goals;

    /*
        The box colors are indexed alphabetically. So this.boxColors[0] is the color of A boxes,
        this.boxColor[1] is the color of B boxes, etc.
    */
    public static Color[] boxColors;

    public final State parent;
    public final Action[] jointAction;
    private final int g;

    private int hash = 0;


    // Constructs an initial state.
    // Arguments are not copied, and therefore should not be modified after being passed in.
    public State(int[] agentRows, int[] agentCols, Color[] agentColors, boolean[][] walls,
                 char[][] boxes, Color[] boxColors, char[][] goals
    )
    {
        this.agentRows = agentRows;
        this.agentCols = agentCols;
        this.agentColors = agentColors;
        this.walls = walls;
        this.boxes = boxes;
        this.boxColors = boxColors;
        this.goals = goals;
        this.parent = null;
        this.jointAction = null;
        this.g = 0;
    }


    // Constructs the state resulting from applying jointAction in parent.
    // Precondition: Joint action must be applicable and non-conflicting in parent state.
    private State(State parent, Action[] jointAction)
    {
        // Copy parent
        this.agentRows = Arrays.copyOf(parent.agentRows, parent.agentRows.length);
        this.agentCols = Arrays.copyOf(parent.agentCols, parent.agentCols.length);
        this.boxes = new char[parent.boxes.length][];
        for (int i = 0; i < parent.boxes.length; i++)
        {
            this.boxes[i] = Arrays.copyOf(parent.boxes[i], parent.boxes[i].length);
        }

        // Set own parameters
        this.parent = parent;
        this.jointAction = Arrays.copyOf(jointAction, jointAction.length);
        this.g = parent.g + 1;

        int numAgents = this.agentRows.length;
        for (int agent = 0; agent < numAgents; ++agent)
        {
            Action action = jointAction[agent];
            int oldAgentRow = this.agentRows[agent];
            int oldAgentCol = this.agentCols[agent];

            switch (action.type) {
                case NoOp:
                    break;

                case Move:
                    this.agentRows[agent] += action.agentRowDelta;
                    this.agentCols[agent] += action.agentColDelta;
                    break;

                case Push:
                    int boxOldRow = oldAgentRow + action.agentRowDelta;
                    int boxOldCol = oldAgentCol + action.agentColDelta;

                    int boxNewRow = boxOldRow + action.boxRowDelta;
                    int boxNewCol = boxOldCol + action.boxColDelta;

                    char pushBox = this.boxes[boxOldRow][boxOldCol];
                    this.boxes[boxOldRow][boxOldCol] = 0;
                    this.boxes[boxNewRow][boxNewCol] = pushBox;

                    this.agentRows[agent] += action.agentRowDelta;
                    this.agentCols[agent] += action.agentColDelta;
                    break;

                case Pull:
                    int pBoxOldRow = oldAgentRow - action.boxRowDelta;
                    int pBoxOldCol = oldAgentCol - action.boxColDelta;

                    char pullBox = this.boxes[pBoxOldRow][pBoxOldCol];
                    this.boxes[pBoxOldRow][pBoxOldCol] = 0;
                    this.boxes[oldAgentRow][oldAgentCol] = pullBox;

                    this.agentRows[agent] += action.agentRowDelta;
                    this.agentCols[agent] += action.agentColDelta;
                    break;
            }
        }
    }

    public int g()
    {
        return this.g;
    }

    public boolean isGoalState()
    {
        for (int row = 1; row < this.goals.length - 1; row++)
        {
            for (int col = 1; col < this.goals[row].length - 1; col++)
            {
                char goal = this.goals[row][col];

                if ('A' <= goal && goal <= 'Z' && this.boxes[row][col] != goal)
                {
                    return false;
                }
                else if ('0' <= goal && goal <= '9' &&
                         !(this.agentRows[goal - '0'] == row && this.agentCols[goal - '0'] == col))
                {
                    return false;
                }
            }
        }
        return true;
    }

    public ArrayList<State> getExpandedStates()
    {
        int numAgents = this.agentRows.length;

        // Determine list of applicable actions for each individual agent.
        Action[][] applicableActions = new Action[numAgents][];
        for (int agent = 0; agent < numAgents; ++agent)
        {
            ArrayList<Action> agentActions = new ArrayList<>(Action.values().length);
            for (Action action : Action.values())
            {
                if (this.isApplicable(agent, action))
                {
                    agentActions.add(action);
                }
            }
            applicableActions[agent] = agentActions.toArray(new Action[0]);
        }

        // Iterate over joint actions, check conflict and generate child states.
        Action[] jointAction = new Action[numAgents];
        int[] actionsPermutation = new int[numAgents];
        ArrayList<State> expandedStates = new ArrayList<>(16);
        while (true)
        {
            for (int agent = 0; agent < numAgents; ++agent)
            {
                jointAction[agent] = applicableActions[agent][actionsPermutation[agent]];
            }

            if (!this.isConflicting(jointAction))
            {
                expandedStates.add(new State(this, jointAction));
            }

            // Advance permutation
            boolean done = false;
            for (int agent = 0; agent < numAgents; ++agent)
            {
                if (actionsPermutation[agent] < applicableActions[agent].length - 1)
                {
                    ++actionsPermutation[agent];
                    break;
                }
                else
                {
                    actionsPermutation[agent] = 0;
                    if (agent == numAgents - 1)
                    {
                        done = true;
                    }
                }
            }

            // Last permutation?
            if (done)
            {
                break;
            }
        }

        Collections.shuffle(expandedStates, State.RNG);
        return expandedStates;
    }

    private boolean isApplicable(int agent, Action action)
    {
        int agentRow = this.agentRows[agent];
        int agentCol = this.agentCols[agent];
        Color agentColor = this.agentColors[agent];
        int boxRow;
        int boxCol;
        char box;
        int destinationRow;
        int destinationCol;
        switch (action.type)
        {
            case NoOp:
                return true;

            case Move:
                destinationRow = agentRow + action.agentRowDelta;
                destinationCol = agentCol + action.agentColDelta;
                return this.cellIsFree(destinationRow, destinationCol);
            case Push:
                boxRow = agentRow + action.agentRowDelta;
                boxCol = agentCol + action.agentColDelta;

                if (boxRow < 0 || boxRow >= boxes.length || boxCol < 0 || boxCol >= boxes[0].length) return false;
                box = this.boxes[boxRow][boxCol];
                if (box == 0) return false;

                if (State.boxColors[box - 'A'] != agentColor) return false;

                destinationRow = boxRow + action.boxRowDelta;
                destinationCol = boxCol + action.boxColDelta;
                return this.cellIsFree(destinationRow, destinationCol);

            case Pull:
                int pullAgentDestRow = agentRow + action.agentRowDelta;
                int pullAgentDestCol = agentCol + action.agentColDelta;

                if (!this.cellIsFree(pullAgentDestRow, pullAgentDestCol)) return false;

                int pullBoxRow = agentRow - action.boxRowDelta;
                int pullBoxCol = agentCol - action.boxColDelta;

                if (pullBoxRow < 0 || pullBoxRow >= boxes.length || pullBoxCol < 0 || pullBoxCol >= boxes[0].length) return false;

                char pullBoxChar = this.boxes[pullBoxRow][pullBoxCol];
                if (pullBoxChar == 0) return false;

                return State.boxColors[pullBoxChar - 'A'] == agentColor;

        }
        return false;
    }

    private boolean isConflicting(Action[] jointAction)
    {
        int numAgents = this.agentRows.length;
        int[] agentDestRows = new int[numAgents];
        int[] agentDestCols = new int[numAgents];
        int[] boxDestRows = new int[numAgents];
        int[] boxDestCols = new int[numAgents];

        for (int agent = 0; agent < numAgents; ++agent)
        {
            Action action = jointAction[agent];
            agentDestRows[agent] = this.agentRows[agent] + action.agentRowDelta;
            agentDestCols[agent] = this.agentCols[agent] + action.agentColDelta;

            if (action.type == ActionType.Push)
            {
                boxDestRows[agent] = this.agentRows[agent] + action.agentRowDelta + action.boxRowDelta;
                boxDestCols[agent] = this.agentCols[agent] + action.agentColDelta + action.boxColDelta;
            }
            else if (action.type == ActionType.Pull)
            {
                boxDestRows[agent] = this.agentRows[agent];
                boxDestCols[agent] = this.agentCols[agent];
            }
            else
            {
                boxDestRows[agent] = -1;
                boxDestCols[agent] = -1;
            }
        }

        for (int a1 = 0; a1 < numAgents; ++a1)
        {
            for (int a2 = a1 + 1; a2 < numAgents; ++a2)
            {
                // 1. Agent-Agent Collision
                if (agentDestRows[a1] == agentDestRows[a2] && agentDestCols[a1] == agentDestCols[a2]) return true;

                // 2. Box-Box Collision
                if (boxDestRows[a1] != -1 && boxDestRows[a1] == boxDestRows[a2] && boxDestCols[a1] == boxDestCols[a2]) return true;

                // 3. Agent-Box Collision
                if (boxDestRows[a2] != -1 && agentDestRows[a1] == boxDestRows[a2] && agentDestCols[a1] == boxDestCols[a2]) return true;
                if (boxDestRows[a1] != -1 && agentDestRows[a2] == boxDestRows[a1] && agentDestCols[a2] == boxDestCols[a1]) return true;

                // 4. FIX 2: Swap Collision (Two agents trying to cross each other)
                if (agentDestRows[a1] == this.agentRows[a2] && agentDestCols[a1] == this.agentCols[a2] &&
                        agentDestRows[a2] == this.agentRows[a1] && agentDestCols[a2] == this.agentCols[a1]) return true;
            }
        }
        return false;
    }

    private boolean cellIsFree(int row, int col)
    {
        return !this.walls[row][col] && this.boxes[row][col] == 0 && this.agentAt(row, col) == 0;
    }

    private char agentAt(int row, int col)
    {
        for (int i = 0; i < this.agentRows.length; i++)
        {
            if (this.agentRows[i] == row && this.agentCols[i] == col)
            {
                return (char) ('0' + i);
            }
        }
        return 0;
    }

    public Action[][] extractPlan()
    {
        Action[][] plan = new Action[this.g][];
        State state = this;
        while (state.jointAction != null)
        {
            plan[state.g - 1] = state.jointAction;
            state = state.parent;
        }
        return plan;
    }

    @Override
    public int hashCode()
    {
        if (this.hash == 0)
        {
            final int prime = 31;
            int result = 1;
            result = prime * result + Arrays.hashCode(this.agentColors);
            result = prime * result + Arrays.hashCode(this.boxColors);
            result = prime * result + Arrays.deepHashCode(this.walls);
            result = prime * result + Arrays.deepHashCode(this.goals);
            result = prime * result + Arrays.hashCode(this.agentRows);
            result = prime * result + Arrays.hashCode(this.agentCols);
            for (int row = 0; row < this.boxes.length; ++row)
            {
                for (int col = 0; col < this.boxes[row].length; ++col)
                {
                    char c = this.boxes[row][col];
                    if (c != 0)
                    {
                        result = prime * result + (row * this.boxes[row].length + col) * c;
                    }
                }
            }
            this.hash = result;
        }
        return this.hash;
    }

    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
        {
            return true;
        }
        if (obj == null)
        {
            return false;
        }
        if (this.getClass() != obj.getClass())
        {
            return false;
        }
        State other = (State) obj;
        return Arrays.equals(this.agentRows, other.agentRows) &&
               Arrays.equals(this.agentCols, other.agentCols) &&
               Arrays.equals(this.agentColors, other.agentColors) &&
               Arrays.deepEquals(this.walls, other.walls) &&
               Arrays.deepEquals(this.boxes, other.boxes) &&
               Arrays.equals(this.boxColors, other.boxColors) &&
               Arrays.deepEquals(this.goals, other.goals);
    }

    @Override
    public String toString()
    {
        StringBuilder s = new StringBuilder();
        for (int row = 0; row < this.walls.length; row++)
        {
            for (int col = 0; col < this.walls[row].length; col++)
            {
                if (this.boxes[row][col] > 0)
                {
                    s.append(this.boxes[row][col]);
                }
                else if (this.walls[row][col])
                {
                    s.append("+");
                }
                else if (this.agentAt(row, col) != 0)
                {
                    s.append(this.agentAt(row, col));
                }
                else
                {
                    s.append(" ");
                }
            }
            s.append("\n");
        }
        return s.toString();
    }
}
