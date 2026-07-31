UPDATE users SET password = '$2y$10$SlM0Yv/KaVEnNrmdwdOTSORPUuIEJCq/y4QFjXJSujuCBMeG3griy' WHERE id = 1000;
DELETE FROM refresh_tokens WHERE user_id = 1000;