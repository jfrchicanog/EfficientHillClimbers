package neo.landscape.theory.apps.pseudoboolean.experiments.mo;

import com.google.gson.Gson;
import neo.landscape.theory.apps.pseudoboolean.util.ParetoNonDominatedSet2DEfficient;
import neo.landscape.theory.apps.pseudoboolean.util.Permutation;
import neo.landscape.theory.apps.pseudoboolean.util.PermutationOperations;
import neo.landscape.theory.apps.util.Process;
import org.apache.commons.cli.*;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.*;

public class MoPX2DExhaustiveCombination implements Process {

    private enum Quadrant {II, IV}
    private record MoPX2DExhaustiveCombinationParameters(int components, int range, long seed){};
    private record Performance(long complexity, int efficientSolutions, int quadrantSwitches){};

    private static class PerformanceOutput {
        MoPX2DExhaustiveCombinationParameters parameters;
        long minComplexity;
        long maxComplexity;
        int efficientSolutions;
        List<Integer> optimalQuadrantChanges;
    }

    public static final String COMPONENTS = "components";
    public static final String RANGE = "range";
    public static final String SEED = "seed";

    private Options options;

    private double [] xs;
    private double [] ys;
    private Quadrant [] quadrants;
    private List<Performance> performances;


    @Override
    public String getDescription() {
        return "Experiment to analyze the optimal way to combine components in 2D problems";
    }

    @Override
    public String getID() {
        return "mopx2dcomb";
    }

    @Override
    public String getInvocationInfo() {
        HelpFormatter helpFormatter = new HelpFormatter();
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);

        helpFormatter.printUsage(printWriter, Integer.MAX_VALUE, getID(), getOptions());
        return stringWriter.toString();
    }

    private void generateRandomComponents(MoPX2DExhaustiveCombinationParameters params) {
        xs = new double[params.components];
        ys = new double[params.components];
        quadrants = new Quadrant[params.components];
        Random rnd = new Random(params.seed);
        for (int i = 0; i < params.components; i++) {

            xs[i] = rnd.nextInt(params.range-1)+1;
            ys[i] = rnd.nextInt(params.range-1)+1;
            if (rnd.nextBoolean()) {
                quadrants[i] = Quadrant.II;
                xs[i] = -xs[i];
            } else {
                quadrants[i] = Quadrant.IV;
                ys[i] = -ys[i];
            }
        }
    }

    @Override
    public void execute(String[] args) {
        if (args.length == 0) {
            HelpFormatter helpFormatter = new HelpFormatter();
            helpFormatter.printHelp(getID(), getOptions());
            return;
        }
        CommandLine commandLine = parseCommandLine(args);
        MoPX2DExhaustiveCombinationParameters params = readAndCheckParameters(commandLine);
        generateRandomComponents(params);

        performances = new ArrayList<>();
        PermutationOperations.williamsIterator(params.components, perm->{
            performances.add(complexity(perm));
        });
        OptionalLong min = OptionalLong.empty();
        OptionalLong max = OptionalLong.empty();
        OptionalInt solutions = OptionalInt.empty();
        List<Integer> optimalQuadrantChanges = new ArrayList<>();
        for (Performance performance : performances) {
            if (min.isEmpty() || performance.complexity < min.getAsLong()) {
                min = OptionalLong.of(performance.complexity);
                optimalQuadrantChanges.clear();
                optimalQuadrantChanges.add(performance.quadrantSwitches);
            } else if (min.getAsLong() == performance.complexity) {
                optimalQuadrantChanges.add(performance.quadrantSwitches);
            }

            if (max.isEmpty() || performance.complexity > max.getAsLong()) {
                max = OptionalLong.of(performance.complexity);
            }
            if (solutions.isEmpty()) {
                solutions = OptionalInt.of(performance.efficientSolutions);
            } else if (performance.efficientSolutions != solutions.getAsInt()) {
                throw new IllegalStateException("All permutations should have the same number of efficient solutions: "+params);
            }
        }

        PerformanceOutput output= new PerformanceOutput();
        output.parameters = params;
        output.minComplexity = min.getAsLong();
        output.maxComplexity = max.getAsLong();
        output.efficientSolutions = solutions.getAsInt();
        output.optimalQuadrantChanges = optimalQuadrantChanges;

        Gson gson = new Gson();
        System.out.println(gson.toJson(output));
    }

    private static boolean dominatesOrEqual(double p1x, double p1y, double p2x, double p2y) {
        return (p1x >= p2x) && (p1y >= p2y);
    }


    private Performance complexity(Permutation permutation) {
        ParetoNonDominatedSet2DEfficient source = new ParetoNonDominatedSet2DEfficient();
        ParetoNonDominatedSet2DEfficient target = new ParetoNonDominatedSet2DEfficient();

        double firstX = xs[permutation.getPermutation()[0]];
        double firstY = ys[permutation.getPermutation()[0]];
        source.add(firstX, firstY);
        if (!dominatesOrEqual(firstX, firstY, 0, 0)) {
            source.add(0,0);
        }
        double [] offset = new double[2];
        long result = 0L;
        int quadrantChanges = 0;
        for (int i = 1; i < permutation.getPermutation().length; i++) {
            if (quadrants[permutation.getPermutation()[i-1]] != quadrants[permutation.getPermutation()[i]]) {
                quadrantChanges++;
            }
            result += source.size();
            offset[0] = xs[permutation.getPermutation()[i]];
            offset[1] = ys[permutation.getPermutation()[i]];
            ParetoNonDominatedSet2DEfficient.combineWithOffsetedVersion(source, offset, target);
            source.clear();

            ParetoNonDominatedSet2DEfficient tmp = source;
            source = target;
            target = tmp;
        }
        return new Performance(result, source.size(), quadrantChanges);
    }

    private MoPX2DExhaustiveCombinationParameters readAndCheckParameters(CommandLine commandLine) {
        if (!commandLine.hasOption(COMPONENTS)) {
            throw new IllegalArgumentException(COMPONENTS + " must be specified");
        }
        if (!commandLine.hasOption(RANGE)) {
            throw new IllegalArgumentException(RANGE + " must be specified");
        }
        if (!commandLine.hasOption(SEED)) {
            throw new IllegalArgumentException(SEED + " must be specified");
        }
        int components = Integer.parseInt(commandLine.getOptionValue(COMPONENTS));
        if (components < 1) {
            throw new IllegalArgumentException(COMPONENTS + " must be at least 1");
        }
        int range = Integer.parseInt(commandLine.getOptionValue(RANGE));
        if (range < 1) {
            throw new IllegalArgumentException(RANGE + " must be at least 1");
        }

        long seed = Long.parseLong(commandLine.getOptionValue(SEED));

        return new MoPX2DExhaustiveCombinationParameters(components, range, seed);

    }


    private CommandLine parseCommandLine(String[] args) {
        try {
            CommandLineParser parser = new DefaultParser();
            return parser.parse(getOptions(), args);
        } catch (ParseException e) {
            throw new RuntimeException (e);
        }
    }


    private Options getOptions() {
        if (options == null) {
            options = prepareOptions();
        }
        return options;
    }

    private Options prepareOptions() {
        Options options = new Options();
        options.addOption(COMPONENTS, true, "number of components");
        options.addOption(RANGE, true, "range of integer values");
        options.addOption(SEED, true, "random seed");
        return options;
    }

}
