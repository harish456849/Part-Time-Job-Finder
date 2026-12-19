package com.parttimejobs.application.repository;

import com.parttimejobs.application.model.Application;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByJobIdAndApplicantId(Long jobId, Long applicantId);

    List<Application> findByJobIdOrderByAppliedAtDesc(Long jobId);

    List<Application> findByApplicantIdOrderByAppliedAtDesc(Long applicantId);

    List<Application> findByPosterIdOrderByAppliedAtDesc(Long posterId);

    List<Application> findAllByOrderByAppliedAtDesc();
}
