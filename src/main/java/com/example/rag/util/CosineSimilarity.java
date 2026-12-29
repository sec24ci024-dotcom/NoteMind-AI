package com.example.rag.util;

public final class CosineSimilarity {

    private CosineSimilarity() {
    }

    public static double calculate(float[] a, float[] b) {

        if (a == null || b == null) {
            throw new IllegalArgumentException(
                    "Vectors cannot be null");
        }

        if (a.length != b.length) {
            throw new IllegalArgumentException(
                    "Vectors must have equal dimensions");
        }

        if (a.length == 0) {
            throw new IllegalArgumentException(
                    "Vectors cannot be empty");
        }

        double dotProduct = 0.0;
        double magnitudeA = 0.0;
        double magnitudeB = 0.0;

        for (int i = 0; i < a.length; i++) {

            double x = a[i];
            double y = b[i];

            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException(
                        "Vector values must be finite");
            }

            dotProduct += x * y;

            magnitudeA += x * x;

            magnitudeB += y * y;
        }

        magnitudeA = Math.sqrt(magnitudeA);
        magnitudeB = Math.sqrt(magnitudeB);

        if (magnitudeA == 0.0 || magnitudeB == 0.0) {
            throw new IllegalArgumentException(
                    "Cosine similarity is undefined for zero vectors");
        }

        double similarity =
                dotProduct / (magnitudeA * magnitudeB);

        return Math.max(-1.0, Math.min(1.0, similarity));
    }
}