package com.bank.auth.model;
import jakarta.persistence.*;
import lombok.*;
@Entity @Table(name="tenant_membership")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TenantMembership {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
  private Long id;
  private String username;
  private String tenantId;
  private String roleName;
}
