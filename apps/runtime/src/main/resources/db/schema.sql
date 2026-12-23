CREATE TABLE IF NOT EXISTS application_registration (
                                                        application_id TEXT PRIMARY KEY NOT NULL,
                                                        display_name TEXT NOT NULL,
                                                        application_version TEXT NOT NULL,
                                                        required_platform_contract_version TEXT NOT NULL,
                                                        status TEXT NOT NULL,

                                                        CONSTRAINT chk_application_registration_status
                                                        CHECK (status IN ('REGISTERED', 'ENABLED', 'DISABLED', 'REVOKED')),

    CONSTRAINT chk_application_id_not_empty
    CHECK (length(trim(application_id)) > 0),

    CONSTRAINT chk_display_name_not_empty
    CHECK (length(trim(display_name)) > 0)
    );

CREATE INDEX IF NOT EXISTS idx_application_registration_status
    ON application_registration(status);

CREATE TABLE IF NOT EXISTS conversations (
                                             conversation_id TEXT PRIMARY KEY NOT NULL,
                                             title TEXT NOT NULL,
                                             created_at TEXT NOT NULL,
                                             updated_at TEXT NOT NULL,
                                             revision INTEGER NOT NULL DEFAULT 0,

                                             CONSTRAINT chk_conversation_title_not_empty
                                             CHECK (length(trim(title)) > 0),

    CONSTRAINT chk_conversation_revision_non_negative
    CHECK (revision >= 0)
    );

CREATE INDEX IF NOT EXISTS idx_conversations_updated_at
    ON conversations(updated_at DESC, conversation_id ASC);

CREATE TABLE IF NOT EXISTS conversation_messages (
                                                     message_id TEXT PRIMARY KEY NOT NULL,
                                                     conversation_id TEXT NOT NULL,
                                                     sequence_number INTEGER NOT NULL,
                                                     role TEXT NOT NULL,
                                                     content TEXT NOT NULL,
                                                     created_at TEXT NOT NULL,

                                                     CONSTRAINT fk_conversation_messages_conversation
                                                     FOREIGN KEY (conversation_id)
    REFERENCES conversations(conversation_id)
    ON DELETE CASCADE,

    CONSTRAINT uq_conversation_message_sequence
    UNIQUE (conversation_id, sequence_number),

    CONSTRAINT chk_conversation_message_sequence_non_negative
    CHECK (sequence_number >= 0),

    CONSTRAINT chk_conversation_message_role
    CHECK (role IN ('SYSTEM', 'USER', 'ASSISTANT')),

    CONSTRAINT chk_conversation_message_content_not_empty
    CHECK (length(trim(content)) > 0)
    );

CREATE INDEX IF NOT EXISTS idx_conversation_messages_order
    ON conversation_messages(conversation_id, sequence_number ASC);

CREATE TABLE IF NOT EXISTS application_registration (
                                                        application_id TEXT PRIMARY KEY NOT NULL,
                                                        display_name TEXT NOT NULL,
                                                        application_version TEXT NOT NULL,
                                                        required_platform_contract_version TEXT NOT NULL,
                                                        status TEXT NOT NULL,

                                                        CONSTRAINT chk_application_registration_status
                                                        CHECK (status IN ('REGISTERED', 'ENABLED', 'DISABLED', 'REVOKED')),

    CONSTRAINT chk_application_id_not_empty
    CHECK (length(trim(application_id)) > 0),

    CONSTRAINT chk_display_name_not_empty
    CHECK (length(trim(display_name)) > 0)
    );

CREATE INDEX IF NOT EXISTS idx_application_registration_status
    ON application_registration(status);

CREATE TABLE IF NOT EXISTS conversations (
                                             conversation_id TEXT PRIMARY KEY NOT NULL,
                                             title TEXT NOT NULL,
                                             created_at TEXT NOT NULL,
                                             updated_at TEXT NOT NULL,
                                             revision INTEGER NOT NULL DEFAULT 0,

                                             CONSTRAINT chk_conversation_title_not_empty
                                             CHECK (length(trim(title)) > 0),

    CONSTRAINT chk_conversation_revision_non_negative
    CHECK (revision >= 0)
    );

CREATE INDEX IF NOT EXISTS idx_conversations_updated_at
    ON conversations(updated_at DESC, conversation_id ASC);

CREATE TABLE IF NOT EXISTS conversation_messages (
                                                     message_id TEXT PRIMARY KEY NOT NULL,
                                                     conversation_id TEXT NOT NULL,
                                                     sequence_number INTEGER NOT NULL,
                                                     role TEXT NOT NULL,
                                                     content TEXT NOT NULL,
                                                     created_at TEXT NOT NULL,

                                                     CONSTRAINT fk_conversation_messages_conversation
                                                     FOREIGN KEY (conversation_id)
    REFERENCES conversations(conversation_id)
    ON DELETE CASCADE,

    CONSTRAINT uq_conversation_message_sequence
    UNIQUE (conversation_id, sequence_number),

    CONSTRAINT chk_conversation_message_sequence_non_negative
    CHECK (sequence_number >= 0),

    CONSTRAINT chk_conversation_message_role
    CHECK (role IN ('SYSTEM', 'USER', 'ASSISTANT')),

    CONSTRAINT chk_conversation_message_content_not_empty
    CHECK (length(trim(content)) > 0)
    );

CREATE INDEX IF NOT EXISTS idx_conversation_messages_order
    ON conversation_messages(conversation_id, sequence_number ASC);

CREATE TABLE IF NOT EXISTS provider_configuration (
                                                      provider_id TEXT PRIMARY KEY NOT NULL,
                                                      provider_type TEXT NOT NULL,
                                                      display_name TEXT NOT NULL,
                                                      endpoint TEXT,
                                                      credential_reference TEXT,
                                                      enabled INTEGER NOT NULL,
                                                      created_at TEXT NOT NULL,
                                                      updated_at TEXT NOT NULL,
                                                      revision INTEGER NOT NULL DEFAULT 0,

                                                      CONSTRAINT chk_provider_id_not_empty
                                                      CHECK (length(trim(provider_id)) > 0),

    CONSTRAINT chk_provider_type_not_empty
    CHECK (length(trim(provider_type)) > 0),

    CONSTRAINT chk_provider_display_name_not_empty
    CHECK (length(trim(display_name)) > 0),

    CONSTRAINT chk_provider_enabled
    CHECK (enabled IN (0, 1)),

    CONSTRAINT chk_provider_revision_non_negative
    CHECK (revision >= 0)
    );

CREATE INDEX IF NOT EXISTS idx_provider_configuration_type
    ON provider_configuration(provider_type);

CREATE INDEX IF NOT EXISTS idx_provider_configuration_enabled
    ON provider_configuration(enabled, provider_id);
