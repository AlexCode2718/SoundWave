-- Длительность трека может быть неизвестна на момент создания (определяется
-- автоматически на клиенте); если она не определена, сохраняем NULL
ALTER TABLE tracks ALTER COLUMN duration_seconds DROP NOT NULL;