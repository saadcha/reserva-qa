-- Les réservations antérieures n'ont pas de prix fiable : ne pas fabriquer d'historique.
ALTER TABLE booking ADD COLUMN service_name_snapshot VARCHAR(120);
ALTER TABLE booking ADD COLUMN price_mad_snapshot NUMERIC(10,2);
ALTER TABLE booking ADD CONSTRAINT booking_snapshot_pair CHECK (
 (service_name_snapshot IS NULL AND price_mad_snapshot IS NULL) OR
 (service_name_snapshot IS NOT NULL AND price_mad_snapshot IS NOT NULL AND price_mad_snapshot >= 0)
);
CREATE FUNCTION protect_booking_snapshot() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NEW.service_name_snapshot IS DISTINCT FROM OLD.service_name_snapshot
    OR NEW.price_mad_snapshot IS DISTINCT FROM OLD.price_mad_snapshot THEN
  RAISE EXCEPTION 'booking snapshot is immutable';
 END IF;
 RETURN NEW;
END;
$$;
CREATE TRIGGER booking_snapshot_immutable BEFORE UPDATE OF service_name_snapshot, price_mad_snapshot ON booking
FOR EACH ROW EXECUTE FUNCTION protect_booking_snapshot();
