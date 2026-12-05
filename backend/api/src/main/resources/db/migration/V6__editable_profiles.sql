-- Profile photos are uploaded to the API, like book photos
ALTER TABLE users DROP COLUMN image_url;
ALTER TABLE users ADD COLUMN image_key VARCHAR(100);

-- The username can be changed, but only once a week
ALTER TABLE users ADD COLUMN nickname_changed_at TIMESTAMPTZ;
