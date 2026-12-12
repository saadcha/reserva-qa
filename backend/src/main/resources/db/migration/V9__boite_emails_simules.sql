CREATE TABLE simulated_email (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 notification_id BIGINT NOT NULL UNIQUE REFERENCES notification(id),
 recipient_id BIGINT NOT NULL REFERENCES app_user(id),
 booking_id BIGINT NOT NULL REFERENCES booking(id),
 kind VARCHAR(30) NOT NULL,
 subject VARCHAR(200) NOT NULL,
 body TEXT NOT NULL,
 created_at TIMESTAMPTZ NOT NULL,
 read_at TIMESTAMPTZ,
 reconstructed BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX simulated_email_recipient_idx ON simulated_email(recipient_id,id DESC);
CREATE FUNCTION simulated_email_body(event_kind TEXT) RETURNS TEXT LANGUAGE SQL IMMUTABLE AS $$
 SELECT CASE event_kind
  WHEN 'CREATED' THEN 'Une réservation a été créée en attente de paiement simulé.'
  WHEN 'CONFIRMED' THEN 'Votre réservation a été confirmée après paiement simulé.'
  WHEN 'CANCELLED' THEN 'Votre réservation a été annulée.'
  WHEN 'RESCHEDULED' THEN 'Votre réservation a été reportée.'
  WHEN 'EXPIRED' THEN 'Votre réservation en attente a expiré.'
  END || ' Consultez votre espace pour connaître son état actuel. Ceci est un e-mail simulé : aucun message réel n''a été envoyé.'
$$;
-- Les événements déjà présents sont conservés et clairement identifiés comme reconstitués.
INSERT INTO simulated_email(notification_id,recipient_id,booking_id,kind,subject,body,created_at,reconstructed)
 SELECT id,recipient_id,booking_id,kind,'ReservaQA · réservation #' || booking_id,simulated_email_body(kind),created_at,TRUE
 FROM notification WHERE kind IN ('CREATED','CONFIRMED','CANCELLED','RESCHEDULED','EXPIRED');
CREATE FUNCTION create_simulated_email() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF NEW.kind IN ('CREATED','CONFIRMED','CANCELLED','RESCHEDULED','EXPIRED') THEN
  INSERT INTO simulated_email(notification_id,recipient_id,booking_id,kind,subject,body,created_at)
   VALUES(NEW.id,NEW.recipient_id,NEW.booking_id,NEW.kind,'ReservaQA · réservation #' || NEW.booking_id,simulated_email_body(NEW.kind),NEW.created_at);
 END IF;
 RETURN NEW;
END;
$$;
CREATE TRIGGER notification_simulated_email AFTER INSERT ON notification FOR EACH ROW EXECUTE FUNCTION create_simulated_email();
