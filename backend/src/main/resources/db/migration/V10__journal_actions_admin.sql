CREATE TABLE admin_action_log (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 actor_id BIGINT NOT NULL REFERENCES app_user(id),
 action VARCHAR(40) NOT NULL,
 target_id BIGINT NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp()
);
CREATE INDEX admin_action_actor_idx ON admin_action_log(actor_id, id DESC);
