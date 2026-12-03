package kr.drive.home;

import java.util.Locale;

final class Briefing {
    private static final String[][] GREETINGS = {
        {"편안한 밤 되세요", "반가워요, 깊은 밤이네요", "편안한 밤길 되세요", "오늘도 수고하셨어요"},
        {"좋은 아침입니다", "기분 좋은 출발 되세요", "반가워요, 좋은 아침이에요", "가뿐하게 하루를 열어요"},
        {"좋은 오후입니다", "오늘도 반가워요", "기분 좋은 드라이브 되세요", "여유로운 오후 보내세요"},
        {"좋은 저녁입니다", "편안한 저녁 드라이브 되세요", "오늘 하루 어땠나요?", "여유로운 저녁 보내세요"}
    };

    static String greeting(int hour, int dayOfYear) {
        int period = hour < 5 || hour >= 22 ? 0 : hour < 12 ? 1 : hour < 18 ? 2 : 3;
        String[] choices = GREETINGS[period];
        return choices[(dayOfYear - 1) % choices.length];
    }

    private enum Sky {
        CLEAR("clear", "하늘이 맑아요."),
        PARTLY_CLOUDY("cloudy", "하늘에 구름이 조금 떠 있어요."),
        MOSTLY_CLOUDY("cloudy", "하늘에 구름이 많아요."),
        OVERCAST("cloudy", "하늘이 흐려요."),
        RAIN("rain", "지금 비가 내려요."),
        SHOWER("rain", "지금 소나기가 내려요."),
        DRIZZLE("rain", "지금 이슬비가 내려요."),
        SNOW("snow", "지금 눈이 내려요."),
        SLEET("snow", "눈과 비가 섞여 내려요."),
        FOG("cloudy", "안개가 끼어 있어요."),
        UNKNOWN("unknown", "");

        final String icon, line;
        Sky(String icon, String line) { this.icon = icon; this.line = line; }
    }

    private static Sky sky(String condition) {
        String tag = condition == null ? "" : condition.trim().toLowerCase(Locale.US);
        // Forecast descriptions such as "Chance of snow" do not establish current precipitation.
        if (tag.contains("가능") || tag.contains("예상") || tag.contains("예보") || tag.contains("없음")
                || tag.contains("또는") || tag.contains(" 곳") || tag.contains(" 후 ")
                || tag.contains("chance") || tag.contains("possible") || tag.contains("likely")
                || tag.contains(" or ") || tag.startsWith("no ")) return Sky.UNKNOWN;
        if (tag.contains("진눈깨비") || tag.contains("눈비") || tag.contains("비눈") || tag.contains("sleet")
                || (tag.contains("눈") && tag.contains("비")) || (tag.contains("rain") && tag.contains("snow"))) return Sky.SLEET;
        if (tag.contains("눈") || tag.contains("snow")) return Sky.SNOW;
        if (tag.contains("이슬비") || tag.contains("drizzle")) return Sky.DRIZZLE;
        if (tag.contains("소나기") || tag.contains("shower")) return Sky.SHOWER;
        if (tag.contains("비") || tag.contains("rain")) return Sky.RAIN;
        if (tag.contains("안개") || tag.contains("fog") || tag.contains("mist")) return Sky.FOG;
        if (tag.contains("구름 조금") || tag.contains("구름조금") || tag.contains("partly cloudy")
                || tag.contains("mostly sunny")) return Sky.PARTLY_CLOUDY;
        if (tag.contains("구름 많") || tag.contains("구름많") || tag.contains("mostly cloudy")) return Sky.MOSTLY_CLOUDY;
        if (tag.contains("흐") || tag.contains("구름") || tag.contains("cloud") || tag.contains("overcast")) return Sky.OVERCAST;
        if (tag.contains("맑") || tag.contains("clear") || tag.contains("sunny")) return Sky.CLEAR;
        return Sky.UNKNOWN;
    }

    static String weatherKey(String condition) { return sky(condition).icon; }

    static String message(String condition, double celsius) {
        String observation = sky(condition).line;
        if (Double.isNaN(celsius) || Double.isInfinite(celsius)) return observation;
        long degrees = Math.round(celsius);
        String value = degrees < 0 ? "영하 " + -degrees : Long.toString(degrees);
        String temperature = (observation.isEmpty() ? "지금 기온은 " : "기온은 ") + value;
        if (degrees <= -10) temperature += "도로 많이 추워요.";
        else if (degrees >= 30) temperature += "도로 더워요.";
        else temperature += "도예요.";
        return observation.isEmpty() ? temperature : observation + " " + temperature;
    }
}
