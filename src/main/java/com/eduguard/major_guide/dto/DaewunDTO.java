package com.eduguard.major_guide.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor  // 기본 생성자
@AllArgsConstructor // 모든 필드를 포함한 생성자
public class DaewunDTO {
    private int age;          // 대운이 시작되는 나이 (X축 데이터: 7, 17, 27...)
    private int score;        // 해당 대운의 운세 강도 (Y축 데이터: 0~100)
    private String title;     // 대운의 명칭 (예: "갑자", "을축")
    private String element;   // 해당 대운의 오행 기운 (색상 지정용: "木", "火" 등)
    private String description; // 해당 대운의 한 줄 요약 (툴팁용)
}
