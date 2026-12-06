-- Manusarkiv and Låtarkiv are both Spexarkivet, so they become one link service, in Manusarkiv's place, with their
-- materials, hosts and address; Spexgram (photos and videos) takes Låtarkiv's place. As in V8_0, the super admin gives
-- them their hosts.
INSERT INTO link_service (id, name_sv, name_en, home_url, position, created_by, created_at, version)
SELECT 'SPEXARKIVET', 'Spexarkivet', NULL,
       (SELECT home_url FROM link_service WHERE id IN ('MANUSARKIV', 'LATARKIV') AND home_url IS NOT NULL ORDER BY position LIMIT 1),
       1, 'system', NOW(6), 0;

INSERT INTO link_service (id, name_sv, name_en, home_url, position, created_by, created_at, version)
VALUES ('SPEXGRAM', 'Spexgram', NULL, NULL, 4, 'system', NOW(6), 0);

INSERT IGNORE INTO link_service_host (link_service_id, host)
SELECT 'SPEXARKIVET', host FROM link_service_host WHERE link_service_id IN ('MANUSARKIV', 'LATARKIV');

UPDATE material SET service_id = 'SPEXARKIVET' WHERE service_id IN ('MANUSARKIV', 'LATARKIV');

DELETE FROM link_service_host WHERE link_service_id IN ('MANUSARKIV', 'LATARKIV');
DELETE FROM link_service WHERE id IN ('MANUSARKIV', 'LATARKIV');

-- One baseline revision, so that the super admin can change them (see V8_0)
INSERT INTO revinfo (modified_at, modified_by, source, operation)
VALUES (UNIX_TIMESTAMP(NOW(3)) * 1000, 'system', 'SYSTEM', 'linkServiceBaseline');

SET @rev = LAST_INSERT_ID();

INSERT INTO link_service_audit (id, name_sv, name_en, home_url, position, retired_at, version, rev, revtype)
SELECT s.id, s.name_sv, s.name_en, s.home_url, s.position, s.retired_at, s.version, @rev, 0
FROM link_service s
WHERE s.id IN ('SPEXARKIVET', 'SPEXGRAM');

INSERT INTO link_service_host_audit (link_service_id, host, rev, revtype)
SELECT h.link_service_id, h.host, @rev, 0
FROM link_service_host h
WHERE h.link_service_id = 'SPEXARKIVET';

INSERT INTO revchanges (rev, entityname)
VALUES (@rev, 'nu.fgv.revival.server.material.LinkService');
