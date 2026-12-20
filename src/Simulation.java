import java.util.ArrayList;
import java.util.Random;

// One run of the wildfire. Phase 1 lets the fire burn; Phase 2 sends the firefighters from
// minute 4. Both phases with the same seed get the same map, weather and dice, so the only
// difference between them is the firefighting.
public class Simulation {
    public static final int SIZE = 30, MAX_MINUTES = 120, RESPONSE_MINUTE = 4, WATER = 30, CREDITS = 40;

    private final int phase, terrain;
    private final long seed;
    private final String stormMode;
    private final Forest forest;
    private final Weather weather;
    private final Dispatcher dispatcher; // null in Phase 1
    private final Random fireDice;
    private final ArrayList<String> history = new ArrayList<>(); // one line per minute
    private final ArrayList<String> log = new ArrayList<>(); // every dispatch decision
    private int minute, affected, newFlames, startRow, startCol;

    public Simulation(int phase, long seed, int terrain, String stormMode) {
        this.phase = phase;
        this.seed = seed;
        this.terrain = terrain;
        this.stormMode = stormMode;
        forest = new Forest(SIZE, SIZE, terrain, seed);
        Cell start = firstBurnable();
        if (start == null) {
            throw new IllegalArgumentException("This map has nothing to burn. Try another seed.");
        }
        start.ignite();
        affected = 1;
        startRow = start.getRow();
        startCol = start.getCol();
        weather = new Weather(seed, SIZE, SIZE, stormMode, startRow, startCol);
        dispatcher = phase == 2 ? new Dispatcher(forest, WATER, CREDITS) : null;
        fireDice = new Random(seed + 4); // fire dice
        record();
    }

    private Cell firstBurnable() { // the fire starts at the first plant in row order
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (forest.get(r, c).isBurnable()) {
                    return forest.get(r, c);
                }
            }
        }
        return null;
    }

    // Exactly one simulated minute: weather, drying, firefighting, then the fire spreads.
    public void step() {
        if (isFinished()) {
            return;
        }
        minute++;
        weather.next(minute);
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Plant p = forest.get(r, c).getPlant();
                if (p != null && p.getFuel() > 0) {
                    p.changeMoisture(weather.moistureChange());
                }
            }
        }
        ArrayList<Action> actions = new ArrayList<>();
        if (dispatcher != null && minute >= RESPONSE_MINUTE) {
            actions = dispatcher.allocate(forest, weather);
            for (String line : dispatcher.getLog()) {
                log.add(String.format("%4d  %s", minute, line));
            }
        }
        spread(actions);
        record();
    }

    private void spread(ArrayList<Action> actions) {
        double[][][] dice = new double[SIZE][SIZE][4]; // drawn every minute, used or not
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                for (int d = 0; d < 4; d++) {
                    dice[r][c][d] = fireDice.nextDouble();
                }
            }
        }
        boolean[][] safe = new boolean[SIZE][SIZE]; // cells put out this minute cannot catch again
        for (Action a : actions) {
            for (Cell cell : a.targets) {
                if (a.kind.equals("BREAK")) {
                    cell.clear();
                } else {
                    if (cell.getState() == Cell.BURNING) {
                        cell.extinguish();
                    }
                    safe[cell.getRow()][cell.getCol()] = true;
                }
            }
        }
        ArrayList<Cell> sources = new ArrayList<>();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (forest.get(r, c).getState() == Cell.BURNING) {
                    sources.add(forest.get(r, c));
                }
            }
        }
        boolean[][] catches = new boolean[SIZE][SIZE];
        for (Cell s : sources) { // each flame tries its four neighbours
            for (int d = 0; d < 4; d++) {
                int r = s.getRow() + Forest.DR[d], c = s.getCol() + Forest.DC[d];
                if (forest.inBounds(r, c) && forest.get(r, c).isBurnable() && !safe[r][c]
                        && dice[s.getRow()][s.getCol()][d] < chance(s, forest.get(r, c), d)) {
                    catches[r][c] = true;
                }
            }
        }
        for (Cell s : sources) {
            s.burn();
        }
        newFlames = 0;
        for (int r = 0; r < SIZE; r++) { // new flames all light together, so they spread next minute
            for (int c = 0; c < SIZE; c++) {
                if (catches[r][c]) {
                    affected += forest.get(r, c).isEverBurned() ? 0 : 1;
                    forest.get(r, c).ignite();
                    newFlames++;
                }
            }
        }
    }

    // Chance that fire jumps from s to its neighbour t in direction d:
    // plant chance x wind factor x slope factor, kept between 0 and 1.
    public double chance(Cell s, Cell t, int d) {
        double p = t.getPlant().ignitionChance() * weather.windFactor(s.getRow(), s.getCol(), Forest.DR[d], Forest.DC[d])
                * forest.slope(s, t);
        return Math.max(0, Math.min(1, p));
    }

    private void record() {
        history.add(String.format("%4d %4d %6d %8d %6d %7d  %s", minute, newFlames, getActive(), affected,
                forest.count(Cell.BURNED), forest.count(Cell.FIREBREAK), weather));
    }

    public boolean isFinished() {
        return getActive() == 0 || minute >= MAX_MINUTES;
    }

    public String stopReason() {
        return getActive() == 0 ? "OUT" : minute >= MAX_MINUTES ? "LIMIT" : "RUNNING";
    }

    public int getActive() {
        return forest.count(Cell.BURNING);
    }

    public int getAffected() {
        return affected;
    }

    public int getMinute() {
        return minute;
    }

    public int getPhase() {
        return phase;
    }

    public Forest getForest() {
        return forest;
    }

    public Weather getWeather() {
        return weather;
    }

    public Dispatcher getDispatcher() {
        return dispatcher;
    }

    public ArrayList<String> getHistory() {
        return history;
    }

    public ArrayList<String> getLog() {
        return log;
    }

    public String settings() {
        return "seed " + seed + "  terrain " + Forest.TERRAINS[terrain] + "  storm " + stormMode + "  phase " + phase
                + "  fire starts at (" + startRow + "," + startCol + ")";
    }
}
