SELECT setval(pg_get_serial_sequence('users', 'id'),
              GREATEST((SELECT COALESCE(MAX(id), 1) FROM users), 1));
SELECT setval(pg_get_serial_sequence('worlds', 'id'),
              GREATEST((SELECT COALESCE(MAX(id), 1) FROM worlds), 1));
SELECT setval(pg_get_serial_sequence('characters', 'id'),
              GREATEST((SELECT COALESCE(MAX(id), 1) FROM characters), 1));