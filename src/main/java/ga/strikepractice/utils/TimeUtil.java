package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

public final class TimeUtil {
    private static final ThreadLocal<SimpleDateFormat> DATE_FORMAT =
            new ThreadLocal<SimpleDateFormat>() {
                protected SimpleDateFormat initialValue() {
                    return new SimpleDateFormat(
                            StrikePractice.getInstance()
                                    .getConfiguration()
                                    .getString("current-time-format"));
                }
            };

    private static int offset = -1;

    private static SimpleDateFormat getDateFormat() {
        return DATE_FORMAT.get();
    }

    private static int getServerTimeOffset() {
        if (offset == -1) {
            offset = StrikePractice.getInstance().getConfiguration().getInt("server-time-increase");
        }
        return offset;
    }

    public static String getCurrentTime() {
        return getDateFormat().format(new Date());
    }

    public static long getCurrentDisplayTime() {
        return System.currentTimeMillis() + getServerTimeOffset() * 1000L * 60L * 60L;
    }

    public static Calendar getCurrentCalendarTime() {
        Calendar var0 = Calendar.getInstance();
        var0.setTimeInMillis(getCurrentDisplayTime());
        return var0;
    }
}
