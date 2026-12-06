
CREATE TABLE IF NOT EXISTS profiluri_adoptatori (
    id_utilizator bigint PRIMARY KEY REFERENCES utilizatori(id_utilizator) ON DELETE CASCADE,
    date_profil jsonb NOT NULL CHECK (jsonb_typeof(date_profil) = 'object')
);
