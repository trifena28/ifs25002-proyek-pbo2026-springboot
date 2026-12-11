package org.delcom.ifs25002springbootmonitoringp3k.domain.port;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;

import java.util.List;

/**
 * Port AI untuk menerjemahkan keluhan gejala menjadi saran obat P3K.
 */
public interface SymptomAiService {

    List<SymptomRecommendation> analyze(String symptoms);
}
