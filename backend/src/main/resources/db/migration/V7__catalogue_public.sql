CREATE TABLE provider_profile (
  provider_id BIGINT PRIMARY KEY REFERENCES app_user(id),
  display_name VARCHAR(120) NOT NULL DEFAULT 'Prestataire ReservaQA',
  city VARCHAR(80) NOT NULL DEFAULT '',
  description VARCHAR(1000) NOT NULL DEFAULT ''
);
INSERT INTO provider_profile(provider_id) SELECT id FROM app_user WHERE role='PROVIDER';
CREATE FUNCTION create_provider_profile() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NEW.role = 'PROVIDER' THEN INSERT INTO provider_profile(provider_id) VALUES (NEW.id); END IF;
 RETURN NEW;
END;
$$;
CREATE TRIGGER init_provider_profile AFTER INSERT ON app_user FOR EACH ROW EXECUTE FUNCTION create_provider_profile();
ALTER TABLE service_catalog ADD COLUMN category VARCHAR(80) NOT NULL DEFAULT 'Autres';
ALTER TABLE service_catalog ADD COLUMN description VARCHAR(1000) NOT NULL DEFAULT '';
