-- V3: поддержка загрузки файлов — собственные обложки треков и плейлистов

ALTER TABLE playlists ADD COLUMN cover_url VARCHAR(500);
ALTER TABLE tracks ADD COLUMN cover_url VARCHAR(500);