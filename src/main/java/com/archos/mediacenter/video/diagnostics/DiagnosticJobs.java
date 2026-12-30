package com.archos.mediacenter.video.diagnostics;

import android.os.SystemClock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Step 4 items 4 and 5 (owner, 6 Dec 2026): slow jobs timed step by step ("read 412 ms · sort 38 ms"), and a job
 * started while the same job is still running is flagged (R18's six library reads, the backup written twice). A job
 * never ended (it failed on the way) stops counting as running after two minutes.
 */
public final class DiagnosticJobs
{
    static final long STALE_MS = 120_000;
    private static final Map<String, List<Job>> RUNNING = new HashMap<>();

    private DiagnosticJobs()
    {
    }

    /** One run of a job: its steps, timed from the last step. */
    public static final class Job
    {
        final String name;
        final long started;
        private long last;
        private final StringBuilder steps = new StringBuilder();
        private boolean ended;

        Job(String name, long started)
        {
            this.name = name;
            this.started = started;
            this.last = started;
        }

        public synchronized void step(String step)
        {
            long now = SystemClock.elapsedRealtime();
            if (steps.length() > 0)
                steps.append(" · ");
            steps.append(step).append(' ').append(now - last).append(" ms");
            last = now;
        }

        public void end()
        {
            synchronized (DiagnosticJobs.class)
            {
                if (ended)
                    return;
                ended = true;
                List<Job> running = RUNNING.get(name);
                if (running != null)
                    running.remove(this);
            }
            Diagnostics.event("job_steps", "job", name, "steps", steps.toString(), "total_ms",
                              SystemClock.elapsedRealtime() - started);
        }

        String steps()
        {
            return steps.toString();
        }
    }

    /** Starts a job; logs job_overlap when the same job is already running. */
    public static Job begin(String name)
    {
        long now = SystemClock.elapsedRealtime();
        Job job = new Job(name, now);
        int already;
        synchronized (DiagnosticJobs.class)
        {
            List<Job> running = RUNNING.computeIfAbsent(name, n -> new ArrayList<>());
            running.removeIf(old -> now - old.started > STALE_MS);
            already = running.size();
            running.add(job);
        }
        if (already > 0)
            Diagnostics.event("job_overlap", "job", name, "running", already + 1);
        return job;
    }

    /** The jobs under way, by name. */
    static synchronized List<String> running()
    {
        long now = SystemClock.elapsedRealtime();
        List<String> names = new ArrayList<>();
        for (Map.Entry<String, List<Job>> jobs : RUNNING.entrySet())
            for (Job job : jobs.getValue())
                if (now - job.started <= STALE_MS && !names.contains(jobs.getKey()))
                    names.add(jobs.getKey());
        return names;
    }

    /** Tests: how many runs of this job are going now. */
    static synchronized int running(String name)
    {
        List<Job> running = RUNNING.get(name);
        return running == null ? 0 : running.size();
    }
}
