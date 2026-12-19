package com.parttimejobs.job.service;

import com.parttimejobs.common.exception.ResourceNotFoundException;
import com.parttimejobs.common.model.Role;
import com.parttimejobs.common.security.AuthUser;
import com.parttimejobs.job.dto.InternalJobResponse;
import com.parttimejobs.job.dto.JobRequest;
import com.parttimejobs.job.dto.JobResponse;
import com.parttimejobs.job.model.Job;
import com.parttimejobs.job.repository.JobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class JobService {

    private final JobRepository jobRepository;

    public JobService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Transactional(readOnly = true)
    public List<JobResponse> search(String q, String category, String city) {
        return jobRepository
                .search(blankToNull(q), blankToNull(category), blankToNull(city))
                .stream()
                .map(JobResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public JobResponse get(Long id) {
        return JobResponse.from(getEntity(id));
    }

    @Transactional
    public JobResponse create(JobRequest request, AuthUser poster) {
        Job job = new Job();
        job.setTitle(request.title().trim());
        job.setCompany(request.company().trim());
        job.setCategory(request.category().trim());
        job.setDescription(request.description().trim());
        job.setCity(request.city().trim());
        job.setLocation(trimToNull(request.location()));
        job.setPayAmount(request.payAmount());
        job.setPayType(request.payType());
        job.setHoursPerWeek(request.hoursPerWeek());
        job.setShift(request.shift());
        job.setContactEmail(trimToNull(request.contactEmail()));
        job.setContactPhone(trimToNull(request.contactPhone()));
        job.setActive(true);
        job.setPosterId(poster.getId());
        job.setPosterName(poster.getName());
        job.setPosterEmail(poster.getEmail());
        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional(readOnly = true)
    public List<JobResponse> myJobs(AuthUser viewer) {
        List<Job> jobs = viewer.getRole() == Role.ADMIN
                ? jobRepository.findAllByOrderByPostedAtDesc()
                : jobRepository.findByPosterIdOrderByPostedAtDesc(viewer.getId());
        return jobs.stream().map(JobResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public InternalJobResponse internalGet(Long id) {
        return InternalJobResponse.from(jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found")));
    }

    private Job getEntity(Long id) {
        return jobRepository.findById(id)
                .filter(Job::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String trimToNull(String value) {
        return blankToNull(value);
    }
}
