package biz.binarysolutions.healthybatterycharging.receivers;

import static biz.binarysolutions.healthybatterycharging.MainActivity.DEFAULT_BATTERY_HIGH;
import static biz.binarysolutions.healthybatterycharging.MainActivity.DEFAULT_BATTERY_LOW;
import static biz.binarysolutions.healthybatterycharging.MainActivity.DEFAULT_INTERVAL;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;

import biz.binarysolutions.healthybatterycharging.BuildConfig;
import biz.binarysolutions.healthybatterycharging.util.Battery;
import biz.binarysolutions.healthybatterycharging.util.IntentUtil;
import biz.binarysolutions.healthybatterycharging.util.Logger;

/**
 * 
 *
 */
public class AlarmReceiver extends BroadcastReceiver {

	private static final String TAG = AlarmReceiver.class.getSimpleName();

	private static final String PACKAGE_NAME = BuildConfig.APPLICATION_ID;
	private static final String INTENT_EXTRA_LOW =
		PACKAGE_NAME + ".intentExtra.low";
	private static final String INTENT_EXTRA_HIGH =
		PACKAGE_NAME + ".intentExtra.high";

	private static final String INTENT_EXTRA_MILLIS =
		PACKAGE_NAME + ".intentExtra.millis";

	private static final int  ALARM_TYPE = AlarmManager.ELAPSED_REALTIME_WAKEUP;

	private static final boolean isDozeModeSupported =
		Build.VERSION.SDK_INT >= 23;

	/**
	 * @param context
	 * @param batteryLow
	 * @param batteryHigh
	 */
	private static void checkConditions
		(
			Context context,
			int 	batteryLow,
			int 	batteryHigh
		) {

		Intent batteryStatus = Battery.getBatteryStatus(context);
		if (batteryStatus == null) {
			return;
		}

		boolean isConnected = Battery.isConnected(batteryStatus);
		int     level       = Battery.getBatteryLevel(batteryStatus);

		Logger.d(TAG, "is connected     : " + isConnected);
		Logger.d(TAG, "battery level    : " + level);
		Logger.d(TAG, "notification low : " + batteryLow);
		Logger.d(TAG, "notification high: " + batteryHigh);

		if (level >= batteryHigh && isConnected) {
			Notifications.displayDisconnectChargerNotification(context);
		} else if (level <= batteryLow && !isConnected) {
			Notifications.displayConnectChargerNotification(context);
		} else {
			Notifications.cancellAll(context);
		}
	}

	private static Intent getIntent
		(
			Context context,
			int 	batteryLow,
			int 	batteryHigh,
			int 	intervalMillis
		) {

		Intent intent = new Intent(context, AlarmReceiver.class);
		intent.putExtra(INTENT_EXTRA_LOW,    batteryLow);
		intent.putExtra(INTENT_EXTRA_HIGH,   batteryHigh);
		intent.putExtra(INTENT_EXTRA_MILLIS, intervalMillis);

		return intent;
	}

	private static void scheduleAlarms
		(
			Context context,
			int 	batteryLow,
			int 	batteryHigh,
			int     intervalMillis
		) {

		AlarmManager alarmManager = (AlarmManager)
			context.getSystemService(Context.ALARM_SERVICE);

		PendingIntent pendingIntent = PendingIntent.getBroadcast(
			context,
			0,
			getIntent(context, batteryLow, batteryHigh, intervalMillis),
			IntentUtil.getPendingIntentFlags(PendingIntent.FLAG_UPDATE_CURRENT)
		);

		long firstTrigger = SystemClock.elapsedRealtime() + intervalMillis;
		if (isDozeModeSupported) {
			alarmManager.setAndAllowWhileIdle(
				ALARM_TYPE, firstTrigger, pendingIntent
			);
		} else {
			alarmManager.setInexactRepeating(
				ALARM_TYPE, firstTrigger, intervalMillis, pendingIntent
			);
		}
	}

	@Override
	public void onReceive(Context context, Intent intent) {

		Logger.d(TAG, "onReceive called");

		if (intent == null) {
			return;
		}

		int batteryLow     = intent.getIntExtra(INTENT_EXTRA_LOW,    DEFAULT_BATTERY_LOW);
		int batteryHigh    = intent.getIntExtra(INTENT_EXTRA_HIGH,   DEFAULT_BATTERY_HIGH);
		int intervalMillis = intent.getIntExtra(INTENT_EXTRA_MILLIS, DEFAULT_INTERVAL * 60 * 1000);

		Context applicationContext = context.getApplicationContext();
		checkConditions(applicationContext, batteryLow, batteryHigh);

		if (isDozeModeSupported) {
			scheduleAlarms(applicationContext, batteryLow, batteryHigh, intervalMillis);
		}
	}

	public static void start(
		Context context,
		int 	batteryLow,
		int 	batteryHigh,
		int 	intervalMinutes
	) {

		Logger.d(TAG, "start called [" + batteryLow + ", " + batteryHigh + ", " + intervalMinutes + "]");

		Context applicationContext = context.getApplicationContext();
		checkConditions(applicationContext, batteryLow, batteryHigh);
		scheduleAlarms(applicationContext, batteryLow, batteryHigh, intervalMinutes * 60 * 1000);
	}
}
