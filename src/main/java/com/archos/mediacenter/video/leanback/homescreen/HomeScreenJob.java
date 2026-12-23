package com.archos.mediacenter.video.leanback.homescreen;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

import java.util.concurrent.TimeUnit;

/**
 * Keeps the rows right while Supernova is closed. Nothing in the library can change then; only what is trending and
 * the tags of the season can, so a few times a day is enough.
 */
public final class HomeScreenJob extends JobService
{
    static final int ID = 161078;
    static final long EVERY_MS = TimeUnit.HOURS.toMillis(6);

    static void book(Context context)
    {
        JobScheduler jobs = context.getSystemService(JobScheduler.class);
        if (jobs == null || booked(jobs))
        {
            return;
        }
        jobs.schedule(new JobInfo.Builder(ID, new ComponentName(context, HomeScreenJob.class))
                          .setPeriodic(EVERY_MS)
                          .setPersisted(true)
                          .build());
    }

    private static boolean booked(JobScheduler jobs)
    {
        for (JobInfo job : jobs.getAllPendingJobs())
        {
            if (job.getId() == ID)
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onStartJob(JobParameters job)
    {
        Context app = getApplicationContext();
        HomeScreen.update(() -> {
            HomeScreen.now(app, "job");
            jobFinished(job, false);
        });
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters job)
    {
        return false;
    }
}
