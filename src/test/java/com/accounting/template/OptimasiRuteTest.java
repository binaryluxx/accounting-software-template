package com.accounting.template;

import com.accounting.template.service.EstimasiJarakService;
import com.accounting.template.service.OptimasiRuteService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Uji urutan rute: hasil heuristik (NN + 2-opt + Or-opt, multi-start) harus
 * mendekati optimum brute-force pada matriks kecil, termasuk matriks asimetris
 * (jarak jalan satu arah) dan pasangan tak terjangkau (penalti, bukan 0).
 */
class OptimasiRuteTest {

    @Test
    void mendekatiOptimalSimetris() throws Exception {
        for (long seed = 1; seed <= 20; seed++) {
            double[][] matriks = matriksKlaster(seed, 8, false);
            double optimal = bruteForce(matriks);
            double hasil = totalJarak(optimalkan(matriks), matriks);
            assertTrue(hasil <= optimal * 1.02 + 1e-6,
                "seed " + seed + ": hasil " + hasil + " vs optimal " + optimal);
        }
    }

    @Test
    void mendekatiOptimalAsimetris() throws Exception {
        for (long seed = 1; seed <= 20; seed++) {
            double[][] matriks = matriksKlaster(seed, 8, true);
            double optimal = bruteForce(matriks);
            double hasil = totalJarak(optimalkan(matriks), matriks);
            assertTrue(hasil <= optimal * 1.05 + 1e-6,
                "seed " + seed + ": hasil " + hasil + " vs optimal " + optimal);
        }
    }

    @Test
    void semuaTitikIkutTerurut() throws Exception {
        double[][] matriks = matriksKlaster(7, 12, true);
        List<Integer> urutan = optimalkan(matriks);
        assertEquals(11, urutan.size());
        for (int i = 1; i <= 11; i++) {
            assertTrue(urutan.contains(i), "titik " + i + " hilang");
        }
    }

    @Test
    void titikTakTerjangkauTetapIkutDenganPenalti() throws Exception {
        double[][] matriks = matriksKlaster(3, 6, false);
        for (int i = 0; i < matriks.length; i++) {
            if (i != 4) {
                matriks[i][4] = EstimasiJarakService.PENALTI_JARAK;
                matriks[4][i] = EstimasiJarakService.PENALTI_JARAK;
            }
        }
        matriks[4][4] = 0;
        List<Integer> urutan = optimalkan(matriks);
        assertEquals(5, urutan.size());
    }

    private static List<Integer> optimalkan(double[][] matriks) throws Exception {
        OptimasiRuteService service = new OptimasiRuteService();
        Method metode = OptimasiRuteService.class.getDeclaredMethod("optimalkanUrutan", double[][].class);
        metode.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<Integer> hasil = (List<Integer>) metode.invoke(service, (Object) matriks);
        return hasil;
    }

    /** Titik tersebar dalam 3 klaster agar nearest-neighbor greedy mudah salah urutan. */
    private static double[][] matriksKlaster(long seed, int n, boolean asimetris) {
        Random random = new Random(seed);
        double[][] titik = new double[n][2];
        for (int i = 1; i < n; i++) {
            int klaster = i % 3;
            titik[i][0] = klaster * 0.05 + random.nextDouble() * 0.012;
            titik[i][1] = klaster * 0.05 + random.nextDouble() * 0.012;
        }
        double[][] matriks = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double jarak = Math.hypot(titik[i][0] - titik[j][0], titik[i][1] - titik[j][1]);
                matriks[i][j] = (asimetris && i < j) ? jarak * 1.4 : jarak;
            }
        }
        return matriks;
    }

    private static double totalJarak(List<Integer> urutan, double[][] matriks) {
        double total = 0;
        int sebelumnya = 0;
        for (int node : urutan) {
            total += matriks[sebelumnya][node];
            sebelumnya = node;
        }
        return total + matriks[sebelumnya][0];
    }

    private static double bruteForce(double[][] matriks) {
        List<Integer> nodes = new ArrayList<>();
        for (int i = 1; i < matriks.length; i++) {
            nodes.add(i);
        }
        return permutasi(nodes, 0, matriks);
    }

    private static double permutasi(List<Integer> nodes, int posisi, double[][] matriks) {
        if (posisi == nodes.size()) {
            return totalJarak(nodes, matriks);
        }
        double terbaik = Double.MAX_VALUE;
        for (int i = posisi; i < nodes.size(); i++) {
            Collections.swap(nodes, posisi, i);
            terbaik = Math.min(terbaik, permutasi(nodes, posisi + 1, matriks));
            Collections.swap(nodes, posisi, i);
        }
        return terbaik;
    }
}
