package com.vezir.namazvakti.data.local;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.vezir.namazvakti.domain.model.PrayerTimes;
import java.util.Calendar;
import java.util.List;

/**
 * Diyanet vakitlerini cevrimdisi saklamak icin sifir kutuphanelli SQLite veritabani.
 */
public class PrayerDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "vezir_vakitler.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE_DIYANET = "diyanet_times";

    public PrayerDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_DIYANET + " ("
                + "district_id TEXT NOT NULL, "
                + "date_key TEXT NOT NULL, "
                + "imsak INTEGER NOT NULL, "
                + "gunes INTEGER NOT NULL, "
                + "ogle INTEGER NOT NULL, "
                + "ikindi INTEGER NOT NULL, "
                + "aksam INTEGER NOT NULL, "
                + "yatsi INTEGER NOT NULL, "
                + "PRIMARY KEY (district_id, date_key))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DIYANET);
        onCreate(db);
    }

    public static String formatDateKey(int year, int month, int day) {
        return year + "-" + (month < 10 ? "0" : "") + month + "-" + (day < 10 ? "0" : "") + day;
    }

    public void saveTimes(String districtId, List<PrayerTimes> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        SQLiteDatabase db = getWritableDatabase();
        Calendar now = Calendar.getInstance();
        String todayKey = formatDateKey(
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH) + 1,
                now.get(Calendar.DAY_OF_MONTH)
        );
        db.beginTransaction();
        try {
            db.delete(TABLE_DIYANET, "date_key < ?", new String[]{todayKey});
            for (PrayerTimes pt : list) {
                ContentValues cv = new ContentValues();
                cv.put("district_id", districtId);
                cv.put("date_key", formatDateKey(pt.getYear(), pt.getMonth(), pt.getDay()));
                cv.put("imsak", pt.getImsak());
                cv.put("gunes", pt.getGunes());
                cv.put("ogle", pt.getOgle());
                cv.put("ikindi", pt.getIkindi());
                cv.put("aksam", pt.getAksam());
                cv.put("yatsi", pt.getYatsi());
                db.insertWithOnConflict(TABLE_DIYANET, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public PrayerTimes getTimes(String districtId, int year, int month, int day) {
        SQLiteDatabase db = getReadableDatabase();
        String key = formatDateKey(year, month, day);
        Cursor c = db.query(TABLE_DIYANET,
                new String[]{"imsak", "gunes", "ogle", "ikindi", "aksam", "yatsi"},
                "district_id = ? AND date_key = ?",
                new String[]{districtId, key},
                null, null, null);
        try {
            if (c.moveToFirst()) {
                return new PrayerTimes(
                        year, month, day,
                        c.getInt(0), c.getInt(1), c.getInt(2),
                        c.getInt(3), c.getInt(4), c.getInt(5),
                        PrayerTimes.Source.DIYANET
                );
            }
            return null;
        } finally {
            c.close();
        }
    }

    public int getCachedDaysFromDate(String districtId, String fromDateKey) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_DIYANET + " WHERE district_id = ? AND date_key >= ?",
                new String[]{districtId, fromDateKey}
        );
        try {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
            return 0;
        } finally {
            c.close();
        }
    }

    public String getLastCachedDateFromDate(String districtId, String fromDateKey) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT MAX(date_key) FROM " + TABLE_DIYANET + " WHERE district_id = ? AND date_key >= ?",
                new String[]{districtId, fromDateKey}
        );
        try {
            if (c.moveToFirst()) {
                return c.getString(0);
            }
            return null;
        } finally {
            c.close();
        }
    }
}
