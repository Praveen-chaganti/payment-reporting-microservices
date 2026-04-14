package com.bank.shared.security;
public interface TenantAware {
  String getTenantId();
  void setTenantId(String tenantId);
}
