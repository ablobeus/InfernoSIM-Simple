// Starts the program: "java Main" opens the window, "java Main batch" writes the ten reports.
public class Main {
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("batch")) {
            Report.runBatch();
        } else {
            javafx.application.Application.launch(App.class, args);
        }
    }
}
