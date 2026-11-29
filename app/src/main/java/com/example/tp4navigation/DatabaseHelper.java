package com.example.tp4navigation;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "isae_campus.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_USERS = "users";
    public static final String COL_ID = "id";
    public static final String COL_FULL_NAME = "full_name";
    public static final String COL_EMAIL = "email";
    public static final String COL_PASSWORD = "password";
    public static final String COL_OTP_CODE = "otp_code";
    public static final String COL_OTP_EXPIRY = "otp_expiry";
    public static final String COL_IS_VERIFIED = "is_verified";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_USERS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_FULL_NAME + " TEXT NOT NULL, "
                + COL_EMAIL + " TEXT NOT NULL UNIQUE, "
                + COL_PASSWORD + " TEXT NOT NULL, "
                + COL_OTP_CODE + " TEXT, "
                + COL_OTP_EXPIRY + " INTEGER DEFAULT 0, "
                + COL_IS_VERIFIED + " INTEGER DEFAULT 0"
                + ")";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    public boolean isEmailExists(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_ID},
                COL_EMAIL + "=?",
                new String[]{email.toLowerCase()},
                null, null, null
        );
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public boolean insertOrUpdatePendingUser(String fullName, String email, String password, String otpCode, long expiryMillis) {
        SQLiteDatabase db = this.getWritableDatabase();
        String normalizedEmail = email.toLowerCase();

        ContentValues values = new ContentValues();
        values.put(COL_FULL_NAME, fullName);
        values.put(COL_EMAIL, normalizedEmail);
        values.put(COL_PASSWORD, password);
        values.put(COL_OTP_CODE, otpCode);
        values.put(COL_OTP_EXPIRY, expiryMillis);
        values.put(COL_IS_VERIFIED, 0);

        if (isEmailExists(normalizedEmail)) {
            int rows = db.update(TABLE_USERS, values, COL_EMAIL + "=?", new String[]{normalizedEmail});
            return rows > 0;
        } else {
            long id = db.insert(TABLE_USERS, null, values);
            return id != -1;
        }
    }

    public void updateOtp(String email, String newOtp, long newExpiryMillis) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_OTP_CODE, newOtp);
        values.put(COL_OTP_EXPIRY, newExpiryMillis);
        db.update(TABLE_USERS, values, COL_EMAIL + "=?", new String[]{email.toLowerCase()});
    }

    public boolean verifyAndActivateUser(String email, String enteredOtp) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_OTP_CODE, COL_OTP_EXPIRY},
                COL_EMAIL + "=?",
                new String[]{email.toLowerCase()},
                null, null, null
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            return false;
        }

        String savedOtp = cursor.getString(0);
        long expiry = cursor.getLong(1);
        cursor.close();

        if (savedOtp == null || !savedOtp.equals(enteredOtp)) {
            return false;
        }
        if (System.currentTimeMillis() > expiry) {
            return false;
        }

        ContentValues values = new ContentValues();
        values.put(COL_IS_VERIFIED, 1);
        values.putNull(COL_OTP_CODE);
        int updated = db.update(TABLE_USERS, values, COL_EMAIL + "=?", new String[]{email.toLowerCase()});
        return updated > 0;
    }

    public boolean isValidVerifiedLogin(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_ID},
                COL_EMAIL + "=? AND " + COL_PASSWORD + "=? AND " + COL_IS_VERIFIED + "=1",
                new String[]{email.toLowerCase(), password},
                null, null, null
        );
        boolean valid = cursor.getCount() > 0;
        cursor.close();
        return valid;
    }

    public String getUserFullName(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_FULL_NAME},
                COL_EMAIL + "=?",
                new String[]{email.toLowerCase()},
                null, null, null
        );
        String name = "";
        if (cursor.moveToFirst()) {
            name = cursor.getString(0);
        }
        cursor.close();
        return name;
    }
}