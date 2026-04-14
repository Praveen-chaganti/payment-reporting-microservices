package com.bank.auth.model;
import jakarta.persistence.*;
import lombok.*;
@Entity @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AccountEntitlement {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @ManyToOne(optional = false) @JoinColumn(name = "user_id") private AppUser user;
  @Column(nullable = false) private String accountNumber;
  @Column(nullable = false) private boolean maskFullAccess;
}
