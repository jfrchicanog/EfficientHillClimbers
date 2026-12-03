package neo.landscape.theory.apps.pseudoboolean.util;

import java.util.Arrays;

public class Permutation {
    private final int[] permutation;
    public Permutation(int[] permutation) {
        this.permutation = permutation.clone();
    }

    public static Permutation of (int ... permutation) {
    	return new Permutation(permutation);
    }

    public static Permutation identity(int n) {
        int [] permutation = new int [n];
        for (int i=0; i < n; ++i) {
        	permutation[i]=i;
        }
        return new Permutation(permutation);
    }

    public static Permutation canonicalTransposition(int n) {
        int [] permutation = new int [n];
        permutation[0]=1;
        permutation[1]=0;
        for (int i=2; i < n; ++i) {
            permutation[i]=i;
        }
        return new Permutation(permutation);
    }

    public static Permutation fullCyclePermutation(int n) {
        int [] permutation = new int [n];
        for (int i=0; i < n-1; ++i) {
            permutation[i]=i+1;
        }
        permutation[n-1] = 0;
        return new Permutation(permutation);
    }

    public static Permutation transposition (int n, int k) {
        if (k < 1 || k > n-1) {
            throw new IllegalArgumentException("Invalid transposition index");
        }
    	int [] permutation = new int [n];
        for (int i=0; i < n; ++i) {
            permutation[i]=i;
        }
        permutation[k-1]=k;
        permutation[k]=k-1;
    	return new Permutation(permutation);
    }

    public static Permutation swap(int n, int i, int j) {
        if (i < 0 || i >= n || j < 0 || j >= n) {
            throw new IllegalArgumentException("Invalid swap indexes");
        }
        int [] permutation = new int [n];
        for (int l=0; l < n; ++l) {
            permutation[l]=l;
        }
        permutation[i]=j;
        permutation[j]=i;
        return new Permutation(permutation);
    }

    public int[] getPermutation() {
        return permutation.clone();
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Permutation that = (Permutation) o;
        return Arrays.equals(permutation, that.permutation);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(permutation);
    }

    @Override
    public String toString() {
        return Arrays.toString(permutation);
    }

    public String toStringPlusOne() {
        int [] print = new int [permutation.length];
        for (int i=0; i < permutation.length; i++) {
            print[i]=permutation[i]+1;
        }
        return Arrays.toString(print);

    }
}
