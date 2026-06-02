package com.campus.asset.service;

import com.campus.asset.repository.OperationLogRepository;
import com.campus.asset.repository.StatisticsRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatisticsService {
    private final StatisticsRepository statisticsRepository;
    private final OperationLogRepository logRepository;

    public StatisticsService(StatisticsRepository statisticsRepository, OperationLogRepository logRepository) {
        this.statisticsRepository = statisticsRepository;
        this.logRepository = logRepository;
    }

    public Map<String, Object> dashboard() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("overview", statisticsRepository.overview());
        data.put("assetStatus", normalizeValue(statisticsRepository.assetStatus()));
        data.put("categoryAssets", normalizeValue(statisticsRepository.categoryAssets()));
        data.put("borrowTrend", normalizeValue(statisticsRepository.borrowTrend()));
        data.put("repairStatus", normalizeValue(statisticsRepository.repairStatus()));
        data.put("popularAssets", normalizeValue(statisticsRepository.popularAssets()));
        data.put("riskAssets", normalizeValue(statisticsRepository.riskAssets()));
        data.put("categoryValue", normalizeValue(statisticsRepository.categoryValue()));
        data.put("repairCostTrend", normalizeValue(statisticsRepository.repairCostTrend()));
        data.put("turnoverRanking", normalizeValue(statisticsRepository.turnoverRanking()));
        data.put("overdueRanking", normalizeValue(statisticsRepository.overdueRanking()));
        data.put("operationLogs", logRepository.latest(8));
        return data;
    }

    private List<Map<String, Object>> normalizeValue(List<Map<String, Object>> rows) {
        rows.forEach(row -> {
            if (row.containsKey("metricValue")) {
                row.put("value", row.remove("metricValue"));
            }
        });
        return rows;
    }
}
