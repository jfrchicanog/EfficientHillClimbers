package neo.landscape.theory.apps.pseudoboolean.problems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashSet;
import java.util.Properties;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import neo.landscape.theory.apps.pseudoboolean.PBSolution;
import neo.landscape.theory.apps.pseudoboolean.parsers.VariableNKLandscapesDimacsLikeReader;
import neo.landscape.theory.apps.pseudoboolean.perturbations.SolutionModifierAndSpy;

class VariableNKLandscapesTest {

	private VariableNKLandscapes generate(int n, int m, int kmin, int kmax, String q, long seed) {
		Properties prop = new Properties();
		prop.setProperty(VariableNKLandscapes.N_STRING, "" + n);
		prop.setProperty(VariableNKLandscapes.M_STRING, "" + m);
		prop.setProperty(VariableNKLandscapes.K_MIN_STRING, "" + kmin);
		prop.setProperty(VariableNKLandscapes.K_MAX_STRING, "" + kmax);
		if (q != null) {
			prop.setProperty(VariableNKLandscapes.Q_STRING, q);
		}
		VariableNKLandscapes pbf = new VariableNKLandscapes();
		pbf.setSeed(seed);
		pbf.setConfiguration(prop);
		return pbf;
	}

	private PBSolution randomSolution(int n, Random rnd) {
		PBSolution sol = new PBSolution(n);
		for (int i = 0; i < n; i++) {
			sol.setBit(i, rnd.nextInt(2));
		}
		return sol;
	}

	@Test
	public void testGeneratedStructure() {
		int n = 50;
		for (long seed = 0; seed < 50; seed++) {
			VariableNKLandscapes pbf = generate(n, n, 3, 4, "100", seed);
			assertEquals(n, pbf.getM());
			Set<Integer> sizes = new HashSet<>();
			boolean[] appears = new boolean[n];
			for (int sf = 0; sf < pbf.getM(); sf++) {
				int[] mask = pbf.getMasks()[sf];
				assertTrue(mask.length >= 3 && mask.length <= 4);
				sizes.add(mask.length);
				assertEquals(sf % n, mask[0]);
				Set<Integer> distinct = new HashSet<>();
				for (int v : mask) {
					assertTrue(v >= 0 && v < n);
					distinct.add(v);
					appears[v] = true;
				}
				assertEquals(mask.length, distinct.size());
				assertEquals(1 << mask.length, pbf.getSubFunctions()[sf].length);
				for (double value : pbf.getSubFunctions()[sf]) {
					assertTrue(value >= 0 && value < 100 && value == Math.floor(value));
				}
			}
			assertEquals(2, sizes.size());
			for (boolean a : appears) {
				assertTrue(a);
			}
		}
	}

	@Test
	public void testMaximumDegreeOfVIG() {
		String instance = "p VNK 6 2\n"
				+ "m 3 2 1 0\n"
				+ "0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0\n"
				+ "m 5 4 0\n"
				+ "0 0 0 0 0 0 0 0\n";
		VariableNKLandscapes pbf = new VariableNKLandscapesDimacsLikeReader().readInstance(new StringReader(instance));
		// Variable 0 interacts with 1, 2, 3, 4 and 5
		assertEquals(5, pbf.getMaximumDegreeOfVIG());

		VariableNKLandscapes generated = generate(50, 50, 3, 4, null, 9);
		int max = 0;
		for (int[] neighbours : generated.getInteractions()) {
			max = Math.max(max, neighbours.length);
		}
		assertEquals(max, generated.getMaximumDegreeOfVIG());
	}

	@Test
	public void testEvaluateMatchesSumOfSubfunctions() {
		Random rnd = new Random(1);
		VariableNKLandscapes pbf = generate(30, 45, 2, 5, null, 7);
		for (int t = 0; t < 100; t++) {
			PBSolution sol = randomSolution(30, rnd);
			double sum = 0;
			for (int sf = 0; sf < pbf.getM(); sf++) {
				sum += pbf.evaluateSubFunctionFromCompleteSolution(sf, sol);
			}
			assertEquals(sum, pbf.evaluate(sol), 1e-9);
			assertEquals(pbf.evaluate(sol), pbf.evaluateArbitraryPrecision(sol).doubleValue(), 1e-9);
		}
	}

	@Test
	public void testWriteAndReadRoundTrip() {
		Random rnd = new Random(2);
		VariableNKLandscapes original = generate(40, 40, 3, 4, null, 3);
		StringWriter writer = new StringWriter();
		original.writeTo(writer);

		VariableNKLandscapes read = new VariableNKLandscapesDimacsLikeReader()
				.readInstance(new StringReader(writer.toString()));
		assertEquals(original.getN(), read.getN());
		assertEquals(original.getM(), read.getM());
		for (int sf = 0; sf < original.getM(); sf++) {
			assertEquals(original.getMaskLength(sf), read.getMaskLength(sf));
		}
		for (int t = 0; t < 100; t++) {
			PBSolution sol = randomSolution(40, rnd);
			assertEquals(original.evaluate(sol), read.evaluate(sol), 0.0);
		}
	}

	@Test
	public void testReadClassicalNKFormat() {
		Random rnd = new Random(3);
		Properties prop = new Properties();
		prop.setProperty(NKLandscapes.N_STRING, "30");
		prop.setProperty(NKLandscapes.K_STRING, "3");
		NKLandscapes nk = new NKLandscapes();
		nk.setSeed(5);
		nk.setConfiguration(prop);
		StringWriter writer = new StringWriter();
		nk.writeTo(writer);

		VariableNKLandscapes read = new VariableNKLandscapesDimacsLikeReader()
				.readInstance(new StringReader(writer.toString()));
		for (int t = 0; t < 100; t++) {
			PBSolution sol = randomSolution(30, rnd);
			assertEquals(nk.evaluate(sol), read.evaluate(sol), 0.0);
		}
	}

	@Test
	public void testHandWrittenInstance() {
		String instance = "c example\n"
				+ "p VNK 3 2\n"
				+ "m 1 0\n"            // f0(x1,x0): index = 2*x1 + x0
				+ "0 1 2 3\n"
				+ "c comment between subfunctions\n"
				+ "m 2 1 0\n"          // f1(x2,x1,x0): index = 4*x2 + 2*x1 + x0
				+ "10 20 30 40 50 60 70 80\n";
		VariableNKLandscapes pbf = new VariableNKLandscapesDimacsLikeReader().readInstance(new StringReader(instance));
		assertEquals(2, pbf.getMinK());
		assertEquals(3, pbf.getMaxK());
		for (int x = 0; x < 8; x++) {
			PBSolution sol = new PBSolution(3);
			for (int i = 0; i < 3; i++) {
				sol.setBit(i, (x >>> i) & 1);
			}
			assertEquals(pbfValue(sol), pbf.evaluate(sol), 0.0);
		}
	}

	private double pbfValue(PBSolution sol) {
		int x0 = sol.getBit(0), x1 = sol.getBit(1), x2 = sol.getBit(2);
		double[] f0 = { 0, 1, 2, 3 };
		double[] f1 = { 10, 20, 30, 40, 50, 60, 70, 80 };
		return f0[2 * x1 + x0] + f1[4 * x2 + 2 * x1 + x0];
	}

	@Test
	public void testMaximiceSubfunction() {
		Random rnd = new Random(4);
		VariableNKLandscapes pbf = generate(20, 20, 2, 5, null, 11);
		for (int t = 0; t < 50; t++) {
			PBSolution sol = randomSolution(20, rnd);
			for (int sf = 0; sf < pbf.getM(); sf++) {
				SolutionModifierAndSpy spy = new SolutionModifierAndSpy() {
					@Override
					public void flip(int var) {
						sol.flipBit(var);
					}

					@Override
					public long getValuesForVariables(int... variables) {
						long value = 0;
						for (int i = variables.length - 1; i >= 0; i--) {
							value = (value << 1) + sol.getBit(variables[i]);
						}
						return value;
					}
				};
				pbf.maximiceSubfunction(sf, spy);
				double max = Double.NEGATIVE_INFINITY;
				for (double v : pbf.getSubFunctions()[sf]) {
					max = Math.max(max, v);
				}
				assertEquals(max, pbf.evaluateSubFunctionFromCompleteSolution(sf, sol), 0.0);
			}
		}
	}
}
