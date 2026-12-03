package neo.landscape.theory.apps.pseudoboolean.problems;

import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.util.Properties;

import neo.landscape.theory.apps.efficienthc.Solution;
import neo.landscape.theory.apps.pseudoboolean.PBSolution;
import neo.landscape.theory.apps.pseudoboolean.perturbations.EmbeddedLandscapeSubfunctionMaximizer;
import neo.landscape.theory.apps.pseudoboolean.perturbations.SolutionModifierAndSpy;
import neo.landscape.theory.apps.util.Seeds;

/**
 * NK-like landscape in which each subfunction can depend on a different number
 * of variables. Subfunction <code>sf</code> depends on the variables in
 * <code>masks[sf]</code> and is defined by a table of
 * <code>2^masks[sf].length</code> values. The index in the table is computed
 * taking <code>masks[sf][0]</code> as the least significant bit (same
 * convention as {@link NKLandscapes}).
 *
 * @author francis
 */
public class VariableNKLandscapes extends EmbeddedLandscape implements EmbeddedLandscapeSubfunctionMaximizer {

	public static final String N_STRING = "n";
	public static final String M_STRING = "m";
	public static final String K_MIN_STRING = "kmin";
	public static final String K_MAX_STRING = "kmax";
	public static final String Q_STRING = "q";

	protected double[][] subFunctions;
	protected int[] maxIndexInSubFunction;
	protected int q;

	/**
	 * Random generation of an instance. Properties:
	 * <ul>
	 * <li>n: number of variables</li>
	 * <li>m: number of subfunctions (optional, default n)</li>
	 * <li>kmin, kmax: each subfunction depends on a number of variables chosen
	 * uniformly at random in [kmin, kmax]</li>
	 * <li>q: if present, subfunction values are integers in [0, q-1];
	 * otherwise they are reals in [0,1)</li>
	 * </ul>
	 * Subfunction sf always contains variable sf mod n (so that all variables
	 * appear when m &ge; n); the rest of its variables are chosen at random.
	 */
	@Override
	public void setConfiguration(Properties prop) {
		n = Integer.parseInt(prop.getProperty(N_STRING));
		m = (prop.getProperty(M_STRING) != null) ? Integer.parseInt(prop.getProperty(M_STRING)) : n;
		int kmin = Integer.parseInt(prop.getProperty(K_MIN_STRING));
		int kmax = Integer.parseInt(prop.getProperty(K_MAX_STRING));
		if (kmin < 1 || kmin > kmax || kmax > n || kmax > 30) {
			throw new IllegalArgumentException("Invalid values: kmin=" + kmin + ", kmax=" + kmax + ", n=" + n);
		}
		q = (prop.getProperty(Q_STRING) != null) ? Integer.parseInt(prop.getProperty(Q_STRING)) : -1;

		int[][] newMasks = new int[m][];
		int[] aux = new int[n - 1];
		for (int sf = 0; sf < m; sf++) {
			int k = kmin + rnd.nextInt(kmax - kmin + 1);
			int first = sf % n;
			for (int i = 0; i < n - 1; i++) {
				aux[i] = (i < first) ? i : i + 1;
			}
			newMasks[sf] = new int[k];
			newMasks[sf][0] = first;
			for (int i = 0; i < k - 1; i++) {
				int r = i + rnd.nextInt(n - 1 - i);
				int v = aux[i];
				aux[i] = aux[r];
				aux[r] = v;
				newMasks[sf][i + 1] = aux[i];
			}
		}

		double[][] newSubFunctions = new double[m][];
		for (int sf = 0; sf < m; sf++) {
			newSubFunctions[sf] = new double[1 << newMasks[sf].length];
			for (int i = 0; i < newSubFunctions[sf].length; i++) {
				newSubFunctions[sf][i] = (q > 0) ? rnd.nextInt(q) : rnd.nextDouble();
			}
		}

		setInstance(n, newMasks, newSubFunctions);
	}

	/**
	 * Sets the instance data directly (used by parsers).
	 */
	public void setInstance(int n, int[][] masks, double[][] subFunctions) {
		if (masks.length != subFunctions.length) {
			throw new IllegalArgumentException("Number of masks and subfunctions differ");
		}
		for (int sf = 0; sf < masks.length; sf++) {
			if (subFunctions[sf].length != (1 << masks[sf].length)) {
				throw new IllegalArgumentException("Subfunction " + sf + " depends on " + masks[sf].length
						+ " variables and should have " + (1 << masks[sf].length) + " values, but it has "
						+ subFunctions[sf].length);
			}
			for (int var : masks[sf]) {
				if (var < 0 || var >= n) {
					throw new IllegalArgumentException("Variable " + var + " out of range in subfunction " + sf);
				}
			}
		}
		this.n = n;
		this.m = masks.length;
		this.masks = masks;
		this.subFunctions = subFunctions;
		this.appearsIn = null;
		this.interactions = null;
		this.maximumDegreeOfVIG = -1;
		this.sub = null;
		computeMaxIndices();
	}

	private void computeMaxIndices() {
		maxIndexInSubFunction = new int[m];
		for (int sf = 0; sf < m; sf++) {
			int maxIndex = 0;
			for (int i = 1; i < subFunctions[sf].length; i++) {
				if (subFunctions[sf][i] > subFunctions[sf][maxIndex]) {
					maxIndex = i;
				}
			}
			maxIndexInSubFunction[sf] = maxIndex;
		}
	}

	private void checkConfigured() {
		if (subFunctions == null) {
			throw new IllegalStateException("The landscape has not been configured");
		}
	}

	private int indexInSubfunction(int sf, PBSolution pbs) {
		int index = 0;
		for (int i = masks[sf].length - 1; i >= 0; i--) {
			index = (index << 1) + pbs.getBit(masks[sf][i]);
		}
		return index;
	}

	@Override
	public double evaluate(Solution sol) {
		checkConfigured();
		PBSolution pbs = (PBSolution) sol;
		double res = 0;
		for (int sf = 0; sf < m; sf++) {
			res += subFunctions[sf][indexInSubfunction(sf, pbs)];
		}
		return res;
	}

	@Override
	public BigDecimal evaluateArbitraryPrecision(Solution sol) {
		checkConfigured();
		PBSolution pbs = (PBSolution) sol;
		BigDecimal res = BigDecimal.ZERO;
		for (int sf = 0; sf < m; sf++) {
			res = res.add(new BigDecimal(subFunctions[sf][indexInSubfunction(sf, pbs)]));
		}
		return res;
	}

	@Override
	public double evaluateSubfunction(int sf, PBSolution pbs) {
		checkConfigured();
		int index = 0;
		for (int i = masks[sf].length - 1; i >= 0; i--) {
			index = (index << 1) + pbs.getBit(i);
		}
		return subFunctions[sf][index];
	}

	@Override
	public double evaluateSubfunction(int sf, int value) {
		checkConfigured();
		return subFunctions[sf][value];
	}

	@Override
	public void maximiceSubfunction(int subfunction, SolutionModifierAndSpy solutionModifier) {
		int index = (int) solutionModifier.getValuesForVariables(masks[subfunction]);
		int maxIndex = maxIndexInSubFunction[subfunction];
		if (index == maxIndex || subFunctions[subfunction][index] >= subFunctions[subfunction][maxIndex]) {
			return;
		}

		int difference = index ^ maxIndex;
		for (int variable : masks[subfunction]) {
			if ((difference & 1) == 1) {
				solutionModifier.flip(variable);
			}
			difference >>>= 1;
		}
	}

	public double[][] getSubFunctions() {
		return subFunctions;
	}

	public int getQ() {
		return q;
	}

	public int getMinK() {
		int min = Integer.MAX_VALUE;
		for (int[] mask : masks) {
			min = Math.min(min, mask.length);
		}
		return min;
	}

	public int getMaxK() {
		int max = 0;
		for (int[] mask : masks) {
			max = Math.max(max, mask.length);
		}
		return max;
	}

	/**
	 * Writes the instance in the format read by
	 * {@link neo.landscape.theory.apps.pseudoboolean.parsers.VariableNKLandscapesDimacsLikeReader}.
	 */
	public void writeTo(Writer wr) {
		PrintWriter pw = new PrintWriter(wr);

		pw.println("c NK-landscape instance with a variable number of variables per subfunction");
		pw.println("c Generated by " + getClass().getName());
		pw.println("c The next line contains N (number of variables) and M (number of subfunctions)");
		pw.println("p VNK " + n + " " + m);
		pw.println("c For each subfunction first it appears the mask in a line starting with 'm'");
		pw.println("c The mask is a list of k values with the indices of the variables in Big Endian order");
		pw.println("c (k can be different for each subfunction)");
		pw.println("c Following the mask the 2^k values of the subfunction are given in a line without prefix");
		pw.println("c Random seed: " + seed);

		for (int sf = 0; sf < m; sf++) {
			pw.print("m ");
			for (int j = masks[sf].length - 1; j >= 0; j--) {
				pw.print(masks[sf][j] + " ");
			}
			pw.println();

			for (int j = 0; j < subFunctions[sf].length; j++) {
				pw.print(subFunctions[sf][j] + " ");
			}
			pw.println();
		}
		pw.flush();
	}

	@Override
	public void writeInstance(Writer writer) {
		writeTo(writer);
	}

	public static void main(String[] args) throws Exception {
		if (args.length < 4) {
			System.err.println("Arguments: <N> <M> <kmin> <kmax> [<q>] [<seed>]");
			System.err.println("Each subfunction depends on k variables, with k chosen uniformly at random in [kmin, kmax]");
			System.err.println("Use <q>=- for real values in [0,1)");
			System.err.println("The instance is written in the standard output");
			return;
		}

		Properties prop = new Properties();
		prop.setProperty(N_STRING, args[0]);
		prop.setProperty(M_STRING, args[1]);
		prop.setProperty(K_MIN_STRING, args[2]);
		prop.setProperty(K_MAX_STRING, args[3]);
		if (args.length >= 5 && !args[4].equals("-")) {
			prop.setProperty(Q_STRING, args[4]);
		}
		long seed = (args.length >= 6) ? Long.parseLong(args[5]) : Seeds.getSeed();

		VariableNKLandscapes pbf = new VariableNKLandscapes();
		pbf.setSeed(seed);
		pbf.setConfiguration(prop);

		OutputStreamWriter writer = new OutputStreamWriter(System.out);
		pbf.writeTo(writer);
		writer.close();
	}
}
