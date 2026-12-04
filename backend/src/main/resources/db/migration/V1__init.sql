CREATE TABLE greetings (
    id BIGSERIAL PRIMARY KEY,
    message TEXT NOT NULL
);

INSERT INTO greetings (message) VALUES ('Hello world');
