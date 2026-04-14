CREATE TABLE app_user (
  id BIGSERIAL PRIMARY KEY,
  username VARCHAR(100) UNIQUE NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE app_role (
  id BIGSERIAL PRIMARY KEY,
  role_name VARCHAR(100) UNIQUE NOT NULL
);
CREATE TABLE user_role (
  user_id BIGINT REFERENCES app_user(id),
  role_id BIGINT REFERENCES app_role(id),
  PRIMARY KEY (user_id, role_id)
);
CREATE TABLE account_entitlement (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT REFERENCES app_user(id),
  account_number VARCHAR(64) NOT NULL,
  mask_full_access BOOLEAN NOT NULL DEFAULT FALSE
);
