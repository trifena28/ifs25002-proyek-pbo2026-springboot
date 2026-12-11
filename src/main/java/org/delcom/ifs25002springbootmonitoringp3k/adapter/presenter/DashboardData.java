package org.delcom.ifs25002springbootmonitoringp3k.adapter.presenter;

import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.InventorySummary;
import org.delcom.ifs25002springbootmonitoringp3k.domain.entity.Medicine;

import java.util.List;

public record DashboardData(
        InventorySummary summary,
        List<Medicine> medicines,
        List<String> categories) {
}
