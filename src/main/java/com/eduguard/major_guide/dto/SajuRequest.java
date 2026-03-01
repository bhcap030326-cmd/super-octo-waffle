package com.eduguard.major_guide.dto;

import lombok.Data;

@Data // Getter, Setter를 한 번에 해결
public class SajuRequest {
    private String name;
    private String birthDate;
    private String birthTime;
    private String gender;
}