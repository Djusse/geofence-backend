package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.ImageTooLargeException;
import com.yowyob.geofence.domain.exception.UnsupportedImageTypeException;
import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.port.out.FileStoragePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

/**
 * Profile photo of a user. The file always stays on this server: a personal picture is not
 * sent to the Kernel, unlike object photos.
 */
@Service
public class ProfilePhotoService {

    public static final int MAX_BYTES = 5 * 1024 * 1024;

    private final UserPersistencePort users;
    private final FileStoragePort files;

    public ProfilePhotoService(
            UserPersistencePort users,
            @Qualifier("localFileStorageAdapter") FileStoragePort files
    ) {
        this.users = users;
        this.files = files;
    }

    public UserAccount replace(UUID user_id, byte[] content) {
        if (content.length > MAX_BYTES) {
            throw tooLarge();
        }
        String type = imageType(content);
        UserAccount user = require(user_id);
        String previous = user.getPhotoPath();
        // A new name at each change: browsers keep media files in cache.
        String path = files.store(user_id, UUID.randomUUID(), type, content).storagePath();
        user.setPhotoPath(path);
        try {
            user = users.save(user);
        } catch (RuntimeException e) {
            files.delete(path);
            throw e;
        }
        files.delete(previous);
        return user;
    }

    public UserAccount remove(UUID user_id) {
        UserAccount user = require(user_id);
        String previous = user.getPhotoPath();
        user.setPhotoPath(null);
        user = users.save(user);
        files.delete(previous);
        return user;
    }

    public static ImageTooLargeException tooLarge() {
        return new ImageTooLargeException("La photo dépasse la taille maximale de 5 Mo.");
    }

    private UserAccount require(UUID user_id) {
        return users.findById(user_id)
                .orElseThrow(() -> new UserNotFoundException("User not found for id: " + user_id));
    }

    /** Type read from the file itself: the declared one could hide a page or a script. */
    private static String imageType(byte[] c) {
        if (c.length > 3 && (c[0] & 0xFF) == 0xFF && (c[1] & 0xFF) == 0xD8 && (c[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (c.length > 8 && (c[0] & 0xFF) == 0x89 && ascii(c, 1, 4).equals("PNG")) {
            return "image/png";
        }
        if (c.length > 12 && ascii(c, 0, 4).equals("RIFF") && ascii(c, 8, 12).equals("WEBP")) {
            return "image/webp";
        }
        throw new UnsupportedImageTypeException("Choisissez une photo au format JPEG, PNG ou WebP.");
    }

    private static String ascii(byte[] content, int from, int to) {
        return new String(Arrays.copyOfRange(content, from, to), StandardCharsets.US_ASCII);
    }
}
