package com.bank.auth.model;
import jakarta.persistence.*;
import lombok.*;
import java.util.Set;
@Entity @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AppUser {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @Column(unique = true, nullable = false) private String username;
  @Column(nullable = false) private String passwordHash;
  @Column(nullable = false) private boolean active;
  @ManyToMany(fetch = FetchType.EAGER)
  @JoinTable(name = "user_role", joinColumns = @JoinColumn(name = "user_id"), inverseJoinColumns = @JoinColumn(name = "role_id"))
  private Set<AppRole> roles;
}
