CREATE INDEX booking_provider_order_idx ON booking(provider_id, starts_at DESC, id DESC);
