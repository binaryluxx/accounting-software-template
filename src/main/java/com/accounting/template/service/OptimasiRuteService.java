package com.accounting.template.service;

import com.accounting.template.model.Mitra;
import com.accounting.template.repository.MitraRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Perencana rute multi-mitra: titik awal (gudang) -> urutan toko terdekat -> kembali ke gudang.
 * Memakai matriks jarak OSRM + heuristik nearest-neighbor yang diperbaiki dengan 2-opt.
 */
@Service
public class OptimasiRuteService {

    @Autowired private MitraRepository mitraRepo;
    @Autowired private EstimasiJarakService estimasiJarakService;

    private record HasilCache(long waktu, Map<String, Object> hasil) {}

    private static final long TTL_CACHE_MS = 10 * 60 * 1000L;
    private final Map<String, HasilCache> cacheRencana = new ConcurrentHashMap<>();

    // ponytail: pool kecil + timeout agar DNS/OSRM yang lambat tidak pernah menggantung halaman.
    private final ExecutorService eksekutorRute = Executors.newFixedThreadPool(4);

    /**
     * Hitung urutan kunjungan optimal untuk sejumlah mitra.
     *
     * @param originAlamat alamat titik awal (gudang); kosong = pakai app.origin.*
     * @param mitraIds     id mitra terpilih
     * @return hasil berisi steps terurut, jarak per etape, total jarak/durasi, geometri peta, dan mitra gagal
     */
    public Map<String, Object> rencanaRute(String originAlamat, List<String> mitraIds) {
        return jalankanDenganBatasWaktu(() -> hitungRencana(originAlamat, mitraIds, false), 60,
            "Perhitungan rute melebihi batas waktu. Coba lagi.");
    }

    /**
     * Versi cepat untuk halaman detail perjalanan: hanya memakai koordinat yang sudah
     * tersimpan atau dari link maps (tanpa geocode alamat), dengan batas waktu 15 detik.
     */
    public Map<String, Object> rencanaRuteCepat(String originAlamat, List<String> mitraIds) {
        return jalankanDenganBatasWaktu(() -> hitungRencana(originAlamat, mitraIds, true), 15,
            "Perhitungan rute otomatis melebihi batas waktu. Coba muat ulang atau buka menu Rute.");
    }

    private Map<String, Object> jalankanDenganBatasWaktu(java.util.concurrent.Callable<Map<String, Object>> tugas,
                                                         long batasDetik, String pesanTimeout) {
        Future<Map<String, Object>> future = eksekutorRute.submit(tugas);
        try {
            return future.get(batasDetik, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new IllegalStateException(pesanTimeout);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(pesanTimeout);
        } catch (java.util.concurrent.ExecutionException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException(e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
        }
    }

    private Map<String, Object> hitungRencana(String originAlamat, List<String> mitraIds, boolean cepat) {
        List<String> idUnik = (mitraIds == null ? List.<String>of() : mitraIds).stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(id -> !id.isBlank())
            .distinct()
            .toList();
        if (idUnik.size() < 1) {
            throw new IllegalStateException("Tidak ada mitra yang dipilih.");
        }

        // ponytail: cache in-memory 10 menit supaya detail perjalanan tidak memanggil OSRM berulang.
        String cacheKey = (cepat ? "cepat|" : "lengkap|")
            + (originAlamat == null ? "" : originAlamat.trim().toLowerCase()) + "|" + String.join(",", idUnik);
        HasilCache cached = cacheRencana.get(cacheKey);
        if (cached != null && System.currentTimeMillis() - cached.waktu() < TTL_CACHE_MS) {
            return cached.hasil();
        }

        double[] origin = estimasiJarakService.titikAsalDari(originAlamat);

        Map<String, Mitra> mitraById = new LinkedHashMap<>();
        for (String id : idUnik) {
            mitraRepo.findById(id).ifPresent(mitra -> mitraById.put(id, mitra));
        }

        long batasWaktu = System.currentTimeMillis() + (cepat ? 10000L : Long.MAX_VALUE);
        List<double[]> koordinat = new ArrayList<>();
        koordinat.add(origin);
        List<String> idValid = new ArrayList<>();
        List<String> gagal = new ArrayList<>();
        for (Map.Entry<String, Mitra> entry : mitraById.entrySet()) {
            String nama = entry.getValue().getNamaToko() != null ? entry.getValue().getNamaToko() : entry.getKey();
            if (cepat && System.currentTimeMillis() > batasWaktu) {
                gagal.add(nama);
                continue;
            }
            double[] titik = cepat
                ? estimasiJarakService.koordinatTokoCepat(entry.getValue())
                : estimasiJarakService.koordinatToko(entry.getValue());
            if (titik != null) {
                koordinat.add(titik);
                idValid.add(entry.getKey());
            } else {
                gagal.add(nama);
            }
        }
        if (idValid.size() < 1) {
            throw new IllegalStateException("Tidak ada mitra yang punya titik peta. Isi link Google Maps pada menu Mitra."
                + (gagal.isEmpty() ? "" : " Gagal menemukan: " + String.join(", ", gagal)));
        }

        double[][] matriks = estimasiJarakService.matriksJarak(koordinat);
        List<Integer> urutan = optimalkanUrutan(matriks);

        List<double[]> ruteKoordinat = new ArrayList<>();
        ruteKoordinat.add(origin);
        for (int node : urutan) {
            ruteKoordinat.add(koordinat.get(node));
        }
        ruteKoordinat.add(origin);
        Map<String, Object> rute = estimasiJarakService.ruteLengkap(ruteKoordinat);

        List<Map<String, Object>> steps = new ArrayList<>();
        double totalKm = 0.0;
        int sebelumnya = 0;
        int nomor = 1;
        for (int node : urutan) {
            Mitra mitra = mitraById.get(idValid.get(node - 1));
            double jarakKm = matriks[sebelumnya][node] / 1000.0;
            totalKm += jarakKm;

            Map<String, Object> step = new LinkedHashMap<>();
            step.put("nomor", nomor++);
            step.put("mitraId", mitra.getId());
            step.put("nama", mitra.getNamaToko());
            step.put("alamat", mitra.getAlamat());
            step.put("linkMaps", mitra.getLinkMaps());
            step.put("lat", koordinat.get(node)[0]);
            step.put("lng", koordinat.get(node)[1]);
            step.put("jarakKm", bulat(jarakKm));
            steps.add(step);
            sebelumnya = node;
        }
        double jarakKembaliKm = matriks[sebelumnya][0] / 1000.0;
        totalKm += jarakKembaliKm;

        Map<String, Object> hasil = new LinkedHashMap<>();
        hasil.put("asalLat", origin[0]);
        hasil.put("asalLng", origin[1]);
        hasil.put("steps", steps);
        hasil.put("jarakKembaliKm", bulat(jarakKembaliKm));
        hasil.put("totalKm", bulat(totalKm));
        hasil.put("totalMenit", rute.get("durationMin"));
        hasil.put("geometry", rute.get("geometry"));
        hasil.put("gagal", gagal);
        if (cacheRencana.size() > 300) {
            cacheRencana.clear();
        }
        cacheRencana.put(cacheKey, new HasilCache(System.currentTimeMillis(), hasil));
        return hasil;
    }

    /**
     * Optimasi urutan: coba beberapa titik awal (NN dari toko-toko terdekat gudang),
     * perbaiki tiap kandidat dengan 2-opt + Or-opt sampai stabil, ambil yang terpendek.
     * Or-opt (memindah satu titik) penting karena jarak jalan bersifat asimetris —
     * pembalikan segmen ala 2-opt saja sering menyisakan urutan muter-muter.
     */
    private List<Integer> optimalkanUrutan(double[][] matriks) {
        int n = matriks.length;
        List<Integer> semua = new ArrayList<>();
        for (int i = 1; i < n; i++) semua.add(i);
        if (semua.size() <= 1) {
            return semua;
        }
        semua.sort(Comparator.comparingDouble(node -> matriks[0][node]));
        int jmlMulai = Math.min(6, semua.size());
        List<Integer> terbaik = null;
        double jarakTerbaik = Double.MAX_VALUE;
        for (int m = 0; m < jmlMulai; m++) {
            List<Integer> kandidat = perbaiki(nearestNeighbor(matriks, semua.get(m)), matriks);
            double total = totalJarak(kandidat, matriks);
            if (total < jarakTerbaik) {
                jarakTerbaik = total;
                terbaik = kandidat;
            }
        }
        return terbaik;
    }

    private List<Integer> perbaiki(List<Integer> awal, double[][] matriks) {
        List<Integer> hasil = new ArrayList<>(awal);
        for (int putaran = 0; putaran < 100; putaran++) {
            List<Integer> kandidat = orOpt(duaOpt(hasil, matriks), matriks);
            if (kandidat.equals(hasil)) {
                return hasil;
            }
            hasil = kandidat;
        }
        return hasil;
    }

    /** Nearest neighbor dari node 0 (gudang), diawali node tertentu. Node 0 tidak masuk hasil. */
    private List<Integer> nearestNeighbor(double[][] matriks, int nodeAwal) {
        int n = matriks.length;
        boolean[] dikunjungi = new boolean[n];
        List<Integer> urutan = new ArrayList<>();
        dikunjungi[0] = true;
        int sekarang = 0;
        if (nodeAwal > 0 && nodeAwal < n) {
            dikunjungi[nodeAwal] = true;
            urutan.add(nodeAwal);
            sekarang = nodeAwal;
        }
        while (urutan.size() < n - 1) {
            int berikut = -1;
            double terdekat = Double.MAX_VALUE;
            for (int kandidat = 1; kandidat < n; kandidat++) {
                if (dikunjungi[kandidat]) continue;
                double jarak = matriks[sekarang][kandidat];
                if (jarak < terdekat) {
                    terdekat = jarak;
                    berikut = kandidat;
                }
            }
            if (berikut == -1) {
                break;
            }
            dikunjungi[berikut] = true;
            urutan.add(berikut);
            sekarang = berikut;
        }
        return urutan;
    }

    /**
     * Or-opt: pindahkan segmen 1-3 titik ke posisi lain (dengan/ tanpa dibalik) bila
     * total jarak lebih pendek. Relokasi segmen menutup celah 2-opt pada jarak
     * asimetris (jalan satu arah) yang tidak bisa diperbaiki dengan membalik urutan.
     */
    private List<Integer> orOpt(List<Integer> urutan, double[][] matriks) {
        if (urutan.size() < 3) {
            return urutan;
        }
        List<Integer> hasil = new ArrayList<>(urutan);
        boolean membaik = true;
        int iterasi = 0;
        while (membaik && iterasi < 40) {
            membaik = false;
            iterasi++;
            double totalSekarang = totalJarak(hasil, matriks);
            luar:
            for (int panjang = 1; panjang <= 3; panjang++) {
                for (int i = 0; i + panjang <= hasil.size(); i++) {
                    List<Integer> sisa = new ArrayList<>(hasil);
                    List<Integer> segmen = new ArrayList<>(sisa.subList(i, i + panjang));
                    sisa.subList(i, i + panjang).clear();
                    for (int pos = 0; pos <= sisa.size(); pos++) {
                        for (int orientasi = 0; orientasi < 2; orientasi++) {
                            List<Integer> kandidat = new ArrayList<>(sisa);
                            List<Integer> potongan = new ArrayList<>(segmen);
                            if (orientasi == 1) {
                                java.util.Collections.reverse(potongan);
                            }
                            kandidat.addAll(pos, potongan);
                            if (totalJarak(kandidat, matriks) + 0.001 < totalSekarang) {
                                hasil = kandidat;
                                membaik = true;
                                break luar;
                            }
                        }
                    }
                }
            }
        }
        return hasil;
    }

    /** Perbaikan 2-opt: tukar urutan bila total jarak (termasuk kembali ke gudang) lebih pendek. */
    private List<Integer> duaOpt(List<Integer> urutan, double[][] matriks) {
        if (urutan.size() < 3) {
            return urutan;
        }
        List<Integer> terbaik = new ArrayList<>(urutan);
        boolean membaik = true;
        int iterasi = 0;
        while (membaik && iterasi < 50) {
            membaik = false;
            iterasi++;
            for (int i = 0; i < terbaik.size() - 1; i++) {
                for (int j = i + 1; j < terbaik.size(); j++) {
                    List<Integer> kandidat = new ArrayList<>(terbaik);
                    int kiri = i;
                    int kanan = j;
                    while (kiri < kanan) {
                        int temp = kandidat.get(kiri);
                        kandidat.set(kiri, kandidat.get(kanan));
                        kandidat.set(kanan, temp);
                        kiri++;
                        kanan--;
                    }
                    if (totalJarak(kandidat, matriks) < totalJarak(terbaik, matriks)) {
                        terbaik = kandidat;
                        membaik = true;
                    }
                }
            }
        }
        return terbaik;
    }

    private double totalJarak(List<Integer> urutan, double[][] matriks) {
        double total = 0;
        int sebelumnya = 0;
        for (int node : urutan) {
            total += matriks[sebelumnya][node];
            sebelumnya = node;
        }
        total += matriks[sebelumnya][0];
        return total;
    }

    private double bulat(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
