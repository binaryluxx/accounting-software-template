package com.accounting.template.service;

import com.accounting.template.model.Bon;
import com.accounting.template.model.Mitra;
import com.accounting.template.model.Perjalanan;
import com.accounting.template.repository.BonRepository;
import com.accounting.template.repository.MitraRepository;
import com.accounting.template.repository.PerjalananRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Estimasi jarak rute memakai layanan gratis OpenStreetMap:
 * - Nominatim untuk geocoding alamat toko (1 permintaan/detik, wajib User-Agent).
 * - OSRM (router.project-osrm.org) untuk jarak tempuh kendaraan.
 *
 * Titik asal = alamat gudang dari konfigurasi (app.origin.*).
 * Rute dihitung: gudang -> toko-toko (urutan bon) -> kembali ke gudang.
 */
@Service
public class EstimasiJarakService {

    private static final Pattern COORD_PATTERN = Pattern.compile("(-?\\d{1,3}\\.\\d{3,}),\\s*(-?\\d{1,3}\\.\\d{3,})");
    private static final Pattern COORD_PATTERN_MAPS = Pattern.compile("!3d(-?\\d{1,3}\\.\\d{3,})!4d(-?\\d{1,3}\\.\\d{3,})");
    private static final Pattern COORD_PATTERN_AT = Pattern.compile("@(-?\\d{1,3}\\.\\d{3,}),(-?\\d{1,3}\\.\\d{3,})");
    private static final Pattern COORD_PATTERN_MAPS_LNG_LAT = Pattern.compile("!2d(-?\\d{1,3}\\.\\d{3,})!3d(-?\\d{1,3}\\.\\d{3,})");
    private static final Pattern COORD_PATTERN_LL = Pattern.compile("[?&]ll=(-?\\d{1,3}(?:\\.\\d+)?),\\s*(-?\\d{1,3}(?:\\.\\d+)?)");
    private static final Pattern COORD_PATTERN_EMBED = Pattern.compile("\\[(-?\\d{1,3}\\.\\d{4,}),\\s*(-?\\d{1,3}\\.\\d{4,})\\]");
    private static final Pattern URL_DALAM_TEKS = Pattern.compile("(?i)https?://\\S+");
    private static final Pattern PARAM_Q = Pattern.compile("[?&](?:q|query)=([^&]+)");
    private static final Pattern PATH_PLACE = Pattern.compile("/maps/(?:place|search)/([^/@?]+)");

    /** Jarak pengganti untuk pasangan yang tidak bisa dirutekan OSRM (sel null) — jangan dianggap 0. */
    public static final double PENALTI_JARAK = 1e12;

    @Value("${app.origin.alamat:}")
    private String originAlamat;

    @Value("${app.origin.latitude:0}")
    private double originLat;

    @Value("${app.origin.longitude:0}")
    private double originLng;

    @Autowired private MitraRepository mitraRepo;
    @Autowired private BonRepository bonRepo;
    @Autowired private PerjalananRepository perjalananRepo;

    private final HttpClient http = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    /** Client khusus membuka link pendek Google Maps (ikuti redirect). */
    private final HttpClient httpRedirect = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build();

    private final ObjectMapper mapper = new ObjectMapper();

    private long lastNominatimCall = 0L;
    private double[] originCache;

    /** Hitung estimasi jarak perjalanan (km) lalu simpan ke dokumen perjalanan. */
    public double hitungDanSimpan(Perjalanan pj) {
        List<Bon> bons = bonRepo.findByPerjalananIdOrderByCreatedAtAsc(pj.getId());
        Set<String> mitraIds = new LinkedHashSet<>();
        for (Bon bon : bons) {
            if (bon.getMitraId() != null && !bon.getMitraId().isBlank()) {
                mitraIds.add(bon.getMitraId());
            }
        }
        if (mitraIds.isEmpty()) {
            throw new IllegalStateException("Belum ada toko pada perjalanan ini.");
        }

        List<double[]> koordinat = new ArrayList<>();
        koordinat.add(titikAsal());
        List<String> gagal = new ArrayList<>();
        for (String mitraId : mitraIds) {
            Mitra mitra = mitraRepo.findById(mitraId).orElse(null);
            if (mitra == null) {
                continue;
            }
            double[] koord = koordinatMitra(mitra);
            if (koord == null) {
                gagal.add(mitra.getNamaToko());
            } else {
                koordinat.add(koord);
            }
        }
        if (koordinat.size() < 2) {
            throw new IllegalStateException("Titik toko tidak bisa ditemukan di peta. Periksa alamat toko"
                + (gagal.isEmpty() ? "." : ": " + String.join(", ", gagal)));
        }
        koordinat.add(titikAsal());

        double totalKm = hitungRuteKm(koordinat);
        double dibulatkan = Math.round(totalKm * 10.0) / 10.0;
        pj.setEstimasiJarakKm(dibulatkan);
        perjalananRepo.save(pj);
        return dibulatkan;
    }

    private double[] titikAsal() {
        if (originLat != 0 && originLng != 0) {
            return new double[]{originLat, originLng};
        }
        if (originCache != null) {
            return originCache;
        }
        if (originAlamat == null || originAlamat.isBlank()) {
            throw new IllegalStateException("Alamat gudang (app.origin.alamat) belum diatur.");
        }
        double[] hasil = geocode(originAlamat);
        if (hasil == null) {
            throw new IllegalStateException("Alamat gudang tidak bisa ditemukan di peta: " + originAlamat);
        }
        originCache = hasil;
        return hasil;
    }

    private double[] koordinatMitra(Mitra mitra) {
        if (mitra.getLatitude() != null && mitra.getLongitude() != null) {
            return new double[]{mitra.getLatitude(), mitra.getLongitude()};
        }
        double[] dariLink = parseKoordinatLink(mitra.getLinkMaps());
        if (dariLink != null) {
            simpanKoordinat(mitra, dariLink);
            return dariLink;
        }
        if (mitra.getAlamat() == null || mitra.getAlamat().isBlank()) {
            return null;
        }
        String query = mitra.getAlamat() + ", Medan, Sumatera Utara";
        double[] hasil = geocode(query);
        if (hasil == null) {
            return null;
        }
        simpanKoordinat(mitra, hasil);
        return hasil;
    }

    private void simpanKoordinat(Mitra mitra, double[] koord) {
        mitra.setLatitude(koord[0]);
        mitra.setLongitude(koord[1]);
        mitra.setGeocodedAt(LocalDateTime.now());
        mitraRepo.save(mitra);
    }

    private double[] parseKoordinatLink(String link) {
        if (link == null || link.isBlank()) {
            return null;
        }
        double[] langsung = cariKoordinatDiTeks(link.trim());
        if (langsung != null) {
            return langsung;
        }
        String bersih = bereskanLink(link);
        if (bersih == null || !isLinkGoogleMaps(bersih)) {
            return null;
        }
        String target = isLinkPendek(bersih) ? perluasLinkPendek(bersih) : bersih;
        if (target == null || target.isBlank()) {
            target = bersih;
        }
        double[] dariUrl = cariKoordinatDiTeks(target);
        if (dariUrl != null) {
            return dariUrl;
        }
        String namaTempat = namaTempatDariUrl(target);
        return namaTempat != null ? cariKoordinatEmbedGoogle(namaTempat) : null;
    }

    /** Ambil URL dari teks tempel dan pastikan punya skema agar bisa dibuka. */
    private String bereskanLink(String link) {
        String bersih = link.trim();
        Matcher url = URL_DALAM_TEKS.matcher(bersih);
        if (url.find()) {
            bersih = url.group().replaceAll("[\"',;)]+$", "");
        } else if (!bersih.matches("(?i)^[a-z][a-z0-9+.-]*://.*")) {
            bersih = "https://" + bersih;
        }
        return bersih.isBlank() ? null : bersih;
    }

    private boolean isLinkGoogleMaps(String link) {
        String l = link.toLowerCase(java.util.Locale.ROOT);
        if (l.contains("goo.gl") || l.contains("g.co/kgs")) {
            return true;
        }
        return l.contains("google.") && (l.contains("/maps") || l.contains("maps.google."));
    }

    /** Cari pasangan lat,lng dari teks/link maps (format !3d!4d, @lat,lng, ll=, atau lat,lng biasa). */
    private double[] cariKoordinatDiTeks(String teks) {
        for (Pattern pola : List.of(COORD_PATTERN_MAPS, COORD_PATTERN_AT, COORD_PATTERN_LL, COORD_PATTERN)) {
            Matcher matcher = pola.matcher(teks);
            if (matcher.find()) {
                double[] hasil = validasiKoordinat(matcher.group(1), matcher.group(2));
                if (hasil != null) {
                    return hasil;
                }
            }
        }
        Matcher lngLat = COORD_PATTERN_MAPS_LNG_LAT.matcher(teks);
        if (lngLat.find()) {
            return validasiKoordinat(lngLat.group(2), lngLat.group(1));
        }
        return null;
    }

    private double[] validasiKoordinat(String latStr, String lngStr) {
        try {
            double lat = Double.parseDouble(latStr);
            double lng = Double.parseDouble(lngStr);
            if (Math.abs(lat) <= 90 && Math.abs(lng) <= 180 && (lat != 0 || lng != 0)) {
                return new double[]{lat, lng};
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    private boolean isLinkPendek(String link) {
        String l = link.toLowerCase(java.util.Locale.ROOT);
        return l.contains("maps.app.goo.gl") || l.contains("goo.gl/maps")
            || l.contains("g.co/kgs") || l.contains("maps.google.com/maps?");
    }

    /** Buka link pendek Google Maps untuk mendapatkan URL akhir yang memuat koordinat. */
    private String perluasLinkPendek(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "Mozilla/5.0 (compatible; AccountingSoftwareTemplate-Web/1.0)")
                .GET()
                .build();
            HttpResponse<Void> response = httpRedirect.send(request, HttpResponse.BodyHandlers.discarding());
            return response.uri().toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** Ambil nama/alamat tempat dari URL Google Maps yang tidak memuat koordinat. */
    private String namaTempatDariUrl(String url) {
        String nama = null;
        Matcher q = PARAM_Q.matcher(url);
        if (q.find()) {
            nama = q.group(1);
        } else {
            Matcher place = PATH_PLACE.matcher(url);
            if (place.find()) {
                nama = place.group(1);
            }
        }
        if (nama == null || nama.isBlank()) {
            return null;
        }
        try {
            nama = java.net.URLDecoder.decode(nama.replace("+", "%20"), StandardCharsets.UTF_8).trim();
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (nama.isBlank() || nama.matches(".*\\d{1,3}[.,]\\d{3,}.*")) {
            return null;
        }
        if (!nama.toLowerCase(java.util.Locale.ROOT).contains("medan")) {
            nama += ", Medan, Sumatera Utara";
        }
        return nama;
    }

    /**
     * Link Google Maps hasil perluasan kadang tidak memuat koordinat (hanya nama tempat).
     * Endpoint embed keyless menaruh marker pada hasil pencarian nama tempat tersebut.
     */
    private double[] cariKoordinatEmbedGoogle(String namaTempat) {
        try {
            String url = "https://maps.google.com/maps?q="
                + URLEncoder.encode(namaTempat, StandardCharsets.UTF_8) + "&output=embed";
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36")
                .header("Accept-Language", "id-ID,id;q=0.9,en;q=0.8")
                .GET()
                .build();
            HttpResponse<String> response = httpRedirect.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            Matcher matcher = COORD_PATTERN_EMBED.matcher(response.body());
            if (matcher.find()) {
                return validasiKoordinat(matcher.group(1), matcher.group(2));
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private double[] geocode(String query) {
        tungguNominatim();
        try {
            String url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q="
                + URLEncoder.encode(query, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", "AccountingSoftwareTemplate-Web/1.0 (internal app)")
                .header("Accept", "application/json")
                .GET()
                .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            JsonNode root = mapper.readTree(response.body());
            if (!root.isArray() || root.isEmpty()) {
                return null;
            }
            JsonNode first = root.get(0);
            double lat = first.path("lat").asDouble();
            double lng = first.path("lon").asDouble();
            return new double[]{lat, lng};
        } catch (Exception e) {
            return null;
        }
    }

    /** Nominatim membatasi 1 permintaan/detik. */
    private void tungguNominatim() {
        long sekarang = System.currentTimeMillis();
        long selisih = sekarang - lastNominatimCall;
        if (selisih < 1100L) {
            try {
                Thread.sleep(1100L - selisih);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        lastNominatimCall = System.currentTimeMillis();
    }

    private double hitungRuteKm(List<double[]> koordinat) {
        StringBuilder path = new StringBuilder();
        for (double[] titik : koordinat) {
            if (path.length() > 0) {
                path.append(';');
            }
            path.append(titik[1]).append(',').append(titik[0]);
        }
        try {
            String url = "https://router.project-osrm.org/route/v1/driving/" + path + "?overview=false";
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "AccountingSoftwareTemplate-Web/1.0 (internal app)")
                .header("Accept", "application/json")
                .GET()
                .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Layanan peta menolak permintaan (status " + response.statusCode() + ").");
            }
            JsonNode root = mapper.readTree(response.body());
            JsonNode routes = root.path("routes");
            if (!routes.isArray() || routes.isEmpty()) {
                throw new IllegalStateException("Rute tidak ditemukan oleh layanan peta.");
            }
            double meter = routes.get(0).path("distance").asDouble();
            return meter / 1000.0;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Tidak bisa menghubungi layanan peta: " + e.getMessage());
        }
    }

    /** Ringkasan koordinat untuk debugging/verifikasi manual. */
    public Map<String, Object> infoTitikAsal() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("alamat", originAlamat);
        info.put("latitude", originLat);
        info.put("longitude", originLng);
        return info;
    }

    // ===== Dipakai oleh optimasi urutan antar =====

    public double[] titikAsalPublik() {
        return titikAsal();
    }

    /**
     * Titik awal untuk perencana rute: pakai alamat yang diisi user, atau jatuh ke
     * konfigurasi app.origin.* bila kosong.
     */
    public double[] titikAsalDari(String alamat) {
        if (alamat != null && !alamat.isBlank()) {
            if (originAlamat != null && !originAlamat.isBlank() && alamat.trim().equalsIgnoreCase(originAlamat.trim())) {
                return titikAsal();
            }
            double[] hasil = geocode(alamat.trim());
            if (hasil == null) {
                throw new IllegalStateException("Titik awal tidak bisa ditemukan di peta: " + alamat);
            }
            return hasil;
        }
        return titikAsal();
    }

    /** Rute lengkap (jarak km, durasi menit, geometri peta) via OSRM. */
    public Map<String, Object> ruteLengkap(List<double[]> koordinat) {
        StringBuilder path = new StringBuilder();
        for (double[] titik : koordinat) {
            if (path.length() > 0) {
                path.append(';');
            }
            path.append(titik[1]).append(',').append(titik[0]);
        }
        try {
            String url = "https://router.project-osrm.org/route/v1/driving/" + path
                + "?overview=full&geometries=geojson&steps=false";
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("User-Agent", "AccountingSoftwareTemplate-Web/1.0 (internal app)")
                .header("Accept", "application/json")
                .GET()
                .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Layanan peta menolak permintaan rute (status " + response.statusCode() + ").");
            }
            JsonNode root = mapper.readTree(response.body());
            JsonNode routes = root.path("routes");
            if (!routes.isArray() || routes.isEmpty()) {
                throw new IllegalStateException("Rute tidak ditemukan oleh layanan peta.");
            }
            JsonNode first = routes.get(0);
            Map<String, Object> hasil = new LinkedHashMap<>();
            hasil.put("distanceKm", Math.round(first.path("distance").asDouble() / 100.0) / 10.0);
            hasil.put("durationMin", Math.round(first.path("duration").asDouble() / 60.0));
            List<double[]> geometry = new ArrayList<>();
            JsonNode coords = first.path("geometry").path("coordinates");
            if (coords.isArray()) {
                for (JsonNode titik : coords) {
                    if (titik.size() >= 2) {
                        geometry.add(new double[]{titik.get(1).asDouble(), titik.get(0).asDouble()});
                    }
                }
            }
            hasil.put("geometry", geometry);
            return hasil;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Tidak bisa menghubungi layanan peta: " + e.getMessage());
        }
    }

    public double[] koordinatToko(Mitra mitra) {
        return koordinatMitra(mitra);
    }

    /**
     * Koordinat toko tanpa geocode alamat (hanya dari cache atau link maps).
     * Dipakai rute otomatis di halaman detail agar tidak menunggu Nominatim.
     */
    public double[] koordinatTokoCepat(Mitra mitra) {
        if (mitra.getLatitude() != null && mitra.getLongitude() != null) {
            return new double[]{mitra.getLatitude(), mitra.getLongitude()};
        }
        double[] dariLink = parseKoordinatLink(mitra.getLinkMaps());
        if (dariLink != null) {
            simpanKoordinat(mitra, dariLink);
            return dariLink;
        }
        return null;
    }

    /**
     * Matriks jarak (meter) antar semua koordinat memakai OSRM table service.
     * Indeks 0 dipakai sebagai titik asal (gudang).
     */
    public double[][] matriksJarak(List<double[]> koordinat) {
        StringBuilder path = new StringBuilder();
        for (double[] titik : koordinat) {
            if (path.length() > 0) {
                path.append(';');
            }
            path.append(titik[1]).append(',').append(titik[0]);
        }
        try {
            String url = "https://router.project-osrm.org/table/v1/driving/" + path + "?annotations=distance";
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("User-Agent", "AccountingSoftwareTemplate-Web/1.0 (internal app)")
                .header("Accept", "application/json")
                .GET()
                .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Layanan peta menolak permintaan matriks (status " + response.statusCode() + ").");
            }
            JsonNode root = mapper.readTree(response.body());
            JsonNode distances = root.path("distances");
            if (!distances.isArray() || distances.isEmpty()) {
                throw new IllegalStateException("Matriks jarak tidak tersedia dari layanan peta.");
            }
            int n = distances.size();
            double[][] hasil = new double[n][n];
            for (int i = 0; i < n; i++) {
                JsonNode baris = distances.get(i);
                for (int j = 0; j < n && j < baris.size(); j++) {
                    JsonNode sel = baris.get(j);
                    hasil[i][j] = (sel == null || sel.isNull()) ? PENALTI_JARAK : sel.asDouble();
                    if (i == j) {
                        hasil[i][j] = 0;
                    }
                }
            }
            return hasil;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Tidak bisa menghubungi layanan peta: " + e.getMessage());
        }
    }
}
