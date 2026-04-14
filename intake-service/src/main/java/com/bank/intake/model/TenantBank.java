package com.bank.intake.model;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="tenant_bank")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TenantBank {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
  private Long id;
  @Column(unique=true, nullable=false)
  private String tenantId;
  private String bankName;
  private String clientName;
  private boolean active;
}
