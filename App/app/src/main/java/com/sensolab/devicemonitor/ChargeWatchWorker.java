package com.sensolab.devicemonitor;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.ExistingWorkPolicy;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

/** One look at the battery for {@link ChargeWatch}; it schedules the next look itself. */
public class ChargeWatchWorker extends Worker {

    public ChargeWatchWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull @Override
    public Result doWork() {
        Context c = getApplicationContext();
        if (!ChargeWatch.enabled(c)) return Result.success();
        BatteryInfo b = BatteryInfo.read(c);
        if (b.plugged == 0) {
            ChargeWatch.setNotified(c, false); // ready for the next charge
            ChargeWatch.schedule(c, 0, true, ExistingWorkPolicy.APPEND_OR_REPLACE);
            return Result.success();
        }
        int target = ChargeWatch.target(c);
        if (b.levelPct >= target && !ChargeWatch.notified(c)) {
            ChargeWatch.notifyReached(c, b.levelPct);
            ChargeWatch.setNotified(c, true);
        }
        int left = ChargeMath.minutesTo(b.levelPct, target,
                ChargeMath.percentPerHour(b.currentMa, b.estimatedFullCapacityMah()));
        ChargeWatch.schedule(c, ChargeMath.nextCheckMinutes(left), false,
                ExistingWorkPolicy.APPEND_OR_REPLACE);
        return Result.success();
    }
}
