package com.eduguard.major_guide.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
/* 기본 생성자
Jackson 라이브러리 -> 프론트엔드에서 보낸 JSON 데이터를 자바 객체로 바꿀 때(역직렬화),
자바는 일단 **빈 객체(기본 생성자)**를 먼저 만든 다음에 값을 채워넣습니다. 이때 기본 생성자가 없으면 객체를 아예 만들지 못하고 에러가 납니다.
JPA/Entity 때문: JPA도 빈 생성자를 필수로 요구합니다.
*/
public class FortuneResponse {

    // 1. 가장 강한 기운 (예: "식상")
    private String strongestSipsin;

    // 2. 십신별 점수 현황 (예: {비겁: 10, 식상: 45, ...})
    // 리액트에서 레이더 차트나 바 차트를 그릴 때 사용합니다.
    private Map<String, Integer> scoreMap;
    private Map<String, Object> bigCycle;

    // 3. 사용자에게 보여줄 친절한 설명
    private String summary;
    private String traits;
    private String growth;
    // 4. 커리어넷 API 검색에 사용할 키워드 (예: "디자인,예술,IT")
    private String recommendKeywords;

    // 생성자 (Service에서 호출할 때 사용)
    public FortuneResponse(String strongestSipsin, Map<String, Integer> scoreMap, Map<String, Object> bigCycle) {
        this.strongestSipsin = strongestSipsin;
        this.scoreMap = scoreMap;
        this.bigCycle = bigCycle;

        // strongestSipsin 값에 따라 설명과 키워드를 자동으로 세팅하는 로직을 추가하면 편합니다.
        setDetailsByStrongest(strongestSipsin);
    }

    private void setDetailsByStrongest(String strongest) {
        switch (strongest) {
            case "식상":
                this.summary = "새로운 세상을 그리는 창의적인 아이디어 뱅크";
                this.traits = "풍부한 표현력, 뛰어난 감각, 넘치는 호기심, 자유로운 영혼";
                this.growth = """
                        당신은 기존의 틀에 박힌 방식보다는 자신만의 새로운 방식을 만들어낼 때 가장 빛이 납니다.  \
                        넘치는 아이디어를 구체적인 결과물로 연결하는 끈기를 더한다면, \
                        예술, 기획, 개발 등 창조적인 분야에서 누구도 흉내 낼 수 없는 독보적인 존재감을 발휘할 것입니다.""";
                this.recommendKeywords = "디자인,광고,요리,소프트웨어,예술";
                break;
            case "재성":
                this.summary = "현실의 가치를 실현하는 결실의 설계자";
                this.traits = "탁월한 현실 감각, 결과 중심적 사고, 치밀한 계획력, 강한 소유독립심"; // 핵심 기질
                this.growth = """
                        당신은 막연한 꿈보다는 눈에 보이는 실질적인 성과를 만들어낼 때 가장 큰 에너지를 얻습니다. \
                        치밀한 분석력과 목표를 향한 추진력을 결합한다면, \
                        어떤 조직에서든 최고의 효율을 뽑아내며 성공적인 결과물을 손에 넣을 운명을 가지고 있습니다.""";
                this.recommendKeywords = "금융,경제,통계,경영,무역";
                break;
            case "관성":
                this.summary = "원칙과 신뢰로 조직을 이끄는 안정적인 리더";
                this.traits = "강한 책임감, 철저한 자기관리, 조직 적응력, 공정함";
                this.growth = """
                        당신은 주어진 역할에 최선을 다하며, 조직의 질서를 세우고 사람들을 화합시키는 데 탁월한 재능이 있습니다.   \
                        "때로는 스스로에게 엄격한 기준이 부담이 될 수 있지만, 그 원칙 덕분에 주변의 두터운 신뢰를 얻습니다.  \
                        "자신의 신념을 믿고 꾸준히 나아간다면, 공직, 경영 관리, 법률 등 체계가 중요한 분야에서 정점에 오를 운명을 가지고 있습니다.""";
                this.recommendKeywords = "행정,법률,보안,경찰,관리";
                break;
            case "인성":
                // 텍스트 블록을 사용하여 구조화
                this.summary = "인(印)의 기운이 머무는 지혜의 등불";
                this.traits = "높은 수용력, 학구열, 인내심, 통찰력"; // 핵심 기질
                this.growth = """
                        당신은 배우고 익히는 과정 자체에서 에너지를 얻습니다. \
                        세상을 향한 따뜻한 시선과 논리적인 사고를 결합한다면, \
                        많은 이들에게 영감을 주는 스승이나 전문가로서 크게 성공할 운명을 가지고 있습니다.""";
                this.recommendKeywords = "교육,상담,연구,인문학,복지";
                break;
            case "비겁":
                this.summary = "스스로 길을 개척하는 당당한 독립가";
                this.traits = "확고한 주관, 강력한 실행력, 승부사 기질, 독립적인 성향";
                this.growth = "당신은 타인의 시선에 흔들리지 않고 자신의 신념을 행동으로 옮길 때 가장 큰 성취감을 느낍니다. " +
                        "주체적인 삶을 살고자 하는 의지가 강해 스스로 목표를 설정하고 달성하는 데 최적화되어 있습니다. " +
                        "이 강한 에너지를 건강한 경쟁과 자기 계발로 승화시킨다면, 전문직, 창업, 스포츠, 전문 기술 분야에서 " +
                        "누구도 넘볼 수 없는 독보적인 위치에 오를 운명을 가지고 있습니다.";
                this.recommendKeywords = "스포츠,영업,창업,정치,전문직";
                break;
        }
    }


}