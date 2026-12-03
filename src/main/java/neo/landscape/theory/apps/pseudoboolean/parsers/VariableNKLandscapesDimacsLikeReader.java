package neo.landscape.theory.apps.pseudoboolean.parsers;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

import neo.landscape.theory.apps.pseudoboolean.problems.VariableNKLandscapes;

/**
 * Reads NK-like instances in which each subfunction can depend on a different
 * number of variables. Format:
 *
 * <pre>
 * c comment lines start with 'c'
 * p VNK &lt;n&gt; &lt;m&gt;
 * m v_{k-1} ... v_1 v_0          (mask of subfunction 0, Big Endian; k may vary)
 * f(0) f(1) ... f(2^k-1)         (values of subfunction 0)
 * m ...                          (and so on for the m subfunctions)
 * </pre>
 *
 * The header <code>p NK &lt;n&gt; &lt;K&gt;</code> of the classical NK format
 * is also accepted (then m=n), so instances written by
 * {@link neo.landscape.theory.apps.pseudoboolean.problems.NKLandscapes} can be
 * read too. Empty lines are ignored.
 */
public class VariableNKLandscapesDimacsLikeReader implements ProblemInstanceReader<VariableNKLandscapes> {

	private Scanner scanner;

	@Override
	public VariableNKLandscapes readInstance(Readable input) {
		scanner = new Scanner(input);
		try {
			return parseInstance();
		} finally {
			scanner.close();
		}
	}

	private String nextSignificantLine() {
		while (scanner.hasNextLine()) {
			String line = scanner.nextLine().trim();
			if (!line.isEmpty() && !line.startsWith("c")) {
				return line;
			}
		}
		throw new IllegalArgumentException("Unexpected end of input");
	}

	private VariableNKLandscapes parseInstance() {
		String line = nextSignificantLine();
		String[] tokens = line.split("\\s+");
		if (tokens.length != 4 || !tokens[0].equals("p") || !(tokens[1].equals("VNK") || tokens[1].equals("NK"))) {
			throw new IllegalArgumentException(
					"Wrong format: expecting 'p VNK <n> <m>' or 'p NK <n> <K>' and found: " + line);
		}
		int n = Integer.parseInt(tokens[2]);
		int m = tokens[1].equals("VNK") ? Integer.parseInt(tokens[3]) : n;

		int[][] masks = new int[m][];
		double[][] subFunctions = new double[m][];
		for (int sf = 0; sf < m; sf++) {
			masks[sf] = parseMask(sf, nextSignificantLine());
			subFunctions[sf] = parseValues(sf, 1 << masks[sf].length, nextSignificantLine());
		}

		VariableNKLandscapes instance = new VariableNKLandscapes();
		instance.setInstance(n, masks, subFunctions);
		return instance;
	}

	private int[] parseMask(int sf, String line) {
		if (!line.startsWith("m")) {
			throw new IllegalArgumentException(
					"Expecting mask of subfunction " + sf + " (line starting with 'm') and found: " + line);
		}
		List<Integer> variables = new ArrayList<>();
		try (Scanner scan = new Scanner(line.substring(1))) {
			while (scan.hasNextInt()) {
				variables.add(scan.nextInt());
			}
		}
		if (variables.isEmpty() || variables.size() > 30) {
			throw new IllegalArgumentException("Invalid number of variables in subfunction " + sf + ": " + line);
		}
		int k = variables.size();
		int[] mask = new int[k];
		// Big Endian in the file: the last value is the least significant bit
		for (int i = 0; i < k; i++) {
			mask[k - 1 - i] = variables.get(i);
		}
		return mask;
	}

	private double[] parseValues(int sf, int size, String line) {
		double[] values = new double[size];
		try (Scanner scan = new Scanner(line)) {
			scan.useLocale(Locale.US);
			for (int i = 0; i < size; i++) {
				if (!scan.hasNextDouble()) {
					throw new IllegalArgumentException(
							"Subfunction " + sf + " should have " + size + " values, but found: " + line);
				}
				values[i] = scan.nextDouble();
			}
			if (scan.hasNext()) {
				throw new IllegalArgumentException(
						"Subfunction " + sf + " should have " + size + " values, but found more: " + line);
			}
		}
		return values;
	}
}
