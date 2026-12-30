package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.ImageTooLargeException;
import com.yowyob.geofence.domain.exception.UnsupportedImageTypeException;
import com.yowyob.geofence.domain.model.StoredFile;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.FileStoragePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProfilePhotoServiceTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 1};

    private final UserPersistencePort users = mock(UserPersistencePort.class);
    private final FileStoragePort files = mock(FileStoragePort.class);
    private final ProfilePhotoService service = new ProfilePhotoService(users, files);
    private final UserAccount user = UserAccount.createAccount("A", "B", "a@b.c", "ab", "hash", UserRole.INDIVIDUAL);

    @BeforeEach
    void setUp() {
        when(users.findById(user.id())).thenReturn(Optional.of(user));
        when(users.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void replacingAPhotoDeletesThePreviousFile() {
        user.setPhotoPath("old.png");
        when(files.store(eq(user.id()), any(), eq("image/jpeg"), eq(JPEG))).thenReturn(new StoredFile("new.jpg", "/new.jpg", 5));

        assertThat(service.replace(user.id(), JPEG).getPhotoPath()).isEqualTo("new.jpg");
        verify(files).delete("old.png");
    }

    @Test
    void removingAPhotoDeletesItsFile() {
        user.setPhotoPath("old.png");

        assertThat(service.remove(user.id()).getPhotoPath()).isNull();
        verify(files).delete("old.png");
    }

    @Test
    void refusesWhatIsNotAPhoto() {
        byte[] svg = "<svg onload=\"alert(1)\"/>".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> service.replace(user.id(), svg)).isInstanceOf(UnsupportedImageTypeException.class);
        assertThatThrownBy(() -> service.replace(user.id(), new byte[ProfilePhotoService.MAX_BYTES + 1]))
                .isInstanceOf(ImageTooLargeException.class);
        verifyNoInteractions(files);
    }
}
