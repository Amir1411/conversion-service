package com.example.conversion.repository;

import com.example.conversion.model.ConversionJob;
import com.example.conversion.model.ConversionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ConversionJobRepository extends JpaRepository<ConversionJob, String> {

    List<ConversionJob> findByStatus(ConversionStatus status);

    List<ConversionJob> findByMediaFileId(Long mediaFileId);

    Optional<ConversionJob> findFirstByMediaFileIdOrderByCreatedAtDesc(Long mediaFileId);

    List<ConversionJob> findByCreatedAtAfter(LocalDateTime timestamp);

    @Query("SELECT j FROM ConversionJob j WHERE j.status = 'PROCESSING'")
    List<ConversionJob> findProcessingJobs();

    @Query("SELECT j FROM ConversionJob j WHERE j.status = 'PROCESSING' AND j.updatedAt < :staleTime")
    List<ConversionJob> findStalledJobs(@Param("staleTime") LocalDateTime staleTime);

    long countByStatus(ConversionStatus status);
}
