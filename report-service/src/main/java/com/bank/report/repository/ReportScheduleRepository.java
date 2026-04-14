package com.bank.report.repository;

import com.bank.report.model.ReportSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReportScheduleRepository extends JpaRepository<ReportSchedule, Long> {
    Optional<ReportSchedule> findByTemplateId(Long templateId);
    void deleteByTemplateId(Long templateId);
}
