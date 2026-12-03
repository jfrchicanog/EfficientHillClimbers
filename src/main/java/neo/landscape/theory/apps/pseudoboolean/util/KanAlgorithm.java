package neo.landscape.theory.apps.pseudoboolean.util;

import org.checkerframework.common.value.qual.IntRange;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.OptionalInt;
import java.util.stream.IntStream;

public class KanAlgorithm implements HypervolumeComputer{

    private record Point(double [] coordinates){}
    private Point [] points;
    private int sortedPoints [][];
    private int dimension;


    @Override
    public Number computeHypervolume(Collection<double[]> points, double[] referencePoint) {
        // Assuming referencepoint is 0
        initializeDataStructures(points);




        // Implementation for Kan Algorithm
        return null;
    }

    private void initializeDataStructures(Collection<double[]> points) {
        this.points = new Point[points.size()];
        int index = 0;
        for (double[] point : points) {
            this.points[index++] = new Point(point);
        }
        if (index > 0){
            dimension = this.points[0].coordinates().length;
            sortedPoints = new int[dimension][];
            for (int d=0; d<dimension; d++){
                sortedPoints[d] = IntStream.range(0,this.points.length).toArray();
                
            }


        }
    }
}
