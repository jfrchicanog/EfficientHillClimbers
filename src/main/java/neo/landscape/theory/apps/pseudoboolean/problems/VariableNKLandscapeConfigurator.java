package neo.landscape.theory.apps.pseudoboolean.problems;

import java.io.FileReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.Properties;
import java.util.stream.Stream;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.Options;

import neo.landscape.theory.apps.pseudoboolean.parsers.VariableNKLandscapesDimacsLikeReader;

public class VariableNKLandscapeConfigurator implements EmbeddedLandscapeConfigurator {

	public static final String INSTANCE_ARGUMENT = "instance";
	public static final String N_ARGUMENT = "n";
	public static final String M_ARGUMENT = "m";
	public static final String K_MIN_ARGUMENT = "kmin";
	public static final String K_MAX_ARGUMENT = "kmax";
	public static final String Q_ARGUMENT = "q";
	public static final String PROBLEM_SEED_ARGUMENT = "pseed";

	@Override
	public void prepareOptionsForProblem(Options options) {
		options.addOption(INSTANCE_ARGUMENT, true, "file with the instance to load (optional)");
		options.addOption(N_ARGUMENT, true, "number of variables");
		options.addOption(M_ARGUMENT, true, "number of subfunctions (default n)");
		options.addOption(K_MIN_ARGUMENT, true, "minimum number of variables per subfunction");
		options.addOption(K_MAX_ARGUMENT, true, "maximum number of variables per subfunction");
		options.addOption(Q_ARGUMENT, true, "cardinality of subfunction domain ('-' for reals in [0,1))");
		options.addOption(PROBLEM_SEED_ARGUMENT, true, "random seed for generating the problem");
	}

	@Override
	public EmbeddedLandscape configureProblem(CommandLine commandLine, PrintStream ps) {
		Properties properties = new Properties();
		Stream.of(INSTANCE_ARGUMENT, N_ARGUMENT, M_ARGUMENT, K_MIN_ARGUMENT, K_MAX_ARGUMENT, Q_ARGUMENT,
				PROBLEM_SEED_ARGUMENT)
				.forEach(clave -> MAXSATConfigurator.moveProperty(commandLine, properties, clave));
		return configureProblem(properties, ps);
	}

	@Override
	public EmbeddedLandscape configureProblem(Properties properties, PrintStream ps) {
		VariableNKLandscapes pbf;
		if (properties.containsKey(INSTANCE_ARGUMENT)) {
			String instance = properties.getProperty(INSTANCE_ARGUMENT);
			try (FileReader reader = new FileReader(instance)) {
				pbf = new VariableNKLandscapesDimacsLikeReader().readInstance(reader);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
			if (ps != null) {
				ps.println("Instance: " + instance);
			}
		} else {
			pbf = new VariableNKLandscapes();
			Properties prop = new Properties();
			prop.setProperty(VariableNKLandscapes.N_STRING, properties.getProperty(N_ARGUMENT));
			prop.setProperty(VariableNKLandscapes.K_MIN_STRING, properties.getProperty(K_MIN_ARGUMENT));
			prop.setProperty(VariableNKLandscapes.K_MAX_STRING, properties.getProperty(K_MAX_ARGUMENT));
			if (properties.getProperty(M_ARGUMENT) != null) {
				prop.setProperty(VariableNKLandscapes.M_STRING, properties.getProperty(M_ARGUMENT));
			}
			String q = properties.getProperty(Q_ARGUMENT);
			if (q != null && !q.equals("-")) {
				prop.setProperty(VariableNKLandscapes.Q_STRING, q);
			}
			long problemSeed = Long.parseLong(properties.getProperty(PROBLEM_SEED_ARGUMENT));
			pbf.setSeed(problemSeed);
			pbf.setConfiguration(prop);

			if (ps != null) {
				ps.println("ProblemSeed: " + problemSeed);
				ps.println("Q: " + pbf.getQ());
			}
		}

		if (ps != null) {
			ps.println("N: " + pbf.getN());
			ps.println("M: " + pbf.getM());
			ps.println("Min k: " + pbf.getMinK());
			ps.println("Max k: " + pbf.getMaxK());
		}
		return pbf;
	}
}
