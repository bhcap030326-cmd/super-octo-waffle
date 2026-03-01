package com.eduguard.major_guide.service;

import com.eduguard.major_guide.dto.SajuRequest;
import com.eduguard.major_guide.dto.FortuneResponse;
import com.eduguard.major_guide.utils.SajuCalculator;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SajuService {

    // 10천간과 12지지 정의
    private final String[] GAN = {"갑", "을", "병", "정", "무", "기", "경", "신", "임", "계"};
    private final String[] JI = {"자", "축", "인", "묘", "진", "사", "오", "미", "신", "유", "술", "해"};
    private final RestTemplate restTemplate;

    // 1. 천간이 어떤 오행인지 알려주는 지도
    private static final Map<String, String> OHAENG_MAP = Map.of(
            "갑", "목", "을", "목",
            "병", "화", "정", "화",
            "무", "토", "기", "토",
            "경", "금", "신", "금",
            "임", "수", "계", "수"
    );

    // 2. 오행의 상생 순서 (거리 계산용)
    private static final List<String> OH_ORDER = List.of("목", "화", "토", "금", "수");

    // 3. 지지를 천간으로 변환해주는 지도 (앞서 배운 것)
    private static final Map<String, String> JIJI_TO_GAN_MAP = Map.ofEntries(
            Map.entry("자", "계"), Map.entry("축", "기"), Map.entry("인", "갑"),
            Map.entry("묘", "을"), Map.entry("진", "무"), Map.entry("사", "병"),
            Map.entry("오", "정"), Map.entry("미", "기"), Map.entry("신", "경"),
            Map.entry("유", "신"), Map.entry("술", "무"), Map.entry("해", "임")
    );

    // 생성자 주입 (가장 권장되는 방식)
    public SajuService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public ResponseEntity<?> analyzeAll(SajuRequest request) {
        // 1. 날짜 데이터 파싱
        String[] dates = request.getBirthDate().split("-");
        int year = Integer.parseInt(dates[0]);
        int month = Integer.parseInt(dates[1]);
        int day = Integer.parseInt(dates[2]);

        // 2. 각 기둥(Pillar) 생성
        String yearGanzi = calculateYearGanzi(year);
        String monthGanzi = calculateMonthGanzi(year, month);

        // 일주 계산 (아까 만든 로직)
        long diffDays = ChronoUnit.DAYS.between(LocalDate.of(1900, 1, 31), LocalDate.of(year, month, day));
        int dayGanIdx = (int) ((0 + diffDays) % 10);
        int dayJiIdx = (int) ((4 + diffDays) % 12);
        String dayGanzi = GAN[dayGanIdx] + JI[dayJiIdx];

        // 시주 계산 (방금 만든 로직)
        String hourGanzi = calculateHourGanzi(dayGanIdx, request.getBirthTime());

        // ---------------------------------------------------------
        // 3. 8글자를 모두 합쳐서 보냅니다)
        // ---------------------------------------------------------
        String totalSaju = yearGanzi + monthGanzi + dayGanzi + hourGanzi;
        Map<String, Integer> scores = calculateFinalScores(totalSaju);

        String topElement = scores.entrySet().stream()
                .max(Comparator.comparing(Map.Entry::getValue)) // 값으로 비교
                .map(Map.Entry::getKey)                         // 키(오행 이름) 추출
                .orElse("earth");
        // ---------------------------------------------------------

        // 4. 결과 조립
        Map<String, Object> response = new HashMap<>();
        response.put("userName", request.getName());
        response.put("dayGan", GAN[dayGanIdx]);
        response.put("sajuTable", Map.of(
                "년주", yearGanzi, "월주", monthGanzi, "일주", dayGanzi, "시주", hourGanzi
        ));
        response.put("scores", scores);         // 오행 에너지 분포
        response.put("topElement", topElement);         // top 오행
        response.put("personality", getDetailedPersonality(GAN[dayGanIdx], month));
        response.put("recommendedMajor", recommendMajor(scores));
        String ilgan = SajuCalculator.getIlgan(request.getBirthDate());
        response.put("ilgan", ilgan);
        response.put("focusTrend", calculateFocusByIlgan(ilgan)); // 일간별 점수 생성 로직 호출
        List<Integer> successTrend = calculateSuccessByIlgan(ilgan);
        response.put("successTrend", successTrend);
        String decisionGuide = generateDecisionGuide(ilgan, successTrend);
        response.put("decisionGuide", decisionGuide);

        response.put("resultKeywords", getKeywords(scores));
        response.put("resultSipsinData", analyzeMySaju(ilgan,topElement));


        return ResponseEntity.ok(response);

    }

    public FortuneResponse analyzeMySaju(String ilgan, String topElement) {
        // 1. 만세력 로직을 통해 8글자를 가져왔다고 가정 (예시 데이터)
        // String ilgan = "갑"; // 나 (일간)

        // 나머지 7글자 (년간, 년지, 월간, 월지, 일지, 시간, 시지)
        // *지지는 본기 천간으로 변환된 상태여야 함 (예: 자 -> 계)

        // 1. 초기화 (작성하신 코드)
        Map<String, Integer> scoreMap = new HashMap<>();
        String[] groups = {"비겁", "식상", "재성", "관성", "인성"};
        for (String g : groups) scoreMap.put(g, 0);

        String[] palja = {"무", "진", "병", "오", "신", "경", "자"};

        // 2. 가중치 설정 (월지 30점, 나머지는 10~15점)
        int[] weights = {10, 10, 10, 30, 15, 10, 15};

        // 3. 점수 누적
        for (int i = 0; i < palja.length; i++) {
            // 지지 변환 로직 (자->계 등)
            String target = JIJI_TO_GAN_MAP.getOrDefault(palja[i], palja[i]);

            // 십신 판별 (비겁, 식상 등)
            String group = determineSipsinGroup(ilgan, target);

            // 기존 점수에 가중치 더하기
            scoreMap.put(group, scoreMap.get(group) + weights[i]);
        }

        // 4. 결과 반환
        String strongest = Collections.max(scoreMap.entrySet(), Map.Entry.comparingByValue()).getKey();

        List<Integer> scores = new ArrayList<>();
        int startAge = calculateDefaultStartAge(topElement); // 오행별 기초 대운수 설정

        // 십신별 전성기 시작점 (Index 0: 10대, 1: 20대 ...)
        int peakIndex = switch (strongest) {
            case "식상" -> 1; // 20대 (활동/창의)
            case "재성" -> 3; // 40대 (결실/자산)
            case "관성" -> 4; // 50대 (명예/안정)
            case "인성" -> 2; // 30대 (전문성/학문)
            default -> 3;    // 비겁 (독립/경쟁)
        };

        // 오행별 운의 변동성 (Volatility)
        int volatility = switch (topElement) {
            case "fire", "metal" -> 25; // 변화가 큼
            case "earth", "water" -> 10; // 완만함
            default -> 15;        // 木
        };

        for (int i = 0; i < 8; i++) {
            int base = 60; // 기본 점수
            // 전성기 인덱스와 가까울수록 점수 상승
            int distance = Math.abs(i - peakIndex);
            int score = base + (20 - (distance * 10)) + (int)(Math.random() * volatility);

            // 점수 범위 제한 (30~95)
            scores.add(Math.min(95, Math.max(30, score)));
        }

        Map<String, Object> bigCycle = new HashMap<>();
        bigCycle.put("waveScores", scores);
        bigCycle.put("startAge", startAge);
        bigCycle.put("goldenTime", findGoldenTime(scores, startAge));

        return new FortuneResponse(strongest, scoreMap, bigCycle);
    }

    public Map<String, Object> findGoldenTime(List<Integer> waveScores, int startAge) {
        int maxScore = -1;
        int peakAge = startAge;

        // 10년 단위 대운 데이터 중 가장 높은 점수의 인덱스를 찾음
        for (int i = 0; i < waveScores.size(); i++) {
            if (waveScores.get(i) > maxScore) {
                maxScore = waveScores.get(i);
                peakAge = startAge + (i * 10);
            }
        }

        Map<String, Object> goldenTime = new HashMap<>();
        goldenTime.put("peakAge", peakAge);
        goldenTime.put("maxScore", maxScore);
        goldenTime.put("advice", getGoldenTimeAdvice(maxScore));

        return goldenTime;
    }

    private String getGoldenTimeAdvice(int score) {
        if (score >= 80) return "하늘의 기운이 당신을 돕는 '대발복'의 시기입니다. 망설였던 큰 사업이나 도전을 시작하기에 최적입니다.";
        if (score >= 60) return "노력한 만큼의 결실이 맺어지는 시기입니다. 주변의 조력자가 나타나고 사회적 지위가 상승할 것입니다.";
        return "안정적으로 내실을 다지며 도약을 준비하는 시기입니다. 신중한 투자와 자기계발이 큰 자산이 될 것입니다.";
    }

    /* @param self  내 일간 (예: "갑")
     * @param target 분석할 글자 (예: "병")
     * @return 십신 그룹명 (비겁, 식상, 재성, 관성, 인성)
     */
    public String determineSipsinGroup(String self, String target) {
        // [1단계] 지지(자,축,인...)가 들어오면 천간(계,기,갑...)으로 변환
        // 맵에 없는 "갑,을,병..."이 들어오면 그냥 그대로 둡니다.
        String convertedTarget = JIJI_TO_GAN_MAP.getOrDefault(target, target);

        // [2단계] 각 글자의 오행(목,화,토,금,수) 꺼내오기
        String selfOh = OHAENG_MAP.get(self);
        String targetOh = OHAENG_MAP.get(convertedTarget);

        // [3단계] 에러 방지 (null 체크)
        // 여기서 null이 나오면 InvocationTargetException의 원인이 됩니다.
        if (selfOh == null || targetOh == null) {
            System.out.println("⚠️ 분석 불가 글자 발견 -> self: " + self + ", target: " + target);
            return "데이터오류";
        }

        // [4단계] 오행 리스트(OH_ORDER)에서 위치(Index) 찾기
        int selfIdx = OH_ORDER.indexOf(selfOh);
        int targetIdx = OH_ORDER.indexOf(targetOh);

        // [5단계] 거리 계산 로직 (0~4)
        // (대상 - 나 + 5) % 5 공식
        int distance = (targetIdx - selfIdx + 5) % 5;

        // [6단계] 거리에 따른 십신 판별
        switch (distance) {
            case 0: return "비겁"; // 나랑 같음
            case 1: return "식상"; // 내가 생함
            case 2: return "재성"; // 내가 극함
            case 3: return "관성"; // 나를 극함
            case 4: return "인성"; // 나를 생함
            default: return "알수없음";
        }
    }


    /**
     * 일간별 월별 학습 몰입도(focusTrend)를 생성하는 로직
     */
    private List<Integer> calculateFocusByIlgan(String ilgan) {
        // 1, 3, 5, 7, 9, 11월 순서의 점수
        List<Integer> scores = new ArrayList<>();

        switch (ilgan) {
            case "甲":
            case "乙": // 木 일간: 활동성은 좋으나 에너지가 분산됨
                scores = Arrays.asList(70, 65, 60, 55, 75, 80);
                break;
            case "丙":
            case "丁": // 火 일간: 본인의 기운이 너무 강해져 조급할 수 있음
                scores = Arrays.asList(60, 70, 75, 65, 80, 85);
                break;
            case "戊":
            case "己": // 土 일간: 끈기가 생기고 안정적으로 공부하는 시기
                scores = Arrays.asList(80, 85, 80, 85, 90, 95);
                break;
            case "庚":
            case "辛": // 金 일간: 결과 중심적이며 하반기에 집중력 폭발
                scores = Arrays.asList(50, 60, 75, 85, 95, 98);
                break;
            case "壬":
            case "癸": // 水 일간: 지혜가 샘솟으나 체력 관리가 관건
                scores = Arrays.asList(85, 80, 70, 60, 75, 85);
                break;
            default:
                scores = Arrays.asList(70, 70, 70, 70, 70, 70); // 기본값
        }
        return scores;
    }

    /**
     * 일간별 합격운(successTrend) 점수 생성
     * 관성(합격/명예)과 문서운을 기준으로 점수를 책정합니다.
     */
    private List<Integer> calculateSuccessByIlgan(String ilgan) {
        List<Integer> scores = new ArrayList<>();

        switch (ilgan) {
            case "庚":
            case "辛": // 金 일간: 2026년(병오년)은 '관성'운이 강해 합격운 최상!
                scores = Arrays.asList(60, 70, 75, 85, 92, 98);
                break;
            case "戊":
            case "己": // 土 일간: '인성'운으로 공부가 잘 풀리며 하반기 안정적
                scores = Arrays.asList(50, 60, 65, 75, 85, 90);
                break;
            case "甲":
            case "乙": // 木 일간: 경쟁자가 많아지니 상반기보다 하반기 뒷심 발휘
                scores = Arrays.asList(40, 50, 55, 65, 75, 85);
                break;
            default:
                scores = Arrays.asList(55, 60, 65, 70, 75, 80);
        }
        return scores;
    }

    // 오행 정의 (간단 예시)
    private static final Map<String, String> ELEMENT_MAP = Map.of(
            "甲", "木", "乙", "木",
            "丙", "丁", "火",
            "戊", "己", "土",
            "庚", "辛", "金",
            "壬", "癸", "水"
    );

    /**
     * 일간의 신강/신약 판단 알고리즘
     */
    public boolean determineStrength(String ilgan, String monthBranch, List<String> otherPositions) {
        String ilganElement = ELEMENT_MAP.get(ilgan);
        int strengthScore = 0;

        // 1. 득령(得令) 판단: 일간이 월지(달)와 같은 오행인가? (가장 중요)
        if (ELEMENT_MAP.get(monthBranch).equals(ilganElement)) {
            strengthScore += 40; // 월지 득세는 매우 강력
        }

        // 2. 득세(得勢) 판단: 주변 글자(비겁, 인성)의 도움
        for (String position : otherPositions) {
            String positionElement = ELEMENT_MAP.get(position);

            // 비겁(같은 오행)이면 +10
            if (positionElement.equals(ilganElement)) {
                strengthScore += 10;
            }

            // 인성(일간을 생해주는 오행)이면 +10
            if (isInput(ilganElement, positionElement)) {
                strengthScore += 10;
            }
        }

        // 3. 점수에 따른 신강/신약 판정 (기준점 50)
        return strengthScore >= 50;
    }

    // 일간의 인성(나를 돕는 오행)인지 판별하는 로직
    private boolean isInput(String ilganElement, String targetElement) {
        return (ilganElement.equals("火") && targetElement.equals("木")) ||
                (ilganElement.equals("土") && targetElement.equals("火")) ||
                (ilganElement.equals("金") && targetElement.equals("土")) ||
                (ilganElement.equals("水") && targetElement.equals("金")) ||
                (ilganElement.equals("木") && targetElement.equals("水"));
    }

    /**
     * 고도화된 합격운(successTrend) 점수 생성 로직
     * 2026년(병오년) 기준, 일간별 맞춤형 상생상극 분석 적용
     */
    public List<Integer> calculateAdvancedSuccessTrend(String ilgan, boolean isStrong) {
        List<Integer> baseScores;
        Random random = new Random();

        // 1. 일간/신강약별 기본 패턴 설정 (병오년 화(火) 기운 중심)
        switch (ilgan) {
            case "庚": case "辛": // 금(金) 일간: 병오년은 관성(火)이 강해 최상
                baseScores = isStrong ?
                        Arrays.asList(65, 75, 80, 85, 90, 95) : // 신강: 완만하고 높게 상승
                        Arrays.asList(55, 65, 75, 80, 88, 98);  // 신약: 초반 저조하나 후반 급상승
                break;
            case "戊": case "己": // 토(土) 일간: 인성(火)운으로 공부 성과가 좋음
                baseScores = Arrays.asList(60, 65, 70, 78, 85, 92);
                break;
            case "甲": case "乙": // 목(木) 일간: 식상(火)운으로 분출되나 경쟁 치열
                baseScores = Arrays.asList(50, 55, 60, 70, 75, 82);
                break;
            case "丙": case "丁": // 화(火) 일간: 경쟁자가 많아 하반기 뒷심 필요
                baseScores = Arrays.asList(45, 50, 55, 62, 70, 80);
                break;
            default: // 수(水) 일간: 재성(火)운으로 결과에 집착할 수 있음
                baseScores = Arrays.asList(50, 58, 62, 68, 73, 78);
        }

        // 2. 가독성과 현실감을 위한 랜덤 요소 (+- 3점) 및 최종 점수 제한
        List<Integer> finalScores = new ArrayList<>();
        for (int score : baseScores) {
            int randomAdjustment = random.nextInt(7) - 3; // -3 ~ +3
            int finalScore = Math.min(100, Math.max(10, score + randomAdjustment));
            finalScores.add(finalScore);
        }

        return finalScores;
    }

    /**
     * 차트 데이터를 분석하여 텍스트 가이드(decisionGuide) 생성
     */
    private String generateDecisionGuide(String ilgan, List<Integer> successTrend) {
        int finalScore = successTrend.get(successTrend.size() - 1); // 11월 점수

        if (finalScore >= 90) {
            return "올해는 하반기로 갈수록 합격 기운이 폭발적으로 상승합니다. 재수나 반수를 고민 중이라면 9월 이후의 나를 믿고 끝까지 밀어붙이세요!";
        } else if (finalScore >= 80) {
            return "꾸준한 상승 곡선을 그리고 있습니다. 큰 기복 없이 안정적인 운 흐름이니, 계획한 대로만 실천한다면 충분히 승산이 있습니다.";
        } else {
            return "운의 흐름보다 본인의 의지가 중요한 시기입니다. 상반기에는 기초를 탄탄히 하고, 10월 이후의 뒷심을 기르는 전략이 필요합니다.";
        }
    }

    // 1. 년주(年柱) 계산: 기준년도(서기 4년이 갑자년)를 기준으로 계산
    private String calculateYearGanzi(int year) {
        // 갑(0) ~ 계(9) / 자(0) ~ 해(11)
        int ganIdx = (year - 4) % 10;
        int jiIdx = (year - 4) % 12;

        // 음수 처리 (기원전 등을 대비한 방어 로직)
        if (ganIdx < 0) ganIdx += 10;
        if (jiIdx < 0) jiIdx += 12;

        return GAN[ganIdx] + JI[jiIdx];
    }

    // 2. 월주(月柱) 계산: 년간의 기운에 따라 월의 천간이 결정됨 (년두법)
    private String calculateMonthGanzi(int year, int month) {
        // 1월은 입춘 기준으로 '인(寅)'월부터 시작함 (인=2)
        int monthJiIdx = (month + 1) % 12;

        // 년간에 따른 월간 시작점 계산 (년두법 공식)
        int yearGanIdx = (year - 4) % 10;
        if (yearGanIdx < 0) yearGanIdx += 10;

        int startMonthGanIdx = ((yearGanIdx % 5) * 2 + 2) % 10;
        int monthGanIdx = (startMonthGanIdx + (month - 1)) % 10;

        return GAN[monthGanIdx] + JI[monthJiIdx];
    }

    // 3. 시주(時柱) 계산: 일간의 기운에 따라 시의 천간이 결정됨 (시두법)
    private String calculateHourGanzi(int dayGanIdx, String birthTime) {
        if (birthTime == null || birthTime.isEmpty()) return "??"; // 시간 모를 때 대비

        String[] timeParts = birthTime.split(":");
        int hour = Integer.parseInt(timeParts[0]);
        int minute = Integer.parseInt(timeParts[1]);

        // 한국 표준시(KST) 보정: 실제로는 30분 차이가 나므로 이를 반영하면 더 정확합니다.
        // 23:30 ~ 01:29 가 '자(子)'시
        int adjustedHour = hour;
        if (minute < 30) adjustedHour -= 1;
        if (adjustedHour < 0) adjustedHour = 23;

        int hourJiIdx = ((adjustedHour + 1) / 2 + 1) % 12;

        // 일간에 따른 시간 천간 계산 (시두법 공식)
        int startHourGanIdx = (dayGanIdx % 5) * 2;
        int hourGanIdx = (startHourGanIdx + hourJiIdx) % 10;

        return GAN[hourGanIdx] + JI[hourJiIdx];
    }

    private Map<String, Integer> calculateFinalScores(String totalSaju) {
        // 1. 모든 오행 점수를 0으로 초기화
        Map<String, Integer> scores = new HashMap<>();
        scores.put("wood", 0);
        scores.put("fire", 0);
        scores.put("earth", 0);
        scores.put("metal", 0);
        scores.put("water", 0);

        // 2. 8글자 하나하나 순회하며 오행 판별 (글자당 약 12.5점씩)
        for (int i = 0; i < totalSaju.length(); i++) {
            String kanzi = String.valueOf(totalSaju.charAt(i));

            // 일간(나 자신, 보통 5번째 글자)에는 가중치를 더 주고 싶다면 여기서 조절 가능합니다.
            int point = 12;
            if (i == 4) point = 20; // 나 자신의 기운에 힘 실어주기

            addScore(scores, kanzi, point);
        }

        // 3. 백분율(%)로 깔끔하게 떨어지도록 보정 (선택 사항)
        // 지금은 단순히 합산된 점수가 리액트 그래프에 표시됩니다.
        return scores;
    }

    private void addScore(Map<String, Integer> scores, String kanzi, int point) {
        String element = switch (kanzi) {
            // 🌲 목(Wood): 갑, 을(천간) / 인, 묘(지지)
            case "갑", "을", "인", "묘" -> "wood";

            // 🔥 화(Fire): 병, 정(천간) / 사, 오(지지)
            case "병", "정", "사", "오" -> "fire";

            // ⛰️ 토(Earth): 무, 기(천간) / 진, 술, 축, 미(지지 - 사계절의 중재자)
            case "무", "기", "진", "술", "축", "미" -> "earth";

            // 💎 금(Metal): 경, 신(천간) / 신(申), 유(지지)
            // 주의: 천간 '신'과 지지 '신(申)'은 한글은 같지만 오행은 둘 다 금입니다.
            case "경", "신", "유" -> "metal";

            // 🌊 수(Water): 임, 계(천간) / 해, 자(지지)
            case "임", "계", "해", "자" -> "water";

            default -> "";
        };

        if (!element.isEmpty()) {
            scores.put(element, scores.getOrDefault(element, 0) + point);
        }
    }

    // (기존 getPersonality, processTime 메서드 동일하게 유지)
    private Map<String, String> processTime(String time) {
        if (time == null) return Map.of("comment", "시간을 입력하시면 더 정밀한 분석이 가능합니다.");
        int hour = Integer.parseInt(time.split(":")[0]);
        if (hour >= 9 && hour < 15) return Map.of("comment", "태양의 열기를 품어 추진력이 매우 강한 시기입니다.");
        if (hour >= 21 || hour < 3) return Map.of("comment", "밤의 깊은 지혜를 품어 분석력이 뛰어난 시기입니다.");
        return Map.of("comment", "안정적이고 조화로운 기운을 타고난 시간대입니다.");
    }

    private String getDetailedPersonality(String dayGan, int month) {
        String season = getSeason(month); // 계절 파악

        return switch (dayGan) {
            case "갑", "을" -> { // 나무(木) 기운
                if (season.equals("겨울")) yield "추운 겨울을 견디는 소나무처럼 인내심이 강하고 내면이 단단한 분이시군요.";
                if (season.equals("봄")) yield "만개하는 꽃처럼 생동감이 넘치고 새로운 시작에 능한 기획자 타입입니다.";
                yield "타인에게 그늘이 되어주는 포용력 있는 성정을 가지셨습니다.";
            }
            case "병", "정" -> { // 불(火) 기운
                if (season.equals("여름")) yield "한여름의 태양처럼 뜨거운 열정과 폭발적인 에너지를 가진 행동파입니다.";
                if (season.equals("겨울")) yield "어둠을 밝히는 등불처럼 세심하고, 사람들의 마음을 치유하는 따뜻함이 있습니다.";
                yield "솔직담백하고 화끈하며, 자신을 표현하는 데 주저함이 없습니다.";
            }
            case "경", "신" -> { // 금(金) 기운
                if (season.equals("가을")) yield "서슬 퍼런 칼날처럼 냉철한 판단력과 완벽주의를 가진 결단력의 소유자입니다.";
                if (season.equals("봄")) yield "부드러운 원석처럼 겉은 유연해 보이지만 내면은 아주 단단하고 의리가 깊습니다.";
                yield "정의롭고 의리가 있으며, 맺고 끊음이 확실한 깔끔한 성격입니다.";
            }
            case "임", "계" -> { // 물(水) 기운
                if (season.equals("겨울")) yield "깊은 밤의 바다처럼 생각이 깊고 지혜가 남다르며 탐구심이 강한 전략가입니다.";
                if (season.equals("여름")) yield "메마른 땅을 적시는 단비처럼 꼭 필요한 존재가 되려 노력하는 배려심이 돋보입니다.";
                yield "유연하고 임기응변이 뛰어나며 환경 변화에 적응하는 능력이 탁월합니다.";
            }
            default -> "대지처럼 넓은 마음으로 주변 사람들을 연결하고 중재하는 믿음직한 분입니다.";
        };
    }

    private String getSeason(int month) {
        if (month >= 3 && month <= 5) return "봄";
        if (month >= 6 && month <= 8) return "여름";
        if (month >= 9 && month <= 11) return "가을";
        return "겨울";
    }

    public String recommendMajor(Map<String, Integer> scores) {
        // 1. 가장 높은 점수의 오행 찾기
        // Entry::getValue를 기준으로 비교하고, 결과에서 getKey()를 호출합니다.
        String topElement = scores.entrySet().stream()
                .max(Comparator.comparing(Map.Entry::getValue)) // 값으로 비교
                .map(Map.Entry::getKey)                         // 키(오행 이름) 추출
                .orElse("earth");                               // 혹시 없을 경우 기본값

        // 2. 오행별 추천 뮨규
        return switch (topElement) {
            case "wood" -> "창의적이고 성장을 주도하는 '조경/디자인' 이나 '교육/상담/국어국문학/원예학과' 전공이 당신의 나무 기운과 잘 맞습니다.";
            case "fire" -> "열정적으로 자신을 드러내는 '전기/미디어' 이나 '신문방송/연극영화/호텔외식조리학과'을 추천합니다.";
            case "earth" -> "안정적이고 신뢰를 주는 '행정/지리/부동산학' 이나 '토목/철학/경찰학' 분야에서 큰 결실을 볼 수 있습니다.";
            case "metal" -> "정교하고 논리적인 '법학/경영/경제학과' 이나 '기계공학과/의예과/금속공학과' 계열이 당신의 날카로운 분석력에 어울립니다.";
            case "water" -> "깊은 통찰력과 유연함이 필요한 '수학과/물리학과/무역학과/컴퓨터공학과/생명과학' 전공을 추천합니다.";
            default -> "다양한 가능성이 열려있습니다. 종합적인 인문학 전공을 고려해보세요.";
        };

    }

    public String getKeywords(Map<String, Integer> scores) {
        // 1. 가장 높은 점수의 오행 찾기
        // Entry::getValue를 기준으로 비교하고, 결과에서 getKey()를 호출합니다.
        String topElement = scores.entrySet().stream()
                .max(Comparator.comparing(Map.Entry::getValue)) // 값으로 비교
                .map(Map.Entry::getKey)                         // 키(오행 이름) 추출
                .orElse("earth");                               // 혹시 없을 경우 기본값

        // 2. 오행별 추천 키워드
        return switch (topElement) {
            case "wood" -> "교육학, 건축학과, 시각디자인과, 국어국문학, 원예학과";
            case "fire" -> "신문방송학과, 연극영화과, 전기공학과, 호텔외식조리학과";
            case "earth" -> "행정학과, 지리학과, 부동산학과, 토목학, 철학과, 경찰학";
            case "metal" -> "법학과, 경영/경제학과, 기계공학과, 의예과, 금속공학과";
            case "water" -> "수학과, 물리학과, 무역학과, 컴퓨터공학과, 생명과학";
            default -> "";
        };
    }

    public List<String> getKeywordsByElement(String element) {
        Map<String, List<String>> elementMap = new HashMap<>();
        elementMap.put("wood", Arrays.asList("교육", "상담", "디자인", "조경"));
        elementMap.put("fire", Arrays.asList("전기", "미디어", "컴퓨터", "연기"));
        elementMap.put("earth", Arrays.asList("건축", "도시", "행정", "지리"));
        elementMap.put("metal", Arrays.asList("기계", "법학", "경제", "금속"));
        elementMap.put("water", Arrays.asList("수학", "심리", "무역", "소프트웨어"));

        return elementMap.getOrDefault(element, Collections.emptyList());
    }

    private int calculateDefaultStartAge(String element) {
        // 오행의 성질에 따른 가상 대운수 (실제 계산 대용)
        return switch (element) {
            case "wood" -> 3; case "fire" -> 7; case "earth" -> 5;
            case "metal" -> 9; case "water" -> 1; default -> 5;
        };
    }


}