CREATE TABLE notification (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  recipient_id BIGINT NOT NULL REFERENCES app_user(id),
  booking_id BIGINT NOT NULL REFERENCES booking(id),
  kind VARCHAR(30) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
  read_at TIMESTAMPTZ
);
CREATE INDEX notification_recipient_idx ON notification(recipient_id, id DESC);
CREATE FUNCTION notify_booking_change() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE event_kind VARCHAR(30);
BEGIN
  IF TG_OP = 'INSERT' THEN
    event_kind := 'CREATED';
  ELSIF NEW.status IS DISTINCT FROM OLD.status THEN
    event_kind := NEW.status;
  ELSIF NEW.starts_at IS DISTINCT FROM OLD.starts_at OR NEW.ends_at IS DISTINCT FROM OLD.ends_at THEN
    event_kind := 'RESCHEDULED';
  ELSE
    RETURN NEW;
  END IF;
  INSERT INTO notification(recipient_id, booking_id, kind) VALUES
    (NEW.client_id, NEW.id, event_kind), (NEW.provider_id, NEW.id, event_kind);
  RETURN NEW;
END;
$$;
CREATE TRIGGER booking_notification AFTER INSERT OR UPDATE OF status, starts_at, ends_at ON booking
FOR EACH ROW EXECUTE FUNCTION notify_booking_change();
