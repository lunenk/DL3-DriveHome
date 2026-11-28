package kr.drive.home;

public final class ClockFormatCheck {
    private static void verify(int hour, int minute, String twelve, String period, String twentyFour) {
        if (!ClockFormat.time(hour, minute, false).equals(twelve)
                || !ClockFormat.period(hour, false).equals(period)
                || !ClockFormat.time(hour, minute, true).equals(twentyFour)
                || !ClockFormat.period(hour, true).isEmpty()) {
            throw new AssertionError("Clock format at " + hour + ":" + minute);
        }
    }

    public static void main(String[] args) {
        verify(0, 0, "12:00", "오전", "00:00");
        verify(1, 5, "01:05", "오전", "01:05");
        verify(11, 59, "11:59", "오전", "11:59");
        verify(12, 0, "12:00", "오후", "12:00");
        verify(13, 4, "01:04", "오후", "13:04");
        verify(23, 59, "11:59", "오후", "23:59");
        System.out.println("6 clock format cases passed");
    }
}
