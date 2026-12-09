package com.accounting.template.service;

import com.accounting.template.constant.JenisBarang;
import com.accounting.template.constant.UkuranBarang;
import com.accounting.template.dto.request.ItemStokMasukRequest;
import com.accounting.template.dto.request.StokMasukRequest;
import com.accounting.template.exception.ResourceNotFoundException;
import com.accounting.template.model.ItemStokMasuk;
import com.accounting.template.model.StokMasuk;
import com.accounting.template.model.StokMasukVerifikasiLog;
import com.accounting.template.repository.StokMasukRepository;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class StokMasukService {

    @Autowired private StokMasukRepository repo;
    @Autowired private LogAktivitasService logService;
    @Autowired private SequenceCounterService sequenceCounterService;
    @Autowired private UploadStorageService uploadStorageService;
    @Autowired private RequestDataCache dataCache;
    @Autowired private MongoTemplate mongoTemplate;

    public Page<StokMasuk> findAll(String keyword, int page, int size) {
        Pageable p = PageRequest.of(page, size, Sort.by("createdAt").descending());
        if (keyword != null && !keyword.isBlank()) return repo.findByKeyword(keyword.trim(), p);
        return repo.findAll(p);
    }

    public Page<StokMasuk> findAll(String keyword, String status, LocalDate tanggalDari, LocalDate tanggalSampai, int page, int size) {
        List<StokMasuk> filtered = findAllForExport(keyword, status, tanggalDari, tanggalSampai);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        int total = filtered.size();
        int fromIndex = Math.min(page * size, total);
        int toIndex = Math.min(fromIndex + size, total);
        return new PageImpl<>(filtered.subList(fromIndex, toIndex), pageable, total);
    }

    public List<StokMasuk> findAllForExport(String keyword, String status, LocalDate tanggalDari, LocalDate tanggalSampai) {
        List<StokMasuk> all = dataCache.get("stok.findAllDesc", () -> repo.findAll(Sort.by(Sort.Direction.DESC, "createdAt")));
        return all.stream()
            .filter(item -> keyword == null || keyword.isBlank()
                || containsIgnoreCase(item.getNoBatch(), keyword)
                || containsIgnoreCase(item.getNamaPenerima(), keyword))
            .filter(item -> status == null || status.isBlank() || status.equalsIgnoreCase(item.getStatus()))
            .filter(item -> tanggalDari == null || (item.getTanggalMasuk() != null && !item.getTanggalMasuk().isBefore(tanggalDari)))
            .filter(item -> tanggalSampai == null || (item.getTanggalMasuk() != null && !item.getTanggalMasuk().isAfter(tanggalSampai)))
            .toList();
    }

    public Map<String, Object> resolvePeriodFilter(String bulan, LocalDate tanggalDari, LocalDate tanggalSampai) {
        Map<String, Object> filter = new LinkedHashMap<>();
        boolean hasCustomRange = tanggalDari != null || tanggalSampai != null;

        LocalDate from;
        LocalDate to;
        String resolvedBulan;

        if (hasCustomRange) {
            from = tanggalDari != null ? tanggalDari : tanggalSampai;
            to = tanggalSampai != null ? tanggalSampai : tanggalDari;
            if (from != null && to != null && from.isAfter(to)) {
                LocalDate temp = from;
                from = to;
                to = temp;
            }
            resolvedBulan = from != null ? YearMonth.from(from).toString() : YearMonth.now().toString();
        } else {
            YearMonth selectedMonth = (bulan != null && !bulan.isBlank()) ? YearMonth.parse(bulan) : YearMonth.now();
            from = selectedMonth.atDay(1);
            to = selectedMonth.atEndOfMonth();
            resolvedBulan = selectedMonth.toString();
        }

        String periodeLabel = hasCustomRange
            ? from.format(DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID")))
                + " - " +
                to.format(DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID")))
            : from.getMonth().getDisplayName(TextStyle.FULL, new Locale("id", "ID")) + " " + from.getYear();

        filter.put("from", from);
        filter.put("to", to);
        filter.put("bulan", resolvedBulan);
        filter.put("tanggalDari", hasCustomRange ? from : null);
        filter.put("tanggalSampai", hasCustomRange ? to : null);
        filter.put("periodeLabel", periodeLabel);
        filter.put("isCustomRange", hasCustomRange);
        return filter;
    }

    public StokMasuk findById(String id) {
        return repo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Stok masuk tidak ditemukan"));
    }

    public StokMasukRequest toRequest(StokMasuk stok) {
        StokMasukRequest req = new StokMasukRequest();
        boolean useDraft = hasDraftData(stok);
        req.setTanggalMasuk(useDraft ? stok.getDraftTanggalMasuk() : stok.getTanggalMasuk());
        req.setCatatan(useDraft ? stok.getDraftCatatan() : stok.getCatatan());
        req.setFotoPath(useDraft ? stok.getDraftFotoPath() : stok.getFotoPath());

        List<ItemStokMasukRequest> items = new ArrayList<>();
        List<ItemStokMasuk> sourceItems = useDraft ? stok.getDraftItems() : stok.getItems();
        if (sourceItems != null) {
            for (ItemStokMasuk item : sourceItems) {
                ItemStokMasukRequest itemReq = new ItemStokMasukRequest();
                itemReq.setJenisBarang(item.getJenisBarang());
                itemReq.setUkuranBarang(item.getUkuranBarang());
                itemReq.setJumlahMasuk(item.getJumlahMasuk());
                itemReq.setJumlahPecah(item.getJumlahPecah());
                itemReq.setJumlahBusuk(item.getJumlahBusuk());
                itemReq.setJumlahRetak(item.getJumlahRetak());
                itemReq.setKeterangan(item.getKeterangan());
                items.add(itemReq);
            }
        }
        req.setItems(items);
        return req;
    }

    public StokMasuk save(StokMasukRequest req, MultipartFile foto) {
        String username = currentUsername();
        String noBatch = generateNoBatch();

        List<ItemStokMasuk> items = buildItems(req.getItems());
        if (items.isEmpty()) {
            throw new IllegalStateException("Minimal 1 item stok masuk harus memiliki jumlah lebih dari 0.");
        }

        int totalMasuk = 0, totalPecah = 0, totalBusuk = 0, totalRetak = 0;
        for (ItemStokMasuk item : items) {
            totalMasuk += safe(item.getJumlahMasuk());
            totalPecah += safe(item.getJumlahPecah());
            totalBusuk += safe(item.getJumlahBusuk());
            totalRetak += safe(item.getJumlahRetak());
        }
        int totalRusak = totalPecah + totalBusuk + totalRetak;
        int totalBagus = Math.max(0, totalMasuk - totalRusak);

        StokMasuk stok = new StokMasuk();
        stok.setNoBatch(noBatch);
        stok.setTanggalMasuk(req.getTanggalMasuk() != null ? req.getTanggalMasuk() : LocalDate.now());
        stok.setJamMasuk(LocalTime.now());
        stok.setNamaPenerima(username);
        stok.setItems(items);
        stok.setTotalMasuk(totalMasuk);
        stok.setTotalPecah(totalPecah);
        stok.setTotalBusuk(totalBusuk);
        stok.setTotalRetak(totalRetak);
        stok.setTotalRusak(totalRusak);
        stok.setTotalBagus(totalBagus);
        stok.setCatatan(req.getCatatan());
        stok.setStatus("PENDING");

        if (foto != null && !foto.isEmpty()) {
            stok.setFotoPath(uploadStorageService.save("stok", noBatch, foto, stok.getTanggalMasuk()));
        }

        StokMasuk saved = repo.save(stok);
        logService.catat("GUDANG", "TAMBAH",
            "Tambah stok masuk " + noBatch + " (" + totalMasuk + " unit, " + items.size() + " item)",
            saved.getId());
        return saved;
    }

    public StokMasuk update(String id, StokMasukRequest req, MultipartFile foto) {
        StokMasuk stok = findById(id);
        if (!canEdit(stok))
            throw new IllegalStateException("Hanya stok PENDING, DITOLAK, atau DIVERIFIKASI yang bisa diedit");

        List<ItemStokMasuk> items = buildItems(req.getItems());
        if (items.isEmpty()) {
            throw new IllegalStateException("Minimal 1 item stok masuk harus memiliki jumlah lebih dari 0.");
        }

        int totalMasuk = 0, totalPecah = 0, totalBusuk = 0, totalRetak = 0;
        for (ItemStokMasuk item : items) {
            totalMasuk += safe(item.getJumlahMasuk());
            totalPecah += safe(item.getJumlahPecah());
            totalBusuk += safe(item.getJumlahBusuk());
            totalRetak += safe(item.getJumlahRetak());
        }
        int totalRusak = totalPecah + totalBusuk + totalRetak;

        if (stok.getJamMasuk() == null) {
            stok.setJamMasuk(LocalTime.now());
        }
        String previousStatus = stok.getStatus();
        boolean revisiDraft = shouldUseDraftRevisionFlow(stok, previousStatus);

        if (revisiDraft) {
            saveDraftRevision(stok, req, items, totalMasuk, totalPecah, totalBusuk, totalRetak, totalRusak, foto);
        } else {
            stok.setItems(items);
            stok.setTotalMasuk(totalMasuk);
            stok.setTotalPecah(totalPecah);
            stok.setTotalBusuk(totalBusuk);
            stok.setTotalRetak(totalRetak);
            stok.setTotalRusak(totalRusak);
            stok.setTotalBagus(Math.max(0, totalMasuk - totalRusak));
            stok.setTanggalMasuk(req.getTanggalMasuk() != null ? req.getTanggalMasuk() : stok.getTanggalMasuk());
            stok.setCatatan(req.getCatatan());
            if ("DITOLAK".equals(previousStatus)) {
                stok.setStatus("PENDING");
                stok.setAlasanPenolakan(null);
                stok.setDiverifikasiOleh(null);
                stok.setDiverifikasiAt(null);
                appendVerificationLog(stok, "EDIT_ULANG", "PENDING",
                    "Data stok masuk diedit ulang setelah sebelumnya ditolak",
                    currentUsername(), LocalDateTime.now(), null, null);
            }

            if (foto != null && !foto.isEmpty()) {
                uploadStorageService.deleteIfExists(stok.getFotoPath());
                stok.setFotoPath(uploadStorageService.save("stok", stok.getNoBatch(), foto, stok.getTanggalMasuk()));
            }
        }

        StokMasuk saved = repo.save(stok);
        logService.catat("GUDANG", "EDIT", "Edit stok masuk " + stok.getNoBatch(), saved.getId());
        return saved;
    }

    public void delete(String id) {
        StokMasuk s = findById(id);
        if (!canEditOrDelete(s))
            throw new IllegalStateException("Hanya stok PENDING atau DITOLAK yang bisa dihapus");
        logService.catat("GUDANG", "HAPUS", "Hapus stok masuk " + s.getNoBatch(), id);
        uploadStorageService.deleteIfExists(s.getFotoPath());
        repo.delete(s);
    }

    public Map<String, Long> hitungBatchStatusSummary(LocalDate from, LocalDate to) {
        List<StokMasuk> all = dataCache.get("stok.findAll", repo::findAll).stream()
            .filter(s -> isWithinRange(s.getTanggalMasuk(), from, to))
            .toList();
        long diterima = all.stream().filter(s -> "DIVERIFIKASI".equals(s.getStatus())).count();
        long pending = all.stream().filter(s -> "PENDING".equals(s.getStatus())).count();
        long direvisi = all.stream().filter(s -> "DIREVISI".equals(s.getStatus())).count();
        long ditolak = all.stream().filter(s -> "DITOLAK".equals(s.getStatus())).count();

        Map<String, Long> map = new HashMap<>();
        map.put("diterima", diterima);
        map.put("pending", pending);
        map.put("direvisi", direvisi);
        map.put("ditolak", ditolak);
        return map;
    }

    public StokMasuk verifikasi(String id) {
        StokMasuk s = findById(id);
        String previousStatus = s.getStatus();
        List<ItemStokMasuk> itemsSebelum = null;
        List<ItemStokMasuk> itemsSesudah = null;
        if ("DIREVISI".equals(previousStatus) && hasDraftData(s)) {
            itemsSebelum = copyItems(s.getItems());
            itemsSesudah = copyItems(s.getDraftItems());
            applyDraftToActive(s);
        }
        s.setStatus("DIVERIFIKASI");
        s.setDiverifikasiOleh(currentUsername());
        s.setDiverifikasiAt(LocalDateTime.now());
        appendVerificationLog(s, "TERIMA", "DIVERIFIKASI",
            "DIREVISI".equals(previousStatus) ? "Revisi stok masuk diterima dan diterapkan" : "Stok masuk diterima dan diverifikasi",
            s.getDiverifikasiOleh(), s.getDiverifikasiAt(),
            itemsSebelum,
            itemsSesudah);
        StokMasuk saved = repo.save(s);
        logService.catat("GUDANG", "VERIFIKASI",
            "Verifikasi stok masuk " + s.getNoBatch() + " (" + s.getTotalBagus() + " unit bagus diterima)",
            saved.getId());
        return saved;
    }

    public StokMasuk tolak(String id, String alasan) {
        StokMasuk s = findById(id);
        String previousStatus = s.getStatus();
        List<ItemStokMasuk> itemsSebelum = "DIREVISI".equalsIgnoreCase(previousStatus) ? copyItems(s.getItems()) : null;
        List<ItemStokMasuk> itemsSesudah = "DIREVISI".equalsIgnoreCase(previousStatus) ? copyItems(s.getDraftItems()) : null;
        s.setStatus("DITOLAK");
        s.setAlasanPenolakan(alasan);
        s.setDiverifikasiOleh(currentUsername());
        s.setDiverifikasiAt(LocalDateTime.now());
        appendVerificationLog(s, "TOLAK", "DITOLAK",
            alasan != null && !alasan.isBlank() ? alasan : "Stok masuk ditolak tanpa alasan tambahan",
            s.getDiverifikasiOleh(), s.getDiverifikasiAt(),
            itemsSebelum,
            itemsSesudah);
        StokMasuk saved = repo.save(s);
        logService.catat("GUDANG", "TOLAK", "Tolak stok masuk " + s.getNoBatch() + ": " + alasan, saved.getId());
        return saved;
    }

    public Map<String, Integer> hitungStokSummary(LocalDate from, LocalDate to) {
        List<StokMasuk> verified = findStocksCountedInInventory().stream()
            .filter(s -> isWithinRange(s.getTanggalMasuk(), from, to))
            .toList();
        int totalMasuk = 0, totalRusak = 0;
        for (StokMasuk s : verified) {
            // Samakan dengan card "Stok Masuk" dashboard: total unit masuk (gross).
            totalMasuk += safe(s.getTotalMasuk());
            totalRusak  += safe(s.getTotalRusak());
        }
        Map<String, Integer> map = new HashMap<>();
        map.put("totalMasuk", totalMasuk);
        map.put("totalRusak",  totalRusak);
        return map;
    }

    public Map<String, Object> hitungKomposisiStokGudang() {
        Map<String, List<UkuranBarang>> ukuranByJenis = new LinkedHashMap<>();
        Map<String, Integer> stokDasarPerKategori = new LinkedHashMap<>();
        Map<String, Integer> stokTersediaPerKategori = new LinkedHashMap<>();
        int totalStokDasar = 0;
        int totalStokTertahan = 0;
        int totalStokLunas = 0;

        for (JenisBarang jenis : JenisBarang.getAll()) {
            List<UkuranBarang> ukuranList = UkuranBarang.getByJenis(jenis.getId());
            ukuranByJenis.put(jenis.getId(), ukuranList);
            for (UkuranBarang ukuran : ukuranList) {
                String key = buildKategoriKey(jenis.getId(), ukuran.getId());
                stokDasarPerKategori.put(key, 0);
                stokTersediaPerKategori.put(key, 0);
            }
        }

        // Agregasi Mongo: hanya jumlah per kategori yang dikirim, bukan seluruh dokumen.
        Map<String, Integer> stokBagus = stokBagusPerKategori();
        for (Map.Entry<String, Integer> entry : stokBagus.entrySet()) {
            String key = entry.getKey();
            int jumlahBagus = entry.getValue();
            if (jumlahBagus <= 0 || !stokDasarPerKategori.containsKey(key)) continue;
            stokDasarPerKategori.merge(key, jumlahBagus, Integer::sum);
            stokTersediaPerKategori.merge(key, jumlahBagus, Integer::sum);
            totalStokDasar += jumlahBagus;
        }

        Map<String, Integer> bonKirim = bonKirimPerKategori(false, null, null);
        Map<String, Integer> bonLunas = bonKirimPerKategori(true, null, null);
        for (String key : stokTersediaPerKategori.keySet()) {
            int kirim = bonKirim.getOrDefault(key, 0);
            int lunas = bonLunas.getOrDefault(key, 0);
            stokTersediaPerKategori.merge(key, -kirim, Integer::sum);
            totalStokLunas += lunas;
            totalStokTertahan += (kirim - lunas);
        }

        List<Map<String, Object>> rincianJenis = new ArrayList<>();
        int totalStokTersedia = 0;
        for (JenisBarang jenis : JenisBarang.getAll()) {
            List<Map<String, Object>> kategoriList = new ArrayList<>();
            int totalStokDasarJenis = 0;
            int totalStokTersediaJenis = 0;

            for (UkuranBarang ukuran : ukuranByJenis.getOrDefault(jenis.getId(), List.of())) {
                String key = buildKategoriKey(jenis.getId(), ukuran.getId());
                int stokDasarKategori = Math.max(0, stokDasarPerKategori.getOrDefault(key, 0));
                int stokTersediaKategori = Math.max(0, stokTersediaPerKategori.getOrDefault(key, 0));
                totalStokDasarJenis += stokDasarKategori;
                totalStokTersediaJenis += stokTersediaKategori;

                Map<String, Object> kategori = new LinkedHashMap<>();
                kategori.put("nama", ukuran.getNama());
                kategori.put("stokDasar", stokDasarKategori);
                kategori.put("stokTersedia", stokTersediaKategori);
                kategori.put("boxTersedia", stokTersediaKategori / 30);
                kategori.put("unitTersedia", stokTersediaKategori % 30);
                kategori.put("boxDasar", stokDasarKategori / 30);
                kategori.put("unitDasar", stokDasarKategori % 30);
                kategoriList.add(kategori);
            }

            totalStokTersedia += totalStokTersediaJenis;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("jenis", jenis.getNama());
            item.put("totalKategori", kategoriList.size());
            item.put("kategoriList", kategoriList);
            item.put("stokDasar", totalStokDasarJenis);
            item.put("stokTersedia", totalStokTersediaJenis);
            rincianJenis.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalJenis", JenisBarang.getAll().size());
        result.put("totalKategori", stokDasarPerKategori.size());
        result.put("totalStokDasar", totalStokDasar);
        result.put("totalStokTertahan", totalStokTertahan);
        result.put("totalStokLunas", totalStokLunas);
        int stokTersediaAman = Math.max(0, totalStokTersedia);
        result.put("totalStokTersedia", stokTersediaAman);
        result.put("totalBoxTersedia", stokTersediaAman / 30);
        result.put("totalUnitTersedia", stokTersediaAman % 30);
        result.put("totalBoxDasar", totalStokDasar / 30);
        result.put("totalUnitDasar", totalStokDasar % 30);
        result.put("totalBoxTertahan", totalStokTertahan / 30);
        result.put("totalUnitTertahan", totalStokTertahan % 30);
        result.put("totalBoxLunas", totalStokLunas / 30);
        result.put("totalUnitLunas", totalStokLunas % 30);
        result.put("rincianJenis", rincianJenis);
        return result;
    }

    public int getStokTersedia(String jenisId, String ukuranId, String excludePerjalananId) {
        return Math.max(0, hitungStokTersediaPerKategori(excludePerjalananId, null)
            .getOrDefault(buildKategoriKey(jenisId, ukuranId), 0));
    }

    public Map<String, Integer> hitungStokTersediaPerKategori(String excludePerjalananId) {
        return hitungStokTersediaPerKategori(excludePerjalananId, null);
    }

    public Map<String, Integer> hitungStokTersediaPerKategori(String excludePerjalananId, String excludeBonId) {
        Map<String, Integer> stokTersediaPerKategori = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : stokBagusPerKategori().entrySet()) {
            if (entry.getValue() > 0) {
                stokTersediaPerKategori.merge(entry.getKey(), entry.getValue(), Integer::sum);
            }
        }
        for (Map.Entry<String, Integer> entry : bonKirimPerKategori(false, excludePerjalananId, excludeBonId).entrySet()) {
            stokTersediaPerKategori.merge(entry.getKey(), -entry.getValue(), Integer::sum);
        }
        return stokTersediaPerKategori;
    }

    /** Total unit bagus per kategori dari stok masuk DIVERIFIKASI (agregasi Mongo). */
    private Map<String, Integer> stokBagusPerKategori() {
        Aggregation agg = Aggregation.newAggregation(
            Aggregation.match(Criteria.where("status").is("DIVERIFIKASI")),
            Aggregation.unwind("items"),
            Aggregation.project()
                .and("items.jenis_barang").as("jenis")
                .and("items.ukuran_barang").as("ukuran")
                .and("items.jumlah_bagus").as("bagus"),
            Aggregation.group("jenis", "ukuran").sum("bagus").as("total")
        );
        return bacaHasilAgregasi(mongoTemplate.aggregate(agg, "stok_masuk", Document.class).getMappedResults());
    }

    /** Total unit terkirim per kategori dari bon aktif (opsional hanya yang lunas terverifikasi). */
    private Map<String, Integer> bonKirimPerKategori(boolean hanyaLunas, String excludePerjalananId, String excludeBonId) {
        Criteria crit = Criteria.where("perjalanan_status").nin("DITOLAK", "DIBATALKAN");
        if (excludePerjalananId != null && !excludePerjalananId.isBlank()) {
            crit = crit.and("perjalanan_id").ne(excludePerjalananId);
        }
        if (excludeBonId != null && !excludeBonId.isBlank()) {
            try {
                crit = crit.and("_id").ne(new org.bson.types.ObjectId(excludeBonId));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (hanyaLunas) {
            crit = crit.and("pembayaran.status_pembayaran").is("Lunas")
                .and("pembayaran.status_verifikasi_pelunasan").is("TERVERIFIKASI");
        }
        Aggregation agg = Aggregation.newAggregation(
            Aggregation.match(crit),
            Aggregation.unwind("items"),
            Aggregation.project()
                .and("items.jenis_barang").as("jenis")
                .and("items.ukuran_barang").as("ukuran")
                .and("items.jumlah_kirim").as("kirim"),
            Aggregation.group("jenis", "ukuran").sum("kirim").as("total")
        );
        return bacaHasilAgregasi(mongoTemplate.aggregate(agg, "bon", Document.class).getMappedResults());
    }

    private Map<String, Integer> bacaHasilAgregasi(List<Document> hasil) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Document d : hasil) {
            Document id = d.get("_id", Document.class);
            if (id == null) continue;
            String jenis = id.getString("jenis");
            String ukuran = id.getString("ukuran");
            if (jenis == null || ukuran == null) continue;
            int total = d.get("total") instanceof Number n ? n.intValue() : 0;
            map.merge(buildKategoriKey(jenis, ukuran), total, Integer::sum);
        }
        return map;
    }

    private List<StokMasuk> findStocksCountedInInventory() {
        return repo.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
            .filter(item -> "DIVERIFIKASI".equals(item.getStatus()))
            .toList();
    }

    // ---- Helpers ----

    private List<ItemStokMasuk> buildItems(List<ItemStokMasukRequest> reqs) {
        List<ItemStokMasuk> result = new ArrayList<>();
        for (ItemStokMasukRequest req : reqs) {
            int masuk = safe(req.getJumlahMasuk());
            if (masuk <= 0) {
                continue;
            }
            String jenisBarangNama = JenisBarang.getAll().stream()
                .filter(j -> j.getId().equals(req.getJenisBarang()))
                .map(JenisBarang::getNama).findFirst().orElse(req.getJenisBarang());

            String ukuranBarangNama = UkuranBarang.getAll().stream()
                .filter(u -> u.getId().equals(req.getUkuranBarang()))
                .map(UkuranBarang::getNama).findFirst().orElse(req.getUkuranBarang());

            int pecah = safe(req.getJumlahPecah());
            int busuk = safe(req.getJumlahBusuk());
            int retak = safe(req.getJumlahRetak());
            int bagus = Math.max(0, masuk - pecah - busuk - retak);

            ItemStokMasuk item = new ItemStokMasuk();
            item.setJenisBarang(req.getJenisBarang());
            item.setJenisBarangNama(jenisBarangNama);
            item.setUkuranBarang(req.getUkuranBarang());
            item.setUkuranBarangNama(ukuranBarangNama);
            item.setJumlahMasuk(masuk);
            item.setJumlahPecah(pecah);
            item.setJumlahBusuk(busuk);
            item.setJumlahRetak(retak);
            item.setJumlahBagus(bagus);
            item.setKeterangan(req.getKeterangan());
            result.add(item);
        }
        return result;
    }

    private String generateNoBatch() {
        String prefix = "SM-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-";
        long seq = sequenceCounterService.nextValue("stok_masuk_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE));
        return prefix + String.format("%03d", seq);
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.isAuthenticated()) ? auth.getName() : "system";
    }

    private int safe(Integer v) { return v != null ? v : 0; }

    private boolean containsIgnoreCase(String source, String keyword) {
        return source != null && keyword != null && source.toLowerCase().contains(keyword.trim().toLowerCase());
    }

    private boolean isWithinRange(LocalDate target, LocalDate from, LocalDate to) {
        if (target == null) {
            return false;
        }
        return (from == null || !target.isBefore(from)) && (to == null || !target.isAfter(to));
    }

    private String buildKategoriKey(String jenisId, String ukuranId) {
        return (jenisId != null ? jenisId : "-") + "::" + (ukuranId != null ? ukuranId : "-");
    }

    private boolean canEditOrDelete(StokMasuk stok) {
        return stok != null && ("PENDING".equals(stok.getStatus()) || "DITOLAK".equals(stok.getStatus()));
    }

    private boolean canEdit(StokMasuk stok) {
        return stok != null && ("PENDING".equals(stok.getStatus())
            || "DITOLAK".equals(stok.getStatus())
            || "DIVERIFIKASI".equals(stok.getStatus())
            || "DIREVISI".equals(stok.getStatus()));
    }

    private void appendVerificationLog(StokMasuk stok, String aksi, String status, String pesan, String username, LocalDateTime waktu,
                                       List<ItemStokMasuk> itemsSebelum, List<ItemStokMasuk> itemsSesudah) {
        if (stok.getRiwayatVerifikasi() == null) {
            stok.setRiwayatVerifikasi(new ArrayList<>());
        }
        StokMasukVerifikasiLog log = new StokMasukVerifikasiLog();
        log.setAksi(aksi);
        log.setStatus(status);
        log.setPesan(pesan);
        log.setItemsSebelum(copyItems(itemsSebelum));
        log.setItemsSesudah(copyItems(itemsSesudah));
        log.setDiprosesOleh(username);
        log.setDiprosesAt(waktu != null ? waktu : LocalDateTime.now());
        stok.getRiwayatVerifikasi().add(0, log);
    }

    private boolean shouldUseDraftRevisionFlow(StokMasuk stok, String previousStatus) {
        return "DIVERIFIKASI".equals(previousStatus)
            || "DIREVISI".equals(previousStatus)
            || ("DITOLAK".equals(previousStatus) && hasDraftData(stok));
    }

    private boolean hasDraftData(StokMasuk stok) {
        return stok != null && (
            stok.getDraftTanggalMasuk() != null
                || (stok.getDraftItems() != null && !stok.getDraftItems().isEmpty())
                || stok.getDraftFotoPath() != null
                || stok.getDraftCatatan() != null
        );
    }

    private void saveDraftRevision(StokMasuk stok,
                                   StokMasukRequest req,
                                   List<ItemStokMasuk> items,
                                   int totalMasuk,
                                   int totalPecah,
                                   int totalBusuk,
                                   int totalRetak,
                                   int totalRusak,
                                   MultipartFile foto) {
        boolean sedangEditDraft = "DIREVISI".equalsIgnoreCase(stok.getStatus()) && hasDraftData(stok);
        List<ItemStokMasuk> itemsSebelum = sedangEditDraft ? copyItems(stok.getDraftItems()) : copyItems(stok.getItems());
        LocalDate draftTanggal = req.getTanggalMasuk() != null ? req.getTanggalMasuk() : stok.getTanggalMasuk();
        stok.setDraftTanggalMasuk(draftTanggal);
        stok.setDraftItems(items);
        stok.setDraftTotalMasuk(totalMasuk);
        stok.setDraftTotalPecah(totalPecah);
        stok.setDraftTotalBusuk(totalBusuk);
        stok.setDraftTotalRetak(totalRetak);
        stok.setDraftTotalRusak(totalRusak);
        stok.setDraftTotalBagus(Math.max(0, totalMasuk - totalRusak));
        stok.setDraftCatatan(req.getCatatan());
        stok.setStatus("DIREVISI");
        stok.setAlasanPenolakan(null);
        stok.setRevisiDiajukanOleh(currentUsername());
        stok.setRevisiDiajukanAt(LocalDateTime.now());

        if (foto != null && !foto.isEmpty()) {
            if (stok.getDraftFotoPath() != null && !stok.getDraftFotoPath().equals(stok.getFotoPath())) {
                uploadStorageService.deleteIfExists(stok.getDraftFotoPath());
            }
            stok.setDraftFotoPath(uploadStorageService.save("stok", stok.getNoBatch(), foto, draftTanggal));
        } else if (stok.getDraftFotoPath() == null || stok.getDraftFotoPath().isBlank()) {
            stok.setDraftFotoPath(stok.getFotoPath());
        }

        appendVerificationLog(stok, sedangEditDraft ? "EDIT_DRAFT_REVISI" : "AJUKAN_REVISI", "DIREVISI",
            sedangEditDraft ? "Draft revisi stok masuk diperbarui sebelum diverifikasi" : "Perubahan stok masuk disimpan sebagai draft revisi dan menunggu verifikasi ulang",
            stok.getRevisiDiajukanOleh(), stok.getRevisiDiajukanAt(), itemsSebelum, items);
    }

    private void applyDraftToActive(StokMasuk stok) {
        String currentFotoPath = stok.getFotoPath();
        String draftFotoPath = stok.getDraftFotoPath();

        stok.setTanggalMasuk(stok.getDraftTanggalMasuk() != null ? stok.getDraftTanggalMasuk() : stok.getTanggalMasuk());
        stok.setItems(stok.getDraftItems() != null ? stok.getDraftItems() : stok.getItems());
        stok.setTotalMasuk(stok.getDraftTotalMasuk() != null ? stok.getDraftTotalMasuk() : stok.getTotalMasuk());
        stok.setTotalPecah(stok.getDraftTotalPecah() != null ? stok.getDraftTotalPecah() : stok.getTotalPecah());
        stok.setTotalBusuk(stok.getDraftTotalBusuk() != null ? stok.getDraftTotalBusuk() : stok.getTotalBusuk());
        stok.setTotalRetak(stok.getDraftTotalRetak() != null ? stok.getDraftTotalRetak() : stok.getTotalRetak());
        stok.setTotalRusak(stok.getDraftTotalRusak() != null ? stok.getDraftTotalRusak() : stok.getTotalRusak());
        stok.setTotalBagus(stok.getDraftTotalBagus() != null ? stok.getDraftTotalBagus() : stok.getTotalBagus());
        stok.setCatatan(stok.getDraftCatatan() != null ? stok.getDraftCatatan() : stok.getCatatan());
        stok.setFotoPath(draftFotoPath != null ? draftFotoPath : currentFotoPath);

        if (currentFotoPath != null && draftFotoPath != null && !currentFotoPath.equals(draftFotoPath)) {
            uploadStorageService.deleteIfExists(currentFotoPath);
        }
        clearDraftData(stok);
    }

    private void clearDraftData(StokMasuk stok) {
        stok.setDraftTanggalMasuk(null);
        stok.setDraftItems(null);
        stok.setDraftTotalMasuk(null);
        stok.setDraftTotalPecah(null);
        stok.setDraftTotalBusuk(null);
        stok.setDraftTotalRetak(null);
        stok.setDraftTotalRusak(null);
        stok.setDraftTotalBagus(null);
        stok.setDraftFotoPath(null);
        stok.setDraftCatatan(null);
        stok.setRevisiDiajukanOleh(null);
        stok.setRevisiDiajukanAt(null);
    }

    private List<ItemStokMasuk> copyItems(List<ItemStokMasuk> source) {
        if (source == null) return new ArrayList<>();
        List<ItemStokMasuk> result = new ArrayList<>();
        for (ItemStokMasuk item : source) {
            if (item != null) {
                ItemStokMasuk copy = new ItemStokMasuk();
                copy.setJenisBarang(item.getJenisBarang());
                copy.setJenisBarangNama(item.getJenisBarangNama());
                copy.setUkuranBarang(item.getUkuranBarang());
                copy.setUkuranBarangNama(item.getUkuranBarangNama());
                copy.setJumlahMasuk(item.getJumlahMasuk());
                copy.setJumlahPecah(item.getJumlahPecah());
                copy.setJumlahBusuk(item.getJumlahBusuk());
                copy.setJumlahRetak(item.getJumlahRetak());
                copy.setJumlahBagus(item.getJumlahBagus());
                copy.setKeterangan(item.getKeterangan());
                result.add(copy);
            }
        }
        return result;
    }
}
