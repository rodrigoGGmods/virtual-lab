package br.com.virtuallab.motorprobe;

import android.app.job.JobParameters;
import android.app.job.JobService;

public final class ProbeJob extends JobService {
    @Override public boolean onStartJob(JobParameters params) { ProbeActivity.note(this, "job ran " + params.getJobId()); return false; }
    @Override public boolean onStopJob(JobParameters params) { return false; }
}
