package com.eduguard.major_guide.utils;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class SajuCalculator {

    // 천간과 지지 배열
    private static final String[] GAN = {"갑", "을", "병", "정", "무", "기", "경", "신", "임", "계"};
    private static final String[] JI = {"자", "축", "인", "묘", "진", "사", "오", "미", "신", "유", "술", "해"};

    /**
     * 특정 날짜의 일주(日柱)를 계산합니다.
     * 기준일: 1900년 1월 1일 (갑술일 - 정확한 보정치 적용)
     */
    public static String getIlju(String birthDate) {
        LocalDate baseDate = LocalDate.of(1900, 1, 1);
        LocalDate targetDate = LocalDate.parse(birthDate);

        // 두 날짜 사이의 총 일수 차이 계산
        long diffDays = ChronoUnit.DAYS.between(baseDate, targetDate);

        // 1900년 1월 1일은 '갑술(甲戌)'일입니다.
        // 갑(0), 술(10) 이므로 각각의 인덱스에 경과일을 더해 60갑자 순환 적용
        int ganIdx = (int) ((0 + diffDays) % 10);
        int jiIdx = (int) ((10 + diffDays) % 12);

        // 음수 처리 (기준일 이전 날짜일 경우 대비)
        if (ganIdx < 0) ganIdx += 10;
        if (jiIdx < 0) jiIdx += 12;

        return GAN[ganIdx] + JI[jiIdx];
    }

    /**
     * 일주에서 일간(나의 본질)만 추출합니다.
     */
    public static String getIlgan(String birthDate) {
        String ilju = getIlju(birthDate);
        return ilju.substring(0, 1);
    }
}