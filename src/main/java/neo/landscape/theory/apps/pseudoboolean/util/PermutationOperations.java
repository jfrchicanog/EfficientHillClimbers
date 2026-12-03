package neo.landscape.theory.apps.pseudoboolean.util;

import neo.landscape.theory.apps.util.TwoStatesISArrayImpl;
import neo.landscape.theory.apps.util.TwoStatesIntegerSet;

import java.util.function.Consumer;

public class PermutationOperations {

    public static int [] composition(int [] a, int[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("Permutations must have the same length");
        }
        int [] result = new int [a.length];
        for (int i=0; i < a.length; ++i) {
            result[i] = b[a[i]];
        }
        return result;
    }

    public static String cycleRepresentation(int [] permutation) {
        StringBuilder sb = new StringBuilder();
        TwoStatesIntegerSet set = new TwoStatesISArrayImpl(permutation.length);
        set.reset();
        while (set.hasMoreUnexplored()) {
            int position = set.getNextUnexplored();
            sb.append("(");
            sb.append(position);
            while (!set.isExplored(position)) {
                set.explored(position);
                position = permutation[position];
                if (!set.isExplored(position)) {
                    sb.append(" ");
                    sb.append(position);
                }
            }
            sb.append(")");
        }
        return sb.toString();
    }

    public static String cycleRepresentation(Permutation permutation) {
        return cycleRepresentation(permutation.getPermutation());
    }

    public static Permutation composition(Permutation ... permutations) {
        if (permutations.length == 0) {
            throw new IllegalArgumentException("At least one permutation is required");
        }
        Permutation result = permutations[0];
        for (int i=1; i < permutations.length; i++) {
            result = Permutation.of(composition(result.getPermutation(), permutations[i].getPermutation()));
        }
        return result;
    }


    public static void williamsIterator(int n, Consumer<Permutation> consumer) {
        Permutation transposition = Permutation.canonicalTransposition(n);
        Permutation fullCyclePermutation = Permutation.fullCyclePermutation(n);
        Permutation inverseFullCycle = invert(fullCyclePermutation);
        Permutation q = mirror(Permutation.identity(n));
        Permutation qsigma = composition(fullCyclePermutation, q);
        Permutation permutation = composition(transposition, qsigma);
        Permutation qtau = composition(transposition,q);

        while (!permutation.equals(qtau)) {
            consumer.accept(permutation);
            int r =findR(permutation);
            if (permutation.getPermutation()[0] == ((r+1) % (n-1)) &&
                !permutation.equals(qsigma)) {
                permutation = composition(transposition, permutation);
            } else {
                permutation = composition(inverseFullCycle, permutation);
            }
        }
        consumer.accept(permutation);
    }

    private static int findR(Permutation permutation) {
        int [] vals = permutation.getPermutation();
        int n = vals.length;
        for (int i=0; i < vals.length; i++) {
            if (vals[i] == n-1) {
                return vals[(i % (n-1))+1];
            }
        }
        throw new IllegalArgumentException("Invalid permutation");
    }

    public static Permutation invert(Permutation permutation) {
        int [] perm = permutation.getPermutation();
        int [] inverse = new int [perm.length];
        for (int i=0; i < perm.length; ++i) {
            inverse[perm[i]]=i;
        }
        return new Permutation(inverse);
    }

    public static Permutation mirror(Permutation permutation) {
        int [] perm = permutation.getPermutation();
        int [] mirror = new int [perm.length];
        for (int i=0; i < perm.length; ++i) {
            mirror[i]=perm[perm.length-i-1];
        }
        return new Permutation(mirror);
    }
}
