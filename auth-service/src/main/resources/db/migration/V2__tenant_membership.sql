CREATE TABLE tenant_membership (
  id BIGSERIAL PRIMARY KEY,
  username VARCHAR(255),
  tenant_id VARCHAR(100),
  role_name VARCHAR(100)
);
