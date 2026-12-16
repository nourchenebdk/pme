CREATE TABLE annonce (
    id          BIGSERIAL     PRIMARY KEY,
    titre       VARCHAR(100)  NOT NULL,
    description VARCHAR(1000) NOT NULL,
    categorie   VARCHAR(30)   NOT NULL,
    type        VARCHAR(10)   NOT NULL,
    auteur_id   VARCHAR(64)   NOT NULL,
    masquee     BOOLEAN       NOT NULL DEFAULT FALSE,
    publiee_le  TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_annonce_categorie ON annonce (categorie);