package com.eduguard.major_guide.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class SajuResponse {
    private String userName;
    private String recommendedMajor;
    private String personality;

    // 오행 점수 (목, 화, 토, 금, 수)
    private Map<String, Integer> scores;

    // 사주 팔자 표 (년, 월, 일, 시)
    private Map<String, String> sajuTable;

    // 🔥 차트 연동을 위한 핵심 데이터!
    private List<Integer> focusTrend;   // 학습 몰입도 차트 데이터
    private List<Integer> successTrend; // 합격 확률 차트 데이터
}