package org.delcom.ifs25002springbootmonitoringp3k.domain.entity;

public record ProcurementSuggestion(
        String name,
        String category,
        String unit,
        int suggestedQuantity,
        String reason) {

    public boolean isValid() {
        return hasText(name)
                && hasText(category)
                && hasText(unit)
                && suggestedQuantity > 0;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
