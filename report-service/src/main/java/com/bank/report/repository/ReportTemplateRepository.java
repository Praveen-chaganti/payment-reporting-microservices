package com.bank.report.repository;
import com.bank.report.model.ReportTemplate; import org.springframework.data.jpa.repository.JpaRepository;
public interface ReportTemplateRepository extends JpaRepository<ReportTemplate, Long> {}
