package org.delcom.ifs25002springbootmonitoringp3k.domain.entity;

public enum MedicineSort {
    NEWEST("Terbaru"),
    NAME("Nama A-Z"),
    STOCK("Stok terendah"),
    EXPIRY("Kedaluwarsa terdekat");

    private final String label;

    MedicineSort(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
