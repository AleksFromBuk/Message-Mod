CREATE TABLE IF NOT EXISTS messages (
                                        id   SERIAL PRIMARY KEY,
                                        uuid UUID NOT NULL,
                                        text VARCHAR(256) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_messages_uuid ON messages(uuid);


COMMENT ON TABLE messages IS 'Stores player messages sent via the Message Mod';
COMMENT ON COLUMN messages.id IS 'Unique identifier for each message (auto-increment)';
COMMENT ON COLUMN messages.uuid IS 'UUID of the player who sent the message';
COMMENT ON COLUMN messages.text IS 'The message text content (max 256 characters)';