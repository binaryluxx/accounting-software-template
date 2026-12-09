package com.accounting.template.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PerjalananRequest {

    @NotNull(message = "Tanggal berangkat wajib diisi")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate tanggalBerangkat;

    private String keterangan;

    @NotBlank(message = "Pengantaran via wajib dipilih")
    private String modaTransportasi;

    @Valid
    private List<ItemPerjalananRequest> items = new ArrayList<>();

    private List<String> selectedBonIds = new ArrayList<>();

    private String dokumentasiPath;

    private Double bbmLiter;
    private Long bbmHargaPerLiter;
    private Integer odometerAwal;
    private Integer odometerAkhir;
    private Double jarakAktualKm;
    private Double estimasiJarakKm;

    public PerjalananRequest() {}

    public LocalDate getTanggalBerangkat() { return tanggalBerangkat; }
    public void setTanggalBerangkat(LocalDate tanggalBerangkat) { this.tanggalBerangkat = tanggalBerangkat; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }

    public String getModaTransportasi() {
        return modaTransportasi;
    }

    public void setModaTransportasi(String modaTransportasi) {
        this.modaTransportasi = modaTransportasi;
    }

    public List<ItemPerjalananRequest> getItems() { return items; }
    public void setItems(List<ItemPerjalananRequest> items) { this.items = items; }

    public List<String> getSelectedBonIds() { return selectedBonIds; }
    public void setSelectedBonIds(List<String> selectedBonIds) { this.selectedBonIds = selectedBonIds; }

    public String getDokumentasiPath() { return dokumentasiPath; }
    public void setDokumentasiPath(String dokumentasiPath) { this.dokumentasiPath = dokumentasiPath; }

    public Double getBbmLiter() { return bbmLiter; }
    public void setBbmLiter(Double bbmLiter) { this.bbmLiter = bbmLiter; }

    public Long getBbmHargaPerLiter() { return bbmHargaPerLiter; }
    public void setBbmHargaPerLiter(Long bbmHargaPerLiter) { this.bbmHargaPerLiter = bbmHargaPerLiter; }

    public Integer getOdometerAwal() { return odometerAwal; }
    public void setOdometerAwal(Integer odometerAwal) { this.odometerAwal = odometerAwal; }

    public Integer getOdometerAkhir() { return odometerAkhir; }
    public void setOdometerAkhir(Integer odometerAkhir) { this.odometerAkhir = odometerAkhir; }

    public Double getJarakAktualKm() { return jarakAktualKm; }
    public void setJarakAktualKm(Double jarakAktualKm) { this.jarakAktualKm = jarakAktualKm; }

    public Double getEstimasiJarakKm() { return estimasiJarakKm; }
    public void setEstimasiJarakKm(Double estimasiJarakKm) { this.estimasiJarakKm = estimasiJarakKm; }

    @Override
    public String toString() {
        return "PerjalananRequest{items=" + (items != null ? items.size() : 0) + "}";
    }
}
