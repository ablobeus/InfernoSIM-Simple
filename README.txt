InfernoSIM Simple
=================

A wildfire simulator in plain Java. It is a short, simple version of InfernoSIM that uses only
what chapters 1 to 18 of Liang's "Introduction to Java Programming" teach: classes, inheritance,
abstract classes, an interface, arrays, ArrayList, exceptions, text files, and JavaFX (shapes,
buttons, a Timeline). No annotations, no records, no enums, no maps or sets.

Phase 1 lets the fire burn. Phase 2 sends five firefighting units from minute 4. Both phases with
the same seed get the same map, weather and dice, so the difference between them is the firefighting.


Files (src/)
------------
Main          starts the window, or the ten reports with "batch"
App           the JavaFX window
Simulation    one run: one minute = weather, drying, firefighting, then the fire spreads
Forest, Cell  the 30 by 30 map: soil, rock, water, height and plants
Plant         abstract plant; Grass, Shrub, Pine and Oak set the chance of burning and the fuel
Weather       temperature, humidity, rain, wind and the tornado
Firefighter   interface: one proposed action per minute
Unit          abstract unit with a water tank and a timed refill
WaterCrew, FirebreakCrew, Volunteer   ground crews that walk (breadth-first search)
Aircraft      abstract water bomber with flight time from an airbase
Helicopter, AirTanker                 the two aircraft
Action        one job: MOVE, FLY, REFILL, WATER, DROP or BREAK
Dispatcher    checks every action and is the only class that spends water and credits
Report        runs the ten paired comparisons and writes reports/run_01.txt to run_10.txt


How to run
----------
Put the JavaFX 21 jars (javafx-base, javafx-controls, javafx-graphics) in lib/, then:

  javac --module-path lib --add-modules javafx.controls -d out src/*.java
  java --module-path lib --add-modules javafx.controls -cp out Main
  java -cp out Main batch


Results of the ten comparisons
------------------------------
file         seed terrain    storm      A      B  reduction
run_01.txt    101 PLAINS     OFF       13      5      61.5%
run_02.txt    102 HILLS      AUTO      33      5      84.8%
run_03.txt    103 MOUNTAINS  AUTO      50      8      84.0%
run_04.txt    104 PLAINS     OFF       42     38       9.5%
run_05.txt    105 HILLS      AUTO       2      2       0.0%
run_06.txt    106 MOUNTAINS  OFF        3      3       0.0%
run_07.txt    107 PLAINS     AUTO     741     63      91.5%
run_08.txt    108 HILLS      AUTO     230      6      97.4%
run_09.txt    109 MOUNTAINS  OFF        1      1       0.0%
run_10.txt    110 PLAINS     TEST     685     16      97.7%
Improved 7 of 10.  Mean reduction 52.6%.

A = cells affected without firefighters, B = with firefighters.
