package com.example.aitest.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisReport {

    private String summary;
    private String basicAnalysis;
    private String technicalAnalysis;
    private String riskWarning;
    private String recommendation;
    private Double confidence;
    private List<String> sources;
}
