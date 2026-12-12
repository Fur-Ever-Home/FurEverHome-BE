-- Additive migration for the existing FurEverHome PostgreSQL schema.
-- Safe to re-run if Hibernate has already added any of these columns.
BEGIN;

ALTER TABLE imagini_animale
    ADD COLUMN IF NOT EXISTS continut_imagine bytea,
    ADD COLUMN IF NOT EXISTS tip_continut varchar(20);

ALTER TABLE programari ADD COLUMN IF NOT EXISTS durata_vizita_min integer;
ALTER TABLE cereri_adoptie ADD COLUMN IF NOT EXISTS id_programare integer
    REFERENCES programari(id_programare) ON DELETE SET NULL;

ALTER TABLE profil_adoptator
    ADD COLUMN IF NOT EXISTS sincronizare_automata varchar(10),
    ADD COLUMN IF NOT EXISTS inaltime_gard varchar(30),
    ADD COLUMN IF NOT EXISTS are_lift varchar(10),
    ADD COLUMN IF NOT EXISTS copii_in_vizita varchar(10);

COMMIT;
