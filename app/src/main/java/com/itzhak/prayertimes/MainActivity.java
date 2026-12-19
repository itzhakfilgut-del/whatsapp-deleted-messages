package com.itzhak.prayertimes;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.icu.text.SimpleDateFormat;
import android.icu.util.HebrewCalendar;
import android.icu.util.ULocale;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends Activity {

    private static class City {
        final String name;
        final double lat;
        final double lon;

        City(String name, double lat, double lon) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
        }
    }

    private static final City[] CITIES = {
            new City("ירושלים", 31.7767, 35.2345),
            new City("תל אביב", 32.0853, 34.7818),
            new City("בני ברק", 32.0833, 34.8333),
            new City("חיפה", 32.7940, 34.9896),
            new City("באר שבע", 31.2518, 34.7913),
            new City("צפת", 32.9646, 35.4960),
            new City("אילת", 29.5577, 34.9519),
    };

    private Calendar currentDate;
    private int selectedCity = 0;
    private TextView dateLabel;
    private LinearLayout timesContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        currentDate = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jerusalem"));

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("זמני תפילה");
        title.setTextSize(32);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        dateLabel = new TextView(this);
        dateLabel.setTextSize(18);
        dateLabel.setGravity(Gravity.CENTER);
        dateLabel.setPadding(0, 16, 0, 16);
        root.addView(dateLabel);

        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setGravity(Gravity.CENTER);

        Button prevDay = new Button(this);
        prevDay.setText("יום קודם");
        prevDay.setOnClickListener(v -> {
            currentDate.add(Calendar.DAY_OF_YEAR, -1);
            refresh();
        });

        Button today = new Button(this);
        today.setText("היום");
        today.setOnClickListener(v -> {
            currentDate = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jerusalem"));
            refresh();
        });

        Button nextDay = new Button(this);
        nextDay.setText("יום הבא");
        nextDay.setOnClickListener(v -> {
            currentDate.add(Calendar.DAY_OF_YEAR, 1);
            refresh();
        });

        navRow.addView(prevDay);
        navRow.addView(today);
        navRow.addView(nextDay);
        root.addView(navRow);

        String[] cityNames = new String[CITIES.length];
        for (int i = 0; i < CITIES.length; i++) {
            cityNames[i] = CITIES[i].name;
        }
        Spinner citySpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, cityNames);
        citySpinner.setAdapter(adapter);
        citySpinner.setSelection(0);
        citySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCity = position;
                refresh();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        root.addView(citySpinner);

        timesContainer = new LinearLayout(this);
        timesContainer.setOrientation(LinearLayout.VERTICAL);
        timesContainer.setPadding(0, 24, 0, 0);
        root.addView(timesContainer);

        TextView note = new TextView(this);
        note.setText("הזמנים לפי שיטת הגר\"א (שעות זמניות מהנץ עד השקיעה). "
                + "עלות השחר לפי 16.1°, זמן טלית ותפילין לפי 11.5°, צאת הכוכבים לפי 8.5°. "
                + "החישוב מקומי במכשיר, בלי אינטרנט.");
        note.setTextSize(14);
        note.setTextColor(Color.GRAY);
        note.setPadding(0, 32, 0, 0);
        root.addView(note);

        setContentView(scroll);
        refresh();
    }

    private void refresh() {
        City city = CITIES[selectedCity];
        List<ZmanimCalculator.Zman> zmanim =
                ZmanimCalculator.calculate(currentDate, city.lat, city.lon);

        dateLabel.setText(gregorianDate() + "\n" + hebrewDate());

        Calendar now = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jerusalem"));
        boolean isToday = sameDay(now, currentDate);
        double nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60.0 + now.get(Calendar.MINUTE);
        int nextIndex = -1;
        if (isToday) {
            for (int i = 0; i < zmanim.size(); i++) {
                if (zmanim.get(i).minutes >= nowMinutes) {
                    nextIndex = i;
                    break;
                }
            }
        }

        timesContainer.removeAllViews();
        for (int i = 0; i < zmanim.size(); i++) {
            ZmanimCalculator.Zman zman = zmanim.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(24, 18, 24, 18);
            if (i == nextIndex) {
                row.setBackgroundColor(Color.parseColor("#FFF3CD"));
            }

            TextView name = new TextView(this);
            name.setText(zman.name + (i == nextIndex ? "  ← הבא" : ""));
            name.setTextSize(20);
            if (i == nextIndex) {
                name.setTypeface(Typeface.DEFAULT_BOLD);
            }
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            row.addView(name, nameParams);

            TextView time = new TextView(this);
            time.setText(zman.formatted());
            time.setTextSize(20);
            time.setTypeface(Typeface.MONOSPACE);
            if (i == nextIndex) {
                time.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            }
            row.addView(time);

            timesContainer.addView(row);
        }
    }

    private boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private String gregorianDate() {
        SimpleDateFormat format = new SimpleDateFormat(
                "EEEE, d MMMM yyyy", ULocale.forLanguageTag("he-IL"));
        format.setTimeZone(android.icu.util.TimeZone.getTimeZone("Asia/Jerusalem"));
        return format.format(currentDate.getTime());
    }

    private String hebrewDate() {
        try {
            HebrewCalendar hebrew = new HebrewCalendar();
            hebrew.setTimeInMillis(currentDate.getTimeInMillis());
            SimpleDateFormat format = new SimpleDateFormat(
                    "d MMMM yyyy", ULocale.forLanguageTag("he-IL-u-ca-hebrew"));
            format.setCalendar(hebrew);
            return format.format(hebrew.getTime());
        } catch (Exception e) {
            return "";
        }
    }
}
