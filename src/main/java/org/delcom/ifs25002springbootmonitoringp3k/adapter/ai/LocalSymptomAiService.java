package org.delcom.ifs25002springbootmonitoringp3k.adapter.ai;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.SymptomRecommendation;
import org.delcom.ifs25002springbootmonitoringp3k.domain.port.SymptomAiService;
import org.delcom.ifs25002springbootmonitoringp3k.domain.repository.MedicineRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Mode AI lokal untuk konsultasi gejala. Aturan sengaja deterministik agar
 * aplikasi tetap bisa memberi saran saat tidak ada OPENAI_KEY.
 */
public class LocalSymptomAiService implements SymptomAiService {

    static final int MAX_RECOMMENDATIONS = 5;
    static final String SYMPTOM_MARKER = "Gejala yang dialami pengguna:";
    static final String INVENTORY_MARKER = "Konteks inventaris";
    static final String DEFAULT_WARNING =
            "Bukan pengganti diagnosis dokter. Hentikan pemakaian bila muncul reaksi alergi.";

    private static final List<SymptomRule> RULES = List.of(
            new SymptomRule("Paracetamol", "Analgesik", "tablet",
                    "1 tablet (500 mg), 3x sehari sesudah makan",
                    "Membantu menurunkan demam dan meredakan nyeri ringan.",
                    "Jangan melebihi 4 gram per hari. Hindari bila ada gangguan hati.",
                    List.of("demam", "panas", "menggigil", "sakit kepala", "pusing", "nyeri kepala")),
            new SymptomRule("Antasida", "Saluran Cerna", "tablet",
                    "1–2 tablet, 3x sehari sebelum makan atau saat keluhan muncul",
                    "Membantu meredakan nyeri lambung, mual, dan asam lambung berlebih.",
                    "Bila keluhan berlanjut lebih dari 2 minggu, periksa ke dokter.",
                    List.of("maag", "lambung", "mual", "muntah", "asam lambung",
                            "nyeri perut", "heartburn")),
            new SymptomRule("Saline Nasal Spray", "Batuk & Flu", "botol",
                    "Semprotkan 1–2 kali pada tiap lubang hidung, 2–3x sehari",
                    "Membantu melegakan hidung tersumbat dan membersihkan rongga hidung.",
                    "Gunakan sesuai petunjuk. Hentikan bila timbul iritasi.",
                    List.of("batuk", "pilek", "flu", "bersin", "tenggorokan",
                            "hidung tersumbat", "hidung mampet")),
            new SymptomRule("Oralit", "Cairan & Elektrolit", "sachet",
                    "1 sachet dilarutkan dalam 200 ml air, diminum sesuai kebutuhan",
                    "Membantu mengganti cairan dan elektrolit saat diare.",
                    "Segera ke fasilitas kesehatan bila diare disertai dehidrasi berat.",
                    List.of("diare", "mencret", "dehidrasi", "bab cair")),
            new SymptomRule("Povidone Iodine", "Antiseptik", "botol",
                    "Oleskan pada luka bersih 2–3x sehari",
                    "Antiseptik untuk mencegah infeksi pada luka ringan.",
                    "Jangan digunakan pada luka bakar luas atau luka dalam.",
                    List.of("luka", "gores", "lecet", "berdarah", "infeksi kulit")),
            new SymptomRule("Zinc", "Vitamin & Suplemen", "tablet",
                    "1 tablet sehari selama 10–14 hari",
                    "Membantu mempercepat pemulihan diare dan menjaga daya tahan tubuh.",
                    "Ikuti aturan pakai. Konsultasikan bila diare berlangsung lebih dari 3 hari.",
                    List.of("diare", "mencret", "bab cair")),
            new SymptomRule("Cetirizine 10 mg", "Alergi", "tablet",
                    "1 tablet sehari",
                    "Membantu meredakan gatal, bersin, dan reaksi alergi ringan.",
                    "Dapat menyebabkan kantuk. Hindari mengemudi setelah minum.",
                    List.of("gatal", "alergi", "biduran", "ruam", "bersin")),
            new SymptomRule("Ibuprofen 200 mg", "Analgesik", "strip",
                    "1 tablet, 3x sehari sesudah makan",
                    "Meredakan nyeri ringan hingga sedang seperti sakit gigi, nyeri haid, atau nyeri otot.",
                    "Jangan diminum saat perut kosong. Hindari bila ada gangguan lambung.",
                    List.of("sakit gigi", "nyeri haid", "nyeri otot", "pegal", "keseleo", "terkilir")),
            new SymptomRule("Simethicone", "Saluran Cerna", "tablet",
                    "1 tablet, 3x sehari sesudah makan",
                    "Membantu meredakan perut kembung dan begah akibat gas.",
                    "Bila keluhan menetap, periksa ke dokter untuk penyebabnya.",
                    List.of("kembung", "begah", "gas", "perut penuh")),
            new SymptomRule("Loratadine 10 mg", "Alergi", "tablet",
                    "1 tablet sehari",
                    "Membantu meredakan alergi dan bersin dengan efek kantuk lebih ringan.",
                    "Hentikan bila muncul reaksi alergi. Konsultasikan pada ibu hamil.",
                    List.of("alergi", "bersin", "biduran")),
            new SymptomRule("Calamine Lotion", "Kulit", "botol",
                    "Oleskan pada kulit yang gatal 2–3x sehari",
                    "Membantu menenangkan gatal dan ruam kulit ringan.",
                    "Jangan digunakan pada luka terbuka atau kulit yang terinfeksi.",
                    List.of("gatal", "ruam", "serangga")),
            new SymptomRule("NaCl 0,9% Steril", "Antiseptik", "botol",
                    "Gunakan secukupnya untuk membersihkan luka",
                    "Membantu membersihkan kotoran pada luka sebelum dibalut.",
                    "Gunakan cairan steril dan buang sisa yang sudah dipakai.",
                    List.of("cuci luka", "bersihkan luka", "luka kotor")),
            new SymptomRule("Kompres Dingin Instan", "Pertolongan Pertama", "pcs",
                    "Aktifkan sesuai petunjuk, tempelkan 10–15 menit",
                    "Membantu mengurangi bengkak dan memar pada cedera ringan.",
                    "Jangan tempelkan langsung pada kulit terlalu lama atau pada luka terbuka.",
                    List.of("memar", "bengkak", "keseleo", "terkilir"))
    );

    private final MedicineRepository medicineRepository;

    public LocalSymptomAiService(MedicineRepository medicineRepository) {
        this.medicineRepository = medicineRepository;
    }

    @Override
    public List<SymptomRecommendation> analyze(String symptoms) {
        String text = extractSymptoms(symptoms).toLowerCase(Locale.ROOT);
        List<Medicine> inventory = medicineRepository.findAll();
        List<SymptomRecommendation> results = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (SymptomRule rule : RULES) {
            if (results.size() >= MAX_RECOMMENDATIONS) {
                break;
            }
            if (matches(text, rule)) {
                SymptomRecommendation recommendation = recommendationFor(rule, inventory);
                if (seen.add(recommendation.medicineName().toLowerCase(Locale.ROOT))) {
                    results.add(recommendation);
                }
            }
        }
        if (results.isEmpty()) {
            results.add(fallback(inventory));
        }
        return results;
    }

    /**
     * Use case mengirim prompt yang sudah diperkaya konteks inventaris. Mode lokal
     * hanya boleh mencocokkan keluhan pengguna, bukan nama/kategori obat di konteks.
     */
    static String extractSymptoms(String prompt) {
        String text = prompt == null ? "" : prompt;
        int start = text.indexOf(SYMPTOM_MARKER);
        if (start < 0) {
            return text;
        }
        String extracted = text.substring(start + SYMPTOM_MARKER.length());
        int end = extracted.indexOf(INVENTORY_MARKER);
        if (end >= 0) {
            extracted = extracted.substring(0, end);
        }
        return extracted;
    }

    private boolean matches(String text, SymptomRule rule) {
        return rule.keywords().stream().anyMatch(text::contains);
    }

    private SymptomRecommendation recommendationFor(SymptomRule rule, List<Medicine> inventory) {
        Optional<Medicine> byName = inventory.stream()
                .filter(medicine -> nameMatches(medicine, rule))
                .findFirst();
        Optional<Medicine> match = byName.isPresent()
                ? byName
                : inventory.stream().filter(medicine -> categoryMatches(medicine, rule)).findFirst();
        if (match.isPresent()) {
            Medicine medicine = match.get();
            return new SymptomRecommendation(medicine.name(), medicine.category(), medicine.unit(),
                    rule.dosage(), rule.reason(), rule.warning(), medicine.stock());
        }
        return new SymptomRecommendation(rule.medicineName(), rule.category(), rule.unit(),
                rule.dosage(), rule.reason(), rule.warning(), 0);
    }

    private boolean nameMatches(Medicine medicine, SymptomRule rule) {
        String name = medicine.name().toLowerCase(Locale.ROOT);
        String ruleName = rule.medicineName().toLowerCase(Locale.ROOT);
        return name.contains(ruleName) || ruleName.contains(name);
    }

    private boolean categoryMatches(Medicine medicine, SymptomRule rule) {
        return medicine.category().equalsIgnoreCase(rule.category());
    }

    private SymptomRecommendation fallback(List<Medicine> inventory) {
        Optional<Medicine> vitaminC = inventory.stream()
                .filter(medicine -> medicine.name().toLowerCase(Locale.ROOT).contains("vitamin c"))
                .findFirst();
        return vitaminC.map(medicine -> new SymptomRecommendation(medicine.name(), medicine.category(),
                        medicine.unit(), "1 tablet sehari",
                        "Gejala belum spesifik; vitamin C membantu menjaga daya tahan tubuh.",
                        DEFAULT_WARNING, medicine.stock()))
                .orElseGet(() -> new SymptomRecommendation("Zinc", "Vitamin & Suplemen", "tablet",
                        "1 tablet sehari",
                        "Gejala belum spesifik; Zinc membantu menjaga daya tahan tubuh.",
                        DEFAULT_WARNING, 0));
    }

    private record SymptomRule(String medicineName, String category, String unit, String dosage,
                               String reason, String warning, List<String> keywords) {
    }
}
