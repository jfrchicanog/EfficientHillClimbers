package neo.landscape.theory.apps.pseudoboolean.util;

import java.util.Collection;

public interface HypervolumeComputer {
    Number computeHypervolume(Collection<double[]> points, double [] referencePoint);
}
