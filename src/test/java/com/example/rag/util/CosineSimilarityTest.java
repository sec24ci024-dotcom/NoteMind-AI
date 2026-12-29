package com.example.rag.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class CosineSimilarityTest {

    @Test
    void identicalVectors() {

        float[] a = {1, 2, 3};
        float[] b = {1, 2, 3};

        double result =
                CosineSimilarity.calculate(a, b);

        assertEquals(1.0, result, 0.0001);
    }

    @Test
    void perpendicularVectors() {

        float[] a = {1, 0};
        float[] b = {0, 1};

        double result =
                CosineSimilarity.calculate(a, b);

        assertEquals(0.0, result, 0.0001);
    }

    @Test
    void oppositeVectors() {

        float[] a = {1, 2};
        float[] b = {-1, -2};

        double result =
                CosineSimilarity.calculate(a, b);

        assertEquals(-1.0, result, 0.0001);
    }

    @Test
    void similarVectors() {

        float[] a = {1, 2, 3};
        float[] b = {2, 3, 4};

        double result =
                CosineSimilarity.calculate(a, b);

        assertEquals(0.992583, result, 0.0001);
    }

    @Test
    void differentDimensions() {

        float[] a = {1, 2, 3};
        float[] b = {1, 2};

        assertThrows(
                IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b)
        );
    }

    @Test
    void zeroVector() {

        float[] a = {0, 0, 0};
        float[] b = {1, 2, 3};

        assertThrows(
                IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b)
        );
    }
}