package com.itzhak.prayertimes;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * Local solar calculation (NOAA algorithm) and halachic times (GRA).
 * All times are minutes from midnight in Asia/Jerusalem.
 */
public class ZmanimCalculator {

    public static class Zman {
        public final String name;
        public final double minutes;

        public Zman(String name, double minutes) {
            this.name = name;
            this.minutes = minutes;
        }

        public String formatted() {
            long total = Math.round(minutes);
            return String.format("%02d:%02d", total / 60, total % 60);
        }
    }

    private static final double ZENITH_SUNRISE = 90.833;
    private static final double ZENITH_ALOS = 106.1;      // -16.1 degrees
    private static final double ZENITH_MISHYAKIR = 101.5; // -11.5 degrees
    private static final double ZENITH_TZEIT = 98.5;      // -8.5 degrees

    /**
     * @param date a Calendar set to the requested day (time of day ignored)
     */
    public static List<Zman> calculate(Calendar date, double latitude, double longitude) {
        double alos = solarTime(date, latitude, longitude, ZENITH_ALOS, true);
        double mishyakir = solarTime(date, latitude, longitude, ZENITH_MISHYAKIR, true);
        double sunrise = solarTime(date, latitude, longitude, ZENITH_SUNRISE, true);
        double sunset = solarTime(date, latitude, longitude, ZENITH_SUNRISE, false);
        double tzeit = solarTime(date, latitude, longitude, ZENITH_TZEIT, false);

        double shaahZmanit = (sunset - sunrise) / 12.0; // GRA proportional hour

        List<Zman> result = new ArrayList<>();
        result.add(new Zman("עלות השחר", alos));
        result.add(new Zman("זמן טלית ותפילין", mishyakir));
        result.add(new Zman("הנץ החמה", sunrise));
        result.add(new Zman("סוף זמן קריאת שמע", sunrise + 3 * shaahZmanit));
        result.add(new Zman("סוף זמן תפילה", sunrise + 4 * shaahZmanit));
        result.add(new Zman("חצות היום", (sunrise + sunset) / 2.0));
        result.add(new Zman("מנחה גדולה", sunrise + 6.5 * shaahZmanit));
        result.add(new Zman("מנחה קטנה", sunrise + 9.5 * shaahZmanit));
        result.add(new Zman("פלג המנחה", sunrise + 10.75 * shaahZmanit));
        result.add(new Zman("שקיעה", sunset));
        result.add(new Zman("צאת הכוכבים", tzeit));
        return result;
    }

    private static double solarTime(Calendar date, double lat, double lon,
                                    double zenithDeg, boolean morning) {
        int dayOfYear = date.get(Calendar.DAY_OF_YEAR);
        double gamma = 2.0 * Math.PI / 365.0 * (dayOfYear - 1);

        double eqTime = 229.18 * (0.000075
                + 0.001868 * Math.cos(gamma)
                - 0.032077 * Math.sin(gamma)
                - 0.014615 * Math.cos(2 * gamma)
                - 0.040849 * Math.sin(2 * gamma));

        double decl = 0.006918
                - 0.399912 * Math.cos(gamma)
                + 0.070257 * Math.sin(gamma)
                - 0.006758 * Math.cos(2 * gamma)
                + 0.000907 * Math.sin(2 * gamma)
                - 0.002697 * Math.cos(3 * gamma)
                + 0.00148 * Math.sin(3 * gamma);

        double latRad = Math.toRadians(lat);
        double cosHa = Math.cos(Math.toRadians(zenithDeg))
                / (Math.cos(latRad) * Math.cos(decl))
                - Math.tan(latRad) * Math.tan(decl);
        cosHa = Math.max(-1.0, Math.min(1.0, cosHa));
        double hourAngle = Math.toDegrees(Math.acos(cosHa));

        TimeZone tz = TimeZone.getTimeZone("Asia/Jerusalem");
        Calendar noonCal = (Calendar) date.clone();
        noonCal.set(Calendar.HOUR_OF_DAY, 12);
        noonCal.set(Calendar.MINUTE, 0);
        noonCal.set(Calendar.SECOND, 0);
        double tzOffsetMinutes = tz.getOffset(noonCal.getTimeInMillis()) / 60000.0;

        double solarNoon = 720.0 - 4.0 * lon - eqTime + tzOffsetMinutes;
        return morning ? solarNoon - hourAngle * 4.0 : solarNoon + hourAngle * 4.0;
    }
}
