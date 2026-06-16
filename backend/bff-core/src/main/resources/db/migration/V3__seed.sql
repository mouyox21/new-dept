INSERT INTO referentiel_mgmt.entite (code, libelle)
VALUES ('ENT001','Direction Centrale Recouvrement'),
       ('ENT002','Direction Régionale Nord'),
       ('ENT003','Direction Régionale Sud');

INSERT INTO referentiel_mgmt.agence (code, libelle, entite_id)
VALUES ('AG001','Agence Casablanca Centre',1),
       ('AG002','Agence Casablanca Ouest',1),
       ('AG003','Agence Rabat Hassan',2),
       ('AG004','Agence Rabat Agdal',2),
       ('AG005','Agence Marrakech Guéliz',3),
       ('AG006','Agence Fès Médina',3);

INSERT INTO referentiel_mgmt.devise (code, libelle, symbole)
VALUES ('MAD','Dirham Marocain','DH'),
       ('EUR','Euro','€'),
       ('USD','Dollar Américain','$');

INSERT INTO referentiel_mgmt.type_clientele (code, libelle)
VALUES ('PART','Particulier'),
       ('PRO','Professionnel'),
       ('ENT','Entreprise'),
       ('TPE','Très Petite Entreprise');

INSERT INTO dossier_mgmt.segment (code, libelle, description, couleur, ordre)
VALUES
  ('A','Segment A','Créances > 500 000 MAD — priorité maximale','#E63946',1),
  ('B','Segment B','Créances 100 000 - 500 000 MAD','#F4A261',2),
  ('C','Segment C','Créances 20 000 - 100 000 MAD','#2E86AB',3),
  ('D','Segment D','Créances < 20 000 MAD','#6B7280',4);

INSERT INTO workflow_mgmt.sla_config
  (etape, delai_heures, delai_alerte_heures, action_escalade)
VALUES
  ('AFFECTATION',    24,  18,  'Alerte superviseur — dossier non affecté'),
  ('CONTACT_CLIENT', 48,  36,  'Relance automatique — 3ème tentative'),
  ('NEGOCIATION',    72,  54,  'Escalade responsable juridique'),
  ('ACCORD',         96,  72,  'Notification direction recouvrement'),
  ('CONTENTIEUX',   168, 120,  'Transfert équipe juridique externe');
