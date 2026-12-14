package com.cutover.batch;

import java.util.List;

/**
 * Reads cutover-target batch jobs from the job scheduler. Implement once and register as a Spring bean;
 * the 배치 screen calls {@link #fetch()} when opened, on 조회, and every minute while auto refresh is on.
 *
 * <pre>{@code
 * @Component
 * public class SchedulerBatchSource implements BatchSource {
 *
 *     private final JobRepository repo;     // your existing job scheduler query class
 *
 *     public SchedulerBatchSource(JobRepository repo) { this.repo = repo; }
 *
 *     @Override
 *     public List<BatchJob> fetch() {
 *         return repo.selectCutoverJobs().stream().map(r -> {
 *             BatchJob b = new BatchJob();
 *             b.id = r.getJobId();
 *             b.name = r.getJobNm();
 *             b.status = r.getStatNm();
 *             b.startAt = r.getStartDt();
 *             b.endAt = r.getEndDt();
 *             return b;                       // other fields: see BatchJob
 *         }).toList();
 *     }
 * }
 * }</pre>
 *
 * Put the class under package com.cutover, or list its package in cutover.scan-packages (db.yml).
 */
public interface BatchSource {

    /** All cutover-target batch jobs to show. */
    List<BatchJob> fetch() throws Exception;
}
