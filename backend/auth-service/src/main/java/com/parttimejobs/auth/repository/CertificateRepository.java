package com.parttimejobs.auth.repository;

import com.parttimejobs.auth.model.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    List<Certificate> findByUserIdOrderByUploadedAtDesc(Long userId);

    Optional<Certificate> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
