import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;

// Runs the ten paired comparisons (Phase 1 vs Phase 2, same seed) and writes one text file per pair.
public class Report {
    private static final String LINE = "========================================================================";
    private static final long[] SEEDS = {101, 102, 103, 104, 105, 106, 107, 108, 109, 110};
    private static final int[] TERRAIN = {0, 1, 2, 0, 1, 2, 0, 1, 2, 0}; // PLAINS, HILLS, MOUNTAINS
    private static final String[] STORM = {"OFF", "AUTO", "AUTO", "OFF", "AUTO", "OFF", "AUTO", "AUTO", "OFF", "TEST"};

    public static void runBatch() {
        new File("reports").mkdirs();
        System.out.printf("%-11s %5s %-10s %-5s %6s %6s %10s%n", "file", "seed", "terrain", "storm", "A", "B", "reduction");
        double sum = 0;
        int valid = 0, improved = 0;
        for (int i = 0; i < SEEDS.length; i++) {
            Simulation p1 = finish(new Simulation(1, SEEDS[i], TERRAIN[i], STORM[i]));
            Simulation p2 = finish(new Simulation(2, SEEDS[i], TERRAIN[i], STORM[i]));
            String file = String.format("run_%02d.txt", i + 1);
            save("reports/" + file, p1, p2);
            int a = p1.getAffected(), b = p2.getAffected();
            if (a > 0) {
                sum += reduction(a, b);
                valid++;
            }
            improved += b < a ? 1 : 0;
            System.out.printf("%-11s %5d %-10s %-5s %6d %6d %9.1f%%%n", file, SEEDS[i], Forest.TERRAINS[TERRAIN[i]],
                    STORM[i], a, b, reduction(a, b));
        }
        System.out.printf("Saved 10 files in reports/.  Improved %d of 10.  Mean reduction %.1f%%.%n", improved,
                sum / valid);
    }

    private static Simulation finish(Simulation sim) {
        while (!sim.isFinished()) {
            sim.step();
        }
        return sim;
    }

    public static double reduction(int a, int b) { // percent of the Phase 1 damage saved
        return 100.0 * (a - b) / a;
    }

    public static void save(String fileName, Simulation p1, Simulation p2) {
        try (PrintWriter out = new PrintWriter(fileName)) {
            out.println("InfernoSIM report  (1 step = 1 minute)");
            for (Simulation sim : new Simulation[] {p1, p2}) {
                out.println(LINE);
                out.println(sim.settings());
                out.println("step  new active affected burned cleared  weather");
                for (String line : sim.getHistory()) {
                    out.println(line);
                }
                if (sim.getPhase() == 2) {
                    out.println("DECISIONS");
                    for (String line : sim.getLog()) {
                        out.println(line);
                    }
                }
                out.println("stop " + sim.stopReason() + " after " + sim.getMinute() + " minutes");
            }
            out.println(LINE);
            out.printf("A = %d, B = %d, reduction %.1f%%%n", p1.getAffected(), p2.getAffected(),
                    reduction(p1.getAffected(), p2.getAffected()));
        } catch (FileNotFoundException ex) {
            System.out.println("Could not write " + fileName);
        }
    }
}
