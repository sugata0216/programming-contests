package com.example.programmingcontests.util;

import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

@Getter
public enum ImageType {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    GIF("image/gif", "gif"),
    WEBP("image/webp", "webp");

    private final String mimetype;
    private final String extension;

    ImageType(String mimetype, String extension) {
        this.mimetype = mimetype;
        this.extension = extension;
    }

    public static Optional<ImageType> fromMimetype(String mimetype) {
        return Arrays.stream(values())
                .filter(type -> type.mimetype.equals(mimetype))
                .findFirst();
    }
}
