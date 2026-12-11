package org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.MedicineSort;
import org.delcom.ifs25002springbootmonitoringp3k.usecase.MedicineUseCase;

/**
 * Menyusun data yang dibutuhkan satu layar dashboard.
 */
public class DashboardPresenter {

    private final MedicineUseCase medicineUseCase;

    public DashboardPresenter(MedicineUseCase medicineUseCase) {
        this.medicineUseCase = medicineUseCase;
    }

    public DashboardData load(String query, String category, MedicineSort sort) {
        return new DashboardData(
                medicineUseCase.summary(),
                medicineUseCase.search(query, category, sort),
                medicineUseCase.categories());
    }
}
