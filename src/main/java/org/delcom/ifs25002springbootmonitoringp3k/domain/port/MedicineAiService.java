package org.delcom.ifs25002springbootmonitoringp3k.domain.port;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.ProcurementSuggestion;

import java.util.List;

/**
 * Port integrasi AI untuk rekomendasi pengadaan.
 */
public interface MedicineAiService {

    List<ProcurementSuggestion> generate(String prompt);
}
