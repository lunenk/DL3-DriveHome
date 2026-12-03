package kr.drive.home;

public final class BriefingCheck {
    private static int checks;
    private static void eq(String expected, String value) {
        if (!expected.equals(value)) throw new AssertionError("expected " + expected + ", got " + value);
        checks++;
    }
    public static void main(String[] args) {
        int[] hours = {0, 4, 5, 11, 12, 17, 18, 21, 22, 23};
        String[] names = {"편안한 밤 되세요", "편안한 밤 되세요", "좋은 아침입니다", "좋은 아침입니다",
                "좋은 오후입니다", "좋은 오후입니다", "좋은 저녁입니다", "좋은 저녁입니다",
                "편안한 밤 되세요", "편안한 밤 되세요"};
        for (int i = 0; i < hours.length; ++i) eq(names[i], Briefing.greeting(hours[i], 1));

        eq("기분 좋은 출발 되세요", Briefing.greeting(5, 2));
        eq(Briefing.greeting(5, 2), Briefing.greeting(11, 2));
        eq(Briefing.greeting(5, 2), Briefing.greeting(5, 366));
        eq("하늘이 맑아요. 기온은 18도예요.", Briefing.message("맑음", 18));
        eq("지금 눈이 내려요. 기온은 영하 3도예요.", Briefing.message("눈", -3));
        eq("지금 비가 내려요. 기온은 30도로 더워요.", Briefing.message("rain", 30));
        eq("지금 기온은 29도예요.", Briefing.message("", 29));
        eq("지금 기온은 영하 9도예요.", Briefing.message("", -9));
        eq("지금 기온은 영하 10도로 많이 추워요.", Briefing.message("", -10));
        eq("지금 기온은 0도예요.", Briefing.message("", -0.2));
        eq("지금 기온은 영하 2도예요.", Briefing.message("Chance of snow", -2));
        eq("지금 기온은 13도예요.", Briefing.message("강수 없음", 13));
        eq("하늘이 흐려요.", Briefing.message("overcast", Double.NaN));
        eq("하늘에 구름이 조금 떠 있어요.", Briefing.message("partly cloudy", Double.NaN));
        eq("하늘에 구름이 많아요.", Briefing.message("구름 많음", Double.NaN));
        eq("지금 소나기가 내려요.", Briefing.message("소나기", Double.NaN));
        eq("지금 이슬비가 내려요.", Briefing.message("drizzle", Double.NaN));
        eq("눈과 비가 섞여 내려요.", Briefing.message("진눈깨비", Double.NaN));
        eq("안개가 끼어 있어요. 기온은 6도예요.", Briefing.message("안개", 6));
        eq("", Briefing.message(null, Double.NaN));
        eq("", Briefing.message("n/a", Double.NaN));
        eq("지금 비가 내려요.", Briefing.message("비", Double.POSITIVE_INFINITY));
        eq("rain", Briefing.weatherKey("소나기"));
        eq("cloudy", Briefing.weatherKey("구름조금"));
        eq("snow", Briefing.weatherKey("진눈깨비"));
        System.out.println(checks + " native greeting and weather checks passed");
    }
}
