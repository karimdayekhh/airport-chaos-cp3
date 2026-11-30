import java.util.ArrayList;
import java.util.List;

public class MatrixMult {
    public static int CUTOFF = 32;

    public static List<String> airports(List<Flight> flights) {
        List<String> codes = new ArrayList<>();
        for (Flight f : flights) {
            if (!codes.contains(f.origin)) {
                codes.add(f.origin);
            }
            if (!codes.contains(f.dest)) {
                codes.add(f.dest);
            }
        }
        return Sorting.radixSort(codes, s -> s, false);
    }

    public static long[][] buildMatrix(List<Flight> flights, List<String> codes) {
        int n = codes.size();
        long[][] a = new long[n][n];
        for (Flight f : flights) {
            a[codes.indexOf(f.origin)][codes.indexOf(f.dest)]++;
        }
        return a;
    }

    public static long[][] classical(long[][] a, long[][] b) {
        int n = a.length;
        long[][] c = new long[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                for (int k = 0; k < n; k++) {
                    c[i][j] += a[i][k] * b[k][j];
                }
            }
        }
        return c;
    }

    public static long[][] strassen(long[][] a, long[][] b) {
        int n = a.length;
        int size = 1;
        while (size < n) {
            size *= 2;
        }
        long[][] pa = new long[size][size];
        long[][] pb = new long[size][size];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                pa[i][j] = a[i][j];
                pb[i][j] = b[i][j];
            }
        }
        long[][] pc = multiply(pa, pb);
        long[][] c = new long[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                c[i][j] = pc[i][j];
            }
        }
        return c;
    }

    private static long[][] multiply(long[][] a, long[][] b) {
        int n = a.length;
        if (n <= CUTOFF) {
            return classical(a, b);
        }
        int h = n / 2;
        long[][] a11 = part(a, 0, 0), a12 = part(a, 0, h), a21 = part(a, h, 0), a22 = part(a, h, h);
        long[][] b11 = part(b, 0, 0), b12 = part(b, 0, h), b21 = part(b, h, 0), b22 = part(b, h, h);
        long[][] m1 = multiply(add(a11, a22), add(b11, b22));
        long[][] m2 = multiply(add(a21, a22), b11);
        long[][] m3 = multiply(a11, sub(b12, b22));
        long[][] m4 = multiply(a22, sub(b21, b11));
        long[][] m5 = multiply(add(a11, a12), b22);
        long[][] m6 = multiply(sub(a21, a11), add(b11, b12));
        long[][] m7 = multiply(sub(a12, a22), add(b21, b22));
        long[][] c = new long[n][n];
        for (int i = 0; i < h; i++) {
            for (int j = 0; j < h; j++) {
                c[i][j] = m1[i][j] + m4[i][j] - m5[i][j] + m7[i][j];
                c[i][j + h] = m3[i][j] + m5[i][j];
                c[i + h][j] = m2[i][j] + m4[i][j];
                c[i + h][j + h] = m1[i][j] - m2[i][j] + m3[i][j] + m6[i][j];
            }
        }
        return c;
    }

    private static long[][] part(long[][] m, int row, int col) {
        int h = m.length / 2;
        long[][] p = new long[h][h];
        for (int i = 0; i < h; i++) {
            for (int j = 0; j < h; j++) {
                p[i][j] = m[row + i][col + j];
            }
        }
        return p;
    }

    private static long[][] add(long[][] a, long[][] b) {
        int n = a.length;
        long[][] c = new long[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                c[i][j] = a[i][j] + b[i][j];
            }
        }
        return c;
    }

    private static long[][] sub(long[][] a, long[][] b) {
        int n = a.length;
        long[][] c = new long[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                c[i][j] = a[i][j] - b[i][j];
            }
        }
        return c;
    }

    public static boolean same(long[][] a, long[][] b) {
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < a.length; j++) {
                if (a[i][j] != b[i][j]) {
                    return false;
                }
            }
        }
        return true;
    }
}
