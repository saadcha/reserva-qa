CREATE EXTENSION IF NOT EXISTS btree_gist;
CREATE TABLE app_user (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  email VARCHAR(255) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  role VARCHAR(20) NOT NULL CHECK (role IN ('CLIENT','PROVIDER','ADMIN'))
);
CREATE TABLE service_catalog (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  provider_id BIGINT NOT NULL REFERENCES app_user(id),
  name VARCHAR(120) NOT NULL,
  duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 1 AND 1440),
  price_mad NUMERIC(10,2) NOT NULL CHECK (price_mad >= 0)
);
CREATE TABLE booking (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  client_id BIGINT NOT NULL REFERENCES app_user(id),
  provider_id BIGINT NOT NULL REFERENCES app_user(id),
  service_id BIGINT NOT NULL REFERENCES service_catalog(id),
  starts_at TIMESTAMPTZ NOT NULL,
  ends_at TIMESTAMPTZ NOT NULL,
  expires_at TIMESTAMPTZ NOT NULL,
  status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING','CONFIRMED','EXPIRED','CANCELLED','COMPLETED')),
  CHECK (starts_at < ends_at),
  CONSTRAINT no_provider_overlap EXCLUDE USING gist (
    provider_id WITH =,
    tstzrange(starts_at, ends_at, '[)') WITH &&
  ) WHERE (status IN ('PENDING','CONFIRMED'))
);
CREATE INDEX booking_expiration_idx ON booking(expires_at) WHERE status = 'PENDING';
