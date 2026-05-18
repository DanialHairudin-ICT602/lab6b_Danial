package com.example.lab6b_danial;

import android.Manifest;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.DateFormat;
import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    private TextView textAlarmPrompt;
    private Button buttonStartSetDialog;
    private Button buttonClose;
    private EditText message;

    private static final int NOTIFICATION_PERMISSION_CODE = 101;
    private static final int ALARM_REQUEST_CODE = 202;

    private Calendar selectedCalendar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        textAlarmPrompt = findViewById(R.id.alarmprompt);
        buttonStartSetDialog = findViewById(R.id.startSetDialog);
        buttonClose = findViewById(R.id.button);
        message = findViewById(R.id.editText);

        requestNotificationPermission();

        buttonStartSetDialog.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openTimePickerDialog(false);
            }
        });

        buttonClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showCloseDialog();
            }
        });
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_CODE
                );
            }
        }
    }

    private void openTimePickerDialog(boolean is24HourView) {
        Calendar calendar = Calendar.getInstance();

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                MainActivity.this,
                onTimeSetListener,
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                is24HourView
        );

        timePickerDialog.setTitle("Set Alarm Time");
        timePickerDialog.show();
    }

    private final TimePickerDialog.OnTimeSetListener onTimeSetListener =
            new TimePickerDialog.OnTimeSetListener() {
                @Override
                public void onTimeSet(TimePicker timePicker, int hourOfDay, int minute) {

                    selectedCalendar = Calendar.getInstance();
                    selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedCalendar.set(Calendar.MINUTE, minute);
                    selectedCalendar.set(Calendar.SECOND, 0);
                    selectedCalendar.set(Calendar.MILLISECOND, 0);

                    /*
                       If the selected time already passed today,
                       schedule it for tomorrow.
                    */
                    if (selectedCalendar.before(Calendar.getInstance())) {
                        selectedCalendar.add(Calendar.DATE, 1);
                    }

                    setAlarm(selectedCalendar);
                }
            };

    private void setAlarm(Calendar targetCalendar) {
        String msg = message.getText().toString().trim();

        if (msg.isEmpty()) {
            msg = "This is your scheduled reminder!";
        }

        Intent intent = new Intent(MainActivity.this, AlarmReceiver.class);
        intent.putExtra("msg", msg);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                MainActivity.this,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) {
            Toast.makeText(this, "Alarm service not available", Toast.LENGTH_SHORT).show();
            return;
        }

        long alarmTime = targetCalendar.getTimeInMillis();

        /*
           Android 12+ may block exact alarms unless permission is allowed.
           If exact alarm is not allowed, this code uses normal alarm as fallback.
        */
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        alarmTime,
                        pendingIntent
                );
            } else {
                alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        alarmTime,
                        pendingIntent
                );

                Toast.makeText(
                        this,
                        "Exact alarm not allowed. Using normal alarm.",
                        Toast.LENGTH_LONG
                ).show();

                Intent settingsIntent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(settingsIntent);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    alarmTime,
                    pendingIntent
            );
        } else {
            alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    alarmTime,
                    pendingIntent
            );
        }

        textAlarmPrompt.setText("Alarm is set:\n" +
                DateFormat.getDateTimeInstance().format(targetCalendar.getTime()) +
                "\nMessage: " + msg);

        Toast.makeText(this, "Alarm set successfully", Toast.LENGTH_SHORT).show();
    }

    private void showCloseDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);

        builder.setTitle("Exit Application?");
        builder.setMessage("Do you want to close the app and wait for notification?");

        builder.setPositiveButton("Yes", (dialogInterface, i) -> {
            finishAffinity();
        });

        builder.setNegativeButton("No", (dialogInterface, i) -> {
            dialogInterface.dismiss();
        });

        builder.show();
    }
}