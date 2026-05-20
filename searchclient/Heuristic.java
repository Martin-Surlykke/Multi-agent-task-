package searchclient;

import java.util.ArrayDeque;
import java.util.Comparator;

public abstract class Heuristic
        implements Comparator<State>
{
    int[] agentGoalRows = new int[10];
    int[] agentGoalCols = new int[10];
    boolean[] agentInLevel = new boolean[10];
    int [][][] heatMap;
    int[][][] boxHeatMap;
    boolean[] boxInLevel = new boolean[26]; // support boxes from a-z

    public Heuristic(State initialState)
    {
        // Here's a chance to pre-process the static parts of the level.
        // heatMap for graph-search

        /*
        int rows = State.walls.length;
        int cols = State.walls[0].length;
        heatMap = new int[10][rows][cols];

        for (int i = 0; i < 10; i++) {
            agentGoalRows[i] = -1;
        }

        for (int r = 0; r < State.goals.length; r++) {
            for (int c = 0; c < State.goals[r].length; c++) {
                char goal = State.goals[r][c];
                if (goal >= '0' && goal <= '9') {
                    int id = goal - '0';
                    agentGoalRows[id] = r;
                    agentGoalCols[id] = c;
                    agentInLevel[id] = true;
                }
            }
        }

        for (int i = 0; i < 10; i++) {
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    heatMap[i][r][c] = Integer.MAX_VALUE;
                }
            }
        }

        for (int i = 0; i < 10; i++) {
            if (agentInLevel[i]) {
                int goalRow = agentGoalRows[i];
                int goalCol = agentGoalCols[i];

                ArrayDeque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[] {goalRow, goalCol, 0});
                heatMap[i][goalRow][goalCol] = 0;

                int [][] neighbours = {{1,0}, {-1,0}, {0,1}, {0,-1}};

                while (!queue.isEmpty()) {
                    int[] curr = queue.poll();
                    int row = curr[0];
                    int col = curr[1];
                    int dist = curr[2] + 1;

                    for (int[] neighbour : neighbours) {
                        int neighbourRow = row + neighbour[0];
                        int neighbourCol = col + neighbour[1];

                        // check if neighbours are out of bounds, or if a better step has been made, or if wall is present
                        if (neighbourRow >= 0 && neighbourRow < rows && neighbourCol >= 0 && neighbourCol < cols &&
                                !State.walls[neighbourRow][neighbourCol] && heatMap[i][neighbourRow][neighbourCol] > dist) {
                            heatMap[i][neighbourRow][neighbourCol] = dist;
                            queue.add(new int[] {neighbourRow, neighbourCol, dist});
                        }
                    }
                }




            }
        }


         */


        // BOX heat map preprocessing:


        int rows = State.walls.length;
        int cols = State.walls[0].length;

        boxHeatMap = new int[26][rows][cols];

        for (int i = 0; i < 26; i++) {
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    boxHeatMap[i][r][c] = 10000000;
                }
            }
        }

        ArrayDeque<int[]>[] boxQueues = new ArrayDeque[26];
        for (int i = 0; i < 26; i++) {
            boxQueues[i] = new ArrayDeque<>();
        }

        for (int r = 0; r < State.goals.length; r++) {
            for (int c = 0; c < State.goals[r].length; c++) {
                char goal = State.goals[r][c];
                if (goal >= 'A' && goal <= 'Z') {
                    int id = goal - 'A';
                    boxQueues[id].add(new int[] {r, c, 0});
                    boxHeatMap[id][r][c] = 0;
                    boxInLevel[id] = true;
                }
            }
        }

        int[][] neighbours = {{1,0}, {-1,0}, {0,1}, {0,-1}};

        for (int i = 0; i < 26; i++) {
            if (boxInLevel[i]) {
                ArrayDeque<int[]> queue = boxQueues[i];

                while (!queue.isEmpty()) {
                    int[] curr = queue.poll();
                    int row = curr[0];
                    int col = curr[1];
                    int dist = curr[2] + 1;

                    for (int[] neighbour : neighbours) {
                        int neighbourRow = row + neighbour[0];
                        int neighbourCol = col + neighbour[1];

                        if (neighbourRow >= 0 && neighbourRow < rows && neighbourCol >= 0 && neighbourCol < cols &&
                                !State.walls[neighbourRow][neighbourCol] && boxHeatMap[i][neighbourRow][neighbourCol] > dist) {

                            boxHeatMap[i][neighbourRow][neighbourCol] = dist;
                            queue.add(new int[] {neighbourRow, neighbourCol, dist});
                        }
                    }
                }
            }
        }



    }





    public int h(State s)

    {

        // **** Basic Goal count heuristic
        /*
        int count = 0;

        for (int row = 0; row < State.goals.length; row++) {
            for (int col = 0; col < State.goals[row].length; col++) {
                char goal = State.goals[row][col];

                if (goal >= '0' && goal <= '9') {
                    int agentID = goal - '0';
                    if (s.agentRows[agentID] != row || s.agentCols[agentID] != col) {
                        count++;
                    }
                    }
                }
        }
        return count;
        */

        int totalDistance = 0;

        // Manhattan distance
        /*
        for (int id = 0; id < 10; id++) {
            if (agentInLevel[id]) {
                int rowDist = Math.abs(s.agentRows[id] - agentGoalRows[id]);
                int colDist = Math.abs(s.agentCols[id] - agentGoalCols[id]);
                totalDistance += (rowDist + colDist);
            }
        }
        return totalDistance;
         */

        // Total distance heatmap
/*
        for (int i = 0; i < 10; i++) {
            if (agentInLevel[i]) {
                int d = heatMap[i][s.agentRows[i]][s.agentCols[i]];
                totalDistance += d;
            }
        }
        return totalDistance;

*/
        // *** HEATMAP FOR BOXES

        int rows = State.walls.length;
        int cols = State.walls[0].length;

        int W_BOX_TO_GOAL = 5;
        int W_AGENT_TO_BOX = 1;

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                char box = s.boxes[r][c];

                if (box >= 'A' && box <= 'Z') {
                    int boxID = box - 'A';

                    if (boxInLevel[boxID]) {

                        int distToGoal = boxHeatMap[boxID][r][c];

                        if (distToGoal < 10000000) {
                            totalDistance += (distToGoal * W_BOX_TO_GOAL);

                            int minAgentDist = 10000000;
                            for (int a = 0; a < s.agentRows.length; a++) {
                                if (State.agentColors[a] == State.boxColors[boxID]) {
                                    int distToAgent = Math.abs(s.agentRows[a] - r) + Math.abs(s.agentCols[a] - c);
                                    if (distToAgent < minAgentDist) {
                                        minAgentDist = distToAgent;
                                    }
                                }
                            }

                                totalDistance += (minAgentDist * W_AGENT_TO_BOX);
                        }
                    }
                }
            }
        }

        return totalDistance;

    }

    public abstract int f(State s);

    @Override
    public int compare(State s1, State s2)
    {
        return this.f(s1) - this.f(s2);
    }
}

class HeuristicAStar
        extends Heuristic
{
    public HeuristicAStar(State initialState)
    {
        super(initialState);
    }

    @Override
    public int f(State s)
    {
        return s.g() + this.h(s);
    }

    @Override
    public String toString()
    {
        return "A* evaluation";
    }
}

class HeuristicWeightedAStar
        extends Heuristic
{
    private int w;

    public HeuristicWeightedAStar(State initialState, int w)
    {
        super(initialState);
        this.w = w;
    }

    @Override
    public int f(State s)
    {
        return s.g() + this.w * this.h(s);
    }

    @Override
    public String toString()
    {
        return String.format("WA*(%d) evaluation", this.w);
    }
}

class HeuristicGreedy
        extends Heuristic
{
    public HeuristicGreedy(State initialState)
    {
        super(initialState);
    }

    @Override
    public int f(State s)
    {
        return this.h(s);
    }

    @Override
    public String toString()
    {
        return "greedy evaluation";
    }
}
