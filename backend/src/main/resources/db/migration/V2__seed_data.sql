-- V2: тестовые данные SoundWave (генерируется скриптом)

INSERT INTO users (id, username, email, password_hash, display_name, role, created_at, updated_at) VALUES
  (1, 'admin', 'admin@soundwave.local', '$2b$10$tCnUBRu2I8xtIK725Z7.MuO/oX12dkSmzGAjTgHR9OvuvRWNGto0K', 'Администратор', 'ADMIN', now() - interval '60 days', now() - interval '60 days'),
  (2, 'user', 'user@soundwave.local', '$2b$10$VV/cTK0WeD2uKwMFwKjDJeC6wZlKvYgaY8jPjBMvyEBoHu83fQHqK', 'Пользователь', 'USER', now() - interval '45 days', now() - interval '45 days');
SELECT setval('users_id_seq', (SELECT MAX(id) FROM users));

INSERT INTO artists (id, name, biography, country, created_at) VALUES
  (1, 'Неоновый Рассвет', 'Российская синти-поп группа, основана в 2016 году. Выпускники независимой сцены.', 'Россия', now() - interval '90 days'),
  (2, 'Vector', 'Электронный продюсер и саунд-дизайнер, работает в жанрах electronic и EDM.', 'США', now() - interval '90 days'),
  (3, 'Луна Парк', 'Инди-дуэт, соединяющий акустическую гитару и электронные текстуры.', 'Россия', now() - interval '90 days'),
  (4, 'Северный Эхо', 'Пост-рок коллектив из Санкт-Петербурга.', 'Россия', now() - interval '90 days'),
  (5, 'Гаражный Космос', 'Lo-fi hip-hop проект, записанный в домашней студии.', 'Россия', now() - interval '90 days');
SELECT setval('artists_id_seq', (SELECT MAX(id) FROM artists));

INSERT INTO albums (id, title, artist_id, release_date, cover_url, created_at) VALUES
  (1, 'Первые шаги', 1, DATE '2019-05-14', 'https://picsum.photos/seed/album-1/300/300', now() - interval '80 days'),
  (2, 'Неоновая ночь', 1, DATE '2021-10-01', 'https://picsum.photos/seed/album-2/300/300', now() - interval '80 days'),
  (3, 'Digital Dreams', 2, DATE '2020-03-20', 'https://picsum.photos/seed/album-3/300/300', now() - interval '80 days'),
  (4, 'Circuit Breaker', 2, DATE '2022-07-15', 'https://picsum.photos/seed/album-4/300/300', now() - interval '80 days'),
  (5, 'Лунный парк', 3, DATE '2018-09-09', 'https://picsum.photos/seed/album-5/300/300', now() - interval '80 days'),
  (6, 'Тихий вечер', 3, DATE '2023-02-28', 'https://picsum.photos/seed/album-6/300/300', now() - interval '80 days'),
  (7, 'Полярное сияние', 4, DATE '2021-12-24', 'https://picsum.photos/seed/album-7/300/300', now() - interval '80 days'),
  (8, 'Гараж №5', 5, DATE '2017-06-30', 'https://picsum.photos/seed/album-8/300/300', now() - interval '80 days'),
  (9, 'Космический двор', 5, DATE '2024-04-12', 'https://picsum.photos/seed/album-9/300/300', now() - interval '80 days');
SELECT setval('albums_id_seq', (SELECT MAX(id) FROM albums));

INSERT INTO tracks (id, title, album_id, track_number, genre, duration_seconds, audio_url, plays_count, created_at) VALUES
  (1, 'Вступление', 1, 1, 'POP', 187, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3', 480, now() - interval '70 days'),
  (2, 'Первый снег', 1, 2, 'POP', 224, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3', 320, now() - interval '70 days'),
  (3, 'Город спит', 1, 3, 'POP', 261, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3', 275, now() - interval '70 days'),
  (4, 'Шаги в темноте', 1, 4, 'ELECTRONIC', 298, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3', 190, now() - interval '70 days'),
  (5, 'Рассвет', 1, 5, 'POP', 335, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3', 150, now() - interval '70 days'),
  (6, 'Неоновая ночь', 2, 1, 'ELECTRONIC', 372, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-6.mp3', 120, now() - interval '70 days'),
  (7, 'Огни трассы', 2, 2, 'EDM', 159, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3', 95, now() - interval '70 days'),
  (8, 'Полночный драйв', 2, 3, 'ELECTRONIC', 196, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3', 60, now() - interval '70 days'),
  (9, 'Дождь по стёклам', 2, 4, 'POP', 233, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3', 27, now() - interval '70 days'),
  (10, 'Неон во сне', 2, 5, 'ELECTRONIC', 270, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3', 35, now() - interval '70 days'),
  (11, 'Digital Dreams', 3, 1, 'ELECTRONIC', 307, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-11.mp3', 43, now() - interval '70 days'),
  (12, 'Binary Sunset', 3, 2, 'EDM', 344, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-12.mp3', 6, now() - interval '70 days'),
  (13, 'Cyber Heart', 3, 3, 'EDM', 381, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-13.mp3', 14, now() - interval '70 days'),
  (14, 'Analog Love', 3, 4, 'ELECTRONIC', 168, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-14.mp3', 22, now() - interval '70 days'),
  (15, 'Reset', 3, 5, 'EDM', 205, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-15.mp3', 30, now() - interval '70 days'),
  (16, 'Circuit Breaker', 4, 1, 'EDM', 242, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-16.mp3', 38, now() - interval '70 days'),
  (17, 'Voltage', 4, 2, 'ELECTRONIC', 279, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3', 1, now() - interval '70 days'),
  (18, 'Overload', 4, 3, 'EDM', 316, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3', 9, now() - interval '70 days'),
  (19, 'Short Circuit', 4, 4, 'EDM', 353, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3', 17, now() - interval '70 days'),
  (20, 'Power Down', 4, 5, 'ELECTRONIC', 390, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3', 25, now() - interval '70 days'),
  (21, 'Лунный парк', 5, 1, 'FOLK', 177, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3', 33, now() - interval '70 days'),
  (22, 'Карусель', 5, 2, 'POP', 214, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-6.mp3', 41, now() - interval '70 days'),
  (23, 'Тёплый ветер', 5, 3, 'FOLK', 251, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3', 4, now() - interval '70 days'),
  (24, 'Ночные фиолетовые', 5, 4, 'POP', 288, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3', 12, now() - interval '70 days'),
  (25, 'Качели', 5, 5, 'CLASSICAL', 325, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3', 20, now() - interval '70 days'),
  (26, 'Тихий вечер', 6, 1, 'JAZZ', 362, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3', 28, now() - interval '70 days'),
  (27, 'Свечи', 6, 2, 'CLASSICAL', 399, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-11.mp3', 36, now() - interval '70 days'),
  (28, 'Дома', 6, 3, 'JAZZ', 186, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-12.mp3', 44, now() - interval '70 days'),
  (29, 'Медленный танец', 6, 4, 'POP', 223, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-13.mp3', 7, now() - interval '70 days'),
  (30, 'Ночь тиха', 6, 5, 'CLASSICAL', 260, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-14.mp3', 15, now() - interval '70 days'),
  (31, 'Полярное сияние', 7, 1, 'ROCK', 297, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-15.mp3', 23, now() - interval '70 days'),
  (32, 'Ледяная даль', 7, 2, 'ROCK', 334, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-16.mp3', 31, now() - interval '70 days'),
  (33, 'Северный ветер', 7, 3, 'ROCK', 371, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3', 39, now() - interval '70 days'),
  (34, 'Аврора', 7, 4, 'CLASSICAL', 158, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3', 2, now() - interval '70 days'),
  (35, 'Полярный день', 7, 5, 'ROCK', 195, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3', 10, now() - interval '70 days'),
  (36, 'Гараж №5', 8, 1, 'HIP_HOP', 232, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3', 18, now() - interval '70 days'),
  (37, 'Пыль на пластинках', 8, 2, 'HIP_HOP', 269, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3', 26, now() - interval '70 days'),
  (38, 'Кафель', 8, 3, 'JAZZ', 306, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-6.mp3', 34, now() - interval '70 days'),
  (39, 'Полночь в гараже', 8, 4, 'HIP_HOP', 343, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3', 42, now() - interval '70 days'),
  (40, 'Космический двор', 9, 1, 'HIP_HOP', 380, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3', 5, now() - interval '70 days'),
  (41, 'Скафандр', 9, 2, 'ELECTRONIC', 167, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3', 13, now() - interval '70 days'),
  (42, 'Орбита', 9, 3, 'OTHER', 204, 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3', 21, now() - interval '70 days');
SELECT setval('tracks_id_seq', (SELECT MAX(id) FROM tracks));

INSERT INTO playlists (id, user_id, title, description, is_public, created_at) VALUES
  (1, 2, 'Ночной драйв', 'Для долгих поездок и ночных сессий', true, now() - interval '30 days'),
  (2, 2, 'Личное', NULL, false, now() - interval '30 days'),
  (3, 1, 'Топ администратора', 'Лучшее с сервиса', true, now() - interval '30 days');
SELECT setval('playlists_id_seq', (SELECT MAX(id) FROM playlists));

INSERT INTO playlist_tracks (id, playlist_id, track_id, position, added_at) VALUES
  (1, 1, 2, 0, now() - interval '25 days'),
  (2, 1, 4, 1, now() - interval '25 days'),
  (3, 1, 6, 2, now() - interval '25 days'),
  (4, 1, 8, 3, now() - interval '25 days'),
  (5, 1, 10, 4, now() - interval '25 days'),
  (6, 2, 1, 0, now() - interval '25 days'),
  (7, 2, 3, 1, now() - interval '25 days'),
  (8, 2, 5, 2, now() - interval '25 days'),
  (9, 3, 12, 0, now() - interval '25 days'),
  (10, 3, 14, 1, now() - interval '25 days'),
  (11, 3, 16, 2, now() - interval '25 days'),
  (12, 3, 18, 3, now() - interval '25 days');
SELECT setval('playlist_tracks_id_seq', (SELECT MAX(id) FROM playlist_tracks));

INSERT INTO reviews (id, user_id, track_id, rating, comment, created_at) VALUES
  (1, 2, 1, 5, 'Отличный трек!', now() - interval '2 days'),
  (2, 2, 3, 4, 'Хорошая песня, беру в плейлист', now() - interval '4 days'),
  (3, 1, 3, 5, 'Огонь!', now() - interval '6 days'),
  (4, 2, 4, 3, 'Неплохо, но мог бы быть лучше', now() - interval '8 days'),
  (5, 1, 6, 4, 'Залипательно', now() - interval '10 days'),
  (6, 2, 7, 5, 'Лучшее у Vector', now() - interval '12 days'),
  (7, 1, 9, 2, 'Спорно', now() - interval '14 days'),
  (8, 2, 10, 5, 'Неоновая классика', now() - interval '16 days'),
  (9, 1, 12, 4, 'Приятный Lo-fi', now() - interval '18 days'),
  (10, 2, 13, 3, 'На троечку', now() - interval '20 days'),
  (11, 1, 14, 5, 'Кафель — это жизнь', now() - interval '22 days'),
  (12, 2, 2, 4, 'Первый снег — прям в сердце', now() - interval '24 days');
SELECT setval('reviews_id_seq', (SELECT MAX(id) FROM reviews));

INSERT INTO listening_history (id, user_id, track_id, listened_at) VALUES
  (1, 2, 1, now() - interval '1 days' - interval '0 hours'),
  (2, 2, 2, now() - interval '2 days' - interval '3 hours'),
  (3, 2, 3, now() - interval '3 days' - interval '6 hours'),
  (4, 2, 4, now() - interval '4 days' - interval '9 hours'),
  (5, 2, 5, now() - interval '5 days' - interval '0 hours'),
  (6, 2, 6, now() - interval '6 days' - interval '3 hours'),
  (7, 2, 7, now() - interval '7 days' - interval '6 hours'),
  (8, 2, 8, now() - interval '8 days' - interval '9 hours'),
  (9, 2, 9, now() - interval '9 days' - interval '0 hours'),
  (10, 2, 10, now() - interval '10 days' - interval '3 hours'),
  (11, 2, 11, now() - interval '11 days' - interval '6 hours'),
  (12, 2, 12, now() - interval '12 days' - interval '9 hours'),
  (13, 2, 1, now() - interval '13 days' - interval '0 hours'),
  (14, 2, 2, now() - interval '14 days' - interval '3 hours'),
  (15, 2, 3, now() - interval '15 days' - interval '6 hours'),
  (16, 2, 4, now() - interval '16 days' - interval '9 hours'),
  (17, 2, 5, now() - interval '17 days' - interval '0 hours'),
  (18, 2, 6, now() - interval '18 days' - interval '3 hours'),
  (19, 2, 7, now() - interval '19 days' - interval '6 hours'),
  (20, 2, 8, now() - interval '20 days' - interval '9 hours'),
  (21, 2, 9, now() - interval '21 days' - interval '0 hours'),
  (22, 2, 10, now() - interval '22 days' - interval '3 hours'),
  (23, 2, 11, now() - interval '23 days' - interval '6 hours'),
  (24, 2, 12, now() - interval '24 days' - interval '9 hours'),
  (25, 1, 1, now() - interval '1 days'),
  (26, 1, 2, now() - interval '2 days'),
  (27, 1, 3, now() - interval '3 days'),
  (28, 1, 4, now() - interval '4 days'),
  (29, 1, 5, now() - interval '5 days'),
  (30, 1, 6, now() - interval '6 days');
SELECT setval('listening_history_id_seq', (SELECT MAX(id) FROM listening_history));
