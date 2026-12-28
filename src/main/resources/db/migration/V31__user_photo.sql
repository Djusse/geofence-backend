-- V31: profile photo of a user, as a path under the stored images folder
ALTER TABLE users ADD COLUMN photo_path VARCHAR(255);
